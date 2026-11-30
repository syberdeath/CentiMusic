package com.centidial.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centidial.data.AvatarStyle
import com.centidial.data.ContactsRepository
import com.centidial.data.DialPrefs
import com.centidial.data.PhoneText
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.NmTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The current settings, for any composable that needs them. */
val LocalPrefs = compositionLocalOf { DialPrefs() }

// ---- Contact photos ----

private val photoCache = LruCache<String, Bitmap>(48)

@Composable
fun rememberContactPhoto(uri: String?): Bitmap? {
    val context = LocalContext.current
    val photo by produceState(initialValue = uri?.let { photoCache.get(it) }, uri) {
        if (uri.isNullOrBlank()) {
            value = null
            return@produceState
        }
        val cached = photoCache.get(uri)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { ContactsRepository(context.applicationContext).loadPhoto(uri) }
        if (loaded != null) photoCache.put(uri, loaded)
        value = loaded
    }
    return photo
}

// ---- Dot-matrix avatar ----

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

/** Avatar for a contact, honouring the "avatar style" setting. */
@Composable
fun ContactAvatar(name: String?, photoUri: String?, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val style = LocalPrefs.current.avatarStyle
    val photo = if (style == AvatarStyle.DOTS) rememberContactPhoto(photoUri) else null
    val colors = NmTheme.colors
    if (photo != null) {
        Box(modifier.size(size).clip(CircleShape).background(colors.surfaceHigh), contentAlignment = Alignment.Center) {
            DotAvatar(photo = photo, size = size, resolution = if (size > 80.dp) 31 else 17)
        }
        return
    }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        val initials = name?.let(PhoneText::initials).orEmpty()
        if (initials.isNotEmpty()) {
            Text(initials, style = NmTheme.type.label.copy(fontSize = (size.value * 0.36f).sp), color = colors.textPrimary)
        } else {
            Icon(DialIcons.Person, null, tint = colors.textSecondary, modifier = Modifier.size(size * 0.48f))
        }
    }
}

/**
 * The call screen's centrepiece: the dot avatar inside a thin dotted ring, with a lit arc that orbits
 * while the call connects or rings and a slow breathing glow once it's live.
 */
@Composable
fun CallerOrb(photo: Bitmap?, animate: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val orbit = LocalPrefs.current.orbitAnimation
    val transition = rememberInfiniteTransition(label = "orb")
    val spin by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "spin",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "breathe",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f - 4.dp.toPx()
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val dot = 1.5.dp.toPx()
            val count = 72
            for (k in 0 until count) {
                val deg = k * 360f / count
                val a = deg * PI / 180.0
                val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                val alpha = if (animate && orbit) {
                    // A comet of lit dots chasing round the ring.
                    val behind = ((spin - deg) % 360f + 360f) % 360f
                    if (behind < 110f) 0.15f + 0.85f * (1f - behind / 110f) else 0.15f
                } else {
                    if (animate) 0.5f else breathe * 0.6f
                }
                drawCircle(colors.textPrimary, radius = dot, center = p, alpha = alpha)
            }
        }
        Box(
            Modifier
                .size(size * 0.84f)
                .clip(CircleShape)
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            DotAvatar(photo = photo, size = size * 0.84f, resolution = 31)
        }
    }
}
