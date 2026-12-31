package com.centikeys.keyboard

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max

/** A point on the keyboard, in key widths. */
data class SwipePoint(val x: Float, val y: Float) {
    fun to(o: SwipePoint) = hypot(x - o.x, y - o.y)
}

/**
 * Works out the word drawn by sliding over the letters: words that start and end near the ends of the
 * stroke are compared with it point by point, and between close ones the more common word wins.
 */
class SwipeDecoder(private val lexicon: Lexicon) {
    /** The likeliest words, best first; empty when nothing fits. [own] are the user's own words. */
    fun decode(path: List<SwipePoint>, keys: Map<Char, SwipePoint>, own: List<String> = emptyList(), limit: Int = 3): List<String> {
        if (path.size < 2 || keys.isEmpty()) return emptyList()
        val length = lengthOf(path)
        val drawn = resample(path)
        val starts = nearby(path.first(), keys)
        val ends = nearby(path.last(), keys)
        val found = ArrayList<Pair<String, Float>>()
        fun offer(word: String, rank: Int) {
            if (word.length < 2 || word.last() !in ends) return
            val ideal = pathOf(word, keys) ?: return
            val idealLength = lengthOf(ideal)
            if (abs(idealLength - length) > 1.2f + 0.3f * max(idealLength, length)) return
            val shape = resample(ideal)
            var sum = 0f
            for (i in 0 until SAMPLES) sum += drawn[i].to(shape[i])
            val off = sum / SAMPLES
            if (off > MAX_OFF) return
            found += word to off * 6f + 0.28f * ln(rank + 10f)
        }
        for (c in starts) lexicon.startingWith(c).forEachIndexed { _, word -> offer(word, lexicon.rank(word) ?: return@forEachIndexed) }
        for (word in own) if (word.isNotEmpty() && word[0] in starts && !lexicon.knows(word)) offer(word, OWN_RANK)
        return found.sortedBy { it.second }.map { it.first }.distinct().take(limit)
    }

    private fun nearby(p: SwipePoint, keys: Map<Char, SwipePoint>): Set<Char> {
        val near = keys.filterValues { it.to(p) < 1.25f }.keys
        return near.ifEmpty { setOf(keys.minByOrNull { it.value.to(p) }!!.key) }
    }

    /** The straight lines from letter to letter; null when a letter isn't on the keyboard. */
    private fun pathOf(word: String, keys: Map<Char, SwipePoint>): List<SwipePoint>? {
        val out = ArrayList<SwipePoint>(word.length)
        for (c in word) {
            if (c == '\'') continue
            val p = keys[c] ?: return null
            if (out.lastOrNull() != p) out += p
        }
        return out
    }

    companion object {
        private const val SAMPLES = 32
        private const val MAX_OFF = 0.95f
        private const val OWN_RANK = 300

        fun lengthOf(path: List<SwipePoint>): Float {
            var sum = 0f
            for (i in 1 until path.size) sum += path[i - 1].to(path[i])
            return sum
        }

        /** The same line as evenly spaced points, so slow and fast parts count alike. */
        internal fun resample(path: List<SwipePoint>): List<SwipePoint> {
            val step = lengthOf(path) / (SAMPLES - 1)
            if (path.size == 1 || step <= 0f) return List(SAMPLES) { path.first() }
            val out = ArrayList<SwipePoint>(SAMPLES)
            out += path.first()
            var from = path.first()
            var i = 1
            var need = step
            while (out.size < SAMPLES - 1 && i < path.size) {
                val to = path[i]
                val d = from.to(to)
                if (d >= need) {
                    val t = need / d
                    from = SwipePoint(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t)
                    out += from
                    need = step
                } else {
                    need -= d
                    from = to
                    i++
                }
            }
            while (out.size < SAMPLES) out += path.last()
            return out
        }
    }
}
