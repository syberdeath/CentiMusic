package com.centimusic.player.data.lyrics

/** One line of lyrics; [timeMs] is when it is sung, or -1 when the lyrics carry no times. */
data class LyricLine(val timeMs: Long, val text: String)

/** Where lyrics came from, shown under them. */
enum class LyricsSource(val label: String) {
    CHOSEN("From the file you chose"),
    FOLDER("From your lyrics folder"),
    BESIDE("From the lyrics file beside the song"),
    EMBEDDED("From the song file"),
}

data class Lyrics(val lines: List<LyricLine>, val synced: Boolean, val source: LyricsSource? = null) {
    /** The line being sung at [positionMs], or -1 before the first one (or when there are no times). */
    fun lineAt(positionMs: Long): Int {
        if (!synced) return -1
        var lo = 0
        var hi = lines.size - 1
        var found = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (lines[mid].timeMs <= positionMs) { found = mid; lo = mid + 1 } else hi = mid - 1
        }
        return found
    }
}

/** Reads lyrics text: the .lrc format with times, or plain words. */
object LrcParser {
    private val TIME = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val TAG = Regex("""^\s*\[([A-Za-z#]+)\s*:(.*)]\s*$""")
    /** Word-by-word times inside a line, <mm:ss.xx>; the line's own time is enough here. */
    private val WORD_TIME = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")

    fun parse(raw: String): Lyrics? {
        val timed = ArrayList<LyricLine>()
        val plain = ArrayList<String>()
        var offset = 0L
        for (line in raw.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            val stamps = ArrayList<Long>()
            var rest = line.trim()
            // Times lead the line; a repeated chorus line can carry several.
            while (true) {
                val m = TIME.find(rest)?.takeIf { it.range.first == 0 } ?: break
                stamps += millis(m)
                rest = rest.substring(m.range.last + 1).trimStart()
            }
            if (stamps.isEmpty()) {
                val tag = TAG.matchEntire(line)
                if (tag != null) {
                    if (tag.groupValues[1].equals("offset", ignoreCase = true)) offset = tag.groupValues[2].trim().removePrefix("+").toLongOrNull() ?: 0L
                    continue
                }
                plain += line.trimEnd()
            } else {
                val text = rest.replace(WORD_TIME, "").replace(Regex(" {2,}"), " ").trim()
                stamps.forEach { timed += LyricLine(it, text) }
            }
        }
        if (timed.any { it.text.isNotEmpty() }) {
            // A positive offset means the words come sooner.
            val lines = timed.map { it.copy(timeMs = (it.timeMs - offset).coerceAtLeast(0L)) }.sortedBy { it.timeMs }
            return Lyrics(lines, synced = true)
        }
        return plain(plain)
    }

    /** Lines with times read from elsewhere (an ID3 SYLT frame). */
    fun timed(lines: List<LyricLine>): Lyrics? =
        lines.filter { it.timeMs >= 0 }.sortedBy { it.timeMs }.takeIf { l -> l.any { it.text.isNotBlank() } }?.let { Lyrics(it, synced = true) }

    private fun plain(lines: List<String>): Lyrics? {
        val trimmed = lines.dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }
        if (trimmed.isEmpty()) return null
        return Lyrics(trimmed.map { LyricLine(-1L, it.trim()) }, synced = false)
    }

    private fun millis(m: MatchResult): Long {
        val (min, sec, frac) = m.destructured
        val ms = when (frac.length) {
            0 -> 0L
            1 -> frac.toLong() * 100
            2 -> frac.toLong() * 10
            else -> frac.toLong()
        }
        return min.toLong() * 60_000 + sec.toLong() * 1_000 + ms
    }
}

/** Matches lyrics files to songs by name. */
object LyricsNames {
    /** Lower case, without punctuation or accents, so "Nova – Night Bus.lrc" meets "nova - night bus". */
    fun normal(name: String): String =
        java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase()
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    /** The names a lyrics file for this song may have (without .lrc), best first. */
    fun candidates(fileName: String?, title: String, artist: String): List<String> =
        listOfNotNull(fileName?.substringBeforeLast('.'), "$artist - $title", "$title - $artist", title)
            .map(::normal).filter { it.isNotEmpty() }.distinct()
}
