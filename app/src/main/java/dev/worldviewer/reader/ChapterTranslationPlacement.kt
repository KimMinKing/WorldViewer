package dev.worldviewer.reader

/** Put a translated section after the source block that contains its final character. */
fun chapterTranslationForBlock(value: SavedChapterTranslation?, block: TextBlock): String? {
    value ?: return null
    var end = value.startUtf16
    val matches = value.sections.mapNotNull { section ->
        end += section.source.length
        if (end > block.startUtf16 && end <= block.endUtf16) section.translation else null
    }
    return matches.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
}
