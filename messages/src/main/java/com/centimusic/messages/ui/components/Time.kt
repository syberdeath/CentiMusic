package com.centimusic.messages.ui.components

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val clock = DateTimeFormatter.ofPattern("HH:mm")

private fun Long.date(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

/** 14:05 today, YESTERDAY, a weekday this week, otherwise 12 MAR. Uppercase for the dot face. */
fun inboxTime(at: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
    val days = ChronoUnit.DAYS.between(at.date(zone), now.date(zone))
    return when {
        days <= 0 -> clock.format(Instant.ofEpochMilli(at).atZone(zone))
        days == 1L -> "YESTERDAY"
        days < 7 -> at.date(zone).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()
        else -> DateTimeFormatter.ofPattern("d MMM").format(at.date(zone)).uppercase()
    }
}

fun clockTime(at: Long, zone: ZoneId = ZoneId.systemDefault()): String = clock.format(Instant.ofEpochMilli(at).atZone(zone))

/** Day separator in a chat: TODAY, YESTERDAY, or MONDAY 12 MAR. */
fun dayLabel(at: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
    val days = ChronoUnit.DAYS.between(at.date(zone), now.date(zone))
    return when (days) {
        0L -> "TODAY"
        1L -> "YESTERDAY"
        else -> DateTimeFormatter.ofPattern("EEEE d MMM").format(at.date(zone)).uppercase()
    }
}

/** When a waiting text goes out: "Today 19:00", "Tomorrow 9:00" or "Mon 4 Jan, 9:00". */
fun laterLabel(at: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String =
    when (ChronoUnit.DAYS.between(now.date(zone), at.date(zone))) {
        0L -> "Today ${clockTime(at, zone)}"
        1L -> "Tomorrow ${clockTime(at, zone)}"
        else -> "${DateTimeFormatter.ofPattern("EEE d MMM").format(at.date(zone))}, ${clockTime(at, zone)}"
    }

fun sameDay(a: Long, b: Long, zone: ZoneId = ZoneId.systemDefault()) = a.date(zone) == b.date(zone)
