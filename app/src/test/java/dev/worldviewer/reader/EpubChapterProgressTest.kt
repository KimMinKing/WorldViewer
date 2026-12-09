package dev.worldviewer.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpubChapterProgressTest {
    @Test fun followsChapterBoundariesAndSkipsDuplicateStarts() {
        val progress = EpubChapterProgress(listOf(
            EpubChapter("첫째", 10), EpubChapter("둘째", 100),
            EpubChapter("중복", 100), EpubChapter("셋째", 200),
        ), 300)
        assertEquals(3, progress.distinctChapterCount)
        assertNull(progress.atOffset(9))
        assertEquals(EpubChapterProgress.Position("첫째", 0), progress.atOffset(10))
        assertEquals(EpubChapterProgress.Position("둘째", 0), progress.atOffset(100))
        assertEquals(EpubChapterProgress.Position("둘째", 505), progress.atOffset(150))
        assertEquals(EpubChapterProgress.Position("셋째", 0), progress.atOffset(200))
        assertEquals(EpubChapterProgress.Position("셋째", 1000), progress.atOffset(299))
    }

    @Test fun emptyOrInvalidChaptersDoNotShowProgress() {
        assertNull(EpubChapterProgress(emptyList(), 100).atOffset(0))
        assertNull(EpubChapterProgress(listOf(EpubChapter("범위 밖", 100)), 100).atOffset(0))
    }
}
