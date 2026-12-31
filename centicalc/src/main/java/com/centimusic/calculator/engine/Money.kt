package com.centimusic.calculator.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Currencies to choose from. The rates are the user's own: CentiCalc has no internet access. */
enum class Money(val label: String) {
    AED("UAE dirham"), AUD("Australian dollar"), BDT("Bangladeshi taka"), BHD("Bahraini dinar"), BRL("Brazilian real"),
    CAD("Canadian dollar"), CHF("Swiss franc"), CNY("Chinese yuan"), CZK("Czech koruna"), DKK("Danish krone"),
    EGP("Egyptian pound"), EUR("Euro"), GBP("British pound"), HKD("Hong Kong dollar"), HUF("Hungarian forint"),
    IDR("Indonesian rupiah"), ILS("Israeli shekel"), INR("Indian rupee"), JOD("Jordanian dinar"), JPY("Japanese yen"),
    KES("Kenyan shilling"), KRW("South Korean won"), KWD("Kuwaiti dinar"), LKR("Sri Lankan rupee"), MXN("Mexican peso"),
    MYR("Malaysian ringgit"), NGN("Nigerian naira"), NOK("Norwegian krone"), NPR("Nepalese rupee"), NZD("New Zealand dollar"),
    OMR("Omani rial"), PHP("Philippine peso"), PKR("Pakistani rupee"), PLN("Polish zloty"), QAR("Qatari riyal"),
    SAR("Saudi riyal"), SEK("Swedish krona"), SGD("Singapore dollar"), THB("Thai baht"), TRY("Turkish lira"),
    TWD("Taiwan dollar"), USD("US dollar"), VND("Vietnamese dong"), ZAR("South African rand"),
}

/** The rates typed in, one per pair: typing USD to PHP also answers PHP to USD. */
class Rates(private val load: (String) -> String, private val save: (String, String) -> Unit) {
    /** How much [to] one [from] buys, as typed or turned round; empty when never typed. */
    fun text(from: Money, to: Money): String {
        if (from == to) return "1"
        load(key(from, to)).let { if (it.isNotEmpty()) return it }
        val back = load(key(to, from)).toDoubleOrNull() ?: return ""
        return if (back > 0) BigDecimal(1 / back).round(MathContext(6, RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString().take(12) else ""
    }

    /** Exact both ways: dividing by the typed rate, not multiplying by its rounded opposite. */
    fun convert(amount: Double, from: Money, to: Money): Double? {
        if (from == to) return amount
        load(key(from, to)).toDoubleOrNull()?.let { return if (it > 0) amount * it else null }
        return load(key(to, from)).toDoubleOrNull()?.let { if (it > 0) amount / it else null }
    }

    /** When the rate was typed, in epoch millis. */
    fun setAt(from: Money, to: Money): Long? = (load(date(from, to)).ifEmpty { load(date(to, from)) }).toLongOrNull()

    fun set(from: Money, to: Money, text: String, now: Long) {
        save(key(from, to), text)
        save(date(from, to), "$now")
        save(key(to, from), "")
        save(date(to, from), "")
    }

    private fun key(a: Money, b: Money) = "rate_${a}_$b"
    private fun date(a: Money, b: Money) = "rate_date_${a}_$b"
}

/** A bill where everyone had something different. */
object Split {
    data class Person(val name: String, val amount: String) {
        val own: Double get() = amount.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
    }

    data class Result(val total: Double, val each: List<Double>)

    /**
     * What each pays: their own things, an equal part of what was [shared], and their share of
     * [percent] for tip and tax. The parts always add up to the total, to the cent.
     */
    fun of(own: List<Double>, shared: Double, percent: Double): Result {
        if (own.isEmpty()) return Result(0.0, emptyList())
        val exact = own.map { (it + shared / own.size) * (1 + percent / 100) * 100 }
        val total = Math.round(exact.sum())
        val cents = exact.map { Math.floor(it + 1e-6).toLong() }.toMutableList()
        // The cents lost in rounding go to whoever lost the most.
        val order = exact.indices.sortedByDescending { exact[it] - cents[it] }
        for (i in 0 until (total - cents.sum()).toInt().coerceAtLeast(0)) cents[order[i % order.size]]++
        return Result(total / 100.0, cents.map { it / 100.0 })
    }

    private const val SEP = "\u001F"
    fun write(people: List<Person>): String = people.joinToString("\n") { it.name + SEP + it.amount }
    fun read(text: String): List<Person> = text.lines().mapNotNull { line -> line.split(SEP).takeIf { it.size == 2 }?.let { Person(it[0], it[1]) } }
}
