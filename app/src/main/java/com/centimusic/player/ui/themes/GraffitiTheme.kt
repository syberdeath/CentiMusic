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
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Street Graffiti: a dark brick wall, spray-paint pink, mint and yellow, drips and stickers. */
object Gf {
    val Wall = Color(0xFF1E1A1A)
    val Card = Color(0xFF2A2423)
    val Raised = Color(0xFF362E2C)
    val Ink = Color(0xFFF7F3EE)
    val Muted = Color(0xFFBDB3AC)
    val Faint = Color(0xFF9A908A)
    val Line = Color(0xFF3B3230)
    val Pink = Color(0xFFFF3EA5)
    val Mint = Color(0xFF2EE6A6)
    val Yellow = Color(0xFFFFD23F)
    val Blue = Color(0xFF3FA9FF)
    val Brick = Color(0xFF3A2A26)
}

/** Bricks across the whole canvas. */
fun DrawScope.graffitiBricks(alpha: Float = 1f) {
    val bh = 16f * density
    val bw = 38f * density
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else -bw / 2f
        while (x < size.width) {
            val shade = 0.75f + 0.25f * srnd(row * 31 + (x / bw).toInt(), 5)
            drawRect(Gf.Brick.copy(alpha = alpha * shade), Offset(x + 1f * density, y + 1f * density), Size(bw - 2f * density, bh - 2f * density))
            x += bw
        }
        y += bh
        row++
    }
}

/** A spray-paint tag: a fat swoosh with drips, in [color]. */
fun DrawScope.graffitiTag(start: Offset, width: Float, color: Color, seed: Int, t: Float = 0f) {
    val h = width * 0.22f
    val p = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(start.x + width * 0.2f, start.y - h * 1.6f, start.x + width * 0.35f, start.y + h * 1.2f, start.x + width * 0.55f, start.y - h * 0.4f)
        cubicTo(start.x + width * 0.7f, start.y - h * 1.4f, start.x + width * 0.85f, start.y + h * 0.6f, start.x + width, start.y - h * 0.8f)
    }
    drawPath(p, color, alpha = 0.25f, style = Stroke(h * 1.3f, cap = StrokeCap.Round))
    drawPath(p, color, style = Stroke(h * 0.6f, cap = StrokeCap.Round))
    drawPath(p, Color.White, alpha = 0.6f, style = Stroke(h * 0.12f, cap = StrokeCap.Round))
    for (k in 0 until 4) {
        val x = start.x + width * (0.15f + 0.22f * k)
        val len = h * (0.8f + 1.6f * srnd(seed, k)) * (1f + 0.15f * sin(t + k))
        drawLine(color, Offset(x, start.y), Offset(x, start.y + len), h * 0.14f, StrokeCap.Round)
        drawCircle(color, h * 0.12f, Offset(x, start.y + len))
    }
}

/** A boombox in [box] whose speakers thump with [level]. */
fun DrawScope.graffitiBoombox(box: Rect, level: Float) {
    drawRoundRect(Color(0xFF111010), box.topLeft, box.size, CornerRadius(box.height * 0.12f))
    drawRoundRect(Gf.Mint, box.topLeft, box.size, CornerRadius(box.height * 0.12f), style = Stroke(2f * density))
    drawLine(Gf.Ink, Offset(box.left + box.width * 0.2f, box.top), Offset(box.left + box.width * 0.3f, box.top - box.height * 0.25f), 3f * density, StrokeCap.Round)
    drawLine(Gf.Ink, Offset(box.right - box.width * 0.2f, box.top), Offset(box.right - box.width * 0.3f, box.top - box.height * 0.25f), 3f * density, StrokeCap.Round)
    drawLine(Gf.Ink, Offset(box.left + box.width * 0.3f, box.top - box.height * 0.25f), Offset(box.right - box.width * 0.3f, box.top - box.height * 0.25f), 3f * density, StrokeCap.Round)
    val sr = box.height * 0.32f * (1f + 0.12f * level)
    for (s in listOf(0.22f, 0.78f)) {
        val c = Offset(box.left + box.width * s, box.top + box.height * 0.56f)
        drawCircle(Gf.Pink, sr, c)
        drawCircle(Color(0xFF111010), sr * 0.7f, c)
        drawCircle(Gf.Yellow, sr * 0.28f, c)
    }
    drawRoundRect(Gf.Yellow, Offset(box.center.x - box.width * 0.12f, box.top + box.height * 0.3f), Size(box.width * 0.24f, box.height * 0.22f), CornerRadius(3f * density))
}

/** The wall: bricks, tags, splats and a boombox on the pavement at [ground]. */
fun DrawScope.drawGraffitiWall(ground: Float, t: Float, level: Float, boombox: Boolean = true, header: Boolean = false) {
    val w = size.width
    val h = size.height
    drawRect(Gf.Wall)
    graffitiBricks()
    // A streetlight glow.
    val lamp = Offset(w * 0.5f, -h * 0.1f)
    drawCircle(Brush.radialGradient(listOf(Gf.Yellow.copy(alpha = 0.16f), Color.Transparent), lamp, w * 0.7f), w * 0.7f, lamp)
    if (header) {
        // Keep the right-hand side for the art: the greeting sits bottom left
        // and the menu button top right.
        splat(Offset(w * 0.9f, h * 0.5f), w * 0.045f, Gf.Mint, 3, 0.85f)
        graffitiTag(Offset(w * 0.8f, h * 0.36f), w * 0.26f, Gf.Pink, 1, t)
        rotate(-8f, Offset(w * 0.66f, h * 0.36f)) {
            drawPath(starPath(Offset(w * 0.66f, h * 0.36f), w * 0.04f, w * 0.018f), Gf.Yellow)
        }
    } else {
        splat(Offset(w * 0.86f, h * 0.22f), w * 0.07f, Gf.Mint, 3, 0.85f)
        splat(Offset(w * 0.1f, h * 0.7f), w * 0.05f, Gf.Blue, 9, 0.6f)
        graffitiTag(Offset(w * 0.56f, h * 0.55f), w * 0.4f, Gf.Pink, 1, t)
        rotate(-8f, Offset(w * 0.75f, h * 0.3f)) {
            drawPath(starPath(Offset(w * 0.68f, h * 0.3f), w * 0.05f, w * 0.022f), Gf.Yellow)
        }
    }
    // Pavement.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2C2928), Color(0xFF151313)), ground, h), Offset(0f, ground), Size(w, h - ground))
    drawLine(Gf.Yellow, Offset(0f, ground), Offset(w, ground), 2f * density, alpha = 0.6f)
    if (boombox) {
        val bw = w * (if (header) 0.2f else 0.26f)
        graffitiBoombox(Rect(Offset(w * (if (header) 0.77f else 0.7f), ground - bw * 0.46f), Size(bw, bw * 0.46f)), level)
    }
}

/** A spray can with a face: the Graffiti mascot. */
fun DrawScope.graffitiCanMascot(t: Float) {
    val w = size.width
    val h = size.height
    val shake = sin(t * TAU_F * 2f) * 9f
    val c = Offset(w * 0.48f, h * 0.58f)
    // A puff of paint.
    val puff = (t * 1.2f) % 1f
    splat(Offset(w * (0.78f + 0.08f * puff), h * (0.2f - 0.05f * puff)), w * 0.08f * (0.6f + puff), Gf.Pink, 4, 1f - puff)
    rotate(shake, Offset(c.x, h * 0.95f)) {
        drawRoundRect(Gf.Mint, Offset(c.x - w * 0.18f, c.y - h * 0.26f), Size(w * 0.36f, h * 0.6f), CornerRadius(w * 0.08f))
        drawRect(Gf.Pink, Offset(c.x - w * 0.18f, c.y + h * 0.12f), Size(w * 0.36f, h * 0.08f))
        drawRoundRect(Color(0xFFDADADA), Offset(c.x - w * 0.13f, c.y - h * 0.36f), Size(w * 0.26f, h * 0.12f), CornerRadius(w * 0.05f))
        drawRect(Color(0xFF555555), Offset(c.x - w * 0.04f, c.y - h * 0.42f), Size(w * 0.08f, h * 0.07f))
        drawCircle(Color(0xFF111111), w * 0.03f, Offset(c.x - w * 0.07f, c.y - h * 0.08f))
        drawCircle(Color(0xFF111111), w * 0.03f, Offset(c.x + w * 0.07f, c.y - h * 0.08f))
        drawArc(Color(0xFF111111), 20f, 140f, false, Offset(c.x - w * 0.07f, c.y - h * 0.05f), Size(w * 0.14f, h * 0.08f), style = Stroke(2f * density, cap = StrokeCap.Round))
        drawLine(Color.White, Offset(c.x - w * 0.12f, c.y - h * 0.2f), Offset(c.x - w * 0.12f, c.y + h * 0.05f), 2f * density, StrokeCap.Round, alpha = 0.6f)
    }
}

object GraffitiTheme : SceneTheme(
    mode = ThemeMode.GRAFFITI,
    kitTheme = KitThemeMode.GRAFFITI,
    c = SceneColors(
        isDark = true, bg = Gf.Wall, card = Gf.Card, raised = Gf.Raised, ink = Gf.Ink, muted = Gf.Muted, faint = Gf.Faint,
        line = Gf.Line, accent = Gf.Pink, onAccent = Color.White, accent2 = Gf.Mint, accent3 = Gf.Yellow,
    ),
    display = FontFamily(Font(R.font.permanent_marker, FontWeight.Normal)),
    body = FontFamily(Font(R.font.poppins_regular, FontWeight.Normal), Font(R.font.poppins_medium, FontWeight.Medium), Font(R.font.poppins_semibold, FontWeight.SemiBold), Font(R.font.poppins_bold, FontWeight.Bold)),
    cardCorner = 12.dp,
    thumbRatio = 0.16f,
    displayWeight = FontWeight.Normal,
) {
    override val tagline = "Your wall, your rules. " to "Drop a beat"
    override val npTitle = "On the wall"
    override val upNextLabel = "NEXT DROP"

    override val aboutTagline = "Made loud on the streets."
    override val quote = "\u201CEvery child is an artist.\u201D"
    override val quoteBy = "PABLO PICASSO"

    override fun DrawScope.backdrop() {
        drawRect(Gf.Wall)
        graffitiBricks(0.45f)
        drawRect(Brush.verticalGradient(listOf(Gf.Wall.copy(alpha = 0.3f), Gf.Wall.copy(alpha = 0.7f), Gf.Wall.copy(alpha = 0.4f))))
        splat(Offset(size.width * 0.95f, size.height * 0.12f), size.width * 0.06f, Gf.Pink, 2, 0.22f)
        splat(Offset(size.width * 0.05f, size.height * 0.9f), size.width * 0.05f, Gf.Mint, 6, 0.2f)
    }

    override fun DrawScope.hero(t: Float, level: Float) = drawGraffitiWall(size.height * 0.82f, t, level, header = true)

    override fun DrawScope.mascot(t: Float) = graffitiCanMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) =
        splat(center, r * 0.6f, listOf(Gf.Pink, Gf.Mint, Gf.Yellow, Gf.Blue)[i % 4], i)

    override fun DrawScope.transition(p: Float) {
        // A spray pass sweeps across, then dries away.
        val fade = if (p < 0.5f) p * 2f else (1f - p) * 2f
        val x = size.width * (p * 1.4f - 0.2f)
        for (k in 0 until 30) {
            val yy = size.height * srnd(k, 1)
            val xx = x + (srnd(k, 2) - 0.5f) * size.width * 0.3f
            drawCircle(if (k % 2 == 0) Gf.Pink else Gf.Mint, (2f + 6f * srnd(k, 3)) * density, Offset(xx, yy), alpha = fade * 0.8f)
        }
        drawRect(Gf.Wall, alpha = 0.3f * fade)
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawGraffitiWall(size.height * 0.64f, t * 0.6f, level, boombox = false)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Gf.Wall), startY = size.height * 0.6f, endY = size.height * 0.78f))
    }

    // The cover is a poster pasted on the wall, a little crooked.
    override val artFraction = 0.6f
    override val artShape: Shape = RoundedCornerShape(2.dp)
    override fun artCorner(size: DpSize): Dp = 2.dp
    override val haloFraction = 0.82f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        rotate(-3f, art.center) {
            val pad = art.width * 0.05f
            drawRect(Color.Black, Offset(art.left - pad + 6f * density, art.top - pad + 8f * density), Size(art.width + pad * 2f, art.height + pad * 2f), alpha = 0.4f)
            drawRect(Color(0xFFF2EEE6), Offset(art.left - pad, art.top - pad), Size(art.width + pad * 2f, art.height + pad * 2f))
        }
        // Tape strips on the corners.
        for ((x, y, a) in listOf(Triple(art.left, art.top, -35f), Triple(art.right, art.top, 35f), Triple(art.left, art.bottom, 35f), Triple(art.right, art.bottom, -35f))) {
            rotate(a, Offset(x, y)) { drawRect(Gf.Yellow, Offset(x - art.width * 0.09f, y - art.width * 0.025f), Size(art.width * 0.18f, art.width * 0.05f), alpha = 0.85f) }
        }
        // Paint drips under the poster, longer when it's loud.
        for (k in 0 until 5) {
            val x = art.left + art.width * (0.1f + 0.2f * k)
            val len = art.height * (0.05f + 0.12f * srnd(k, 9)) * (1f + level)
            drawLine(listOf(Gf.Pink, Gf.Mint)[k % 2], Offset(x, art.bottom + art.width * 0.05f), Offset(x, art.bottom + art.width * 0.05f + len), 4f * density, StrokeCap.Round)
        }
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension / 2f
        splat(center, r * 0.72f, Gf.Pink, 12)
        drawCircle(Gf.Pink, r * 0.62f)
        drawCircle(Color.White, r * 0.62f, alpha = 0.2f, style = Stroke(2f * density))
    }

    override val playGlyph = Color.White
    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Gf.Mint, Gf.Yellow, Gf.Pink))
    override val seekThickness = 6.dp
    override val upNextShape: Shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 4.dp, bottomStart = 16.dp)
    override val heartOn = Gf.Pink
    override val pulseDot = Gf.Yellow

    override fun DrawScope.navBack() {
        drawRect(Gf.Card)
        // A sprayed stripe along the top, with drips.
        drawRect(Gf.Mint, Offset(0f, 0f), Size(size.width, 3f * density))
        for (k in 0 until 9) {
            val x = size.width * (0.05f + 0.11f * k)
            drawLine(Gf.Mint, Offset(x, 0f), Offset(x, (4f + 8f * srnd(k, 2)) * density), 2f * density, StrokeCap.Round)
        }
    }

    override fun DrawScope.navMark(sel: Float) {
        // A spray-painted blob.
        splat(center, size.height * 0.5f, Gf.Pink, 21, sel)
        drawRoundRect(Gf.Pink, alpha = sel, cornerRadius = CornerRadius(size.height * 0.4f))
    }

    override fun DrawScope.splashScene() = drawGraffitiWall(size.height * 0.38f, 1f, 0f)
    override fun DrawScope.aboutScene() = drawGraffitiWall(size.height * 0.88f, 1f, 0f)
}
