package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentsAndDictionaryTest {
    @Test fun lettersCarryAccentsAndTopRowStartsWithTheDigit() {
        val rows = KeyboardLayouts.rows(KeyboardState(), numberRow = false)
        val e = rows[0][2]
        assertEquals("e", e.label)
        assertEquals("3", e.alternates.first())
        assertTrue(e.alternates.contains("é"))
        val a = rows[1].first { it.label == "a" }
        assertTrue(a.alternates.contains("á"))
        val upper = KeyboardLayouts.rows(KeyboardState(shift = ShiftState.ONCE), numberRow = false)
        assertTrue(upper[1].first { it.label == "A" }.alternates.contains("Á"))
        val period = rows.last().first { it.label == "." }
        assertTrue(period.alternates.contains("!"))
    }

    @Test fun dictionaryLearnsAndRanksTheUsersWords() {
        val d = PersonalDictionary()
        repeat(3) { d.learn("Kumusta") }
        repeat(5) { d.learn("kumain") }
        d.learn("kulay") // seen once: not suggested yet
        assertEquals(listOf("kumain", "kumusta"), d.complete("ku"))
        d.learn("123")
        d.learn("a")
        assertEquals(3, d.size)
        val copy = PersonalDictionary().apply { load(d.serialize()) }
        assertEquals(d.complete("ku"), copy.complete("ku"))
    }

    @Test fun personalWordsLeadSuggestions() {
        val s = Suggestions.suggest("ku", personal = listOf("kumain"))
        assertEquals("ku", s[0])
        assertEquals("kumain", s[1])
    }
}
