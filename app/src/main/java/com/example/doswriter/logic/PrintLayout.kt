package com.example.doswriter.logic

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.doswriter.model.isThai
import java.util.Locale

/** Keep shaping, line breaking and drawing on the same Android text layout. */
internal class PrintLayout(context: Context) {
    private val assets = context.applicationContext.assets
    private val sans by lazy { Typeface.createFromAsset(assets, "fonts/NotoSansThai.ttf") }
    private val serif by lazy { Typeface.createFromAsset(assets, "fonts/NotoSerifThai.ttf") }

    fun paint(text: CharSequence, source: Paint, serifFamily: Boolean = false) =
        TextPaint(source).apply {
            isAntiAlias = true
            isSubpixelText = true
            if (text.any { it.isThai() }) {
                textLocale = Locale("th", "TH")
                typeface = if (serifFamily) serif else sans
            }
        }

    fun layout(text: CharSequence, source: Paint, width: Int, serifFamily: Boolean = false): StaticLayout {
        val p = paint(text, source, serifFamily)
        return StaticLayout.Builder.obtain(text, 0, text.length, p, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .setLineSpacing(1f, 1.16f)
            .build()
    }
}

internal data class PrintSlice(val layout: StaticLayout, val first: Int, val limit: Int) {
    val top get() = layout.getLineTop(first)
    val height get() = layout.getLineTop(limit) - top
    val start get() = layout.getLineStart(first)
    val end get() = layout.getLineEnd(limit - 1)

    fun draw(canvas: Canvas, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.clipRect(0, 0, layout.width, height)
        canvas.translate(0f, -top.toFloat())
        layout.draw(canvas)
        canvas.restore()
    }
}

/** A short first page can already contain a header or previous Markdown blocks. */
internal fun StaticLayout.slices(pageHeight: Int, firstHeight: Int = pageHeight): List<PrintSlice> {
    require(pageHeight > 0)
    val result = mutableListOf<PrintSlice>()
    var first = 0
    var available = firstHeight
    while (first < lineCount) {
        var limit = first
        while (limit < lineCount && getLineBottom(limit) - getLineTop(first) <= available) limit++
        if (limit == first && available < pageHeight) {
            available = pageHeight
            continue
        }
        if (limit == first) limit++
        result.add(PrintSlice(this, first, limit))
        available = pageHeight
        first = limit
    }
    return result
}
