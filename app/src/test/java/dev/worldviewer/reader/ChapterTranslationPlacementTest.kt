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
}
