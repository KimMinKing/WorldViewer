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

    @Test fun `replacing one chapter keeps the newest result and other chapters`() {
        val directory = Files.createTempDirectory("wv-chapter-replace").toFile()
        val store = SavedChapterTranslationStore(directory)
        val previous = store.save(chapter())
        val other = store.save(chapter().copy(startUtf16 = 200, endUtf16 = 204))
        val newest = chapter().copy(createdAtEpochMillis = 2000L)
        val kept = store.save(newest)

        assertEquals(1, store.removeOlderVersionsOf(newest, kept))
        assertTrue(!previous.exists())
        assertTrue(kept.exists())
        assertTrue(other.exists())
        assertEquals(2, store.list(document).size)
    }

    @Test fun `translation library includes books removed from the catalog`() {
        val directory = Files.createTempDirectory("wv-chapter-library").toFile()
        val store = SavedChapterTranslationStore(directory)
        store.save(chapter())
        store.save(chapter().copy(documentSha256 = "b".repeat(64)))
        directory.resolve("unrelated.translation").writeText("ignored")

        assertEquals(listOf(document, "b".repeat(64)), store.documentIdsWithSavedTranslations())
    }
}
