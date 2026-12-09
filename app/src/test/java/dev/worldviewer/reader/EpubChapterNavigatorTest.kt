package dev.worldviewer.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpubChapterNavigatorTest {
    private val chapters = listOf(
        EpubChapter("첫째", 0), EpubChapter("둘째", 100),
        EpubChapter("둘째 중복", 100), EpubChapter("셋째", 200),
    )

    @Test fun nextSkipsDuplicateStartsAndStopsAtEnd() {
        assertEquals("둘째", EpubChapterNavigator.adjacent(chapters, 50, 1)?.title)
        assertEquals("셋째", EpubChapterNavigator.adjacent(chapters, 100, 1)?.title)
        assertNull(EpubChapterNavigator.adjacent(chapters, 250, 1))
    }

    @Test fun previousGoesToPriorChapterEvenFromMiddleOfCurrentChapter() {
        assertEquals("첫째", EpubChapterNavigator.adjacent(chapters, 150, -1)?.title)
        assertEquals("둘째", EpubChapterNavigator.adjacent(chapters, 200, -1)?.title)
        assertNull(EpubChapterNavigator.adjacent(chapters, 50, -1))
    }
}
