package com.centikeys.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/**
 * The keyboard's photo background. The chosen photo is copied (downscaled) into the app's private
 * files, so it keeps working after the picker's permission ends, and nothing else can read it.
 */
object KeyboardBackground {
    private const val FILE = "keyboard_background.jpg"
    private const val MAX_SIZE = 1600

    private fun file(context: Context) = File(context.filesDir, FILE)

    /** Copies the photo at [uri] into app storage. False if it couldn't be read. */
    suspend fun save(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decode(context, uri) ?: return@runCatching false
            file(context).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            true
        }.getOrDefault(false)
    }

    suspend fun delete(context: Context) = withContext(Dispatchers.IO) { file(context).delete() }

    /** The saved photo, frosted when [blur] is on; null when there is none. */
    suspend fun load(context: Context, blur: Boolean): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val f = file(context)
            if (!f.exists()) return@runCatching null
            val bitmap = BitmapFactory.decodeFile(f.path) ?: return@runCatching null
            (if (blur) frost(bitmap) else bitmap).asImageBitmap()
        }.getOrNull()
    }

    /** Decodes with orientation applied (ImageDecoder on Android 9+), capped at [MAX_SIZE]. */
    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val largest = max(info.size.width, info.size.height)
                if (largest > MAX_SIZE) {
                    val scale = MAX_SIZE.toFloat() / largest
                    decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIZE) sample *= 2
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }

    /** Cheap frosted-glass blur: shrink a lot, then scale back up with filtering. */
    private fun frost(src: Bitmap): Bitmap {
        val small = Bitmap.createScaledBitmap(src, max(1, src.width / 24), max(1, src.height / 24), true)
        val mid = Bitmap.createScaledBitmap(small, max(1, src.width / 6), max(1, src.height / 6), true)
        return Bitmap.createScaledBitmap(mid, src.width / 2, src.height / 2, true)
    }
}

/** The background photo for [settings], loaded off the main thread; null when off. */
@Composable
fun rememberKeyboardBackground(settings: KeyboardSettings): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val image by produceState<ImageBitmap?>(null, settings.backgroundImage, settings.backgroundVersion, settings.backgroundBlur) {
        value = if (settings.backgroundImage) KeyboardBackground.load(context, settings.backgroundBlur) else null
    }
    return image
}
