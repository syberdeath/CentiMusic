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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.player.NowPlayingModel
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Synthwave Sunset: an 80s dusk in plum, hot pink and orange, with chrome and palms. */
object Sy {
    val Night = Color(0xFF140626)
    val Card = Color(0xFF221038)
    val Raised = Color(0xFF2E1748)
    val Ink = Color(0xFFFFF1F8)
    val Muted = Color(0xFFD7B8DA)
    val Faint = Color(0xFFAE8DB6)
    val Line = Color(0xFF3A1F55)
    val Pink = Color(0xFFFF5FA2)
    val Orange = Color(0xFFFFA24C)
    val Sun = Color(0xFFFFD36B)
    val Cyan = Color(0xFF6CF2FF)
    val Purple = Color(0xFF7A3CC8)
}

/** A palm silhouette rooted at [base]. */
fun DrawScope.synthPalm(base: Offset, h: Float, color: Color, sway: Float) {
    val top = Offset(base.x + h * 0.12f + sway * h * 0.04f, base.y - h)
    val trunk = Path().apply {
        moveTo(base.x - h * 0.025f, base.y)
        cubicTo(base.x + h * 0.02f, base.y - h * 0.4f, top.x - h * 0.06f, top.y + h * 0.3f, top.x - h * 0.012f, top.y)
        lineTo(top.x + h * 0.012f, top.y)
        cubicTo(top.x - h * 0.03f, top.y + h * 0.3f, base.x + h * 0.06f, base.y - h * 0.4f, base.x + h * 0.025f, base.y)
        close()
    }
    drawPath(trunk, color)
    for (k in 0 until 6) {
        val ang = -170f + k * 34f + sway * 6f
        rotate(ang, top) {
            val f = Path().apply {
                moveTo(top.x, top.y)
                cubicTo(top.x + h * 0.15f, top.y - h * 0.1f, top.x + h * 0.32f, top.y - h * 0.02f, top.x + h * 0.4f, top.y + h * 0.1f)
                cubicTo(top.x + h * 0.28f, top.y + h * 0.02f, top.x + h * 0.14f, top.y + h * 0.0f, top.x, top.y + h * 0.03f)
                close()
            }
            drawPath(f, color)
        }
    }
}

/** The striped sunset sun at [c]. */
fun DrawScope.synthSun(c: Offset, r: Float, level: Float, t: Float) {
    drawCircle(Brush.radialGradient(listOf(Sy.Pink.copy(alpha = 0.45f + 0.2f * level), Color.Transparent), c, r * 2.2f), r * 2.2f, c)
    clipRect(top = c.y - r, bottom = c.y + r) {
        val bands = 7
        for (i in 0 until bands) {
            val y0 = c.y - r + 2f * r * i / bands
            val gap = if (i < 2) 0f else r * 0.03f * (i - 1) * (1f + 0.3f * sin(t * 2f))
            clipRect(top = y0 + gap, bottom = y0 + 2f * r / bands) {
                drawCircle(Brush.verticalGradient(listOf(Sy.Sun, Sy.Orange, Sy.Pink), c.y - r, c.y + r), r, c)
            }
        }
    }
}

/** Plum sky, the striped sun, chrome mountains, palms and a glowing perspective grid from [horizon]. */
fun DrawScope.drawSynthScene(horizon: Float, sun: Offset, sunR: Float, t: Float, level: Float, palms: Boolean = true) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF12052A), Color(0xFF3B0F4F), Color(0xFF8A2A64), Color(0xFFE0685E)), endY = horizon))
    for (k in 0 until 30) drawCircle(Color.White, (0.6f + srnd(k, 3)) * density, Offset(w * srnd(k, 1), horizon * 0.5f * srnd(k, 2)), alpha = 0.6f * srnd(k, 4))
    synthSun(sun, sunR, level, t)
    // Mountains with a chrome rim.
    val m = Path().apply {
        moveTo(0f, horizon)
        lineTo(w * 0.08f, horizon - h * 0.06f); lineTo(w * 0.18f, horizon - h * 0.02f); lineTo(w * 0.3f, horizon - h * 0.1f)
        lineTo(w * 0.42f, horizon - h * 0.03f); lineTo(w * 0.62f, horizon - h * 0.02f); lineTo(w * 0.74f, horizon - h * 0.08f)
        lineTo(w * 0.86f, horizon - h * 0.03f); lineTo(w * 0.95f, horizon - h * 0.07f); lineTo(w, horizon - h * 0.04f); lineTo(w, horizon); close()
    }
    drawPath(m, Brush.verticalGradient(listOf(Color(0xFF3A1B5E), Color(0xFF1A0A30)), horizon - h * 0.1f, horizon))
    drawPath(m, Sy.Cyan, alpha = 0.5f, style = Stroke(1.2f * density))
    // Grid floor.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A0B3E), Sy.Night), horizon, h), Offset(0f, horizon), Size(w, h - horizon))
    val vx = w * 0.5f
    for (k in -10..10) drawLine(Sy.Pink, Offset(vx + k * w * 0.02f, horizon), Offset(vx + k * w * 0.22f, h), 1.2f * density, alpha = 0.55f)
    val scroll = (t * 0.6f) % 1f
    for (k in 0 until 10) {
        val f = ((k + scroll) / 10f)
        val y = horizon + (h - horizon) * f * f
        drawLine(Sy.Pink, Offset(0f, y), Offset(w, y), (0.8f + 1.6f * f) * density, alpha = 0.25f + 0.5f * f + 0.2f * level)
    }
    drawLine(Sy.Cyan, Offset(0f, horizon), Offset(w, horizon), 1.6f * density, alpha = 0.8f)
    if (palms) {
        synthPalm(Offset(w * 0.06f, horizon + h * 0.03f), h * 0.32f, Color(0xFF0B0318), sin(t * 1.2f))
        synthPalm(Offset(w * 0.96f, horizon + h * 0.02f), h * 0.26f, Color(0xFF0B0318), sin(t * 1.2f + 1f))
    }
}

/** A palm tree in sunglasses: the Synthwave mascot. */
fun DrawScope.synthPalmMascot(t: Float) {
    val w = size.width
    val h = size.height
    val sway = sin(t * TAU_F * 0.7f)
    drawCircle(Brush.verticalGradient(listOf(Sy.Sun, Sy.Pink)), w * 0.3f, Offset(w * 0.5f, h * 0.62f), alpha = 0.9f)
    rotate(sway * 6f, Offset(w * 0.5f, h * 0.95f)) {
        synthPalm(Offset(w * 0.46f, h * 0.95f), h * 0.78f, Color(0xFF2E1748), sway)
        // Shades on the trunk top.
        val gy = h * 0.34f
        val gx = w * 0.53f
        drawRoundRect(Color.Black, Offset(gx - w * 0.17f, gy), Size(w * 0.15f, h * 0.08f), androidx.compose.ui.geometry.CornerRadius(h * 0.03f))
        drawRoundRect(Color.Black, Offset(gx + w * 0.02f, gy), Size(w * 0.15f, h * 0.08f), androidx.compose.ui.geometry.CornerRadius(h * 0.03f))
        drawLine(Color.Black, Offset(gx - w * 0.02f, gy + h * 0.02f), Offset(gx + w * 0.02f, gy + h * 0.02f), 2f * density)
        drawLine(Sy.Cyan, Offset(gx - w * 0.14f, gy + h * 0.025f), Offset(gx - w * 0.08f, gy + h * 0.025f), 1.5f * density, StrokeCap.Round)
        drawLine(Sy.Cyan, Offset(gx + w * 0.05f, gy + h * 0.025f), Offset(gx + w * 0.11f, gy + h * 0.025f), 1.5f * density, StrokeCap.Round)
        drawArc(Sy.Pink, 20f, 140f, false, Offset(gx - w * 0.08f, gy + h * 0.08f), Size(w * 0.14f, h * 0.08f), style = Stroke(2f * density, cap = StrokeCap.Round))
    }
}

object SynthTheme : SceneTheme(
    mode = ThemeMode.SYNTH,
    kitTheme = KitThemeMode.SYNTH,
    c = SceneColors(
        isDark = true, bg = Sy.Night, card = Sy.Card, raised = Sy.Raised, ink = Sy.Ink, muted = Sy.Muted, faint = Sy.Faint,
        line = Sy.Line, accent = Sy.Pink, onAccent = Color.White, accent2 = Sy.Orange, accent3 = Sy.Cyan,
    ),
    display = FontFamily(Font(R.font.audiowide_regular, FontWeight.Normal)),
    body = FontFamily(Font(R.font.inter_regular, FontWeight.Normal), Font(R.font.inter_medium, FontWeight.Medium), Font(R.font.inter_semibold, FontWeight.SemiBold), Font(R.font.inter_semibold, FontWeight.Bold)),
    cardCorner = 14.dp,
    thumbRatio = 0.22f,
    displayWeight = FontWeight.Normal,
    displayScale = 0.92f,
) {
    override val brandScale = 0.92f
    override val tagline = "The sun's going down, " to "turn it up"
    override val npTitle = "NOW CRUISING"
    override val upNextLabel = "COMING UP"
    override val upperTitle = true
    override val navUpper = true
    override fun kicker(model: NowPlayingModel) = "SIDE ${if (model.playback.queuePosition % 2 == 0) "A" else "B"} · ${(model.playback.queuePosition + 1).coerceAtLeast(1)}"

    override val aboutTagline = "Endless summer, after dark."
    override val quote = "\u201CWhere words fail, music speaks.\u201D"
    override val quoteBy = "HANS CHRISTIAN ANDERSEN"

    override fun DrawScope.backdrop() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2A0B3E), Sy.Night, Color(0xFF0E0420))))
        val glow = Offset(size.width * 0.5f, size.height * 1.05f)
        drawCircle(Brush.radialGradient(listOf(Sy.Orange.copy(alpha = 0.16f), Color.Transparent), glow, size.width * 0.9f), size.width * 0.9f, glow)
        val vx = size.width / 2f
        val top = size.height * 0.86f
        for (k in -8..8) drawLine(Sy.Pink, Offset(vx + k * size.width * 0.03f, top), Offset(vx + k * size.width * 0.2f, size.height), 1f * density, alpha = 0.18f)
        for (k in 0 until 4) {
            val y = top + (size.height - top) * (k / 4f) * (k / 4f)
            drawLine(Sy.Pink, Offset(0f, y), Offset(size.width, y), 1f * density, alpha = 0.18f)
        }
    }

    override fun DrawScope.hero(t: Float, level: Float) {
        drawSynthScene(size.height * 0.72f, Offset(size.width * 0.78f, size.height * 0.5f), size.width * 0.16f, t, level)
    }

    override fun DrawScope.mascot(t: Float) = synthPalmMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        val col = listOf(Sy.Pink, Sy.Orange, Sy.Cyan)[i % 3]
        drawLine(col, Offset(center.x - r, center.y + r * 0.5f), Offset(center.x + r, center.y - r * 0.5f), r * 0.5f, StrokeCap.Round, alpha = 0.3f)
        drawLine(col, Offset(center.x - r, center.y + r * 0.5f), Offset(center.x + r, center.y - r * 0.5f), r * 0.2f, StrokeCap.Round)
    }

    override fun DrawScope.transition(p: Float) {
        // VHS tracking: bright bands roll down the cover.
        val fade = if (p < 0.5f) p * 2f else (1f - p) * 2f
        for (k in 0 until 5) {
            val y = size.height * ((p * 1.6f + k * 0.22f) % 1.2f) - size.height * 0.1f
            drawRect(listOf(Sy.Pink, Sy.Cyan, Color.White)[k % 3], Offset(0f, y), Size(size.width, size.height * 0.03f), alpha = 0.6f * fade)
        }
        drawRect(Sy.Night, alpha = 0.3f * fade)
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawSynthScene(size.height * 0.66f, Offset(size.width * 0.5f, size.height * 0.36f), size.width * 0.44f, t * 0.4f, level)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Sy.Night.copy(alpha = 0.92f)), startY = size.height * 0.6f, endY = size.height * 0.8f))
    }

    // The cover is the sun: round and sliced at the bottom.
    override val artFraction = 0.66f
    override val artShape: Shape = CircleShape
    override val haloFraction = 0.74f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        drawCircle(Sy.Orange, art.width * 0.56f, art.center, alpha = 0.35f + 0.3f * level, style = Stroke(2f * density))
        drawCircle(Sy.Pink, art.width * 0.6f, art.center, alpha = 0.2f, style = Stroke(1f * density))
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        // Sunset slices cut across the lower half, plus a warm wash.
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Sy.Pink.copy(alpha = 0.35f)), startY = size.height * 0.4f))
        for (i in 0 until 5) {
            val y = size.height * (0.6f + 0.08f * i)
            drawRect(Sy.Night, Offset(0f, y), Size(size.width, size.height * (0.008f + 0.008f * i)), alpha = 0.9f)
        }
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension / 2f
        drawCircle(Sy.Pink, r, alpha = 0.25f)
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFF8F8FF), Color(0xFFB8B8D8), Color(0xFF6E6E9E), Color(0xFFE8E8FF))), r * 0.86f)
        drawCircle(Brush.verticalGradient(listOf(Sy.Sun, Sy.Orange, Sy.Pink)), r * 0.72f)
    }

    override val playGlyph = Sy.Night
    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Sy.Orange, Sy.Pink, Sy.Cyan))
    override val upNextShape: Shape = RoundedCornerShape(10.dp)
    override val pulseDot = Sy.Cyan
    override val heartOn = Sy.Pink

    override fun DrawScope.navBack() {
        drawRect(Brush.verticalGradient(listOf(Sy.Card, Sy.Night)))
        drawLine(Brush.horizontalGradient(listOf(Sy.Orange, Sy.Pink, Sy.Cyan)), Offset(0f, 0f), Offset(size.width, 0f), 2f * density)
    }

    override fun DrawScope.navMark(sel: Float) {
        // A little striped sun behind the icon.
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.height * 0.56f
        clipRect {
            for (i in 0 until 5) {
                val y0 = c.y - r + 2f * r * i / 5f
                clipRect(top = y0 + (if (i > 1) i * 0.8f * density else 0f), bottom = y0 + 2f * r / 5f) {
                    drawCircle(Brush.verticalGradient(listOf(Sy.Sun, Sy.Pink), c.y - r, c.y + r), r, c, alpha = sel)
                }
            }
        }
    }

    override fun DrawScope.splashScene() = drawSynthScene(size.height * 0.34f, Offset(size.width * 0.5f, size.height * 0.2f), size.width * 0.22f, 1f, 0f)
    override fun DrawScope.aboutScene() = drawSynthScene(size.height * 0.7f, Offset(size.width * 0.72f, size.height * 0.45f), size.height * 0.28f, 1f, 0f, palms = false)
}
