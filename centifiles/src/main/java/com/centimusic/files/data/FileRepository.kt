package com.centimusic.files.data

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

data class StorageStats(val total: Long, val free: Long) {
    val used: Long get() = (total - free).coerceAtLeast(0)
    val usedFraction: Float get() = if (total <= 0) 0f else used.toFloat() / total
}

/** Internal storage, an SD card or a USB drive. */
data class Volume(val path: String, val label: String, val removable: Boolean, val stats: StorageStats)

data class CleanReport(
    val junk: List<FileItem> = emptyList(),
    val duplicates: List<List<FileItem>> = emptyList(),
    val large: List<FileItem> = emptyList(),
    val oldDownloads: List<FileItem> = emptyList(),
    val oldScreenshots: List<FileItem> = emptyList(),
)

/** Progress of a copy, move or zip: bytes done out of total. */
fun interface Progress { fun onProgress(done: Long, total: Long) }

/**
 * Everything that touches storage. Folders are read straight from the file system, several files at
 * a time; categories, sizes, search, recents and Clean come from [FileIndex].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FileRepository(private val context: Context) {

    val root: String = Environment.getExternalStorageDirectory().absolutePath
    val downloads: String = File(root, Environment.DIRECTORY_DOWNLOADS).path

    @Volatile private var volumeList: List<Volume> = listOf(Volume(root, "Internal storage", false, StorageStats(0, 0)))
    private val roots: () -> List<String> = { volumeList.map { it.path } }

    val index = FileIndex(context, roots, downloads)
    private val bin = RecycleBin(roots)
    /** Left out of phone backups: private files stay on this phone. */
    private val private = PrivateStore(File(context.noBackupFilesDir, "private"))

    /** Storage is happiest with a handful of reads at once; more only makes them queue. */
    private val readers = Dispatchers.IO.limitedParallelism(READERS)
    private val counters = Dispatchers.IO.limitedParallelism(3)

    // ---- Volumes -------------------------------------------------------------------------------

    /** The storage devices plugged in now, internal first, with fresh free space. */
    suspend fun volumes(): List<Volume> = withContext(Dispatchers.IO) {
        val found = linkedMapOf(root to "Internal storage")
        val manager = context.getSystemService(StorageManager::class.java)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.storageVolumes.filter { it.state == Environment.MEDIA_MOUNTED }.forEach { v ->
                    val path = v.directory?.absolutePath ?: return@forEach
                    if (path !in found) found[path] = v.getDescription(context)
                }
            } else {
                context.getExternalFilesDirs(null).filterNotNull().forEach { dir ->
                    val path = dir.absolutePath.substringBefore("/Android/data")
                    if (path !in found) found[path] = manager.getStorageVolume(dir)?.getDescription(context) ?: "SD card"
                }
            }
        }
        found.map { (path, label) -> Volume(path, label, path != root, stats(path)) }.also { volumeList = it }
    }

    private fun stats(path: String): StorageStats = runCatching {
        val stat = StatFs(path)
        StorageStats(stat.totalBytes, stat.availableBytes)
    }.getOrDefault(StorageStats(0, 0))

    fun volumeOf(path: String): Volume = volumeList.firstOrNull { isInside(path, it.path) } ?: volumeList.first()

    // ---- Folders -------------------------------------------------------------------------------

    private data class FolderKey(val path: String, val hidden: Boolean)

    /** The folders opened lately, so going back (or in again) shows them at once. */
    private val folderCache = object : LinkedHashMap<FolderKey, List<FileItem>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<FolderKey, List<FileItem>>) = size > 40
    }

    /** What [list] returned last time, if it is remembered. */
    fun remembered(path: String, showHidden: Boolean): List<FileItem>? =
        synchronized(folderCache) { folderCache[FolderKey(path, showHidden)] }

    /** What's in a folder: one quick read per file, several at a time. Folder counts come later, see [childCount]. */
    suspend fun list(path: String, showHidden: Boolean): List<FileItem> = withContext(readers) {
        val names = File(path).list().orEmpty().filter { showHidden || !it.startsWith(".") }
        val items = if (names.size <= BATCH) {
            names.mapNotNull { read(File(path, it)) }
        } else {
            coroutineScope {
                names.chunked((names.size / READERS + 1).coerceAtLeast(BATCH))
                    .map { part -> async(readers) { part.mapNotNull { read(File(path, it)) } } }
                    .awaitAll().flatten()
            }
        }
        items.also { synchronized(folderCache) { folderCache[FolderKey(path, showHidden)] = it } }
    }

    /** Name, size, date and type in a single file-system call. */
    private fun read(file: File): FileItem? = runCatching {
        val a = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java)
        FileItem(file.path, file.name, a.isDirectory, if (a.isDirectory) 0 else a.size(), a.lastModifiedTime().toMillis())
    }.getOrNull()

    private val counts = ConcurrentHashMap<String, Pair<Long, Int>>()

    /** The count [childCount] found before, or null. */
    fun rememberedCount(folder: FileItem, showHidden: Boolean): Int? =
        counts[countKey(folder, showHidden)]?.takeIf { it.first == folder.modified }?.second

    /** How many things are in [folder]. Asked for only by rows on screen. */
    suspend fun childCount(folder: FileItem, showHidden: Boolean): Int {
        rememberedCount(folder, showHidden)?.let { return it }
        return withContext(counters) {
            val n = File(folder.path).list()?.count { showHidden || !it.startsWith(".") } ?: 0
            counts[countKey(folder, showHidden)] = folder.modified to n
            n
        }
    }

    private fun countKey(folder: FileItem, showHidden: Boolean) = if (showHidden) folder.path + "/." else folder.path

    suspend fun files(paths: Collection<String>): List<FileItem> = withContext(readers) { paths.mapNotNull { read(File(it)) } }

    /** Exactly what is inside a folder, hidden files included: for File info. */
    suspend fun measure(folder: String): Total = withContext(Dispatchers.IO) {
        var count = 0
        var size = 0L
        File(folder).walkTopDown().forEach { f ->
            coroutineContext.ensureActive()
            if (f.isFile) { count++; size += f.length() }
        }
        Total(count, size)
    }

    // ---- Search --------------------------------------------------------------------------------

    suspend fun search(query: String, filter: SearchFilter): List<FileItem> {
        val words = searchWords(query)
        if (words.isEmpty() && !filter.isActive) return emptyList()
        val snapshot = index.current()
        return withContext(Dispatchers.Default) {
            val now = System.currentTimeMillis()
            val files = snapshot.files.filter { filter.accepts(it, now) && matchesName(it.name, words) }.sortedByDescending { it.modified }
            val folders = if (filter.isActive && filter.kind != FileKind.FOLDER || words.isEmpty()) emptyList() else {
                snapshot.folders.keys.filter { matchesName(it.substringAfterLast('/'), words) && it !in roots() }.take(60)
            }
            (files(folders).withFolderSizes(snapshot) + files).take(MAX_RESULTS)
        }
    }

    // ---- Clean ---------------------------------------------------------------------------------

    /** Looks for things to clean. The quick finds are reported through [partial] while the slow ones run. */
    suspend fun analyse(partial: (CleanReport) -> Unit): CleanReport = withContext(Dispatchers.IO) {
        val all = index.current().files
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000
        var report = CleanReport(
            large = all.filter { it.size >= LARGE_FILE }.sortedByDescending { it.size },
            oldDownloads = all.filter { isInside(it.path, downloads) && now - it.modified > 90 * day }.sortedBy { it.modified },
            oldScreenshots = all.filter {
                it.kind == FileKind.IMAGE && it.path.contains("/Screenshots/", ignoreCase = true) && now - it.modified > 30 * day
            }.sortedBy { it.modified },
        )
        partial(report)
        report = report.copy(junk = junk())
        partial(report)
        val job = coroutineContext
        report.copy(
            duplicates = findDuplicates(
                all.filter { it.size in 1..MAX_HASHED },
                sample = { job.ensureActive(); hash(it, whole = false) },
                hash = { job.ensureActive(); if (it.size <= 3L * SAMPLE) "" else hash(it, whole = true) },
            ),
        )
    }

    /** [report] without the files that have been deleted or moved since. */
    suspend fun stillThere(report: CleanReport): CleanReport = withContext(Dispatchers.IO) {
        fun List<FileItem>.kept() = filter { File(it.path).exists() }
        CleanReport(
            junk = report.junk.filter { File(it.path).list()?.isNotEmpty() == true || it.childCount == 0 && File(it.path).exists() },
            duplicates = report.duplicates.map { it.kept() }.filter { it.size > 1 },
            large = report.large.kept(),
            oldDownloads = report.oldDownloads.kept(),
            oldScreenshots = report.oldScreenshots.kept(),
        )
    }

    /** Leftover thumbnail caches, empty folders and this app's own cache. */
    private fun junk(): List<FileItem> {
        val out = ArrayList<FileItem>()
        fun look(folder: File, depth: Int) {
            val inside = folder.listFiles() ?: return
            if (inside.isEmpty() && depth > 1) read(folder)?.let { out += it.copy(childCount = 0) }
            if (depth < 6) for (f in inside) when {
                f.name == ".thumbnails" && f.isDirectory -> read(f)?.let { out += it.copy(size = dirSize(f)) }
                !f.name.startsWith(".") && !(depth == 0 && f.name == "Android") && f.isDirectory -> look(f, depth + 1)
            }
        }
        roots().forEach { look(File(it), 0) }
        val cache = context.cacheDir
        dirSize(cache).takeIf { it > 0 }?.let { out += FileItem(cache.absolutePath, "CentiFiles cache", true, it, cache.lastModified()) }
        return out
    }

    private fun dirSize(dir: File): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** MD5 of the whole file, or of its start, middle and end. */
    private fun hash(item: FileItem, whole: Boolean): String? = runCatching {
        val digest = MessageDigest.getInstance("MD5")
        val buffer = ByteArray(SAMPLE)
        RandomAccessFile(item.path, "r").use { file ->
            if (whole || item.size <= 3L * SAMPLE) {
                while (true) {
                    val n = file.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                }
            } else {
                for (at in longArrayOf(0, item.size / 2, item.size - SAMPLE)) {
                    file.seek(at)
                    file.readFully(buffer)
                    digest.update(buffer)
                }
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    // ---- Operations ----------------------------------------------------------------------------

    /** Like runCatching, but lets a cancelled operation stay cancelled. */
    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createFolder(parent: String, name: String): Result<String> = attempt {
        val dir = newFile(parent, name)
        check(dir.mkdirs()) { "Couldn't create the folder" }
        dir.path
    }

    suspend fun createTextFile(parent: String, name: String): Result<String> = attempt {
        val file = newFile(parent, if (extensionOf(name).isEmpty()) "$name.txt" else name)
        check(file.createNewFile()) { "Couldn't create the file" }
        changed(added = listOf(file.path))
        file.path
    }

    private fun newFile(parent: String, name: String): File {
        require(isValidName(name)) { "That name isn't allowed" }
        return File(parent, name).also { require(!it.exists()) { "\"${it.name}\" already exists" } }
    }

    suspend fun rename(path: String, newName: String): Result<String> = attempt {
        val to = renameOne(File(path), newName)
        changed(removed = listOf(path), added = listOf(to.path))
        to.path
    }

    private fun renameOne(from: File, newName: String): File {
        require(isValidName(newName)) { "That name isn't allowed" }
        val to = File(from.parentFile, newName)
        if (from.name == newName) return from
        // "photo" → "Photo" is the same file on phones' storage, so go by way of another name.
        if (from.name.equals(newName, ignoreCase = true)) {
            val between = File(from.parentFile, "$newName.${System.nanoTime()}")
            check(from.renameTo(between) && between.renameTo(to)) { "Couldn't rename" }
            return to
        }
        require(!to.exists()) { "\"$newName\" already exists" }
        check(from.renameTo(to)) { "Couldn't rename" }
        return to
    }

    /** Renames several files to "[base] 1", "[base] 2"… in the order given. Returns old path → new path. */
    suspend fun renameAll(paths: List<String>, base: String): Result<Map<String, String>> = attempt {
        val names = batchNames(paths.map { it.substringAfterLast('/') }, base.trim())
        names.forEach { require(isValidName(it)) { "That name isn't allowed" } }
        paths.zip(names).forEach { (path, name) ->
            val target = File(File(path).parentFile, name)
            require(target.path in paths || !target.exists()) { "\"$name\" already exists" }
        }
        // By way of temporary names, so "Trip 2" can become "Trip 1" while "Trip 1" is still there.
        val stamp = System.nanoTime()
        val moves = paths.zip(names).mapIndexed { i, (path, name) ->
            val from = File(path)
            val between = File(from.parentFile, ".$stamp-$i")
            Triple(from, between, File(from.parentFile, name))
        }
        val done = ArrayList<Triple<File, File, File>>()
        try {
            moves.forEach { m -> check(m.first.renameTo(m.second)) { "Couldn't rename ${m.first.name}" }; done += m }
        } catch (e: Exception) {
            done.forEach { it.second.renameTo(it.first) }
            throw e
        }
        moves.forEach { check(it.second.renameTo(it.third)) { "Couldn't rename ${it.first.name}" } }
        val result = moves.associate { it.first.path to it.third.path }
        changed(removed = result.keys, added = result.values)
        result
    }

    /** Deletes for good. */
    suspend fun delete(paths: Collection<String>): Result<Int> = attempt {
        var deleted = 0
        paths.forEach { path ->
            val f = File(path)
            if (if (f.isDirectory) f.deleteRecursively() else f.delete()) deleted++
        }
        changed(removed = paths)
        check(deleted > 0 || paths.isEmpty()) { "Couldn't delete" }
        deleted
    }

    suspend fun binItems(): List<BinItem> = withContext(Dispatchers.IO) { bin.items() }

    suspend fun moveToBin(paths: Collection<String>): Result<List<BinItem>> = attempt {
        val sizes = index.snapshot.value?.folders
        val done = ArrayList<BinItem>()
        try {
            paths.forEach { path ->
                val f = File(path)
                done += bin.put(f, if (f.isDirectory) sizes?.get(path)?.size ?: dirSize(f) else f.length())
            }
        } finally {
            changed(removed = done.map { it.from })
        }
        done
    }

    suspend fun restore(items: List<BinItem>): Result<List<String>> = attempt {
        val paths = ArrayList<String>()
        try {
            items.forEach { paths += bin.restore(it) }
        } finally {
            changed(added = paths)
        }
        paths
    }

    suspend fun erase(items: List<BinItem>): Result<Int> = attempt { items.forEach(bin::erase); items.size }

    // The private folder.

    suspend fun privateItems(): List<PrivateItem> = withContext(Dispatchers.IO) { private.items() }

    fun isPrivate(path: String) = private.owns(path)

    /** Moves files into the private folder, one by one: stopping keeps those already moved. */
    suspend fun hide(paths: Collection<String>, progress: Progress): Result<Int> = attempt {
        val files = paths.map(::File)
        require(files.all { it.isFile }) { "Only files can be private. Open the folder and pick the files in it" }
        val gone = ArrayList<String>()
        try {
            eachWithProgress(files, { it.length() }, progress) { file, onBytes -> private.put(file, onBytes = onBytes); gone += file.path }
        } finally {
            withContext(NonCancellable) { if (gone.isNotEmpty()) changed(removed = gone) }
        }
        gone.size
    }

    suspend fun unhide(items: List<PrivateItem>, progress: Progress): Result<Int> = attempt {
        val back = ArrayList<String>()
        try {
            eachWithProgress(items, { it.file.size }, progress) { item, onBytes -> back += private.takeOut(item, onBytes) }
        } finally {
            withContext(NonCancellable) { if (back.isNotEmpty()) changed(added = back) }
        }
        back.size
    }

    suspend fun erasePrivate(items: List<PrivateItem>): Result<Int> = attempt { items.forEach(private::erase); items.size }

    private suspend fun <T> eachWithProgress(items: List<T>, size: (T) -> Long, progress: Progress, move: (T, (Long) -> Unit) -> Unit) {
        val total = items.sumOf(size)
        val job = coroutineContext
        var done = 0L
        items.forEach { item ->
            job.ensureActive()
            move(item) { n -> job.ensureActive(); done += n; progress.onProgress(done, total) }
        }
    }

    suspend fun eraseOldBinItems() { attempt { bin.eraseOld() } }

    /** Copies (or moves) [paths] into [destDir]. Name clashes get " (1)" style names, never overwrite. */
    suspend fun transfer(paths: Collection<String>, destDir: String, move: Boolean, progress: Progress): Result<Int> = attempt {
        val dest = File(destDir)
        require(dest.isDirectory) { "Destination isn't a folder" }
        val sources = paths.map { File(it) }.filter { it.exists() }
        sources.forEach { src ->
            require(!(src.isDirectory && isInside(dest.canonicalPath, src.canonicalPath))) { "Can't put \"${src.name}\" inside itself" }
        }
        val names = dest.list()?.toHashSet() ?: hashSetOf()
        val gone = ArrayList<String>()
        val made = ArrayList<String>()
        fun target(src: File) = File(dest, uniqueName(src.name, names)).also { names += it.name }
        val job = coroutineContext
        try {
            // Moving within one storage device is an instant rename; only the rest has to be copied.
            val rest = if (!move) sources else sources.filter { src ->
                if (src.parentFile == dest) return@filter false
                val to = target(src)
                val moved = src.renameTo(to)
                if (moved) { gone += src.path; made += to.path } else names -= to.name
                !moved
            }
            val total = rest.sumOf { if (it.isDirectory) dirSize(it) else it.length() }
            require(total < dest.usableSpace || total == 0L) { "Not enough space: ${formatSize(total)} needed" }
            var done = 0L
            rest.forEach { src ->
                val to = target(src)
                try {
                    copyTree(src, to) { n -> job.ensureActive(); done += n; progress.onProgress(done, total) }
                } catch (e: Exception) {
                    to.deleteRecursively()
                    throw e
                }
                made += to.path
                if (move && src.deleteRecursively()) gone += src.path
            }
        } finally {
            changed(gone, made)
        }
        sources.size
    }

    private fun copyTree(src: File, target: File, onBytes: (Long) -> Unit) {
        if (src.isDirectory) {
            check(target.mkdirs() || target.isDirectory) { "Couldn't create ${target.name}" }
            src.listFiles()?.forEach { copyTree(it, File(target, it.name), onBytes) }
        } else {
            src.inputStream().use { input -> target.outputStream().use { output -> input.pump(output::write, onBytes) } }
            target.setLastModified(src.lastModified())
        }
    }

    /** Zips [paths] into a new archive in [folder]. Returns its name. */
    suspend fun compress(paths: List<String>, folder: String, name: String, progress: Progress): Result<String> = attempt {
        require(isValidName(name)) { "That name isn't allowed" }
        val sources = paths.map { File(it) }.filter { it.exists() }
        val full = if (name.endsWith(".zip", ignoreCase = true)) name else "$name.zip"
        val target = File(folder, uniqueName(full, File(folder).list()?.toSet().orEmpty()))
        val total = sources.sumOf { if (it.isDirectory) dirSize(it) else it.length() }
        val job = coroutineContext
        var done = 0L
        Zips.compress(sources, target) { n -> job.ensureActive(); done += n; progress.onProgress(done, total) }
        changed(added = listOf(target.path))
        target.name
    }

    /** Unpacks a .zip into a new folder beside it. Returns the folder's path. */
    suspend fun extract(path: String, progress: Progress): Result<String> = attempt {
        val archive = File(path)
        val parent = archive.parentFile ?: error("Couldn't extract")
        val total = Zips.unpackedSize(archive)
        require(total < parent.usableSpace || total == 0L) { "Not enough space: ${formatSize(total)} needed" }
        val folder = File(parent, uniqueName(archive.name.substringBeforeLast('.'), parent.list()?.toSet().orEmpty()))
        val job = coroutineContext
        var done = 0L
        Zips.extract(archive, folder) { n -> job.ensureActive(); done += n; progress.onProgress(done, total) }
        changed(added = listOf(folder.path))
        folder.path
    }

    /** Updates the index and tells MediaStore, so galleries and players stay in sync. */
    private suspend fun changed(removed: Collection<String> = emptyList(), added: Collection<String> = emptyList()) =
        withContext(kotlinx.coroutines.NonCancellable) {
            if (removed.isEmpty() && added.isEmpty()) return@withContext
            val before = index.snapshot.value
            index.changed(removed, added)
            // Everything that was under a removed folder, known from the index rather than the (gone) folder.
            val gone = before?.files.orEmpty().asSequence().map { it.path }.filter { p -> removed.any { isInside(p, it) } }.toList()
            val new = added.flatMap { path -> File(path).walkTopDown().filter { it.isFile }.map { it.path } }
            val scan = (removed + gone + new).distinct()
            if (scan.isNotEmpty()) MediaScannerConnection.scanFile(context, scan.toTypedArray(), null, null)
        }

    companion object {
        const val LARGE_FILE = 100L * 1000 * 1000
        private const val MAX_HASHED = 2L * 1000 * 1000 * 1000
        private const val SAMPLE = 32 * 1024
        private const val READERS = 6
        private const val BATCH = 64
        private const val MAX_RESULTS = 500

        fun hasAllFilesAccess(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Environment.isExternalStorageManager()
            } else {
                context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            }
    }
}
