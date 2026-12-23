package com.centidial.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import com.centi.kit.theme.DialIcons
import com.centi.kit.components.ThemePortrait
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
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

/** A contact's picture: their photo when they have one, otherwise the dot-matrix silhouette. */
@Composable
fun PersonPicture(photo: Bitmap?, size: Dp, modifier: Modifier = Modifier, resolution: Int = 29, accentDot: Boolean = false) {
    if (photo != null) {
        ContactPhoto(photo, size, modifier)
    } else {
        DotAvatar(photo = null, size = size, modifier = modifier, resolution = resolution, accentDot = accentDot)
    }
}

/** Avatar for a contact, honouring the "avatar style" setting. */
@Composable
fun ContactAvatar(name: String?, photoUri: String?, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val style = LocalPrefs.current.avatarStyle
    val photo = if (style == AvatarStyle.PHOTO) rememberContactPhoto(photoUri) else null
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
        val initials = name?.let(PhoneText::initials).orEmpty()
        if (initials.isNotEmpty()) {
            Text(initials, style = NmTheme.type.label.copy(fontSize = (size.value * 0.36f).sp), color = colors.textPrimary)
        } else {
            Icon(DialIcons.Person, null, tint = colors.textSecondary, modifier = Modifier.size(size * 0.48f))
        }
    }
}

/**
 * The call screen's centrepiece: the contact's picture wrapped in an animated dot display (see
 * [OrbitStyle]). Every style is lively while the call rings or connects and settles to a calm drift
 * once it's live.
 */
@Composable
fun CallerOrb(
    photo: Bitmap?,
    animate: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    style: OrbitStyle = LocalPrefs.current.orbitStyle,
) {
    val colors = NmTheme.colors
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
    // Rings are JARVIS; the other themes have a plain round picture with their own pulse.
    if (style == OrbitStyle.THEME && colors.scene != Scene.SUITE) {
        val image = remember(photo) { photo?.asImageBitmap() }
        ThemePortrait(image, size, time = { time }, energy = { energy }, modifier = modifier)
        return
    }
    val avatarFraction = when (style) {
        OrbitStyle.RING, OrbitStyle.OFF -> 0.84f
        OrbitStyle.GLYPH -> 0.7f
        else -> 0.62f
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (style != OrbitStyle.OFF) {
            Canvas(Modifier.size(size)) {
                val t = time
                val unit = this.size.minDimension / 2f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                // HUD ink follows the theme: red in Iron Man, white/black in the Nothing themes. The
                // marker stays visible against it (gold on red).
                val ink = colors.hud
                val accent = if (colors.hud == colors.accent) colors.gold else colors.accent
                val dot = (unit / 100f).coerceIn(0.9.dp.toPx(), 1.7.dp.toPx())
                when (style) {
                    OrbitStyle.THEME -> drawHud(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.HUD -> drawHud(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.ARC -> drawArcReactor(c, unit, dot, t, energy, ink, colors.gold)
                    OrbitStyle.GLYPH -> drawGlyph(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.PULSE -> drawPulse(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.SONAR -> drawSonar(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.BARS -> drawBars(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.ATOM -> drawAtom(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.VORTEX -> drawVortex(c, unit, dot, t, energy, ink, accent)
                    OrbitStyle.RING -> drawRing(c, unit - 2.5f * dot, dot, t, energy, ink)
                    OrbitStyle.OFF -> Unit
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
            PersonPicture(photo = photo, size = size * avatarFraction)
        }
    }
}

private fun breathe(t: Float) = 0.5f + 0.5f * sin(t * 4f)

/**
 * Arc reactor: ten coils of dots around the picture with a charge running round them, a turning
 * inner ring, gold bolts between the coils and soft pulses off the core while the call rings.
 */
private fun DrawScope.drawArcReactor(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, metal: Color) {
    val calm = 1f - energy
    // Pulses off the core (kept from the other styles).
    if (energy > 0.01f) {
        for (k in 0 until 2) {
            val p = (t * 0.6f + k * 0.5f) % 1f
            dotArc(c, unit * (0.64f + 0.3f * p), k * 5f, 354f, 6f, dot * 0.8f, ink, (1f - p) * 0.4f * energy)
        }
    }
    // Inner ring turning.
    dotArc(c, unit * 0.67f, t * 18f, 356f, 4f, dot * 0.75f, ink, 0.4f + 0.2f * breathe(t))
    // Ten coils, three dots deep; the charge lights them one after another.
    val charge = (t * 2.2f) % 10f
    for (s in 0 until 10) {
        val start = -90f + s * 36f + 5f
        val behind = ((charge - s) % 10f + 10f) % 10f
        val lit = if (behind < 3f) 1f - behind / 3f else 0f
        val alpha = 0.28f + 0.6f * lit * energy + 0.2f * calm * breathe(t + s * 0.3f)
        for (row in 0 until 3) {
            dotArc(c, unit * (0.76f + row * 0.06f), start, 26f, 3.2f, dot * (0.85f + 0.1f * row), ink, alpha)
        }
        // Gold bolt between coils.
        dotAt(c, unit * 0.82f, start - 5f, dot * 1.2f, metal, 0.85f)
    }
    // Outer casing.
    dotArc(c, unit * 0.97f, 0f, 357f, 3f, dot * 0.6f, metal, 0.45f)
}

/** Nothing Phone-style light strips: four arcs lit one after another, and a filling progress arc. */
private fun DrawScope.drawGlyph(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, accent: Color) {
    val calm = 1f - energy
    val active = ((t * 2.6f).toInt()) % 4
    val phase = (t * 2.6f) % 1f
    for (s in 0 until 4) {
        val start = -90f + s * 90f + 6f
        val lit = if (s == active) 1f - phase * 0.4f else if (s == (active + 3) % 4) 0.6f - phase * 0.4f else 0.12f
        val alpha = lit * energy + (0.25f + 0.2f * breathe(t)) * calm
        dotArc(c, unit * 0.92f, start, 78f, 1.6f, dot * 1.35f, ink, alpha)
    }
    // Progress strip: fills round, red dot at its head.
    val fill = ((t * 0.35f) % 1f) * 360f
    dotArc(c, unit * 0.8f, -90f, 356f, 3f, dot * 0.6f, ink, 0.14f)
    if (energy > 0.01f) {
        dotArc(c, unit * 0.8f, -90f, fill, 3f, dot * 0.9f, ink, 0.75f * energy)
        dotAt(c, unit * 0.8f, -90f + fill, dot * 1.7f, accent, energy)
    }
}

/** Four rings that light up from the inside out. */
private fun DrawScope.drawPulse(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, accent: Color) {
    val calm = 1f - energy
    for (i in 0 until 4) {
        val r = unit * (0.68f + i * 0.09f)
        val wave = sin(2f * PI.toFloat() * (t * 1.1f - i * 0.17f)).coerceAtLeast(0f)
        val alpha = 0.12f + 0.85f * wave * wave * wave * energy + 0.22f * calm * breathe(t - i * 0.3f)
        val step = 360f / (48 + i * 12)
        dotArc(c, r, i * 3f, 360f - step, step, dot * (0.8f + 0.12f * i), ink, alpha)
    }
    dotAt(c, unit * 0.95f, -90f, dot * 1.6f, accent, 0.4f + 0.6f * energy)
}

/** Ripples spreading off the picture. */
private fun DrawScope.drawSonar(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, accent: Color) {
    val calm = 1f - energy
    dotArc(c, unit * 0.66f, 0f, 356f, 4f, dot * 0.8f, ink, 0.35f + 0.25f * calm * breathe(t))
    for (k in 0 until 4) {
        val p = (t * 0.5f + k * 0.25f) % 1f
        val fade = (1f - p) * (1f - p)
        dotArc(c, unit * (0.66f + 0.33f * p), k * 7f, 354f, 5f, dot * (1f - 0.3f * p), ink, 0.75f * fade * energy)
    }
    if (energy > 0.01f) {
        val p = (t * 0.5f) % 1f
        dotAt(c, unit * (0.66f + 0.33f * p), -90f, dot * 1.6f, accent, (1f - p) * energy)
    }
}

/** A ring of radial dot bars bouncing like an equalizer. */
private fun DrawScope.drawBars(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, accent: Color) {
    val bars = 40
    val maxDots = 7
    for (k in 0 until bars) {
        val deg = k * 360f / bars - 90f
        val n = (sin(t * 6.3f + k * 0.9f) + sin(t * 3.7f + k * 2.3f) + 2f) / 4f
        val height = 1 + ((maxDots - 1) * n * energy).toInt()
        for (j in 0 until maxDots) {
            val r = unit * (0.67f + j * 0.048f)
            val on = j < height
            val color = if (on && j == height - 1 && k == 0) accent else ink
            dotAt(c, r, deg, dot * 0.95f, color, if (on) 0.85f - j * 0.07f else 0.08f)
        }
    }
}

/** Three tilted orbits with a dot travelling each, one of them red. */
private fun DrawScope.drawAtom(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, accent: Color) {
    val spin = t * 10f
    for (o in 0 until 3) {
        val tilt = (spin + o * 60f) * PI.toFloat() / 180f
        val rx = unit * 0.93f
        val ry = unit * 0.36f
        fun point(theta: Float): Offset {
            val x = rx * cos(theta)
            val y = ry * sin(theta)
            return Offset(c.x + x * cos(tilt) - y * sin(tilt), c.y + x * sin(tilt) + y * cos(tilt))
        }
        for (k in 0 until 64) {
            drawCircle(ink, radius = dot * 0.6f, center = point(k * 2f * PI.toFloat() / 64f), alpha = 0.18f)
        }
        val head = t * (1.6f + o * 0.35f) + o * 2.1f
        for (k in 0 until 12) {
            val alpha = (1f - k / 12f) * (0.35f + 0.65f * energy)
            drawCircle(
                if (o == 0 && k == 0) accent else ink,
                radius = dot * (1.8f - k * 0.1f),
                center = point(head - k * 0.07f),
                alpha = alpha,
            )
        }
    }
}

/** Spiral arms of dots turning around the picture. */
private fun DrawScope.drawVortex(c: Offset, unit: Float, dot: Float, t: Float, energy: Float, ink: Color, accent: Color) {
    val turn = t * 70f
    val arms = 6
    for (a in 0 until arms) {
        for (i in 0 until 16) {
            val f = i / 15f
            val r = unit * (0.66f + 0.32f * f)
            val deg = a * 360f / arms + i * 11f - turn
            val alpha = (0.15f + 0.7f * f) * (0.4f + 0.6f * energy)
            dotAt(c, r, deg, dot * (0.6f + 0.6f * f), if (a == 0 && i == 15) accent else ink, alpha)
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
