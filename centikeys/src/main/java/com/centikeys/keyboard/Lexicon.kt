package com.centikeys.keyboard

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The English word list, most used first (assets/words_en.txt). A line starting with "!" is a real
 * word that is never suggested. Read once, off the main thread, and shared by the whole app.
 */
class Lexicon(lines: Sequence<String>) {
    private val ranks = HashMap<String, Int>(60_000)
    private val byFirst = HashMap<Char, ArrayList<String>>()
    private val quiet = HashSet<String>()

    init {
        lines.forEach { line ->
            when {
                line.isEmpty() -> Unit
                line[0] == '!' -> quiet += line.substring(1)
                ranks.putIfAbsent(line, ranks.size) == null -> byFirst.getOrPut(line[0]) { ArrayList() }.add(line)
            }
        }
    }

    /** 0 for the most used word; null for a word not in the list. */
    fun rank(word: String): Int? = ranks[word]

    fun knows(word: String): Boolean = word in ranks || word in quiet

    /** Words starting with [c], most used first. */
    fun startingWith(c: Char): List<String> = byFirst[c].orEmpty()

    fun complete(prefix: String, limit: Int): List<String> {
        if (prefix.isEmpty()) return emptyList()
        return startingWith(prefix[0]).asSequence().filter { it.length > prefix.length && it.startsWith(prefix) }.take(limit).toList()
    }

    companion object {
        /** Null until [load] has finished; typing never waits for it. */
        @Volatile var current: Lexicon? = null
            private set

        suspend fun load(context: Context): Lexicon = current ?: withContext(Dispatchers.IO) {
            context.applicationContext.assets.open("words_en.txt").bufferedReader().useLines { Lexicon(it) }
        }.also { current = it }
    }
}
