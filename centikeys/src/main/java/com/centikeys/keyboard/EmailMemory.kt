package com.centikeys.keyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Email addresses the user has typed, with how often, kept only on the phone. Plain Kotlin;
 * [EmailStore] loads and saves it.
 */
class EmailMemory(private val max: Int = 50) {
    /** Oldest use first. */
    private val counts = LinkedHashMap<String, Int>()

    /** Every address, latest first. */
    val all: List<String> get() = counts.keys.reversed()

    fun learn(address: String) {
        if (!isAddress(address)) return
        // Capitals don't make a different address; the latest spelling is kept.
        val known = counts.keys.firstOrNull { it.equals(address, ignoreCase = true) }
        val times = known?.let(counts::remove) ?: 0
        counts[address] = times + 1
        if (counts.size > max) counts.keys.firstOrNull()?.let(counts::remove)
    }

    /** Addresses starting with [prefix] (all of them when it's empty): most used first, then latest. */
    fun complete(prefix: String, limit: Int = 3): List<String> = counts.entries.reversed()
        .filter { it.key.startsWith(prefix, ignoreCase = true) && !it.key.equals(prefix, ignoreCase = true) }
        .sortedByDescending { it.value }
        .take(limit)
        .map { it.key }

    fun remove(address: String) {
        counts.remove(address)
    }

    fun clear() = counts.clear()

    /** One "address<TAB>count" per line. */
    fun serialize(): String = counts.entries.joinToString("\n") { "${it.key}\t${it.value}" }

    fun load(text: String) {
        counts.clear()
        text.lineSequence().forEach { line ->
            val parts = line.split('\t')
            if (parts.size == 2) parts[1].toIntOrNull()?.let { counts[parts[0]] = it }
        }
    }

    companion object {
        private val address = Regex("""[A-Za-z0-9_%+-]+(\.[A-Za-z0-9_%+-]+)*@([A-Za-z0-9-]+\.)+[A-Za-z]{2,}""")
        private val emailWord = Regex("""\be-?mail\b""", RegexOption.IGNORE_CASE)
        private val otherWord = Regex("""\b(search|subject)\b""", RegexOption.IGNORE_CASE)
        private val domains = listOf("gmail.com", "yahoo.com", "outlook.com", "hotmail.com", "icloud.com")

        fun isAddress(text: String): Boolean = text.length <= 100 && address.matches(text)

        private fun inAddress(c: Char) = c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "._%+-@"

        /** The part of an address just before the cursor, or "" after a space. */
        fun tokenBefore(text: CharSequence?): String = text?.toString().orEmpty().takeLastWhile(::inAddress)

        /** The rest of it, when the cursor is inside an address. */
        fun tokenAfter(text: CharSequence?): String = text?.toString().orEmpty().takeWhile(::inAddress)

        /** Remembered addresses for [token]; once there's an @, also common ones to finish it with. */
        fun suggest(token: String, memory: EmailMemory?, limit: Int = 4): List<String> {
            val at = token.indexOf('@')
            val endings = if (at > 0) {
                val typed = token.substring(at + 1)
                domains.filter { it.startsWith(typed, ignoreCase = true) && it != typed.lowercase() }.map { token.substring(0, at + 1) + it }
            } else {
                emptyList()
            }
            return (memory?.complete(token).orEmpty() + endings).distinctBy { it.lowercase() }.take(limit)
        }

        /** Fields made for an address, and one-line fields that say so in their hint or name. */
        fun isEmailField(inputType: Int, imeOptions: Int, hint: CharSequence?, name: String?): Boolean {
            if (inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return false
            when (inputType and InputType.TYPE_MASK_VARIATION) {
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> return true
            }
            if (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0) return false
            if (imeOptions and EditorInfo.IME_MASK_ACTION == EditorInfo.IME_ACTION_SEARCH) return false
            return listOfNotNull(hint, name).any { emailWord.containsMatchIn(it) && !otherWord.containsMatchIn(it) }
        }
    }
}
