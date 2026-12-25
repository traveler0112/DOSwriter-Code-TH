package com.example.doswriter.editor

import android.content.Context
import android.text.Editable
import android.text.Selection
import android.text.SpannableStringBuilder
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.InputMethodManager
import com.example.doswriter.model.EditorBuffer

// Let Android handle composition, replacement, cursor offsets and surrounding text.
internal class EditorInputConnection(private val view: EditorView, private val buffer: EditorBuffer) :
    BaseInputConnection(view, true) {
    private val offset = buffer.prefix.length
    private val mirror = SpannableStringBuilder(buffer.getCleanText())
    private var version = buffer.version
    private var editing = false
    private var closed = false

    init { syncSelection() }

    private fun syncSelection() {
        Selection.setSelection(mirror, buffer.selectionAnchor - offset, buffer.cursorPosition - offset)
    }

    override fun getEditable(): Editable {
        if (!editing && !closed && view.activeBuffer === buffer &&
            (version != buffer.version || Selection.getSelectionStart(mirror) != buffer.selectionAnchor - offset ||
                Selection.getSelectionEnd(mirror) != buffer.cursorPosition - offset)) {
            removeComposingSpans(mirror)
            if (version != buffer.version) mirror.replace(0, mirror.length, buffer.getCleanText())
            version = buffer.version
            syncSelection()
        }
        return mirror
    }

    private inline fun edit(action: () -> Boolean): Boolean {
        if (closed || view.activeBuffer !== buffer || !view.onCheckIsTextEditor() || !view.allowIme()) return false
        if (editing) return action()
        val before = getEditable().toString()
        editing = true
        try {
            if (!action()) return false
            val after = mirror.toString()
            if (before != after) {
                val start = before.commonPrefixWith(after).length
                var a = before.length
                var b = after.length
                while (a > start && b > start && before[a - 1] == after[b - 1]) { a--; b-- }
                if (!buffer.applyImeEdit(start, a, after.substring(start, b))) {
                    version = -1
                    return false
                }
                version = buffer.version
            }
            val anchor = Selection.getSelectionStart(mirror)
            val cursor = Selection.getSelectionEnd(mirror)
            buffer.setSelection(offset + anchor, offset + cursor)
            view.onImeChanged()
            val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.updateSelection(view, anchor, cursor, getComposingSpanStart(mirror), getComposingSpanEnd(mirror))
            return true
        } finally {
            editing = false
        }
    }

    override fun commitText(text: CharSequence?, newCursorPosition: Int) =
        edit { super.commitText(text ?: "", newCursorPosition) }
    override fun setComposingText(text: CharSequence?, newCursorPosition: Int) =
        edit { super.setComposingText(text ?: "", newCursorPosition) }
    override fun setComposingRegion(start: Int, end: Int) = edit { super.setComposingRegion(start, end) }
    override fun finishComposingText() = edit { super.finishComposingText() }
    override fun setSelection(start: Int, end: Int) = edit { super.setSelection(start, end) }
    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) =
        edit { super.deleteSurroundingText(beforeLength, afterLength) }
    @android.annotation.TargetApi(24)
    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int) =
        edit { super.deleteSurroundingTextInCodePoints(beforeLength, afterLength) }
    @android.annotation.TargetApi(24)
    override fun closeConnection() {
        closed = true
        super.closeConnection()
    }
}
