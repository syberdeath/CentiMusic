package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardStateTest {
    @Test fun singleShiftCapitalisesOneLetter() {
        val s = KeyboardState().onShift(1_000)
        assertEquals(ShiftState.ONCE, s.shift)
        assertTrue(s.upperCase)
        assertEquals(ShiftState.OFF, s.afterCharacter().shift)
    }

    @Test fun doubleTapLocksCapsAndTypingKeepsIt() {
        val s = KeyboardState().onShift(1_000).onShift(1_200)
        assertEquals(ShiftState.LOCKED, s.shift)
        assertEquals(ShiftState.LOCKED, s.afterCharacter().shift)
        assertEquals(ShiftState.OFF, s.onShift(5_000).shift)
    }

    @Test fun slowSecondTapTurnsShiftOff() {
        val s = KeyboardState().onShift(1_000).onShift(2_000)
        assertEquals(ShiftState.OFF, s.shift)
    }

    @Test fun autoCapsLeavesCapsLockAlone() {
        val locked = KeyboardState(shift = ShiftState.LOCKED)
        assertEquals(ShiftState.LOCKED, locked.withAutoCaps(false).shift)
        assertEquals(ShiftState.ONCE, KeyboardState().withAutoCaps(true).shift)
        assertEquals(ShiftState.OFF, KeyboardState(shift = ShiftState.ONCE).withAutoCaps(false).shift)
    }

    @Test fun symbolLayersAreNeverUpperCase() {
        val s = KeyboardState(shift = ShiftState.ONCE).toLayer(KeyboardLayer.SYMBOLS)
        assertFalse(s.upperCase)
        assertEquals(KeyboardLayer.SYMBOLS, s.layer)
    }

    @Test fun layoutsHaveExpectedRows() {
        val letters = KeyboardLayouts.rows(KeyboardState(), numberRow = false)
        assertEquals(4, letters.size)
        assertEquals("qwertyuiop", letters[0].joinToString("") { it.label })
        assertEquals(5, KeyboardLayouts.rows(KeyboardState(), numberRow = true).size)
        val upper = KeyboardLayouts.rows(KeyboardState(shift = ShiftState.ONCE), numberRow = false)
        assertEquals("QWERTYUIOP", upper[0].joinToString("") { it.label })
        // Symbol layers: switch, comma, space, period, enter.
        listOf(KeyboardLayer.SYMBOLS, KeyboardLayer.MORE_SYMBOLS).forEach { layer ->
            val bottom = KeyboardLayouts.rows(KeyboardState(layer = layer), false).last()
            assertEquals(
                listOf(KeyKind.FUNCTION, KeyKind.CHARACTER, KeyKind.SPACE, KeyKind.CHARACTER, KeyKind.ACCENT),
                bottom.map { it.kind },
            )
            assertEquals(10f, bottom.sumOf { it.weight.toDouble() }.toFloat())
        }
        // Letters: switch, emoji, comma, space, period, enter, in the same total width.
        val bottom = letters.last()
        assertEquals(
            listOf(KeyKind.FUNCTION, KeyKind.FUNCTION, KeyKind.CHARACTER, KeyKind.SPACE, KeyKind.CHARACTER, KeyKind.ACCENT),
            bottom.map { it.kind },
        )
        assertEquals(KeyAction.Layer(KeyboardLayer.EMOJI), bottom[1].action)
        assertEquals(null, bottom[1].hint)
        assertEquals(",", bottom[2].label)
        assertEquals(10f, bottom.sumOf { it.weight.toDouble() }.toFloat())
        // Digits ride on the top row as long-press hints, unless the number row is shown.
        assertEquals("1234567890", letters[0].joinToString("") { it.hint.orEmpty() })
        assertTrue(KeyboardLayouts.rows(KeyboardState(), numberRow = true)[1].all { it.hint == null })
        KeyboardLayer.entries.filter { it.isPanel }.forEach {
            assertTrue(KeyboardLayouts.rows(KeyboardState(layer = it), false).isEmpty())
        }
        assertTrue(KeyboardLayouts.rows(KeyboardState(layer = KeyboardLayer.EMOJI), false).isEmpty())
        assertEquals(4, KeyboardLayouts.letterRowCount(false))
        assertEquals(5, KeyboardLayouts.letterRowCount(true))
    }
}
