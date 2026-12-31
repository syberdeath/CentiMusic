package com.centimusic.player.ui.library

import com.centimusic.player.data.media.Library
import com.centimusic.player.data.media.Song

/** Playlists that fill themselves from what has been listened to. */
enum class SmartList(val title: String, val blurb: String, val empty: String) {
    MOST_PLAYED("Most played", "Your favourites by plays", "Songs you play more than once will show up here."),
    NOT_LATELY("Not played lately", "Not heard for a month", "Songs you haven't played for a month will show up here."),
    NEVER("Never played", "Still to discover", "You have played every song at least once.");

    /** [counts] and [last] are how often and when each media id was played. */
    fun songs(library: Library, counts: Map<String, Int>, last: Map<String, Long>, now: Long): List<Song> {
        // A hidden duplicate's plays count for the copy that is shown.
        fun <T> perSong(values: Map<String, T>, merge: (T, T) -> T): Map<String, T> = buildMap {
            values.forEach { (id, v) -> library.byId[id]?.id?.let { put(it, get(it)?.let { old -> merge(old, v) } ?: v) } }
        }
        return when (this) {
            MOST_PLAYED -> perSong(counts, Int::plus).let { c -> library.songs.filter { (c[it.id] ?: 0) >= 2 }.sortedByDescending { c[it.id] } }.take(LIMIT)
            NOT_LATELY -> perSong(last, ::maxOf).let { l -> library.songs.filter { s -> l[s.id]?.let { now - it > MONTH_MS } == true }.sortedBy { l[it.id] } }.take(LIMIT)
            NEVER -> perSong(last, ::maxOf).let { l -> library.songs.filter { it.id !in l } }
        }
    }

    private companion object {
        const val LIMIT = 100
        const val MONTH_MS = 30L * 24 * 60 * 60 * 1000
    }
}
