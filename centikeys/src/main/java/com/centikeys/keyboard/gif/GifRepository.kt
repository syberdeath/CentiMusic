package com.centikeys.keyboard.gif

import android.content.Context
import android.os.Build
import coil3.ImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * GIF search through GIPHY. Only search terms (and the API key) are sent; nothing else the user
 * types. Chosen GIFs are downloaded into the app's cache so they can be shared as real GIFs.
 */
class GifRepository(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    /** Animated image loader for the previews (shared, with its own memory and disk cache). */
    val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(AnimatedImageDecoder.Factory()) else add(GifDecoder.Factory())
            }
            .build()
    }

    /** Trending GIFs when [query] is blank, otherwise search results. */
    suspend fun load(apiKey: String, query: String): List<Gif> = withContext(Dispatchers.IO) {
        val base = if (query.isBlank()) "https://api.giphy.com/v1/gifs/trending" else "https://api.giphy.com/v1/gifs/search"
        val url = base.toHttpUrl().newBuilder()
            .addQueryParameter("api_key", apiKey)
            .addQueryParameter("limit", "36")
            .addQueryParameter("rating", "pg-13")
            .apply { if (query.isNotBlank()) addQueryParameter("q", query.trim()) }
            .build()
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("GIPHY ${response.code}")
            parse(response.body?.string().orEmpty())
        }
    }

    private fun parse(json: String): List<Gif> {
        val data = JSONObject(json).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { i ->
            val item = data.optJSONObject(i) ?: return@mapNotNull null
            val images = item.optJSONObject("images") ?: return@mapNotNull null
            val preview = images.optJSONObject("fixed_width_small") ?: images.optJSONObject("fixed_width") ?: return@mapNotNull null
            val send = images.optJSONObject("downsized") ?: images.optJSONObject("original") ?: preview
            val previewUrl = preview.optString("url")
            val sendUrl = send.optString("url")
            if (previewUrl.isBlank() || sendUrl.isBlank()) return@mapNotNull null
            Gif(
                id = item.optString("id", previewUrl),
                title = item.optString("title").ifBlank { "GIF" },
                previewUrl = previewUrl,
                sendUrl = sendUrl,
                pageUrl = item.optString("url", sendUrl),
                width = preview.optString("width").toIntOrNull() ?: 100,
                height = preview.optString("height").toIntOrNull() ?: 100,
            )
        }
            // The same GIF can come back twice; the grid needs each one once.
            .distinctBy { it.id }
    }

    /** Downloads [gif] into the cache (kept small) and returns the file to share. */
    suspend fun download(gif: Gif): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "gifs").apply { mkdirs() }
        val file = File(dir, gif.id.filter { it.isLetterOrDigit() }.ifBlank { "gif" } + ".gif")
        if (!file.exists() || file.length() == 0L) {
            // Download beside it and rename at the end, so a broken connection never leaves a half
            // file that would be reused next time.
            val part = File(dir, file.name + ".part")
            try {
                client.newCall(Request.Builder().url(gif.sendUrl).build()).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("Download ${response.code}")
                    val body = response.body ?: throw IOException("Empty GIF")
                    part.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                if (!part.renameTo(file)) throw IOException("Couldn't save GIF")
            } finally {
                part.delete()
            }
        } else {
            // Mark it as just used so the cleanup below keeps it.
            file.setLastModified(System.currentTimeMillis())
        }
        trimCache(dir)
        file
    }

    /** Keeps only the most recent few GIFs and stickers. */
    fun trimCache(dir: File = File(context.cacheDir, "gifs")) {
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(MAX_CACHED)?.forEach { it.delete() }
    }

    private companion object {
        const val MAX_CACHED = 30
    }
}
