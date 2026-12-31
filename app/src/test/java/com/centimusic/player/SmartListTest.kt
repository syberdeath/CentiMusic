package com.centimusic.player

import com.centimusic.player.data.media.Library
import com.centimusic.player.data.media.Song
import com.centimusic.player.data.media.SongSource
import com.centimusic.player.ui.edit.Tidied
import com.centimusic.player.ui.edit.TidyName
import com.centimusic.player.ui.library.SmartList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartListTest {
    private val library = Library.from(
        listOf("a", "b", "c", "d").mapIndexed { i, id -> Song(id, "Song $id", "Artist", "Album", 1, 180_000L + i, 0, 2020, 0, "Music", source = SongSource.MEDIA_STORE) },
    )

    @Test fun playlistsFillThemselves() {
        val day = 86_400_000L
        val now = 1_000 * day
        val counts = mapOf("a" to 2, "b" to 9, "c" to 1)
        val last = mapOf("a" to now - 40 * day, "b" to now - day, "c" to now - 90 * day)
        fun ids(list: SmartList) = list.songs(library, counts, last, now).map { it.id }
        assertEquals(listOf("b", "a"), ids(SmartList.MOST_PLAYED))
        assertEquals(listOf("c", "a"), ids(SmartList.NOT_LATELY))
        assertEquals(listOf("d"), ids(SmartList.NEVER))
    }

    @Test fun messyNamesAreTidied() {
        assertEquals(Tidied("Hollow Moon", "Ezra Vale"), TidyName.of("03 - Ezra Vale - Hollow Moon (Official Video)", "Unknown artist"))
        assertEquals(Tidied("Hollow Moon", null), TidyName.of("Ezra Vale - Hollow Moon [HD]", "Ezra Vale"))
        assertEquals(Tidied("Hollow Moon", null), TidyName.of("hollow_moon_320kbps.mp3".replace("hollow_moon", "Hollow_Moon"), "Ezra Vale"))
        // Names that are fine stay as they are.
        for (t in listOf("Hollow Moon", "99 Problems", "7 rings", "1979", "Video Killed the Radio Star", "Part 1 - Dawn")) assertNull(t, TidyName.of(t, "Ezra Vale"))
    }
}
