package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
import com.centimusic.player.ui.player.NowPlayingModel
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Retro Arcade: an 8-bit night of pixels, CRT glow and coin-op colours. */
object Ar {
    val Night = Color(0xFF0F0B24)
    val Card = Color(0xFF1A1438)
    val Raised = Color(0xFF251D4D)
    val Ink = Color(0xFFF4F1FF)
    val Muted = Color(0xFFB3ACD9)
    val Faint = Color(0xFF8E87B8)
    val Line = Color(0xFF2E2660)
    val Yellow = Color(0xFFFFE14D)
    val Green = Color(0xFF39FF88)
    val Pink = Color(0xFFFF4D8D)
    val Cyan = Color(0xFF3DD6FF)
}

private val Slime = listOf(
    "...##...",
    "..####..",
    ".######.",
    "##w##w##",
    "##k##k##",
    "########",
    "##.##.##",
)

/** A pixel slime with an antenna: the Arcade mascot. */
fun DrawScope.arcadeSlimeMascot(t: Float) {
    val px = size.minDimension / 11f
    val hop = abs(sin(t * TAU_F * 0.9f))
    val squash = 1f - 0.12f * (1f - hop)
    val ox = (size.width - 8 * px) / 2f
    val oy = size.height - px * 1.6f - 7 * px * squash - hop * px * 1.4f
    // Antenna with a blinking tip.
    drawRect(Ar.Green, Offset(ox + 3.5f * px, oy - 1.6f * px), Size(px, px * 1.6f))
    drawRect(if (sin(t * TAU_F * 1.5f) > 0f) Ar.Yellow else Ar.Pink, Offset(ox + 3.25f * px, oy - 2.6f * px), Size(px * 1.5f, px * 1.1f))
    val rows = Slime.map { it }
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val col = when (ch) {
                '#' -> Ar.Green
                'w' -> Color.White
                'k' -> Ar.Night
                else -> null
            } ?: return@forEachIndexed
            drawRect(col, Offset(ox + x * px, oy + y * px * squash), Size(px + 0.5f, px * squash + 0.5f))
        }
    }
    // Pixel shadow.
    drawRect(Color.Black, Offset(ox + px, size.height - px * 1.2f), Size(px * 6f * (0.7f + 0.3f * (1f - hop)), px * 0.6f), alpha = 0.3f)
}

/** A spinning pixel coin. */
fun DrawScope.arcadeCoin(c: Offset, r: Float, t: Float) {
    val squeeze = abs(cos(t * 2.4f)).coerceAtLeast(0.12f)
    drawOval(Color(0xFFB8860B), Offset(c.x - r * squeeze, c.y - r), Size(r * 2f * squeeze, r * 2f))
    drawOval(Ar.Yellow, Offset(c.x - r * squeeze * 0.86f, c.y - r * 0.86f), Size(r * 1.72f * squeeze, r * 1.72f))
    drawRect(Color(0xFFB8860B), Offset(c.x - r * 0.1f * squeeze, c.y - r * 0.5f), Size(r * 0.2f * squeeze, r))
    drawCircle(Ar.Yellow, r * 2.2f, c, alpha = 0.08f)
}

/** Pixel stars, blocky mountains and a scrolling tiled floor. */
fun DrawScope.drawArcadeWorld(t: Float, level: Float, floorY: Float, stars: Int = 40, coin: Offset? = null, coinR: Float = 0f) {
    val w = size.width
    val px = 3f * density
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0820), Color(0xFF1C1045), Color(0xFF3A1458)), endY = floorY))
    for (k in 0 until stars) {
        val tw = 0.4f + 0.6f * abs(sin(t * 1.5f + k))
        drawRect(if (k % 5 == 0) Ar.Cyan else Color.White, Offset(w * srnd(k, 1), floorY * 0.8f * srnd(k, 2)), Size(px * (if (k % 7 == 0) 1.5f else 1f), px * (if (k % 7 == 0) 1.5f else 1f)), alpha = tw * 0.8f)
    }
    // Blocky mountains in two layers.
    for (layer in 0 until 2) {
        val step = px * 4f
        var x = 0f
        val col = if (layer == 0) Color(0xFF2B1A5E) else Color(0xFF3B2378)
        while (x < w) {
            val hgt = floorY * (0.16f + 0.14f * abs(sin(x / w * (5f + layer * 3f) + layer))) * (if (layer == 0) 1.3f else 0.8f)
            val q = (hgt / step).toInt() * step
            drawRect(col, Offset(x, floorY - q), Size(step + 0.5f, q))
            x += step
        }
    }
    coin?.let { arcadeCoin(it, coinR * (1f + 0.12f * level), t) }
    // Floor tiles scroll left.
    val tile = px * 8f
    drawRect(Color(0xFF14102E), Offset(0f, floorY), Size(w, size.height - floorY))
    var x = -((t * 40f * density) % tile)
    while (x < w) {
        drawRect(Ar.Pink, Offset(x, floorY), Size(tile - px, px), alpha = 0.85f)
        drawRect(Color(0xFF2E2660), Offset(x + px, floorY + px * 2f), Size(tile - px * 3f, px * 3f))
        x += tile
    }
}

object ArcadeTheme : SceneTheme(
    mode = ThemeMode.ARCADE,
    kitTheme = KitThemeMode.ARCADE,
    c = SceneColors(
        isDark = true, bg = Ar.Night, card = Ar.Card, raised = Ar.Raised, ink = Ar.Ink, muted = Ar.Muted, faint = Ar.Faint,
        line = Ar.Line, accent = Ar.Yellow, onAccent = Ar.Night, accent2 = Ar.Green, accent3 = Ar.Pink,
    ),
    display = FontFamily(Font(R.font.press_start, FontWeight.Normal)),
    body = FontFamily(Font(R.font.space_mono_regular, FontWeight.Normal), Font(R.font.space_mono_bold, FontWeight.Bold), Font(R.font.space_mono_bold, FontWeight.SemiBold)),
    cardCorner = 6.dp,
    thumbRatio = 0.1f,
    displayWeight = FontWeight.Normal,
    displayScale = 0.6f,
) {
    override val brandScale = 0.62f
    override val tagline = "Insert coin and " to "press start"
    override val npTitle = "PLAYER 1"
    override val upNextLabel = "NEXT STAGE"
    override val navUpper = true
    override val upperTitle = true
    override fun kicker(model: NowPlayingModel) = "STAGE ${(model.playback.queuePosition + 1).coerceAtLeast(1)} · 1UP"

    override val aboutTagline = "Game on. Volume up."
    override val quote = "\u201CMusic is the shorthand of emotion.\u201D"
    override val quoteBy = "LEO TOLSTOY"

    override fun DrawScope.backdrop() {
        drawRect(Ar.Night)
        val px = 3f * density
        for (k in 0 until 30) drawRect(Color.White, Offset(size.width * srnd(k, 7), size.height * srnd(k, 8)), Size(px, px), alpha = 0.18f)
        val glow = Offset(size.width * 0.9f, 0f)
        drawCircle(Brush.radialGradient(listOf(Ar.Pink.copy(alpha = 0.14f), Color.Transparent), glow, size.width * 0.8f), size.width * 0.8f, glow)
        // Scanlines.
        var y = 0f
        while (y < size.height) { drawRect(Color.Black, Offset(0f, y), Size(size.width, 1f * density), alpha = 0.12f); y += 4f * density }
    }

    override fun DrawScope.hero(t: Float, level: Float) {
        drawArcadeWorld(t, level, size.height * 0.78f, coin = Offset(size.width * 0.8f, size.height * 0.33f), coinR = size.width * 0.08f)
        // Little pixel ghosts drifting by.
        for (k in 0 until 3) {
            val x = (size.width * (0.15f + 0.3f * k) + t * 18f * density) % (size.width + 40f) - 20f
            val y = size.height * (0.5f + 0.05f * k) + sin(t * 2f + k) * 4f * density
            pixels(listOf(".##.", "####", "#..#"), Offset(x, y), 3f * density, listOf(Ar.Cyan, Ar.Pink, Ar.Green)[k], alpha = 0.7f)
        }
    }

    override fun DrawScope.mascot(t: Float) = arcadeSlimeMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        val col = listOf(Ar.Yellow, Ar.Green, Ar.Pink, Ar.Cyan)[i % 4]
        val s = r * 0.55f
        drawRect(col, Offset(center.x - s, center.y - s * 0.33f), Size(s * 2f, s * 0.66f))
        drawRect(col, Offset(center.x - s * 0.33f, center.y - s), Size(s * 0.66f, s * 2f))
    }

    override fun DrawScope.transition(p: Float) {
        // Pixel wipe: blocks fill the cover row by row, then clear.
        val n = 10
        val cell = size.width / n
        for (y in 0 until n) for (x in 0 until n) {
            val d = (x + y) / (2f * n)
            val a = (1f - abs(p * 1.6f - 0.3f - d) * 4f).coerceIn(0f, 1f)
            if (a > 0f) drawRect(if ((x + y) % 2 == 0) Ar.Night else Ar.Card, Offset(x * cell, y * cell), Size(cell + 1f, cell + 1f), alpha = a)
        }
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawArcadeWorld(t * 0.4f, level, size.height * 0.62f, stars = 60)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Ar.Night), startY = size.height * 0.62f, endY = size.height * 0.85f))
    }

    override val artFraction = 0.6f
    override val artShape: Shape = RoundedCornerShape(10.dp)
    override fun artCorner(size: DpSize): Dp = 10.dp
    override val haloFraction = 0.84f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        // An arcade cabinet screen: a chunky bezel with a chasing marquee of bulbs.
        val pad = art.width * 0.09f
        val bez = Rect(art.left - pad, art.top - pad * 1.9f, art.right + pad, art.bottom + pad)
        drawRoundRect(Color.Black, Offset(bez.left + 4f * density, bez.top + 6f * density), bez.size, CornerRadius(pad), alpha = 0.4f)
        drawRoundRect(Brush.verticalGradient(listOf(Ar.Raised, Ar.Card), bez.top, bez.bottom), bez.topLeft, bez.size, CornerRadius(pad))
        drawRoundRect(Ar.Cyan, bez.topLeft, bez.size, CornerRadius(pad), alpha = 0.55f, style = Stroke(2f * density))
        bulbChase(bez.left + pad * 0.5f, bez.top + pad * 0.5f, bez.right - pad * 0.5f, bez.bottom - pad * 0.5f, pad * 0.9f, pad * 0.13f, Ar.Yellow, Ar.Line, t)
        // The CRT glow.
        drawRoundRect(Ar.Cyan, Offset(art.left - 3f * density, art.top - 3f * density), Size(art.width + 6f * density, art.height + 6f * density), CornerRadius(12f * density), alpha = 0.25f + 0.4f * level, style = Stroke(3f * density))
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        var y = 0f
        while (y < size.height) { drawRect(Color.Black, Offset(0f, y), Size(size.width, 1.2f * density), alpha = 0.16f); y += 3.5f * density }
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), center, size.width * 0.75f))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension / 2f
        val press = if (playing) 2f * density else 0f
        drawCircle(Color(0xFF6A0F33), r, Offset(center.x, center.y + 4f * density))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFF8AB3), Ar.Pink, Color(0xFFB5124F)), Offset(center.x - r * 0.25f, center.y - r * 0.3f + press), r), r * 0.9f, Offset(center.x, center.y + press))
        drawOval(Color.White, Offset(center.x - r * 0.45f, center.y - r * 0.62f + press), Size(r * 0.5f, r * 0.26f), alpha = 0.55f)
    }

    override val playGlyph = Color.White
    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Ar.Green, Ar.Yellow, Ar.Pink))
    override val seekThickness = 6.dp
    override val upNextShape: Shape = RoundedCornerShape(4.dp)
    override val heartOn = Ar.Pink

    override fun DrawScope.navBack() {
        drawRect(Ar.Card)
        val px = 3f * density
        var x = 0f
        while (x < size.width) { drawRect(if ((x / px).toInt() % 4 < 2) Ar.Pink else Ar.Cyan, Offset(x, 0f), Size(px, px), alpha = 0.7f); x += px }
    }

    override fun DrawScope.navMark(sel: Float) {
        // A pixel button with notched corners.
        val px = 3f * density
        drawRect(Ar.Yellow, Offset(px, 0f), Size(size.width - 2 * px, size.height), alpha = sel)
        drawRect(Ar.Yellow, Offset(0f, px), Size(size.width, size.height - 2 * px), alpha = sel)
        drawRect(Color(0xFFB8860B), Offset(px, size.height - px), Size(size.width - 2 * px, px), alpha = sel)
    }

    override fun DrawScope.splashScene() = drawArcadeWorld(1f, 0f, size.height * 0.36f, coin = Offset(size.width * 0.5f, size.height * 0.17f), coinR = size.width * 0.1f)
    override fun DrawScope.aboutScene() = drawArcadeWorld(1f, 0f, size.height * 0.85f, coin = Offset(size.width * 0.75f, size.height * 0.45f), coinR = size.height * 0.16f)
}
