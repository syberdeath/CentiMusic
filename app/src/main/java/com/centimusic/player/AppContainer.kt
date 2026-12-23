package com.centimusic.player

import com.centimusic.player.data.backup.BackupRepository
import com.centimusic.player.data.lyrics.LyricsRepository
import android.content.Context
import com.centimusic.player.data.database.AppDatabase
import com.centimusic.player.data.media.MusicRepository
import com.centimusic.player.data.preferences.PreferencesRepository
import com.centimusic.player.data.repository.FavoritesRepository
import com.centimusic.player.data.repository.HistoryRepository
import com.centimusic.player.data.repository.PlaylistRepository
import com.centimusic.player.playback.AudioOutputMonitor
import com.centimusic.player.playback.PlayerConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container; one instance per process, owned by [CentiMusicApp]. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Lives as long as the process; used for work that must outlive a screen. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database: AppDatabase = AppDatabase.create(appContext)
    val preferences = PreferencesRepository(appContext)
    val music = MusicRepository(appContext, database.importedTrackDao(), database.songEditDao(), preferences, scope)
    val favorites = FavoritesRepository(database.favoriteDao(), scope)
    val playlists = PlaylistRepository(database.playlistDao(), music.library)
    val history = HistoryRepository(database.historyDao())

    val lyrics by lazy { LyricsRepository(appContext, preferences) }
    val backup by lazy { BackupRepository(appContext, database, music, preferences) }

    /** Created on first use from the UI; the playback service itself doesn't need a controller. */
    val player: PlayerConnection by lazy { PlayerConnection(appContext, scope, music.library) }
    val audioOutput: AudioOutputMonitor by lazy { AudioOutputMonitor(appContext) }

    /** After a file is deleted: drop it from the queue, playlists, likes and history, then rescan. */
    suspend fun forgetDeletedSong(mediaId: String) {
        player.removeMediaId(mediaId)
        database.playlistDao().deleteTracksFor(mediaId)
        database.favoriteDao().delete(mediaId)
        database.historyDao().deletePlay(mediaId)
        music.rescan()
    }
}
