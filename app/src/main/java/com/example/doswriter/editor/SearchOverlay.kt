package com.example.doswriter.editor

import com.example.doswriter.UiText

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.MotionEvent
import android.view.inputmethod.*
import android.text.*

class SearchOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class Mode { FIND, REPLACE }
    enum class Scope { CURRENT, ALL }

    var mode = Mode.FIND
    var scope = Scope.CURRENT
    
    val findText = SpannableStringBuilder()
    val replaceText = SpannableStringBuilder()
    var useSystemKeyboard = false
    private val imm get() = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    private val fieldText get() = if (activeField == 0) findText else replaceText
    private var activeField = 0 // 0 for find, 1 for replace
    private var generation = 0
    private var findY = 0f
    private var replaceY = 0f
    private var actionY = 0f

    init {
        isFocusableInTouchMode = true
    }

    private fun activate(index: Int) {
        BaseInputConnection.removeComposingSpans(fieldText)
        activeField = index
        generation++
        Selection.setSelection(fieldText, fieldText.length)
        if (useSystemKeyboard && visibility == VISIBLE) {
            requestFocus()
            imm.restartInput(this)
            imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
        }
        invalidate()
    }

    override fun onCheckIsTextEditor() = useSystemKeyboard && visibility == VISIBLE

    override fun onCreateInputConnection(info: EditorInfo): InputConnection? {
        if (!onCheckIsTextEditor()) return null
        val target = fieldText
        val session = generation
        info.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        info.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_ACTION_SEARCH
        info.initialSelStart = Selection.getSelectionStart(target)
        info.initialSelEnd = Selection.getSelectionEnd(target)
        return object : BaseInputConnection(this, true) {
            private val stale = SpannableStringBuilder().also { Selection.setSelection(it, 0) }
            override fun getEditable(): Editable = if (session == generation) target else stale
            override fun endBatchEdit(): Boolean {
                if (session == generation) {
                    historyIndex = -1
                    invalidate()
                    imm.updateSelection(this@SearchOverlay, Selection.getSelectionStart(target),
                        Selection.getSelectionEnd(target), getComposingSpanStart(target), getComposingSpanEnd(target))
                }
                return false
            }
            override fun performEditorAction(actionCode: Int): Boolean {
                if (session != generation) return false
                finishComposingText()
                if (mode == Mode.REPLACE && activeField == 0) switchField() else confirm()
                return true
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val size = minOf(textPaint.textSize, height / 13f)
        if (event.y >= actionY - size * 0.85f && event.y <= actionY + size * 0.8f) {
            when {
                event.x > width * 0.67f -> hide()
                event.x < width * 0.33f -> { if (mode == Mode.REPLACE) scope = Scope.CURRENT; confirm() }
                mode == Mode.REPLACE -> confirm(forceAll = true)
                else -> confirm(false)
            }
        } else if (mode == Mode.REPLACE && kotlin.math.abs(event.y - replaceY) < size * 1.05f) {
            activate(1)
        } else if (kotlin.math.abs(event.y - findY) < size) activate(0)
        else if (event.y < findY - size && event.y >= height * 0.1f) toggleScope()
        return true
    }


    private val findHistory = mutableListOf<String>()
    private val replaceHistory = mutableListOf<String>()
    private var historyIndex = -1
    private val MAX_HISTORY = 8

    private var onFindNext: ((String, Boolean, Boolean) -> Unit)? = null
    private var onReplaceNext: ((String, String, Boolean, Boolean) -> Unit)? = null

    private val bgPaint = Paint().apply {
        color = Color.rgb(20, 20, 20) // Fully opaque
        style = Paint.Style.FILL
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 36f
        isAntiAlias = true
    }

    private val activePaint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private var isEinkMode = false
    private var menuTextColor = Color.WHITE

    fun setMenuAppearance(textSize: Float, backgroundColor: Int, textColor: Int) {
        textPaint.textSize = textSize
        this.menuTextColor = textColor
        textPaint.color = textColor
        bgPaint.color = backgroundColor
        val r = Color.red(backgroundColor)
        val g = Color.green(backgroundColor)
        val b = Color.blue(backgroundColor)
        val luminance = (0.299 * r + 0.587 * g + 0.114 * b)
        isEinkMode = luminance > 128
        invalidate()
    }

    fun show(mode: Mode, onFind: (String, Boolean, Boolean) -> Unit, onReplace: (String, String, Boolean, Boolean) -> Unit) {
        this.mode = mode
        this.onFindNext = onFind
        this.onReplaceNext = onReplace
        scope = if (mode == Mode.FIND) Scope.ALL else Scope.CURRENT
        findText.clear()
        findText.clearSpans()
        replaceText.clear()
        replaceText.clearSpans()
        activeField = 0
        historyIndex = -1
        visibility = VISIBLE
        activate(0)
    }

    fun handleKey(char: Char) {
        if (activeField == 0) findText.append(char)
        else replaceText.append(char)
        Selection.setSelection(fieldText, fieldText.length)
        historyIndex = -1
        invalidate()
    }

    fun paste(text: String) {
        if (activeField == 0) findText.append(text)
        else replaceText.append(text)
        Selection.setSelection(fieldText, fieldText.length)
        historyIndex = -1
        invalidate()
    }

    fun deleteChar() {
        val target = if (activeField == 0) findText else replaceText
        if (target.isNotEmpty()) {
            target.delete(target.length - 1, target.length)
            historyIndex = -1
            invalidate()
        }
    }

    fun moveHistory(up: Boolean) {
        val history = if (activeField == 0) findHistory else replaceHistory
        if (history.isEmpty()) return

        if (up) {
            if (historyIndex < history.size - 1) {
                historyIndex++
                updateFromHistory()
            }
        } else {
            if (historyIndex > 0) {
                historyIndex--
                updateFromHistory()
            } else if (historyIndex == 0) {
                historyIndex = -1
                if (activeField == 0) findText.clear()
                else replaceText.clear()
                invalidate()
            }
        }
    }

    private fun updateFromHistory() {
        val history = if (activeField == 0) findHistory else replaceHistory
        val target = if (activeField == 0) findText else replaceText
        if (historyIndex in history.indices) {
            target.clear()
            target.append(history[history.size - 1 - historyIndex])
            Selection.setSelection(target, target.length)
            invalidate()
        }
    }

    fun toggleScope() {
        scope = if (scope == Scope.CURRENT) Scope.ALL else Scope.CURRENT
        invalidate()
    }

    fun switchField() {
        if (mode == Mode.REPLACE) {
            activate(1 - activeField)
            historyIndex = -1
            invalidate()
        }
    }

    fun confirm(forward: Boolean = true, forceAll: Boolean = false) {
        val query = findText.toString()
        if (query.isNotEmpty()) {
            findHistory.remove(query)
            findHistory.add(query)
            if (findHistory.size > MAX_HISTORY) findHistory.removeAt(0)
        }

        val replacement = replaceText.toString()
        if (mode == Mode.REPLACE && replacement.isNotEmpty()) {
            replaceHistory.remove(replacement)
            replaceHistory.add(replacement)
            if (replaceHistory.size > MAX_HISTORY) replaceHistory.removeAt(0)
        }

        BaseInputConnection.removeComposingSpans(fieldText)
        if (mode == Mode.FIND) {
            onFindNext?.invoke(query, (scope == Scope.ALL) || forceAll, forward)
        } else {
            onReplaceNext?.invoke(query, replacement, (scope == Scope.ALL) || forceAll, forward)
        }
    }

    fun hide() {
        if (visibility == VISIBLE && useSystemKeyboard) {
            imm.hideSoftInputFromWindow(windowToken, 0)
            clearFocus()
        }
        generation++
        visibility = GONE
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        
        val size = textPaint.textSize
        textPaint.textSize = minOf(size, h / 13f)
        canvas.drawRect(w * 0.05f, h * 0.1f, w * 0.95f, minOf(h * 0.95f, h * 0.18f + textPaint.textSize * 9.4f), bgPaint)

        val startX = w * 0.1f
        var currentY = h * 0.18f

        // Mode Title
        val titleColor = if (isEinkMode) Color.GRAY else Color.LTGRAY
        textPaint.color = titleColor
        val scopeLabel = if (mode == Mode.FIND) {
            if (scope == Scope.ALL) "Wrap" else "Forward"
        } else if (scope == Scope.ALL) "Whole document" else "One match"
        val title = UiText.t("@0 - Scope: @1 (Alt+S to toggle)", UiText.t(mode.name), UiText.t(scopeLabel))
        canvas.drawLabel(title, startX, currentY, textPaint)
        currentY += textPaint.textSize * 1.6f

        findY = currentY
        // Find Field
        textPaint.color = if (activeField == 0) menuTextColor else titleColor
        canvas.drawLabel(UiText.t("Find: @0_", findText), startX, currentY, textPaint)
        if (activeField == 0) canvas.drawRect(startX - 10f, currentY - (textPaint.textSize * 1.1f), w * 0.9f, currentY + (textPaint.textSize * 0.4f), activePaint)
        currentY += textPaint.textSize * 2.2f

        // Replace Field (only if in replace mode)
        if (mode == Mode.REPLACE) {
            replaceY = currentY
            textPaint.color = if (activeField == 1) menuTextColor else titleColor
            canvas.drawLabel(UiText.t("Replace with: @0_", replaceText), startX, currentY, textPaint)
            if (activeField == 1) canvas.drawRect(startX - 10f, currentY - (textPaint.textSize * 1.1f), w * 0.9f, currentY + (textPaint.textSize * 0.4f), activePaint)
            currentY += textPaint.textSize * 1.6f
        }

        actionY = currentY
        val actions = if (mode == Mode.FIND) listOf("Find next", "Previous", "Close")
                      else listOf("Replace one", "Replace all", "Close")
        val rowSize = textPaint.textSize
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = menuTextColor
        actions.forEachIndexed { i, key ->
            val label = "[" + UiText.t(key) + "]"
            textPaint.textSize = rowSize * 0.85f
            val measured = textPaint.measureText(label)
            if (measured > w * 0.27f) textPaint.textSize *= w * 0.27f / measured
            canvas.drawText(label, w * (0.2f + 0.3f * i), currentY, textPaint)
        }
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = rowSize
        currentY += rowSize * 1.4f
        textPaint.color = titleColor
        textPaint.textSize = rowSize * 0.75f
        val help1 = if (mode == Mode.FIND) UiText.t("[Enter] Find Next | [Ctrl+Enter] Find Prev | [Tab] Switch Field")
                    else UiText.t("[Enter] Replace | [Alt+A] Replace All | [Tab] Switch Field")
        canvas.drawLabel(help1, startX, currentY, textPaint)
        currentY += textPaint.textSize * 1.25f
        canvas.drawLabel(UiText.t("[Up/Down] History | [Alt+S] Scope | [Esc] Close"), startX, currentY, textPaint)
        // Restore size
        textPaint.textSize = size
    }
}
