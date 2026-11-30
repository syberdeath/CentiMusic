package com.centidial.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centidial.data.AvatarStyle
import com.centidial.data.ContactsRepository
import com.centidial.data.DialPrefs
import com.centidial.data.OrbitStyle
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
 * The call screen's centrepiece: the dot avatar wrapped in an animated dot display.
 *
 * - HUD: a heads-up-display of dotted rings turning against each other, a radar sweep, sonar
 *   pulses and one red marker while the call rings or connects; once it's live everything slows to
 *   a calm drift.
 * - RING: a single dotted ring with a comet of lit dots.
 */
@Composable
fun CallerOrb(photo: Bitmap?, animate: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val style = LocalPrefs.current.orbitStyle
    val speed by animateFloatAsState(if (animate) 1f else 0.22f, tween(900), label = "speed")
    val energy by animateFloatAsState(if (animate) 1f else 0f, tween(900), label = "energy")
    // Accumulated, speed-scaled time: drives every layer without jumps when the speed changes.
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(style) {
        if (style == OrbitStyle.OFF) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                time += (now - last) / 1_000_000_000f * speed
                last = now
            }
        }
    }
    val avatarFraction = if (style == OrbitStyle.HUD) 0.62f else 0.84f
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (style != OrbitStyle.OFF) {
            Canvas(Modifier.size(size)) {
                val t = time
                val unit = this.size.minDimension / 2f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val ink = colors.textPrimary
                val dot = 1.5.dp.toPx()
                if (style == OrbitStyle.HUD) {
                    drawHud(c, unit, dot, t, energy, ink, colors.accent)
                } else {
                    drawRing(c, unit - 4.dp.toPx(), dot, t, energy, ink)
                }
            }
        }
        Box(
            Modifier
                .size(size * avatarFraction)
                .clip(CircleShape)
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            DotAvatar(photo = photo, size = size * avatarFraction, resolution = 29)
        }
    }
}

private fun DrawScope.dotAt(c: Offset, r: Float, deg: Float, radius: Float, color: Color, alpha: Float) {
    if (alpha <= 0.01f) return
    val a = deg * PI.toFloat() / 180f
    drawCircle(color, radius = radius, center = Offset(c.x + r * cos(a), c.y + r * sin(a)), alpha = alpha.coerceIn(0f, 1f))
}

/** Dots along an arc, every [step] degrees. */
private fun DrawScope.dotArc(
    c: Offset, r: Float, start: Float, sweep: Float, step: Float, radius: Float, color: Color, alpha: Float,
    fadeEnds: Boolean = false,
) {
    val n = (sweep / step).toInt()
    for (k in 0..n) {
        val f = if (n == 0) 0f else k / n.toFloat()
        val fade = if (fadeEnds) sin(f * PI.toFloat()).coerceAtLeast(0.15f) else 1f
        dotAt(c, r, start + k * step, radius, color, alpha * fade)
    }
}

private fun DrawScope.drawRing(c: Offset, r: Float, dot: Float, t: Float, energy: Float, ink: Color) {
    val head = (t * 140f) % 360f
    for (k in 0 until 72) {
        val deg = k * 5f
        val behind = ((head - deg) % 360f + 360f) % 360f
        val comet = if (behind < 110f) 1f - behind / 110f else 0f
        dotAt(c, r, deg, dot, ink, 0.18f + 0.82f * comet * energy + 0.25f * (1f - energy))
    }
}

private fun DrawScope.drawHud(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, accent: Color) {
    val calm = 1f - energy
    val breathe = 0.5f + 0.5f * sin(t * 4f)

    // Sonar: dotted rings rising off the avatar and fading out.
    if (energy > 0.01f) {
        for (k in 0 until 2) {
            val p = ((t * 0.7f + k * 0.5f) % 1f)
            val r = unit * (0.64f + 0.34f * p)
            dotArc(c, r, 0f, 354f, 6f, dot * 0.8f, ink, (1f - p) * 0.45f * energy)
        }
    }

    // 1. Inner ring hugging the avatar, drifting backwards.
    dotArc(c, unit * 0.67f, -t * 12f, 356f, 4f, dot * 0.7f, ink, 0.22f + 0.1f * calm * breathe)

    // 2. Three arc segments turning clockwise, heavier dots at their ends, a red marker leading one.
    val segStart = t * 26f
    for (s in 0 until 3) {
        val start = segStart + s * 120f
        dotArc(c, unit * 0.75f, start, 72f, 2.4f, dot * 0.85f, ink, 0.55f + 0.25f * energy, fadeEnds = false)
        dotAt(c, unit * 0.75f, start, dot * 1.5f, ink, 0.9f)
        dotAt(c, unit * 0.75f, start + 72f, dot * 1.5f, ink, 0.9f)
    }
    dotAt(c, unit * 0.75f, segStart + 72f + 6f, dot * 1.8f, accent, 1f)

    // 3. Dashed ring turning the other way, faster.
    val dashStart = -t * 44f
    for (d in 0 until 24) {
        dotArc(c, unit * 0.84f, dashStart + d * 15f, 6f, 3f, dot * 0.75f, ink, 0.38f + 0.2f * energy)
    }

    // 4. Outer scale: fine dots, major ticks every 30°, corner brackets.
    val outer = unit * 0.95f
    dotArc(c, outer, 0f, 357f, 3f, dot * 0.55f, ink, 0.16f)
    for (k in 0 until 12) {
        val deg = k * 30f
        for (j in 0 until 3) dotAt(c, unit * (0.89f + j * 0.035f), deg, dot * 0.7f, ink, 0.55f)
    }
    for (k in 0 until 4) {
        dotArc(c, unit * 0.99f, 45f + k * 90f - 9f, 18f, 3f, dot, ink, 0.75f)
    }

    // Comet chasing round the outer scale while ringing.
    if (energy > 0.01f) {
        val head = (t * 160f) % 360f
        for (k in 0 until 24) {
            dotAt(c, outer, head - k * 3f, dot * (1.1f - k * 0.03f), ink, (1f - k / 24f) * energy)
        }
    }

    // 5. Radar sweep: a radial line of dots with a fading trail.
    if (energy > 0.01f) {
        val sweep = (t * 110f) % 360f
        for (trail in 0 until 6) {
            val deg = sweep - trail * 4f
            val a = (1f - trail / 6f) * 0.7f * energy
            var r = unit * 0.68f
            while (r < unit * 0.93f) {
                dotAt(c, r, deg, dot * 0.7f, ink, a)
                r += dot * 3.2f
            }
        }
    }
}
