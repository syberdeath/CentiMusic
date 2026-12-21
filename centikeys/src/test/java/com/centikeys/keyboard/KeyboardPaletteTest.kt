package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardPaletteTest {
    @Test fun hexRoundTrip() {
        assertEquals(0xFFD71921.toInt(), KeyboardPalette.parseHex("#D71921"))
        assertEquals(0xFFD71921.toInt(), KeyboardPalette.parseHex("d71921"))
        assertEquals(0xFFFFFFFF.toInt(), KeyboardPalette.parseHex("#fff"))
        assertEquals(0x80112233.toInt(), KeyboardPalette.parseHex("#80112233"))
        assertEquals("#D71921", KeyboardPalette.toHex(0xFFD71921.toInt()))
    }

    @Test fun badHexIsRejected() {
        assertNull(KeyboardPalette.parseHex(""))
        assertNull(KeyboardPalette.parseHex("#12345"))
        assertNull(KeyboardPalette.parseHex("#GGGGGG"))
    }

    @Test fun lightnessAndContrast() {
        assertTrue(KeyboardPalettes.Light.isLight)
        assertFalse(KeyboardPalettes.Nothing.isLight)
        assertEquals(0xFF111111.toInt(), KeyboardPalette.contentOn(0xFFFFFFFF.toInt()))
        assertEquals(0xFFFFFFFF.toInt(), KeyboardPalette.contentOn(0xFFD71921.toInt()))
    }

    @Test fun slotsReadAndWrite() {
        var p = KeyboardPalettes.CustomDefault
        ColorSlot.entries.forEachIndexed { i, slot -> p = p.with(slot, i) }
        ColorSlot.entries.forEachIndexed { i, slot -> assertEquals(i, p[slot]) }
    }

    @Test fun customThemeUsesCustomPalette() {
        val custom = KeyboardPalettes.Dark.copy(accent = 0xFF00FF00.toInt())
        assertEquals(custom, KeyboardThemeId.CUSTOM.palette(custom))
        assertEquals(KeyboardPalettes.Red, KeyboardThemeId.RED.palette(custom))
        assertEquals(custom, KeyboardSettings(theme = KeyboardThemeId.CUSTOM, custom = custom).palette)
    }

    @Test fun bauhausNeighboursNeverMatch() {
        assertTrue(KeyboardThemeId.BAUHAUS.palette(KeyboardPalettes.CustomDefault).multicolor)
        for (row in 0 until 5) for (col in 0 until 11) {
            val c = KeyboardPalettes.multicolorKey(row, col)
            assertTrue(c != KeyboardPalettes.multicolorKey(row, col + 1))
            assertTrue(c != KeyboardPalettes.multicolorKey(row + 1, col))
        }
    }

    @Test fun autoBottomSpaceDependsOnNavigation() {
        val auto = KeyboardSettings()
        assertEquals(KeyboardSettings.GESTURE_BOTTOM_SPACE, auto.effectiveBottomSpace(gestureNavigation = true))
        assertEquals(KeyboardSettings.NORMAL_BOTTOM_SPACE, auto.effectiveBottomSpace(gestureNavigation = false))
        // A value the user picked wins, including zero.
        assertEquals(0, KeyboardSettings(bottomSpace = 0).effectiveBottomSpace(true))
        assertEquals(20, KeyboardSettings(bottomSpace = 20).effectiveBottomSpace(false))
    }

    @Test fun centiMusicIsTheDefaultTheme() {
        assertEquals(KeyboardThemeId.CENTIMUSIC, KeyboardSettings().theme)
        assertEquals(KeyboardThemeId.CENTIMUSIC, KeyboardThemeId.entries.first())
    }

    @Test fun everyCentiMusicThemeIsItsOwnKeyboardTheme() {
        val separate = KeyboardThemeId.entries.mapNotNull { it.suite }
        assertEquals(com.centi.kit.look.SuiteThemes.toSet(), separate.toSet())
        assertEquals(separate.size, separate.toSet().size)
    }
}
