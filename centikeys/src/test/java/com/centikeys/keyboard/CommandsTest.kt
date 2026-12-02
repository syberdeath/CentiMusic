package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandsTest {
    private fun match(text: String) = Commands.match(text, "2:45 PM", "Dec 2, 2026")

    @Test fun calculator() {
        assertEquals(96.0, Calculator.evaluate("12*8")!!, 0.0)
        assertEquals(14.0, Calculator.evaluate("2+3*4")!!, 0.0)
        assertEquals(20.0, Calculator.evaluate("(2+3)*4")!!, 0.0)
        assertEquals(1024.0, Calculator.evaluate("2^10")!!, 0.0)
        assertEquals("2.5", Calculator.format(Calculator.evaluate("10/4")!!))
        assertNull(Calculator.evaluate("1/0"))
        assertNull(Calculator.evaluate("2+"))
    }

    @Test fun completedCommandsGiveResults() {
        val calc = match("total is /calc 12*8")!!
        assertEquals("96", calc.options.first().replacement)
        assertEquals("/calc 12*8".length, calc.length)
        assertEquals("2:45 PM", match("/time")!!.options.first().replacement)
        assertEquals("HELLO THERE", match("/upper hello there")!!.options.first().replacement)
        assertEquals("¯\\_(ツ)_/¯", match("ok /shrug")!!.options.first().replacement)
    }

    @Test fun partialNamesListCommands() {
        val m = match("hey /t")!!
        assertTrue(m.options.all { !it.complete })
        assertTrue(m.options.any { it.replacement == "/time " })
        assertTrue(m.options.any { it.replacement == "/title " })
    }

    @Test fun ignoresSlashesInsideWords() {
        assertNull(match("and/or"))
        assertNull(match("http://x"))
        assertNull(match("/zzz"))
    }
}
