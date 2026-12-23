package com.centimusic.files.data

import java.io.File
import java.util.Properties

/** Something in the recycle bin. */
data class BinItem(
    val id: String,
    val name: String,
    /** Where it was deleted from. */
    val from: String,
    val deletedAt: Long,
    val size: Long,
    val isDirectory: Boolean,
    /** Where it is now, inside the bin. */
    val path: String,
)

/**
 * Deleted files wait here for [KEEP_DAYS] days. Each storage volume has its own hidden bin folder,
 * so deleting and restoring are instant renames however large the file is.
 */
class RecycleBin(private val roots: () -> List<String>) {

    private fun binOn(root: String) = File(root, FOLDER)

    /** Moves [file] into the bin. [size] is what to show for it (folders are not measured here). */
    fun put(file: File, size: Long, now: Long = System.currentTimeMillis()): BinItem {
        val root = roots().firstOrNull { isInside(file.path, it) } ?: error("That file can't be moved to the bin")
        val bin = binOn(root)
        check(bin.isDirectory || bin.mkdirs()) { "Couldn't open the recycle bin" }
        File(bin, ".nomedia").createNewFile()
        var n = 0
        var id: String
        do { id = "$now-${n++}" } while (File(bin, id).exists())
        val slot = File(bin, id)
        check(slot.mkdir()) { "Couldn't open the recycle bin" }
        val isDirectory = file.isDirectory
        val info = File(bin, "$id.info")
        info.outputStream().use { out ->
            Properties().apply {
                setProperty("from", file.path)
                setProperty("deleted", now.toString())
                setProperty("size", size.toString())
            }.store(out, null)
        }
        val target = File(slot, file.name)
        if (!file.renameTo(target)) {
            info.delete()
            slot.delete()
            error("Couldn't move \"${file.name}\" to the bin")
        }
        return BinItem(id, file.name, file.path, now, size, isDirectory, target.path)
    }

    /** Newest first. */
    fun items(): List<BinItem> = roots().flatMap { root ->
        binOn(root).listFiles { f -> f.name.endsWith(".info") }.orEmpty().mapNotNull(::read)
    }.sortedByDescending { it.deletedAt }

    private fun read(info: File): BinItem? = runCatching {
        val p = Properties().apply { info.inputStream().use { load(it) } }
        val id = info.name.removeSuffix(".info")
        val file = File(info.parentFile, id).listFiles()?.firstOrNull() ?: return null
        BinItem(id, file.name, p.getProperty("from"), p.getProperty("deleted").toLong(), p.getProperty("size").toLong(), file.isDirectory, file.path)
    }.getOrNull()

    /** Puts [item] back where it was, making its folder again if needed. Returns the path it has now. */
    fun restore(item: BinItem): String {
        val original = File(item.from)
        val folder = original.parentFile ?: error("Couldn't restore")
        check(folder.isDirectory || folder.mkdirs()) { "Couldn't make the folder it came from" }
        val target = File(folder, uniqueName(original.name, folder.list()?.toSet().orEmpty()))
        check(File(item.path).renameTo(target)) { "Couldn't restore \"${item.name}\"" }
        forget(item)
        return target.path
    }

    fun erase(item: BinItem) {
        File(item.path).deleteRecursively()
        forget(item)
    }

    private fun forget(item: BinItem) {
        val slot = File(item.path).parentFile ?: return
        slot.delete()
        File(slot.parentFile, "${item.id}.info").delete()
    }

    /** Erases what has been here longer than [KEEP_DAYS] days. */
    fun eraseOld(now: Long = System.currentTimeMillis()): Int {
        val old = items().filter { now - it.deletedAt > KEEP_DAYS * 86_400_000L }
        old.forEach(::erase)
        return old.size
    }

    companion object {
        const val FOLDER = ".CentiFilesBin"
        const val KEEP_DAYS = 30
    }
}
