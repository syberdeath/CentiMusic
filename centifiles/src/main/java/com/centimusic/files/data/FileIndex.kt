package com.centimusic.files.data

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/**
 * The list of every file on the phone, read from Android's own MediaStore, which already knows each
 * file's size, so no file has to be opened or measured. The last list is saved, so the app starts
 * with it at once and only reads MediaStore again when something changed on the phone.
 */
class FileIndex(private val context: Context, private val roots: () -> List<String>, private val downloads: String) {
    private val _snapshot = MutableStateFlow<Snapshot?>(null)
    val snapshot: StateFlow<Snapshot?> = _snapshot.asStateFlow()

    private val lock = Mutex()
    private val saved = File(context.filesDir, "index.bin")

    /** What MediaStore looked like when it was last read; null means "read it again". */
    private var token: String? = null
    private var readAt = 0L

    /** The current list, from memory, else the saved one, else read now. */
    suspend fun current(): Snapshot {
        _snapshot.value?.let { return it }
        lock.withLock { if (_snapshot.value == null) withContext(Dispatchers.IO) { restore() } }
        if (_snapshot.value == null) refresh()
        return _snapshot.value ?: Snapshot.of(emptyList(), roots(), downloads)
    }

    /** Brings the list up to date. Does nothing when the phone's files haven't changed, unless [force]. */
    suspend fun refresh(force: Boolean = false) = lock.withLock {
        withContext(Dispatchers.IO) {
            if (_snapshot.value == null) restore()
            val now = System.currentTimeMillis()
            val seen = generation()
            if (!force && _snapshot.value != null) {
                if (seen != null && seen == token) return@withContext
                if (seen == null && now - readAt < MIN_INTERVAL) return@withContext
            }
            val files = query().ifEmpty { walk() }
            _snapshot.value = Snapshot.of(files, roots(), downloads)
            token = seen
            readAt = now
            save(files, seen)
        }
    }

    /** Applies a change this app just made, without reading everything again. */
    suspend fun changed(removed: Collection<String>, added: Collection<String>) = lock.withLock {
        withContext(Dispatchers.IO) {
            val before = _snapshot.value ?: return@withContext
            val items = added.flatMap { path -> filesUnder(File(path)) }
            _snapshot.value = before.changed(removed, items)
            token = null // MediaStore catches up shortly; check it next time.
        }
    }

    /** Drops files another app deleted that MediaStore still lists. */
    suspend fun prune(candidates: List<FileItem>) {
        val missing = withContext(Dispatchers.IO) { candidates.filter { !File(it.path).exists() }.map { it.path } }
        if (missing.isNotEmpty()) changed(missing, emptyList())
    }

    private fun generation(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            MediaStore.getExternalVolumeNames(context).sorted().joinToString("|", prefix = MediaStore.getVersion(context) + "|") {
                "$it:${MediaStore.getGeneration(context, it)}"
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION") // DATA is the only way to get real paths; it's valid with all-files access.
    private fun query(): List<FileItem> {
        val columns = arrayOf(
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE,
        )
        val volumes = roots()
        val out = ArrayList<FileItem>()
        val unsure = ArrayList<FileItem>()
        val parents = HashSet<String>()
        runCatching {
            context.contentResolver.query(MediaStore.Files.getContentUri("external"), columns, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val path = c.getString(0) ?: continue
                    if (path.contains("/.") || isPrivate(path) || volumes.none { isInside(path, it) }) continue
                    val item = FileItem(path, path.substringAfterLast('/'), false, c.getLong(1), c.getLong(2) * 1000)
                    parents += item.parent
                    // Folders are rows here too, without a type. Only those few need a look at the disk.
                    if (c.isNull(3) || c.isNull(1)) unsure += item else out += item
                }
            }
        }
        unsure.forEach { item ->
            if (item.path in parents) return@forEach
            val file = File(item.path)
            if (file.isFile) out += item.copy(size = file.length(), modified = file.lastModified())
        }
        return out
    }

    /** Used only when MediaStore has nothing to say. */
    private fun walk(): List<FileItem> = roots().flatMap { filesUnder(File(it)) }

    private fun filesUnder(start: File): List<FileItem> =
        start.walkTopDown()
            .onEnter { it == start || (!it.name.startsWith(".") && !isPrivate(it.path)) }
            .filter { it.isFile && !it.path.contains("/.") }
            .map { FileItem(it.path, it.name, false, it.length(), it.lastModified()) }
            .toList()

    private fun isPrivate(path: String) = path.contains("/Android/data") || path.contains("/Android/obb")

    private fun save(files: List<FileItem>, token: String?) {
        runCatching {
            val temp = File(saved.path + ".new")
            DataOutputStream(temp.outputStream().buffered(1 shl 16)).use { out ->
                out.writeInt(FORMAT)
                out.writeUTF(token.orEmpty())
                out.writeInt(files.size)
                files.forEach { out.writeUTF(it.path); out.writeLong(it.size); out.writeLong(it.modified) }
            }
            temp.renameTo(saved)
        }
    }

    private fun restore() {
        runCatching {
            if (!saved.exists()) return
            DataInputStream(saved.inputStream().buffered(1 shl 16)).use { input ->
                if (input.readInt() != FORMAT) return
                val stamp = input.readUTF()
                val files = List(input.readInt()) {
                    val path = input.readUTF()
                    FileItem(path, path.substringAfterLast('/'), false, input.readLong(), input.readLong())
                }
                _snapshot.value = Snapshot.of(files, roots(), downloads)
                token = stamp.ifEmpty { null }
            }
        }
    }

    private companion object {
        const val FORMAT = 1
        const val MIN_INTERVAL = 60_000L
    }
}
