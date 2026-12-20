package com.centimusic.player.ui.themes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.sin

/** Ocean: deep teal water, sea-foam, sand, coral and a warm low sun. */
object Oc {
    val Abyss = Color(0xFF04212B)
    val Deep = Color(0xFF073B4C)
    val Card = Color(0xFF0A3240)
    val Raised = Color(0xFF0F4253)
    val Foam = Color(0xFFEAF8F5)
    val Muted = Color(0xFF9CC8C6)
    val Faint = Color(0xFF7FB0B0)
    val Line = Color(0xFF165263)
    val Teal = Color(0xFF2EC4B6)
    val Sand = Color(0xFFF2D6A2)
    val Coral = Color(0xFFFF8A6B)
    val Sun = Color(0xFFFFE3A3)
    val Whale = Color(0xFF3A8FB7)
}

private fun ornd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** The sky down to [horizonY]: a teal dusk with a few stars, a low sun at [sunX] and two gulls. */
fun DrawScope.drawOceanSky(horizonY: Float, sunX: Float, sunR: Float, t: Float, level: Float = 0f) {
    val w = size.width
    drawRect(Brush.verticalGradient(listOf(Color(0xFF06303C), Color(0xFF0E5A66), Color(0xFF5FA8A0), Color(0xFFF2D6A2)), startY = 0f, endY = horizonY), size = Size(w, horizonY))
    for (k in 0 until 18) {
        drawCircle(Color.White, (0.5f + ornd(k, 3)) * density, Offset(w * ornd(k, 1), horizonY * 0.45f * ornd(k, 2)), alpha = 0.5f * (0.5f + 0.5f * sin(t * 2f + k)))
    }
    val sc = Offset(sunX, horizonY - sunR * 0.25f)
    drawCircle(Brush.radialGradient(listOf(Oc.Sun.copy(alpha = 0.55f + 0.2f * level), Color.Transparent), sc, sunR * 2.6f), sunR * 2.6f, sc)
    clipRect(bottom = horizonY) { drawCircle(Oc.Sun, sunR, sc) }
    // Gulls.
    for (k in 0 until 2) {
        val gx = (w * (0.2f + 0.25f * k) + t * w * 0.02f) % w
        val gy = horizonY * (0.3f + 0.12f * k) + sin(t * 1.5f + k) * 4f * density
        val s = w * 0.025f
        val flap = sin(t * 5f + k) * s * 0.3f
        val gull = Path().apply {
            moveTo(gx - s, gy - flap)
            cubicTo(gx - s * 0.5f, gy - s * 0.5f,gx - s * 0.5f, gy - s * 0.5f, gx, gy)
            cubicTo(gx + s * 0.5f, gy - s * 0.5f,gx + s * 0.5f, gy - s * 0.5f, gx + s, gy - flap)
        }
        drawPath(gull, Oc.Abyss, alpha = 0.7f, style = Stroke(1.4f * density, cap = StrokeCap.Round))
    }
}

/**
 * The sea from [horizonY] down: layered waves rolling with [t]; [level] lifts them with the music.
 * [sunX] lays a shimmer of sunlight on the water. [bubbles] rise in the deep part.
 */
fun DrawScope.drawOceanWaves(horizonY: Float, t: Float, level: Float = 0f, sunX: Float? = null, bubbles: Int = 14, layers: Int = 5) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0E6B78), Oc.Deep, Oc.Abyss), startY = horizonY, endY = h), topLeft = Offset(0f, horizonY), size = Size(w, h - horizonY))
    if (sunX != null) {
        for (k in 0 until 9) {
            val y = horizonY + (h - horizonY) * 0.04f * (k + 1) * (k + 1) * 0.3f
            val len = w * (0.04f + 0.02f * k) * (0.7f + 0.3f * sin(t * 3f + k))
            drawLine(Oc.Sun, Offset(sunX - len, y), Offset(sunX + len, y), 1.6f * density, StrokeCap.Round, alpha = 0.55f - 0.05f * k)
        }
    }
    val depth = h - horizonY
    for (layer in 0 until layers) {
        val f = layer / (layers - 1f).coerceAtLeast(1f)
        val base = horizonY + depth * (0.08f + 0.22f * layer)
        val amp = depth * (0.015f + 0.02f * f) * (1f + 1.6f * level)
        val speed = 0.6f + 0.25f * layer
        val freq = 2.2f - 0.25f * layer
        val path = Path().apply {
            moveTo(0f, h)
            var x = 0f
            var first = true
            while (x <= w + 1f) {
                val y = base + sin(x / w * 2f * PI.toFloat() * freq + t * speed + layer * 1.3f) * amp
                if (first) { lineTo(0f, y); first = false } else lineTo(x, y)
                x += w / 48f
            }
            lineTo(w, h)
            close()
        }
        val col = androidx.compose.ui.graphics.lerp(Color(0xFF1A8C94), Oc.Abyss, f)
        drawPath(path, col, alpha = 0.85f)
        // Foam along the crest.
        val crest = Path().apply {
            var x = 0f
            var first = true
            while (x <= w + 1f) {
                val y = base + sin(x / w * 2f * PI.toFloat() * freq + t * speed + layer * 1.3f) * amp
                if (first) { moveTo(0f, y); first = false } else lineTo(x, y)
                x += w / 48f
            }
        }
        drawPath(crest, Oc.Foam, alpha = 0.35f * (1f - f * 0.6f), style = Stroke((1.6f - f) * density, cap = StrokeCap.Round))
    }
    for (k in 0 until bubbles) {
        val life = (ornd(k, 7) + t * (0.08f + 0.06f * ornd(k, 8))) % 1f
        val x = w * ornd(k, 9) + sin(t * 2f + k) * 4f * density
        val y = h - (h - horizonY) * 0.8f * life
        drawCircle(Oc.Foam, (1.5f + 3f * ornd(k, 10)) * density, Offset(x, y), alpha = 0.35f * (1f - life), style = Stroke(1f * density))
    }
}

/**
 * Ocean mascot: a round blue whale bobbing on the swell, flicking its tail, with a spout that
 * puffs up in time.
 */
fun DrawScope.oceanWhaleMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val bob = sin(t * 2f * PI.toFloat() * 0.6f) * h * 0.04f
    val tilt = sin(t * 2f * PI.toFloat() * 0.3f) * 6f
    val c = Offset(w * 0.46f, h * 0.62f + bob)
    // Spout.
    val puff = (0.5f + 0.5f * sin(t * 2f * PI.toFloat() * 0.8f))
    val top = Offset(c.x + w * 0.04f, c.y - h * 0.22f)
    for (k in -2..2) {
        val a = (-90f + k * 22f) * PI.toFloat() / 180f
        val len = h * (0.12f + 0.08f * puff)
        val end = Offset(top.x + kotlin.math.cos(a) * len, top.y + sin(a) * len)
        drawLine(Oc.Foam, top, end, 2f * px, StrokeCap.Round, alpha = 0.8f)
        drawCircle(Oc.Foam, 2f * px, end, alpha = 0.9f)
    }
    rotate(tilt, c) {
        // Tail.
        rotate(sin(t * 2f * PI.toFloat() * 0.9f) * 18f, Offset(c.x - w * 0.28f, c.y)) {
            val tail = Path().apply {
                moveTo(c.x - w * 0.26f, c.y)
                lineTo(c.x - w * 0.44f, c.y - h * 0.16f)
                cubicTo(c.x - w * 0.36f, c.y - h * 0.04f,c.x - w * 0.36f, c.y - h * 0.04f, c.x - w * 0.46f, c.y + h * 0.04f)
                close()
            }
            drawPath(tail, Oc.Whale)
        }
        // Body and belly.
        drawOval(Oc.Whale, Offset(c.x - w * 0.32f, c.y - h * 0.22f), Size(w * 0.68f, h * 0.4f))
        drawArc(Oc.Sand, 10f, 160f, false, Offset(c.x - w * 0.26f, c.y - h * 0.12f), Size(w * 0.56f, h * 0.3f), style = Stroke(h * 0.06f, cap = StrokeCap.Round))
        drawArc(Color.White, 200f, 60f, false, Offset(c.x - w * 0.26f, c.y - h * 0.19f), Size(w * 0.5f, h * 0.3f), alpha = 0.35f, style = Stroke(2f * px, cap = StrokeCap.Round))
        // Eye, blush, smile.
        val eye = Offset(c.x + w * 0.18f, c.y - h * 0.05f)
        drawCircle(Oc.Abyss, w * 0.035f, eye)
        drawCircle(Color.White, w * 0.012f, Offset(eye.x + w * 0.01f, eye.y - w * 0.012f))
        drawCircle(Oc.Coral, w * 0.035f, Offset(eye.x + w * 0.02f, eye.y + h * 0.07f), alpha = 0.6f)
        drawArc(Oc.Abyss, 20f, 120f, false, Offset(c.x + w * 0.12f, c.y + h * 0.0f), Size(w * 0.14f, h * 0.08f), style = Stroke(1.6f * px, cap = StrokeCap.Round))
        // Flipper.
        drawOval(Color(0xFF2C7AA0), Offset(c.x - w * 0.02f, c.y + h * 0.06f), Size(w * 0.16f, h * 0.08f))
    }
    // A wave line under it.
    val wave = Path().apply {
        moveTo(0f, h * 0.84f)
        var x = 0f
        while (x <= w) { lineTo(x, h * 0.84f + sin(x / w * 4f * PI.toFloat() + t * 3f) * h * 0.02f); x += w / 20f }
    }
    drawPath(wave, Oc.Teal, style = Stroke(2.2f * px, cap = StrokeCap.Round))
}
