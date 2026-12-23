package com.centimusic.files.data

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Making and unpacking .zip files. [onBytes] is called with each amount read; it may throw to stop. */
object Zips {
    fun compress(sources: List<File>, target: File, onBytes: (Long) -> Unit = {}) {
        try {
            ZipOutputStream(target.outputStream().buffered(1 shl 16)).use { zip ->
                val used = HashSet<String>()
                sources.forEach { source ->
                    val name = uniqueName(source.name, used).also { used += it }
                    add(zip, source, name, target, onBytes)
                }
            }
        } catch (e: Throwable) {
            target.delete()
            throw e
        }
    }

    private fun add(zip: ZipOutputStream, file: File, name: String, target: File, onBytes: (Long) -> Unit) {
        if (file == target) return
        if (file.isDirectory) {
            zip.putNextEntry(ZipEntry("$name/"))
            zip.closeEntry()
            file.listFiles()?.sortedBy { it.name }?.forEach { add(zip, it, "$name/${it.name}", target, onBytes) }
        } else {
            zip.putNextEntry(ZipEntry(name).apply { time = file.lastModified() })
            file.inputStream().use { it.pump(zip::write, onBytes) }
            zip.closeEntry()
        }
    }

    /** The size [archive] unpacks to. */
    fun unpackedSize(archive: File): Long = open(archive).use { zip -> zip.entries().asSequence().sumOf { it.size.coerceAtLeast(0) } }

    /** Unpacks [archive] into [folder], which is created. Entries that point outside it are refused. */
    fun extract(archive: File, folder: File, onBytes: (Long) -> Unit = {}) {
        check(folder.mkdirs()) { "Couldn't create ${folder.name}" }
        try {
            open(archive).use { zip ->
                val home = folder.canonicalPath + File.separator
                zip.entries().asSequence().forEach { entry ->
                    val out = File(folder, entry.name)
                    require((out.canonicalPath + File.separator).startsWith(home)) { "This archive isn't safe to extract" }
                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        zip.getInputStream(entry).use { input -> out.outputStream().use { o -> input.pump(o::write, onBytes) } }
                        if (entry.time > 0) out.setLastModified(entry.time)
                    }
                }
            }
        } catch (e: Throwable) {
            folder.deleteRecursively()
            throw if (e is ZipException) IllegalStateException("This archive is damaged or has a password", e) else e
        }
    }

    private fun open(archive: File): ZipFile = try {
        ZipFile(archive)
    } catch (e: ZipException) {
        throw IllegalStateException("This archive is damaged or isn't a zip", e)
    }
}

internal inline fun java.io.InputStream.pump(write: (ByteArray, Int, Int) -> Unit, onBytes: (Long) -> Unit) {
    val buffer = ByteArray(256 * 1024)
    while (true) {
        val n = read(buffer)
        if (n < 0) return
        write(buffer, 0, n)
        onBytes(n.toLong())
    }
}
