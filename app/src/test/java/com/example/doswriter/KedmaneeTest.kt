package com.example.doswriter

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import com.example.doswriter.editor.*
import com.example.doswriter.ui.loadKeyboardLayout
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KedmaneeTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test fun allPhysicalKeysHaveBothLevels() {
        val layout = app.assets.open("layouts/en_alpha.json").bufferedReader().use {
            Gson().fromJson(it, LayoutDef::class.java)
        }.kedmanee()
        val keys = layout.rows.flatMap { it.keys }.filter { it.shift_val != null }
        assertEquals(47, keys.size)
        assertEquals(47, keys.map { it.value }.distinct().size)
        for (key in keys) {
            assertEquals(key.value, key.thaiLabel(false).removePrefix("◌"))
            assertEquals(key.shift_val, key.thaiLabel(true).removePrefix("◌"))
        }
        assertEquals("๙", keys.first { it.value == "ช" }.shift_val)
        assertEquals("๊", keys.first { it.value == "ี" }.shift_val)
    }

    @Test fun switchTypeAndReopen() {
        val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("device_type", 0).commit()
        repeat(2) { run ->
            val controller = Robolectric.buildActivity(MainActivity::class.java).create()
            val activity = controller.get()
            try {
                activity.selectionOverlay.hide()
                val view = activity.internalKeyboardView
                val buffer = activity.bufferManager.getCurrentBuffer()
                buffer.showNumericRow = false
                activity.loadKeyboardLayout("en_alpha.json")
                view.layout(0, 0, 1300, 600)
                fun tap(x: Int, y: Int) {
                    view.draw(Canvas())
                    for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                        val event = MotionEvent.obtain(0, 0, action, x.toFloat(), y.toFloat(), 0)
                        view.onTouchEvent(event)
                        event.recycle()
                    }
                }
                if (run == 0) tap(340, 60)
                assertTrue(prefs.getBoolean("keyboard_thai", false))
                tap(270, 365) // ก
                tap(650, 65) // ุ
                tap(540, 550) // Shift
                tap(650, 270) // ๊
                assertFalse(view.shiftActive)
                tap(1130, 365) // ง
                assertTrue(buffer.getCleanText(), buffer.getCleanText().contains("กุ๊ง"))
                if (run == 1) {
                    tap(340, 175)
                    assertFalse(prefs.getBoolean("keyboard_thai", true))
                    tap(65, 180)
                    assertTrue(buffer.getCleanText().contains("กุ๊งq"))
                }
            } finally {
                activity.leftEditorView.renderThread?.quit()
                activity.rightEditorView.renderThread?.quit()
                controller.destroy()
            }
        }
    }
}
