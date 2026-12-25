package com.example.doswriter.model

import org.junit.Assert.*
import org.junit.Test

class ThaiTextTest {
    @Test fun clustersStayTogether() {
        for (cell in listOf("กิ้", "ผู้", "น้ำ", "กุ้ง".dropLast(1), "ปี่", "ญู", "ชั้น".dropLast(1))) {
            val s = "A" + cell + "B"
            assertEquals(s.length - 1, s.cellEnd(1))
            for (i in 2 until s.lastIndex) assertEquals(1, s.cellStart(i))
        }
    }

    @Test fun noCrossingLineOrLatinBoundary() {
        for (s in listOf("Aิ", " ิ", "\n้", "1ุ", "เแ")) assertEquals(1, s.cellEnd(0))
    }

    @Test fun arrowsSelectAndDeleteOneCell() {
        val b = EditorBuffer(1)
        b.insert("Aน้ำB")
        b.moveCursorLeft()
        b.moveCursorLeft(true)
        assertEquals("น้ำ", b.getSelectedText())
        b.setCursor(b.prefix.length + 1)
        b.moveCursorRight()
        assertEquals(b.prefix.length + 4, b.cursorPosition)
        b.moveCursorLeft()
        b.deleteForward()
        assertEquals("AB", b.getCleanText())
        b.undo()
        assertEquals("Aน้ำB", b.getCleanText())
    }

    @Test fun backspaceRemovesLastMark() {
        val b = EditorBuffer(1)
        b.insert("กิ้")
        for (expected in listOf("กิ", "ก", "", "")) {
            b.deleteBackward()
            assertEquals(expected, b.getCleanText())
        }
    }

    @Test fun compositionReplacesInsteadOfAppending() {
        val b = EditorBuffer(1)
        b.charLimit = 3
        assertTrue(b.applyImeEdit(0, 0, "นา"))
        assertTrue(b.applyImeEdit(0, 2, "น้ำ"))
        assertFalse(b.applyImeEdit(3, 3, "A"))
        assertEquals("น้ำ", b.getCleanText())
        b.undo()
        assertEquals("นา", b.getCleanText())
    }

    @Test fun mixedUtf8RoundTrip() {
        val s = "DOS 123 น้ำผึ้ง\nผู้ใหญ่ กุ้ง ปี่ ๐๑๒๓"
        val b = EditorBuffer(1)
        b.insert(s)
        val file = java.io.File.createTempFile("thai", ".txt")
        try {
            file.writeText(b.getCleanText(), Charsets.UTF_8)
            b.setText(file.readText(Charsets.UTF_8))
            assertEquals(s, b.getCleanText())
        } finally { file.delete() }
    }
}
