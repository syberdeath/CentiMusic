package com.centikeys.keyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailMemoryTest {
    private val text = InputType.TYPE_CLASS_TEXT

    @Test fun remembersOnlyRealAddresses() {
        val m = EmailMemory()
        listOf("maria@example", "@example.com", "hello", "a@b@c.com", "x@.com", "maria@example.com").forEach(m::learn)
        assertEquals(listOf("maria@example.com"), m.all)
    }

    @Test fun suggestsMostUsedThenLatest() {
        val m = EmailMemory()
        listOf("maria@example.com", "mark@example.org", "MARIA@example.com", "ben@example.net").forEach(m::learn)
        assertEquals(listOf("MARIA@example.com", "ben@example.net", "mark@example.org"), m.complete(""))
        assertEquals(listOf("MARIA@example.com", "mark@example.org"), m.complete("mar"))
        assertTrue(m.complete("mark@example.org").isEmpty())
    }

    @Test fun savesAndLoads() {
        val m = EmailMemory().apply { learn("a.b+c@mail.example.com"); learn("ben@example.net") }
        val copy = EmailMemory().apply { load(m.serialize()) }
        assertEquals(m.all, copy.all)
        copy.remove("ben@example.net")
        assertEquals(listOf("a.b+c@mail.example.com"), copy.all)
    }

    @Test fun forgetsTheOldestWhenFull() {
        val m = EmailMemory(max = 2)
        listOf("a1@example.com", "a2@example.com", "a3@example.com").forEach(m::learn)
        assertEquals(listOf("a3@example.com", "a2@example.com"), m.all)
    }

    @Test fun findsTheAddressAtTheCursor() {
        assertEquals("maria@exa", EmailMemory.tokenBefore("write to maria@exa"))
        assertEquals("", EmailMemory.tokenBefore("maria@example.com "))
        assertEquals("mple.com", EmailMemory.tokenAfter("mple.com, thanks"))
    }

    @Test fun finishesTheAddressAfterTheAt() {
        assertEquals(listOf("me@gmail.com"), EmailMemory.suggest("me@g", null))
        assertTrue(EmailMemory.suggest("me", null).isEmpty())
        assertTrue(EmailMemory.suggest("@g", null).isEmpty())
        val m = EmailMemory().apply { learn("me@gym.example.com") }
        assertEquals(listOf("me@gym.example.com", "me@gmail.com"), EmailMemory.suggest("me@g", m))
    }

    @Test fun recognisesEmailFields() {
        fun field(type: Int, hint: String? = null, options: Int = 0) = EmailMemory.isEmailField(type, options, hint, null)
        assertTrue(field(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertTrue(field(text or InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS))
        assertTrue(field(text, "Email or phone number"))
        assertTrue(field(text, "Your e-mail"))
        assertFalse(field(text or InputType.TYPE_TEXT_FLAG_MULTI_LINE, "Compose email"))
        assertFalse(field(text, "Search email"))
        assertFalse(field(text, "Email", EditorInfo.IME_ACTION_SEARCH))
        assertFalse(field(InputType.TYPE_CLASS_NUMBER, "Email"))
        assertFalse(field(text, "Name"))
    }
}

class KeyGeometryTest {
    @Test fun touchAreasCoverTheWholeRowWithoutOverlap() {
        for (layout in LetterLayout.entries) for (layer in listOf(KeyboardLayer.LETTERS, KeyboardLayer.SYMBOLS, KeyboardLayer.MORE_SYMBOLS, KeyboardLayer.NUMPAD)) {
            for (width in listOf(720, 1080, 1224)) {
                KeyboardLayouts.rows(KeyboardState(layer = layer), numberRow = true, layout = layout).forEach { row ->
                    val cells = KeyGeometry.cells(row, width, side = 18f, gap = 15f)
                    assertEquals(row.count { it.kind != KeyKind.GAP }, cells.size)
                    assertEquals(0, cells.first().left)
                    assertEquals(width, cells.last().right)
                    cells.zipWithNext { a, b -> assertEquals(a.right, b.left) }
                    cells.forEach { assertTrue(it.left <= it.keyLeft && it.keyLeft < it.keyRight && it.keyRight <= it.right) }
                }
            }
        }
    }

    @Test fun lettersLineUpBetweenRows() {
        val rows = KeyboardLayouts.rows(KeyboardState(), numberRow = false)
        val cells = rows.map { KeyGeometry.cells(it, 1080, 18f, 15f) }
        val widths = cells.take(2).flatten().map { it.keyRight - it.keyLeft }
        assertTrue(widths.max() - widths.min() <= 1)
        // Z sits right under S, as on a standard phone keyboard.
        val s = cells[1][1]
        val z = cells[2][1]
        assertTrue(kotlin.math.abs(s.keyLeft - z.keyLeft) <= 1)
    }
}
