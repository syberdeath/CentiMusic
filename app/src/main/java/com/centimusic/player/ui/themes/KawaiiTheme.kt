package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Kawaii Pastel: candy pink, mint and lavender, clouds, rainbows and sparkles. */
object Kw {
    val Blush = Color(0xFFFFF1F6)
    val Card = Color(0xFFFFFFFF)
    val Raised = Color(0xFFFFE3EE)
    val Ink = Color(0xFF4A3A5C)
    val Muted = Color(0xFF7C6A8C)
    val Faint = Color(0xFF8C7C9A)
    val Line = Color(0xFFF6D6E3)
    val Pink = Color(0xFFFF6FAE)
    val Mint = Color(0xFF6FD6B8)
    val Lilac = Color(0xFFB49CFF)
    val Lemon = Color(0xFFFFE07A)
    val Sky = Color(0xFF9FD8FF)
}

private val Rainbow = listOf(Color(0xFFFF9EB5), Color(0xFFFFC48A), Color(0xFFFFE07A), Color(0xFFA8E6B5), Color(0xFF9FD8FF), Color(0xFFC8B4FF))

/** A pastel rainbow arch centred on [c]. */
fun DrawScope.kawaiiRainbow(c: Offset, r: Float, band: Float, alpha: Float = 1f) {
    Rainbow.forEachIndexed { i, col ->
        val rr = r - i * band
        drawArc(col, 180f, 180f, false, Offset(c.x - rr, c.y - rr), Size(rr * 2f, rr * 2f), alpha = alpha, style = Stroke(band))
    }
}

/** A fluffy cloud with an optional sleepy face. */
fun DrawScope.kawaiiCloud(c: Offset, w: Float, face: Boolean = false, color: Color = Color.White, blink: Boolean = false) {
    drawPath(cloudPath(c, w), Kw.Lilac, alpha = 0.2f, style = Stroke(w * 0.05f))
    drawPath(cloudPath(c, w), color)
    if (face) {
        val ey = c.y - w * 0.14f
        if (blink) {
            drawLine(Kw.Ink, Offset(c.x - w * 0.12f, ey), Offset(c.x - w * 0.06f, ey), w * 0.025f, StrokeCap.Round)
            drawLine(Kw.Ink, Offset(c.x + w * 0.06f, ey), Offset(c.x + w * 0.12f, ey), w * 0.025f, StrokeCap.Round)
        } else {
            drawCircle(Kw.Ink, w * 0.03f, Offset(c.x - w * 0.09f, ey))
            drawCircle(Kw.Ink, w * 0.03f, Offset(c.x + w * 0.09f, ey))
            drawCircle(Color.White, w * 0.01f, Offset(c.x - w * 0.08f, ey - w * 0.012f))
            drawCircle(Color.White, w * 0.01f, Offset(c.x + w * 0.1f, ey - w * 0.012f))
        }
        drawArc(Kw.Ink, 20f, 140f, false, Offset(c.x - w * 0.04f, ey + w * 0.02f), Size(w * 0.08f, w * 0.05f), style = Stroke(w * 0.02f, cap = StrokeCap.Round))
        drawCircle(Kw.Pink, w * 0.035f, Offset(c.x - w * 0.17f, ey + w * 0.05f), alpha = 0.55f)
        drawCircle(Kw.Pink, w * 0.035f, Offset(c.x + w * 0.17f, ey + w * 0.05f), alpha = 0.55f)
    }
}

/** Candy sky: a rainbow, clouds, floating hearts and sparkles. */
fun DrawScope.drawKawaiiSky(t: Float, level: Float, rainbowAt: Offset? = null, rainbowR: Float = 0f) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE0EE), Color(0xFFF3E6FF), Color(0xFFE3F4FF))))
    rainbowAt?.let { kawaiiRainbow(it, rainbowR * (1f + 0.04f * level), rainbowR * 0.09f) }
    for (k in 0 until 4) {
        val x = (w * (0.1f + 0.3f * k) + t * 6f * density * (1 + k % 2)) % (w * 1.2f) - w * 0.1f
        kawaiiCloud(Offset(x, h * (0.3f + 0.16f * (k % 3))), w * (0.18f + 0.06f * (k % 2)))
    }
    for (k in 0 until 10) {
        val life = (srnd(k, 1) + t * 0.05f) % 1f
        val c = Offset(w * srnd(k, 2) + sin(t + k) * 6f * density, h * (1f - life))
        if (k % 2 == 0) drawPath(heartPath(c, (4f + 3f * srnd(k, 3)) * density), listOf(Kw.Pink, Kw.Lilac, Kw.Mint)[k % 3], alpha = 0.7f * (1f - life))
        else twinkle(c, (5f + 3f * srnd(k, 4)) * density, Kw.Lemon, 0.9f * (0.5f + 0.5f * sin(t * 3f + k)))
    }
}

object KawaiiTheme : SceneTheme(
    mode = ThemeMode.KAWAII,
    kitTheme = KitThemeMode.KAWAII,
    c = SceneColors(
        isDark = false, bg = Kw.Blush, card = Kw.Card, raised = Kw.Raised, ink = Kw.Ink, muted = Kw.Muted, faint = Kw.Faint,
        line = Kw.Line, accent = Kw.Pink, onAccent = Color.White, accent2 = Kw.Mint, accent3 = Kw.Lilac,
    ),
    display = FontFamily(Font(R.font.baloo_bold, FontWeight.Bold), Font(R.font.baloo_extrabold, FontWeight.ExtraBold)),
    body = FontFamily(Font(R.font.nunito_regular, FontWeight.Normal), Font(R.font.nunito_semibold, FontWeight.SemiBold), Font(R.font.nunito_bold, FontWeight.Bold)),
    cardCorner = 24.dp,
    thumbRatio = 0.34f,
) {
    override val tagline = "Sending you " to "good vibes ♡"
    override val npTitle = "Now playing ♡"
    override val upNextLabel = "Next up ♡"

    override val aboutTagline = "Tiny app, big feelings."
    override val quote = "\u201CKeep your face always toward the sunshine.\u201D"
    override val quoteBy = "WALT WHITMAN"

    override fun DrawScope.backdrop() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE9F2), Kw.Blush, Color(0xFFF4EEFF))))
        // Polka dots.
        val step = 28f * density
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = if (row % 2 == 0) 0f else step / 2f
            while (x < size.width) { drawCircle(Kw.Pink, 2f * density, Offset(x, y), alpha = 0.12f); x += step }
            y += step
            row++
        }
    }

    override fun DrawScope.hero(t: Float, level: Float) =
        drawKawaiiSky(t, level, rainbowAt = Offset(size.width * 0.8f, size.height * 0.48f), rainbowR = size.width * 0.18f)

    override fun DrawScope.mascot(t: Float) {
        val bob = abs(sin(t * TAU_F * 0.8f))
        val blink = ((t * 0.5f) % 1f) > 0.92f
        kawaiiCloud(Offset(size.width * 0.5f, size.height * (0.8f - 0.06f * bob)), size.width * 0.9f, face = true, blink = blink)
        twinkle(Offset(size.width * 0.86f, size.height * 0.18f), size.width * 0.08f * (0.7f + 0.3f * bob), Kw.Lemon)
    }

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        if (i % 2 == 0) drawPath(heartPath(center, r * 0.8f), listOf(Kw.Pink, Kw.Lilac, Kw.Mint)[i % 3])
        else twinkle(center, r, Kw.Lemon)
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawKawaiiSky(t * 0.5f, level)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Kw.Blush), startY = size.height * 0.55f, endY = size.height * 0.75f))
    }

    // The cover sits in a cloud, with a rainbow arching over it and stars that bounce.
    override val artFraction = 0.56f
    override val artShape: Shape = RoundedCornerShape(36.dp)
    override fun artCorner(size: DpSize): Dp = 36.dp
    override val artShiftY = 0.04f
    override val haloFraction = 0.8f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        kawaiiRainbow(Offset(art.center.x, art.top + art.height * 0.12f), art.width * 0.78f, art.width * 0.045f, 0.9f)
        drawRoundRect(Color.White, Offset(art.left - 10f * density, art.top - 10f * density), Size(art.width + 20f * density, art.height + 20f * density), CornerRadius(44f * density))
        kawaiiCloud(Offset(art.left + art.width * 0.05f, art.bottom + art.height * 0.08f), art.width * 0.42f)
        kawaiiCloud(Offset(art.right - art.width * 0.05f, art.bottom + art.height * 0.06f), art.width * 0.36f)
        for (k in 0 until 4) {
            val a = (k * 90f + 45f) * kotlin.math.PI.toFloat() / 180f
            val hop = abs(sin(t * 3f + k)) * art.width * 0.04f * (0.5f + level)
            val p = Offset(art.center.x + cos(a) * art.width * 0.66f, art.center.y + sin(a) * art.width * 0.66f - hop)
            if (k % 2 == 0) twinkle(p, art.width * 0.05f, Kw.Lemon) else drawPath(heartPath(p, art.width * 0.035f), Kw.Pink)
        }
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension * 0.46f
        val beat = if (playing) 1f + 0.05f * sin(t * 6f) else 1f
        drawPath(heartPath(Offset(center.x, center.y + 3f * density), r * beat), Color(0xFFE2558F))
        drawPath(heartPath(center, r * beat), Brush.verticalGradient(listOf(Color(0xFFFF9EC8), Kw.Pink)))
        drawCircle(Color.White, r * 0.12f, Offset(center.x - r * 0.45f, center.y - r * 0.35f), alpha = 0.7f)
    }

    override val playGlyph = Color.White
    override val seekPlayed: Brush = Brush.horizontalGradient(Rainbow)
    override val seekThickness = 6.dp
    override val seekThumb = Kw.Pink
    override val upNextShape: Shape = RoundedCornerShape(24.dp)
    override val upNextBg = Color.White
    override val pulseDot = Kw.Lilac
    override val pulseAccent2 = Kw.Mint

    override fun DrawScope.navBack() {
        drawRoundRect(Color.White, Offset(0f, 0f), size, CornerRadius(24f * density))
        drawRect(Color.White, Offset(0f, size.height / 2f), Size(size.width, size.height / 2f))
        drawLine(Kw.Line, Offset(24f * density, 0f), Offset(size.width - 24f * density, 0f), 1.5f * density)
    }

    override fun DrawScope.navMark(sel: Float) {
        drawRoundRect(Kw.Pink, alpha = sel, cornerRadius = CornerRadius(size.height / 2f))
        drawPath(heartPath(Offset(size.width - 6f * density, 6f * density), 4f * density), Kw.Lemon, alpha = sel)
    }

    override fun DrawScope.splashScene() = drawKawaiiSky(1f, 0f, rainbowAt = Offset(size.width * 0.5f, size.height * 0.3f), rainbowR = size.width * 0.3f)
    override fun DrawScope.aboutScene() = drawKawaiiSky(1f, 0f, rainbowAt = Offset(size.width * 0.72f, size.height * 0.85f), rainbowR = size.height * 0.55f)
    override val aboutMascotAt = 0.26f to 0.55f
}
