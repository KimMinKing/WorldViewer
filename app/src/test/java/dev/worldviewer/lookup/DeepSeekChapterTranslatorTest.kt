package dev.worldviewer.lookup

import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepSeekChapterTranslatorTest {
    @Test fun `sentence batches keep order and accumulate usage`() {
        var requests = 0
        val translator = DeepSeekChapterTranslator { _, payload ->
            requests++
            val input = JSONArray(JSONObject(payload).getJSONArray("messages").getJSONObject(1).getString("content"))
            JSONObject().put("choices", JSONArray().put(JSONObject()
                .put("finish_reason", "stop")
                .put("message", JSONObject().put("content", JSONObject()
                    .put("translations", JSONArray().apply { repeat(input.length()) { put("번역 ${requests}") } })
                    .toString()))))
                .put("usage", JSONObject().put("prompt_tokens", 2).put("completion_tokens", 3))
                .toString()
        }
        val result = translator.translate("key", "甲。".repeat(35))
        assertEquals(2, requests)
        assertEquals(35, result.sections.size)
        assertEquals("번역 1", result.sections.first().translation)
        assertEquals("번역 2", result.sections.last().translation)
        assertEquals(4, result.inputTokens)
        assertEquals(6, result.outputTokens)
    }

    @Test fun `chapter sections preserve all characters and reject oversized source`() {
        val source = "第一章\n" + "第一段。\n".repeat(180) + "末尾😀"
        val sections = DeepSeekChapterTranslator.sections(source)
        assertEquals(source, sections.joinToString(""))
        assertTrue(sections.size > 1)
        assertTrue(sections.all { it.length <= 240 })
        assertEquals(listOf("第一章\n", "第一段。\n", "下一句！", "末尾"),
            DeepSeekChapterTranslator.sections("第一章\n第一段。\n下一句！末尾"))
        assertThrows(IllegalArgumentException::class.java) {
            DeepSeekChapterTranslator.sections("中".repeat(DeepSeekChapterTranslator.MAX_CHAPTER_UTF16 + 1))
        }
    }

    @Test fun `request sends one chapter with disabled thinking and pairs all returned sections`() {
        var authorization = ""
        var request = JSONObject()
        val translator = DeepSeekChapterTranslator { key, payload ->
            authorization = key
            request = JSONObject(payload)
            """{"choices":[{"finish_reason":"stop","message":{"content":"{\"translations\":[\"안녕\"]}"}}],"usage":{"prompt_tokens":12,"completion_tokens":3}}"""
        }
            val result = translator.translate("test-secret", "你好")
            assertEquals("test-secret", authorization)
            assertEquals("deepseek-flash", request.getString("model"))
            assertEquals("disabled", request.getJSONObject("thinking").getString("type"))
            assertTrue(request.getJSONArray("messages").getJSONObject(0).getString("content").contains("Example JSON:"))
            assertEquals("你好", result.sections.single().source)
            assertEquals("안녕", result.sections.single().translation)
            assertEquals(12, result.inputTokens)
            assertEquals(3, result.outputTokens)
    }

    @Test fun `truncated or missing translations are rejected`() {
        val truncated = DeepSeekChapterTranslator { _, _ ->
            """{"choices":[{"finish_reason":"length","message":{"content":"{}"}}]}"""
        }
        assertThrows(IllegalStateException::class.java) { truncated.translate("key", "你好") }
        val missing = DeepSeekChapterTranslator { _, _ ->
            """{"choices":[{"finish_reason":"stop","message":{"content":"{\"translations\":[]}"}}]}"""
        }
        assertThrows(IllegalStateException::class.java) { missing.translate("key", "你好") }
        val blank = DeepSeekChapterTranslator { _, _ ->
            """{"choices":[{"finish_reason":"stop","message":{"content":"   "}}]}"""
        }
        assertTrue(assertThrows(IllegalStateException::class.java) { blank.translate("key", "你好") }
            .message!!.contains("응답이 비어"))
    }

    @Test fun `cancellation prevents queued work and discards late response`() {
        var calls = 0
        val queued = DeepSeekChapterTranslator { _, _ -> calls++; "" }
        queued.cancel()
        assertThrows(IllegalStateException::class.java) { queued.translate("key", "你好") }
        assertEquals(0, calls)

        lateinit var active: DeepSeekChapterTranslator
        active = DeepSeekChapterTranslator { _, _ ->
            active.cancel()
            """{"choices":[{"finish_reason":"stop","message":{"content":"{\"translations\":[\"안녕\"]}"}}]}"""
        }
        assertThrows(IllegalStateException::class.java) { active.translate("key", "你好") }
    }
}
