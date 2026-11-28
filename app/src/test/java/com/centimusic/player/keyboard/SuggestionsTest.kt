package com.centimusic.player.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionsTest {
    @Test fun currentWordIsTheTrailingWord() {
        assertEquals("wor", Suggestions.currentWord("hello wor"))
        assertEquals("", Suggestions.currentWord("hello "))
        assertEquals("don't", Suggestions.currentWord("I don't"))
        assertEquals("", Suggestions.currentWord(null))
    }

    @Test fun typedWordComesFirstThenCompletions() {
        val s = Suggestions.suggest("th")
        assertEquals("th", s.first())
        assertEquals(3, s.size)
        assertTrue(s.drop(1).all { it.startsWith("th") })
    }

    @Test fun capitalisationFollowsTheTypedWord() {
        assertTrue(Suggestions.suggest("Key").drop(1).all { it.first().isUpperCase() })
        assertTrue(Suggestions.suggest("KE").drop(1).all { it == it.uppercase() })
    }
}
