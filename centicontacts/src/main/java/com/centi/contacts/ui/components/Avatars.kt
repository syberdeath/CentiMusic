package com.centi.contacts.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.contacts.data.AvatarStyle
import com.centi.contacts.data.ContactsRepository
import com.centi.contacts.data.Settings
import com.centi.contacts.data.initialsOf
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import kotlin.math.hypot
import com.centi.kit.components.mechanicalBorder

/** The current settings, for any composable that needs them. */
val LocalSettings = compositionLocalOf { Settings() }

// ---- Contact photos ----

private val photoCache = LruCache<String, Bitmap>(64)

@Composable
fun rememberContactPhoto(uri: String?): Bitmap? {
    val context = LocalContext.current
    val photo by produceState(initialValue = uri?.let { photoCache.get(it) }, uri) {
        if (uri.isNullOrBlank()) {
            value = null
            return@produceState
        }
        photoCache.get(uri)?.let {
            value = it
            return@produceState
        }
        val loaded = ContactsRepository(context.applicationContext).loadPhoto(uri, 384)
        if (loaded != null) photoCache.put(uri, loaded)
        value = loaded
    }
    return photo
}

// ---- Dot-matrix avatar (as in CentiDial) ----

/** Brightness 0..1 for each cell of an [n]×[n] grid: a head-and-shoulders silhouette. */
private fun silhouetteGrid(n: Int): FloatArray = FloatArray(n * n) { k ->
    val x = (k % n + 0.5f) / n
    val y = (k / n + 0.5f) / n
    val head = hypot(x - 0.5f, y - 0.37f) < 0.165f
    val bx = (x - 0.5f) / 0.33f
    val by = (y - 0.99f) / 0.36f
    val body = bx * bx + by * by < 1f && y > 0.62f
    when {
        head -> 1f
        body -> 0.9f
        else -> 0f
    }
}

/** The photo, centre-cropped and sampled to [n]×[n] luminance values. */
private fun photoGrid(bitmap: Bitmap, n: Int): FloatArray {
    val side = minOf(bitmap.width, bitmap.height)
    val cropped = Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
    val small = Bitmap.createScaledBitmap(cropped, n, n, true)
    val px = IntArray(n * n)
    small.getPixels(px, 0, n, 0, 0, n, n)
    val lum = FloatArray(n * n) { i ->
        val c = px[i]
        0.2126f * ((c shr 16 and 0xFF) / 255f) + 0.7152f * ((c shr 8 and 0xFF) / 255f) + 0.0722f * ((c and 0xFF) / 255f)
    }
    val lo = lum.minOrNull() ?: 0f
    val hi = lum.maxOrNull() ?: 1f
    val span = (hi - lo).coerceAtLeast(0.08f)
    return FloatArray(n * n) { i -> ((lum[i] - lo) / span).coerceIn(0f, 1f) }
}

/**
 * A round avatar drawn entirely in dots, like a Glyph Matrix: the contact photo when there is one,
 * else a head-and-shoulders silhouette on a faint dot field.
 */
@Composable
fun DotAvatar(
    photo: Bitmap?,
    size: Dp,
    modifier: Modifier = Modifier,
    resolution: Int = 31,
    color: Color = NmTheme.colors.textPrimary,
    accentDot: Boolean = false,
) {
    val grid = remember(photo, resolution) { photo?.let { photoGrid(it, resolution) } ?: silhouetteGrid(resolution) }
    val accent = NmTheme.colors.accent
    Canvas(modifier.size(size)) {
        val n = resolution
        val cell = this.size.minDimension / n
        val c = (n - 1) / 2f
        val limit = (n / 2f - 0.3f) * (n / 2f - 0.3f)
        for (j in 0 until n) for (i in 0 until n) {
            val dx = i - c
            val dy = j - c
            if (dx * dx + dy * dy > limit) continue
            val v = grid[j * n + i]
            val center = Offset(cell * (i + 0.5f), cell * (j + 0.5f))
            if (v > 0.06f) {
                drawCircle(color, radius = cell * (0.16f + 0.22f * v), center = center, alpha = 0.35f + 0.65f * v)
            } else {
                drawCircle(color, radius = cell * 0.2f, center = center, alpha = 0.1f)
            }
        }
        if (accentDot) {
            drawCircle(accent, radius = cell * 0.5f, center = Offset(cell * (n - 4.5f), cell * 4f))
        }
    }
}

/** The contact's own photo, as is, in a circle. */
@Composable
fun ContactPhoto(photo: Bitmap, size: Dp, modifier: Modifier = Modifier) {
    val image = remember(photo) { photo.asImageBitmap() }
    Image(
        bitmap = image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}

/** A contact's large picture: their photo when they have one, otherwise the dot-matrix silhouette. */
@Composable
fun PersonPicture(photoUri: String?, size: Dp, modifier: Modifier = Modifier, resolution: Int = 29, accentDot: Boolean = false) {
    val photo = if (LocalSettings.current.avatarStyle == AvatarStyle.PHOTO) rememberContactPhoto(photoUri) else null
    if (photo != null) {
        ContactPhoto(photo, size, modifier)
    } else {
        DotAvatar(photo = null, size = size, modifier = modifier, resolution = resolution, accentDot = accentDot)
    }
}

/** List avatar, honouring the "contact pictures" setting: photo, or initials in dot type. */
@Composable
fun ContactAvatar(name: String?, photoUri: String?, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val photo = if (LocalSettings.current.avatarStyle == AvatarStyle.PHOTO) rememberContactPhoto(photoUri) else null
    val colors = NmTheme.colors
    if (photo != null) {
        ContactPhoto(photo, size, modifier)
        return
    }
    Box(
        modifier
            .size(size)
            .border(1.dp, colors.divider, CircleShape)
            .clip(CircleShape)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(colors.surfaceHigh, colors.surface))),
        contentAlignment = Alignment.Center,
    ) {
        val initials = name?.let(::initialsOf)?.takeIf { it != "#" }.orEmpty()
        if (initials.isNotEmpty()) {
            Text(initials, style = NmTheme.type.label.copy(fontSize = (size.value * 0.36f).sp), color = colors.textPrimary)
        } else {
            Icon(DialIcons.Person, null, tint = colors.textSecondary, modifier = Modifier.size(size * 0.48f))
        }
    }
}
