package com.example.doswriter.editor

import android.graphics.Canvas
import com.example.doswriter.model.*

private fun CharSequence.cellString(start: Int, end: Int): String =
    if (end == start + 1) this[start].toString()
    else buildString { for (i in start until end) append(this@cellString[i]) }

internal fun EditorView.cellWidth(text: CharSequence, i: Int): Float {
    if (!text[i].isThai()) return if (isMonospace) charWidth else textPaint.measureText(text[i].toString())
    if (text.continuesThai(i)) return 0f
    val natural = thaiPaint.measureText(text.cellString(i, text.cellEnd(i)))
    return if (isMonospace) maxOf(natural, charWidth) else natural
}

internal fun EditorView.spanWidth(text: CharSequence, start: Int, end: Int): Float {
    var width = 0f
    for (i in start until end) width += cellWidth(text, i)
    return width
}

internal fun EditorView.drawCell(canvas: Canvas, text: CharSequence, i: Int, x: Float, y: Float) {
    val paint = if (text[i].isThai()) thaiPaint.apply { color = textPaint.color } else textPaint
    canvas.drawText(text.cellString(i, text.cellEnd(i)), x, y, paint)
}
