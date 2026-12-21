package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Winter Wonderland: icy blue and snow white, warm red scarves and soft falling snow. */
object Wn {
    val Snow = Color(0xFFEFF6FC)
    val Card = Color(0xFFFFFFFF)
    val Raised = Color(0xFFE1EDF7)
    val Ink = Color(0xFF1C3550)
    val Muted = Color(0xFF557089)
    val Faint = Color(0xFF6C8399)
    val Line = Color(0xFFD3E2EE)
    val Ice = Color(0xFF2F7FCF)
    val Frost = Color(0xFF9ED3F0)
    val Berry = Color(0xFFD9414F)
    val Pine = Color(0xFF2E6B5A)
    val Night = Color(0xFF1B3A5C)
}

/** Falling snow over [area]. */
fun DrawScope.winterSnow(n: Int, t: Float, area: Rect, color: Color = Color.White, alpha: Float = 0.9f) {
    for (k in 0 until n) {
        val speed = 0.04f + 0.06f * srnd(k, 3)
        val y = area.top + area.height * ((srnd(k, 1) + t * speed) % 1f)
        val x = area.left + area.width * srnd(k, 2) + sin(t * 1.3f + k) * 6f * density
        val r = (1.2f + 2.2f * srnd(k, 4)) * density
        if (k % 6 == 0) snowflake(Offset(x, y), r * 2.2f, color, alpha, t * 20f + k * 10f) else drawCircle(color, r, Offset(x, y), alpha = alpha * (0.5f + 0.5f * srnd(k, 5)))
    }
}

/** Snowy hills, pines, a cosy cabin and falling snow; the sky darkens towards the top. */
fun DrawScope.drawWinterScene(ground: Float, t: Float, level: Float, cabin: Boolean = true, moonAt: Offset? = null, header: Boolean = false) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFB9DDF4), Color(0xFFDCEEF9), Wn.Snow), endY = ground))
    moonAt?.let {
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), it, w * 0.18f), w * 0.18f, it)
        drawCircle(Color.White, w * 0.06f, it)
    }
    drawPath(hillPath(w, h, ground - h * 0.12f, h * 0.04f, 1.2f, 0.5f), Color(0xFFD5E8F5))
    // In the header the greeting sits bottom left: keep that side to soft, low hills.
    val back = if (header) 0.55f else 1f
    for (k in 0 until 6) forestPine(Offset(w * (0.05f + 0.18f * k + 0.05f * srnd(k, 8)), ground - h * 0.06f), h * (0.18f + 0.08f * srnd(k, 9)) * back, Color(0xFF7FA9C4).copy(alpha = if (header) 0.45f else 1f))
    drawPath(hillPath(w, h, ground, h * 0.03f, 0.8f, 2f), Color.White)
    for (k in 0 until 3) {
        val base = Offset(w * ((if (header) 0.76f else 0.62f) + (if (header) 0.09f else 0.1f) * k), ground + h * 0.02f)
        val th = h * (0.24f + 0.05f * k) * (if (header) 0.9f else 1f)
        forestPine(base, th, Wn.Pine)
        // Snow caps.
        drawCircle(Color.White, h * 0.018f, Offset(base.x, base.y - th * 1.25f * 0.85f))
    }
    if (cabin && !header) {
        val cx = w * 0.18f
        val cy = ground + h * 0.01f
        val cw = w * 0.16f
        drawRect(Color(0xFF8A5A3C), Offset(cx - cw / 2f, cy - cw * 0.55f), Size(cw, cw * 0.55f))
        val roof = Path().apply { moveTo(cx - cw * 0.62f, cy - cw * 0.5f); lineTo(cx, cy - cw * 0.95f); lineTo(cx + cw * 0.62f, cy - cw * 0.5f); close() }
        drawPath(roof, Color.White)
        drawPath(roof, Color(0xFFB6CDE0), style = Stroke(1.2f * density))
        val glow = 0.7f + 0.3f * level
        drawRect(Color(0xFFFFC56B), Offset(cx - cw * 0.3f, cy - cw * 0.4f), Size(cw * 0.2f, cw * 0.16f), alpha = glow)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC56B).copy(alpha = 0.4f * glow), Color.Transparent), Offset(cx - cw * 0.2f, cy - cw * 0.32f), cw * 0.6f), cw * 0.6f, Offset(cx - cw * 0.2f, cy - cw * 0.32f))
        // Chimney smoke.
        for (k in 0 until 4) drawCircle(Color.White, cw * (0.06f + 0.03f * k), Offset(cx + cw * 0.3f + sin(t + k) * cw * 0.05f, cy - cw * (1.0f + 0.18f * k)), alpha = 0.7f - 0.15f * k)
    }
    winterSnow(60, t, Rect(0f, 0f, w, h), Color.White)
}

/** A penguin in a red scarf: the Winter mascot. */
fun DrawScope.winterPenguinMascot(t: Float) {
    val w = size.width
    val h = size.height
    val waddle = sin(t * TAU_F * 0.9f) * 8f
    val c = Offset(w * 0.5f, h * 0.56f)
    rotate(waddle, Offset(c.x, h * 0.95f)) {
        drawOval(Wn.Night, Offset(c.x - w * 0.27f, c.y - h * 0.36f), Size(w * 0.54f, h * 0.74f))
        drawOval(Color.White, Offset(c.x - w * 0.18f, c.y - h * 0.18f), Size(w * 0.36f, h * 0.54f))
        drawOval(Color.White, Offset(c.x - w * 0.15f, c.y - h * 0.3f), Size(w * 0.3f, h * 0.2f))
        drawCircle(Wn.Night, w * 0.035f, Offset(c.x - w * 0.07f, c.y - h * 0.2f))
        drawCircle(Wn.Night, w * 0.035f, Offset(c.x + w * 0.07f, c.y - h * 0.2f))
        val beak = Path().apply { moveTo(c.x - w * 0.05f, c.y - h * 0.14f); lineTo(c.x + w * 0.05f, c.y - h * 0.14f); lineTo(c.x, c.y - h * 0.08f); close() }
        drawPath(beak, Color(0xFFFFA43A))
        drawCircle(Color(0xFFFF8FA0), w * 0.03f, Offset(c.x - w * 0.12f, c.y - h * 0.12f), alpha = 0.7f)
        drawCircle(Color(0xFFFF8FA0), w * 0.03f, Offset(c.x + w * 0.12f, c.y - h * 0.12f), alpha = 0.7f)
        // Scarf.
        drawRoundRect(Wn.Berry, Offset(c.x - w * 0.22f, c.y - h * 0.05f), Size(w * 0.44f, h * 0.08f), CornerRadius(h * 0.04f))
        drawRoundRect(Wn.Berry, Offset(c.x + w * 0.08f, c.y - h * 0.02f), Size(w * 0.09f, h * 0.2f), CornerRadius(h * 0.03f))
        drawLine(Color.White, Offset(c.x + w * 0.1f, c.y + h * 0.1f), Offset(c.x + w * 0.15f, c.y + h * 0.1f), 1.5f * density, alpha = 0.8f)
        // Feet and flippers.
        drawOval(Color(0xFFFFA43A), Offset(c.x - w * 0.18f, c.y + h * 0.34f), Size(w * 0.14f, h * 0.06f))
        drawOval(Color(0xFFFFA43A), Offset(c.x + w * 0.04f, c.y + h * 0.34f), Size(w * 0.14f, h * 0.06f))
        rotate(20f + waddle, Offset(c.x - w * 0.25f, c.y)) { drawOval(Wn.Night, Offset(c.x - w * 0.3f, c.y - h * 0.04f), Size(w * 0.1f, h * 0.28f)) }
        rotate(-20f - waddle, Offset(c.x + w * 0.25f, c.y)) { drawOval(Wn.Night, Offset(c.x + w * 0.2f, c.y - h * 0.04f), Size(w * 0.1f, h * 0.28f)) }
    }
}

object WinterTheme : SceneTheme(
    mode = ThemeMode.WINTER,
    kitTheme = KitThemeMode.WINTER,
    c = SceneColors(
        isDark = false, bg = Wn.Snow, card = Wn.Card, raised = Wn.Raised, ink = Wn.Ink, muted = Wn.Muted, faint = Wn.Faint,
        line = Wn.Line, accent = Wn.Ice, onAccent = Color.White, accent2 = Wn.Frost, accent3 = Wn.Berry,
    ),
    display = FontFamily(Font(R.font.fredoka_semibold, FontWeight.SemiBold), Font(R.font.fredoka_bold, FontWeight.Bold)),
    body = FontFamily(Font(R.font.nunito_regular, FontWeight.Normal), Font(R.font.nunito_semibold, FontWeight.SemiBold), Font(R.font.nunito_bold, FontWeight.Bold)),
    cardCorner = 22.dp,
    thumbRatio = 0.3f,
) {
    override val tagline = "Cosy up, it's " to "snowing songs"
    override val npTitle = "Now snowing"
    override val upNextLabel = "Next flurry"

    override val aboutTagline = "Warm songs for cold days."
    override val quote = "\u201CIn the depth of winter, I finally learned that within me there lay an invincible summer.\u201D"
    override val quoteBy = "ALBERT CAMUS"

    override fun DrawScope.backdrop() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFE2F0FA), Wn.Snow, Color(0xFFF7FBFE))))
        drawPath(hillPath(size.width, size.height, size.height * 0.93f, size.height * 0.015f, 1f, 1f), Color.White)
        winterSnow(40, 0.7f, Rect(0f, 0f, size.width, size.height), Wn.Frost, 0.55f)
    }

    override fun DrawScope.hero(t: Float, level: Float) = drawWinterScene(size.height * 0.8f, t, level, moonAt = Offset(size.width * 0.82f, size.height * 0.24f), header = true)

    override fun DrawScope.mascot(t: Float) = winterPenguinMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) =
        snowflake(center, r, if (i % 3 == 0) Wn.Berry else Wn.Ice, 1f, i * 30f)

    override fun DrawScope.transition(p: Float) {
        // The globe shakes: a flurry swirls across the cover.
        val fade = if (p < 0.5f) p * 2f else (1f - p) * 2f
        drawRect(Color.White, alpha = 0.45f * fade)
        for (k in 0 until 40) {
            val a = srnd(k, 1) * TAU_F + p * 6f
            val d = size.minDimension * (0.1f + 0.4f * srnd(k, 2))
            drawCircle(Color.White, (1.5f + 2.5f * srnd(k, 3)) * density, Offset(center.x + kotlin.math.cos(a) * d, center.y + sin(a) * d), alpha = fade)
        }
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawWinterScene(size.height * 0.66f, t * 0.5f, level, cabin = false)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Wn.Snow), startY = size.height * 0.6f, endY = size.height * 0.78f))
    }

    // The cover is a snow globe on a wooden base.
    override val artFraction = 0.58f
    override val artShape: Shape = CircleShape
    override val artShiftY = -0.04f
    override val haloFraction = 0.8f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        val c = art.center
        val r = art.width / 2f
        // Base.
        val by = c.y + r * 0.86f
        val base = Path().apply {
            moveTo(c.x - r * 0.75f, by)
            lineTo(c.x + r * 0.75f, by)
            lineTo(c.x + r * 0.9f, by + r * 0.34f)
            lineTo(c.x - r * 0.9f, by + r * 0.34f)
            close()
        }
        drawPath(base, Brush.verticalGradient(listOf(Color(0xFFB0744A), Color(0xFF6E432A)), by, by + r * 0.34f))
        drawRect(Wn.Berry, Offset(c.x - r * 0.82f, by + r * 0.12f), Size(r * 1.64f, r * 0.07f))
        // Glass.
        drawCircle(Wn.Frost, r * 1.08f, c, alpha = 0.25f)
        drawCircle(Color.White, r * 1.08f, c, alpha = 0.9f, style = Stroke(2.5f * density))
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        winterSnow(26, t * 0.6f + level, Rect(0f, 0f, size.width, size.height), Color.White, 0.9f)
        drawArc(Color.White, 200f, 60f, false, Offset(size.width * 0.1f, size.height * 0.1f), Size(size.width * 0.8f, size.height * 0.8f), alpha = 0.6f, style = Stroke(5f * density, cap = StrokeCap.Round))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.7f)), startY = size.height * 0.8f))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension / 2f
        drawCircle(Wn.Ice, r, alpha = 0.18f)
        drawCircle(Brush.linearGradient(listOf(Color(0xFF6FB6F0), Wn.Ice, Color(0xFF1F5FA5)), Offset(0f, 0f), Offset(size.width, size.height)), r * 0.84f)
        snowflake(center, r * 0.72f, Color.White, 0.25f, t * 10f)
    }

    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Wn.Frost, Wn.Ice))
    override val pulseDot = Wn.Ice
    override val pulseAccent = Wn.Ice
    override val pulseAccent2 = Wn.Berry
    override val upNextShape: Shape = RoundedCornerShape(22.dp)
    override val upNextBg = Color.White.copy(alpha = 0.9f)

    override fun DrawScope.navBack() {
        drawRect(Color.White)
        // Snow drift along the top.
        val p = hillPath(size.width, size.height, 3f * density, 2.5f * density, 6f, 0f)
        drawPath(p, Color.White)
        drawLine(Wn.Line, Offset(0f, 0f), Offset(size.width, 0f), 1f * density)
    }

    override fun DrawScope.navMark(sel: Float) {
        drawRoundRect(Wn.Ice, alpha = sel, cornerRadius = CornerRadius(size.height / 2f))
        snowflake(Offset(size.width - 6f * density, 6f * density), 4f * density, Wn.Frost, sel)
    }

    override fun DrawScope.splashScene() = drawWinterScene(size.height * 0.36f, 1f, 0f, moonAt = Offset(size.width * 0.5f, size.height * 0.12f))
    override fun DrawScope.aboutScene() = drawWinterScene(size.height * 0.85f, 1f, 0f, moonAt = Offset(size.width * 0.8f, size.height * 0.25f))
}
