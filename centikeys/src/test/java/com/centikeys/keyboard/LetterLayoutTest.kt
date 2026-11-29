package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterLayoutTest {
    @Test fun everyLayoutHasEachLetterOnce() {
        LetterLayout.entries.forEach { layout ->
            val letters = (layout.top + layout.middle + layout.bottom).filter { it.isLetter() }
            assertEquals(layout.name, ('a'..'z').toList(), letters.toList().sorted())
        }
    }

    @Test fun layoutsShapeTheLetterRows() {
        LetterLayout.entries.forEach { layout ->
            val rows = KeyboardLayouts.rows(KeyboardState(), numberRow = false, layout = layout)
            assertEquals(4, rows.size)
            assertEquals(layout.top, rows[0].joinToString("") { it.label })
            assertEquals(layout.middle, rows[1].filter { it.kind != KeyKind.GAP }.joinToString("") { it.label })
            assertEquals(KeyAction.Shift, rows[2].first().action)
            assertEquals(KeyAction.Backspace, rows[2].last().action)
            // Digit hints on the first ten top-row keys.
            assertTrue(rows[0].take(10).all { it.hint != null })
        }
    }

    @Test fun azertyMiddleRowHasNoGaps() {
        val rows = KeyboardLayouts.rows(KeyboardState(), numberRow = false, layout = LetterLayout.AZERTY)
        assertTrue(rows[1].none { it.kind == KeyKind.GAP })
        val qwerty = KeyboardLayouts.rows(KeyboardState(), numberRow = false, layout = LetterLayout.QWERTY)
        assertEquals(KeyKind.GAP, qwerty[1].first().kind)
    }
}
