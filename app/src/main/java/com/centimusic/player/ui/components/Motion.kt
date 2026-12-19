package com.centimusic.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.pulse.LocalPulseSettings
import com.centimusic.player.ui.pulse.rememberMotionEnabled
import com.centimusic.player.ui.theme.LocalThemeMode
import com.centimusic.player.ui.theme.NmTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

private fun clamp01(v: Float) = v.coerceIn(0f, 1f)
private fun bump(p: Float) = sin(PI.toFloat() * clamp01(p))

// ---------------------------------------------------------------------------------------------
// Like burst
// ---------------------------------------------------------------------------------------------

/**
 * Pops the heart and throws a burst in the theme's style when [liked] turns on: red and white
 * dots (Nothing), petals (Dark, Light), HUD ticks (JARVIS), tricolour confetti (Reggae) or neon
 * sparks (Neon). Only plays for a like made while this song is showing, never on a song change.
 */
fun Modifier.likeBurst(liked: Boolean, key: Any?): Modifier = composed {
    val mode = LocalThemeMode.current
    val colors = NmTheme.colors
    val ink = colors.textPrimary
    val accent = colors.accent
    val motion = rememberMotionEnabled()
    val progress = remember { Animatable(1f) }
    var last by remember(key) { mutableStateOf(liked) }
    LaunchedEffect(liked, key) {
        val fire = liked && !last && motion
        last = liked
        if (fire) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(720, easing = LinearEasing))
        }
    }
    this
        .drawWithContent {
            drawContent()
            val p = progress.value
            if (p < 1f) drawLikeBurst(mode, p, ink, accent)
        }
        .graphicsLayer {
            val p = progress.value
            val s = if (p < 1f) 1f + 0.32f * bump(p / 0.38f) - 0.12f * bump(p / 0.16f) else 1f
            scaleX = s
            scaleY = s
        }
}

private fun DrawScope.drawLikeBurst(mode: ThemeMode, p: Float, ink: Color, accent: Color) {
    val c = center
    val base = size.minDimension * 0.5f
    val travel = base * 1.5f * (1f - (1f - p).pow(3))
    val fade = 1f - clamp01((p - 0.45f) / 0.55f)
    // A ring that opens out behind the particles.
    drawCircle(accent.copy(alpha = 0.55f * (1f - p)), base * (0.6f + 1.1f * p), c, style = Stroke(base * 0.08f * (1f - p) + 1f))
    val n = 12
    for (i in 0 until n) {
        val a = (i * 2f * PI.toFloat() / n) + (if (i % 2 == 0) 0f else 0.18f)
        val r = base * 0.5f + travel * (if (i % 3 == 0) 1f else 0.78f)
        val pos = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
        when (mode) {
            ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> {
                drawCircle(if (i % 4 == 0) accent else ink, base * 0.11f * (1f - 0.4f * p), pos, alpha = fade)
            }
            ThemeMode.DARK, ThemeMode.LIGHT -> {
                // Petals tumbling outwards.
                val petal = if (mode == ThemeMode.LIGHT) (if (i % 3 == 0) accent else Color(0xFFF4A7B0)) else (if (i % 3 == 0) Color(0xFF8B0000) else accent)
                rotate(a * 57.3f + p * 260f, pos) {
                    drawOval(petal, Offset(pos.x - base * 0.13f, pos.y - base * 0.07f), Size(base * 0.26f, base * 0.14f), alpha = fade)
                }
            }
            ThemeMode.JARVIS -> {
                val inner = base * 0.75f + travel * 0.6f
                val outer = inner + base * 0.32f
                drawLine(
                    if (i % 4 == 0) Color(0xFFFF8A3D) else accent,
                    Offset(c.x + cos(a) * inner, c.y + sin(a) * inner),
                    Offset(c.x + cos(a) * outer, c.y + sin(a) * outer),
                    strokeWidth = base * 0.07f,
                    cap = StrokeCap.Round,
                    alpha = fade,
                )
            }
            ThemeMode.REGGAE -> {
                val tri = listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853))
                rotate(a * 57.3f + p * 420f, pos) {
                    drawRect(tri[i % 3], Offset(pos.x - base * 0.08f, pos.y - base * 0.045f), Size(base * 0.16f, base * 0.09f), alpha = fade)
                }
            }
            ThemeMode.NEON -> {
                val spark = if (i % 2 == 0) Color(0xFFFF2BD6) else Color(0xFF21E6FF)
                val tail = Offset(c.x + cos(a) * (r - base * 0.38f), c.y + sin(a) * (r - base * 0.38f))
                drawLine(spark, tail, pos, strokeWidth = base * 0.2f, cap = StrokeCap.Round, alpha = 0.25f * fade)
                drawLine(spark, tail, pos, strokeWidth = base * 0.07f, cap = StrokeCap.Round, alpha = fade)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Edge lights (Nothing)
// ---------------------------------------------------------------------------------------------

/**
 * Light strips along the screen edges that flash with the music: each strip follows its own part
 * of the spectrum (bass on the long strips, treble on the small ones) and fades between beats.
 * With the visualizer off, battery saver on or the music paused they rest as faint outlines.
 */
@Composable
fun EdgeLights(pulse: ArtworkPulse, ink: Color, red: Color, modifier: Modifier = Modifier) {
    val settings = LocalPulseSettings.current
    val live = settings.enabled && !settings.batterySaver
    val sens = settings.sensitivity
    Canvas(modifier.fillMaxSize()) {
        val bands = if (live) pulse.bands else null
        val activity = if (live) pulse.activity else 0f
        fun band(from: Float, to: Float): Float {
            if (bands == null || bands.isEmpty() || activity <= 0f) return 0f
            val a = (from * (bands.size - 1)).toInt()
            val b = max(a, (to * (bands.size - 1)).toInt())
            var s = 0f
            for (k in a..b) s += bands[k]
            return clamp01(s / (b - a + 1) * sens * activity)
        }
        val inset = 6f * density
        val thick = 3f * density
        val w = size.width
        val h = size.height
        // (start, end, spectrum range, red?)
        val strips = listOf(
            Triple(Offset(inset, inset + h * 0.06f), Offset(inset, inset + h * 0.28f), 0f to 0.15f),
            Triple(Offset(inset + w * 0.06f, inset), Offset(w * 0.40f, inset), 0.1f to 0.3f),
            Triple(Offset(w - inset, h * 0.22f), Offset(w - inset, h * 0.58f), 0f to 0.2f),
            Triple(Offset(inset, h * 0.52f), Offset(inset, h * 0.74f), 0.3f to 0.55f),
            Triple(Offset(w * 0.32f, h - inset), Offset(w * 0.68f, h - inset), 0f to 0.12f),
            Triple(Offset(w - inset, h * 0.78f), Offset(w - inset, h * 0.92f), 0.55f to 1f),
        )
        strips.forEachIndexed { i, (a, b, range) ->
            val v = band(range.first, range.second)
            val glow = (0.08f + 0.92f * v.pow(1.4f))
            val color = if (i == 4) red else ink
            drawLine(color, a, b, strokeWidth = thick * 3.2f, cap = StrokeCap.Round, alpha = 0.18f * glow)
            drawLine(color, a, b, strokeWidth = thick, cap = StrokeCap.Round, alpha = 0.15f + 0.85f * glow)
        }
        // A small ring in the top-right corner, lit by the treble.
        val v = band(0.6f, 1f)
        val ringC = Offset(w - inset - 14f * density, inset + 14f * density)
        drawCircle(ink, 9f * density, ringC, alpha = 0.15f + 0.85f * (0.08f + 0.92f * v), style = Stroke(thick * 0.8f))
    }
}

// ---------------------------------------------------------------------------------------------
// Track change
// ---------------------------------------------------------------------------------------------

/**
 * Plays over the cover when the song changes, hiding the swap under a theme-made transition:
 * the cover dissolves into dots (Nothing), a blood-moon eclipse passes (Dark), a drift of petals
 * (Light), tricolour stripes (Reggae) or a neon glitch (Neon). JARVIS keeps its own scan line.
 */
@Composable
fun TrackChangeOverlay(songKey: Any?, enabled: Boolean, modifier: Modifier = Modifier) {
    val mode = LocalThemeMode.current
    if (mode == ThemeMode.JARVIS) return
    val ink = NmTheme.colors.textPrimary
    val accent = NmTheme.colors.accent
    val bg = NmTheme.colors.background
    val progress = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(songKey) }
    LaunchedEffect(songKey) {
        if (songKey == shown) return@LaunchedEffect
        shown = songKey
        if (!enabled) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(if (mode == ThemeMode.NEON) 520 else 760, easing = LinearEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        when (mode) {
            ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> dotDissolve(p, ink, accent, bg)
            ThemeMode.DARK -> eclipse(p, accent)
            ThemeMode.LIGHT -> petalDrift(p, accent)
            ThemeMode.REGGAE -> triStripes(p)
            ThemeMode.NEON -> neonGlitch(p)
            ThemeMode.JARVIS -> Unit
        }
    }
}

/** Dots swell from the centre outwards until they cover the cover, then shrink away again. */
private fun DrawScope.dotDissolve(p: Float, ink: Color, red: Color, bg: Color) {
    val cells = 15
    val step = size.minDimension / cells
    val maxD = hypot(size.width / 2f, size.height / 2f)
    // A backing that hides the cross-fade at the middle of the transition.
    drawRect(bg, alpha = 0.9f * bump((p - 0.2f) / 0.6f))
    for (y in 0 until cells) for (x in 0 until cells) {
        val pos = Offset(step * (x + 0.5f), step * (y + 0.5f))
        val d = hypot(pos.x - center.x, pos.y - center.y) / maxD
        val local = clamp01((p - d * 0.35f) / 0.65f)
        val r = step * 0.62f * bump(local)
        if (r < 0.5f) continue
        drawCircle(if ((x * 7 + y * 3) % 23 == 0) red else ink, r, pos)
    }
}

/** A dark moon slides across the cover with a red rim, hiding the old cover and revealing the new. */
private fun DrawScope.eclipse(p: Float, red: Color) {
    val r = size.minDimension * 0.62f
    val x = -r + (size.width + 2f * r) * p
    val c = Offset(x, center.y)
    drawCircle(Brush.radialGradient(listOf(red.copy(alpha = 0.55f), Color.Transparent), c, r * 1.35f), r * 1.35f, c)
    drawCircle(Color(0xFF050505), r, c)
    drawCircle(red, r, c, style = Stroke(size.minDimension * 0.012f), alpha = 0.8f)
}

/** A gust of sakura petals sweeps diagonally across, thick enough in the middle to hide the swap. */
private fun DrawScope.petalDrift(p: Float, sakura: Color) {
    val pale = Color(0xFFF9D3D8)
    drawRect(Color(0xFFFAFAFA), alpha = 0.85f * bump((p - 0.25f) / 0.5f))
    val n = 34
    val s = size.minDimension
    for (i in 0 until n) {
        val lane = (i * 37 % n) / n.toFloat()
        val lag = (i % 7) * 0.06f
        val q = clamp01((p - lag) / 0.62f)
        if (q <= 0f || q >= 1f) continue
        val pos = Offset(-0.2f * s + q * 1.4f * s + lane * 0.2f * s, lane * size.height * 1.1f - q * 0.25f * s)
        rotate(q * 300f + i * 40f, pos) {
            drawOval(if (i % 3 == 0) sakura else pale, Offset(pos.x - s * 0.05f, pos.y - s * 0.028f), Size(s * 0.1f, s * 0.056f))
        }
    }
}

/** Red, yellow and green stripes wipe across and on out the other side. */
private fun DrawScope.triStripes(p: Float) {
    val tri = listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853))
    val band = size.width * 0.5f
    tri.forEachIndexed { i, color ->
        val q = clamp01((p - i * 0.1f) / 0.8f)
        val x = -band * 1.2f + (size.width + band * 2.4f) * q
        drawRect(color, Offset(x - band / 2f, 0f), Size(band, size.height), alpha = 0.92f)
    }
}

/** Horizontal slices jump sideways in magenta and cyan, then snap back clean. */
private fun DrawScope.neonGlitch(p: Float) {
    val slices = 11
    val h = size.height / slices
    val strength = bump(p)
    drawRect(Color(0xFF07040F), alpha = 0.7f * bump((p - 0.25f) / 0.5f))
    for (i in 0 until slices) {
        val seed = ((i * 73 + (p * 9f).toInt() * 31) % 17) / 17f
        if (seed < 0.35f) continue
        val shift = (seed - 0.5f) * size.width * 0.5f * strength
        val color = if (i % 2 == 0) Color(0xFFFF2BD6) else Color(0xFF21E6FF)
        drawRect(color, Offset(shift, i * h), Size(size.width * (0.3f + seed * 0.6f), h * 0.7f), alpha = 0.75f * strength)
    }
    drawRoundRect(Color.White, size = size, cornerRadius = CornerRadius(0f), alpha = 0.25f * bump(p / 0.2f))
}
