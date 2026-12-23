package com.centi.kit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * How a person is framed on the call screen and on a contact's page. The turning reactor rings
 * belong to JARVIS alone; every other theme sets the picture in an object from its own world (a
 * mug, a snow globe, a wanted poster), with its own outline and its own way of moving.
 *
 * Positions are in "units": half of the artwork's side, with 0,0 in the middle and y down.
 */

/** Where the picture sits, its outline, and how the whole piece leans over time. */
private class Frame(val w: Float, val h: Float, val shape: Shape, val x: Float = 0f, val y: Float = 0f, val lean: (Float) -> Float = { 0f })

private val Arch = GenericShape { s, _ ->
    moveTo(0f, s.height)
    lineTo(0f, s.height * 0.42f)
    quadraticTo(s.width * 0.04f, s.height * 0.14f, s.width / 2f, 0f)
    quadraticTo(s.width * 0.96f, s.height * 0.14f, s.width, s.height * 0.42f)
    lineTo(s.width, s.height)
    close()
}
private val Hexagon = GenericShape { s, _ ->
    moveTo(s.width / 2f, 0f); lineTo(s.width, s.height * 0.25f); lineTo(s.width, s.height * 0.75f)
    lineTo(s.width / 2f, s.height); lineTo(0f, s.height * 0.75f); lineTo(0f, s.height * 0.25f); close()
}
private val Drop = GenericShape { s, _ ->
    val w = s.width; val h = s.height
    moveTo(w / 2f, 0f)
    cubicTo(w * 0.62f, h * 0.20f, w, h * 0.36f, w, h * 0.62f)
    cubicTo(w, h * 0.86f, w * 0.78f, h, w / 2f, h)
    cubicTo(w * 0.22f, h, 0f, h * 0.86f, 0f, h * 0.62f)
    cubicTo(0f, h * 0.36f, w * 0.38f, h * 0.20f, w / 2f, 0f)
    close()
}
private val Pick = GenericShape { s, _ ->
    val w = s.width; val h = s.height
    moveTo(w * 0.5f, 0f)
    cubicTo(w * 0.86f, 0f, w * 1.04f, h * 0.12f, w, h * 0.32f)
    cubicTo(w * 0.94f, h * 0.62f, w * 0.68f, h, w * 0.5f, h)
    cubicTo(w * 0.32f, h, w * 0.06f, h * 0.62f, 0f, h * 0.32f)
    cubicTo(-w * 0.04f, h * 0.12f, w * 0.14f, 0f, w * 0.5f, 0f)
    close()
}

private fun frameOf(c: NmColors): Frame = when (c.scene) {
    Scene.SUITE -> Frame(1.24f, 1.24f, CircleShape)
    Scene.EMO -> Frame(1.10f, 1.52f, Arch, y = 0.02f)
    Scene.ZEN -> Frame(1.12f, 1.22f, RoundedCornerShape(2))
    Scene.REGGAE -> Frame(1.10f, 1.10f, RoundedCornerShape(16), y = 0.12f)
    Scene.NOTHING -> if (c.isDark) Frame(1.18f, 1.18f, RoundedCornerShape(32)) else Frame(1.0f, 1.62f, RoundedCornerShape(50))
    Scene.NEON -> Frame(1.36f, 1.54f, Hexagon)
    Scene.CAFE -> Frame(1.12f, 1.06f, RoundedCornerShape(6, 6, 40, 40), x = -0.12f, y = 0.16f)
    Scene.GALAXY -> Frame(1.24f, 1.24f, CircleShape)
    Scene.JAZZ -> Frame(1.04f, 1.22f, CutCornerShape(18), y = -0.02f)
    Scene.OCEAN -> Frame(1.28f, 1.70f, Drop, y = -0.04f)
    Scene.ARCADE -> Frame(0.98f, 0.86f, RoundedCornerShape(5), y = -0.18f)
    Scene.SYNTH -> Frame(0.98f, 0.98f, RoundedCornerShape(12), y = 0.10f)
    Scene.FOREST -> Frame(1.22f, 1.30f, RoundedCornerShape(topStartPercent = 78, topEndPercent = 6, bottomEndPercent = 78, bottomStartPercent = 6))
    Scene.WINTER -> Frame(1.34f, 1.34f, CircleShape, y = -0.18f)
    Scene.CASSETTE -> Frame(1.42f, 0.86f, RoundedCornerShape(6), y = -0.20f)
    Scene.ROCK -> Frame(1.34f, 1.50f, Pick, y = 0.02f)
    Scene.GRAFFITI -> Frame(1.14f, 1.14f, RoundedCornerShape(2), y = 0.06f, lean = { -5f })
    Scene.KAWAII -> Frame(1.36f, 1.20f, RoundedCornerShape(46), y = 0.16f, lean = { 3f * sin(it * 1.8f) })
    Scene.WESTERN -> Frame(0.98f, 0.92f, RoundedCornerShape(1), y = 0.02f, lean = { 2.6f * sin(it * 1.5f) })
    Scene.CLASSICAL -> Frame(0.98f, 1.18f, RoundedCornerShape(1), y = 0.06f)
}

/**
 * A person in the theme's own frame. [time] is in seconds and [energy] runs from 0 (calm) to 1
 * (ringing); both are read while drawing, so nothing recomposes as it moves.
 */
@Composable
fun ThemePortrait(photo: ImageBitmap?, size: Dp, time: () -> Float, energy: () -> Float, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val frame = frameOf(colors)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { rotate(frame.lean(time()), center) { PortraitArt(this, colors, time(), energy()).behind() } }
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = frame.lean(time()) }, contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .offset(size * (frame.x / 2f), size * (frame.y / 2f))
                    .size(size * (frame.w / 2f), size * (frame.h / 2f))
                    .clip(frame.shape)
                    .background(Brush.verticalGradient(listOf(colors.surfaceHigh, colors.surface))),
            ) {
                if (photo != null) Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Canvas(Modifier.fillMaxSize()) { person(colors.textSecondary) }
            }
        }
        Canvas(Modifier.fillMaxSize()) { rotate(frame.lean(time()), center) { PortraitArt(this, colors, time(), energy()).front() } }
    }
}

/** A plain head and shoulders, for people without a photo. */
private fun DrawScope.person(color: Color) {
    val s = size.minDimension
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(color, s * 0.17f, Offset(c.x, c.y - s * 0.12f))
    // The shoulders run off the bottom edge, however tall the frame is.
    drawRoundRect(color, Offset(c.x - s * 0.32f, c.y + s * 0.12f), Size(s * 0.64f, size.height), CornerRadius(s * 0.30f))
}

private class PortraitArt(private val d: DrawScope, private val colors: NmColors, private val t: Float, energy: Float) {
    private val c = Offset(d.size.width / 2f, d.size.height / 2f)
    private val u = d.size.minDimension / 2f
    private val e = energy.coerceIn(0f, 1f)
    private val beat = 0.5f + 0.5f * sin(t * 4f)

    private fun p(x: Float, y: Float) = Offset(c.x + x * u, c.y + y * u)

    /** A made-up sound level for bar [k], 0..1: lively while ringing, low on a calm call. */
    private fun level(k: Int): Float =
        ((0.5f + 0.3f * sin(t * 5.2f + k * 1.7f) + 0.2f * sin(t * 3.1f + k * 0.73f + 1f)) * (0.4f + 0.6f * e)).coerceIn(0.06f, 1f)

    private fun wave(speed: Float, k: Float) = 0.5f + 0.5f * sin(t * speed + k)

    private fun dot(x: Float, y: Float, r: Float, color: Color, alpha: Float = 1f) = d.drawCircle(color, r * u, p(x, y), alpha.coerceIn(0f, 1f))
    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, color: Color, alpha: Float = 1f, cap: StrokeCap = StrokeCap.Round) =
        d.drawLine(color, p(x0, y0), p(x1, y1), w * u, cap, alpha = alpha.coerceIn(0f, 1f))

    private fun box(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = 0f, alpha: Float = 1f) =
        d.drawRoundRect(color, p(x - w / 2f, y - h / 2f), Size(w * u, h * u), CornerRadius(r * u), alpha = alpha.coerceIn(0f, 1f))

    private fun frame(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float, stroke: Float) =
        d.drawRoundRect(color, p(x - w / 2f, y - h / 2f), Size(w * u, h * u), CornerRadius(r * u), Stroke(stroke * u))

    private fun shape(color: Color, vararg xy: Float, alpha: Float = 1f, stroke: Float = 0f) {
        val path = Path()
        for (i in xy.indices step 2) p(xy[i], xy[i + 1]).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) }
        path.close()
        if (stroke > 0f) d.drawPath(path, color, alpha.coerceIn(0f, 1f), Stroke(stroke * u, join = StrokeJoin.Round)) else d.drawPath(path, color, alpha.coerceIn(0f, 1f))
    }

    private fun glow(x: Float, y: Float, r: Float, color: Color, alpha: Float) =
        d.drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha.coerceIn(0f, 1f)), color.copy(alpha = 0f)), p(x, y), r * u), r * u, p(x, y))

    /** The outline [s] (a picture shape) of [w]×[h] round [x],[y], stroked. */
    private fun outline(s: Shape, x: Float, y: Float, w: Float, h: Float, color: Color, stroke: Float, alpha: Float = 1f, fill: Boolean = false) {
        val o = s.createOutline(Size(w * u, h * u), d.layoutDirection, d)
        val at = p(x - w / 2f, y - h / 2f)
        val path = when (o) {
            is androidx.compose.ui.graphics.Outline.Generic -> o.path
            is androidx.compose.ui.graphics.Outline.Rounded -> Path().apply { addRoundRect(o.roundRect) }
            is androidx.compose.ui.graphics.Outline.Rectangle -> Path().apply { addRect(o.rect) }
        }
        val moved = Path().apply { addPath(path, at) }
        if (fill) d.drawPath(moved, color, alpha.coerceIn(0f, 1f)) else d.drawPath(moved, color, alpha.coerceIn(0f, 1f), Stroke(stroke * u, join = StrokeJoin.Round))
    }

    private fun heart(x: Float, y: Float, s: Float, color: Color, alpha: Float = 1f) {
        val h = s * u
        val o = p(x, y)
        d.drawPath(
            Path().apply {
                moveTo(o.x, o.y + h * 0.9f)
                cubicTo(o.x - h * 1.5f, o.y - h * 0.1f, o.x - h * 0.7f, o.y - h * 1.1f, o.x, o.y - h * 0.35f)
                cubicTo(o.x + h * 0.7f, o.y - h * 1.1f, o.x + h * 1.5f, o.y - h * 0.1f, o.x, o.y + h * 0.9f)
                close()
            },
            color, alpha.coerceIn(0f, 1f),
        )
    }

    private fun petal(x: Float, y: Float, s: Float, deg: Float, color: Color, alpha: Float = 1f) = d.rotate(deg, p(x, y)) {
        drawOval(color, p(x - s, y - s * 0.55f), Size(2 * s * u, 1.1f * s * u), alpha = alpha.coerceIn(0f, 1f))
    }

    private fun blossom(x: Float, y: Float, s: Float, turn: Float = 0f) {
        for (q in 0 until 5) {
            val a = q * 72f * RAD + turn
            dot(x + cos(a) * s, y + sin(a) * s, s * 0.64f, Color(0xFFF3A6B5))
        }
        dot(x, y, s * 0.34f, Color(0xFFD9536F))
    }

    fun behind() = when (colors.scene) {
        Scene.SUITE -> Unit
        Scene.EMO -> gothicWindow()
        Scene.ZEN -> hangingScroll()
        Scene.REGGAE -> soundWall()
        Scene.NOTHING -> if (colors.isDark) dotField() else waveform()
        Scene.NEON -> neonSign()
        Scene.CAFE -> mug()
        Scene.GALAXY -> { stars(); band(front = false) }
        Scene.JAZZ -> decoFan()
        Scene.OCEAN -> reef()
        Scene.ARCADE -> cabinet()
        Scene.SYNTH -> sunset()
        Scene.FOREST -> pines()
        Scene.WINTER -> globeBase()
        Scene.CASSETTE -> tape()
        Scene.ROCK -> bolts()
        Scene.GRAFFITI -> wall()
        Scene.KAWAII -> catEars()
        Scene.WESTERN -> poster()
        Scene.CLASSICAL -> gallery()
    }

    fun front() = when (colors.scene) {
        Scene.EMO -> candles()
        Scene.ZEN -> branch()
        Scene.REGGAE -> flagStripe()
        Scene.NEON -> neonTubes()
        Scene.GALAXY -> band(front = true)
        Scene.JAZZ -> piano()
        Scene.OCEAN -> water()
        Scene.ARCADE -> scanlines()
        Scene.SYNTH -> palms()
        Scene.FOREST -> fireflies()
        Scene.WINTER -> snow()
        Scene.ROCK -> outline(Pick, 0f, 0.02f, 1.34f, 1.50f, Color(0xFFC9C9D2), 0.035f)
        Scene.GRAFFITI -> tapeAndCrown()
        Scene.KAWAII -> hearts()
        Scene.WESTERN -> nail()
        Scene.CLASSICAL -> frameSheen()
        else -> Unit
    }

    // ---- Dark: a gothic window with candles, bats and petals ----

    private val red = Color(0xFFFF1744)

    private fun gothicWindow() {
        glow(0f, 0f, 1f, Color(0xFFB00020), 0.55f + 0.3f * beat * e)
        outline(Arch, 0f, 0f, 1.30f, 1.76f, Color(0xFF1B1517), 0f, fill = true)
        outline(Arch, 0f, 0f, 1.30f, 1.76f, red, 0.018f)
        for (k in 0 until 4) {
            val side = if (k % 2 == 0) -1f else 1f
            val x = side * (0.80f + 0.10f * sin(t * 0.9f + k))
            val y = -0.62f + 0.30f * (k / 2) + 0.06f * sin(t * 1.7f + k * 2f)
            val flap = 0.05f * sin(t * 11f + k)
            val s = 0.10f + 0.02f * k
            shape(Color(0xFF8B1226), x, y + 0.03f, x - s * 0.5f, y - flap, x - s, y - 0.02f - flap, x - s * 0.6f, y + 0.05f, x, y + 0.08f, x + s * 0.6f, y + 0.05f, x + s, y - 0.02f - flap, x + s * 0.5f, y - flap)
        }
    }

    private fun candles() {
        outline(Arch, 0f, 0.02f, 1.10f, 1.52f, red, 0.022f)
        for (side in listOf(-1f, 1f)) for (k in 0 until 2) {
            val x = side * (0.70f + 0.15f * k)
            val h = 0.36f - 0.12f * k
            val base = 0.90f
            box(x, base - h / 2f, 0.095f, h, Color(0xFFE9DCD0), 0.02f)
            val f = 0.09f + 0.05f * level(k + if (side > 0) 5 else 0)
            glow(x, base - h - 0.05f, 0.20f, Color(0xFFFF5A36), 0.6f)
            petal(x, base - h - f * 0.75f, f * 0.75f, 90f + 6f * sin(t * 7f + k), Color(0xFFFF9A4A))
            petal(x, base - h - f * 0.55f, f * 0.42f, 90f, Color(0xFFFFE9A8))
        }
        line(-0.98f, 0.91f, 0.98f, 0.91f, 0.03f, Color(0xFF3A2328))
        for (k in 0 until 6) {
            val life = (t * 0.14f + k * 0.167f) % 1f
            petal(sin(k * 2.4f) * 0.9f + 0.06f * sin(t + k), -0.95f + 1.85f * life, 0.035f, t * 50f + k * 60f, Color(0xFFC21534), sin(life * PI.toFloat()))
        }
    }

    // ---- Light: a hanging scroll under a cherry branch ----

    private fun hangingScroll() {
        val ink = colors.textPrimary
        line(0f, -0.97f, -0.40f, -0.80f, 0.012f, ink); line(0f, -0.97f, 0.40f, -0.80f, 0.012f, ink)
        box(0.02f, 0.03f, 1.34f, 1.62f, Color.Black, 0.02f, 0.08f)
        box(0f, 0f, 1.34f, 1.62f, Color(0xFFF1E7DA), 0.01f)
        box(0f, 0f, 1.22f, 1.36f, Color.White)
        for (y in listOf(-0.81f, 0.81f)) { box(0f, y, 1.52f, 0.075f, ink, 0.03f); box(-0.76f, y, 0.06f, 0.11f, Color(0xFFD9536F), 0.02f); box(0.76f, y, 0.06f, 0.11f, Color(0xFFD9536F), 0.02f) }
        box(0.46f, 0.72f, 0.09f, 0.09f, Color(0xFFD9536F), 0.015f)
    }

    private fun branch() {
        val sway = 0.02f * sin(t * 1.2f)
        val wood = Color(0xFF5B4540)
        line(1f, -0.98f, 0.52f, -0.62f + sway, 0.035f, wood); line(0.52f, -0.62f + sway, 0.18f, -0.60f + sway, 0.020f, wood)
        line(0.66f, -0.72f + sway, 0.62f, -0.36f + sway, 0.018f, wood)
        val s = 0.05f * (1f + 0.12f * beat * e)
        blossom(0.18f, -0.60f + sway, s); blossom(0.36f, -0.66f + sway, s * 1.2f, 1f); blossom(0.56f, -0.58f + sway, s * 1.3f, 2f)
        blossom(0.62f, -0.36f + sway, s * 1.1f); blossom(0.80f, -0.84f + sway, s, 1f); blossom(0.68f, -0.50f + sway, s * 0.8f)
        for (k in 0 until 7) {
            val life = (t * 0.15f + k * 0.143f) % 1f
            petal(0.75f - 1.55f * life + 0.10f * sin(k * 2f), -0.65f + 1.55f * life + 0.05f * sin(t * 2f + k), 0.032f, t * 70f + k * 50f, Color(0xFFF08FA5), sin(life * PI.toFloat()))
        }
    }

    // ---- Reggae: a wall of sound in red, gold and green ----

    private fun soundWall() {
        val tri = listOf(Color(0xFF00C853), Color(0xFFFFD600), Color(0xFFFF3030))
        for (k in 0 until 15) {
            val x = -0.91f + k * 0.13f
            val lit = (3 + level(k) * 13f).toInt()
            for (row in 0 until 16) if (row < lit) box(x, 0.86f - row * 0.115f, 0.095f, 0.080f, tri[if (row < 6) 0 else if (row < 11) 1 else 2], 0.02f)
        }
        box(0f, 0.12f, 1.26f, 1.26f, Color(0xFF120D06), 0.22f)
    }

    private fun flagStripe() {
        frame(0f, 0.12f, 1.12f, 1.12f, Color(0xFFFFD600), 0.18f, 0.03f)
        listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853)).forEachIndexed { k, color -> box(0f, 0.72f + k * 0.075f, 1.24f, 0.062f, color, 0.02f) }
    }

    // ---- Nothing: a dot field the picture sends waves through / a voice drawn in bars ----

    private fun dotField() {
        for (i in -9..9) for (j in -9..9) {
            val x = i * 0.105f; val y = j * 0.105f
            val far = maxOf(abs(x), abs(y))
            if (far < 0.62f) continue
            val lit = wave(4f, -(far * 11f) + 0.6f * sin(i * 1.3f + j * 0.7f))
            dot(x, y, 0.012f + 0.016f * lit * (0.35f + 0.65f * e), colors.textPrimary, 0.16f + 0.75f * lit * (0.4f + 0.6f * e))
        }
        dot(0.735f, -0.735f, 0.036f, colors.accent, 0.5f + 0.5f * beat)
    }

    private fun waveform() {
        val red = (t * 3f).toInt() % 6
        for (side in listOf(-1f, 1f)) for (k in 0 until 6) {
            val h = (0.10f + 0.95f * level(k * 3 + if (side > 0) 2 else 0)) * (1f - k * 0.11f)
            box(side * (0.575f + k * 0.075f), 0f, 0.030f, h, if (side > 0 && k == red) colors.accent else colors.textPrimary, 0.015f, 0.9f - k * 0.10f)
        }
    }

    // ---- Neon: a six-sided sign with arrows ----

    private val pink = Color(0xFFFF2BD6)
    private val cyan = Color(0xFF21E6FF)

    private fun neonSign() {
        glow(0f, 0f, 1f, pink, 0.28f + 0.18f * beat * e)
        val step = (t * 4f).toInt() % 3
        for (side in listOf(-1f, 1f)) for (k in 0 until 3) {
            val x = side * (0.76f + k * 0.085f)
            val alpha = if (k == step) 1f else 0.25f
            for (w in listOf(0.05f to 0.25f, 0.022f to 1f)) {
                line(x, -0.13f, x + side * 0.07f, 0f, w.first, cyan, alpha * w.second); line(x + side * 0.07f, 0f, x, 0.13f, w.first, cyan, alpha * w.second)
            }
        }
    }

    private fun neonTubes() {
        val flicker = if ((t * 9f).toInt() % 23 == 0) 0.4f else 1f
        outline(Hexagon, 0.02f, 0.02f, 1.52f, 1.72f, cyan, 0.016f, 0.8f * flicker)
        outline(Hexagon, 0f, 0f, 1.42f, 1.60f, pink, 0.10f, 0.22f); outline(Hexagon, 0f, 0f, 1.42f, 1.60f, pink, 0.034f); outline(Hexagon, 0f, 0f, 1.42f, 1.60f, Color.White, 0.010f, 0.9f)
    }

    // ---- Café: the picture on a mug ----

    private fun mug() {
        val clay = Color(0xFFC07A3E); val dark = Color(0xFF6F4327)
        d.drawOval(dark, p(-0.90f, 0.74f), Size(1.56f * u, 0.22f * u), alpha = 0.9f)
        d.drawOval(clay, p(-0.84f, 0.73f), Size(1.44f * u, 0.16f * u))
        d.drawArc(clay, -95f, 200f, false, p(0.24f, -0.14f), Size(0.58f * u, 0.60f * u), style = Stroke(0.12f * u, cap = StrokeCap.Round))
        outline(RoundedCornerShape(5, 5, 38, 38), -0.12f, 0.17f, 1.32f, 1.28f, clay, 0f, fill = true)
        box(-0.12f, -0.45f, 1.34f, 0.06f, dark, 0.03f)
        for (k in -1..1) {
            val steam = Path()
            for (i in 0..16) {
                val f = i / 16f
                val o = p(-0.12f + k * 0.26f + 0.055f * sin(f * 7f - t * 3f + k), -0.53f - 0.43f * f * (0.75f + 0.25f * wave(1.5f, k.toFloat())))
                if (i == 0) steam.moveTo(o.x, o.y) else steam.lineTo(o.x, o.y)
            }
            d.drawPath(steam, dark, 0.35f + 0.35f * wave(2f, k * 2f), Stroke(0.035f * u, cap = StrokeCap.Round))
        }
    }

    // ---- Galaxy: a planet with a band of dust and a moon ----

    private fun stars() {
        val violet = Color(0xFFB65CFF)
        glow(0f, 0f, 1f, violet, 0.6f)
        for (k in 0 until 46) dot(-0.98f + 1.96f * ((k * 0.618f) % 1f), -0.98f + 1.96f * ((k * 0.381f + 0.13f * (k % 5)) % 1f), 0.006f + 0.006f * (k % 3), Color.White, 0.2f + 0.8f * wave(2f, k * 1.7f))
        val fly = (t * 0.35f) % 1f
        if (fly < 0.4f) { val x = -0.9f + 3f * fly; line(x, -0.95f + fly, x - 0.20f, -1.0f + fly * 0.6f, 0.014f, Color.White, 1f - fly * 2.5f) }
    }

    /** Saturn's band, drawn in two halves so the planet sits inside it. */
    private fun band(front: Boolean) = d.rotate(-16f, c) {
        val hues = listOf(Color(0xFFFF7AC8), Color(0xFFB65CFF), Color(0xFF5CC8FF))
        hues.forEachIndexed { k, hue ->
            val rx = 0.98f - k * 0.075f; val ry = 0.25f - k * 0.028f
            drawArc(hue, if (front) 0f else 180f, 180f, false, p(-rx, 0.18f - ry), Size(2 * rx * u, 2 * ry * u), alpha = if (front) 0.95f else 0.5f, style = Stroke(0.042f * u))
        }
        val a = t * 1.1f
        if ((sin(a) > 0f) == front) drawCircle(Color(0xFFFFE3A8), (0.075f + 0.02f * sin(a)) * u, p(cos(a) * 0.94f, 0.18f + sin(a) * 0.23f))
    }

    // ---- Jazz: an art-deco fan over piano keys ----

    private val brass = Color(0xFFD4AF37)

    private fun decoFan() {
        for (k in 0 until 17) {
            val a = (-180f + k * 11.25f) * RAD
            val r = 1.10f + 0.50f * (1f - abs(k - 8) / 14f) - 0.16f * (1f - level(k))
            val half = 0.075f
            shape(if (k % 2 == 0) brass else Color(0xFF6B5522), 0f, 0.62f, cos(a - half) * r * 0.66f, 0.62f + sin(a - half) * r, cos(a + half) * r * 0.66f, 0.62f + sin(a + half) * r)
        }
        outline(CutCornerShape(18), 0f, -0.02f, 1.18f, 1.36f, Color(0xFF0B0A09), 0f, fill = true)
        outline(CutCornerShape(18), 0f, -0.02f, 1.18f, 1.36f, brass, 0.022f)
    }

    private fun piano() {
        outline(CutCornerShape(18), 0f, -0.02f, 1.04f, 1.22f, brass, 0.012f)
        for (k in 0 until 12) {
            val down = if (level(k * 5) > 0.62f) 0.03f else 0f
            box(-0.88f + k * 0.16f, 0.79f + down, 0.148f, 0.30f, if (down > 0f) Color(0xFFF1D98A) else Color(0xFFF6F0E2), 0.02f)
        }
        for (k in 0 until 11) if (k % 7 != 2 && k % 7 != 6) box(-0.80f + k * 0.16f, 0.72f + (if (level(k * 7 + 3) > 0.66f) 0.02f else 0f), 0.085f, 0.18f, Color(0xFF15110C), 0.015f)
        box(0f, 0.63f, 1.94f, 0.035f, brass)
    }

    // ---- Ocean: a drop of sea water with waves and fish ----

    private fun reef() {
        glow(0f, 0.1f, 1f, Color(0xFF36D6C3), 0.35f)
        outline(Drop, 0f, -0.04f, 1.42f, 1.86f, Color.White, 0f, 0.20f, fill = true)
        for (k in 0 until 4) {
            val dir = if (k % 2 == 0) 1f else -1f
            val life = (t * (0.07f + 0.02f * k) + k * 0.27f) % 1f
            val x = dir * (-1f + 2f * life); val y = -0.62f + k * 0.30f + 0.03f * sin(t * 3f + k)
            val hue = listOf(Color(0xFFFF9A6B), Color(0xFFF2D6A2), Color(0xFFFFC857), Color(0xFFFF7F7F))[k]
            petal(x, y, 0.075f, 0f, hue); shape(hue, x - dir * 0.06f, y, x - dir * 0.13f, y - 0.05f + 0.02f * sin(t * 9f + k), x - dir * 0.13f, y + 0.05f)
            dot(x + dir * 0.04f, y - 0.01f, 0.010f, Color(0xFF05222B))
        }
        for (k in 0 until 8) { val life = (t * 0.2f + k * 0.125f) % 1f; d.drawCircle(Color.White, (0.018f + 0.008f * (k % 3)) * u, p(sin(k * 2.3f) * 0.88f, 0.7f - 1.6f * life), sin(life * PI.toFloat()), Stroke(0.009f * u)) }
    }

    private fun water() {
        outline(Drop, 0f, -0.04f, 1.28f, 1.70f, Color.White, 0.016f, 0.85f)
        for (k in 0 until 3) {
            val path = Path()
            for (i in 0..50) {
                val x = -0.98f + 1.96f * i / 50f
                val o = p(x, 0.56f + k * 0.12f + (0.025f + 0.035f * e) * sin(x * 7f + t * (2.4f - 0.5f * k) + k * 2f))
                if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
            }
            val low = p(0f, 1.24f); val end = p(-0.98f, 0.62f + k * 0.12f)
            p(0.98f, 0.62f + k * 0.12f).let { path.lineTo(it.x, it.y) }; path.quadraticTo(low.x, low.y - k * 0.06f * u, end.x, end.y); path.close()
            val hue = listOf(Color(0xFF36D6C3), Color(0xFF1F9DB0), Color(0xFF14708A))[k]
            d.drawPath(path, Brush.horizontalGradient(0f to hue.copy(alpha = 0f), 0.2f to hue.copy(alpha = 0.72f), 0.8f to hue.copy(alpha = 0.72f), 1f to hue.copy(alpha = 0f), startX = p(-0.98f, 0f).x, endX = p(0.98f, 0f).x))
        }
    }

    // ---- Arcade: the picture on a cabinet's screen ----

    private val lamp = Color(0xFFFFD23F)

    private fun cabinet() {
        shape(Color(0xFF4B2A9E), -0.70f, -0.96f, 0.70f, -0.96f, 0.70f, 0.42f, 0.86f, 0.62f, 0.86f, 0.97f, -0.86f, 0.97f, -0.86f, 0.62f, -0.70f, 0.42f)
        box(0f, -0.81f, 1.24f, 0.22f, Color(0xFFFF3D8B), 0.02f)
        val step = (t * 6f).toInt()
        for (k in 0 until 10) box(-0.54f + k * 0.12f, -0.81f, 0.055f, 0.055f, lamp, 0f, if ((k + step) % 3 == 0) 1f else 0.35f)
        box(0f, -0.18f, 1.16f, 1.04f, Color(0xFF0B0820), 0.04f)
        shape(Color(0xFF35208A), -0.66f, 0.44f, 0.66f, 0.44f, 0.80f, 0.64f, -0.80f, 0.64f)
        val lean = 0.07f * sin(t * 3f) * (0.4f + 0.6f * e)
        line(-0.42f, 0.55f, -0.42f + lean, 0.36f, 0.035f, Color(0xFFC9C9D2)); dot(-0.42f + lean, 0.34f, 0.065f, Color(0xFFFF3D3D))
        listOf(Color(0xFF3DFF8B), lamp, Color(0xFF3FD0FF)).forEachIndexed { k, hue -> dot(0.12f + k * 0.18f, 0.54f, 0.058f, hue, 0.45f + 0.55f * level(k * 4)) }
        box(0f, 0.80f, 0.34f, 0.20f, Color(0xFF0B0820), 0.02f); box(-0.07f, 0.80f, 0.03f, 0.10f, lamp); box(0.07f, 0.80f, 0.03f, 0.10f, lamp)
    }

    private fun scanlines() {
        for (k in 0 until 14) box(0f, -0.58f + k * 0.0615f, 0.98f, 0.012f, Color.Black, 0f, 0.16f)
        frame(0f, -0.18f, 0.98f, 0.86f, Color(0xFF3DFF8B), 0.03f, 0.018f)
    }

    // ---- Synthwave: a photo before the sunset ----

    private fun sunset() {
        val top = Color(0xFFFFC145); val low = Color(0xFFFF3D8E)
        glow(0f, -0.18f, 1f, low, 0.35f + 0.2f * beat * e)
        // Drawn in bands, so the page shows through the slits.
        var y = -0.80f
        while (y < 0.62f) {
            val slits = y > -0.40f
            val band = if (slits) 0.085f else 0.02f
            val half = sqrt((0.80f * 0.80f - y * y).coerceAtLeast(0f))
            d.drawRect(lerp(top, low, (y + 0.80f) / 1.6f), p(-half, y - 0.16f), Size(2 * half * u, band * u + 0.8f))
            y += band + if (slits) 0.030f else 0f
        }
        shape(Color(0xFF2A1150), -1f, 0.56f, -0.72f, 0.26f, -0.50f, 0.44f, -0.20f, 0.20f, 0.20f, 0.46f, 0.56f, 0.18f, 0.80f, 0.40f, 1f, 0.26f, 1f, 0.56f)
        for (k in 0 until 6) { val f = (k + (t * 0.8f) % 1f) / 6f; line(-1f, 0.56f + 0.40f * f * f, 1f, 0.56f + 0.40f * f * f, 0.012f, Color(0xFF7DE7FF), 0.25f + 0.6f * f) }
        for (k in -5..5) line(k * 0.10f, 0.56f, k * 0.36f.coerceAtMost(0.20f), 0.96f, 0.010f, Color(0xFF7DE7FF), 0.6f)
    }

    private fun palms() {
        frame(0f, 0.10f, 1.0f, 1.0f, Color(0xFF7DE7FF), 0.12f, 0.022f)
        for (side in listOf(-1f, 1f)) {
            val x = side * 0.80f; val sway = 0.02f * sin(t * 1.4f + side)
            val ink = Color(0xFF14062B)
            line(x, 0.90f, x - side * 0.05f + sway, 0.02f, 0.045f, ink)
            for (k in 0 until 6) {
                val a = (-170f + k * 32f) * RAD
                val hub = p(x - side * 0.05f + sway, 0.02f)
                val tip = p(x - side * 0.05f + sway + cos(a) * 0.26f, 0.05f + sin(a) * 0.14f + 0.08f)
                val bend = p(x - side * 0.05f + sway + cos(a) * 0.15f, -0.10f + sin(a) * 0.10f)
                d.drawPath(Path().apply { moveTo(hub.x, hub.y); quadraticTo(bend.x, bend.y, tip.x, tip.y) }, ink, style = Stroke(0.045f * u, cap = StrokeCap.Round))
            }
        }
    }

    // ---- Forest: a big leaf among pines ----

    private fun pines() {
        for (k in 0 until 6) {
            val x = listOf(-0.86f, -0.66f, -0.40f, 0.44f, 0.70f, 0.88f)[k]
            val h = listOf(1.15f, 1.55f, 1.75f, 1.80f, 1.50f, 1.05f)[k]
            val hue = if (k % 2 == 0) Color(0xFF1E5A38) else Color(0xFF2E7A48)
            box(x, 0.90f, 0.05f, 0.14f, Color(0xFF6B4527))
            for (j in 0 until 4) {
                val w = 0.26f - j * 0.05f
                val y = 0.85f - h * (j / 4.6f)
                val sway = 0.014f * j * sin(t * 1.3f + k)
                shape(hue, x - w + sway, y, x + w + sway, y, x + sway * 2f, y - h * 0.36f)
            }
        }
        val leaf = RoundedCornerShape(topStartPercent = 78, topEndPercent = 6, bottomEndPercent = 78, bottomStartPercent = 6)
        outline(leaf, 0f, 0f, 1.40f, 1.48f, Color(0xFF79C65C), 0f, fill = true)
        for (k in 0 until 5) { line(-0.64f + k * 0.03f, 0.66f - k * 0.20f, -0.52f, 0.48f - k * 0.20f, 0.012f, Color(0xFF3C8F4A)); line(0.64f - k * 0.03f, -0.66f + k * 0.20f, 0.52f, -0.48f + k * 0.20f, 0.012f, Color(0xFF3C8F4A)) }
    }

    private fun fireflies() {
        line(-0.70f, 0.74f, -0.88f, 0.94f, 0.045f, Color(0xFF3C8F4A))
        for (k in 0 until 11) {
            val x = sin(k * 2.7f + t * 0.35f) * 0.90f; val y = cos(k * 1.9f + t * 0.28f) * 0.86f
            val shine = wave(2.6f, k * 1.9f)
            glow(x, y, 0.09f, Color(0xFFFFF3A0), 0.7f * shine); dot(x, y, 0.017f, Color(0xFFFFF7C2), 0.3f + 0.7f * shine)
        }
    }

    // ---- Winter: a snow globe ----

    private fun globeBase() {
        dot(0f, -0.18f, 0.74f, Color(0xFFBFE0FA), 0.65f)
        shape(Color(0xFF7A4326), -0.52f, 0.46f, 0.52f, 0.46f, 0.72f, 0.94f, -0.72f, 0.94f)
        shape(Color(0xFFD83A4A), -0.60f, 0.64f, 0.60f, 0.64f, 0.65f, 0.76f, -0.65f, 0.76f)
        box(0f, 0.93f, 1.56f, 0.07f, Color(0xFF5B2F19), 0.03f)
    }

    private fun snow() {
        val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(p(0f, -0.18f), 0.70f * u)) }
        d.drawContext.canvas.save()
        d.drawContext.canvas.clipPath(clip)
        d.drawOval(Color.White, p(-0.90f, 0.30f), Size(1.8f * u, 0.6f * u))
        for (k in 0 until 3) {
            val x = listOf(-0.44f, -0.26f, 0.42f)[k]
            for (j in 0 until 3) shape(Color(0xFF3E8F63), x - 0.12f + 0.03f * j, 0.38f - 0.10f * j, x + 0.12f - 0.03f * j, 0.38f - 0.10f * j, x, 0.22f - 0.10f * j)
        }
        // Ringing shakes the globe: the snow falls faster and drifts wider.
        for (k in 0 until 34) {
            val life = (t * (0.16f + 0.05f * (k % 3)) + k * 0.147f) % 1f
            dot(sin(k * 2.1f) * 0.64f + (0.03f + 0.05f * e) * sin(t * 2.2f + k), -0.88f + 1.36f * life, 0.012f + 0.007f * (k % 3), Color.White)
        }
        d.drawContext.canvas.restore()
        d.drawArc(Color.White, 196f, 58f, false, p(-0.60f, -0.78f), Size(1.2f * u, 1.2f * u), alpha = 0.9f, style = Stroke(0.045f * u, cap = StrokeCap.Round))
    }

    // ---- Cassette: the picture on a tape's label ----

    private fun tape() {
        box(0f, 0f, 1.92f, 1.44f, Color(0xFF2F2A26), 0.10f)
        box(0f, -0.08f, 1.68f, 1.16f, Color(0xFFF3E6D0), 0.05f)
        listOf(Color(0xFFE8622C), Color(0xFFF0A93B), Color(0xFF3B7EA8)).forEachIndexed { k, hue -> box(0f, 0.285f + k * 0.05f, 1.68f, 0.05f, hue) }
        box(0f, 0.34f, 0.98f, 0.27f, Color(0xFF2F2A26), 0.13f)
        for (side in listOf(-1f, 1f)) {
            dot(side * 0.32f, 0.34f, 0.105f, Color(0xFFF3E6D0)); dot(side * 0.32f, 0.34f, 0.055f, Color(0xFF2F2A26))
            for (k in 0 until 6) { val a = t * 2.4f + k * 60f * RAD; line(side * 0.32f + cos(a) * 0.055f, 0.34f + sin(a) * 0.055f, side * 0.32f + cos(a) * 0.082f, 0.34f + sin(a) * 0.082f, 0.024f, Color(0xFF2F2A26)) }
        }
        for (k in 0 until 7) box(-0.12f + k * 0.04f, 0.34f, 0.018f, 0.03f + 0.13f * level(k * 3), Color(0xFFE8622C), 0.005f)
        shape(Color(0xFF45403A), -0.56f, 0.72f, -0.48f, 0.55f, 0.48f, 0.55f, 0.56f, 0.72f)
        for (x in listOf(-0.87f, 0.87f)) for (y in listOf(-0.63f, 0.63f)) dot(x, y, 0.028f, Color(0xFF9A9088))
    }

    // ---- Rock: a guitar pick, shaking strings and lightning ----

    private fun bolts() {
        glow(0f, 0f, 1f, Color(0xFFE5202B), 0.40f + 0.35f * beat * e)
        for (k in 0 until 6) {
            val y = -0.55f + k * 0.22f
            val shake = (0.004f + 0.028f * e) * sin(t * 38f + k * 2f)
            val path = Path().apply { p(-1f, y).let { moveTo(it.x, it.y) }; val m = p(0f, y + shake * 3f); val q = p(1f, y); quadraticTo(m.x, m.y, q.x, q.y) }
            d.drawPath(path, Color(0xFFB8B8C2), 0.75f, Stroke((0.010f + 0.003f * k) * u))
        }
        for (side in listOf(-1f, 1f)) {
            val hit = level(if (side > 0) 4 else 1)
            val x = side * 0.80f
            val hue = lerp(Color(0xFFE5202B), Color(0xFFFFB627), hit)
            shape(hue, x + 0.06f, -0.78f, x - 0.15f, 0.04f, x - 0.01f, 0.02f, x - 0.09f, 0.74f, x + 0.16f, -0.14f, x + 0.02f, -0.11f, x + 0.15f, -0.78f, alpha = 0.55f + 0.45f * hit)
        }
    }

    // ---- Graffiti: a paste-up on a sprayed wall ----

    private val paint = listOf(Color(0xFFFF3DA5), Color(0xFF2EE6A6), Color(0xFFFFD43B), Color(0xFF3FA9FF))

    private fun wall() {
        val spots = listOf(-0.70f to -0.42f, 0.70f to -0.50f, 0.76f to 0.34f, -0.72f to 0.40f, 0.10f to 0.70f)
        spots.forEachIndexed { k, (x, y) ->
            val s = 0.25f * (1f + 0.16f * level(k * 3) * e)
            val hue = paint[k % 4]
            for (i in 0 until 9) { val a = i * 0.7f + k; dot(x + cos(a) * s * 0.62f, y + sin(a) * s * 0.62f, s * (0.34f + 0.12f * abs(sin(k * 3f + i * 1.7f))), hue); dot(x + cos(a) * s * 1.35f, y + sin(a) * s * 1.35f, 0.014f + 0.008f * (i % 3), hue) }
            dot(x, y, s * 0.72f, hue)
            val drip = 0.14f + 0.24f * ((t * 0.14f + k * 0.31f) % 1f)
            line(x + 0.05f, y, x + 0.05f, minOf(y + s + drip, 0.96f), 0.045f, hue); line(x - 0.08f, y, x - 0.08f, minOf(y + s + drip * 0.5f, 0.96f), 0.035f, hue)
        }
        box(0f, 0.06f, 1.28f, 1.28f, Color.White, 0.02f)
    }

    private fun tapeAndCrown() {
        for ((x, y, a) in listOf(Triple(-0.60f, -0.54f, -42f), Triple(0.60f, -0.54f, 42f), Triple(-0.60f, 0.66f, 42f), Triple(0.60f, 0.66f, -42f))) {
            d.rotate(a, p(x, y)) { box(x, y, 0.32f, 0.11f, Color(0xFFFFE27A), 0.01f, 0.88f) }
        }
        // A sprayed crown that bounces on the beat.
        val y = -0.72f - 0.04f * beat * (0.3f + 0.7f * e)
        val crown = floatArrayOf(-0.24f, y + 0.18f, -0.30f, y - 0.10f, -0.12f, y + 0.02f, 0f, y - 0.18f, 0.12f, y + 0.02f, 0.30f, y - 0.10f, 0.24f, y + 0.18f)
        shape(Color(0xFFFFD43B), *crown, stroke = 0.055f)
    }

    // ---- Kawaii: a kitten's face ----

    private fun catEars() {
        val fur = Color(0xFFFFB3CB); val inner = Color(0xFFFFE1EA)
        val twitch = 0.03f * sin(t * 5f) * e
        for (side in listOf(-1f, 1f)) {
            val ear = floatArrayOf(side * 0.68f, 0.06f, side * (0.64f + twitch), -0.70f, side * 0.10f, -0.36f)
            shape(fur, *ear); shape(fur, *ear, stroke = 0.12f)
            shape(inner, side * 0.56f, -0.16f, side * (0.55f + twitch), -0.52f, side * 0.26f, -0.32f)
            for (k in -1..1) line(side * 0.76f, 0.22f + k * 0.10f, side * 0.97f, 0.20f + k * 0.15f + twitch, 0.018f, Color(0xFFE88BAA))
        }
        outline(RoundedCornerShape(46), 0f, 0.16f, 1.52f, 1.36f, fur, 0f, fill = true)
    }

    private fun hearts() {
        // The bow by one ear.
        val x = 0.42f; val y = -0.46f
        shape(Color(0xFFFF5C8D), x, y, x - 0.17f, y - 0.12f, x - 0.17f, y + 0.12f); shape(Color(0xFFFF5C8D), x, y, x + 0.17f, y - 0.12f, x + 0.17f, y + 0.12f)
        dot(x, y, 0.055f, Color(0xFFFFD1DF))
        for (k in 0 until 7) {
            val life = (t * 0.2f + k * 0.143f) % 1f
            heart((if (k % 2 == 0) -1f else 1f) * (0.84f + 0.05f * (k % 3)) + 0.04f * sin(t * 2f + k), 0.92f - 1.8f * life, 0.045f + 0.02f * (k % 3), if (k % 2 == 0) Color(0xFFFF7FA8) else Color(0xFFC3A1FF), sin(life * PI.toFloat()))
        }
    }

    // ---- Western: a wanted poster swinging on its nail ----

    private fun poster() {
        val paper = Color(0xFFE9CF9C); val ink = Color(0xFF4A2D16)
        box(0.03f, 0.03f, 1.34f, 1.84f, Color.Black, 0.01f, 0.35f)
        shape(paper, -0.67f, -0.90f, -0.20f, -0.92f, 0.30f, -0.89f, 0.67f, -0.92f, 0.66f, -0.30f, 0.68f, 0.30f, 0.66f, 0.91f, 0.22f, 0.89f, -0.24f, 0.92f, -0.67f, 0.90f, -0.65f, 0.30f, -0.67f, -0.30f)
        letters("WANTED", 0f, -0.67f, 0.140f, 0.22f, ink)
        line(-0.54f, -0.52f, 0.54f, -0.52f, 0.014f, ink)
        frame(0f, 0.02f, 1.02f, 0.96f, ink, 0.01f, 0.03f)
        letters("REWARD", 0f, 0.66f, 0.105f, 0.13f, ink)
        for (k in 0 until 5) star(-0.40f + k * 0.20f, 0.81f, 0.052f * (1f + 0.25f * level(k * 3) * e), ink)
    }

    private fun star(x: Float, y: Float, s: Float, color: Color) {
        val xy = FloatArray(20)
        for (k in 0 until 10) { val r = if (k % 2 == 0) s else s * 0.42f; val a = (k * 36f - 90f) * RAD; xy[k * 2] = x + cos(a) * r; xy[k * 2 + 1] = y + sin(a) * r }
        shape(color, *xy)
    }

    /** Woodblock capitals drawn as strokes, so the poster needs no font. */
    private fun letters(word: String, x: Float, y: Float, w: Float, h: Float, color: Color) {
        val gap = w * 1.36f
        word.forEachIndexed { i, ch ->
            val left = x + (i - (word.length - 1) / 2f) * gap - w / 2f; val top = y - h / 2f
            val strokes = when (ch) {
                'W' -> "0,0 .25,1 .5,.35 .75,1 1,0"
                'A' -> "0,1 .5,0 1,1|.2,.65 .8,.65"
                'N' -> "0,1 0,0 1,1 1,0"
                'T' -> "0,0 1,0|.5,0 .5,1"
                'E' -> "1,0 0,0 0,1 1,1|0,.5 .8,.5"
                'D' -> "0,0 0,1 .6,1 1,.7 1,.3 .6,0 0,0"
                else -> "0,1 0,0 .8,0 1,.25 .8,.5 0,.5|.5,.5 1,1"
            }
            strokes.split('|').forEach { stroke ->
                val path = Path()
                stroke.split(' ').forEachIndexed { n, xy ->
                    val (a, b) = xy.split(',').map { it.toFloat() }
                    val o = p(left + a * w, top + b * h)
                    if (n == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
                }
                d.drawPath(path, color, style = Stroke(w * 0.22f * u, cap = StrokeCap.Butt, join = StrokeJoin.Bevel))
            }
        }
    }

    private fun nail() { dot(0.01f, -0.835f, 0.040f, Color.Black, 0.4f); dot(0f, -0.85f, 0.036f, Color(0xFF9A9AA2)); dot(-0.01f, -0.86f, 0.012f, Color.White) }

    // ---- Classical: a gilt picture hanging in a concert hall ----

    private val gilt = Color(0xFFD9B25F)
    private val pale = Color(0xFFF6E3B0)

    private fun gallery() {
        for (k in 0 until 5) {
            val path = Path()
            for (i in 0..40) { val x = -1f + i / 20f; val o = p(x, -0.16f + k * 0.10f + 0.05f * sin(x * 4f + t * 1.4f)); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
            d.drawPath(path, gilt, 0.55f, Stroke(0.009f * u))
        }
        for (k in 0 until 8) {
            val life = (t * 0.13f + k * 0.125f) % 1f
            val x = (if (k % 2 == 0) -1f else 1f) * (0.80f + 0.10f * sin(k * 2f + t)); val y = 0.88f - 1.7f * life
            val alpha = sin(life * PI.toFloat())
            petal(x, y, 0.052f, -20f, pale, alpha); line(x + 0.045f, y, x + 0.045f, y - 0.20f, 0.016f, pale, alpha); line(x + 0.045f, y - 0.20f, x + 0.12f, y - 0.13f, 0.020f, pale, alpha)
        }
        line(0f, -0.97f, -0.44f, -0.66f, 0.014f, gilt); line(0f, -0.97f, 0.44f, -0.66f, 0.014f, gilt)
        box(0f, 0.06f, 1.32f, 1.52f, Color(0xFF8C6A2C), 0.03f); box(0f, 0.06f, 1.24f, 1.44f, gilt, 0.02f); box(0f, 0.06f, 1.08f, 1.28f, Color(0xFF8C6A2C), 0.01f)
        for (k in 0 until 9) for (side in listOf(-0.58f, 0.58f)) dot(side, -0.50f + k * 0.14f, 0.022f, pale)
        for (k in 0 until 7) for (y in listOf(-0.62f, 0.74f)) dot(-0.42f + k * 0.14f, y, 0.022f, pale)
        for (x in listOf(-0.62f, 0.62f)) for (y in listOf(-0.66f, 0.78f)) { for (q in 0 until 6) dot(x + cos(q * 60f * RAD) * 0.065f, y + sin(q * 60f * RAD) * 0.065f, 0.042f, gilt); dot(x, y, 0.045f, pale) }
        dot(0f, -0.97f, 0.03f, pale)
    }

    /** A glint of light that crosses the frame. */
    private fun frameSheen() {
        val f = (t * 0.4f) % 1.6f
        if (f < 1f) { glow(-0.60f + 1.2f * f, -0.66f, 0.14f, Color.White, 0.9f * sin(f * PI.toFloat())); glow(0.60f - 1.2f * f, 0.78f, 0.14f, Color.White, 0.9f * sin(f * PI.toFloat())) }
    }

    private companion object { const val RAD = (PI / 180.0).toFloat() }
}
