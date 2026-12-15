package com.centidial.data

import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Plain text helpers for numbers, names and times. No Android dependencies, so they're unit tested. */
object PhoneText {

    /** The letters printed under each keypad digit. */
    fun keyLetters(digit: Char): String = when (digit) {
        '2' -> "ABC"
        '3' -> "DEF"
        '4' -> "GHI"
        '5' -> "JKL"
        '6' -> "MNO"
        '7' -> "PQRS"
        '8' -> "TUV"
        '9' -> "WXYZ"
        '0' -> "+"
        else -> ""
    }

    private fun t9(c: Char): Char? = when (c.lowercaseChar()) {
        in 'a'..'c' -> '2'
        in 'd'..'f' -> '3'
        in 'g'..'i' -> '4'
        in 'j'..'l' -> '5'
        in 'm'..'o' -> '6'
        in 'p'..'s' -> '7'
        in 't'..'v' -> '8'
        in 'w'..'z' -> '9'
        in '0'..'9' -> c
        else -> null
    }

    private fun stripAccents(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    /** Each word of [name] as keypad digits: "Claire Dunn" → ["252473", "3866"]. */
    fun t9Words(name: String): List<String> =
        stripAccents(name).split(Regex("[^\\p{L}\\p{N}]+"))
            .map { word -> word.mapNotNull(::t9).joinToString("") }
            .filter { it.isNotEmpty() }

    /** Digits only, keeping one leading plus: "+1 (555) 010-2030" → "+15550102030". */
    fun normalize(number: String): String {
        val trimmed = number.trim()
        val digits = trimmed.filter { it.isDigit() }
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }

    /**
     * Keypad search: [query] (digits) matches when a word of the name, or the name run together,
     * starts with it, or when the number contains it.
     */
    fun matches(name: String, number: String, query: String): Boolean {
        val q = query.filter { it.isDigit() }
        if (q.isEmpty()) return false
        if (number.filter { it.isDigit() }.contains(q)) return true
        val words = t9Words(name)
        if (words.any { it.startsWith(q) }) return true
        // "cd" for Claire Dunn: initials, then the run-together name from any word.
        if (words.size > 1 && words.joinToString("") { it.take(1) }.startsWith(q)) return true
        return words.indices.any { i -> words.drop(i).joinToString("").startsWith(q) }
    }

    /** Text search: case- and accent-insensitive name match, or a digits match in the number. */
    fun matchesText(name: String, number: String, query: String): Boolean {
        val q = stripAccents(query.trim()).lowercase()
        if (q.isEmpty()) return true
        if (stripAccents(name).lowercase().contains(q)) return true
        val looksLikeNumber = q.all { it.isDigit() || it in " +-()" }
        val digits = q.filter { it.isDigit() }
        return looksLikeNumber && digits.isNotEmpty() && number.filter { it.isDigit() }.contains(digits)
    }

    /** One or two letters for a monogram. */
    fun initials(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { w -> w.firstOrNull()?.isLetterOrDigit() == true }
        return when {
            words.isEmpty() -> ""
            words.size == 1 -> words[0].take(1).uppercase()
            else -> (words.first().take(1) + words.last().take(1)).uppercase()
        }
    }

    /** Call timer: 0:05, 12:34, 1:02:03. */
    fun duration(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }

    /** Spoken-style length for the Recents list: "45 sec", "3 min", "1 hr 4 min". */
    fun shortDuration(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        return when {
            s < 60 -> "$s sec"
            s < 3600 -> "${s / 60} min"
            else -> if ((s % 3600) / 60 == 0L) "${s / 3600} hr" else "${s / 3600} hr ${(s % 3600) / 60} min"
        }
    }

    /** "Just now", "12 min ago", "09:41", "Yesterday", "Mon", "12 Mar", "12 Mar 2024". */
    fun whenLabel(
        epochMillis: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        is24Hour: Boolean = true,
        locale: Locale = Locale.getDefault(),
    ): String {
        val diff = nowMillis - epochMillis
        if (diff in 0 until 60_000) return "Just now"
        if (diff in 60_000 until 3_600_000) return "${diff / 60_000} min ago"
        val then = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val days = ChronoUnit.DAYS.between(then.toLocalDate(), now.toLocalDate())
        return when {
            days == 0L -> then.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale))
            days == 1L -> "Yesterday"
            days in 2..6 -> then.format(DateTimeFormatter.ofPattern("EEE", locale))
            then.year == now.year -> then.format(DateTimeFormatter.ofPattern("d MMM", locale))
            else -> then.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
        }
    }
}
