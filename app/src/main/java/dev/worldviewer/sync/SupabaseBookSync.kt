package dev.worldviewer.sync

import dev.worldviewer.reader.ReadingPosition
import dev.worldviewer.reader.ReadingPositionStore
import dev.worldviewer.reader.SavedChapterTranslation
import dev.worldviewer.reader.SavedChapterTranslationStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

data class BookSyncResult(val positionsDownloaded: Int, val positionsUploaded: Int,
    val translationsDownloaded: Int, val translationsUploaded: Int)

/** Explicit account sync; local originals and existing translation files are never removed. */
class SupabaseBookSync(
    private val sessionProvider: () -> SupabaseSession?,
    private val baseUrl: String,
    private val positions: ReadingPositionStore,
    private val positionDirectory: File,
    private val translations: SavedChapterTranslationStore,
) {
    constructor(account: SupabaseAccount, positions: ReadingPositionStore,
        positionDirectory: File, translations: SavedChapterTranslationStore) :
        this(account::validSession, SupabaseProject.URL, positions, positionDirectory, translations)

    fun syncBook(documentSha256: String, canApply: () -> Boolean = { true }): BookSyncResult {
        require(SHA.matches(documentSha256))
        val session = sessionProvider() ?: error("계정 로그인이 필요합니다.")
        var positionDown = 0
        var positionUp = 0
        var translationDown = 0
        var translationUp = 0
        val localPosition = positions.load(documentSha256)
        val remotePosition = get("worldviewer_positions", session, documentSha256).optJSONObject(0)
        val remoteTranslations = mutableMapOf<Pair<Int, Int>, SavedChapterTranslation>()
        var offset = 0
        do {
            val page = get("worldviewer_translations", session, documentSha256, limit = 20, offset = offset)
            for (i in 0 until page.length()) {
                val value = parseTranslation(page.getJSONObject(i))
                remoteTranslations[value.startUtf16 to value.endUtf16] = value
            }
            offset += page.length()
        } while (page.length() == 20)
        // Validate both server tables before changing either local store.
        if (!canApply()) return BookSyncResult(0, 0, 0, 0)
        val remote = remotePosition?.let(::parsePosition)
        when (SyncMergePolicy.position(localPosition, remote,
            File(positionDirectory, "$documentSha256.position").lastModified(),
            remotePosition?.let { Instant.parse(it.getString("updated_at")).toEpochMilli() } ?: 0L)) {
            SyncAction.UPLOAD -> { uploadPosition(session, requireNotNull(localPosition)); positionUp++ }
            SyncAction.DOWNLOAD -> { positions.save(requireNotNull(remote)); positionDown++ }
            SyncAction.NONE -> Unit
        }

        val local = translations.list(documentSha256)
            .groupBy { it.startUtf16 to it.endUtf16 }
            .mapValues { (_, values) -> values.maxBy { it.createdAtEpochMillis } }
        for ((key, remote) in remoteTranslations) {
            if (!canApply()) return BookSyncResult(positionDown, positionUp, translationDown, translationUp)
            val existing = local[key]
            if (SyncMergePolicy.translation(existing, remote) == SyncAction.DOWNLOAD) {
                translations.save(remote)
                translationDown++
            }
        }
        for ((key, value) in local) {
            if (!canApply()) return BookSyncResult(positionDown, positionUp, translationDown, translationUp)
            val remote = remoteTranslations[key]
            if (SyncMergePolicy.translation(value, remote) == SyncAction.UPLOAD) {
                uploadTranslation(session, value)
                translationUp++
            }
        }
        return BookSyncResult(positionDown, positionUp, translationDown, translationUp)
    }

    fun uploadTranslation(value: SavedChapterTranslation) {
        uploadTranslation(sessionProvider() ?: error("계정 로그인이 필요합니다."), value)
    }

    private fun uploadPosition(session: SupabaseSession, value: ReadingPosition) {
        val body = JSONObject().put("user_id", session.userId)
            .put("document_sha256", value.documentSha256)
            .put("block_index", value.blockIndex).put("utf16_offset", value.utf16Offset)
            .put("quote_before", value.quoteBefore).put("quote_after", value.quoteAfter)
            .put("updated_at", Instant.now().toString())
        request("worldviewer_positions?on_conflict=user_id,document_sha256", session, "POST", body)
    }

    private fun uploadTranslation(session: SupabaseSession, value: SavedChapterTranslation) {
        val sections = JSONArray()
        value.sections.forEach { sections.put(JSONObject().put("source", it.source)
            .put("translation", it.translation)) }
        val body = JSONObject().put("user_id", session.userId)
            .put("document_sha256", value.documentSha256)
            .put("start_utf16", value.startUtf16).put("end_utf16", value.endUtf16)
            .put("title", value.title).put("created_at_ms", value.createdAtEpochMillis)
            .put("input_tokens", value.inputTokens).put("output_tokens", value.outputTokens)
            .put("sections", sections).put("updated_at", Instant.now().toString())
        request("worldviewer_translations?on_conflict=user_id,document_sha256,start_utf16,end_utf16",
            session, "POST", body)
    }

    private fun get(table: String, session: SupabaseSession, document: String,
        limit: Int = 1, offset: Int = 0): JSONArray {
        val path = "$table?select=*&user_id=eq.${session.userId}&document_sha256=eq.$document" +
            "&order=${if (table == "worldviewer_translations") "start_utf16.asc,end_utf16.asc" else "updated_at.desc"}" +
            "&limit=$limit&offset=$offset"
        return JSONArray(request(path, session, "GET", null))
    }

    private fun request(path: String, session: SupabaseSession, method: String, body: JSONObject?): String {
        val connection = (URL("$baseUrl/rest/v1/$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 15_000
            setRequestProperty("apikey", SupabaseProject.PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer ${session.accessToken}")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
                doOutput = true
            }
        }
        try {
            if (body != null) connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val content = (if (connection.responseCode in 200..299) connection.inputStream
                else connection.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (connection.responseCode !in 200..299) {
                val message = runCatching { JSONObject(content).optString("message") }.getOrNull()
                throw IllegalStateException(if (connection.responseCode == 404) {
                    "동기화 테이블이 없습니다. 프로젝트 SQL 설정을 확인하세요."
                } else {
                    message?.take(200)?.takeIf(String::isNotBlank)
                        ?: "동기화 요청 실패 (HTTP ${connection.responseCode})"
                })
            }
            return content
        } finally { connection.disconnect() }
    }

    private fun parsePosition(row: JSONObject): ReadingPosition = ReadingPosition(
        row.getString("document_sha256"), row.getInt("block_index"), row.getInt("utf16_offset"),
        row.getString("quote_before"), row.getString("quote_after"),
    )

    private fun parseTranslation(row: JSONObject): SavedChapterTranslation {
        val parts = row.getJSONArray("sections")
        return SavedChapterTranslation(
            row.getString("document_sha256"), row.getInt("start_utf16"), row.getInt("end_utf16"),
            row.getString("title"), row.getLong("created_at_ms"), row.getInt("input_tokens"),
            row.getInt("output_tokens"), List(parts.length()) { index ->
                val part = parts.getJSONObject(index)
                SavedChapterTranslation.Section(part.getString("source"), part.getString("translation"))
            },
        )
    }

    companion object { private val SHA = Regex("[0-9a-f]{64}") }
}
