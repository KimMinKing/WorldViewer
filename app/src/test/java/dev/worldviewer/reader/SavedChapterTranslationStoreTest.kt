package dev.worldviewer.reader

import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedChapterTranslationStoreTest {
    private val document = "a".repeat(64)
    private fun chapter() = SavedChapterTranslation(
        document, 100, 104, "第一章", 1234L, 20, 30,
        listOf(SavedChapterTranslation.Section("天地", "천지"),
            SavedChapterTranslation.Section("玄黄", "현황")),
    )

    @Test fun `chapter survives reopen and repeated translations remain separate`() {
        val directory = Files.createTempDirectory("wv-chapter-translation").toFile()
        val store = SavedChapterTranslationStore(directory)
        val first = store.save(chapter())
        val second = store.save(chapter().copy(createdAtEpochMillis = 2000L))
        assertEquals(chapter(), SavedChapterTranslationStore(directory).load(first))
        assertEquals(listOf(2000L, 1234L), SavedChapterTranslationStore(directory).list(document)
            .map(SavedChapterTranslation::createdAtEpochMillis))
        assertTrue(first != second)
    }

    @Test fun `corrupt result is rejected without changing saved bytes`() {
        val directory = Files.createTempDirectory("wv-chapter-corrupt").toFile()
        val store = SavedChapterTranslationStore(directory)
        val file = store.save(chapter())
        val corrupt = file.readBytes() + byteArrayOf(1)
        file.writeBytes(corrupt)
        assertThrows(TxtImportException::class.java) { store.load(file) }
        assertTrue(corrupt.contentEquals(file.readBytes()))
    }
}
