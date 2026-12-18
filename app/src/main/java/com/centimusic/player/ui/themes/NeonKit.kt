package com.centimusic.player.ui.themes

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Neon: synthwave nights. Deep violet-black, hot magenta, electric cyan and a sunset gold. */
object Nn {
    val Night = Color(0xFF07040F)
    val Dusk = Color(0xFF1A0B33)
    val Card = Color(0xFF120A22)
    val Raised = Color(0xFF1D1033)
    val White = Color(0xFFFFFFFF)
    val Muted = Color(0xFFB8AAD8)
    val Faint = Color(0xFF8E80B4)
    val Line = Color(0xFF2C1C4A)
    val Magenta = Color(0xFFFF2BD6)
    val Cyan = Color(0xFF21E6FF)
    val Violet = Color(0xFF8A5CFF)
    val Gold = Color(0xFFFFC94A)
    val glow = listOf(Magenta, Violet, Cyan)
}

/** A glowing outline in [color] around [shape]: three strokes, wide and faint to thin and bright. */
fun Modifier.neonBorder(shape: Shape, color: Color = Nn.Magenta, width: Dp = 1.5.dp, strength: Float = 1f): Modifier = this.drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val w = width.toPx()
    drawOutline(outline, color, alpha = 0.10f * strength, style = Stroke(w * 6f))
    drawOutline(outline, color, alpha = 0.25f * strength, style = Stroke(w * 2.8f))
    drawOutline(outline, color, alpha = strength.coerceIn(0f, 1f), style = Stroke(w))
}

/** A line drawn three times so it reads as glowing neon tube. */
fun DrawScope.neonLine(color: Color, a: Offset, b: Offset, width: Float, alpha: Float = 1f) {
    drawLine(color, a, b, width * 5f, StrokeCap.Round, alpha = alpha * 0.10f)
    drawLine(color, a, b, width * 2.4f, StrokeCap.Round, alpha = alpha * 0.25f)
    drawLine(color, a, b, width, StrokeCap.Round, alpha = alpha)
}

fun DrawScope.neonPath(color: Color, path: Path, width: Float, alpha: Float = 1f) {
    drawPath(path, color, alpha = alpha * 0.10f, style = Stroke(width * 5f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(path, color, alpha = alpha * 0.25f, style = Stroke(width * 2.4f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(path, color, alpha = alpha, style = Stroke(width, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

private fun nrnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/**
 * The synthwave scene: violet sky with twinkling stars, a striped sunset sun sitting on the
 * horizon at [horizonY], glowing cyan mountains and a magenta grid floor that scrolls towards
 * the viewer with [t]. [level] swells the sun's glow.
 */
fun DrawScope.drawNeonScene(sunX: Float, horizonY: Float, sunR: Float, t: Float, level: Float = 0f, stars: Int = 40, grid: Boolean = true, sun: Boolean = true) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Nn.Night, Nn.Dusk, Color(0xFF3A0F4F)), startY = 0f, endY = horizonY))
    // Stars.
    for (k in 0 until stars) {
        val x = nrnd(k, 1) * w
        val y = nrnd(k, 2) * horizonY * 0.9f
        val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * (1.2f + nrnd(k, 3) * 2f) + k))
        drawCircle(if (k % 5 == 0) Nn.Cyan else Color.White, (0.6f + nrnd(k, 4) * 1.1f) * density, Offset(x, y), alpha = 0.7f * tw)
    }
    if (sun) drawNeonSun(sunX, horizonY, sunR, level)
    if (grid) drawNeonGrid(sunX, horizonY, t)
}

/** The striped sunset sun and the cyan-rimmed mountain ridge on the horizon. */
private fun DrawScope.drawNeonSun(sunX: Float, horizonY: Float, sunR: Float, level: Float) {
    val w = size.width
    val h = size.height
    // Sun: glow, then a gold-to-magenta disc whose lower half is cut by widening stripes.
    val sc = Offset(sunX, horizonY - sunR * 0.35f)
    drawCircle(Brush.radialGradient(listOf(Nn.Magenta.copy(alpha = 0.35f + 0.25f * level), Color.Transparent), sc, sunR * 2.1f), sunR * 2.1f, sc)
    clipRect(bottom = horizonY) {
        drawCircle(Brush.verticalGradient(listOf(Nn.Gold, Color(0xFFFF6A5C), Nn.Magenta), startY = sc.y - sunR, endY = sc.y + sunR), sunR, sc)
        for (k in 0 until 6) {
            val y = sc.y + sunR * (0.05f + 0.16f * k)
            val th = sunR * (0.025f + 0.022f * k)
            drawRect(Color(0xFF2A0D45), topLeft = Offset(sc.x - sunR, y), size = Size(sunR * 2f, th))
        }
    }
    // Mountains: a dark ridge with a cyan rim.
    val ridge = Path().apply {
        moveTo(0f, horizonY)
        val peaks = listOf(0f to 0f, 0.08f to 0.07f, 0.16f to 0.03f, 0.27f to 0.12f, 0.36f to 0.05f, 0.45f to 0.02f, 0.62f to 0.0f, 0.7f to 0.06f, 0.8f to 0.13f, 0.9f to 0.05f, 1f to 0.09f)
        for ((px, py) in peaks) lineTo(px * w, horizonY - py * h)
        lineTo(w, horizonY)
    }
    drawPath(ridge, Color(0xFF0E0722))
    neonPath(Nn.Cyan, Path().apply {
        val peaks = listOf(0f to 0f, 0.08f to 0.07f, 0.16f to 0.03f, 0.27f to 0.12f, 0.36f to 0.05f, 0.45f to 0.02f, 0.62f to 0.0f, 0.7f to 0.06f, 0.8f to 0.13f, 0.9f to 0.05f, 1f to 0.09f)
        for ((i, p) in peaks.withIndex()) if (i == 0) moveTo(p.first * w, horizonY - p.second * h) else lineTo(p.first * w, horizonY - p.second * h)
    }, 1.2f * density, 0.7f)
}

/** The magenta grid floor below [horizonY], scrolling towards the viewer with [t]. */
private fun DrawScope.drawNeonGrid(sunX: Float, horizonY: Float, t: Float) {
    val w = size.width
    val h = size.height
    // Grid floor.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF14082A), Nn.Night), startY = horizonY, endY = h), topLeft = Offset(0f, horizonY), size = Size(w, h - horizonY))
    val depth = h - horizonY
    val lines = 9
    for (k in 0 until lines) {
        val z = ((k.toFloat() / lines + t * 0.18f) % 1f)
        val y = horizonY + depth * z * z
        drawLine(Nn.Magenta, Offset(0f, y), Offset(w, y), (0.6f + 1.4f * z) * density, alpha = 0.15f + 0.6f * z)
    }
    val cols = 14
    for (i in -cols..cols) {
        val top = Offset(sunX + i * w * 0.025f, horizonY)
        val bottom = Offset(sunX + i * w * 0.16f, h + depth * 0.2f)
        drawLine(Nn.Magenta, top, bottom, 1f * density, alpha = 0.45f)
    }
    neonLine(Nn.Magenta, Offset(0f, horizonY), Offset(w, horizonY), 1.4f * density, 0.9f)
}

/**
 * Neon mascot: a cassette tape outlined in glowing magenta, its reels spinning, bouncing to the
 * beat while cyan sparks fly off it.
 */
fun DrawScope.neonCassetteMascot(t: Float) {
    val w = size.width
    val h = size.height
    val bounce = abs(sin(t * 2f * PI.toFloat() * 0.9f)) * h * 0.07f
    val tilt = sin(t * 2f * PI.toFloat() * 0.45f) * 8f
    rotate(tilt, Offset(w / 2f, h * 0.6f)) {
        val bw = w * 0.86f
        val bh = h * 0.56f
        val left = (w - bw) / 2f
        val top = h * 0.3f - bounce
        val px = density
        // Body.
        drawRoundRect(Nn.Card, Offset(left, top), Size(bw, bh), CornerRadius(bw * 0.09f))
        val body = Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(left, top, left + bw, top + bh, CornerRadius(bw * 0.09f)))
        }
        neonPath(Nn.Magenta, body, 1.6f * px)
        // Label strip.
        drawRoundRect(Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Violet, Nn.Cyan)), Offset(left + bw * 0.1f, top + bh * 0.1f), Size(bw * 0.8f, bh * 0.16f), CornerRadius(bh * 0.05f), alpha = 0.9f)
        // Window with two spinning reels.
        val win = Offset(left + bw * 0.2f, top + bh * 0.36f)
        drawRoundRect(Color(0xFF05020B), win, Size(bw * 0.6f, bh * 0.34f), CornerRadius(bh * 0.17f))
        val r = bh * 0.13f
        for (k in 0 until 2) {
            val c = Offset(left + bw * (0.33f + 0.34f * k), top + bh * 0.53f)
            drawCircle(Nn.Cyan, r, c, style = Stroke(1.4f * px))
            drawCircle(Nn.Cyan, r * 1.6f, c, alpha = 0.18f)
            rotate(t * 240f, c) {
                for (s in 0 until 3) {
                    val a = s * 2f * PI.toFloat() / 3f
                    drawLine(Nn.Cyan, c, Offset(c.x + cos(a) * r * 0.85f, c.y + sin(a) * r * 0.85f), 1.4f * px, StrokeCap.Round)
                }
            }
        }
        // Tape between the reels.
        drawLine(Nn.Faint, Offset(left + bw * 0.33f, top + bh * 0.53f + r), Offset(left + bw * 0.67f, top + bh * 0.53f + r), 1f * px)
        // Bottom trapezoid with screw holes.
        val trap = Path().apply {
            moveTo(left + bw * 0.22f, top + bh)
            lineTo(left + bw * 0.28f, top + bh * 0.8f)
            lineTo(left + bw * 0.72f, top + bh * 0.8f)
            lineTo(left + bw * 0.78f, top + bh)
        }
        neonPath(Nn.Magenta, trap, 1.1f * px, 0.8f)
    }
    // Sparks.
    for (k in 0 until 4) {
        val life = (t * 0.7f + k / 4f) % 1f
        val a = -PI.toFloat() / 2f + (k - 1.5f) * 0.55f
        val d = w * (0.3f + 0.25f * life)
        val p = Offset(w / 2f + cos(a) * d, h * 0.42f + sin(a) * d * 0.7f)
        val col = if (k % 2 == 0) Nn.Cyan else Nn.Gold
        drawCircle(col, (1.6f - life) * density * 1.2f, p, alpha = (1f - life).coerceIn(0f, 1f))
    }
}
