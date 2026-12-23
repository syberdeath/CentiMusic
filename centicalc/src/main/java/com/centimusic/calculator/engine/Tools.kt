package com.centimusic.calculator.engine

import kotlin.math.pow

/** Everyday sums that take a few numbers at once. */
object Tools {
    data class Tip(val tip: Double, val total: Double, val each: Double)

    fun tip(bill: Double, percent: Double, people: Int): Tip {
        val tip = bill * percent / 100
        return Tip(tip, bill + tip, (bill + tip) / people.coerceAtLeast(1))
    }

    data class Discount(val saved: Double, val tax: Double, val final: Double)

    /** [tax] is added after the discount, as shops do. */
    fun discount(price: Double, percent: Double, tax: Double): Discount {
        val saved = price * percent / 100
        val taxed = (price - saved) * tax / 100
        return Discount(saved, taxed, price - saved + taxed)
    }

    /** [percent]% of [of]. */
    fun percentOf(percent: Double, of: Double): Double = percent * of / 100

    /** What percent [part] is of [whole]; null when there is no whole. */
    fun share(part: Double, whole: Double): Double? = if (whole == 0.0) null else part / whole * 100

    /** The change from [before] to [after] in percent; null from nothing. */
    fun change(before: Double, after: Double): Double? = if (before == 0.0) null else (after - before) / kotlin.math.abs(before) * 100

    data class Loan(val monthly: Double, val interest: Double, val total: Double)

    /** Equal monthly payments; [rate] is percent per year. Null without an amount or a length. */
    fun loan(amount: Double, rate: Double, months: Int): Loan? {
        if (amount <= 0 || months <= 0) return null
        val r = rate / 100 / 12
        val monthly = if (r == 0.0) amount / months else amount * r / (1 - (1 + r).pow(-months))
        return Loan(monthly, monthly * months - amount, monthly * months)
    }
}
