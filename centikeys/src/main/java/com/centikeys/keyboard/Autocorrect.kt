package com.centikeys.keyboard

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.min

/**
 * Finds the word a typo was meant to be. It is careful rather than eager: short words are only fixed
 * when they are well-known typos, so names and other languages are mostly left alone.
 */
class Autocorrect(private val lexicon: Lexicon, layout: LetterLayout = LetterLayout.QWERTY) {
    /** Where each letter sits, in key widths, to tell a slip onto a neighbour from another word. */
    private val spots: Map<Char, Pair<Float, Float>> = buildMap {
        listOf(layout.top, layout.middle, layout.bottom).forEachIndexed { y, row ->
            row.forEachIndexed { x, c -> put(c, x + (10 - row.length) / 2f to y.toFloat()) }
        }
    }

    private fun near(a: Char, b: Char): Boolean {
        val p = spots[a] ?: return false
        val q = spots[b] ?: return false
        return hypot(p.first - q.first, p.second - q.second) < 1.3f
    }

    /**
     * The correction for [typed], or null to leave it. [keep] says whether the user wants a word left
     * as it is, and [usual] that they type it often; [sentenceStart] matters for capitals: elsewhere a capital means a name.
     */
    fun fix(typed: String, sentenceStart: Boolean, keep: (String) -> Boolean = { false }, usual: (String) -> Boolean = { false }): String? {
        if (typed.isEmpty() || typed.drop(1).any { it.isUpperCase() }) return null
        val word = typed.lowercase()
        if (keep(word)) return null
        always[word]?.let { return if (typed[0].isUpperCase()) it.replaceFirstChar { c -> c.uppercase() } else it }
        if (typed[0].isUpperCase() && !sentenceStart) return null
        if (word.length < 4 || lexicon.knows(word) || word in OTHER_LANGUAGES || usual(word) || word.any { it !in 'a'..'z' && it != '\'' }) return null
        val (best, cost) = nearest(word) ?: return null
        val limit = when (word.length) { 4 -> 1.55f; 5 -> 2.2f; else -> 2.9f }
        if (cost > limit) return null
        return if (typed[0].isUpperCase()) best.replaceFirstChar { it.uppercase() } else best
    }

    /** The closest word and how unlikely it is (lower is better). */
    private fun nearest(word: String): Pair<String, Float>? {
        var best: String? = null
        var bestCost = Float.MAX_VALUE
        fun offer(candidate: String, edit: Float) {
            val rank = lexicon.rank(candidate) ?: return
            val cost = edit + 0.5f * log10(rank + 10f) + if (candidate[0] != word[0]) 0.8f else 0f
            if (cost < bestCost) { best = candidate; bestCost = cost }
        }
        val letters = 'a'..'z'
        for (i in word.indices) {
            val head = word.substring(0, i)
            val c = word[i]
            val before = word.getOrNull(i - 1)
            val after = word.getOrNull(i + 1)
            // One letter too many.
            offer(head + word.substring(i + 1), if (c == before || c == after) 0.2f else if (before?.let { near(c, it) } == true || after?.let { near(c, it) } == true) 0.4f else 0.7f)
            // Two letters the wrong way round.
            if (after != null && after != c) offer(head + after + c + word.substring(i + 2), 0.1f)
            for (l in letters) if (l != c) {
                offer(head + l + word.substring(i + 1), if (near(c, l)) 0.45f else if (c in VOWELS && l in VOWELS) 0.6f else 1.5f)
            }
        }
        // One letter missing.
        for (i in 0..word.length) {
            val head = word.substring(0, i)
            val tail = word.substring(i)
            for (l in letters) offer(head + l + tail, if (l == word.getOrNull(i - 1) || l == word.getOrNull(i)) 0.2f else 0.6f)
            offer("$head'$tail", 0.1f)
        }
        // Longer words may have two slips, as in "tommorow".
        if (word.length >= 7) {
            for (candidate in lexicon.startingWith(word[0])) {
                if (abs(candidate.length - word.length) <= 2 && withinTwo(word, candidate)) offer(candidate, 1.2f)
            }
        }
        return best?.let { it to bestCost }
    }

    companion object {
        /** Everyday chat words that look like slips of an English word but aren't. */
        private val OTHER_LANGUAGES = (
            "sige lang yung kasi naman talaga ngayon bukas kahapon opo salamat ingat tara grabe sana wala meron gusto ayaw pero " +
                "kapag habang lahat bahay trabaho kain tulog uwi gising bakit kailan paano saan sino hindi oras araw gabi umaga hapon " +
                "mahal kita kayo tayo kami sila nila namin natin ninyo dito diyan doon hola gracias buenos dias noche amigo amiga " +
                "habibi habibti yalla shukran inshallah mashallah wallah khalas haha hehe hihi hahaha"
            ).split(' ').toSet()

        private const val VOWELS = "aeiou"

        /** Missing apostrophes, and common slips too short to work out. */
        private val always = (
            "i:I im:I'm ive:I've dont:don't didnt:didn't doesnt:doesn't cant:can't wont:won't isnt:isn't wasnt:wasn't " +
                "arent:aren't werent:weren't couldnt:couldn't wouldnt:wouldn't shouldnt:shouldn't hasnt:hasn't havent:haven't hadnt:hadn't " +
                "youre:you're youve:you've youll:you'll theyre:they're theyve:they've theyll:they'll weve:we've thats:that's whats:what's " +
                "theres:there's shes:she's hes:he's teh:the hte:the eht:the adn:and nad:and anf:and yuo:you oyu:you " +
                "taht:that thta:that waht:what whta:what tiem:time alot:a_lot"
            ).split(' ').associate { it.substringBefore(':') to it.substringAfter(':').replace('_', ' ') }

        /** Whether two edits (a letter added, dropped, changed or swapped) turn [a] into [b]. */
        internal fun withinTwo(a: String, b: String): Boolean {
            val width = b.length + 1
            var older = IntArray(width)
            var previous = IntArray(width) { it }
            var row = IntArray(width)
            for (i in 1..a.length) {
                row[0] = i
                var least = i
                for (j in 1..b.length) {
                    val same = if (a[i - 1] == b[j - 1]) 0 else 1
                    var d = min(min(previous[j] + 1, row[j - 1] + 1), previous[j - 1] + same)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d = min(d, older[j - 2] + 1)
                    row[j] = d
                    least = min(least, d)
                }
                if (least > 2) return false
                val spare = older
                older = previous
                previous = row
                row = spare
            }
            return previous[b.length] <= 2
        }
    }
}
