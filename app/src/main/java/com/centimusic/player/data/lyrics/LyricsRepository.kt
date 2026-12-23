package com.centimusic.player.data.lyrics

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import com.centimusic.player.data.media.Song
import com.centimusic.player.data.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest

/**
 * Finds a song's lyrics on this phone, never online. In order: the file chosen for the song, the
 * lyrics folder, a .lrc file beside the song (where Android allows reading it), the song file itself.
 */
class LyricsRepository(context: Context, private val preferences: PreferencesRepository) {
    private val context = context.applicationContext
    private val resolver = this.context.contentResolver
    private object None

    private val cache = LruCache<String, Any>(24)
    private val _changes = MutableStateFlow(0)
    /** Goes up whenever chosen files or the folder change, so an open lyrics screen reloads. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    suspend fun load(song: Song): Lyrics? {
        when (val hit = cache.get(song.id)) {
            is Lyrics -> return hit
            None -> return null
        }
        val found = withContext(Dispatchers.IO) {
            chosen(song) ?: fromFolder(song) ?: beside(song) ?: embedded(song)
        }
        cache.put(song.id, found ?: None)
        return found
    }

    // ---- A file chosen for one song ----------------------------------------------------------------

    private fun chosenFile(song: Song): File {
        val name = MessageDigest.getInstance("SHA-256").digest(song.id.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(File(context.filesDir, "lyrics"), "$name.lrc")
    }

    private fun chosen(song: Song): Lyrics? = runCatching {
        chosenFile(song).takeIf { it.exists() }?.let { LrcParser.parse(decode(it.readBytes())) }?.copy(source = LyricsSource.CHOSEN)
    }.getOrNull()

    /** Keeps a copy of the lyrics file at [uri] for [song]. False when there are no lyrics in it. */
    suspend fun choose(song: Song, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val text = runCatching { readText(uri) }.getOrNull() ?: return@withContext false
        if (LrcParser.parse(text) == null) return@withContext false
        val file = chosenFile(song)
        val saved = runCatching { file.parentFile?.mkdirs(); file.writeText(text) }.isSuccess
        changed()
        saved
    }

    suspend fun forgetChosen(song: Song) {
        withContext(Dispatchers.IO) { chosenFile(song).delete() }
        changed()
    }

    private fun changed() {
        cache.evictAll()
        _changes.value++
    }

    // ---- The lyrics folder ---------------------------------------------------------------------------

    /** Remembers a folder of .lrc files; null forgets it. */
    suspend fun setFolder(uri: Uri?) {
        val old = preferences.preferences.first().lyricsFolder
        if (uri != null) runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        if (old.isNotEmpty() && old != uri?.toString()) {
            runCatching { resolver.releasePersistableUriPermission(Uri.parse(old), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        preferences.setLyricsFolder(uri?.toString().orEmpty())
        index = null
        changed()
    }

    private class Index(val folder: String, val at: Long, val files: Map<String, Uri>)

    @Volatile private var index: Index? = null

    private suspend fun fromFolder(song: Song): Lyrics? {
        val folder = preferences.preferences.first().lyricsFolder.ifEmpty { return null }
        val now = System.currentTimeMillis()
        // Files added since the last look are picked up after a minute.
        val files = (index?.takeIf { it.folder == folder && now - it.at < 60_000 }
            ?: Index(folder, now, runCatching { listFolder(Uri.parse(folder)) }.getOrDefault(emptyMap())).also { index = it }).files
        if (files.isEmpty()) return null
        return LyricsNames.candidates(fileName(song), song.title, song.artist).firstNotNullOfOrNull { name ->
            files[name]?.let { uri -> runCatching { LrcParser.parse(readText(uri)) }.getOrNull() }
        }?.copy(source = LyricsSource.FOLDER)
    }

    /** Every .lrc file in the folder and the folders inside it, by tidied name. */
    private fun listFolder(tree: Uri): Map<String, Uri> {
        val out = HashMap<String, Uri>()
        val pending = ArrayDeque(listOf(DocumentsContract.getTreeDocumentId(tree) to 0))
        while (pending.isNotEmpty() && out.size < MAX_FILES) {
            val (id, depth) = pending.removeFirst()
            resolver.query(
                DocumentsContract.buildChildDocumentsUriUsingTree(tree, id),
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext() && out.size < MAX_FILES) {
                    val name = c.getString(1) ?: continue
                    when {
                        c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR -> if (depth < 3) pending += c.getString(0) to depth + 1
                        name.endsWith(".lrc", ignoreCase = true) ->
                            out.putIfAbsent(LyricsNames.normal(name.dropLast(4)), DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)))
                    }
                }
            }
        }
        return out
    }

    private fun fileName(song: Song): String? = runCatching {
        resolver.query(song.uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull()

    // ---- Beside the song, and inside it ----------------------------------------------------------------

    /** Newer Android versions hide non-music files from music apps, so this often finds nothing there. */
    private fun beside(song: Song): Lyrics? = runCatching {
        val id = ContentUris.parseId(song.uri)
        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
        @Suppress("DEPRECATION")
        val path = resolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        val file = path?.let { File(it.substringBeforeLast('.') + ".lrc") }
        file?.takeIf { it.canRead() && it.length() < MAX_BYTES }?.let { LrcParser.parse(decode(it.readBytes())) }?.copy(source = LyricsSource.BESIDE)
    }.getOrNull()

    private fun embedded(song: Song): Lyrics? = runCatching {
        resolver.openFileDescriptor(song.uri, "r")?.use { EmbeddedLyrics.read(FileSource(it)) }?.copy(source = LyricsSource.EMBEDDED)
    }.getOrNull()

    private class FileSource(file: ParcelFileDescriptor) : ByteSource {
        private val channel = FileInputStream(file.fileDescriptor).channel
        override val size: Long = channel.size()
        override fun read(at: Long, length: Int): ByteArray {
            val room = (size - at).coerceIn(0, length.toLong()).toInt()
            val buffer = ByteBuffer.allocate(room)
            while (buffer.hasRemaining()) if (channel.read(buffer, at + buffer.position()) < 0) break
            return if (buffer.hasRemaining()) buffer.array().copyOf(buffer.position()) else buffer.array()
        }
    }

    private fun readText(uri: Uri): String = resolver.openInputStream(uri).use { decode(readLimited(requireNotNull(it))) }

    private fun readLimited(input: InputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) return out.toByteArray()
            out.write(buffer, 0, n)
            require(out.size() <= MAX_BYTES) { "Too big for lyrics" }
        }
    }

    /** UTF-8 and UTF-16 as marked; anything else as the Western Windows encoding old files use. */
    private fun decode(bytes: ByteArray): String = when {
        bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() -> String(bytes, Charsets.UTF_16)
        bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() -> String(bytes, Charsets.UTF_16)
        else -> runCatching {
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        }.getOrElse { String(bytes, charset("windows-1252")) }
    }

    private companion object {
        const val MAX_FILES = 5_000
        const val MAX_BYTES = 1024 * 1024
    }
}
