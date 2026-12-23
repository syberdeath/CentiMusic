package com.centimusic.player.data.backup

import android.content.Context
import android.net.Uri
import com.centimusic.player.data.database.AppDatabase
import com.centimusic.player.data.database.FavoriteEntity
import com.centimusic.player.data.database.PlayHistoryEntity
import com.centimusic.player.data.database.PlaylistEntity
import com.centimusic.player.data.database.SongEditEntity
import com.centimusic.player.data.media.MusicRepository
import com.centimusic.player.data.media.Song
import com.centimusic.player.data.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** What a restore did, for the message afterwards. */
data class RestoreResult(val playlists: Int, val songs: Int, val likes: Int, val missing: Int)

/**
 * Saves playlists, favourites, play counts, song edits and settings to one file, and brings them
 * back. Restoring only adds: nothing already in the app is removed, except that settings are replaced.
 */
class BackupRepository(
    context: Context,
    private val database: AppDatabase,
    private val music: MusicRepository,
    private val preferences: PreferencesRepository,
) {
    private val resolver = context.applicationContext.contentResolver

    private fun Song.ref() = SongRef(id, title, artist, durationMs, folder)

    private suspend fun create(): Backup {
        music.awaitLibrary()
        // Songs go in under the names in their files: that is what another phone will see.
        val refs = music.originals().associate { it.id to it.ref() }
        val tracks = database.playlistDao().observeAllTracks().first().groupBy { it.playlistId }
        return Backup(
            createdAt = System.currentTimeMillis(),
            playlists = database.playlistDao().observePlaylists().first().map { p ->
                BackupPlaylist(p.name, p.createdAt, tracks[p.id].orEmpty().sortedBy { it.position }.mapNotNull { refs[it.mediaId] })
            },
            likes = database.favoriteDao().observeAll().first().mapNotNull { f -> refs[f.mediaId]?.let { BackupLike(it, f.likedAt) } },
            plays = database.historyDao().observeAllPlays().first().mapNotNull { h -> refs[h.mediaId]?.let { BackupPlay(it, h.playedAt, h.playCount) } },
            edits = database.songEditDao().observeAll().first()
                .filter { it.title != null || it.artist != null || it.album != null }
                .mapNotNull { e -> refs[e.mediaId]?.let { BackupEdit(it, e.title, e.artist, e.album) } },
            settings = preferences.exportSettings(),
        )
    }

    /** Writes a backup to the file picked at [uri]. Returns what went in. */
    suspend fun save(uri: Uri): Backup {
        val backup = create()
        withContext(Dispatchers.IO) {
            // "wt": when an older backup is overwritten, nothing of it stays behind.
            resolver.openOutputStream(uri, "wt").use { requireNotNull(it).write(BackupFile.write(backup).toByteArray()) }
        }
        return backup
    }

    /** Reads a backup without changing anything. Throws [BackupException] with a readable reason. */
    suspend fun open(uri: Uri): Backup = withContext(Dispatchers.IO) {
        val text = try {
            resolver.openInputStream(uri).use { requireNotNull(it).readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) {
            throw BackupException("The file couldn't be opened.")
        }
        BackupFile.read(text)
    }

    suspend fun restore(backup: Backup): RestoreResult {
        // Settings first: they decide what the library shows.
        preferences.importSettings(backup.settings)
        music.awaitLibrary()
        val matcher = SongMatcher(music.originals().map { it.ref() })
        val found = HashMap<SongRef, String?>()
        fun idOf(ref: SongRef) = found.getOrPut(ref) { matcher.find(ref) }

        val now = System.currentTimeMillis()
        val playlistDao = database.playlistDao()
        val existing = playlistDao.observePlaylists().first().associateBy { it.name.trim().lowercase() }.toMutableMap()
        var songs = 0
        backup.playlists.forEach { p ->
            val ids = p.songs.mapNotNull(::idOf)
            val key = p.name.trim().lowercase()
            val target = existing[key] ?: run {
                val row = PlaylistEntity(name = p.name.trim(), createdAt = p.createdAt, updatedAt = now)
                row.copy(id = playlistDao.insertPlaylist(row)).also { existing[key] = it }
            }
            songs += playlistDao.appendTracks(target.id, ids, now)
        }

        val liked = database.favoriteDao().observeAll().first().mapTo(HashSet()) { it.mediaId }
        var likes = 0
        backup.likes.forEach { like ->
            val id = idOf(like.song) ?: return@forEach
            if (liked.add(id)) {
                database.favoriteDao().insert(FavoriteEntity(id, like.at))
                likes++
            }
        }

        backup.plays.forEach { play ->
            val id = idOf(play.song) ?: return@forEach
            val mine = database.historyDao().playEntry(id)
            // The larger count, not the sum, so restoring twice changes nothing.
            database.historyDao().upsertPlay(PlayHistoryEntity(id, maxOf(play.at, mine?.playedAt ?: 0L), maxOf(play.count, mine?.playCount ?: 0)))
        }

        backup.edits.forEach { edit ->
            val id = idOf(edit.song) ?: return@forEach
            if (database.songEditDao().get(id) == null) {
                database.songEditDao().upsert(SongEditEntity(id, edit.title, edit.artist, edit.album, artworkPath = null, updatedAt = now))
            }
        }
        // Play counts of deleted songs don't matter; missing playlist songs and favourites do.
        val wanted = backup.playlists.flatMapTo(HashSet()) { it.songs } + backup.likes.map { it.song }
        return RestoreResult(backup.playlists.size, songs, likes, wanted.count { idOf(it) == null })
    }
}
