package dev.worldviewer.sync

import dev.worldviewer.reader.ReadingPosition
import dev.worldviewer.reader.ReadingPositionStore
import dev.worldviewer.reader.SavedChapterTranslation
import dev.worldviewer.reader.SavedChapterTranslationStore
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import java.nio.file.Files
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseBookSyncHttpTest {
    private val document = "a".repeat(64)
    private val session = SupabaseSession(
        "00000000-0000-4000-8000-000000000001", "reader@example.test", "test-token", "unused", Long.MAX_VALUE,
    )

    @Test fun `uploads position and translation with token and stable paging order`() {
        val requests = mutableListOf<Request>()
        TestServer { request ->
            requests += request
            if (request.method == "GET") 200 to "[]" else 204 to ""
        }.use { server ->
            val root = Files.createTempDirectory("wv-sync-http").toFile()
            val positions = ReadingPositionStore(root.resolve("positions"))
            val translations = SavedChapterTranslationStore(root.resolve("translations"))
            positions.save(ReadingPosition(document, 2, 10, "앞", "뒤"))
            translations.save(chapter())
            val sync = SupabaseBookSync({ session }, server.url, positions, root.resolve("positions"), translations)

            assertEquals(BookSyncResult(0, 1, 0, 1), sync.syncBook(document))
            assertTrue(requests.any { it.path.contains("order=start_utf16.asc,end_utf16.asc") })
            assertTrue(requests.all { it.headers["authorization"] == "Bearer test-token" })
            val writes = requests.filter { it.method == "POST" }.map { JSONObject(it.body) }
            assertEquals(2, writes.size)
            assertTrue(writes.all { it.getString("user_id") == session.userId })
            assertEquals("안녕", writes.first { it.has("sections") }
                .getJSONArray("sections").getJSONObject(0).getString("translation"))
        }
    }

    @Test fun `missing second table preserves local records`() {
        TestServer { request ->
            if (request.path.substringBefore('?').endsWith("worldviewer_positions")) {
                200 to """[{"document_sha256":"$document","block_index":8,"utf16_offset":80,"quote_before":"a","quote_after":"b","updated_at":"2099-01-01T00:00:00Z"}]"""
            } else 404 to """{"message":"missing table"}"""
        }.use { server ->
            val root = Files.createTempDirectory("wv-sync-404").toFile()
            val positions = ReadingPositionStore(root.resolve("positions"))
            val translations = SavedChapterTranslationStore(root.resolve("translations"))
            val original = ReadingPosition(document, 2, 10, "앞", "뒤")
            positions.save(original)
            translations.save(chapter())
            val sync = SupabaseBookSync({ session }, server.url, positions, root.resolve("positions"), translations)

            assertThrows(IllegalStateException::class.java) { sync.syncBook(document) }
            assertEquals(original, positions.load(document))
            assertEquals(1, translations.list(document).size)
        }
    }

    @Test fun `downloads reading location and saved translation then retry is idempotent`() {
        val position = JSONObject().put("document_sha256", document)
            .put("block_index", 3).put("utf16_offset", 24)
            .put("quote_before", "앞").put("quote_after", "뒤")
            .put("updated_at", "2026-12-07T00:00:00Z")
        val translation = JSONObject().put("document_sha256", document)
            .put("start_utf16", 0).put("end_utf16", 2)
            .put("title", "제1장").put("created_at_ms", 100L)
            .put("input_tokens", 1).put("output_tokens", 1)
            .put("sections", JSONArray().put(JSONObject().put("source", "你好").put("translation", "안녕")))
        TestServer { request ->
            200 to if (request.path.substringBefore('?').endsWith("worldviewer_positions")) {
                JSONArray().put(position).toString()
            } else JSONArray().put(translation).toString()
        }.use { server ->
            val root = Files.createTempDirectory("wv-sync-download").toFile()
            val positions = ReadingPositionStore(root.resolve("positions"))
            val translations = SavedChapterTranslationStore(root.resolve("translations"))
            val sync = SupabaseBookSync({ session }, server.url, positions, root.resolve("positions"), translations)

            assertEquals(BookSyncResult(1, 0, 1, 0), sync.syncBook(document))
            assertEquals(24, positions.load(document)?.utf16Offset)
            assertEquals(chapter(), translations.list(document).single())
            assertEquals(BookSyncResult(0, 0, 0, 0), sync.syncBook(document))
            assertEquals(1, translations.documentIdsWithSavedTranslations().size)
        }
    }

    @Test fun `missing session is reported instead of false sync success`() {
        val root = Files.createTempDirectory("wv-sync-no-session").toFile()
        val positions = ReadingPositionStore(root.resolve("positions"))
        val translations = SavedChapterTranslationStore(root.resolve("translations"))
        val sync = SupabaseBookSync({ null }, "http://127.0.0.1:1", positions,
            root.resolve("positions"), translations)

        assertThrows(IllegalStateException::class.java) { sync.syncBook(document) }
        assertThrows(IllegalStateException::class.java) { sync.uploadTranslation(chapter()) }
    }

    @Test fun `cancelled fetch does not apply remote reading location`() {
        val position = JSONObject().put("document_sha256", document)
            .put("block_index", 3).put("utf16_offset", 24)
            .put("quote_before", "앞").put("quote_after", "뒤")
            .put("updated_at", "2026-12-07T00:00:00Z")
        TestServer { request ->
            200 to if (request.path.substringBefore('?').endsWith("worldviewer_positions")) {
                JSONArray().put(position).toString()
            } else "[]"
        }.use { server ->
            val root = Files.createTempDirectory("wv-sync-cancel").toFile()
            val positions = ReadingPositionStore(root.resolve("positions"))
            val translations = SavedChapterTranslationStore(root.resolve("translations"))
            val sync = SupabaseBookSync({ session }, server.url, positions, root.resolve("positions"), translations)

            assertEquals(BookSyncResult(0, 0, 0, 0), sync.syncBook(document) { false })
            assertEquals(null, positions.load(document))
        }
    }

    private fun chapter() = SavedChapterTranslation(document, 0, 2, "제1장", 100L, 1, 1,
        listOf(SavedChapterTranslation.Section("你好", "안녕")))

    private data class Request(val method: String, val path: String, val headers: Map<String, String>, val body: String)

    private class TestServer(private val respond: (Request) -> Pair<Int, String>) : AutoCloseable {
        private val socket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        val url = "http://127.0.0.1:${socket.localPort}"
        private val worker = Thread {
            while (!socket.isClosed) {
                try {
                    socket.accept().use { client ->
                        client.soTimeout = 5_000
                        val input = client.getInputStream()
                        val first = line(input).split(' ')
                        val headers = mutableMapOf<String, String>()
                        while (true) {
                            val header = line(input)
                            if (header.isEmpty()) break
                            headers[header.substringBefore(':').lowercase()] = header.substringAfter(':').trim()
                        }
                        val length = headers["content-length"]?.toIntOrNull() ?: 0
                        val request = Request(first[0], first[1], headers,
                            String(input.readNBytes(length), Charsets.UTF_8))
                        val (code, body) = respond(request)
                        val bytes = body.toByteArray(Charsets.UTF_8)
                        val header = "HTTP/1.1 $code OK\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                        client.getOutputStream().apply { write(header.toByteArray()); write(bytes); flush() }
                    }
                } catch (_: SocketException) {
                    if (!socket.isClosed) throw IllegalStateException("test server closed unexpectedly")
                }
            }
        }.apply { isDaemon = true; start() }

        override fun close() { socket.close(); worker.join(5_000) }

        private fun line(input: InputStream): String {
            val bytes = ByteArrayOutputStream()
            while (true) {
                val next = input.read()
                if (next < 0 || next == 10) break
                if (next != 13) bytes.write(next)
            }
            return bytes.toString(Charsets.UTF_8)
        }
    }
}
