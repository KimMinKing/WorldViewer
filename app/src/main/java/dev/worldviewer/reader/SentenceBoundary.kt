package dev.worldviewer.reader

/** Source-preserving boundary used by both chapter requests and reader blocks. */
object SentenceBoundary {
    fun firstEnd(text: CharSequence, start: Int, limit: Int): Int? {
        require(start in 0..text.length && limit in start..text.length)
        for (index in start until limit) {
            val ch = text[index]
            if (ch != '。' && ch != '！' && ch != '？' && ch != '!' && ch != '?' &&
                ch != '.' && ch != '\n' && ch != '\r') continue
            var end = index + 1
            while (end < text.length && end < limit && (text[end] == '”' || text[end] == '’' ||
                    text[end] == '」' || text[end] == '』' || text[end] == '"' || text[end] == '\'')) end++
            while (end < text.length && end < limit && (text[end] == '\n' || text[end] == '\r')) end++
            return end
        }
        return null
    }
}
