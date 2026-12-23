package com.centimusic.player.data.backup

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import kotlin.math.abs

/** A song as a backup remembers it: enough to find it again on another phone, where ids differ. */
data class SongRef(val id: String, val title: String, val artist: String, val durationMs: Long, val folder: String = "")

data class BackupPlaylist(val name: String, val createdAt: Long, val songs: List<SongRef>)
data class BackupLike(val song: SongRef, val at: Long)
data class BackupPlay(val song: SongRef, val at: Long, val count: Int)
data class BackupEdit(val song: SongRef, val title: String?, val artist: String?, val album: String?)

data class Backup(
    val createdAt: Long,
    val playlists: List<BackupPlaylist> = emptyList(),
    val likes: List<BackupLike> = emptyList(),
    val plays: List<BackupPlay> = emptyList(),
    val edits: List<BackupEdit> = emptyList(),
    /** Settings by name: Boolean, Int, Long, Float, String or a set of strings. */
    val settings: Map<String, Any> = emptyMap(),
)

class BackupException(message: String) : Exception(message)

/** Reads and writes the backup file: one readable JSON document. */
object BackupFile {
    private const val APP = "CentiMusic"
    const val VERSION = 1

    fun write(b: Backup): String {
        // Each song is stored once and pointed at by number, which keeps big playlists small.
        val songs = LinkedHashMap<SongRef, Int>()
        fun n(s: SongRef) = songs.getOrPut(s) { songs.size }
        val playlists = JSONArray(b.playlists.map { p ->
            JSONObject().put("name", p.name).put("created", p.createdAt).put("songs", JSONArray(p.songs.map(::n)))
        })
        val likes = JSONArray(b.likes.map { JSONObject().put("song", n(it.song)).put("at", it.at) })
        val plays = JSONArray(b.plays.map { JSONObject().put("song", n(it.song)).put("at", it.at).put("count", it.count) })
        val edits = JSONArray(b.edits.map { e ->
            JSONObject().put("song", n(e.song)).apply {
                e.title?.let { put("title", it) }
                e.artist?.let { put("artist", it) }
                e.album?.let { put("album", it) }
            }
        })
        val settings = JSONObject()
        b.settings.toSortedMap().forEach { (name, value) ->
            val (type, stored) = when (value) {
                is Boolean -> "bool" to value
                is Int -> "int" to value
                is Long -> "long" to value
                is Float -> "float" to value.toDouble()
                is String -> "text" to value
                is Set<*> -> "set" to JSONArray(value.map { it.toString() }.sorted())
                else -> return@forEach
            }
            settings.put(name, JSONObject().put("type", type).put("value", stored))
        }
        return JSONObject()
            .put("app", APP).put("version", VERSION).put("created", b.createdAt)
            .put("songs", JSONArray(songs.keys.map { s ->
                JSONObject().put("id", s.id).put("title", s.title).put("artist", s.artist).put("ms", s.durationMs).put("folder", s.folder)
            }))
            .put("playlists", playlists).put("favorites", likes).put("plays", plays).put("edits", edits)
            .put("settings", settings)
            .toString(1)
    }

    /** Reads a backup, or throws [BackupException] with a sentence that can be shown as it is. */
    fun read(text: String): Backup {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: throw BackupException("This isn't a CentiMusic backup file.")
        if (root.optString("app") != APP) throw BackupException("This isn't a CentiMusic backup file.")
        if (root.optInt("version", 0) > VERSION) throw BackupException("This backup was made by a newer CentiMusic. Update the app first.")
        return try {
            val songs = root.optJSONArray("songs").objects().map { s ->
                SongRef(s.getString("id"), s.getString("title"), s.optString("artist"), s.optLong("ms"), s.optString("folder"))
            }
            fun JSONObject.song() = songs[getInt("song")]
            Backup(
                createdAt = root.optLong("created"),
                playlists = root.optJSONArray("playlists").objects().map { p ->
                    val list = p.getJSONArray("songs")
                    BackupPlaylist(p.getString("name"), p.optLong("created"), (0 until list.length()).map { songs[list.getInt(it)] })
                },
                likes = root.optJSONArray("favorites").objects().map { BackupLike(it.song(), it.optLong("at")) },
                plays = root.optJSONArray("plays").objects().map { BackupPlay(it.song(), it.optLong("at"), it.optInt("count", 1).coerceAtLeast(1)) },
                edits = root.optJSONArray("edits").objects().map { e ->
                    fun field(name: String) = if (e.has(name)) e.getString(name) else null
                    BackupEdit(e.song(), field("title"), field("artist"), field("album"))
                },
                settings = root.optJSONObject("settings")?.let { all ->
                    all.keys().asSequence().mapNotNull { name -> setting(all.getJSONObject(name))?.let { name to it } }.toMap()
                }.orEmpty(),
            )
        } catch (e: Exception) {
            throw BackupException("This backup file is damaged and can't be read.")
        }
    }

    private fun setting(o: JSONObject): Any? = when (o.getString("type")) {
        "bool" -> o.getBoolean("value")
        "int" -> o.getInt("value")
        "long" -> o.getLong("value")
        "float" -> o.getDouble("value").toFloat()
        "text" -> o.getString("value")
        "set" -> o.getJSONArray("value").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
        else -> null
    }

    private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
}

/** Finds the songs of a backup in the library of this phone. */
class SongMatcher(library: List<SongRef>) {
    private val byId = library.associateBy { it.id }
    private val byName = library.groupBy { key(it.title, it.artist) }
    private val byTitle = library.groupBy { plain(it.title) }
    private val byFolder = library.groupBy { it.folder }

    /** The id of [ref] on this phone, or null when the song isn't here. */
    fun find(ref: SongRef): String? {
        // An id is only trusted together with the title: another phone gives its ids to other songs.
        byId[ref.id]?.takeIf { plain(it.title) == plain(ref.title) || near(it, ref, 50) }?.let { return it.id }
        byName[key(ref.title, ref.artist)]?.minByOrNull { abs(it.durationMs - ref.durationMs) }?.let { return it.id }
        byTitle[plain(ref.title)]?.filter { near(it, ref, 2_000) }?.minByOrNull { abs(it.durationMs - ref.durationMs) }?.let { return it.id }
        // A song renamed inside CentiMusic: the same folder and exactly the same length, if only one fits.
        return byFolder[ref.folder]?.filter { near(it, ref, 50) }?.singleOrNull()?.id
    }

    private fun near(a: SongRef, b: SongRef, ms: Long) = a.durationMs > 0 && abs(a.durationMs - b.durationMs) <= ms
    private fun key(title: String, artist: String) = plain(title) + "|" + plain(artist)
    private fun plain(s: String) = Normalizer.normalize(s, Normalizer.Form.NFC).trim().lowercase()
}
