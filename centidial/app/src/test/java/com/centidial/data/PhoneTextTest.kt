package com.centidial.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale

class PhoneTextTest {

    @Test
    fun t9WordsMapLettersAndDropPunctuation() {
        assertEquals(listOf("252473", "3866"), PhoneText.t9Words("Claire Dunn"))
        assertEquals(listOf("5673"), PhoneText.t9Words("José"))
        assertEquals(listOf("6", "27436"), PhoneText.t9Words("O'Brien"))
    }

    @Test
    fun keypadSearchMatchesWordStartsInitialsAndNumbers() {
        assertTrue(PhoneText.matches("Claire Dunn", "+1 555 0100", "2524"))
        assertTrue(PhoneText.matches("Claire Dunn", "+1 555 0100", "386"))
        assertTrue(PhoneText.matches("Claire Dunn", "+1 555 0100", "23"))
        assertTrue(PhoneText.matches("Claire Dunn", "+1 555 0100", "5550"))
        assertFalse(PhoneText.matches("Claire Dunn", "+1 555 0100", "999"))
        assertFalse(PhoneText.matches("Claire Dunn", "+1 555 0100", ""))
    }

    @Test
    fun textSearchIgnoresCaseAndAccents() {
        assertTrue(PhoneText.matchesText("Zoë Martin", "0123", "zoe"))
        assertTrue(PhoneText.matchesText("Zoë Martin", "+44 20 7946 0958", "7946 09"))
        assertFalse(PhoneText.matchesText("Zoë Martin", "0123", "bob"))
        assertTrue(PhoneText.matchesText("Anyone", "1", " "))
    }

    @Test
    fun normalizeKeepsLeadingPlus() {
        assertEquals("+15550102030", PhoneText.normalize("+1 (555) 010-2030"))
        assertEquals("5550102030", PhoneText.normalize("555.010.2030"))
    }

    @Test
    fun initials() {
        assertEquals("C", PhoneText.initials("Claire"))
        assertEquals("CD", PhoneText.initials("Claire  Anne Dunn"))
        assertEquals("", PhoneText.initials("  "))
    }

    @Test
    fun durations() {
        assertEquals("0:05", PhoneText.duration(5))
        assertEquals("12:34", PhoneText.duration(754))
        assertEquals("1:02:03", PhoneText.duration(3723))
        assertEquals("45 sec", PhoneText.shortDuration(45))
        assertEquals("3 min", PhoneText.shortDuration(200))
        assertEquals("1 hr 4 min", PhoneText.shortDuration(3840))
        assertEquals("2 hr", PhoneText.shortDuration(7200))
    }

    @Test
    fun whenLabels() {
        val zone = ZoneOffset.UTC
        fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = LocalDateTime.of(y, mo, d, h, mi).toInstant(zone).toEpochMilli()
        val now = at(2026, 11, 30, 15, 0)
        fun label(t: Long) = PhoneText.whenLabel(t, now, zone, true, Locale.UK)
        assertEquals("Just now", label(now - 20_000))
        assertEquals("12 min ago", label(now - 12 * 60_000))
        assertEquals("09:41", label(at(2026, 11, 30, 9, 41)))
        assertEquals("Yesterday", label(at(2026, 11, 29, 23, 0)))
        assertEquals("Thu", label(at(2026, 11, 26, 8, 0)))
        assertEquals("12 Mar", label(at(2026, 3, 12, 8, 0)))
        assertEquals("12 Mar 2024", label(at(2024, 3, 12, 8, 0)))
    }
}
