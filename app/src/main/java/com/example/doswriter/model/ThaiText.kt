package com.example.doswriter.model

internal fun Char.isThai() = this in 'ก'..'๛'

// Include SARA AM so the shaper can reorder its nikhahit before a tone mark.
private fun Char.attaches() = this == 'ั' || this in 'ำ'..'ฺ' || this in '็'..'๎'

internal fun CharSequence.continuesThai(i: Int): Boolean {
    if (i !in 1 until length) return false
    if (this[i] == 'า') {
        return this[i - 1] == 'ํ' || (i >= 2 && this[i - 1] in '่'..'๋' && this[i - 2] == 'ํ')
    }
    if (!this[i].attaches()) return false
    val before = this[i - 1]
    return before in 'ก'..'ฮ' || (before.attaches() && before != 'ำ')
}

internal fun CharSequence.cellEnd(start: Int): Int {
    if (start >= length) return length
    var i = start + 1
    while (continuesThai(i)) i++
    return i
}

internal fun CharSequence.cellStart(offset: Int): Int {
    var i = offset
    while (continuesThai(i)) i--
    return i
}
