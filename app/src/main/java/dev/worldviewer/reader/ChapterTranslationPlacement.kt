package dev.worldviewer.reader

/** Put each saved section below the source block containing its final character. */
fun chapterTranslationForBlock(value: SavedChapterTranslation?, block: TextBlock): String? {
    value ?: return null
    var start = value.startUtf16
    val matches = value.sections.mapNotNull { section ->
        val lastVisible = section.source.indexOfLast { it != '\r' && it != '\n' }
        val anchor = start + (lastVisible.takeIf { it >= 0 } ?: (section.source.length - 1))
        start += section.source.length
        if (anchor >= block.startUtf16 && anchor < block.endUtf16) section.translation else null
    }
    return matches.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
}
