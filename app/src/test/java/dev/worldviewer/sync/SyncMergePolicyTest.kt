package dev.worldviewer.sync

import dev.worldviewer.reader.ReadingPosition
import dev.worldviewer.reader.SavedChapterTranslation
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncMergePolicyTest {
    private val document = "a".repeat(64)
    private val first = ReadingPosition(document, 4, 100, "앞", "뒤")
    private val second = first.copy(blockIndex = 5, utf16Offset = 130)

    @Test fun newerReadingLocationWinsButSameLocationIsNotReuploaded() {
        assertEquals(SyncAction.UPLOAD, SyncMergePolicy.position(first, null, 100, 0))
        assertEquals(SyncAction.DOWNLOAD, SyncMergePolicy.position(null, second, 0, 200))
        assertEquals(SyncAction.UPLOAD, SyncMergePolicy.position(first, second, 300, 200))
        assertEquals(SyncAction.DOWNLOAD, SyncMergePolicy.position(first, second, 100, 200))
        assertEquals(SyncAction.NONE, SyncMergePolicy.position(first, first, 300, 200))
    }

    @Test fun freshImportAtStartCannotOverwriteReadingProgress() {
        val start = ReadingPosition(document, 0, 0, "", "본문")
        assertEquals(SyncAction.DOWNLOAD, SyncMergePolicy.position(start, second, 300, 200))
        assertEquals(SyncAction.UPLOAD, SyncMergePolicy.position(second, start, 100, 200))
    }

    @Test fun olderTranslationNeverReplacesNewerLocalResult() {
        val old = SavedChapterTranslation(document, 0, 2, "제1장", 100, 1, 1,
            listOf(SavedChapterTranslation.Section("你好", "안녕")))
        val newer = old.copy(createdAtEpochMillis = 200, sections =
            listOf(SavedChapterTranslation.Section("你好", "안녕하세요")))
        assertEquals(SyncAction.DOWNLOAD, SyncMergePolicy.translation(null, old))
        assertEquals(SyncAction.UPLOAD, SyncMergePolicy.translation(old, null))
        assertEquals(SyncAction.DOWNLOAD, SyncMergePolicy.translation(old, newer))
        assertEquals(SyncAction.UPLOAD, SyncMergePolicy.translation(newer, old))
        assertEquals(SyncAction.NONE, SyncMergePolicy.translation(newer, newer))
        assertEquals(SyncAction.DOWNLOAD, SyncMergePolicy.translation(newer,
            newer.copy(sections = listOf(SavedChapterTranslation.Section("你好", "반가워요")))))
    }
}
