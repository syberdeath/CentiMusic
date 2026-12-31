package com.centimusic.files.data

import java.io.File
import java.io.FileOutputStream
import java.util.Properties

/** A file in the private folder. */
data class PrivateItem(
    val id: String,
    /** Where it was before. */
    val from: String,
    val added: Long,
    val file: FileItem,
)

/**
 * Files kept in [dir], the app's own storage, where other apps and the gallery can't look. Moving a file
 * there or back is a copy to another part of the phone, so the original only goes once the copy is
 * complete and written to disk; anything that fails or is stopped leaves the original as it was.
 */
class PrivateStore(private val dir: File) {

    /** Newest first. */
    fun items(): List<PrivateItem> = dir.listFiles { f -> f.name.endsWith(INFO) }.orEmpty().mapNotNull(::read).sortedByDescending { it.added }

    private fun read(info: File): PrivateItem? = runCatching {
        val p = Properties().apply { info.inputStream().use { load(it) } }
        val id = info.name.removeSuffix(INFO)
        val file = File(dir, id).listFiles()?.firstOrNull() ?: return null
        PrivateItem(id, p.getProperty("from"), p.getProperty("added").toLong(), FileItem(file.path, file.name, false, file.length(), file.lastModified()))
    }.getOrNull()

    /** Moves [file] in. [onBytes] is told how much was copied and may throw to stop. */
    fun put(file: File, now: Long = System.currentTimeMillis(), onBytes: (Long) -> Unit = {}): PrivateItem {
        require(file.isFile) { "Only files can be private. Open the folder and pick the files in it" }
        check(dir.isDirectory || dir.mkdirs()) { "Couldn't open the private folder" }
        check(dir.usableSpace > file.length() + SPARE) { "There isn't enough free space" }
        var n = 0
        var id: String
        do { id = "$now-${n++}" } while (File(dir, id).exists())
        val slot = File(dir, id)
        val info = File(dir, id + INFO)
        val target = File(slot, file.name)
        try {
            check(slot.mkdir()) { "Couldn't open the private folder" }
            copy(file, target, onBytes)
            FileOutputStream(info).use { out ->
                Properties().apply { setProperty("from", file.path); setProperty("added", now.toString()) }.store(out, null)
                out.fd.sync()
            }
            check(file.delete()) { "Couldn't move \"${file.name}\"" }
        } catch (e: Throwable) {
            // The original is still there, so the copy goes.
            if (file.exists()) {
                info.delete()
                slot.deleteRecursively()
            }
            throw e
        }
        return checkNotNull(read(info)) { "Couldn't move \"${file.name}\"" }
    }

    /** Puts [item] back where it was, making its folder again if needed. Returns the path it has now. */
    fun takeOut(item: PrivateItem, onBytes: (Long) -> Unit = {}): String {
        val original = File(item.from)
        val folder = original.parentFile ?: error("Couldn't move it back")
        check(folder.isDirectory || folder.mkdirs()) { "Couldn't make the folder it came from" }
        check(folder.usableSpace > item.file.size + SPARE) { "There isn't enough free space" }
        val target = File(folder, uniqueName(original.name, folder.list()?.toSet().orEmpty()))
        try {
            copy(File(item.file.path), target, onBytes)
        } catch (e: Throwable) {
            target.delete()
            throw e
        }
        erase(item)
        return target.path
    }

    fun erase(item: PrivateItem) {
        File(dir, item.id).deleteRecursively()
        File(dir, item.id + INFO).delete()
    }

    fun owns(path: String) = isInside(path, dir.path)

    private fun copy(from: File, to: File, onBytes: (Long) -> Unit) {
        val buffer = ByteArray(256 * 1024)
        from.inputStream().use { input ->
            FileOutputStream(to).use { output ->
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    output.write(buffer, 0, n)
                    onBytes(n.toLong())
                }
                output.fd.sync()
            }
        }
        check(to.length() == from.length()) { "Couldn't copy all of \"${from.name}\"" }
        to.setLastModified(from.lastModified())
    }

    private companion object {
        const val INFO = ".info"
        const val SPARE = 20L * 1000 * 1000
    }
}
