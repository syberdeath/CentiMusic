package com.centimusic.player

import com.centimusic.player.data.backup.Backup
import com.centimusic.player.data.backup.BackupEdit
import com.centimusic.player.data.backup.BackupException
import com.centimusic.player.data.backup.BackupFile
import com.centimusic.player.data.backup.BackupLike
import com.centimusic.player.data.backup.BackupPlay
import com.centimusic.player.data.backup.BackupPlaylist
import com.centimusic.player.data.backup.SongMatcher
import com.centimusic.player.data.backup.SongRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric for the phone's own org.json.
@RunWith(RobolectricTestRunner::class)
class BackupFileTest {
    private val a = SongRef("content://a/1", "Night \"Bus\"", "Dune Théory", 200_000, "Music/")
    private val b = SongRef("content://a/2", "Coastline", "Mira Sol", 180_000, "Music/Beach/")

    @Test fun everythingComesBack() {
        val backup = Backup(
            createdAt = 1_700_000_000_000,
            playlists = listOf(BackupPlaylist("Late drive", 5, listOf(a, b, a)), BackupPlaylist("Empty", 6, emptyList())),
            likes = listOf(BackupLike(b, 7)),
            plays = listOf(BackupPlay(a, 8, 12)),
            edits = listOf(BackupEdit(b, "Shore", null, "")),
            settings = mapOf("theme_mode" to "NEON", "fade_seconds" to 4, "skip_silence" to true, "pulse_intensity_NEON" to 1.25f, "hidden_folders" to setOf("x", "y")),
        )
        assertEquals(backup, BackupFile.read(BackupFile.write(backup)))
    }

    @Test fun refusesOtherFiles() {
        for (text in listOf("", "hello", "[]", "{}", """{"app":"Other"}""", """{"app":"CentiMusic","version":99}""",
            """{"app":"CentiMusic","version":1,"songs":[],"favorites":[{"song":3}]}""")) {
            assertThrows(BackupException::class.java) { BackupFile.read(text) }
        }
    }

    @Test fun findsSongsOnThisPhone() {
        val here = SongMatcher(listOf(
            SongRef("m/1", "Coastline", "Mira Sol", 180_400, "Download/"),
            SongRef("m/2", "Something else", "Kairo", 90_000, "Music/"),
            SongRef("m/3", "Night \"Bus\"", "DT", 201_000, "Music/"),
        ))
        assertEquals("m/1", here.find(b))
        // Same id as another song on the new phone: the title decides.
        assertEquals("m/1", here.find(b.copy(id = "m/2")))
        assertEquals("m/3", here.find(a))
        assertEquals("m/2", here.find(SongRef("x", "My own title", "Me", 90_000, "Music/")))
        assertNull(here.find(SongRef("x", "Missing", "Me", 90_000, "Other/")))
    }
}
