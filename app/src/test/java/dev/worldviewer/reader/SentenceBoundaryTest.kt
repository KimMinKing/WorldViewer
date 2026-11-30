package dev.worldviewer.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class SentenceBoundaryTest {
    @Test fun `keeps punctuation quotes and line breaks with the sentence`() {
        val text = "他说：‘走吧。’\n下一句？末尾"
        assertEquals("他说：‘走吧。’\n".length, SentenceBoundary.firstEnd(text, 0, text.length))
        assertEquals("他说：‘走吧。’\n下一句？".length,
            SentenceBoundary.firstEnd(text, "他说：‘走吧。’\n".length, text.length))
    }
}
