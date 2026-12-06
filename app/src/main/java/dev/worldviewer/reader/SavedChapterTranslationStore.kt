package dev.worldviewer.reader

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

data class SavedChapterTranslation(
    val documentSha256: String,
    val startUtf16: Int,
    val endUtf16: Int,
    val title: String,
    val createdAtEpochMillis: Long,
    val inputTokens: Int,
    val outputTokens: Int,
    val sections: List<Section>,
) {
    data class Section(val source: String, val translation: String)
}

data class SavedChapterTranslationSummary(val file: File, val title: String, val createdAtEpochMillis: Long)

/** Successful chapter results are user data. Each request gets a distinct atomic file. */
class SavedChapterTranslationStore(private val directory: File) {
    /** Keep the newest successful result for one chapter and leave other chapters untouched. */
    fun removeOlderVersionsOf(value: SavedChapterTranslation, keepFile: File): Int {
        require(keepFile.parentFile?.canonicalFile == directory.canonicalFile)
        val older = listSummaries(value.documentSha256)
            .filter { it.file != keepFile }
            .map { it.file to load(it.file) }
            .filter { (_, candidate) ->
                candidate.startUtf16 == value.startUtf16 && candidate.endUtf16 == value.endUtf16
            }
        older.forEach { (file, _) ->
            if (!file.delete()) throw TxtImportException("이전 회차 번역을 삭제하지 못했습니다.")
        }
        return older.size
    }

    fun save(value: SavedChapterTranslation): File {
        validate(value)
        if (!directory.exists() && !directory.mkdirs()) throw TxtImportException("회차 번역 저장 공간을 만들 수 없습니다.")
        val target = File(directory, "${value.documentSha256}-${value.startUtf16}-${UUID.randomUUID()}.translation")
        val temporary = File.createTempFile("translation-", ".partial", directory)
        try {
            FileOutputStream(temporary).use { raw ->
                DataOutputStream(BufferedOutputStream(raw)).use { output ->
                    output.writeInt(MAGIC)
                    output.writeInt(VERSION)
                    output.writeText(value.documentSha256)
                    output.writeInt(value.startUtf16)
                    output.writeInt(value.endUtf16)
                    output.writeText(value.title)
                    output.writeLong(value.createdAtEpochMillis)
                    output.writeInt(value.inputTokens)
                    output.writeInt(value.outputTokens)
                    output.writeInt(value.sections.size)
                    value.sections.forEach { section ->
                        output.writeText(section.source)
                        output.writeText(section.translation)
                    }
                    output.flush()
                    raw.fd.sync()
                }
            }
            try {
                Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(), target.toPath())
            }
            return target
        } catch (error: Exception) {
            if (error is TxtImportException) throw error
            throw TxtImportException("회차 번역을 저장하지 못했습니다.", error)
        } finally {
            temporary.delete()
        }
    }

    fun list(documentSha256: String): List<SavedChapterTranslation> {
        require(SHA256.matches(documentSha256))
        return listSummaries(documentSha256).map { load(it.file) }
    }

    fun documentIdsWithSavedTranslations(): List<String> = directory.listFiles().orEmpty()
        .asSequence().filter { it.isFile && FILE.matches(it.name) }
        .map { it.name.substring(0, 64) }.distinct().sorted().toList()

    fun listSummaries(documentSha256: String): List<SavedChapterTranslationSummary> {
        require(SHA256.matches(documentSha256))
        return directory.listFiles().orEmpty().asSequence()
            .filter { it.isFile && FILE.matches(it.name) && it.name.startsWith("$documentSha256-") }
            .map { file ->
                if (file.length() !in 1..MAX_FILE_BYTES) throw TxtImportException("회차 번역 파일이 올바르지 않습니다.")
                DataInputStream(BufferedInputStream(file.inputStream())).use { input ->
                    if (input.readInt() != MAGIC || input.readInt() != VERSION || input.readText(64) != documentSha256) {
                        throw TxtImportException("회차 번역 파일이 올바르지 않습니다.")
                    }
                    val start = input.readInt()
                    val end = input.readInt()
                    val title = input.readText(1_000)
                    val time = input.readLong()
                    if (start < 0 || end <= start || end - start > 15_000 || title.isBlank() || time < 0 ||
                        !file.name.startsWith("$documentSha256-$start-")) {
                        throw TxtImportException("회차 번역 목록이 올바르지 않습니다.")
                    }
                    SavedChapterTranslationSummary(file, title, time)
                }
            }
            .sortedByDescending(SavedChapterTranslationSummary::createdAtEpochMillis)
            .toList()
    }

    fun load(file: File): SavedChapterTranslation {
        if (file.parentFile?.canonicalFile != directory.canonicalFile || !FILE.matches(file.name) ||
            file.length() !in 1..MAX_FILE_BYTES) throw TxtImportException("회차 번역 파일이 올바르지 않습니다.")
        return try {
            DataInputStream(BufferedInputStream(file.inputStream())).use { input ->
                if (input.readInt() != MAGIC || input.readInt() != VERSION) {
                    throw TxtImportException("지원하지 않는 회차 번역 정보입니다.")
                }
                val document = input.readText(64)
                val start = input.readInt()
                val end = input.readInt()
                val title = input.readText(1_000)
                val time = input.readLong()
                val inputTokens = input.readInt()
                val outputTokens = input.readInt()
                val count = input.readInt()
                if (count !in 1..1_000) throw TxtImportException("번역 구간 수가 올바르지 않습니다.")
                SavedChapterTranslation(document, start, end, title, time, inputTokens, outputTokens,
                    List(count) { SavedChapterTranslation.Section(input.readText(60_000), input.readText(120_000)) })
                    .also { value ->
                        validate(value)
                        if (input.read() != -1 || !file.name.startsWith("${value.documentSha256}-${value.startUtf16}-")) {
                            throw TxtImportException("회차 번역 파일 내용이 올바르지 않습니다.")
                        }
                    }
            }
        } catch (error: Exception) {
            if (error is TxtImportException) throw error
            throw TxtImportException("회차 번역을 읽지 못했습니다.", error)
        }
    }

    fun cleanStalePartials(): Int = directory.listFiles().orEmpty()
        .count { it.isFile && it.name.startsWith("translation-") && it.name.endsWith(".partial") && it.delete() }

    private fun validate(value: SavedChapterTranslation) {
        if (!SHA256.matches(value.documentSha256) || value.startUtf16 < 0 || value.endUtf16 <= value.startUtf16 ||
            value.endUtf16 - value.startUtf16 > 15_000 || value.title.isBlank() ||
            value.title.toByteArray(Charsets.UTF_8).size > 1_000 || value.createdAtEpochMillis < 0 ||
            value.inputTokens < 0 || value.outputTokens < 0 || value.sections.size !in 1..1_000 ||
            value.sections.any { it.source.isBlank() || it.translation.isBlank() ||
                it.source.toByteArray(Charsets.UTF_8).size > 60_000 ||
                it.translation.toByteArray(Charsets.UTF_8).size > 120_000 } ||
            value.sections.sumOf { it.source.length } != value.endUtf16 - value.startUtf16
        ) throw TxtImportException("회차 번역 정보가 올바르지 않습니다.")
    }

    private fun DataOutputStream.writeText(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeInt(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.readText(maxBytes: Int): String {
        val size = readInt()
        if (size !in 0..maxBytes) throw TxtImportException("회차 번역 텍스트 크기가 올바르지 않습니다.")
        return String(ByteArray(size).also(::readFully), Charsets.UTF_8)
    }

    companion object {
        val FILE = Regex("[0-9a-f]{64}-[0-9]+-[0-9a-f-]{36}\\.translation")
        private val SHA256 = Regex("[0-9a-f]{64}")
        private const val MAGIC = 0x57564354
        private const val VERSION = 1
        private const val MAX_FILE_BYTES = 16L * 1024 * 1024
    }
}
