package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class TextOpsTest {
    private fun afterDelete(text: String, words: Int) = text.dropLast(TextOps.deleteWordsLength(text, words))

    @Test fun deletesTheLastWord() {
        assertEquals("hello ", afterDelete("hello world", 1))
        assertEquals("hello ", afterDelete("hello world   ", 1))
        assertEquals("I ", afterDelete("I don't", 1))
    }

    @Test fun deletesSeveralWords() {
        assertEquals("one ", afterDelete("one two three", 2))
        assertEquals("", afterDelete("one two", 5))
    }

    @Test fun punctuationIsItsOwnWord() {
        assertEquals("Hi there", afterDelete("Hi there!!", 1))
        assertEquals("Hi ", afterDelete("Hi there!!", 2))
    }

    @Test fun emptyTextDeletesNothing() {
        assertEquals(0, TextOps.deleteWordsLength("", 1))
        assertEquals(3, TextOps.deleteWordsLength("   ", 1))
    }
}
