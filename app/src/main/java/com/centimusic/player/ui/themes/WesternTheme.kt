package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.player.NowPlayingModel
import kotlin.math.cos
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Desert Western: dusk over red mesas, saguaros, old wood and wanted-poster paper. */
object Ws {
    val Dusk = Color(0xFF24150F)
    val Card = Color(0xFF331F16)
    val Raised = Color(0xFF42291D)
    val Ink = Color(0xFFF6E7C8)
    val Muted = Color(0xFFCDB592)
    val Faint = Color(0xFFAE9675)
    val Line = Color(0xFF4A3022)
    val Orange = Color(0xFFE5803A)
    val Gold = Color(0xFFF2C14E)
    val Cactus = Color(0xFF6E9B53)
    val Paper = Color(0xFFEAD7AE)
    val Mesa = Color(0xFF8E3B24)
}

/** A saguaro on [base]. */
fun DrawScope.westernCactus(base: Offset, h: Float, color: Color) {
    val tw = h * 0.16f
    drawRoundRect(color, Offset(base.x - tw / 2f, base.y - h), Size(tw, h), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x - tw * 1.9f, base.y - h * 0.62f), Size(tw * 0.9f, h * 0.3f), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x - tw * 1.9f, base.y - h * 0.4f), Size(tw * 1.6f, tw * 0.8f), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x + tw * 1.0f, base.y - h * 0.78f), Size(tw * 0.9f, h * 0.36f), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x + tw * 0.3f, base.y - h * 0.48f), Size(tw * 1.6f, tw * 0.8f), CornerRadius(tw / 2f))
}

/** A sheriff's star badge. */
fun DrawScope.westernStar(c: Offset, r: Float, spin: Float = 0f) {
    rotate(spin, c) {
        drawPath(starPath(c, r, r * 0.5f, 6, -90f), Ws.Gold)
        for (k in 0 until 6) {
            val a = (-90f + k * 60f) * kotlin.math.PI.toFloat() / 180f
            drawCircle(Ws.Gold, r * 0.13f, Offset(c.x + cos(a) * r, c.y + sin(a) * r))
        }
        drawCircle(Color(0xFFB8862E), r * 0.36f, c, style = Stroke(r * 0.08f))
    }
}

/** A tumbleweed rolling at [c]. */
fun DrawScope.westernTumbleweed(c: Offset, r: Float, spin: Float) {
    rotate(spin, c) {
        for (k in 0 until 7) {
            val a = k * 51f
            rotate(a, c) { drawOval(Color(0xFFB08A5A), Offset(c.x - r, c.y - r * 0.55f), Size(r * 2f, r * 1.1f), alpha = 0.8f, style = Stroke(1.2f * density)) }
        }
    }
}

/** Desert dusk: banded sky, a low sun, mesas, cacti and a tumbleweed on the ground at [ground]. */
fun DrawScope.drawWesternScene(ground: Float, t: Float, level: Float, sun: Offset? = null, sunR: Float = 0f, weed: Boolean = true, header: Boolean = false) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A1530), Color(0xFF7A2E3A), Color(0xFFE0703A), Color(0xFFF4B860)), endY = ground))
    sun?.let {
        drawCircle(Brush.radialGradient(listOf(Ws.Gold.copy(alpha = 0.5f + 0.2f * level), Color.Transparent), it, sunR * 2.6f), sunR * 2.6f, it)
        drawCircle(Color(0xFFFFE3A0), sunR, it)
    }
    // Two layers of mesas.
    val far = Path().apply {
        moveTo(0f, ground); lineTo(0f, ground - h * 0.12f); lineTo(w * 0.12f, ground - h * 0.12f); lineTo(w * 0.16f, ground - h * 0.05f)
        lineTo(w * 0.44f, ground - h * 0.05f); lineTo(w * 0.48f, ground - h * 0.17f); lineTo(w * 0.64f, ground - h * 0.17f); lineTo(w * 0.69f, ground - h * 0.04f)
        lineTo(w, ground - h * 0.04f); lineTo(w, ground); close()
    }
    drawPath(far, Color(0xFFA9503A), alpha = 0.85f)
    val near = Path().apply {
        moveTo(0f, ground); lineTo(w * 0.62f, ground); lineTo(w * 0.66f, ground - h * 0.1f); lineTo(w * 0.9f, ground - h * 0.1f); lineTo(w * 0.94f, ground); lineTo(w, ground); close()
    }
    drawPath(near, Ws.Mesa)
    drawRect(Brush.verticalGradient(listOf(Color(0xFFC6773E), Color(0xFF5A2E1A)), ground, h), Offset(0f, ground), Size(w, h - ground))
    if (header) {
        // The greeting sits bottom left, so the cacti stand on the right.
        westernCactus(Offset(w * 0.9f, ground + h * 0.02f), h * 0.26f, Color(0xFF2E2014))
        westernCactus(Offset(w * 0.75f, ground + h * 0.03f), h * 0.14f, Color(0xFF2E2014))
    } else {
        westernCactus(Offset(w * 0.12f, ground + h * 0.02f), h * 0.3f, Color(0xFF2E2014))
        westernCactus(Offset(w * 0.93f, ground + h * 0.03f), h * 0.2f, Color(0xFF2E2014))
    }
    // Heat shimmer lines.
    for (k in 0 until 3) {
        val y = ground + h * (0.04f + 0.03f * k)
        val p = Path()
        var x = 0f
        p.moveTo(0f, y)
        while (x <= w) { p.lineTo(x, y + sin(x / w * 18f + t * 3f + k) * 1.5f * density); x += 6f }
        drawPath(p, Ws.Gold, alpha = 0.2f + 0.2f * level, style = Stroke(1f * density))
    }
    if (weed) {
        val x = (t * 30f * density) % (w + 60f * density) - 30f * density
        val r = h * 0.035f
        westernTumbleweed(Offset(x, ground + h * 0.05f - kotlin.math.abs(sin(t * 3f)) * r), r, t * 200f)
    }
}

/** A cactus in a cowboy hat: the Western mascot. */
fun DrawScope.westernCactusMascot(t: Float) {
    val w = size.width
    val h = size.height
    val sway = sin(t * TAU_F * 0.8f) * 6f
    rotate(sway, Offset(w * 0.5f, h * 0.95f)) {
        westernCactus(Offset(w * 0.5f, h * 0.95f), h * 0.7f, Ws.Cactus)
        // Face.
        drawCircle(Ws.Dusk, w * 0.025f, Offset(w * 0.47f, h * 0.45f))
        drawCircle(Ws.Dusk, w * 0.025f, Offset(w * 0.53f, h * 0.45f))
        drawArc(Ws.Dusk, 20f, 140f, false, Offset(w * 0.46f, h * 0.47f), Size(w * 0.08f, h * 0.05f), style = Stroke(1.6f * density, cap = StrokeCap.Round))
        // Hat.
        drawOval(Color(0xFF8A5A33), Offset(w * 0.3f, h * 0.24f), Size(w * 0.4f, h * 0.08f))
        drawRoundRect(Color(0xFF8A5A33), Offset(w * 0.39f, h * 0.12f), Size(w * 0.22f, h * 0.15f), CornerRadius(w * 0.05f))
        drawRect(Ws.Gold, Offset(w * 0.39f, h * 0.22f), Size(w * 0.22f, h * 0.03f))
    }
}

object WesternTheme : SceneTheme(
    mode = ThemeMode.WESTERN,
    kitTheme = KitThemeMode.WESTERN,
    c = SceneColors(
        isDark = true, bg = Ws.Dusk, card = Ws.Card, raised = Ws.Raised, ink = Ws.Ink, muted = Ws.Muted, faint = Ws.Faint,
        line = Ws.Line, accent = Ws.Orange, onAccent = Ws.Dusk, accent2 = Ws.Gold, accent3 = Ws.Cactus,
    ),
    display = FontFamily(Font(R.font.rye_regular, FontWeight.Normal)),
    body = FontFamily(Font(R.font.lora_regular, FontWeight.Normal), Font(R.font.lora_semibold, FontWeight.SemiBold), Font(R.font.lora_bold, FontWeight.Bold)),
    cardCorner = 10.dp,
    thumbRatio = 0.14f,
    displayWeight = FontWeight.Normal,
    displayScale = 0.88f,
) {
    override val brandScale = 0.86f
    override val tagline = "Saddle up, " to "partner"
    override val npTitle = "Now riding"
    override val upNextLabel = "NEXT STOP"
    override fun kicker(model: NowPlayingModel) = "WANTED · TRACK ${(model.playback.queuePosition + 1).coerceAtLeast(1)}"

    override val aboutTagline = "Songs from the long road."
    override val quote = "\u201CCourage is being scared to death, but saddling up anyway.\u201D"
    override val quoteBy = "JOHN WAYNE"

    override fun DrawScope.backdrop() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3A1E22), Ws.Dusk, Color(0xFF1C100B))))
        // Wood planks, faint.
        val plank = 46f * density
        var y = 0f
        while (y < size.height) { drawLine(Color.Black, Offset(0f, y), Offset(size.width, y), 1.5f * density, alpha = 0.18f); y += plank }
        val sun = Offset(size.width * 0.85f, size.height * 0.02f)
        drawCircle(Brush.radialGradient(listOf(Ws.Orange.copy(alpha = 0.18f), Color.Transparent), sun, size.width * 0.8f), size.width * 0.8f, sun)
    }

    override fun DrawScope.hero(t: Float, level: Float) =
        drawWesternScene(size.height * 0.8f, t, level, sun = Offset(size.width * 0.78f, size.height * 0.44f), sunR = size.width * 0.09f, header = true)

    override fun DrawScope.mascot(t: Float) = westernCactusMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        if (i % 2 == 0) westernStar(center, r * 0.8f, i * 15f)
        else drawCircle(listOf(Ws.Orange, Ws.Paper)[i % 2], r * 0.35f, center)
    }

    override fun DrawScope.transition(p: Float) {
        // A dust storm blows across.
        val fade = if (p < 0.5f) p * 2f else (1f - p) * 2f
        drawRect(Color(0xFFC6773E), alpha = 0.45f * fade)
        for (k in 0 until 24) {
            val y = size.height * srnd(k, 1)
            val x = size.width * ((p * 1.8f + srnd(k, 2)) % 1.3f) - size.width * 0.15f
            drawLine(Ws.Paper, Offset(x, y), Offset(x - size.width * 0.15f, y + 2f * density), 1.5f * density, StrokeCap.Round, alpha = fade)
        }
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawWesternScene(size.height * 0.62f, t * 0.5f, level, sun = Offset(size.width * 0.5f, size.height * 0.5f), sunR = size.width * 0.18f)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Ws.Dusk), startY = size.height * 0.58f, endY = size.height * 0.76f))
    }

    // The cover is a wanted poster nailed up.
    override val artFraction = 0.52f
    override val artShape: Shape = RoundedCornerShape(2.dp)
    override fun artCorner(size: DpSize): Dp = 2.dp
    override val artShiftY = 0.03f
    override val haloFraction = 0.86f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        val padX = art.width * 0.12f
        val top = art.width * 0.26f
        val paper = Rect(art.left - padX, art.top - top, art.right + padX, art.bottom + padX * 0.9f)
        rotate(1.5f, paper.center) {
            drawRect(Color.Black, Offset(paper.left + 5f * density, paper.top + 7f * density), paper.size, alpha = 0.4f)
            drawRect(Brush.radialGradient(listOf(Color(0xFFF4E4C0), Ws.Paper, Color(0xFFC9A66E)), paper.center, paper.width * 0.8f), paper.topLeft, paper.size)
            // Burnt edges.
            drawRect(Color(0xFF7A4E26), paper.topLeft, paper.size, alpha = 0.6f, style = Stroke(3f * density))
            // "WANTED" made of thick bars (no text renderer here): a header band and stars.
            val band = Rect(paper.left + padX * 0.4f, paper.top + top * 0.18f, paper.right - padX * 0.4f, paper.top + top * 0.7f)
            drawRect(Color(0xFF3A2414), band.topLeft, band.size)
            for (k in 0 until 3) westernStar(Offset(band.left + band.width * (0.2f + 0.3f * k), band.center.y), band.height * 0.32f, t * (if (level > 0.01f) 40f else 0f))
            drawCircle(Color(0xFF7A7A7A), 3f * density, Offset(paper.center.x, paper.top + 4f * density))
        }
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        drawRect(Color(0xFF8A5A2A), alpha = 0.18f)
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF3A2414).copy(alpha = 0.45f)), center, size.width * 0.8f))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        // A revolver cylinder that turns a chamber per beat.
        val r = size.minDimension * 0.46f
        val spin = if (playing) t * 60f else 0f
        drawCircle(Color(0xFF3A2414), r, Offset(center.x, center.y + 3f * density))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF7D98A), Ws.Gold, Color(0xFF9E7424)), Offset(center.x - r * 0.3f, center.y - r * 0.3f), r * 1.4f), r)
        rotate(spin, center) {
            for (k in 0 until 6) {
                val a = (k * 60f) * kotlin.math.PI.toFloat() / 180f
                drawCircle(Color(0xFF5A3A16), r * 0.15f, Offset(center.x + cos(a) * r * 0.68f, center.y + sin(a) * r * 0.68f))
            }
        }
        drawCircle(Ws.Orange, r * 0.42f)
    }

    override val playGlyph = Ws.Dusk
    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Ws.Gold, Ws.Orange))
    override val seekThumb = Ws.Gold
    override val upNextShape: Shape = RoundedCornerShape(4.dp)
    override val pulseDot = Ws.Paper
    override val pulseAccent2 = Ws.Gold

    override fun DrawScope.navBack() {
        // A wooden boardwalk.
        drawRect(Brush.verticalGradient(listOf(Color(0xFF4A2E1E), Color(0xFF331F16))))
        var x = 0f
        var k = 0
        while (x < size.width) {
            drawLine(Color.Black, Offset(x, 0f), Offset(x, size.height), 1f * density, alpha = 0.3f)
            drawCircle(Color(0xFF8A6A4A), 1.5f * density, Offset(x + 6f * density, 6f * density))
            x += size.width / 6f
            k++
        }
        drawLine(Ws.Gold, Offset(0f, 0f), Offset(size.width, 0f), 1.5f * density, alpha = 0.6f)
    }

    override fun DrawScope.navMark(sel: Float) {
        if (sel <= 0.01f) return
        westernStar(center, size.height * 0.58f * (0.7f + 0.3f * sel))
        drawCircle(Ws.Dusk, size.height * 0.26f, alpha = 0f)
    }

    override val navIconOn = Ws.Dusk

    override fun DrawScope.splashScene() = drawWesternScene(size.height * 0.36f, 1f, 0f, sun = Offset(size.width * 0.5f, size.height * 0.22f), sunR = size.width * 0.12f)
    override fun DrawScope.aboutScene() = drawWesternScene(size.height * 0.86f, 1f, 0f, sun = Offset(size.width * 0.74f, size.height * 0.5f), sunR = size.height * 0.16f)
}
