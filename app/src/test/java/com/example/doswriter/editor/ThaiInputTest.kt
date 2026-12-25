package com.example.doswriter.editor

import android.view.inputmethod.EditorInfo
import com.example.doswriter.model.EditorBuffer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThaiInputTest {
    @Test fun composeCommitSelectAndReplace() {
        val view = EditorView(RuntimeEnvironment.getApplication())
        try {
            val buffer = EditorBuffer(1)
            view.setBuffer(buffer)
            assertNull(view.onCreateInputConnection(EditorInfo()))
            view.androidKeyboard = true
            view.allowIme = { true }
            val info = EditorInfo()
            val ime = checkNotNull(view.onCreateInputConnection(info))
            assertEquals(0, info.initialSelStart)
            assertTrue(ime.setComposingText("น", 1))
            assertTrue(ime.setComposingText("น้", 1))
            assertTrue(ime.commitText("น้ำ", 1))
            assertEquals("น้ำ", buffer.getCleanText())
            assertEquals("น้ำ", ime.getTextBeforeCursor(12, 0).toString())
            assertTrue(ime.setSelection(0, 3))
            assertTrue(ime.commitText("กิ้ง", 1))
            assertTrue(ime.deleteSurroundingText(1, 0))
            assertEquals("กิ้", buffer.getCleanText())
            assertTrue(ime.commitText("ง A", 1))
            assertEquals("กิ้ง A", buffer.getCleanText())
            view.allowIme = { false }
            assertFalse(ime.commitText("X", 1))
            assertEquals("กิ้ง A", buffer.getCleanText())
        } finally {
            view.renderThread?.quit()
        }
    }

    @Test fun layoutWrapsOnlyBetweenCells() {
        val view = EditorView(RuntimeEnvironment.getApplication())
        try {
            val buffer = EditorBuffer(1)
            buffer.sideMargin = 0f
            buffer.showMargins = false
            buffer.insert("กิ้น้ำ")
            view.setBuffer(buffer)
            val text = buffer.getText()
            val start = buffer.prefix.length
            assertEquals(0f, view.cellWidth(text, start + 1), 0f)
            val w = view.cellWidth(text, start)
            assertTrue(w > 0f)
            view.layout(0, 0, kotlin.math.ceil(w).toInt(), 800)
            view.recalculateLayout()
            assertEquals(listOf(start, start + 3), view.visualLines.filter { it.start >= start }.map { it.start })
            val draws = mutableListOf<String>()
            val canvas = object : android.graphics.Canvas() {
                override fun drawText(text: String, x: Float, y: Float, paint: android.graphics.Paint) {
                    draws.add(text)
                }
            }
            view.renderDraw(canvas)
            assertEquals(listOf("กิ้", "น้ำ"), draws.filter { it.any { c -> c in 'ก'..'๛' } })
            val (x, y) = view.getCursorCoordinates(start)
            val center = y + view.textPaint.fontMetrics.top + view.lineHeight / 2
            assertEquals(start, view.getIndexAt(x + w * 0.2f, center))
            assertEquals(start + 3, view.getIndexAt(x + w * 0.8f, center))
        } finally {
            view.renderThread?.quit()
        }
    }
}
