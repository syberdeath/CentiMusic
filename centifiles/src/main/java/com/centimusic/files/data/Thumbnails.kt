package com.centimusic.files.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Thumbnails for images, videos, audio artwork and APK icons. Kept in memory and on disk, so each is
 * made once; only a few are made at a time, and a row that scrolls away stops asking.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Thumbnails(private val context: Context) {
    private val workers = Dispatchers.IO.limitedParallelism(4)
    private val folder = File(context.cacheDir, "thumbs")

    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt().coerceIn(16 shl 20, 64 shl 20)) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val missing = HashSet<String>()

    fun cached(item: FileItem, px: Int): Bitmap? = cache.get(key(item, size(px)))

    suspend fun load(item: FileItem, px: Int): Bitmap? {
        val size = size(px)
        val key = key(item, size)
        cache.get(key)?.let { return it }
        synchronized(missing) { if (key in missing) return null }
        val bmp = withContext(workers) { fromDisk(key) ?: runCatching { decode(item, size) }.getOrNull()?.also { toDisk(key, it) } }
        if (bmp != null) cache.put(key, bmp) else synchronized(missing) { missing += key }
        return bmp
    }

    private fun key(item: FileItem, size: Int) = "${item.path}:${item.modified}:$size"

    /** Two sizes: list rows and grid tiles. */
    private fun size(px: Int) = if (px <= 160) 160 else 384

    private fun file(key: String): File {
        val name = MessageDigest.getInstance("MD5").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(folder, name)
    }

    private fun fromDisk(key: String): Bitmap? = file(key).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    private fun toDisk(key: String, bitmap: Bitmap) {
        runCatching {
            folder.mkdirs()
            val temp = File.createTempFile("t", null, folder)
            @Suppress("DEPRECATION")
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP, 82, it) }
            temp.renameTo(file(key))
        }
    }

    /** Keeps the saved thumbnails under [MAX_DISK], dropping the oldest. */
    suspend fun trim() = withContext(workers) {
        val files = folder.listFiles().orEmpty().sortedByDescending { it.lastModified() }
        var total = 0L
        files.forEach { f -> total += f.length(); if (total > MAX_DISK) f.delete() }
    }

    @Suppress("DEPRECATION")
    private fun decode(item: FileItem, px: Int): Bitmap? {
        val file = File(item.path)
        return when (item.kind) {
            FileKind.IMAGE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ThumbnailUtils.createImageThumbnail(file, Size(px, px), null)
            } else {
                sampled(item.path, px)
            }
            FileKind.VIDEO -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ThumbnailUtils.createVideoThumbnail(file, Size(px, px), null)
            } else {
                ThumbnailUtils.createVideoThumbnail(item.path, MediaStore.Images.Thumbnails.MINI_KIND)
            }
            FileKind.AUDIO -> MediaMetadataRetriever().run {
                try {
                    setDataSource(item.path)
                    embeddedPicture?.let { bytes ->
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        opts.inSampleSize = sampleSize(opts.outWidth, opts.outHeight, px)
                        opts.inJustDecodeBounds = false
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    }
                } finally {
                    release()
                }
            }
            FileKind.APK -> {
                val pm = context.packageManager
                val info = pm.getPackageArchiveInfo(item.path, 0) ?: return null
                val app = info.applicationInfo ?: return null
                app.sourceDir = item.path
                app.publicSourceDir = item.path
                val d = app.loadIcon(pm)
                val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                d.setBounds(0, 0, px, px)
                d.draw(Canvas(bmp))
                bmp
            }
            else -> null
        }
    }

    private fun sampled(path: String, px: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        opts.inSampleSize = sampleSize(opts.outWidth, opts.outHeight, px)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(path, opts)
    }

    private companion object { const val MAX_DISK = 80L * 1000 * 1000 }

    private fun sampleSize(w: Int, h: Int, px: Int): Int {
        var s = 1
        while (w / (s * 2) >= px && h / (s * 2) >= px) s *= 2
        return s
    }
}
