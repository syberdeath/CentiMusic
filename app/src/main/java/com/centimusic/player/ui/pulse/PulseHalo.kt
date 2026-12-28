package com.centimusic.player.ui.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.centimusic.player.data.preferences.PulseStyle
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.centimusic.player.data.preferences.ThemeMode

/**
 * The pulse (visualizer) engine. Audio comes from [ArtworkPulse] (loudness history and frequency
 * bands measured in the player's audio sink); each theme draws it with its own visualizers:
 * [DarkPulse], [LightPulse], [JarvisPulse] and [ReggaePulse]. This file holds the shared
 * geometry, user settings and drawing helpers.
 */
@Immutable
data class PulseSettings(
    val style: PulseStyle = PulseStyle.SPECTRUM,
    val enabled: Boolean = true,
    /** Speed and size of the motion, 0.5..1.5. */
    val intensity: Float = 1f,
    /** How strongly the visuals react to the audio, 0.5..2. */
    val sensitivity: Float = 1f,
    /** 30 fps and lighter particle effects. */
    val batterySaver: Boolean = false,
)

val LocalPulseSettings = staticCompositionLocalOf { PulseSettings() }

/**
 * Drawn around circular artwork of diameter [artworkFraction] × this canvas. [timeSec] only
 * advances while music plays. [style] defaults to the user's (or the theme's) visualizer.
 */
@Composable
fun PulseHalo(
    pulse: ArtworkPulse,
    artworkFraction: Float,
    timeSec: () -> Float,
    modifier: Modifier = Modifier,
    style: PulseStyle = LocalPulseSettings.current.style,
    dotColor: Color = Color.White,
    accent: Color = Color(0xFFFF3030),
    restColor: Color = Color.White,
    accent2: Color = accent,
) {
    val settings = LocalPulseSettings.current
    Canvas(modifier) {
        if (!settings.enabled) {
            drawCircle(restColor, radius = size.minDimension / 2f * artworkFraction * 1.04f, center = center, alpha = 0.12f, style = Stroke(width = 1f * density))
            return@Canvas
        }
        drawPulse(
            style, pulse.activity, pulse.level, pulse.history, pulse.bands, artworkFraction, timeSec() * settings.intensity,
            dotColor, accent, restColor, accent2, settings.sensitivity, if (settings.batterySaver) 0.5f else 1f,
        )
    }
}

/** Draws one frame of [style] from raw values (also used by previews and screenshot tests). */
internal fun DrawScope.drawPulse(
    style: PulseStyle,
    activity: Float,
    level: Float,
    history: FloatArray,
    bands: FloatArray,
    artworkFraction: Float,
    time: Float,
    dotColor: Color,
    accent: Color,
    restColor: Color,
    accent2: Color = accent,
    sensitivity: Float = 1f,
    detail: Float = 1f,
) {
    val g = Geometry(
        activity = activity,
        rawLevel = level,
        history = history,
        bands = bands,
        half = size.minDimension / 2f,
        artHalf = size.minDimension / 2f * artworkFraction,
        time = time,
        sensitivity = sensitivity,
        detail = detail,
        accent2 = accent2,
    )
    // Faint outline at rest so the shape is still there while paused.
    drawCircle(restColor, radius = g.artHalf * 1.04f, center = center, alpha = 0.12f * (1f - g.activity), style = Stroke(width = 1f * density))
    if (g.activity <= 0.001f) return
    when (style.family) {
        ThemeMode.DARK -> with(DarkPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.LIGHT -> with(LightPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.JARVIS -> with(JarvisPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.REGGAE -> with(ReggaePulse) { draw(style, g, dotColor, accent) }
        ThemeMode.NOTHING_DARK -> with(NothingDarkPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.NOTHING_LIGHT -> with(NothingLightPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.NEON -> with(NeonPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.CAFE -> with(CafePulse) { draw(style, g, dotColor, accent) }
        ThemeMode.GALAXY -> with(GalaxyPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.JAZZ -> with(JazzPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.OCEAN -> with(OceanPulse) { draw(style, g, dotColor, accent) }
        ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
        ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL, ThemeMode.CLOVER, ThemeMode.WALLPAPER,
        -> with(MorePulse) { draw(style, g, dotColor, accent) }
    }
}

internal class Geometry(
    val activity: Float,
    rawLevel: Float,
    val history: FloatArray,
    val bands: FloatArray,
    val half: Float,
    val artHalf: Float,
    val time: Float,
    /** Input gain from the Sensitivity setting. */
    val sensitivity: Float = 1f,
    /** 1 normally, 0.5 in battery-friendly mode: scales particle counts. */
    val detail: Float = 1f,
    /** Secondary accent (orange for JARVIS). */
    val accent2: Color = Color.Unspecified,
) {
    val level: Float = (rawLevel * sensitivity).coerceIn(0f, 1f)

    /**
     * Beat strength 0..1: how far the current loudness jumps above its recent average (the last
     * dozen measured slices). Zero between hits, high on a kick or snare.
     */
    val onset: Float = run {
        if (history.size < 4) return@run 0f
        val n = minOf(12, history.size - 1)
        var sum = 0f
        for (k in 1..n) sum += history[history.lastIndex - k]
        val avg = (sum / n * sensitivity).coerceIn(0f, 1f)
        ((level - avg) * 3f).coerceIn(0f, 1f)
    }

    /** Radial room between the artwork and the canvas edge. */
    val bandStart get() = artHalf * 1.06f
    val bandEnd get() = half * 0.99f

    /** The secondary accent, or [accent] when the theme has none. */
    fun alt(accent: Color) = if (accent2 == Color.Unspecified) accent else accent2

    /** Particle count after battery-saver scaling. */
    fun count(n: Int) = (n * detail).toInt().coerceAtLeast(1)

    /** Loudness for slot [i] of [n] around the circle, newest at 12 o'clock. */
    fun value(i: Int, n: Int): Float {
        if (history.size < 2) return level
        val idx = history.size - 1 - (i * history.size / n)
        return (history[idx.coerceIn(0, history.lastIndex)] * sensitivity).coerceIn(0f, 1f)
    }

    /** Frequency band [b] (0 = bass), after sensitivity. */
    fun rawBand(b: Int): Float = if (bands.isEmpty()) level else (bands[b.coerceIn(0, bands.lastIndex)] * sensitivity).coerceIn(0f, 1f)

    /**
     * Frequency for slot [i] of [n], mirrored left/right: bass at 12 o'clock, treble at 6, so
     * the ring is symmetric. Interpolated between the measured bands.
     */
    fun band(i: Int, n: Int): Float {
        if (bands.isEmpty()) return level
        val p = ((i % n) + n) % n / n.toFloat()
        val d = (if (p <= 0.5f) p else 1f - p) * 2f
        return bandAt(d)
    }

    /** Frequency at position [x] 0..1 along the spectrum (bass → treble), interpolated. */
    fun bandAt(x01: Float): Float {
        if (bands.isEmpty()) return level
        val x = x01.coerceIn(0f, 1f) * (bands.size - 1)
        val lo = x.toInt().coerceIn(0, bands.size - 1)
        val hi = (lo + 1).coerceAtMost(bands.size - 1)
        val f = x - lo
        return ((bands[lo] * (1f - f) + bands[hi] * f) * sensitivity).coerceIn(0f, 1f)
    }

    /** Average of the lowest / highest / middle few bands. */
    val bass: Float get() = if (bands.size < 4) level else ((rawBand(0) + rawBand(1) + rawBand(2) + rawBand(3)) / 4f)
    val mid: Float get() = if (bands.size < 12) level else ((rawBand(6) + rawBand(7) + rawBand(8) + rawBand(9)) / 4f)
    val treble: Float get() = if (bands.size < 4) level else ((rawBand(bands.size - 1) + rawBand(bands.size - 2) + rawBand(bands.size - 3) + rawBand(bands.size - 4)) / 4f)
}

internal fun angle(i: Int, n: Int, offsetRad: Float = 0f) = -PI.toFloat() / 2f + offsetRad + 2f * PI.toFloat() * i / n

internal fun DrawScope.ring(g: Geometry, accent: Color) {
    drawCircle(
        accent,
        radius = g.artHalf * (1.04f + 0.11f * g.level),
        center = center,
        alpha = g.activity * (0.45f + 0.5f * g.level),
        style = Stroke(width = (1.5f + 1.5f * g.level) * density),
    )
}

/** Loudness with a floor, so every style keeps moving during quiet passages. */
internal val Geometry.drive get() = 0.25f + 0.75f * level

internal fun DrawScope.dotAt(color: Color, angle: Float, r: Float, radius: Float, alpha: Float) =
    drawCircle(color, radius = radius, center = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r), alpha = alpha.coerceIn(0f, 1f))

/** Thin rings that leave the artwork and fade as they spread, one every [period] seconds. */
internal fun DrawScope.ripples(g: Geometry, color: Color, count: Int, period: Float) {
    for (k in 0 until count) {
        val p = ((g.time / period) + k.toFloat() / count) % 1f
        val r = g.bandStart + (g.bandEnd - g.bandStart) * p
        drawCircle(color, radius = r, center = center, alpha = g.activity * (1f - p) * (0.15f + 0.35f * g.level), style = Stroke(width = 1.2f * density))
    }
}

internal const val TAU = 2f * PI.toFloat()

/** 0..1 fractional part, also for negative values. */
internal fun frac(x: Float) = ((x % 1f) + 1f) % 1f

/** Angle from [from] forward to [to], 0..2π. */
internal fun ahead(from: Float, to: Float) = ((to - from) % TAU + TAU) % TAU

internal fun DrawScope.ray(color: Color, ang: Float, r1: Float, r2: Float, width: Float, alpha: Float) =
    drawLine(
        color,
        start = Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
        end = Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2),
        strokeWidth = width,
        alpha = alpha.coerceIn(0f, 1f),
    )

/** Deterministic 0..1 noise for particle seeds (no allocation, stable across frames). */
internal fun rnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** A line drawn three times, wide and faint to thin and bright, so it reads as glowing neon. */
internal fun DrawScope.glowRay(color: Color, ang: Float, r1: Float, r2: Float, width: Float, alpha: Float) {
    ray(color, ang, r1, r2, width * 4f, alpha * 0.10f)
    ray(color, ang, r1, r2, width * 2.2f, alpha * 0.22f)
    ray(color, ang, r1, r2, width, alpha)
}

internal fun DrawScope.glowCircle(color: Color, r: Float, width: Float, alpha: Float, core: Color? = null) {
    drawCircle(color, radius = r, center = center, alpha = (alpha * 0.07f).coerceIn(0f, 1f), style = Stroke(width = width * 7f))
    drawCircle(color, radius = r, center = center, alpha = (alpha * 0.16f).coerceIn(0f, 1f), style = Stroke(width = width * 3.5f))
    drawCircle(color, radius = r, center = center, alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = width))
    if (core != null) drawCircle(core, radius = r, center = center, alpha = (alpha * 0.6f).coerceIn(0f, 1f), style = Stroke(width = width * 0.35f))
}

internal fun DrawScope.glowPath(color: Color, path: Path, width: Float, alpha: Float, core: Color? = null) {
    drawPath(path, color, alpha = (alpha * 0.08f).coerceIn(0f, 1f), style = Stroke(width = width * 7f, join = StrokeJoin.Round))
    drawPath(path, color, alpha = (alpha * 0.18f).coerceIn(0f, 1f), style = Stroke(width = width * 3.2f, join = StrokeJoin.Round))
    drawPath(path, color, alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = width, join = StrokeJoin.Round))
    if (core != null) drawPath(path, core, alpha = (alpha * 0.7f).coerceIn(0f, 1f), style = Stroke(width = width * 0.35f, join = StrokeJoin.Round))
}

/** Closed ring whose radius at each angle is [radius] (angle in radians, 0 = 12 o'clock). */
internal inline fun polarRing(cx: Float, cy: Float, points: Int, radius: (Int, Float) -> Float): Path {
    val path = Path()
    for (i in 0..points) {
        val ang = angle(i % points, points)
        val r = radius(i % points, ang)
        val x = cx + cos(ang) * r
        val y = cy + sin(ang) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** One arc on a circle of radius [r] around the centre, angles in degrees (0 = 3 o'clock). */
internal fun DrawScope.arcAt(color: Color, r: Float, startDeg: Float, sweepDeg: Float, width: Float, alpha: Float, cap: StrokeCap = StrokeCap.Butt) =
    drawArc(
        color = color,
        startAngle = startDeg,
        sweepAngle = sweepDeg,
        useCenter = false,
        topLeft = Offset(center.x - r, center.y - r),
        size = Size(r * 2f, r * 2f),
        alpha = alpha.coerceIn(0f, 1f),
        style = Stroke(width = width, cap = cap),
    )

/** Lets screenshot tests and previews draw one pulse frame without a live player. */
internal object PulseTestHook {
    fun fakeBands(level: Float, time: Float) = FloatArray(16) { i -> (level * (1.1f - 0.05f * i) * (0.75f + 0.25f * kotlin.math.sin(i * 1.7f + time))).coerceIn(0f, 1f) }

    fun DrawScope.draw(style: PulseStyle, level: Float, history: FloatArray, time: Float, dot: Color, accent: Color, bands: FloatArray = fakeBands(level, time), accent2: Color = accent) =
        drawPulse(style, 1f, level, history, bands, 0.76f, time, dot, accent, dot, accent2)
}
