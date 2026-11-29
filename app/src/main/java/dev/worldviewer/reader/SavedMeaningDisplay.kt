package dev.worldviewer.reader

data class SavedMeaningDisplay(
    val startUtf16: Int,
    val endUtf16: Int,
    val label: String?,
)

data class MeaningAnchor(val line: Int, val sourceX: Float, val label: String, val width: Float)

data class MeaningPlacement(val line: Int, val x: Float, val width: Float, val lane: Int, val label: String)

/** Reuse a lane whenever labels on the same source line do not overlap. */
fun layoutMeaningAnchors(anchors: List<MeaningAnchor>, left: Float, right: Float): List<MeaningPlacement> {
    val placements = arrayOfNulls<MeaningPlacement>(anchors.size)
    anchors.withIndex().groupBy { it.value.line }.values.forEach { sameLine ->
        val ordered = sameLine.sortedBy { it.value.sourceX }
        val laneEnds = mutableListOf<Float>()
        ordered.forEach { indexed ->
            val x = indexed.value.sourceX.coerceIn(left, right)
            val width = indexed.value.width.coerceIn(0f, (right - x).coerceAtLeast(0f))
            val lane = laneEnds.indexOfFirst { it + 4f <= x }.takeIf { it >= 0 } ?: laneEnds.size
            if (lane == laneEnds.size) laneEnds.add(x + width) else laneEnds[lane] = x + width
            placements[indexed.index] = MeaningPlacement(
                indexed.value.line, x, width, lane,
                indexed.value.label,
            )
        }
    }
    return placements.filterNotNull()
}

private val MEANING_WHITESPACE = Regex("\\s+")

/** Keep every saved range marked, and preview short selections between source lines. */
fun savedMeaningDisplays(meanings: List<UserMeaning>): List<SavedMeaningDisplay> =
    meanings.asSequence()
        .filter { it.scope == MeaningScope.RANGE }
        .groupBy { requireNotNull(it.rangeStartUtf16) to requireNotNull(it.rangeEndUtf16) }
        .map { (range, values) ->
            val first = values.minWith(compareBy<UserMeaning> { it.createdAtEpochMillis }.thenBy { it.id })
            val source = first.sourceText
            val inlineSelection = source.codePointCount(0, source.length) in 1..16 &&
                '\n' !in source && '\r' !in source
            val label = if (inlineSelection) {
                val distinctMeanings = values.map(UserMeaning::meaning).distinct()
                first.meaning.replace(MEANING_WHITESPACE, " ").trim() +
                    if (distinctMeanings.size > 1) " +${distinctMeanings.size - 1}" else ""
            } else null
            SavedMeaningDisplay(range.first, range.second, label)
        }
        .sortedWith(compareBy(SavedMeaningDisplay::startUtf16).thenBy(SavedMeaningDisplay::endUtf16))
