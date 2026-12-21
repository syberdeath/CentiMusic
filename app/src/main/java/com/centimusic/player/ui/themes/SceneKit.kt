package com.centimusic.player.ui.themes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Small drawing pieces the scene themes and their visualizers share: pixel sprites, stars,
 * hearts, snowflakes, leaves, bolts, paint splats, guitar picks and notes. All original shapes.
 */

internal const val TAU_F = (2.0 * PI).toFloat()

/** A steady pseudo-random 0..1 for item [k] (so scenery doesn't jump between frames). */
fun srnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** Draws a pixel sprite: each '#' in [rows] is a [px] square from [origin]; other letters pick [palette] colours. */
fun DrawScope.pixels(rows: List<String>, origin: Offset, px: Float, color: Color, palette: Map<Char, Color> = emptyMap(), alpha: Float = 1f) {
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val col = when (ch) {
                '#' -> color
                '.', ' ' -> null
                else -> palette[ch]
            }
            if (col != null) drawRect(col, Offset(origin.x + x * px, origin.y + y * px), Size(px + 0.5f, px + 0.5f), alpha = alpha)
        }
    }
}

/** A [points]-pointed star. */
fun starPath(c: Offset, outer: Float, inner: Float, points: Int = 5, rotDeg: Float = -90f): Path = Path().apply {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = (rotDeg + i * 180f / points) * PI.toFloat() / 180f
        val p = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

/** A heart of half-width [r] centred on [c]. */
fun heartPath(c: Offset, r: Float): Path = Path().apply {
    moveTo(c.x, c.y + r * 0.9f)
    cubicTo(c.x - r * 1.3f, c.y + r * 0.1f, c.x - r * 0.9f, c.y - r * 1.1f, c.x, c.y - r * 0.4f)
    cubicTo(c.x + r * 0.9f, c.y - r * 1.1f, c.x + r * 1.3f, c.y + r * 0.1f, c.x, c.y + r * 0.9f)
    close()
}

/** A six-armed snowflake. */
fun DrawScope.snowflake(c: Offset, r: Float, color: Color, alpha: Float = 1f, rotDeg: Float = 0f) {
    val w = (r * 0.14f).coerceAtLeast(0.8f * density)
    rotate(rotDeg, c) {
        for (k in 0 until 6) {
            val a = k * 60f * PI.toFloat() / 180f
            val tip = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
            drawLine(color, c, tip, w, StrokeCap.Round, alpha = alpha)
            val m = Offset(c.x + cos(a) * r * 0.55f, c.y + sin(a) * r * 0.55f)
            for (s in listOf(-1f, 1f)) {
                val b = a + s * 0.7f
                drawLine(color, m, Offset(m.x + cos(b) * r * 0.32f, m.y + sin(b) * r * 0.32f), w, StrokeCap.Round, alpha = alpha)
            }
        }
    }
}

/** A leaf pointing along [angleDeg]. */
fun DrawScope.leaf(c: Offset, len: Float, color: Color, angleDeg: Float, alpha: Float = 1f) {
    rotate(angleDeg, c) {
        val p = Path().apply {
            moveTo(c.x - len / 2f, c.y)
            cubicTo(c.x - len * 0.2f, c.y - len * 0.42f, c.x + len * 0.25f, c.y - len * 0.3f, c.x + len / 2f, c.y)
            cubicTo(c.x + len * 0.25f, c.y + len * 0.3f, c.x - len * 0.2f, c.y + len * 0.42f, c.x - len / 2f, c.y)
            close()
        }
        drawPath(p, color, alpha = alpha)
        drawLine(Color.Black, Offset(c.x - len * 0.4f, c.y), Offset(c.x + len * 0.4f, c.y), len * 0.05f, alpha = alpha * 0.25f)
    }
}

/** A lightning bolt from [a] to [b] with [kinks] zig-zags; [seed] keeps its shape steady. */
fun boltPath(a: Offset, b: Offset, kinks: Int, jitter: Float, seed: Int): Path = Path().apply {
    moveTo(a.x, a.y)
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    for (i in 1 until kinks) {
        val f = i.toFloat() / kinks
        val off = (srnd(seed, i) * 2f - 1f) * jitter
        lineTo(a.x + dx * f + nx * off, a.y + dy * f + ny * off)
    }
    lineTo(b.x, b.y)
}

/** A paint splat: a blob with a few droplets round it. */
fun DrawScope.splat(c: Offset, r: Float, color: Color, seed: Int, alpha: Float = 1f) {
    val p = Path()
    val n = 14
    for (i in 0..n) {
        val a = i * TAU_F / n
        val rr = r * (0.75f + 0.45f * srnd(seed, i))
        val pt = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
        if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
    }
    p.close()
    drawPath(p, color, alpha = alpha)
    for (k in 0 until 4) {
        val a = srnd(seed, 30 + k) * TAU_F
        val d = r * (1.3f + 0.5f * srnd(seed, 40 + k))
        drawCircle(color, r * (0.1f + 0.12f * srnd(seed, 50 + k)), Offset(c.x + cos(a) * d, c.y + sin(a) * d), alpha = alpha)
    }
}

/** A guitar pick pointing down. */
fun pickPath(c: Offset, r: Float): Path = Path().apply {
    moveTo(c.x, c.y + r * 1.1f)
    cubicTo(c.x - r * 0.5f, c.y + r * 0.5f, c.x - r * 1.15f, c.y - r * 0.2f, c.x - r * 0.95f, c.y - r * 0.7f)
    cubicTo(c.x - r * 0.6f, c.y - r * 1.15f, c.x + r * 0.6f, c.y - r * 1.15f, c.x + r * 0.95f, c.y - r * 0.7f)
    cubicTo(c.x + r * 1.15f, c.y - r * 0.2f, c.x + r * 0.5f, c.y + r * 0.5f, c.x, c.y + r * 1.1f)
    close()
}

/** An eighth note. */
fun DrawScope.noteMark(c: Offset, s: Float, color: Color, alpha: Float = 1f) {
    rotate(-20f, c) { drawOval(color, Offset(c.x - s * 0.5f, c.y - s * 0.34f), Size(s, s * 0.68f), alpha = alpha) }
    drawLine(color, Offset(c.x + s * 0.42f, c.y), Offset(c.x + s * 0.42f, c.y - s * 1.9f), s * 0.16f, alpha = alpha)
    drawLine(color, Offset(c.x + s * 0.42f, c.y - s * 1.9f), Offset(c.x + s * 0.95f, c.y - s * 1.35f), s * 0.16f, StrokeCap.Round, alpha = alpha)
}

/** A four-point twinkle. */
fun DrawScope.twinkle(c: Offset, r: Float, color: Color, alpha: Float = 1f) {
    drawPath(starPath(c, r, r * 0.28f, 4, -90f), color, alpha = alpha)
}

/** A rounded cloud along a baseline at [c], [w] wide. */
fun cloudPath(c: Offset, w: Float): Path = Path().apply {
    val h = w * 0.32f
    moveTo(c.x - w / 2f, c.y)
    cubicTo(c.x - w * 0.56f, c.y - h * 0.9f, c.x - w * 0.24f, c.y - h * 1.1f, c.x - w * 0.16f, c.y - h * 0.8f)
    cubicTo(c.x - w * 0.1f, c.y - h * 1.6f, c.x + w * 0.2f, c.y - h * 1.6f, c.x + w * 0.22f, c.y - h * 0.9f)
    cubicTo(c.x + w * 0.4f, c.y - h * 1.2f, c.x + w * 0.6f, c.y - h * 0.6f, c.x + w / 2f, c.y)
    close()
}

/** A wavy horizon: hills from [y] with [amp] swing, filled down to the bottom. */
fun hillPath(width: Float, bottom: Float, y: Float, amp: Float, freq: Float, phase: Float): Path = Path().apply {
    moveTo(0f, bottom)
    var x = 0f
    while (x <= width + 8f) {
        lineTo(x, y + sin(x / width * freq * TAU_F + phase) * amp + sin(x / width * freq * 2.7f * TAU_F + phase * 1.3f) * amp * 0.35f)
        x += 8f
    }
    lineTo(width, bottom)
    close()
}

/** A rounded ring of bulbs along a rectangle's edge that chase with [t]. */
fun DrawScope.bulbChase(left: Float, top: Float, right: Float, bottom: Float, step: Float, r: Float, on: Color, off: Color, t: Float) {
    var i = 0
    fun bulb(x: Float, y: Float) {
        val lit = ((i + (t * 6f).toInt()) % 3) == 0
        drawCircle(if (lit) on else off, r, Offset(x, y), alpha = if (lit) 1f else 0.55f)
        if (lit) drawCircle(on, r * 2.2f, Offset(x, y), alpha = 0.18f)
        i++
    }
    var x = left
    while (x <= right) { bulb(x, top); x += step }
    var y = top + step
    while (y <= bottom) { bulb(right, y); y += step }
    x = right - step
    while (x >= left) { bulb(x, bottom); x -= step }
    y = bottom - step
    while (y > top) { bulb(left, y); y -= step }
}

/** Plain stroke helper. */
fun stroke(w: Float, round: Boolean = true) = Stroke(w, cap = if (round) StrokeCap.Round else StrokeCap.Butt)
