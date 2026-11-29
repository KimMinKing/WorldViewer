package dev.worldviewer.backup

import dev.worldviewer.lookup.AzureTranslatorCredentials
import dev.worldviewer.lookup.AzureUsageStore
import dev.worldviewer.reader.AnnotationType
import dev.worldviewer.reader.BookCatalog
import dev.worldviewer.reader.BookCatalogEntry
import dev.worldviewer.reader.BookCatalogStore
import dev.worldviewer.reader.ImportMetadata
import dev.worldviewer.reader.ImportMetadataStore
import dev.worldviewer.reader.ImportedText
import dev.worldviewer.reader.MeaningScope
import dev.worldviewer.reader.ReadingPosition
import dev.worldviewer.reader.ReadingPositionStore
import dev.worldviewer.reader.ReaderStylePreferences
import dev.worldviewer.reader.ReaderStyleStore
import dev.worldviewer.reader.SavedChapterTranslation
import dev.worldviewer.reader.SavedChapterTranslationStore
import dev.worldviewer.reader.ReadingTimeKey
import dev.worldviewer.reader.ReadingTimeStore
import dev.worldviewer.reader.UserAnnotation
import dev.worldviewer.reader.UserAnnotationStore
import dev.worldviewer.reader.UserMeaning
import dev.worldviewer.reader.UserMeaningStore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

class WorldViewerRestoreTest {
    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun `saved chapter translation survives backup restore without original book`() {
        val source = temporary.newFolder("chapter-translation-source")
        val document = "a".repeat(64)
        val chapter = SavedChapterTranslation(document, 10, 12, "第一章", 100L, 12, 20,
            listOf(SavedChapterTranslation.Section("天地", "천지")))
        SavedChapterTranslationStore(File(source, "chapter-translations")).save(chapter)
        val archive = temporary.newFile("chapter-translation.wvb")
        val preview = WorldViewerBackup(source).create(archive, false, 1)
        assertTrue(preview.entries.any { it.category == BackupCategory.CHAPTER_TRANSLATION })
        val target = temporary.newFolder("chapter-translation-target")
        WorldViewerRestore(target).restore(archive, RestoreConflictPolicy.REPLACE_EXISTING)
        assertEquals(listOf(chapter), SavedChapterTranslationStore(File(target, "chapter-translations")).list(document))
    }

    @Test
    fun `Azure usage record survives backup restore and conflict policy`() {
        val source = temporary.newFolder("azure-source")
        val credentials = AzureTranslatorCredentials("backup-key", "koreacentral")
        val at = 1_760_000_000_000L
        AzureUsageStore(File(source, "azure-usage")).record(credentials, 123, at)
        val archive = temporary.newFile("azure-usage.wvb")
        val preview = WorldViewerBackup(source).create(archive, false, at)
        assertTrue(preview.entries.any { it.category == BackupCategory.AZURE_USAGE })
        val target = temporary.newFolder("azure-target")
        val restored = AzureUsageStore(File(target, "azure-usage"))
        val restore = WorldViewerRestore(target)
        restore.restore(archive, RestoreConflictPolicy.KEEP_EXISTING)
        assertEquals(123L, restored.summary(credentials, at).characters)
        restored.record(credentials, 5, at)
        restore.restore(archive, RestoreConflictPolicy.KEEP_EXISTING)
        assertEquals(128L, restored.summary(credentials, at).characters)
        restore.restore(archive, RestoreConflictPolicy.REPLACE_EXISTING)
        assertEquals(123L, restored.summary(credentials, at).characters)
    }

    @Test
    fun `reading controls survive backup restore and respect existing settings`() {
        val source = temporary.newFolder("volume-source")
        val sourceSettings = ReaderStylePreferences(volumeKeysTurnPages = true, animatePageTurns = true,
            topTapPercent = 20, bottomTapPercent = 30)
        ReaderStyleStore(File(source, "reader-styles")).save(sourceSettings)
        val archive = temporary.newFile("volume-restore.wvb")
        WorldViewerBackup(source).create(archive, includeOriginalTexts = false, createdAtEpochMillis = 1)
        val target = temporary.newFolder("volume-target")
        val targetStore = ReaderStyleStore(File(target, "reader-styles"))
        targetStore.save(ReaderStylePreferences())
        val restore = WorldViewerRestore(target)

        restore.restore(archive, RestoreConflictPolicy.KEEP_EXISTING)
        assertEquals(false, targetStore.load()?.volumeKeysTurnPages)
        assertEquals(false, targetStore.load()?.animatePageTurns)
        restore.restore(archive, RestoreConflictPolicy.REPLACE_EXISTING)
        assertEquals(sourceSettings, targetStore.load())
    }

    @Test
    fun `reading font survives backup restore and respects conflicts`() {
        val source = temporary.newFolder("font-source")
        val sourceFont = File(source, "reader-font/reading.font").apply {
            parentFile!!.mkdirs()
            writeBytes(byteArrayOf(0, 1, 0, 0) + ByteArray(12) { 1 })
        }
        val archive = temporary.newFile("font-restore.wvb")
        WorldViewerBackup(source).create(archive, includeOriginalTexts = false, createdAtEpochMillis = 1)
        val target = temporary.newFolder("font-target")
        val restoredFont = File(target, "reader-font/reading.font")
        val restore = WorldViewerRestore(target)

        restore.restore(archive, RestoreConflictPolicy.KEEP_EXISTING)
        assertArrayEquals(sourceFont.readBytes(), restoredFont.readBytes())

        val changed = byteArrayOf(0, 1, 0, 0) + ByteArray(12) { 2 }
        restoredFont.writeBytes(changed)
        restore.restore(archive, RestoreConflictPolicy.KEEP_EXISTING)
        assertArrayEquals(changed, restoredFont.readBytes())
        restore.restore(archive, RestoreConflictPolicy.REPLACE_EXISTING)
        assertArrayEquals(sourceFont.readBytes(), restoredFont.readBytes())
    }

    @Test
    fun `reading time survives backup restore and conflicts keep current data`() {
        val source = dataRoot("source-time", meaning = "강호")
        val key = ReadingTimeKey("a".repeat(64), 20_000)
        ReadingTimeStore(File(source, "reading-time")).save(mapOf(key to 90_000L))
        val archive = temporary.newFile("time.wvb")
        val backup = WorldViewerBackup(source)
        backup.create(archive, includeOriginalTexts = false, createdAtEpochMillis = 1)
        assertTrue(backup.inspect(archive).entries.any { it.category == BackupCategory.READING_TIME })
        val target = temporary.newFolder("target-time")
        val timeStore = ReadingTimeStore(File(target, "reading-time"))
        timeStore.save(mapOf(key to 30_000L))

        WorldViewerRestore(target).restore(archive, RestoreConflictPolicy.KEEP_EXISTING)
        assertEquals(30_000L, timeStore.load()?.get(key))
        WorldViewerRestore(target).restore(archive, RestoreConflictPolicy.REPLACE_EXISTING)
        assertEquals(90_000L, timeStore.load()?.get(key))
    }

    @Test
    fun `new data restores after preview`() {
        val source = dataRoot("source", meaning = "강호")
        val backupFile = temporary.newFile("backup.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 1)
        val target = temporary.newFolder("target")
        val restore = WorldViewerRestore(target)

        val preview = restore.preview(backupFile)
        val result = restore.restore(backupFile, RestoreConflictPolicy.REPLACE_EXISTING)

        assertEquals(2, preview.newPaths.size)
        assertTrue(preview.conflicts.isEmpty())
        assertEquals(preview.newPaths, result.appliedPaths)
        assertEquals("강호", UserMeaningStore(File(target, "user-meanings")).load().single().meaning)
        assertEquals("메모", UserAnnotationStore(File(target, "user-annotations")).load().single().note)
    }

    @Test
    fun `keep existing skips conflicts while replace installs backup`() {
        val source = dataRoot("source-policy", meaning = "백업 뜻")
        val backupFile = temporary.newFile("policy.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 2)
        val target = dataRoot("target-policy", meaning = "현재 뜻")
        val restore = WorldViewerRestore(target)

        val preview = restore.preview(backupFile)
        assertEquals(listOf("user-meanings/user-meanings.dat"), preview.conflicts.map { it.relativePath })
        restore.restore(backupFile, RestoreConflictPolicy.KEEP_EXISTING)
        assertEquals("현재 뜻", UserMeaningStore(File(target, "user-meanings")).load().single().meaning)

        restore.restore(backupFile, RestoreConflictPolicy.REPLACE_EXISTING)
        assertEquals("백업 뜻", UserMeaningStore(File(target, "user-meanings")).load().single().meaning)
    }

    @Test
    fun `fail policy changes nothing when conflicts exist`() {
        val source = dataRoot("source-fail", meaning = "백업")
        val backupFile = temporary.newFile("fail-conflict.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 3)
        val target = dataRoot("target-fail", meaning = "현재")
        val before = snapshot(target)

        assertThrows(BackupFormatException::class.java) {
            WorldViewerRestore(target).restore(backupFile, RestoreConflictPolicy.FAIL_ON_CONFLICT)
        }

        assertSnapshot(before, target)
    }

    @Test
    fun `insufficient temporary space changes no current data`() {
        val source = dataRoot("source-space", meaning = "백업")
        val backupFile = temporary.newFile("space.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 10)
        val target = dataRoot("target-space", meaning = "현재")
        val before = snapshot(target)
        val restore = WorldViewerRestore(target, availableBytes = { 0L })

        val error = assertThrows(BackupFormatException::class.java) {
            restore.restore(backupFile, RestoreConflictPolicy.REPLACE_EXISTING)
        }

        assertTrue(error.message.orEmpty().contains("공간"))
        assertSnapshot(before, target)
        assertTrue(requireNotNull(target.parentFile).listFiles().orEmpty().none {
            it.name.startsWith("worldviewer-restore-working-") || it.name == "worldviewer-restore-transaction"
        })
    }

    @Test
    fun `data changed after preview requires another confirmation`() {
        val source = dataRoot("source-stale-preview", meaning = "백업")
        val backupFile = temporary.newFile("stale-preview.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 9)
        val target = dataRoot("target-stale-preview", meaning = "미리보기 당시")
        val restore = WorldViewerRestore(target)
        val preview = restore.preview(backupFile)
        UserMeaningStore(File(target, "user-meanings")).save(
            UserMeaningStore(File(target, "user-meanings")).load().map { it.copy(meaning = "확인 뒤 변경") },
        )
        val changed = snapshot(target)

        assertThrows(BackupFormatException::class.java) {
            restore.restore(backupFile, RestoreConflictPolicy.REPLACE_EXISTING, preview)
        }

        assertSnapshot(changed, target)
    }

    @Test
    fun `interrupted replacement rolls back files already installed`() {
        val source = dataRoot("source-rollback", meaning = "백업")
        val backupFile = temporary.newFile("rollback.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 4)
        val target = dataRoot("target-rollback", meaning = "현재")
        File(target, "user-annotations").deleteRecursively()
        dataRootAnnotations(target, note = "현재 메모")
        val before = snapshot(target)

        assertThrows(BackupFormatException::class.java) {
            WorldViewerRestore(target).restoreWithHook(
                backupFile,
                RestoreConflictPolicy.REPLACE_EXISTING,
            ) { _, index ->
                if (index == 1) throw IllegalStateException("fixture interruption")
            }
        }

        assertSnapshot(before, target)
    }

    @Test
    fun `process death during commit is recovered on next startup`() {
        val source = dataRoot("source-process-death", meaning = "백업")
        val backupFile = temporary.newFile("process-death.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 8)
        val target = dataRoot("target-process-death", meaning = "현재")
        File(target, "user-annotations").deleteRecursively()
        dataRootAnnotations(target, note = "현재 메모")
        val before = snapshot(target)

        assertThrows(SimulatedProcessDeath::class.java) {
            WorldViewerRestore(target).restoreWithHook(
                backupFile,
                RestoreConflictPolicy.REPLACE_EXISTING,
            ) { _, index ->
                if (index == 1) throw SimulatedProcessDeath()
            }
        }

        val nextStartup = WorldViewerRestore(target)
        assertTrue(nextStartup.recoverInterruptedRestore())
        assertSnapshot(before, target)
        assertTrue(!nextStartup.recoverInterruptedRestore())
    }

    @Test
    fun `malformed store is rejected before current data changes`() {
        val source = temporary.newFolder("source-malformed")
        File(source, "user-meanings").apply { mkdirs() }
            .resolve("user-meanings.dat").writeBytes(byteArrayOf(1, 2, 3))
        val backupFile = temporary.newFile("malformed.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 5)
        val target = dataRoot("target-malformed", meaning = "보존")
        val before = snapshot(target)

        assertThrows(BackupFormatException::class.java) {
            WorldViewerRestore(target).restore(backupFile, RestoreConflictPolicy.REPLACE_EXISTING)
        }

        assertSnapshot(before, target)
    }

    @Test
    fun `catalog without effective original is rejected`() {
        val source = temporary.newFolder("source-catalog")
        val missingHash = "a".repeat(64)
        BookCatalogStore(File(source, "library")).save(
            BookCatalog(
                currentBookId = missingHash,
                books = listOf(
                    BookCatalogEntry(
                        bookId = missingHash,
                        documentSha256 = missingHash,
                        storedName = "$missingHash.original",
                        displayName = "없는책.txt",
                        byteCount = 10,
                        encoding = "UTF-8",
                        addedAtEpochMillis = 1,
                        lastOpenedAtEpochMillis = 1,
                    ),
                ),
            ),
        )
        val backupFile = temporary.newFile("missing-original.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = false, createdAtEpochMillis = 6)
        val target = temporary.newFolder("target-catalog")

        val error = assertThrows(BackupFormatException::class.java) {
            WorldViewerRestore(target).restore(backupFile, RestoreConflictPolicy.REPLACE_EXISTING)
        }
        assertTrue(error.message.orEmpty().contains("원문"))
        assertTrue(target.walkTopDown().none { it.isFile })
    }

    @Test
    fun `original metadata catalog and reading position round trip exactly`() {
        val source = temporary.newFolder("source-round-trip")
        val originalBytes = "第一章\r\n江湖의 시작".toByteArray(Charsets.UTF_8)
        val documentHash = sha256(originalBytes)
        val storedName = "$documentHash.original"
        File(source, "imports/$storedName").apply {
            requireNotNull(parentFile).mkdirs()
            writeBytes(originalBytes)
        }
        val metadata = ImportMetadata(
            storedName = storedName,
            displayName = "무협.txt",
            sha256 = documentHash,
            byteCount = originalBytes.size.toLong(),
            encoding = "UTF-8",
        )
        val secondBytes = "第二章\n续篇".toByteArray(Charsets.UTF_8)
        val secondHash = sha256(secondBytes)
        val secondStoredName = "$secondHash.original"
        val secondOriginal = File(source, "imports/$secondStoredName").apply { writeBytes(secondBytes) }
        val position = ReadingPosition(
            documentSha256 = documentHash,
            blockIndex = 0,
            utf16Offset = 4,
            quoteBefore = "第一章",
            quoteAfter = "江湖",
        )
        ImportMetadataStore(File(source, "imports")).save(metadata)
        val catalogStore = BookCatalogStore(File(source, "library"))
        catalogStore.reconcileCurrent(metadata, 20)
        val catalog = catalogStore.addImported(
            ImportedText(secondOriginal, secondHash, secondBytes.size.toLong(), "UTF-8"),
            "하위/속편.txt",
            30,
        )
        ReadingPositionStore(File(source, "reading-positions")).save(position)
        val backupFile = temporary.newFile("round-trip.wvb")
        WorldViewerBackup(source).create(backupFile, includeOriginalTexts = true, createdAtEpochMillis = 7)
        val target = temporary.newFolder("target-round-trip")

        val result = WorldViewerRestore(target).restore(backupFile, RestoreConflictPolicy.REPLACE_EXISTING)

        assertEquals(5, result.appliedPaths.size)
        assertArrayEquals(originalBytes, File(target, "imports/$storedName").readBytes())
        assertArrayEquals(secondBytes, File(target, "imports/$secondStoredName").readBytes())
        assertEquals(metadata, ImportMetadataStore(File(target, "imports")).load())
        assertEquals(catalog, BookCatalogStore(File(target, "library")).load())
        assertEquals(position, ReadingPositionStore(File(target, "reading-positions")).load(documentHash))
    }

    private fun dataRoot(name: String, meaning: String): File {
        val root = temporary.newFolder(name)
        UserMeaningStore(File(root, "user-meanings")).save(
            listOf(
                UserMeaning(
                    id = "00000000-0000-0000-0000-000000000001",
                    sourceText = "江湖",
                    meaning = meaning,
                    scope = MeaningScope.GLOBAL,
                    documentSha256 = null,
                    rangeStartUtf16 = null,
                    rangeEndUtf16 = null,
                    createdAtEpochMillis = 1,
                    updatedAtEpochMillis = 1,
                ),
            ),
        )
        dataRootAnnotations(root, note = "메모")
        return root
    }

    private fun dataRootAnnotations(root: File, note: String) {
        UserAnnotationStore(File(root, "user-annotations")).save(
            listOf(
                UserAnnotation(
                    id = "00000000-0000-0000-0000-000000000002",
                    type = AnnotationType.NOTE,
                    documentSha256 = "b".repeat(64),
                    startUtf16 = 1,
                    endUtf16 = 2,
                    quoteBefore = "",
                    quoteSelected = "江",
                    quoteAfter = "湖",
                    note = note,
                    createdAtEpochMillis = 1,
                    updatedAtEpochMillis = 1,
                ),
            ),
        )
    }

    private fun snapshot(root: File): Map<String, ByteArray> = root.walkTopDown()
        .filter(File::isFile)
        .associate { it.relativeTo(root).invariantSeparatorsPath to it.readBytes() }

    private fun assertSnapshot(expected: Map<String, ByteArray>, root: File) {
        val actual = snapshot(root)
        assertEquals(expected.keys, actual.keys)
        expected.forEach { (path, bytes) -> assertArrayEquals(path, bytes, requireNotNull(actual[path])) }
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    private class SimulatedProcessDeath : Error()
}
