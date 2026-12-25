package com.example.doswriter.model

/** Match literal text without detaching Thai marks. Map both spellings of SARA AM
 * back to the exact original UTF-16 range, including a possible intervening tone. */
internal class TextSearch(private val original: String) {
    private val offsets = IntArray(original.length + 1)
    private val normalized = normalize(original, offsets)

    private fun normalize(s: String, map: IntArray? = null): String = buildString {
        var i = 0
        while (i < s.length) {
            map?.set(length, i)
            if (s[i] == '\u0E4D') {
                val vowel = if ((s.getOrNull(i + 1) ?: ' ') in '\u0E48'..'\u0E4B') i + 2 else i + 1
                if (s.getOrNull(vowel) == '\u0E32') {
                    if (vowel == i + 2) append(s[i + 1])
                    append('\u0E33')
                    i = vowel + 1
                    continue
                }
            }
            append(s[i++])
        }
        map?.set(length, i)
    }

    fun matches(query: String, ignoreCase: Boolean = true, overlap: Boolean = false, startAt: Int = 0): Sequence<IntRange> = sequence {
        if (query.isEmpty()) return@sequence
        val key = normalize(query)
        val first = offsets.binarySearch(startAt, 0, normalized.length + 1)
        var from = if (first >= 0) first else -first - 1
        while (from <= normalized.length - key.length) {
            val i = normalized.indexOf(key, from, ignoreCase)
            if (i < 0) break
            val start = offsets[i]
            val end = offsets[i + key.length]
            val complete = !original.continuesThai(start) && !original.continuesThai(end)
            if (complete) yield(start until end)
            from = i + if (complete && !overlap) key.length else 1
        }
    }
}
