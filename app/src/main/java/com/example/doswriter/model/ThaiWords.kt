package com.example.doswriter.model

import java.text.BreakIterator
import java.util.Locale

/** Document offsets exclude the editor's artificial leading lines. */
internal class ThaiWords(text: String) {
    private val starts: IntArray
    private val ends: IntArray
    val wrapAt = BooleanArray(text.length + 1)
    val count get() = starts.size

    init {
        val words = BreakIterator.getWordInstance(Locale("th", "TH"))
        words.setText(text)
        val from = mutableListOf<Int>()
        val to = mutableListOf<Int>()
        var start = words.first()
        var end = words.next()
        while (end != BreakIterator.DONE) {
            if (!text.continuesThai(end)) {
                if ((start until end).any { text[it].isLetterOrDigit() }) {
                    from.add(start)
                    to.add(end)
                }
                if (end < text.length && (text[end - 1].isThai() || text[end].isThai()) &&
                    text[end] !in "ๆฯ.,!?;:)]}”’" && text[end - 1] !in "([{“‘") wrapAt[end] = true
                start = end
            }
            end = words.next()
        }
        starts = from.toIntArray()
        ends = to.toIntArray()
    }

    fun position(offset: Int): Int {
        val idx = starts.binarySearch(offset)
        return if (idx >= 0) idx else -idx - 1
    }

    fun previous(offset: Int) = starts.getOrNull(position(offset) - 1) ?: 0
    fun next(offset: Int, length: Int) = starts.getOrNull(position(offset + 1)) ?: length

    fun at(offset: Int): IntRange? {
        val i = position(offset + 1) - 1
        if (i >= 0 && offset < ends[i]) return starts[i] until ends[i]
        val prev = position(offset) - 1
        return if (prev >= 0 && ends[prev] == offset) starts[prev] until ends[prev] else null
    }
}
