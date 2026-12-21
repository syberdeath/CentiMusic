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

/** Cassette Walkman: 90s beige plastic, orange keys, a blue stripe and label-maker type. */
object Cs {
    val Beige = Color(0xFFE9E1D3)
    val Card = Color(0xFFF5F0E6)
    val Raised = Color(0xFFDDD3C2)
    val Ink = Color(0xFF2B2622)
    val Muted = Color(0xFF6B6259)
    val Faint = Color(0xFF7D746A)
    val Line = Color(0xFFD2C7B5)
    val Orange = Color(0xFFE8601C)
    val Blue = Color(0xFF2F5F9E)
    val Mustard = Color(0xFFE0A82E)
    val Shell = Color(0xFF3A3632)
    val Tape = Color(0xFF4A2E1E)
}

/** A tape reel turning by [spin] degrees, with [wound] tape round it (0..1). */
fun DrawScope.cassetteReel(c: Offset, r: Float, spin: Float, wound: Float) {
    drawCircle(Cs.Tape, r * (0.42f + 0.55f * wound), c)
    drawCircle(Color(0xFFF7F3EA), r * 0.4f, c)
    rotate(spin, c) {
        for (k in 0 until 6) {
            val a = k * 60f * kotlin.math.PI.toFloat() / 180f
            drawLine(Cs.Ink, Offset(c.x + cos(a) * r * 0.14f, c.y + sin(a) * r * 0.14f), Offset(c.x + cos(a) * r * 0.32f, c.y + sin(a) * r * 0.32f), r * 0.07f, StrokeCap.Round)
        }
    }
    drawCircle(Cs.Ink, r * 0.12f, c)
}

/** A cassette shell filling [box]; the label is left blank for a cover. */
fun DrawScope.cassetteShell(box: Rect, spin: Float, progress: Float, label: Boolean = true, winTop: Float = 0.36f, winBottom: Float = 0.58f) {
    val r = box.height * 0.08f
    drawRoundRect(Color.Black, Offset(box.left + 3f * density, box.top + 5f * density), box.size, CornerRadius(r), alpha = 0.25f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF4A4540), Cs.Shell), box.top, box.bottom), box.topLeft, box.size, CornerRadius(r))
    for (sx in listOf(box.left + box.width * 0.05f, box.right - box.width * 0.05f)) for (sy in listOf(box.top + box.height * 0.07f, box.bottom - box.height * 0.07f)) {
        drawCircle(Color(0xFF7A746E), box.height * 0.025f, Offset(sx, sy))
    }
    if (label) {
        val lab = Rect(box.left + box.width * 0.07f, box.top + box.height * 0.08f, box.right - box.width * 0.07f, box.top + box.height * 0.62f)
        drawRoundRect(Color(0xFFF7F3EA), lab.topLeft, lab.size, CornerRadius(r * 0.5f))
        drawRect(Cs.Orange, Offset(lab.left, lab.top + lab.height * 0.1f), Size(lab.width, lab.height * 0.07f))
        drawRect(Cs.Blue, Offset(lab.left, lab.top + lab.height * 0.2f), Size(lab.width, lab.height * 0.04f))
    }
    // The window with both reels.
    val win = Rect(box.left + box.width * 0.24f, box.top + box.height * winTop, box.right - box.width * 0.24f, box.top + box.height * winBottom)
    drawRoundRect(Color(0xFF1E1B18), win.topLeft, win.size, CornerRadius(win.height / 2f))
    val rr = win.height * 0.62f
    cassetteReel(Offset(win.left + win.height * 0.6f, win.center.y), rr, spin, 1f - progress)
    cassetteReel(Offset(win.right - win.height * 0.6f, win.center.y), rr, spin, progress)
    // The trapezoid at the bottom.
    val tz = androidx.compose.ui.graphics.Path().apply {
        moveTo(box.left + box.width * 0.2f, box.bottom)
        lineTo(box.left + box.width * 0.26f, box.bottom - box.height * 0.2f)
        lineTo(box.right - box.width * 0.26f, box.bottom - box.height * 0.2f)
        lineTo(box.right - box.width * 0.2f, box.bottom)
        close()
    }
    drawPath(tz, Color(0xFF2A2724))
    for (k in 0 until 4) drawCircle(Color(0xFF5A544E), box.height * 0.022f, Offset(box.left + box.width * (0.36f + 0.093f * k), box.bottom - box.height * 0.1f))
}

/** A Walkman-ish player body: tape door, buttons, a headphone cord and an LED. */
fun DrawScope.drawCassetteDeck(body: Rect, t: Float, level: Float, playing: Boolean = true) {
    val r = body.height * 0.06f
    drawRoundRect(Color.Black, Offset(body.left + 4f * density, body.top + 6f * density), body.size, CornerRadius(r), alpha = 0.2f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD8CDB9), Color(0xFFC4B79F)), body.top, body.bottom), body.topLeft, body.size, CornerRadius(r))
    drawRect(Cs.Blue, Offset(body.left, body.top + body.height * 0.12f), Size(body.width, body.height * 0.05f))
    val door = Rect(body.left + body.width * 0.08f, body.top + body.height * 0.24f, body.right - body.width * 0.08f, body.bottom - body.height * 0.14f)
    drawRoundRect(Color(0xFF1E1B18), door.topLeft, door.size, CornerRadius(r * 0.6f), alpha = 0.85f)
    cassetteShell(Rect(door.left + door.width * 0.06f, door.top + door.height * 0.1f, door.right - door.width * 0.06f, door.bottom - door.height * 0.08f), if (playing) t * 120f else 0f, 0.4f)
    // Keys along the top edge.
    for (k in 0 until 4) {
        val kx = body.left + body.width * (0.14f + 0.2f * k)
        drawRoundRect(if (k == 1) Cs.Orange else Color(0xFF9C9080), Offset(kx, body.top - body.height * 0.06f), Size(body.width * 0.15f, body.height * 0.09f), CornerRadius(r * 0.4f))
    }
    drawCircle(if (playing) Color(0xFFFF4A2E) else Color(0xFF7A2A1E), body.height * 0.025f, Offset(body.right - body.width * 0.06f, body.top + body.height * 0.07f), alpha = 0.6f + 0.4f * level)
}

/** A pair of headphones with a happy face: the Cassette mascot. */
fun DrawScope.cassetteHeadphonesMascot(t: Float) {
    val w = size.width
    val h = size.height
    val nod = sin(t * TAU_F * 0.9f) * 7f
    val c = Offset(w * 0.5f, h * 0.55f)
    rotate(nod, Offset(c.x, h * 0.9f)) {
        drawArc(Cs.Ink, 180f, 180f, false, Offset(c.x - w * 0.32f, c.y - h * 0.36f), Size(w * 0.64f, h * 0.62f), style = Stroke(w * 0.08f, cap = StrokeCap.Round))
        drawArc(Cs.Orange, 200f, 140f, false, Offset(c.x - w * 0.32f, c.y - h * 0.36f), Size(w * 0.64f, h * 0.62f), style = Stroke(w * 0.035f, cap = StrokeCap.Round))
        for (s in listOf(-1f, 1f)) {
            val cup = Offset(c.x + s * w * 0.32f, c.y + h * 0.06f)
            drawRoundRect(Cs.Ink, Offset(cup.x - w * 0.11f, cup.y - h * 0.16f), Size(w * 0.22f, h * 0.32f), CornerRadius(w * 0.08f))
            drawRoundRect(Cs.Orange, Offset(cup.x - w * 0.07f, cup.y - h * 0.12f), Size(w * 0.14f, h * 0.24f), CornerRadius(w * 0.06f))
        }
        // Face between the cups.
        drawCircle(Cs.Ink, w * 0.03f, Offset(c.x - w * 0.08f, c.y))
        drawCircle(Cs.Ink, w * 0.03f, Offset(c.x + w * 0.08f, c.y))
        drawArc(Cs.Ink, 20f, 140f, false, Offset(c.x - w * 0.08f, c.y + h * 0.02f), Size(w * 0.16f, h * 0.1f), style = Stroke(2f * density, cap = StrokeCap.Round))
    }
    // Notes popping out.
    val life = (t * 0.8f) % 1f
    noteMark(Offset(w * (0.78f + 0.05f * life), h * (0.35f - 0.2f * life)), w * 0.07f, Cs.Blue, 1f - life)
}

object CassetteTheme : SceneTheme(
    mode = ThemeMode.CASSETTE,
    kitTheme = KitThemeMode.CASSETTE,
    c = SceneColors(
        isDark = false, bg = Cs.Beige, card = Cs.Card, raised = Cs.Raised, ink = Cs.Ink, muted = Cs.Muted, faint = Cs.Faint,
        line = Cs.Line, accent = Cs.Orange, onAccent = Color.White, accent2 = Cs.Blue, accent3 = Cs.Mustard,
    ),
    display = FontFamily(Font(R.font.space_mono_bold, FontWeight.Bold)),
    body = FontFamily(Font(R.font.inter_regular, FontWeight.Normal), Font(R.font.inter_medium, FontWeight.Medium), Font(R.font.inter_semibold, FontWeight.SemiBold), Font(R.font.inter_semibold, FontWeight.Bold)),
    cardCorner = 8.dp,
    thumbRatio = 0.12f,
    displayScale = 0.86f,
) {
    override val brandScale = 0.86f
    override val tagline = "Pop in a tape and " to "press play"
    override val npTitle = "PLAY ▸ SIDE A"
    override val upNextLabel = "NEXT ON SIDE B"
    override val navUpper = true
    override fun kicker(model: NowPlayingModel) = "TAPE ${(model.playback.queuePosition + 1).coerceAtLeast(1).toString().padStart(2, '0')} · C90"

    override val aboutTagline = "Rewind. Repeat. Rewind."
    override val quote = "\u201CMusic can change the world because it can change people.\u201D"
    override val quoteBy = "BONO"

    override fun DrawScope.backdrop() {
        drawRect(Cs.Beige)
        // Plastic grain and a blue stripe low down.
        for (k in 0 until 120) drawCircle(Color.Black, 0.6f * density, Offset(size.width * srnd(k, 1), size.height * srnd(k, 2)), alpha = 0.05f)
        drawRect(Cs.Blue, Offset(0f, size.height * 0.97f), Size(size.width, size.height * 0.008f), alpha = 0.5f)
        drawRect(Cs.Orange, Offset(0f, size.height * 0.982f), Size(size.width, size.height * 0.008f), alpha = 0.5f)
    }

    override fun DrawScope.hero(t: Float, level: Float) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF2D9B8), Cs.Beige)))
        // Big sun-faded stripes.
        for (k in 0 until 3) drawRect(listOf(Cs.Mustard, Cs.Orange, Cs.Blue)[k], Offset(0f, size.height * (0.62f + 0.04f * k)), Size(size.width, size.height * 0.025f), alpha = 0.55f)
        val bw = size.width * 0.38f
        drawCassetteDeck(Rect(Offset(size.width * 0.58f, size.height * 0.18f), Size(bw, bw * 0.7f)), t, level)
        // Headphone cord curling to the left.
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.6f, size.height * 0.25f)
            cubicTo(size.width * 0.5f, size.height * 0.12f, size.width * 0.52f, size.height * 0.45f, size.width * 0.44f, size.height * 0.4f)
        }
        drawPath(p, Cs.Ink, alpha = 0.6f, style = Stroke(1.6f * density, cap = StrokeCap.Round))
    }

    override fun DrawScope.mascot(t: Float) = cassetteHeadphonesMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        val col = listOf(Cs.Orange, Cs.Blue, Cs.Mustard)[i % 3]
        drawRoundRect(col, Offset(center.x - r, center.y - r * 0.6f), Size(r * 2f, r * 1.2f), CornerRadius(r * 0.2f))
        drawCircle(Color.White, r * 0.22f, Offset(center.x - r * 0.45f, center.y))
        drawCircle(Color.White, r * 0.22f, Offset(center.x + r * 0.45f, center.y))
    }

    override fun DrawScope.transition(p: Float) {
        // Fast rewind: streaks rush right to left.
        val fade = if (p < 0.5f) p * 2f else (1f - p) * 2f
        drawRect(Cs.Ink, alpha = 0.25f * fade)
        for (k in 0 until 16) {
            val y = size.height * srnd(k, 3)
            val x = size.width * (1.2f - ((p * 2.2f + srnd(k, 4)) % 1.4f))
            drawLine(if (k % 2 == 0) Color.White else Cs.Orange, Offset(x, y), Offset(x + size.width * 0.3f, y), 2f * density, alpha = 0.8f * fade)
        }
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF2D9B8), Cs.Beige, Cs.Beige)))
        for (k in 0 until 3) drawRect(listOf(Cs.Mustard, Cs.Orange, Cs.Blue)[k], Offset(0f, size.height * (0.06f + 0.02f * k)), Size(size.width, size.height * 0.012f), alpha = 0.35f)
    }

    // The whole stage is a cassette; the cover is its label.
    override fun artSize(area: Dp): DpSize = DpSize(area * 0.78f, area * 0.3f)
    override val artShiftY = -0.1f
    override val artShape: Shape = RoundedCornerShape(4.dp)
    override fun artCorner(size: DpSize): Dp = 4.dp
    override val haloFraction = 0.98f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        val bw = art.width * 1.18f
        val bh = bw * 0.72f
        val box = Rect(Offset(art.center.x - bw / 2f, art.top - bw * 0.06f), Size(bw, bh))
        cassetteShell(box, t * 140f, (t / 240f) % 1f, label = false, winTop = 0.58f, winBottom = 0.77f)
        // Label backing behind the cover.
        drawRoundRect(Color(0xFFF7F3EA), Offset(art.left - 6f * density, art.top - 6f * density), Size(art.width + 12f * density, art.height + 12f * density), CornerRadius(6f * density))
        drawRect(Cs.Orange, Offset(art.left - 6f * density, art.bottom + 2f * density), Size(art.width + 12f * density, 3f * density))
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), endY = size.height * 0.5f))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val press = if (playing) 3f * density else 0f
        val w = size.width * 0.92f
        val h = size.height * 0.62f
        val tl = Offset(center.x - w / 2f, center.y - h / 2f)
        drawRoundRect(Color(0xFF9C4012), Offset(tl.x, tl.y + 5f * density), Size(w, h), CornerRadius(8f * density))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFF8A4C), Cs.Orange), tl.y + press, tl.y + h + press), Offset(tl.x, tl.y + press), Size(w, h), CornerRadius(8f * density))
        drawLine(Color.White, Offset(tl.x + w * 0.15f, tl.y + press + h * 0.18f), Offset(tl.x + w * 0.85f, tl.y + press + h * 0.18f), 1.5f * density, alpha = 0.5f)
    }

    override val playGlyph = Color.White
    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Cs.Mustard, Cs.Orange))
    override val seekThumb = Cs.Blue
    override val upNextShape: Shape = RoundedCornerShape(6.dp)
    override val upNextBg = Cs.Card
    override val pulseDot = Cs.Ink
    override val pulseAccent2 = Cs.Blue

    override fun DrawScope.navBack() {
        drawRect(Cs.Card)
        drawRect(Cs.Orange, Offset(0f, 0f), Size(size.width, 2f * density))
        drawRect(Cs.Blue, Offset(0f, 3f * density), Size(size.width, 1.5f * density))
    }

    override fun DrawScope.navMark(sel: Float) {
        // A chunky player key.
        drawRoundRect(Color(0xFF9C4012), Offset(0f, 3f * density), Size(size.width, size.height - 3f * density), CornerRadius(6f * density), alpha = sel)
        drawRoundRect(Cs.Orange, Offset(0f, 0f), Size(size.width, size.height - 3f * density), CornerRadius(6f * density), alpha = sel)
    }

    override fun DrawScope.splashScene() {
        val bw = size.width * 0.5f
        drawCassetteDeck(Rect(Offset(size.width * 0.25f, size.height * 0.08f), Size(bw, bw * 0.7f)), 1f, 0f)
    }

    override fun DrawScope.aboutScene() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF2D9B8), Cs.Beige)))
        val bw = size.height * 0.95f
        cassetteShell(Rect(Offset(size.width * 0.5f, size.height * 0.15f), Size(bw, bw * 0.62f)), 20f, 0.4f)
    }
    override val aboutMascotAt = 0.25f to 0.55f
}
