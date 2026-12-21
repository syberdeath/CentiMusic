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

/** Classical Concert Hall: deep velvet, ivory and gilt, a chandelier and an owl conductor. */
object Cl {
    val Velvet = Color(0xFF1C0A0E)
    val Card = Color(0xFF2A1217)
    val Raised = Color(0xFF381A20)
    val Ivory = Color(0xFFF5EBDD)
    val Muted = Color(0xFFCDBBA8)
    val Faint = Color(0xFFAE9A88)
    val Line = Color(0xFF452128)
    val Gold = Color(0xFFD9B45A)
    val Red = Color(0xFF9E2235)
    val Pale = Color(0xFFF2DFA6)
}

/** A crystal chandelier hanging from the top, centred on [x]. */
fun DrawScope.classicalChandelier(x: Float, y: Float, r: Float, t: Float, level: Float) {
    drawLine(Cl.Gold, Offset(x, 0f), Offset(x, y - r * 0.4f), 1.5f * density)
    drawCircle(Brush.radialGradient(listOf(Cl.Pale.copy(alpha = 0.35f + 0.25f * level), Color.Transparent), Offset(x, y), r * 2.6f), r * 2.6f, Offset(x, y))
    for (tier in 0 until 2) {
        val rr = r * (1f - 0.4f * tier)
        val ty = y + r * 0.2f * tier
        drawArc(Cl.Gold, 0f, 180f, false, Offset(x - rr, ty - rr * 0.35f), Size(rr * 2f, rr * 0.7f), style = Stroke(1.6f * density))
        val n = 7 - tier * 2
        for (k in 0 until n) {
            val a = (k + 0.5f) / n * kotlin.math.PI.toFloat()
            val p = Offset(x + cos(a) * rr, ty + sin(a) * rr * 0.35f)
            drawLine(Cl.Gold, p, Offset(p.x, p.y - r * 0.18f), 1.2f * density)
            val flick = 0.75f + 0.25f * sin(t * 6f + k * 1.7f + tier)
            drawOval(Cl.Pale, Offset(p.x - r * 0.04f, p.y - r * 0.3f), Size(r * 0.08f, r * 0.13f), alpha = flick)
            drawLine(Color.White, p, Offset(p.x, p.y + r * 0.16f), 1f * density, alpha = 0.7f)
            drawCircle(Color.White, r * 0.03f, Offset(p.x, p.y + r * 0.18f), alpha = 0.9f)
        }
    }
}

/** A gold staff with a few notes drifting along it. */
fun DrawScope.classicalStaff(y: Float, gap: Float, t: Float, alpha: Float) {
    for (k in 0 until 5) {
        val yy = y + k * gap
        val p = Path()
        var x = 0f
        p.moveTo(0f, yy)
        while (x <= size.width) { p.lineTo(x, yy + sin(x / size.width * 6f + t * 0.8f) * gap * 0.6f); x += 8f }
        drawPath(p, Cl.Gold, alpha = alpha, style = Stroke(0.8f * density))
    }
    for (k in 0 until 6) {
        val x = (size.width * (k / 6f) + t * 14f * density) % size.width
        val yy = y + gap * (k % 5) + sin(x / size.width * 6f + t * 0.8f) * gap * 0.6f
        noteMark(Offset(x, yy), gap * 1.2f, Cl.Gold, alpha * 2f)
    }
}

/** The hall: velvet, gilt arches and balconies, a chandelier and a drifting staff. */
fun DrawScope.drawConcertHall(t: Float, level: Float, chandelier: Offset?, chR: Float, stage: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2E0F16), Cl.Velvet, Color(0xFF12060A))))
    // Arches.
    for (k in 0 until 4) {
        val aw = w / 4f
        val x = k * aw
        drawArc(Cl.Gold, 180f, 180f, false, Offset(x + aw * 0.12f, h * 0.18f), Size(aw * 0.76f, aw * 0.76f), alpha = 0.35f, style = Stroke(1.5f * density))
        drawLine(Cl.Gold, Offset(x + aw * 0.12f, h * 0.18f + aw * 0.38f), Offset(x + aw * 0.12f, stage), 1.5f * density, alpha = 0.25f)
        drawLine(Cl.Gold, Offset(x + aw * 0.88f, h * 0.18f + aw * 0.38f), Offset(x + aw * 0.88f, stage), 1.5f * density, alpha = 0.25f)
        // Balcony rails.
        val by = h * 0.18f + aw * 0.7f
        drawLine(Cl.Gold, Offset(x + aw * 0.14f, by), Offset(x + aw * 0.86f, by), 2f * density, alpha = 0.4f)
        for (j in 0 until 6) drawLine(Cl.Gold, Offset(x + aw * (0.18f + 0.13f * j), by), Offset(x + aw * (0.18f + 0.13f * j), by + aw * 0.1f), 1f * density, alpha = 0.3f)
    }
    classicalStaff(stage - h * 0.18f, h * 0.022f, t, 0.35f + 0.2f * level)
    // Stage and a velvet swag along the top.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF5A2A18), Color(0xFF241008)), stage, h), Offset(0f, stage), Size(w, h - stage))
    drawLine(Cl.Gold, Offset(0f, stage), Offset(w, stage), 2f * density, alpha = 0.7f)
    val swag = Path().apply {
        moveTo(0f, 0f)
        val n = 5
        for (k in 0 until n) {
            val x0 = w * k / n
            val x1 = w * (k + 1) / n
            cubicTo(x0 + (x1 - x0) * 0.2f, h * 0.09f, x0 + (x1 - x0) * 0.8f, h * 0.09f, x1, 0f)
        }
        close()
    }
    drawPath(swag, Brush.verticalGradient(listOf(Cl.Red, Color(0xFF5A1220)), 0f, h * 0.08f))
    drawPath(swag, Cl.Gold, alpha = 0.6f, style = Stroke(1.2f * density))
    chandelier?.let { classicalChandelier(it.x, it.y, chR, t, level) }
}

/** An owl conductor waving a baton: the Classical mascot. */
fun DrawScope.classicalOwlMascot(t: Float) {
    val w = size.width
    val h = size.height
    val wave = sin(t * TAU_F * 0.9f)
    val c = Offset(w * 0.46f, h * 0.58f)
    // Body.
    drawOval(Color(0xFF7A5A3E), Offset(c.x - w * 0.26f, c.y - h * 0.3f), Size(w * 0.52f, h * 0.66f))
    drawOval(Color(0xFFE8D3B0), Offset(c.x - w * 0.16f, c.y - h * 0.02f), Size(w * 0.32f, h * 0.34f))
    for (k in 0 until 3) drawArc(Color(0xFFB89A74), 20f, 140f, false, Offset(c.x - w * 0.07f - k * w * 0.0f, c.y + h * (0.04f + 0.08f * k)), Size(w * 0.14f, h * 0.06f), style = Stroke(1.2f * density))
    // Ear tufts.
    for (s in listOf(-1f, 1f)) {
        val tuft = Path().apply { moveTo(c.x + s * w * 0.2f, c.y - h * 0.24f); lineTo(c.x + s * w * 0.27f, c.y - h * 0.38f); lineTo(c.x + s * w * 0.1f, c.y - h * 0.28f); close() }
        drawPath(tuft, Color(0xFF7A5A3E))
    }
    // Eyes (round glasses).
    for (s in listOf(-1f, 1f)) {
        val e = Offset(c.x + s * w * 0.1f, c.y - h * 0.14f)
        drawCircle(Cl.Ivory, w * 0.09f, e)
        drawCircle(Cl.Gold, w * 0.09f, e, style = Stroke(1.6f * density))
        drawCircle(Color(0xFF2A1A10), w * 0.04f, e)
        drawCircle(Color.White, w * 0.012f, Offset(e.x + w * 0.012f, e.y - w * 0.012f))
    }
    val beak = Path().apply { moveTo(c.x - w * 0.03f, c.y - h * 0.06f); lineTo(c.x + w * 0.03f, c.y - h * 0.06f); lineTo(c.x, c.y + h * 0.0f); close() }
    drawPath(beak, Cl.Gold)
    // Bow tie.
    val bt = Offset(c.x, c.y + h * 0.04f)
    drawPath(Path().apply { moveTo(bt.x, bt.y); lineTo(bt.x - w * 0.07f, bt.y - h * 0.035f); lineTo(bt.x - w * 0.07f, bt.y + h * 0.035f); close() }, Cl.Red)
    drawPath(Path().apply { moveTo(bt.x, bt.y); lineTo(bt.x + w * 0.07f, bt.y - h * 0.035f); lineTo(bt.x + w * 0.07f, bt.y + h * 0.035f); close() }, Cl.Red)
    // Wing with a baton.
    val shoulder = Offset(c.x + w * 0.22f, c.y - h * 0.02f)
    rotate(-30f + 35f * wave, shoulder) {
        drawOval(Color(0xFF5E4430), Offset(shoulder.x - w * 0.04f, shoulder.y - h * 0.04f), Size(w * 0.2f, h * 0.1f))
        drawLine(Cl.Ivory, Offset(shoulder.x + w * 0.14f, shoulder.y), Offset(shoulder.x + w * 0.34f, shoulder.y - h * 0.08f), 2f * density, StrokeCap.Round)
    }
}

object ClassicalTheme : SceneTheme(
    mode = ThemeMode.CLASSICAL,
    kitTheme = KitThemeMode.CLASSICAL,
    c = SceneColors(
        isDark = true, bg = Cl.Velvet, card = Cl.Card, raised = Cl.Raised, ink = Cl.Ivory, muted = Cl.Muted, faint = Cl.Faint,
        line = Cl.Line, accent = Cl.Gold, onAccent = Cl.Velvet, accent2 = Cl.Pale, accent3 = Cl.Red,
    ),
    display = FontFamily(Font(R.font.cinzel_semibold, FontWeight.SemiBold), Font(R.font.cinzel_bold, FontWeight.Bold)),
    body = FontFamily(Font(R.font.lora_regular, FontWeight.Normal), Font(R.font.lora_semibold, FontWeight.SemiBold), Font(R.font.lora_bold, FontWeight.Bold)),
    cardCorner = 4.dp,
    thumbRatio = 0.06f,
    displayScale = 0.9f,
    displayTracking = 0.04f,
) {
    override val brandScale = 0.9f
    override val tagline = "Take your seat, the " to "overture begins"
    override val npTitle = "Now performing"
    override val upNextLabel = "NEXT MOVEMENT"
    override val upperTitle = false
    override fun kicker(model: NowPlayingModel) = "MOVEMENT ${roman((model.playback.queuePosition + 1).coerceIn(1, 39))}"

    override val aboutTagline = "A front-row seat, every time."
    override val quote = "\u201CMusic is the electrical soil in which the spirit lives, thinks and invents.\u201D"
    override val quoteBy = "LUDWIG VAN BEETHOVEN"

    private fun roman(n: Int): String {
        val parts = listOf(10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
        var left = n
        val sb = StringBuilder()
        for ((v, s) in parts) while (left >= v) { sb.append(s); left -= v }
        return sb.toString()
    }

    override fun DrawScope.backdrop() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2A0D14), Cl.Velvet, Color(0xFF12060A))))
        // Damask-ish diamonds.
        val step = 34f * density
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = if (row % 2 == 0) 0f else step / 2f
            while (x < size.width) {
                drawPath(Path().apply { moveTo(x, y - 4f * density); lineTo(x + 4f * density, y); lineTo(x, y + 4f * density); lineTo(x - 4f * density, y); close() }, Cl.Gold, alpha = 0.06f)
                x += step
            }
            y += step
            row++
        }
    }

    override fun DrawScope.hero(t: Float, level: Float) =
        drawConcertHall(t, level, Offset(size.width * 0.78f, size.height * 0.3f), size.width * 0.12f, size.height * 0.85f)

    override fun DrawScope.mascot(t: Float) = classicalOwlMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        if (i % 2 == 0) noteMark(center, r * 0.8f, if (i % 4 == 0) Cl.Gold else Cl.Ivory)
        else drawPath(starPath(center, r * 0.7f, r * 0.25f, 4, -90f), Cl.Pale)
    }

    override fun DrawScope.transition(p: Float) {
        // Velvet curtains sweep closed and open again.
        val close = if (p < 0.5f) p * 2f else (1f - p) * 2f
        val w = size.width * 0.5f * close
        drawRect(Brush.horizontalGradient(listOf(Cl.Red, Color(0xFF5A1220)), 0f, w.coerceAtLeast(1f)), Offset.Zero, Size(w, size.height))
        drawRect(Brush.horizontalGradient(listOf(Color(0xFF5A1220), Cl.Red), size.width - w, size.width), Offset(size.width - w, 0f), Size(w, size.height))
        drawLine(Cl.Gold, Offset(w, 0f), Offset(w, size.height), 2f * density, alpha = close)
        drawLine(Cl.Gold, Offset(size.width - w, 0f), Offset(size.width - w, size.height), 2f * density, alpha = close)
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawConcertHall(t * 0.6f, level, Offset(size.width * 0.5f, size.height * 0.1f), size.width * 0.16f, size.height * 0.64f)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Cl.Velvet), startY = size.height * 0.6f, endY = size.height * 0.76f))
    }

    // The cover hangs as an oil painting in a gilt frame.
    override val artFraction = 0.56f
    override val artShape: Shape = RoundedCornerShape(1.dp)
    override fun artCorner(size: DpSize): Dp = 1.dp
    override val artShiftY = 0.05f
    override val haloFraction = 0.9f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        val f = art.width * 0.1f
        val outer = Rect(art.left - f, art.top - f, art.right + f, art.bottom + f)
        drawRect(Color.Black, Offset(outer.left + 6f * density, outer.top + 8f * density), outer.size, alpha = 0.5f)
        drawRect(Brush.linearGradient(listOf(Color(0xFFF7DE8E), Cl.Gold, Color(0xFF8A6A24), Cl.Gold, Color(0xFFF7DE8E)), outer.topLeft, outer.bottomRight), outer.topLeft, outer.size)
        drawRect(Color(0xFF6E5018), Offset(art.left - f * 0.35f, art.top - f * 0.35f), Size(art.width + f * 0.7f, art.height + f * 0.7f))
        drawRect(Color(0xFFF7DE8E), Offset(art.left - f * 0.2f, art.top - f * 0.2f), Size(art.width + f * 0.4f, art.height + f * 0.4f))
        drawRect(Color(0xFF6E5018), outer.topLeft, outer.size, style = Stroke(1.5f * density))
        // Corner rosettes.
        for (pt in listOf(outer.topLeft, Offset(outer.right, outer.top), Offset(outer.left, outer.bottom), outer.bottomRight)) {
            drawCircle(Color(0xFFF7DE8E), f * 0.55f, pt)
            drawCircle(Color(0xFF8A6A24), f * 0.55f, pt, style = Stroke(1.2f * density))
            drawCircle(Cl.Red, f * 0.2f, pt)
        }
        // A brass plaque under the painting and a picture light above it.
        drawRoundRect(Cl.Gold, Offset(art.center.x - art.width * 0.18f, outer.bottom + f * 0.4f), Size(art.width * 0.36f, f * 0.55f), CornerRadius(f * 0.1f))
        val lamp = Offset(art.center.x, outer.top - f * 0.3f)
        drawRoundRect(Cl.Gold, Offset(lamp.x - art.width * 0.2f, lamp.y - f * 0.2f), Size(art.width * 0.4f, f * 0.35f), CornerRadius(f * 0.15f))
        drawPath(Path().apply { moveTo(lamp.x - art.width * 0.2f, lamp.y); lineTo(lamp.x + art.width * 0.2f, lamp.y); lineTo(lamp.x + art.width * 0.45f, art.top + art.height * 0.4f); lineTo(lamp.x - art.width * 0.45f, art.top + art.height * 0.4f); close() },
            Brush.verticalGradient(listOf(Cl.Pale.copy(alpha = 0.3f + 0.2f * level), Color.Transparent), lamp.y, art.top + art.height * 0.4f))
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        // Varnish: warm tone and a soft glare.
        drawRect(Color(0xFF8A5A1A), alpha = 0.1f)
        drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), Offset.Zero, Offset(size.width * 0.6f, size.height * 0.6f)))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension * 0.46f
        drawCircle(Color(0xFF5A3A10), r, Offset(center.x, center.y + 3f * density))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFEFB8), Cl.Gold, Color(0xFF8A6A24)), Offset(center.x - r * 0.3f, center.y - r * 0.3f), r * 1.5f), r)
        for (k in 0 until 24) {
            val a = k * 15f * kotlin.math.PI.toFloat() / 180f
            drawLine(Color(0xFF8A6A24), Offset(center.x + cos(a) * r * 0.82f, center.y + sin(a) * r * 0.82f), Offset(center.x + cos(a) * r * 0.94f, center.y + sin(a) * r * 0.94f), 1f * density)
        }
        drawCircle(Color(0xFF8A6A24), r * 0.7f, style = Stroke(1f * density))
    }

    override val playGlyph = Cl.Velvet
    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Color(0xFF8A6A24), Cl.Gold, Cl.Pale))
    override val seekThickness = 3.dp
    override val seekThumb = Cl.Pale
    override val upNextShape: Shape = RoundedCornerShape(2.dp)
    override val pulseDot = Cl.Ivory
    override val pulseAccent2 = Cl.Red
    override val heartOn = Cl.Red

    override fun DrawScope.navBack() {
        drawRect(Cl.Card)
        drawLine(Cl.Gold, Offset(0f, 1f * density), Offset(size.width, 1f * density), 1f * density, alpha = 0.8f)
        drawLine(Cl.Gold, Offset(0f, 4f * density), Offset(size.width, 4f * density), 0.6f * density, alpha = 0.5f)
    }

    override fun DrawScope.navMark(sel: Float) {
        // A gilt arch over the selected icon.
        drawArc(Cl.Gold, 180f, 180f, false, Offset(size.width * 0.1f, 0f), Size(size.width * 0.8f, size.height * 1.2f), alpha = sel, style = Stroke(1.6f * density))
        drawRoundRect(Cl.Gold.copy(alpha = 0.18f), Offset(size.width * 0.1f, size.height * 0.3f), Size(size.width * 0.8f, size.height * 0.7f), CornerRadius(4f * density), alpha = sel)
    }

    override val navIconOn = Cl.Gold

    override fun DrawScope.splashScene() = drawConcertHall(1f, 0f, Offset(size.width * 0.5f, size.height * 0.14f), size.width * 0.16f, size.height * 0.42f)
    override fun DrawScope.aboutScene() = drawConcertHall(1f, 0f, Offset(size.width * 0.74f, size.height * 0.38f), size.height * 0.2f, size.height * 0.92f)
}
