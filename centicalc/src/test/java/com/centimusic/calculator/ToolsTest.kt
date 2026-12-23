package com.centimusic.calculator

import com.centimusic.calculator.engine.CalcState
import com.centimusic.calculator.engine.Calculator
import com.centimusic.calculator.engine.Entry
import com.centimusic.calculator.engine.Key
import com.centimusic.calculator.engine.NumberFormat
import com.centimusic.calculator.engine.Tok
import com.centimusic.calculator.engine.Tools
import com.centimusic.calculator.engine.UnitGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToolsTest {
    private fun UnitGroup.of(value: Double, from: String, to: String) =
        convert(value, units.indexOfFirst { it.symbol == from }, units.indexOfFirst { it.symbol == to })

    private fun press(vararg keys: Key, start: CalcState = CalcState()) = keys.fold(start, Calculator::reduce)
    private fun digit(c: Char) = Key.Digit(c)

    @Test fun convertsUnits() {
        assertEquals(160.9344, UnitGroup.LENGTH.of(100.0, "mi", "km"), 1e-9)
        assertEquals(212.0, UnitGroup.TEMPERATURE.of(100.0, "°C", "°F"), 1e-9)
        assertEquals(-40.0, UnitGroup.TEMPERATURE.of(-40.0, "°F", "°C"), 1e-9)
        assertEquals(273.15, UnitGroup.TEMPERATURE.of(0.0, "°C", "K"), 1e-9)
        assertEquals(2.2046226218, UnitGroup.WEIGHT.of(1.0, "kg", "lb"), 1e-9)
        assertEquals(36.0, UnitGroup.SPEED.of(10.0, "m/s", "km/h"), 1e-9)
        assertEquals("1.609344", NumberFormat.short(UnitGroup.LENGTH.of(1.0, "mi", "km")))
    }

    @Test fun everyUnitConvertsBackToItself() {
        UnitGroup.entries.forEach { g ->
            g.units.indices.forEach { a -> g.units.indices.forEach { b -> assertEquals(7.5, g.convert(g.convert(7.5, a, b), b, a), 1e-6) } }
        }
    }

    @Test fun typesIntoTheConverter() {
        assertEquals("7", Entry.digit("0", '7'))
        assertEquals("0.", Entry.dot(""))
        assertEquals("1.5", Entry.dot("1.5"))
        assertEquals("", Entry.delete("-4"))
        assertEquals("-12", Entry.negate("12"))
        assertEquals(0.0, Entry.value("-"), 0.0)
    }

    @Test fun worksOutMoney() {
        val tip = Tools.tip(80.0, 15.0, 4)
        assertEquals(12.0, tip.tip, 1e-9); assertEquals(92.0, tip.total, 1e-9); assertEquals(23.0, tip.each, 1e-9)
        assertEquals(84.0, Tools.discount(100.0, 20.0, 5.0).final, 1e-9)
        assertEquals(30.0, Tools.percentOf(15.0, 200.0), 1e-9)
        assertEquals(25.0, Tools.share(50.0, 200.0)!!, 1e-9)
        assertEquals(-50.0, Tools.change(80.0, 40.0)!!, 1e-9)
        assertNull(Tools.share(1.0, 0.0))
        val loan = Tools.loan(10_000.0, 12.0, 12)!!
        assertEquals("888.49", NumberFormat.money(loan.monthly))
        assertEquals(100.0, Tools.loan(1200.0, 0.0, 12)!!.monthly, 1e-9)
        assertNull(Tools.loan(1000.0, 5.0, 0))
        assertEquals("1,234.50", NumberFormat.money(1234.5))
        assertEquals("0.00", NumberFormat.money(0.0))
    }

    @Test fun memoryAddsRecallsAndClears() {
        val kept = press(digit('8'), Key.MemoryAdd, Key.Clear, digit('3'), Key.MemorySubtract)
        assertEquals(5.0, kept.memory!!, 0.0)
        assertEquals("3", kept.expression)
        // Recalled after a number, it multiplies instead of joining the digits.
        assertEquals("3×5", press(Key.MemoryRecall, start = kept).expression)
        assertEquals("5", press(Key.Clear, Key.MemoryRecall, start = kept).expression)
        assertEquals("3+5", press(Key.Operator(Tok.PLUS), Key.MemoryRecall, start = kept).expression)
        assertNull(press(Key.MemoryClear, start = kept).memory)
    }

    @Test fun readsPastedNumbers() {
        assertEquals("1234.5", Calculator.parse(" 1,234.50 "))
        assertEquals("-3", Calculator.parse("−3"))
        assertNull(Calculator.parse("12 apples"))
        assertNull(Calculator.parse(""))
    }
}
