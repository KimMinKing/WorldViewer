package dev.worldviewer.reader

enum class ReaderTapAction { PREVIOUS_PAGE, TOGGLE_CONTROLS, NEXT_PAGE }

object ReaderTapZones {
    fun action(y: Float, height: Int, topPercent: Int = 40, bottomPercent: Int = 40): ReaderTapAction {
        if (height <= 0) return ReaderTapAction.TOGGLE_CONTROLS
        require(topPercent in 0..90 && bottomPercent in 0..90 && topPercent + bottomPercent <= 90)
        val fraction = (y / height).coerceIn(0f, 1f)
        return when {
            fraction < topPercent / 100f -> ReaderTapAction.PREVIOUS_PAGE
            fraction > 1f - bottomPercent / 100f -> ReaderTapAction.NEXT_PAGE
            else -> ReaderTapAction.TOGGLE_CONTROLS
        }
    }
}
