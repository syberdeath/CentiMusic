package com.centikeys.keyboard

/**
 * Words the user types, with how often, kept only on the phone. Suggestions put the user's own words
 * first. Plain Kotlin; [DictionaryStore] loads and saves it.
 */
class PersonalDictionary(private val max: Int = 3_000) {
    private val counts = LinkedHashMap<String, Int>()

    val size: Int get() = counts.size

    /** Remembers [word] (lowercase key, original form kept on first sight). */
    fun learn(word: String) {
        val w = word.trim('\'', '-')
        if (w.length < 2 || w.length > 30 || w.none { it.isLetter() } || w.any { it.isDigit() }) return
        val key = w.lowercase()
        counts[key] = (counts[key] ?: 0) + 1
        if (counts.size > max) {
            // Forget the least used word.
            counts.minByOrNull { it.value }?.key?.let(counts::remove)
        }
    }

    /** The user's words starting with [prefix], most used first. */
    fun complete(prefix: String, limit: Int = 3): List<String> {
        if (prefix.isEmpty()) return emptyList()
        val p = prefix.lowercase()
        return counts.entries
            .filter { it.key.startsWith(p) && it.key != p && it.value >= 2 }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }

    /** The words used at least [times] times. */
    fun usual(times: Int): List<String> = counts.entries.filter { it.value >= times }.map { it.key }

    fun uses(word: String): Int = counts[word.lowercase()] ?: 0

    fun clear() = counts.clear()

    /** One "word<TAB>count" per line. */
    fun serialize(): String = counts.entries.joinToString("\n") { "${it.key}\t${it.value}" }

    fun load(text: String) {
        counts.clear()
        text.lineSequence().forEach { line ->
            val parts = line.split('\t')
            if (parts.size == 2) parts[1].toIntOrNull()?.let { counts[parts[0]] = it }
        }
    }
}
