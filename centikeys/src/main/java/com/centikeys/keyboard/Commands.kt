package com.centikeys.keyboard

/** A `/command` being typed: what to replace (the last [length] characters) and what's offered. */
data class CommandMatch(val length: Int, val options: List<CommandOption>)

/** One suggestion in the command bar: [label] shown, [replacement] typed in place of the command. */
data class CommandOption(val label: String, val replacement: String, val complete: Boolean)

/**
 * Keyboard commands: type `/` and a name (and maybe arguments) to get a result to tap.
 * Plain Kotlin; times and dates come in as already-formatted text so this stays testable.
 */
object Commands {
    data class Command(val name: String, val hint: String)

    val all = listOf(
        Command("time", "Insert the time"),
        Command("date", "Insert the date"),
        Command("calc", "Calculate, e.g. /calc 12*8"),
        Command("upper", "UPPERCASE text"),
        Command("lower", "lowercase text"),
        Command("title", "Title Case Text"),
        Command("shrug", "¯\\_(ツ)_/¯"),
        Command("flip", "Turn text upside down"),
        Command("tableflip", "(╯°□°)╯︵ ┻━┻"),
    )

    private val pattern = Regex("""(?:^|\s)/([a-z]*)(?: (.*))?$""")

    /** The command at the end of [before], with its options; null when no command is being typed. */
    fun match(before: CharSequence, time: String, date: String): CommandMatch? {
        val line = before.toString().substringAfterLast('\n')
        val m = pattern.find(line) ?: return null
        val name = m.groupValues[1]
        val args = m.groupValues[2]
        val typed = m.value.trimStart()
        val exact = all.firstOrNull { it.name == name }
        val options = mutableListOf<CommandOption>()
        if (exact != null) {
            run(exact.name, args, time, date)?.let { options += CommandOption("= $it", it, complete = true) }
        }
        if (args.isEmpty()) {
            // Still choosing a command: offer the ones that match what's typed.
            all.filter { it.name.startsWith(name) && it.name != exact?.name }
                .take(3 - options.size.coerceAtMost(3))
                .forEach { options += CommandOption("/${it.name}", "/${it.name} ", complete = false) }
        }
        if (options.isEmpty()) return null
        return CommandMatch(typed.length, options.take(3))
    }

    /** The result of a command, or null if it needs arguments that aren't there (or don't work). */
    fun run(name: String, args: String, time: String, date: String): String? = when (name) {
        "time" -> time
        "date" -> date
        "shrug" -> "¯\\_(ツ)_/¯"
        "tableflip" -> "(╯°□°)╯︵ ┻━┻"
        "calc" -> Calculator.evaluate(args)?.let(Calculator::format)
        "upper" -> args.takeIf { it.isNotBlank() }?.uppercase()
        "lower" -> args.takeIf { it.isNotBlank() }?.lowercase()
        "title" -> args.takeIf { it.isNotBlank() }?.split(" ")?.joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
        "flip" -> args.takeIf { it.isNotBlank() }?.let(::flip)
        else -> null
    }

    private val flipMap = mapOf(
        'a' to 'ɐ', 'b' to 'q', 'c' to 'ɔ', 'd' to 'p', 'e' to 'ǝ', 'f' to 'ɟ', 'g' to 'ƃ', 'h' to 'ɥ', 'i' to 'ᴉ',
        'j' to 'ɾ', 'k' to 'ʞ', 'l' to 'l', 'm' to 'ɯ', 'n' to 'u', 'o' to 'o', 'p' to 'd', 'q' to 'b', 'r' to 'ɹ',
        's' to 's', 't' to 'ʇ', 'u' to 'n', 'v' to 'ʌ', 'w' to 'ʍ', 'x' to 'x', 'y' to 'ʎ', 'z' to 'z',
        '.' to '˙', ',' to '\'', '?' to '¿', '!' to '¡', '(' to ')', ')' to '(',
    )

    private fun flip(text: String) = text.lowercase().reversed().map { flipMap[it] ?: it }.joinToString("")
}

/** A small calculator: + - * / % ^, parentheses and decimals. */
object Calculator {
    fun evaluate(expr: String): Double? {
        val cleaned = expr.replace('×', '*').replace('÷', '/').replace(" ", "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            val p = Parser(cleaned)
            val v = p.expression()
            if (p.pos != cleaned.length || v.isNaN() || v.isInfinite()) null else v
        }.getOrNull()
    }

    /** Whole numbers without ".0"; others to at most 8 decimals. */
    fun format(v: Double): String =
        if (v == Math.rint(v) && kotlin.math.abs(v) < 1e15) v.toLong().toString()
        else "%.8f".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.')

    private class Parser(val s: String) {
        var pos = 0
        fun expression(): Double {
            var v = term()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val r = term()
                v = if (op == '+') v + r else v - r
            }
            return v
        }
        fun term(): Double {
            var v = power()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/' || s[pos] == '%')) {
                val op = s[pos++]
                val r = power()
                v = when (op) {
                    '*' -> v * r
                    '/' -> v / r
                    else -> v % r
                }
            }
            return v
        }
        fun power(): Double {
            val base = unary()
            if (pos < s.length && s[pos] == '^') {
                pos++
                return Math.pow(base, power())
            }
            return base
        }
        fun unary(): Double {
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -unary()
            }
            if (pos < s.length && s[pos] == '+') {
                pos++
                return unary()
            }
            return atom()
        }
        fun atom(): Double {
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = expression()
                require(pos < s.length && s[pos] == ')')
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            require(pos > start)
            return s.substring(start, pos).toDouble()
        }
    }
}
