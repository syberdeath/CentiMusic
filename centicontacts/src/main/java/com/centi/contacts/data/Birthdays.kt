package com.centi.contacts.data

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** A birthday as contacts keep it; the year is often left out. */
@Immutable
data class Birthday(val month: Int, val day: Int, val year: Int? = null) {
    /** The form Android stores: 1990-05-12, or --05-12 without a year. */
    val stored: String get() = (if (year != null) "%04d".format(Locale.ROOT, year) else "-") + "-%02d-%02d".format(Locale.ROOT, month, day)

    /** The next one, today included. 29 February is kept on the 28th in other years. */
    fun next(today: LocalDate): LocalDate = on(today.year).let { if (it.isBefore(today)) on(today.year + 1) else it }

    private fun on(y: Int): LocalDate = LocalDate.of(y, month, 1).let { it.withDayOfMonth(minOf(day, it.lengthOfMonth())) }

    fun daysLeft(today: LocalDate): Int = ChronoUnit.DAYS.between(today, next(today)).toInt()

    /** The age reached on the next birthday, when the year is known. */
    fun turning(today: LocalDate): Int? = year?.let { next(today).year - it }?.takeIf { it in 1..130 }

    /** "12 May" or "12 May 1990". */
    val label: String
        get() = listOfNotNull(day.toString(), java.time.Month.of(month).getDisplayName(TextStyle.SHORT, Locale.getDefault()), year?.toString()).joinToString(" ")

    companion object {
        private val DATED = Regex("(\\d{4})-?(\\d{2})-?(\\d{2})(?:[T ].*)?")
        private val YEARLESS = Regex("--(\\d{2})-?(\\d{2})(?:[T ].*)?")

        /** Null when the date isn't one Android writes, or doesn't exist. */
        fun parse(text: String?): Birthday? {
            val t = text?.trim() ?: return null
            YEARLESS.matchEntire(t)?.destructured?.let { (m, d) -> return of(m.toInt(), d.toInt(), null) }
            val (y, m, d) = DATED.matchEntire(t)?.destructured ?: return null
            // Some phones write a made-up year when there is none.
            return of(m.toInt(), d.toInt(), y.toInt().takeIf { it > 1850 && it != 1604 })
        }

        fun of(month: Int, day: Int, year: Int?): Birthday? =
            runCatching { LocalDate.of(year ?: 2000, month, day) }.getOrNull()?.let { Birthday(month, day, year) }
    }
}

@Immutable
data class BirthdayPerson(val contact: Contact, val birthday: Birthday)

/** Soonest first, today on top. */
fun List<BirthdayPerson>.soonestFirst(today: LocalDate): List<BirthdayPerson> =
    sortedWith(compareBy<BirthdayPerson> { it.birthday.daysLeft(today) }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.contact.name })

/** "Today", "Tomorrow", "In 12 days". */
fun daysLeftLabel(days: Int): String = when (days) {
    0 -> "Today"
    1 -> "Tomorrow"
    else -> "In $days days"
}
