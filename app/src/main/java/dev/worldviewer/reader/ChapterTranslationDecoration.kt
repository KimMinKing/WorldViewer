package dev.worldviewer.reader

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/** Draws saved Korean text below source blocks without changing source text or hit-test offsets. */
class ChapterTranslationDecoration(private val adapter: TextBlockAdapter) : RecyclerView.ItemDecoration() {
    private var chapter: SavedChapterTranslation? = null
    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val layouts = android.util.LruCache<String, StaticLayout>(16)

    fun show(value: SavedChapterTranslation?) { chapter = value; layouts.evictAll() }

    private fun translation(block: TextBlock): String? = chapterTranslationForBlock(chapter, block)

    private fun layout(view: View, text: String, availableWidth: Int): StaticLayout {
        val source = view as? android.widget.TextView
        val width = (availableWidth - view.paddingLeft - view.paddingRight).coerceAtLeast(1)
        val key = "$width:${source?.paint?.textSize}:${source?.currentTextColor}:${source?.typeface?.hashCode()}:${text.hashCode()}"
        layouts.get(key)?.let { return it }
        paint.set(source?.paint ?: Paint())
        paint.isAntiAlias = true
        paint.textSize = (source?.paint?.textSize ?: 38f) * 0.94f
        paint.color = source?.currentTextColor ?: android.graphics.Color.DKGRAY
        return StaticLayout.Builder.obtain(text, 0, text.length, TextPaint(paint), width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true)
            .setLineSpacing(2f * view.resources.displayMetrics.density, 1.06f).build()
            .also { layouts.put(key, it) }
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val block = adapter.blockAtOrNull(position) ?: return
        val text = translation(block) ?: return
        val paragraphGap = (view as? android.widget.TextView)?.let { source ->
            (trailingLineBreakCount(block.text) * source.paint.fontSpacing * 0.94f).toInt()
        } ?: 0
        outRect.bottom = layout(view, text, parent.width - parent.paddingLeft - parent.paddingRight).height +
            (view.resources.displayMetrics.density * 20).toInt() + paragraphGap
    }

    override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION) continue
            val block = adapter.blockAtOrNull(position) ?: continue
            val text = translation(block) ?: continue
            val layout = layout(child, text, child.width)
            canvas.save()
            canvas.translate(child.left + child.paddingLeft.toFloat(), child.bottom + 8f * child.resources.displayMetrics.density)
            layout.draw(canvas)
            canvas.restore()
        }
    }
}
