package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import kotlin.math.cos
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Enchanted Forest: moss, pine shadows, glowing fireflies and red-capped mushrooms. */
object Fo {
    val Night = Color(0xFF0B1A14)
    val Card = Color(0xFF13261D)
    val Raised = Color(0xFF1B3327)
    val Ink = Color(0xFFEAF3E2)
    val Muted = Color(0xFFADC7A8)
    val Faint = Color(0xFF8AA887)
    val Line = Color(0xFF22402F)
    val Moss = Color(0xFF8CCF6E)
    val Glow = Color(0xFFF4E285)
    val Cap = Color(0xFFE5604D)
    val Bark = Color(0xFF5B3F2B)
    val Pine = Color(0xFF173A2A)
}

/** A pine silhouette standing on [base]. */
fun DrawScope.forestPine(base: Offset, h: Float, color: Color) {
    val w = h * 0.42f
    for (tier in 0 until 4) {
        val y = base.y - h * (0.18f + 0.22f * tier)
        val tw = w * (1f - 0.2f * tier)
        val p = Path().apply {
            moveTo(base.x, y - h * 0.3f)
            lineTo(base.x + tw / 2f, y)
            lineTo(base.x - tw / 2f, y)
            close()
        }
        drawPath(p, color)
    }
    drawRect(color, Offset(base.x - h * 0.03f, base.y - h * 0.2f), Size(h * 0.06f, h * 0.2f))
}

/** A spotted mushroom on [base]; [face] adds eyes and a smile. */
fun DrawScope.forestMushroom(base: Offset, r: Float, face: Boolean = false, squash: Float = 1f) {
    drawRoundRect(Color(0xFFF4EBDC), Offset(base.x - r * 0.38f, base.y - r * 1.1f * squash), Size(r * 0.76f, r * 1.1f * squash), androidx.compose.ui.geometry.CornerRadius(r * 0.3f))
    val capY = base.y - r * 1.0f * squash
    drawArc(Fo.Cap, 180f, 180f, true, Offset(base.x - r, capY - r * 0.8f), Size(r * 2f, r * 1.6f))
    drawCircle(Color.White, r * 0.16f, Offset(base.x - r * 0.45f, capY - r * 0.3f))
    drawCircle(Color.White, r * 0.12f, Offset(base.x + r * 0.15f, capY - r * 0.6f))
    drawCircle(Color.White, r * 0.14f, Offset(base.x + r * 0.55f, capY - r * 0.22f))
    if (face) {
        drawCircle(Fo.Night, r * 0.08f, Offset(base.x - r * 0.16f, base.y - r * 0.6f * squash))
        drawCircle(Fo.Night, r * 0.08f, Offset(base.x + r * 0.16f, base.y - r * 0.6f * squash))
        drawArc(Fo.Night, 20f, 140f, false, Offset(base.x - r * 0.14f, base.y - r * 0.52f * squash), Size(r * 0.28f, r * 0.18f), style = Stroke(r * 0.06f, cap = StrokeCap.Round))
        drawCircle(Fo.Cap, r * 0.07f, Offset(base.x - r * 0.28f, base.y - r * 0.46f * squash), alpha = 0.5f)
        drawCircle(Fo.Cap, r * 0.07f, Offset(base.x + r * 0.28f, base.y - r * 0.46f * squash), alpha = 0.5f)
    }
}

/** Fireflies that wander and blink. */
fun DrawScope.forestFireflies(n: Int, t: Float, level: Float, area: Rect) {
    for (k in 0 until n) {
        val x = area.left + area.width * (srnd(k, 11) + 0.05f * sin(t * (0.6f + srnd(k, 12)) + k))
        val y = area.top + area.height * (srnd(k, 13) + 0.06f * cos(t * (0.5f + srnd(k, 14)) + k * 2f))
        val blink = (0.5f + 0.5f * sin(t * (2f + 2f * srnd(k, 15)) + k)).coerceIn(0f, 1f)
        val a = (0.3f + 0.7f * blink) * (0.7f + 0.3f * level)
        drawCircle(Fo.Glow, 7f * density, Offset(x, y), alpha = 0.18f * a)
        drawCircle(Fo.Glow, 1.8f * density, Offset(x, y), alpha = a)
    }
}

/** Night forest: layered pines, moonlight, mushrooms and fireflies over a mossy floor at [floor]. */
fun DrawScope.drawForestScene(floor: Float, t: Float, level: Float, mushrooms: Boolean = true, moon: Offset? = null) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1F2A), Color(0xFF12322A), Color(0xFF1C4433)), endY = floor))
    moon?.let {
        drawCircle(Brush.radialGradient(listOf(Fo.Glow.copy(alpha = 0.25f), Color.Transparent), it, w * 0.3f), w * 0.3f, it)
        drawCircle(Color(0xFFF6F0D2), w * 0.065f, it)
        drawCircle(Color(0xFFE8DFB6), w * 0.016f, Offset(it.x - w * 0.02f, it.y + w * 0.012f))
    }
    for (layer in 0 until 3) {
        val col = listOf(Color(0xFF1E4A3A), Color(0xFF15372B), Color(0xFF0C241B))[layer]
        val n = 7 + layer * 2
        for (k in 0 until n) {
            val x = w * ((k + 0.5f * srnd(k, 20 + layer)) / (n - 1))
            forestPine(Offset(x, floor + h * 0.02f * layer), h * (0.32f + 0.1f * layer) * (0.75f + 0.4f * srnd(k, 30 + layer)), col)
        }
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xFF214A2E), Fo.Night), floor, h), Offset(0f, floor), Size(w, h - floor))
    // Light shafts.
    for (k in 0 until 3) {
        val x = w * (0.2f + 0.3f * k)
        val p = Path().apply { moveTo(x, 0f); lineTo(x + w * 0.06f, 0f); lineTo(x + w * 0.2f, floor); lineTo(x + w * 0.08f, floor); close() }
        drawPath(p, Brush.verticalGradient(listOf(Fo.Glow.copy(alpha = 0.08f), Color.Transparent), 0f, floor))
    }
    if (mushrooms) {
        forestMushroom(Offset(w * 0.86f, floor + h * 0.04f), w * 0.045f)
        forestMushroom(Offset(w * 0.93f, floor + h * 0.05f), w * 0.03f)
        forestMushroom(Offset(w * 0.1f, floor + h * 0.05f), w * 0.028f)
    }
    forestFireflies(22, t, level, Rect(0f, h * 0.15f, w, floor + h * 0.05f))
}

object ForestTheme : SceneTheme(
    mode = ThemeMode.FOREST,
    kitTheme = KitThemeMode.FOREST,
    c = SceneColors(
        isDark = true, bg = Fo.Night, card = Fo.Card, raised = Fo.Raised, ink = Fo.Ink, muted = Fo.Muted, faint = Fo.Faint,
        line = Fo.Line, accent = Fo.Moss, onAccent = Fo.Night, accent2 = Fo.Glow, accent3 = Fo.Cap,
    ),
    display = FontFamily(Font(R.font.lora_semibold, FontWeight.SemiBold), Font(R.font.lora_bold, FontWeight.Bold)),
    body = FontFamily(Font(R.font.nunito_regular, FontWeight.Normal), Font(R.font.nunito_semibold, FontWeight.SemiBold), Font(R.font.nunito_bold, FontWeight.Bold)),
    cardCorner = 20.dp,
    thumbRatio = 0.3f,
) {
    override val tagline = "Follow the fireflies and " to "listen"
    override val npTitle = "Deep in the woods"
    override val upNextLabel = "Down the path"

    override val aboutTagline = "Music that grows on you."
    override val quote = "\u201CLook deep into nature, and then you will understand everything better.\u201D"
    override val quoteBy = "ALBERT EINSTEIN"

    override fun DrawScope.backdrop() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0E2420), Fo.Night, Color(0xFF0A1711))))
        val glow = Offset(size.width * 0.15f, size.height * 0.05f)
        drawCircle(Brush.radialGradient(listOf(Fo.Glow.copy(alpha = 0.1f), Color.Transparent), glow, size.width * 0.8f), size.width * 0.8f, glow)
        for (k in 0 until 9) forestPine(Offset(size.width * (k / 8f), size.height * 1.01f), size.height * (0.1f + 0.06f * srnd(k, 3)), Color(0xFF10281E))
        forestFireflies(10, 1f, 0f, Rect(0f, 0f, size.width, size.height))
    }

    override fun DrawScope.hero(t: Float, level: Float) =
        drawForestScene(size.height * 0.78f, t, level, moon = Offset(size.width * 0.8f, size.height * 0.28f))

    override fun DrawScope.mascot(t: Float) {
        val bob = kotlin.math.abs(sin(t * TAU_F * 0.8f))
        forestMushroom(Offset(size.width * 0.5f, size.height * 0.92f - bob * size.height * 0.06f), size.width * 0.34f, face = true, squash = 0.92f + 0.08f * bob)
        drawCircle(Fo.Glow, size.width * 0.04f, Offset(size.width * (0.15f + 0.05f * sin(t * 3f)), size.height * 0.2f), alpha = 0.5f + 0.5f * sin(t * 5f))
    }

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        if (i % 3 == 0) {
            drawCircle(Fo.Glow, r * 1.4f, center, alpha = 0.25f)
            drawCircle(Fo.Glow, r * 0.45f, center)
        } else {
            leaf(center, r * 2f, if (i % 3 == 1) Fo.Moss else Color(0xFFD9A441), i * 47f)
        }
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawForestScene(size.height * 0.62f, t * 0.6f, level, mushrooms = false, moon = Offset(size.width * 0.82f, size.height * 0.1f))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Fo.Night), startY = size.height * 0.58f, endY = size.height * 0.8f))
    }

    // The cover sits in a hollow tree trunk.
    override val artFraction = 0.58f
    override val artShape: Shape = CircleShape
    override val haloFraction = 0.82f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        val c = art.center
        val r = art.width / 2f
        drawCircle(Color.Black, r * 1.24f, Offset(c.x, c.y + 6f * density), alpha = 0.35f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8A6243), Fo.Bark, Color(0xFF3A2719)), c, r * 1.24f), r * 1.22f, c)
        // Wood grain rings.
        for (k in 0 until 4) drawCircle(Color(0xFF3A2719), r * (1.04f + 0.045f * k), c, alpha = 0.6f, style = Stroke((1f + k * 0.2f) * density))
        // Moss on top and a little mushroom on the rim.
        for (k in 0 until 9) {
            val a = (-150f + k * 15f) * kotlin.math.PI.toFloat() / 180f
            drawCircle(Fo.Moss, r * (0.07f + 0.03f * srnd(k, 5)), Offset(c.x + cos(a) * r * 1.18f, c.y + sin(a) * r * 1.18f), alpha = 0.85f)
        }
        forestMushroom(Offset(c.x + r * 0.95f, c.y + r * 0.95f), r * 0.16f)
        forestFireflies(10, t, level, Rect(c.x - r * 1.6f, c.y - r * 1.6f, c.x + r * 1.6f, c.y + r * 1.6f))
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f)), center, size.width / 2f))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension / 2f
        drawCircle(Fo.Glow, r, alpha = 0.18f + (if (playing) 0.12f * (0.5f + 0.5f * sin(t * 4f)) else 0f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB4E58F), Fo.Moss, Color(0xFF4F8A3A)), Offset(center.x - r * 0.2f, center.y - r * 0.2f), r), r * 0.82f)
        leaf(Offset(center.x + r * 0.5f, center.y - r * 0.62f), r * 0.5f, Color(0xFF4F8A3A), -40f)
    }

    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Fo.Moss, Fo.Glow))
    override val upNextShape: Shape = RoundedCornerShape(20.dp)

    override fun DrawScope.navBack() {
        drawRect(Fo.Card)
        for (k in 0 until 16) {
            val x = size.width * (k + 0.5f) / 16f
            leaf(Offset(x, 1f * density), 9f * density, Fo.Moss, if (k % 2 == 0) -20f else 200f, alpha = 0.55f)
        }
    }

    override fun DrawScope.navMark(sel: Float) {
        drawCircle(Fo.Glow, size.height * 0.75f, alpha = 0.18f * sel)
        drawRoundRect(Fo.Moss, alpha = sel, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f))
    }

    override fun DrawScope.splashScene() = drawForestScene(size.height * 0.36f, 1f, 0f, moon = Offset(size.width * 0.5f, size.height * 0.14f))
    override fun DrawScope.aboutScene() = drawForestScene(size.height * 0.85f, 1f, 0f, moon = Offset(size.width * 0.75f, size.height * 0.3f))
}
