package com.centi.kit.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.Scene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * The animated surround of a person's picture on the call screen and a contact's page. Every theme
 * has its own, in the spirit of its Now Playing in CentiMusic. The picture covers the middle up to
 * 0.62 of the radius; the art lives between there and the edge.
 */

/** Draws the theme's surround at time [t] (seconds); [energy] is 1 while ringing and 0 on a calm call. */
fun DrawScope.themeOrbit(colors: NmColors, t: Float, energy: Float) {
    val o = Orbit(this, colors, t, energy.coerceIn(0f, 1f))
    when (colors.scene) {
        Scene.SUITE -> o.jarvis()
        Scene.EMO -> o.emo()
        Scene.ZEN -> o.zen()
        Scene.REGGAE -> o.reggae()
        Scene.NOTHING -> if (colors.isDark) o.nothingDark() else o.nothingLight()
        Scene.NEON -> o.neon()
        Scene.CAFE -> o.cafe()
        Scene.GALAXY -> o.galaxy()
        Scene.JAZZ -> o.jazz()
        Scene.OCEAN -> o.ocean()
        Scene.ARCADE -> o.arcade()
        Scene.SYNTH -> o.synth()
        Scene.FOREST -> o.forest()
        Scene.WINTER -> o.winter()
        Scene.CASSETTE -> o.cassette()
        Scene.ROCK -> o.rock()
        Scene.GRAFFITI -> o.graffiti()
        Scene.KAWAII -> o.kawaii()
        Scene.WESTERN -> o.western()
        Scene.CLASSICAL -> o.classical()
    }
}

private class Orbit(private val d: DrawScope, private val colors: NmColors, private val t: Float, private val energy: Float) {
    private val c = Offset(d.size.width / 2f, d.size.height / 2f)
    private val u = d.size.minDimension / 2f
    private val beat = 0.5f + 0.5f * sin(t * 4f)

    /** The point at [r] radii from the middle, [deg] clockwise from the top. */
    private fun at(r: Float, deg: Float): Offset {
        val a = (deg - 90f) * PI.toFloat() / 180f
        return Offset(c.x + cos(a) * r * u, c.y + sin(a) * r * u)
    }

    /** A made-up sound level for bar [k], 0..1: lively while ringing, low on a calm call. */
    private fun level(k: Int): Float {
        val wave = 0.5f + 0.3f * sin(t * 5.2f + k * 1.7f) + 0.2f * sin(t * 3.1f + k * 0.73f + 1f)
        return (wave * (0.4f + 0.6f * energy)).coerceIn(0.06f, 1f)
    }

    private fun ring(r: Float, w: Float, color: Color, alpha: Float = 1f) = d.drawCircle(color, r * u, c, alpha, Stroke(w * u))
    private fun dot(p: Offset, r: Float, color: Color, alpha: Float = 1f) = d.drawCircle(color, r * u, p, alpha.coerceIn(0f, 1f))
    private fun ray(r0: Float, r1: Float, deg: Float, w: Float, color: Color, alpha: Float = 1f, cap: StrokeCap = StrokeCap.Round) =
        d.drawLine(color, at(r0, deg), at(r1, deg), w * u, cap, alpha = alpha.coerceIn(0f, 1f))

    private fun arc(r: Float, start: Float, sweep: Float, w: Float, color: Color, alpha: Float = 1f, cap: StrokeCap = StrokeCap.Round) = d.drawArc(
        color, start - 90f, sweep, false, Offset(c.x - r * u, c.y - r * u), Size(2 * r * u, 2 * r * u), alpha.coerceIn(0f, 1f), Stroke(w * u, cap = cap),
    )

    private fun glow(color: Color, alpha: Float, r: Float = 1f) =
        d.drawCircle(Brush.radialGradient(0.55f to color.copy(alpha = alpha), 1f to color.copy(alpha = 0f), center = c, radius = r * u), r * u, c)

    private fun closed(points: List<Offset>) = Path().apply {
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        close()
    }

    private fun heart(p: Offset, s: Float, color: Color, alpha: Float = 1f) {
        val h = s * u
        d.drawPath(
            Path().apply {
                moveTo(p.x, p.y + h * 0.9f)
                cubicTo(p.x - h * 1.5f, p.y - h * 0.1f, p.x - h * 0.7f, p.y - h * 1.1f, p.x, p.y - h * 0.35f)
                cubicTo(p.x + h * 0.7f, p.y - h * 1.1f, p.x + h * 1.5f, p.y - h * 0.1f, p.x, p.y + h * 0.9f)
                close()
            },
            color, alpha,
        )
    }

    /** The CentiSuite rings: a turning segmented arc, ticks and a marker. */
    fun jarvis() {
        val ink = colors.hud
        glow(ink, 0.10f + 0.12f * beat * energy)
        for (k in 0 until 60) ray(0.92f, if (k % 5 == 0) 0.98f else 0.945f, k * 6f, 0.008f, ink, if (k % 5 == 0) 0.8f else 0.35f)
        for (k in 0 until 3) arc(0.84f, t * 40f + k * 120f, 70f, 0.03f, ink, 0.55f + 0.4f * beat * energy, StrokeCap.Butt)
        for (k in 0 until 2) arc(0.74f, -t * 60f + k * 180f, 110f, 0.012f, ink, 0.7f)
        ring(0.67f, 0.008f, ink, 0.45f)
        dot(at(0.74f, t * 90f), 0.025f, colors.gold)
    }

    /** A blood-red halo with a jagged spectrum, and petals drifting down. */
    fun emo() {
        val red = Color(0xFFFF1744)
        glow(Color(0xFF8B0000), 0.45f + 0.25f * beat * energy)
        for (k in 0 until 90) {
            val len = 0.03f + 0.20f * level(k) * (if (k % 3 == 0) 1f else 0.55f)
            ray(0.70f, 0.70f + len, k * 4f, 0.010f, red, 0.35f + 0.6f * level(k + 7), StrokeCap.Butt)
        }
        ring(0.665f, 0.05f, red, 0.25f)
        ring(0.665f, 0.018f, red)
        for (k in 0 until 7) {
            val life = (t * 0.13f + k * 0.147f) % 1f
            val p = Offset(c.x + u * (sin(k * 2.4f) * 0.85f + 0.08f * sin(t + k)), c.y + u * (-1f + 2f * life))
            d.rotate(t * 50f + k * 60f, p) {
                drawOval(Color(0xFFB0102F), Offset(p.x - u * 0.035f, p.y - u * 0.018f), Size(u * 0.07f, u * 0.036f), alpha = sin(life * PI.toFloat()))
            }
        }
    }

    /** One ink brush stroke round the picture, with cherry blossoms resting on it. */
    fun zen() {
        val turn = t * 9f
        for (k in 0 until 84) {
            val f = k / 83f
            arc(0.76f + 0.012f * sin(f * 9f), turn + f * 318f, 5.5f, 0.012f + 0.055f * sin(f * PI.toFloat() * 0.92f + 0.12f), colors.textPrimary, 0.18f + 0.62f * (1f - f), StrokeCap.Butt)
        }
        val pink = Color(0xFFF3A6B5)
        for (k in 0 until 6) {
            val p = at(0.88f + 0.03f * sin(t * 1.3f + k), k * 60f - t * 6f + 14f * sin(k * 2f))
            val s = u * (0.036f + 0.012f * (k % 3)) * (1f + 0.15f * beat * energy)
            for (q in 0 until 5) {
                val a = q * 72f * PI.toFloat() / 180f + t * 0.5f + k
                d.drawCircle(pink, s * 0.62f, Offset(p.x + cos(a) * s, p.y + sin(a) * s), 0.9f)
            }
            d.drawCircle(Color(0xFFD9536F), s * 0.32f, p)
        }
    }

    /** Red, gold and green bars dancing round a gold ring. */
    fun reggae() {
        val red = Color(0xFFFF3030); val gold = Color(0xFFFFD600); val green = Color(0xFF00C853)
        glow(gold, 0.10f + 0.14f * beat * energy)
        for (k in 0 until 54) {
            val top = 0.72f + 0.26f * level(k)
            val deg = k * 360f / 54f + t * 6f
            ray(0.72f, minOf(top, 0.79f), deg, 0.026f, green)
            if (top > 0.81f) ray(0.81f, minOf(top, 0.88f), deg, 0.026f, gold)
            if (top > 0.90f) ray(0.90f, top, deg, 0.026f, red)
        }
        for (k in 0 until 3) arc(0.665f, -t * 30f + k * 120f, 112f, 0.022f, listOf(red, gold, green)[k])
    }

    /** Light strips that chase each other, one of them red. */
    fun nothingDark() {
        val lens = listOf(70f, 42f, 96f, 30f, 58f)
        val chase = (t * 2.4f) % 5f
        var from = 0f
        lens.forEachIndexed { k, len ->
            val behind = ((chase - k) % 5f + 5f) % 5f
            val lit = if (behind < 1.6f) 1f - behind / 1.6f else 0f
            arc(0.84f, from, len, 0.05f, if (k == 3) colors.accent else colors.textPrimary, 0.22f + 0.78f * maxOf(lit * energy, 0.35f * (1f - energy)))
            from += len + 12.8f
        }
        for (k in 0 until 72) dot(at(0.70f, k * 5f), 0.007f, colors.textPrimary, 0.25f + 0.6f * level(k) * energy)
    }

    /** A watch face: fine ticks that breathe and a red second hand. */
    fun nothingLight() {
        for (k in 0 until 72) {
            val major = k % 6 == 0
            ray(0.72f, 0.77f + (if (major) 0.09f else 0.02f) + 0.10f * level(k) * energy, k * 5f, if (major) 0.014f else 0.008f, colors.textPrimary, if (major) 0.9f else 0.45f, StrokeCap.Butt)
        }
        val hand = t * 60f
        ray(0.65f, 0.95f, hand, 0.018f, colors.accent)
        dot(at(0.95f, hand), 0.028f, colors.accent)
    }

    /** Two humming neon tubes, pink against blue, with gradient bars between them. */
    fun neon() {
        val pink = Color(0xFFFF2BD6); val blue = Color(0xFF21E6FF)
        fun tube(r: Float, start: Float, sweep: Float, color: Color) {
            arc(r, start, sweep, 0.075f, color, 0.16f + 0.10f * beat * energy)
            arc(r, start, sweep, 0.026f, color)
            arc(r, start, sweep, 0.008f, Color.White, 0.85f)
        }
        for (k in 0 until 64) ray(0.75f, 0.76f + 0.13f * level(k), k * 5.625f, 0.013f, lerp(pink, blue, 0.5f + 0.5f * sin(k * 0.196f)), 0.85f)
        tube(0.67f, t * 34f, 300f, pink)
        tube(0.94f, -t * 26f, 130f, blue)
        tube(0.94f, 180f - t * 26f, 130f, blue)
    }

    /** A saucer with coffee beans circling it, and steam. */
    fun cafe() {
        val coffee = Color(0xFF6F4327); val cream = Color(0xFFFFF7EA); val caramel = Color(0xFFC07A3E)
        d.drawCircle(cream, 0.92f * u, c)
        ring(0.92f, 0.014f, caramel, 0.7f)
        ring(0.70f, 0.035f, coffee)
        arc(0.70f, t * 40f, 80f, 0.035f, caramel)
        for (k in 0 until 9) {
            val deg = k * 40f + t * 14f
            val p = at(0.81f, deg)
            val s = u * 0.052f * (1f + 0.18f * level(k) * energy)
            d.rotate(deg + 35f, p) {
                drawOval(coffee, Offset(p.x - s * 0.72f, p.y - s), Size(s * 1.44f, s * 2f))
                drawLine(cream, Offset(p.x + s * 0.12f, p.y - s * 0.75f), Offset(p.x - s * 0.12f, p.y + s * 0.75f), s * 0.2f, StrokeCap.Round, alpha = 0.7f)
            }
        }
        for (k in -1..1) {
            val steam = Path()
            for (i in 0..14) {
                val f = i / 14f
                val x = c.x + u * (k * 0.17f + 0.035f * sin(f * 7f - t * 3f + k))
                val y = c.y - u * (0.72f + 0.27f * f)
                if (i == 0) steam.moveTo(x, y) else steam.lineTo(x, y)
            }
            d.drawPath(steam, caramel, 0.35f + 0.4f * beat, Stroke(u * 0.022f, cap = StrokeCap.Round))
        }
    }

    /** Planets on tilted orbits among twinkling stars. */
    fun galaxy() {
        val hues = listOf(Color(0xFFB65CFF), Color(0xFF5CC8FF), Color(0xFFFF7AC8))
        glow(hues[0], 0.28f + 0.14f * beat * energy)
        for (k in 0 until 34) dot(at(0.68f + 0.31f * ((k * 0.618f) % 1f), k * 137.5f), 0.005f + 0.005f * (k % 3), Color.White, 0.25f + 0.7f * abs(sin(t * 1.6f + k)))
        hues.forEachIndexed { k, hue ->
            val tilt = k * 60f - 24f + t * 4f
            val rx = 0.95f * u; val ry = (0.70f + 0.05f * k) * u
            d.rotate(tilt, c) {
                drawOval(hue, Offset(c.x - rx, c.y - ry), Size(2 * rx, 2 * ry), alpha = 0.5f, style = Stroke(u * 0.010f))
                val a = t * (1.5f - 0.3f * k) + k * 2f
                val p = Offset(c.x + cos(a) * rx, c.y + sin(a) * ry)
                drawCircle(hue, u * 0.10f, p, 0.25f)
                drawCircle(hue, u * (0.055f - 0.008f * k), p)
                if (k == 0) drawOval(Color.White, Offset(p.x - u * 0.09f, p.y - u * 0.02f), Size(u * 0.18f, u * 0.04f), alpha = 0.8f, style = Stroke(u * 0.009f))
            }
        }
    }

    /** A turning record with gold sunbursts and a tone arm. */
    fun jazz() {
        val gold = Color(0xFFD4AF37)
        for (k in 0 until 32) ray(0.91f, 0.925f + 0.065f * level(k), k * 11.25f, 0.012f, gold, if (k % 2 == 0) 0.95f else 0.5f, StrokeCap.Butt)
        d.drawCircle(Color(0xFF0B0A09), 0.89f * u, c)
        for (k in 0 until 6) ring(0.69f + k * 0.033f, 0.004f, gold, 0.28f)
        for (k in 0 until 2) {
            arc(0.775f, t * 70f + k * 180f, 34f, 0.17f, Color.White, 0.07f, StrokeCap.Butt)
            arc(0.775f, t * 70f + 10f + k * 180f, 14f, 0.17f, Color.White, 0.09f, StrokeCap.Butt)
        }
        ring(0.89f, 0.012f, gold)
        ring(0.645f, 0.02f, gold)
        val pivot = at(0.98f, 42f)
        val head = at(0.76f, 66f + 2f * sin(t * 2f))
        d.drawLine(gold, pivot, head, u * 0.022f, StrokeCap.Round)
        dot(pivot, 0.05f, gold); dot(pivot, 0.022f, Color(0xFF0B0A09)); dot(head, 0.032f, gold)
    }

    /** A brass porthole in rolling waves, with bubbles rising. */
    fun ocean() {
        val teal = Color(0xFF36D6C3); val sand = Color(0xFFF2D6A2)
        for (k in 0 until 3) {
            val points = (0 until 90).map { i ->
                val a = i * 4f
                at(0.82f + 0.055f * k + (0.018f + 0.022f * energy) * sin(a * PI.toFloat() / 180f * (5 + k) + t * (2.2f - k * 0.5f)), a)
            }
            d.drawPath(closed(points), if (k == 1) Color.White else teal, 0.85f - 0.22f * k, Stroke(u * 0.016f, join = StrokeJoin.Round))
        }
        ring(0.69f, 0.10f, sand)
        ring(0.64f, 0.012f, Color(0xFF9C7A45)); ring(0.74f, 0.010f, Color(0xFF9C7A45))
        for (k in 0 until 10) dot(at(0.69f, k * 36f), 0.018f, Color(0xFF9C7A45))
        for (k in 0 until 8) {
            val life = (t * 0.22f + k * 0.13f) % 1f
            val side = if (k % 2 == 0) -1f else 1f
            val p = Offset(c.x + side * u * (0.82f + 0.10f * sin(k * 1.9f) + 0.02f * sin(t * 3f + k)), c.y + u * (0.55f - 1.1f * life))
            d.drawCircle(Color.White, u * (0.014f + 0.007f * (k % 3)), p, sin(life * PI.toFloat()) * 0.8f, Stroke(u * 0.008f))
        }
    }

    /** A cabinet marquee: lamps running round a square and pixel bars. */
    fun arcade() {
        val green = Color(0xFF3DFF8B); val yellow = Color(0xFFFFD23F); val pink = Color(0xFFFF3D8B)
        val px = u * 0.042f
        fun pixel(x: Float, y: Float, color: Color, alpha: Float = 1f) = d.drawRect(color, Offset(c.x + x * u - px / 2, c.y + y * u - px / 2), Size(px, px), alpha)
        val half = 0.685f
        val step = (t * 7f).toInt()
        for (k in 0 until 48) {
            val side = k / 12
            val f = -half + (k % 12) * (2 * half / 12f)
            val (x, y) = when (side) { 0 -> f to -half; 1 -> half to f; 2 -> -f to half; else -> -half to -f }
            val on = (k + 48 - step % 48) % 4 == 0
            pixel(x, y, if (on) yellow else pink, if (on) 1f else 0.45f)
        }
        for (side in 0 until 4) for (k in 0 until 9) {
            val lit = 1 + (level(k + side * 9) * 4f).toInt()
            for (row in 0 until lit.coerceAtMost(5)) {
                val along = -0.44f + k * 0.11f
                val out = 0.755f + row * 0.055f
                val color = if (row < 2) green else if (row < 4) yellow else pink
                when (side) { 0 -> pixel(along, -out, color); 1 -> pixel(out, along, color); 2 -> pixel(along, out, color); else -> pixel(-out, along, color) }
            }
        }
    }

    /** The striped sun setting behind the picture, with a trembling horizon line. */
    fun synth() {
        val top = Color(0xFFFFC145); val low = Color(0xFFFF3D8E)
        val r = 0.88f
        glow(low, 0.22f + 0.16f * beat * energy)
        // Bands between the slits, so whatever is behind shows through them.
        var y = -r
        while (y < r) {
            val inLower = y > -0.05f
            val band = if (inLower) 0.095f else 0.02f
            val slit = if (inLower) 0.018f + 0.035f * ((y + 0.05f) / r) else 0f
            val half = r * r - y * y
            if (half > 0f) {
                val w = kotlin.math.sqrt(half)
                d.drawRect(lerp(top, low, (y + r) / (2 * r)), Offset(c.x - w * u, c.y + y * u), Size(2 * w * u, band * u + 0.8f))
            }
            y += band + slit
        }
        for (k in 0 until 2) {
            val points = (0 until 120).map { i -> at(0.93f + 0.035f * k + 0.03f * (level(i * 2 + k * 5) - 0.3f), i * 3f + t * (if (k == 0) 12f else -9f)) }
            d.drawPath(closed(points), if (k == 0) Color(0xFF7DE7FF) else low, 0.8f, Stroke(u * 0.010f, join = StrokeJoin.Round))
        }
    }

    /** Leaves swaying round a ring of wood while fireflies drift. */
    fun forest() {
        val wood = Color(0xFF7A5230); val greens = listOf(Color(0xFF5FBF5A), Color(0xFF8FD96B), Color(0xFF3C8F4A))
        for (k in 0 until 22) {
            val deg = k * 360f / 22f
            val root = at(0.72f, deg)
            val s = u * (0.17f + 0.05f * (k % 3)) * (0.85f + 0.2f * level(k) * energy)
            d.rotate(deg + 12f * sin(t * 1.8f + k) + (if (k % 2 == 0) 16f else -16f), root) {
                drawPath(
                    Path().apply {
                        moveTo(root.x, root.y)
                        quadraticTo(root.x - s * 0.42f, root.y - s * 0.55f, root.x, root.y - s)
                        quadraticTo(root.x + s * 0.42f, root.y - s * 0.55f, root.x, root.y)
                        close()
                    },
                    greens[k % 3],
                )
                drawLine(Color(0xFF1F5B2E), root, Offset(root.x, root.y - s * 0.8f), u * 0.007f, alpha = 0.6f)
            }
        }
        ring(0.69f, 0.085f, wood); ring(0.675f, 0.008f, Color(0xFFB98A5A)); ring(0.71f, 0.006f, Color(0xFFB98A5A), 0.7f)
        for (k in 0 until 9) {
            val p = at(0.86f + 0.10f * sin(t * 0.8f + k * 1.3f), k * 40f + 18f * sin(t * 0.5f + k))
            val shine = 0.5f + 0.5f * sin(t * 2.6f + k * 1.9f)
            dot(p, 0.045f, Color(0xFFFFF3A0), 0.28f * shine); dot(p, 0.014f, Color(0xFFFFF3A0), 0.3f + 0.7f * shine)
        }
    }

    /** A turning snowflake with snow falling past it. */
    fun winter() {
        val ice = colors.accent; val pale = Color(0xFF9CCBF2)
        d.drawCircle(Color.White, 0.80f * u, c, 0.55f)
        d.rotate(t * 8f, c) {
            for (k in 0 until 6) {
                val deg = k * 60f
                ray(0.62f, 0.96f, deg, 0.022f, ice)
                for (j in 0 until 3) {
                    val r = 0.71f + j * 0.085f
                    val len = 0.12f - 0.028f * j + 0.02f * level(k + j) * energy
                    ray2(r, deg, len, 42f, ice)
                    ray2(r, deg, len, -42f, ice)
                }
                ray(0.66f, 0.80f + 0.05f * beat, deg + 30f, 0.014f, pale)
                dot(at(0.84f + 0.05f * beat, deg + 30f), 0.020f, pale)
            }
        }
        ring(0.655f, 0.02f, ice)
        for (k in 0 until 14) {
            val life = (t * 0.16f + k * 0.0714f) % 1f
            dot(Offset(c.x + u * (sin(k * 2.1f) * 0.93f + 0.05f * sin(t * 1.4f + k)), c.y + u * (-1f + 2f * life)), 0.012f + 0.006f * (k % 3), if (k % 2 == 0) Color.White else pale, sin(life * PI.toFloat()))
        }
    }

    /** A branch from radius [r] on the arm at [deg], [len] long, leaning [lean] degrees off it. */
    private fun ray2(r: Float, deg: Float, len: Float, lean: Float, color: Color) {
        val from = at(r, deg)
        val a = (deg + lean - 90f) * PI.toFloat() / 180f
        d.drawLine(color, from, Offset(from.x + cos(a) * len * u, from.y + sin(a) * len * u), u * 0.016f, StrokeCap.Round)
    }

    /** A tape reel: a toothed hub turning inside three retro stripes. */
    fun cassette() {
        val stripes = listOf(Color(0xFFE8622C), Color(0xFFF0A93B), Color(0xFF3B7EA8))
        d.drawCircle(Color(0xFF3A332D), 0.80f * u, c)
        d.rotate(t * 55f, c) {
            for (k in 0 until 12) ray(0.68f, 0.755f, k * 30f, 0.06f, Color(0xFFF3E6D0), 1f, StrokeCap.Butt)
        }
        ring(0.655f, 0.03f, Color(0xFFF3E6D0))
        stripes.forEachIndexed { k, color ->
            arc(0.845f + k * 0.052f, 200f + k * 6f, 70f + 230f * (0.55f + 0.45f * level(k * 5)), 0.034f, color, 1f, StrokeCap.Butt)
        }
        dot(at(0.845f, t * 55f), 0.028f, colors.textPrimary)
    }

    /** Lightning bolts striking off a studded steel ring. */
    fun rock() {
        val red = Color(0xFFE5202B); val amber = Color(0xFFFFB627)
        glow(red, 0.18f + 0.22f * beat * energy)
        for (k in 0 until 8) {
            val hit = level(k * 3 + (t * 5f).toInt())
            val s = 0.15f + 0.10f * hit
            val deg = k * 45f
            d.drawPath(
                closed(
                    listOf(
                        at(0.74f, deg - 5f), at(0.74f + s * 0.62f, deg - 1.5f), at(0.74f + s * 0.50f, deg + 2.5f), at(0.74f + s, deg + 4f),
                        at(0.74f + s * 0.36f, deg + 6.5f), at(0.74f + s * 0.45f, deg + 1.8f), at(0.74f, deg + 3f),
                    ),
                ),
                if (k % 2 == 0) amber else red, 0.35f + 0.65f * hit,
            )
        }
        ring(0.69f, 0.075f, Color(0xFF2B2B2F)); ring(0.655f, 0.008f, Color(0xFF9A9AA2)); ring(0.727f, 0.008f, Color(0xFF9A9AA2))
        for (k in 0 until 24) {
            val p = at(0.69f, k * 15f)
            dot(p, 0.026f, Color(0xFFC9C9D2)); dot(Offset(p.x - u * 0.007f, p.y - u * 0.007f), 0.010f, Color.White, 0.5f + 0.5f * abs(sin(t * 2f + k * 0.5f)))
        }
    }

    /** Spray paint: splats that swell, speckles and running drips. */
    fun graffiti() {
        val paint = listOf(Color(0xFFFF3DA5), Color(0xFF2EE6A6), Color(0xFFFFD43B), Color(0xFF3FA9FF))
        for (k in 0 until 10) {
            val drip = 0.10f + 0.20f * ((t * 0.16f + k * 0.37f) % 1f)
            val x = -0.54f + k * 0.12f
            val y = kotlin.math.sqrt(0.72f * 0.72f - x * x)
            val from = Offset(c.x + x * u, c.y + y * u)
            val to = Offset(from.x, minOf(from.y + drip * u, c.y + u * 0.97f))
            d.drawLine(paint[k % 4], from, to, u * 0.030f, StrokeCap.Round)
            d.drawCircle(paint[k % 4], u * 0.024f, to)
        }
        for (k in 0 until 8) {
            val swell = 1f + 0.35f * level(k * 2) * energy
            val deg = k * 45f + 12f
            val points = (0 until 22).map { i ->
                val r = 0.085f * swell * (if (i % 2 == 0) 1f + 0.35f * abs(sin(k * 3f + i * 1.7f)) else 0.72f)
                val a = i / 22f * 2f * PI.toFloat()
                val m = at(0.77f, deg)
                Offset(m.x + cos(a) * r * u, m.y + sin(a) * r * u)
            }
            d.drawPath(closed(points), paint[k % 4]); d.drawPath(closed(points), paint[k % 4], style = Stroke(u * 0.03f, join = StrokeJoin.Round))
        }
        for (k in 0 until 40) dot(at(0.80f + 0.18f * ((k * 0.618f) % 1f), k * 137.5f + t * 3f), 0.006f + 0.006f * (k % 3), paint[(k * 3) % 4], 0.8f)
        arc(0.665f, t * 24f, 300f, 0.04f, Color.White, 0.95f)
    }

    /** A cloud frame with a rainbow over it and hearts floating round. */
    fun kawaii() {
        val bow = listOf(Color(0xFFFF9EB5), Color(0xFFFFD08A), Color(0xFFFFF09A), Color(0xFFA8E6B8), Color(0xFFA9CBFF))
        bow.forEachIndexed { k, color -> arc(0.965f - k * 0.036f, -78f, 156f, 0.038f, color, 1f, StrokeCap.Butt) }
        val puff = 0.095f + 0.012f * beat
        for (k in 0 until 18) dot(at(0.70f, k * 20f + t * 5f), puff + 0.012f, Color(0xFFFFC2D6))
        for (k in 0 until 18) dot(at(0.70f, k * 20f + t * 5f), puff, Color.White)
        for (k in 0 until 6) {
            val deg = 105f + k * 30f + 8f * sin(t * 1.4f + k)
            heart(at(0.90f + 0.03f * sin(t * 2f + k * 1.4f), deg), 0.042f + 0.022f * level(k * 4), if (k % 2 == 0) Color(0xFFFF7FA8) else Color(0xFFC3A1FF))
        }
    }

    /** A twisting lasso over a sheriff's star. */
    fun western() {
        val rope = Color(0xFFD9A860); val dark = Color(0xFF8A5A2B); val brass = Color(0xFFE9B44C)
        d.rotate(t * 7f, c) {
            val star = (0 until 12).map { k -> at(if (k % 2 == 0) 0.93f else 0.70f, k * 30f) }
            drawPath(closed(star), brass, 0.9f)
            drawPath(closed(star), dark, style = Stroke(u * 0.014f, join = StrokeJoin.Round))
            for (k in 0 until 6) dot(at(0.94f, k * 60f), 0.042f + 0.014f * beat * energy, brass)
        }
        ring(0.70f, 0.085f, dark); ring(0.70f, 0.065f, rope)
        val twist = t * 26f
        for (k in 0 until 48) d.drawLine(dark, at(0.672f, k * 7.5f + twist), at(0.728f, k * 7.5f + 5f + twist), u * 0.011f, StrokeCap.Round)
        // The free end of the rope swings off the loop.
        val from = at(0.72f, 130f)
        val end = at(1f, 142f + 6f * sin(t * 2.2f))
        val bend = at(0.90f, 122f + 8f * sin(t * 2.2f + 1f))
        val tail = Path().apply { moveTo(from.x, from.y); quadraticTo(bend.x, bend.y, end.x, end.y) }
        d.drawPath(tail, dark, style = Stroke(u * 0.060f, cap = StrokeCap.Round))
        d.drawPath(tail, rope, style = Stroke(u * 0.042f, cap = StrokeCap.Round))
        d.drawPath(tail, dark, style = Stroke(u * 0.042f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(u * 0.010f, u * 0.036f))))
    }

    /** A gilt frame inside a circling staff of notes. */
    fun classical() {
        val gold = Color(0xFFD9B25F); val pale = Color(0xFFF6E3B0)
        for (k in 0 until 5) {
            val points = (0 until 90).map { i -> at(0.80f + 0.036f * k + 0.014f * sin(i * 4f * PI.toFloat() / 180f * 4f + t * 1.6f), i * 4f) }
            d.drawPath(closed(points), gold, 0.45f, Stroke(u * 0.006f))
        }
        for (k in 0 until 9) {
            val p = at(0.82f + 0.036f * ((k * 2) % 4) + 0.03f * level(k) * energy, k * 40f + t * 11f)
            val s = u * 0.036f
            d.rotate(-20f, p) { drawOval(pale, Offset(p.x - s, p.y - s * 0.72f), Size(s * 2f, s * 1.44f)) }
            val stem = Offset(p.x + s * 0.9f, p.y - s * 3.4f)
            d.drawLine(pale, Offset(p.x + s * 0.9f, p.y - s * 0.2f), stem, u * 0.011f, StrokeCap.Round)
            if (k % 3 != 0) d.drawLine(pale, stem, Offset(stem.x + s, stem.y + s * 1.1f), u * 0.013f, StrokeCap.Round)
        }
        ring(0.685f, 0.08f, Color(0xFF8C6A2C)); ring(0.685f, 0.055f, gold)
        for (k in 0 until 36) dot(at(0.685f, k * 10f + t * 5f), 0.013f, pale, 0.55f + 0.45f * sin(t * 3f + k))
        ring(0.64f, 0.010f, pale)
    }
}
