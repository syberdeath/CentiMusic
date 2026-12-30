package com.centimusic.player.ui.themes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.centi.kit.components.cookie
import com.centi.kit.components.wallShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

// The moving parts of the Wallpaper theme. All are drawn from a time and the music's loudness.

private const val TURN = 2f * PI.toFloat()

/** Distance from the middle at angle [a] for one of five soft shapes; 1 is the furthest any reaches. */
private fun outline(shape: Int, a: Float): Float = when (shape.mod(5)) {
    0 -> 0.94f + 0.06f * cos(12f * a)
    1 -> 0.83f + 0.17f * cos(4f * a)
    2 -> 0.84f / (cos(a).pow(4) + sin(a).pow(4)).pow(0.25f)
    3 -> 0.90f + 0.10f * cos(8f * a)
    else -> 0.86f + 0.14f * cos(5f * a)
}

/** A soft shape that keeps melting into the next one, once every whole number of [phase]. */
internal fun morph(c: Offset, r: Float, phase: Float, turn: Float): Path = Path().apply {
    val from = floor(phase).toInt()
    // Rests on each shape for half the time, then eases over.
    val p = ((phase - from - 0.5f) / 0.5f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    val n = 144
    for (i in 0 until n) {
        val a = i * TURN / n
        val d = r * (outline(from, a) * (1f - p) + outline(from + 1, a) * p)
        val x = c.x + d * cos(a + turn)
        val y = c.y + d * sin(a + turn)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun part(x: Float) = x - floor(x)

/** A fixed random number for item [i]. */
private fun spread(i: Int, salt: Int) = part(sin(i * 12.9898f + salt * 78.233f) * 43758.547f)

/** Little shapes rising through [area], turning and swaying as they go. */
internal fun DrawScope.wallFloaters(c: SceneColors, area: Rect, n: Int, t: Float, level: Float, alpha: Float) {
    for (i in 0 until n) {
        val life = part(spread(i, 1) + t * (0.035f + 0.045f * spread(i, 2)))
        val x = area.left + area.width * spread(i, 3) + sin(t * (0.5f + spread(i, 4)) + i) * 14f * density
        val y = area.bottom - area.height * life
        val r = (5f + 9f * spread(i, 5)) * density * (1f + 0.35f * level)
        val fade = (sin(life * PI.toFloat()) * 1.6f).coerceIn(0f, 1f)
        wallShape(Offset(x, y), r, i, if (i % 3 == 1) c.accent2 else c.accent, alpha * fade, t * (0.5f + spread(i, 6)) * (if (i % 2 == 0) 1f else -1f) + i)
    }
}

/** Outlines leaving a shape of radius [r], one after the other; stronger when it is loud. */
internal fun DrawScope.wallRipples(color: Color, at: Offset, r: Float, reach: Float, t: Float, alpha: Float, width: Float) {
    for (k in 0 until 3) {
        val life = part(t + k / 3f)
        drawPath(cookie(at, r + reach * life, 12, t * 0.4f + k), color, alpha * (1f - life), Stroke(width * (1f - 0.5f * life)))
    }
}

/** The home scene: a shape that melts from one form to the next, ripples, shapes circling it and a rocking pill. */
internal fun DrawScope.wallScene(c: SceneColors, soft: Color, soft2: Color, at: Offset, r: Float, t: Float, level: Float) {
    wallRipples(c.accent, at, r * 0.96f, r * 0.5f, t * 0.22f, 0.32f + 0.4f * level, 2f * density)
    val pill = at + Offset(-r * 1.1f, -r * (0.55f + 0.08f * sin(t * 0.8f)))
    rotate(-28f + 14f * sin(t * 0.6f), pill) {
        drawRoundRect(soft2, pill - Offset(r * 0.62f, r * 0.24f), Size(r * 1.24f, r * 0.48f), CornerRadius(r * 0.24f))
    }
    val big = r * (1f + 0.03f * sin(t * 0.9f) + 0.10f * level)
    drawPath(morph(at, big, t * 0.28f, t * 0.22f), soft)
    // A second shape inside it, turning the other way.
    drawPath(morph(at, big * 0.62f, t * 0.28f + 2f, -t * 0.34f), lerp(soft, c.accent, 0.22f + 0.25f * level))
    for (i in 0 until 5) {
        val a = i * TURN / 5f + t * 0.35f
        val p = at + Offset(cos(a) * r * 1.2f, sin(a) * r * 1.05f)
        // They fade out where the greeting is, below and to the left.
        val clear = if (p.y > at.y + r * 0.25f) ((p.x - at.x + r * 0.35f) / (r * 0.3f)).coerceIn(0f, 1f) else 1f
        wallShape(p, r * (0.10f + 0.03f * (i % 3)) * (1f + 0.5f * level), i, if (i % 2 == 0) c.accent else c.accent2, 0.9f * clear, t * 0.9f + i)
    }
}

/** Behind Now Playing: two pools of colour wandering about, large melting shapes and small ones floating up. */
internal fun DrawScope.wallPlayer(c: SceneColors, soft: Color, soft2: Color, t: Float, level: Float) {
    drawRect(Brush.verticalGradient(listOf(lerp(c.bg, soft, 0.9f), c.bg)))
    val pool = size.maxDimension * 0.42f
    for ((k, color) in listOf(c.accent, c.accent2).withIndex()) {
        val a = t * (if (k == 0) 0.22f else -0.17f) + k * 3f
        val at = Offset(size.width * (0.5f + 0.42f * cos(a)), size.height * (0.32f + 0.24f * sin(a * 1.3f)))
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = if (c.isDark) 0.15f + 0.10f * level else 0.09f + 0.06f * level), Color.Transparent), at, pool), pool, at)
    }
    val m = size.minDimension
    val one = Offset(size.width * (0.04f + 0.05f * sin(t * 0.3f)), size.height * (0.10f + 0.03f * cos(t * 0.37f)))
    val two = Offset(size.width * (0.98f + 0.05f * cos(t * 0.27f)), size.height * (0.58f + 0.03f * sin(t * 0.33f)))
    drawPath(morph(one, m * 0.30f * (1f + 0.12f * level), t * 0.16f, t * 0.14f), soft2, 0.55f)
    drawPath(morph(two, m * 0.26f * (1f + 0.12f * level), t * 0.16f + 1.5f, -t * 0.16f), soft, 0.7f)
    wallFloaters(c, Rect(0f, 0f, size.width, size.height * 0.66f), 16, t, level, 0.42f)
}

/** The scalloped rim turning behind the cover. */
internal fun DrawScope.wallRim(c: SceneColors, art: Rect, t: Float, level: Float) {
    val r = art.width / 2f
    drawPath(
        cookie(art.center, r * (1.07f + 0.04f * level), 12, t * 0.35f),
        Brush.linearGradient(
            listOf(c.accent, c.accent2, c.accent),
            art.center + Offset(cos(t * 0.7f), sin(t * 0.7f)) * r, art.center - Offset(cos(t * 0.7f), sin(t * 0.7f)) * r,
        ),
    )
}

/** The play button: melts from shape to shape while playing, with ripples; a still scalloped circle when paused. */
internal fun DrawScope.wallPlay(c: SceneColors, t: Float, playing: Boolean) {
    val r = size.minDimension / 2f * 0.94f
    if (playing) {
        wallRipples(c.accent, center, r * 0.88f, r * 0.42f, t * 0.45f, 0.5f, 2f * density)
        drawPath(morph(center, r * (1f + 0.02f * sin(t * 4f)), t * 0.4f + 2f, t * 0.3f), c.accent)
    } else {
        drawPath(cookie(center, r, 12, 0f), c.accent)
    }
}

/** Track change: a scalloped shape grows over the cover, then opens from the middle. */
internal fun DrawScope.wallIris(c: SceneColors, p: Float) {
    val full = size.maxDimension * 0.85f
    val turn = p * 2.4f
    if (p < 0.5f) {
        val g = 1f - (1f - p * 2f).pow(2)
        drawPath(cookie(center, full * g, 12, turn), c.accent2)
        drawPath(cookie(center, full * (g * 1.15f - 0.15f).coerceAtLeast(0f), 12, -turn), c.accent)
    } else {
        val hole = ((p - 0.5f) * 2f).pow(2)
        for ((k, color) in listOf(c.accent2, c.accent).withIndex()) {
            val path = cookie(center, full * (hole * (if (k == 0) 1f else 1.25f)).coerceAtMost(1.25f), 12, turn)
            path.addRect(Rect(-size.width, -size.height, size.width * 2f, size.height * 2f))
            path.fillType = PathFillType.EvenOdd
            drawPath(path, color)
        }
    }
}
