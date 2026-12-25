package com.example.doswriter.editor

// Physical rows, left to right. The top row is required even without English digits.
private fun thaiRow(base: String, shifted: String): RowDef {
    require(base.length == shifted.length)
    return RowDef(base.mapIndexed { i, c ->
        KeyDef(label = c.toString(), value = c.toString(), shift_val = shifted[i].toString())
    })
}

internal fun LayoutDef.kedmanee(): LayoutDef {
    val keys = rows.flatMap { it.keys }
    val controls = rows.first { row -> row.keys.any { it.cmd == "KBD_LANGUAGE" } }
    return LayoutDef("Kedmanee", listOf(
        thaiRow("_ๅ/-ภถุึคตจขช", "%+๑๒๓๔ู฿๕๖๗๘๙"),
        controls,
        thaiRow("ๆไำพะัีรนยบลฃ", "๐\"ฎฑธํ๊ณฯญฐ,ฅ"),
        RowDef(thaiRow("ฟหกดเ้่าสวง", "ฤฆฏโฌ็๋ษศซ.").keys + keys.first { it.cmd == "DELETE" }),
        RowDef(listOf(keys.first { it.cmd == "DELETE_FORWARD" }) +
            thaiRow("ผปแอิืทมใฝ", "()ฉฮฺ์?ฒฬฦ").keys +
            keys.first { it.cmd == "UP" } + keys.first { it.value == "\n" }),
        rows.last()
    ))
}

internal fun KeyDef.thaiLabel(shift: Boolean): String {
    val glyph = if (shift) shift_val ?: label else label
    // The dotted circle belongs only on the keycap, never in the document.
    return if (glyph.firstOrNull()?.category == CharCategory.NON_SPACING_MARK) "◌$glyph" else glyph
}
