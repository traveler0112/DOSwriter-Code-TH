package com.example.doswriter.editor

import android.content.Context
import android.view.inputmethod.EditorInfo
import com.example.doswriter.MainActivity
import com.example.doswriter.logic.Command
import com.example.doswriter.ui.handleOverlayCommand
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThaiSearchTest {
    @Test fun systemKeyboardFindReplaceAndUndo() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putInt("device_type",0).commit()
        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        val a = controller.get()
        try {
            a.editorView.androidKeyboard = true
            val b = a.bufferManager.getCurrentBuffer()
            b.setText("")
            b.insert("น้ำกับน้\u0E4Dา")
            val original = b.getCleanText()
            a.handleOverlayCommand(Command.OpenFind)
            val panel = a.searchOverlay
            val ime = checkNotNull(panel.onCreateInputConnection(EditorInfo()))
            ime.setComposingText("น",1)
            ime.setComposingText("น้",1)
            ime.commitText("น้ำ",1)
            assertEquals("น้ำ",panel.findText.toString())
            ime.performEditorAction(EditorInfo.IME_ACTION_SEARCH)
            assertEquals("น้ำ",b.getSelectedText())
            panel.confirm()
            assertEquals("น้\u0E4Dา", b.getSelectedText())
            panel.confirm(false)
            assertEquals("น้ำ", b.getSelectedText())
            panel.hide()
            a.handleOverlayCommand(Command.OpenReplace)
            val find = checkNotNull(panel.onCreateInputConnection(EditorInfo()))
            find.commitText("น้ำ",1)
            find.performEditorAction(EditorInfo.IME_ACTION_SEARCH)
            val replace = checkNotNull(panel.onCreateInputConnection(EditorInfo()))
            replace.commitText("ฝน",1)
            find.commitText("X",1)
            assertEquals("น้ำ",panel.findText.toString())
            panel.confirm()
            assertEquals("ฝนกับน้\u0E4Dา", b.getCleanText())
            b.undo()
            assertEquals(original,b.getCleanText())
            panel.confirm(forceAll = true)
            assertEquals("ฝนกับฝน", b.getCleanText())
            b.undo()
            assertEquals(original,b.getCleanText())
        } finally {
            a.leftEditorView.renderThread?.quit()
            a.rightEditorView.renderThread?.quit()
            controller.destroy()
        }
    }

    @Test fun wordMovesTogetherToNextRow() {
        val view = EditorView(RuntimeEnvironment.getApplication())
        try {
            val b = com.example.doswriter.model.EditorBuffer(1)
            b.showMargins = false
            b.sideMargin = 0f
            b.insert("ฉันรักแมว")
            view.setBuffer(b)
            val start = b.prefix.length
            val text = b.getText()
            val width = view.spanWidth(text, start, start + 4)
            view.layout(0,0,kotlin.math.ceil(width).toInt(),1000)
            view.recalculateLayout()
            assertEquals(start + 3, view.visualLines.first { it.start == start }.end + 1)
            assertEquals("ฉันรักแมว", b.getCleanText())
        } finally { view.renderThread?.quit() }
    }
}
