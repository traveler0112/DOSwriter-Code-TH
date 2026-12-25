package com.example.doswriter.model

import org.junit.Assert.*
import org.junit.Test

class ThaiWriterTest {
    @Test fun dictionaryAndCursorPosition() {
        val b = EditorBuffer(1)
        b.insert("ฉันรักแมว DOS 123 !!!")
        assertEquals(5,b.getWordCount())
        assertEquals(5,b.getWordPosition())
        b.moveCursorToStart()
        assertEquals(0,b.getWordPosition())
        b.moveWordRight()
        assertEquals(b.prefix.length + 3,b.cursorPosition)
        assertEquals(1,b.getWordPosition())
        b.moveWordRight()
        b.moveWordLeft()
        b.deleteWord()
        assertEquals("ฉันแมว DOS 123 !!!", b.getCleanText())
        b.undo()
        assertEquals(5,b.getWordCount())
    }

    @Test fun exactMarksAndBothSaraAmSpellings() {
        val b = EditorBuffer(1)
        val text = "นา น่า น้า น้ำ น้\u0E4Dา น\u0E4D้า"
        b.insert(text)
        assertEquals(-1, b.find("น",b.prefix.length + 3))
        assertEquals(3,b.replaceMatches("น้ำ","ฝน",true))
        assertEquals("นา น่า น้า ฝน ฝน ฝน",b.getCleanText())
        b.undo()
        assertEquals(text,b.getCleanText())
        val hit = b.searchRange("น้ำ",b.getFullLength(),false)!!
        b.setSelection(hit.first,hit.last + 1)
        assertEquals("น\u0E4D้า", b.getSelectedText())
        assertEquals(1,b.replaceMatches("น้ำ","น้ำฝน",false))
        assertTrue(b.getCleanText().endsWith("น้ำฝน"))
    }

    @Test fun replacementIsLiteralAndAtomic() {
        val b = EditorBuffer(1)
        b.insert("แมวแมว\nแมว")
        b.charLimit = 11
        assertEquals(-1,b.replaceMatches("แมว","แมวน้ำ",true))
        assertEquals("แมวแมว\nแมว",b.getCleanText())
        b.charLimit = 0
        assertEquals(3,b.replaceMatches("แมว","แมวแมว",true))
        assertEquals("แมวแมวแมวแมว\nแมวแมว",b.getCleanText())
        b.undo()
        assertEquals(3,b.replaceMatches("แมว","",true))
        assertEquals("\n", b.getCleanText())
        assertEquals(0,b.getWordCount())
    }
}
