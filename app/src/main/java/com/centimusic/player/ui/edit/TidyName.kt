package com.centimusic.player.ui.edit

/** A cleaner title, and the artist if the messy one held it. */
data class Tidied(val title: String, val artist: String?)

/** Suggests a proper name for songs called things like "03 - Artist - Title (Official Video)_320kbps". */
object TidyName {
    private val EXTRA = Regex(
        """[\[(](official|lyrics?|lyric video|music video|audio|video|hd|hq|4k|\d+ ?kbps|visuali[sz]er|with lyrics)[^\])]*[\])]""",
        RegexOption.IGNORE_CASE,
    )
    private val TAIL = Regex("""[ _-]*(\d{2,3} ?kbps|\.mp3|\.m4a|\.flac|\.wav|\.ogg|official (music )?video|official audio)$""", RegexOption.IGNORE_CASE)
    private val TRACK = Regex("""^\d{1,3}(\s*[-.)_]\s*|\s+-\s+)(?=\D)""")
    private val UNKNOWN = setOf("", "unknown", "unknown artist", "<unknown>")

    /** Null when there is nothing to tidy. */
    fun of(title: String, artist: String): Tidied? {
        var t = title.trim()
        if (' ' !in t) t = t.replace('_', ' ')
        t = EXTRA.replace(t, " ")
        while (true) {
            val shorter = TAIL.replace(t, "")
            if (shorter == t) break
            t = shorter
        }
        t = TRACK.replace(t.trim(), "").replace(Regex("\\s+"), " ").trim(' ', '-', '_')
        var by: String? = null
        val parts = t.split(" - ", limit = 2).map { it.trim() }
        if (parts.size == 2 && parts.all { it.isNotEmpty() }) {
            if (artist.trim().lowercase() in UNKNOWN) {
                by = parts[0]
                t = parts[1]
            } else if (parts[0].equals(artist.trim(), ignoreCase = true)) {
                t = parts[1]
            }
        }
        return if (t.isEmpty() || (t == title.trim() && by == null)) null else Tidied(t, by)
    }
}
