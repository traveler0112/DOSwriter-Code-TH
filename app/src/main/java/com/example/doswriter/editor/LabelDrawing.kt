package com.example.doswriter.editor

import android.graphics.Canvas
import android.graphics.Paint

/** Fit labels inside the DOS panel without moving rows or changing touch targets. */
internal fun Canvas.drawLabel(label: String, x: Float, y: Float, paint: Paint) {
    val oldSize = paint.textSize
    val available = if (paint.textAlign == Paint.Align.CENTER) width * 0.76f else width * 0.9f - x
    val measured = paint.measureText(label)
    if (available > 0 && measured > available) paint.textSize *= available / measured
    try {
        drawText(label, x, y, paint)
    } finally {
        paint.textSize = oldSize
    }
}
