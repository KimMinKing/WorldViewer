package dev.worldviewer.reader

/** Finds adjacent distinct EPUB chapter starts without changing the saved reading position. */
object EpubChapterNavigator {
    fun adjacent(chapters: List<EpubChapter>, currentUtf16: Int, direction: Int): EpubChapter? {
        require(direction == -1 || direction == 1)
        val starts = chapters.sortedBy(EpubChapter::utf16Offset)
            .distinctBy(EpubChapter::utf16Offset)
        if (direction > 0) return starts.firstOrNull { it.utf16Offset > currentUtf16 }
        val currentIndex = starts.indexOfLast { it.utf16Offset <= currentUtf16 }
        return starts.getOrNull(currentIndex - 1)
    }
}
