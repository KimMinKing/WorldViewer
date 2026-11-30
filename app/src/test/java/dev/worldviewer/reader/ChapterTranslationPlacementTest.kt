package dev.worldviewer.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterTranslationPlacementTest {
    @Test fun `translated section appears once near the beginning of its source`() {
        val chapter = SavedChapterTranslation("a".repeat(64), 10, 16, "第一章", 1, 1, 1,
            listOf(SavedChapterTranslation.Section("天地玄", "천지현"),
                SavedChapterTranslation.Section("黄宇宙", "황우주")))
        assertNull(chapterTranslationForBlock(chapter, TextBlock(0, 10, "天地")))
        assertEquals("천지현", chapterTranslationForBlock(chapter, TextBlock(1, 12, "玄黄")))
        assertEquals("황우주", chapterTranslationForBlock(chapter, TextBlock(2, 14, "宇宙")))
    }

    @Test fun `paragraph breaks follow Korean without changing source anchors`() {
        val source = "甲。\r\n\r\n乙。"
        val first = TextBlock(0, 0, "甲。")
        val breaks = TextBlock(1, 2, "\r\n\r\n")
        val second = TextBlock(2, 6, "乙。")
        val chapter = SavedChapterTranslation("a".repeat(64), 0, source.length, "제1장", 1, 1, 1,
            listOf(SavedChapterTranslation.Section("甲。\r\n\r\n", "갑"),
                SavedChapterTranslation.Section("乙。", "을")))

        assertEquals(source, listOf(first, breaks, second).joinToString("") { it.text })
        assertEquals("갑", chapterTranslationForBlock(chapter, first))
        assertNull(chapterTranslationForBlock(chapter, breaks))
        assertEquals("을", chapterTranslationForBlock(chapter, second))
        assertEquals("甲。", visibleSourceText(TextBlock(3, 0, "甲。\r\n\r\n"), true))
        assertEquals("甲。\r\n\r\n", visibleSourceText(TextBlock(3, 0, "甲。\r\n\r\n"), false))
        assertEquals(2, trailingLineBreakCount("甲。\r\n\r\n"))
        assertEquals(1, trailingLineBreakCount("甲。\n"))
        assertEquals(0, trailingLineBreakCount("甲。"))
    }
}
