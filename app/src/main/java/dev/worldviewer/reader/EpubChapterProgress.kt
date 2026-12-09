package dev.worldviewer.reader

/** Maps a visible UTF-16 position to a chapter using only cached EPUB metadata. */
class EpubChapterProgress(chapters: List<EpubChapter>, private val documentLength: Int) {
    private val starts = chapters.asSequence()
        .filter { it.utf16Offset in 0 until documentLength }
        .sortedBy(EpubChapter::utf16Offset)
        .distinctBy(EpubChapter::utf16Offset)
        .toList()

    data class Position(val title: String, val progressTenths: Int)

    fun atOffset(utf16Offset: Int): Position? {
        if (starts.isEmpty()) return null
        val offset = utf16Offset.coerceIn(0, documentLength - 1)
        var low = 0
        var high = starts.lastIndex
        var current = -1
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (starts[middle].utf16Offset <= offset) {
                current = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        if (current < 0) return null
        val chapter = starts[current]
        val end = starts.getOrNull(current + 1)?.utf16Offset ?: documentLength
        return Position(chapter.title, ReadingProgress.fromOffset(offset - chapter.utf16Offset,
            end - chapter.utf16Offset))
    }

    val distinctChapterCount: Int get() = starts.size
}
