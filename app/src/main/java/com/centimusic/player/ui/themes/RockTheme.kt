package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.CutCornerShape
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
import kotlin.math.abs
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Rock Stage: black and blood red, amber stage lights, amp grilles and lightning. */
object Rk {
    val Black = Color(0xFF0A0909)
    val Card = Color(0xFF161414)
    val Raised = Color(0xFF221E1E)
    val Ink = Color(0xFFF3EFEA)
    val Muted = Color(0xFFB0A8A2)
    val Faint = Color(0xFF8E8680)
    val Line = Color(0xFF2E2828)
    val Red = Color(0xFFE3262E)
    val Amber = Color(0xFFF5B83D)
    val Steel = Color(0xFFBFC3C7)
}

/** An amp stack in [box]: cabinet, grille and knobs. */
fun DrawScope.rockAmp(box: Rect, level: Float) {
    drawRoundRect(Color(0xFF151313), box.topLeft, box.size, CornerRadius(box.width * 0.04f))
    drawRoundRect(Rk.Steel, box.topLeft, box.size, CornerRadius(box.width * 0.04f), alpha = 0.35f, style = Stroke(1.2f * density))
    val head = Rect(box.left + box.width * 0.06f, box.top + box.height * 0.04f, box.right - box.width * 0.06f, box.top + box.height * 0.18f)
    drawRect(Color(0xFF2A2626), head.topLeft, head.size)
    for (k in 0 until 4) drawCircle(Rk.Amber, head.height * 0.18f, Offset(head.left + head.width * (0.2f + 0.2f * k), head.center.y))
    val grille = Rect(box.left + box.width * 0.08f, box.top + box.height * 0.24f, box.right - box.width * 0.08f, box.bottom - box.height * 0.05f)
    drawRect(Color(0xFF231F1F), grille.topLeft, grille.size)
    var y = grille.top
    while (y < grille.bottom) { drawLine(Color(0xFF383232), Offset(grille.left, y), Offset(grille.right, y), 1f * density); y += 3f * density }
    val sr = grille.width * 0.22f * (1f + 0.06f * level)
    for (row in 0 until 2) drawCircle(Color(0xFF0E0C0C), sr, Offset(grille.center.x, grille.top + grille.height * (0.27f + 0.46f * row)), alpha = 0.8f)
}

/** The stage: a dark backdrop, crossing spotlights, a lightning bolt and a pair of amps on the deck at [deck]. */
fun DrawScope.drawRockStage(deck: Float, t: Float, level: Float, amps: Boolean = true, bolt: Offset? = null, boltH: Float = 0f, leftAmp: Boolean = true) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1A0607), Rk.Black, Color(0xFF120505)), endY = deck))
    // Beams sweep with the clock and flare with the music.
    for (k in 0 until 4) {
        val ox = w * (0.1f + 0.27f * k)
        val sway = sin(t * 0.8f + k * 1.7f) * w * 0.18f
        val beam = Path().apply {
            moveTo(ox - w * 0.015f, 0f)
            lineTo(ox + w * 0.015f, 0f)
            lineTo(ox + sway + w * 0.12f, deck)
            lineTo(ox + sway - w * 0.12f, deck)
            close()
        }
        val col = if (k % 2 == 0) Rk.Red else Rk.Amber
        drawPath(beam, Brush.verticalGradient(listOf(col.copy(alpha = 0.32f + 0.3f * level), Color.Transparent), 0f, deck))
        drawCircle(col, w * 0.02f, Offset(ox, 0f), alpha = 0.9f)
    }
    bolt?.let {
        val p = boltPath(Offset(it.x + boltH * 0.15f, it.y - boltH / 2f), Offset(it.x - boltH * 0.1f, it.y + boltH / 2f), 5, boltH * 0.18f, 7)
        drawPath(p, Rk.Amber, alpha = 0.25f, style = Stroke(boltH * 0.16f, cap = StrokeCap.Round))
        drawPath(p, Color(0xFFFFF2C4), style = Stroke(boltH * 0.05f, cap = StrokeCap.Round))
    }
    // Deck boards and haze.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A1E18), Color(0xFF0E0A08)), deck, h), Offset(0f, deck), Size(w, h - deck))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.06f + 0.05f * level), Color.Transparent), deck - h * 0.12f, deck + h * 0.04f), Offset(0f, deck - h * 0.12f), Size(w, h * 0.16f))
    if (amps) {
        val aw = w * 0.17f
        if (leftAmp) rockAmp(Rect(Offset(w * 0.02f, deck - aw * 1.25f), Size(aw, aw * 1.3f)), level)
        rockAmp(Rect(Offset(w * 0.81f, deck - aw * 1.25f), Size(aw, aw * 1.3f)), level)
    }
}

/** A grinning skull in headphones: the Rock mascot (friendly, cartoon). */
fun DrawScope.rockSkullMascot(t: Float) {
    val w = size.width
    val h = size.height
    val bang = abs(sin(t * TAU_F * 1.1f))
    val c = Offset(w * 0.5f, h * 0.5f + bang * h * 0.05f)
    rotate(-8f + 16f * bang, Offset(c.x, h * 0.95f)) {
        drawCircle(Color(0xFFF1ECE4), w * 0.27f, Offset(c.x, c.y - h * 0.04f))
        drawRoundRect(Color(0xFFF1ECE4), Offset(c.x - w * 0.16f, c.y + h * 0.1f), Size(w * 0.32f, h * 0.16f), CornerRadius(w * 0.05f))
        // Eyes and nose.
        drawOval(Rk.Black, Offset(c.x - w * 0.17f, c.y - h * 0.08f), Size(w * 0.13f, h * 0.14f))
        drawOval(Rk.Black, Offset(c.x + w * 0.04f, c.y - h * 0.08f), Size(w * 0.13f, h * 0.14f))
        drawCircle(Rk.Red, w * 0.025f, Offset(c.x - w * 0.1f, c.y - h * 0.02f), alpha = 0.6f + 0.4f * bang)
        drawCircle(Rk.Red, w * 0.025f, Offset(c.x + w * 0.1f, c.y - h * 0.02f), alpha = 0.6f + 0.4f * bang)
        val nose = Path().apply { moveTo(c.x, c.y + h * 0.05f); lineTo(c.x - w * 0.03f, c.y + h * 0.1f); lineTo(c.x + w * 0.03f, c.y + h * 0.1f); close() }
        drawPath(nose, Rk.Black)
        for (k in 0 until 4) drawLine(Rk.Black, Offset(c.x - w * 0.09f + k * w * 0.06f, c.y + h * 0.15f), Offset(c.x - w * 0.09f + k * w * 0.06f, c.y + h * 0.24f), 1.5f * density)
        // Headphones.
        drawArc(Rk.Red, 190f, 160f, false, Offset(c.x - w * 0.33f, c.y - h * 0.38f), Size(w * 0.66f, h * 0.6f), style = Stroke(w * 0.06f, cap = StrokeCap.Round))
        drawRoundRect(Rk.Red, Offset(c.x - w * 0.37f, c.y - h * 0.1f), Size(w * 0.12f, h * 0.22f), CornerRadius(w * 0.04f))
        drawRoundRect(Rk.Red, Offset(c.x + w * 0.25f, c.y - h * 0.1f), Size(w * 0.12f, h * 0.22f), CornerRadius(w * 0.04f))
    }
}

object RockTheme : SceneTheme(
    mode = ThemeMode.ROCK,
    kitTheme = KitThemeMode.ROCK,
    c = SceneColors(
        isDark = true, bg = Rk.Black, card = Rk.Card, raised = Rk.Raised, ink = Rk.Ink, muted = Rk.Muted, faint = Rk.Faint,
        line = Rk.Line, accent = Rk.Red, onAccent = Color.White, accent2 = Rk.Amber, accent3 = Rk.Steel,
    ),
    display = FontFamily(Font(R.font.bungee_regular, FontWeight.Normal)),
    body = FontFamily(Font(R.font.inter_regular, FontWeight.Normal), Font(R.font.inter_medium, FontWeight.Medium), Font(R.font.inter_semibold, FontWeight.SemiBold), Font(R.font.inter_semibold, FontWeight.Bold)),
    cardCorner = 6.dp,
    thumbRatio = 0.08f,
    displayWeight = FontWeight.Normal,
    displayScale = 0.9f,
) {
    override val brandScale = 0.86f
    override val tagline = "Crank it to " to "eleven"
    override val npTitle = "LIVE ON STAGE"
    override val upNextLabel = "ENCORE"
    override val upperTitle = true
    override val navUpper = true
    override fun kicker(model: NowPlayingModel) = "SETLIST · ${(model.playback.queuePosition + 1).coerceAtLeast(1)} OF ${model.playback.queue.size.coerceAtLeast(1)}"

    override val aboutTagline = "Loud, proud and on tour."
    override val quote = "\u201CWithout music, life would be a mistake.\u201D"
    override val quoteBy = "FRIEDRICH NIETZSCHE"

    override fun DrawScope.backdrop() {
        drawRect(Rk.Black)
        val top = Offset(size.width * 0.5f, -size.height * 0.05f)
        drawCircle(Brush.radialGradient(listOf(Rk.Red.copy(alpha = 0.16f), Color.Transparent), top, size.width * 0.9f), size.width * 0.9f, top)
        // Diamond plate texture, faint.
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = if (row % 2 == 0) 0f else 10f * density
            while (x < size.width) { drawLine(Color.White, Offset(x, y), Offset(x + 6f * density, y - 2f * density), 1.2f * density, alpha = 0.03f); x += 20f * density }
            y += 12f * density
            row++
        }
    }

    override fun DrawScope.hero(t: Float, level: Float) =
        drawRockStage(size.height * 0.8f, t, level, bolt = Offset(size.width * 0.74f, size.height * 0.36f), boltH = size.height * 0.36f, leftAmp = false)

    override fun DrawScope.mascot(t: Float) = rockSkullMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        if (i % 2 == 0) {
            drawPath(pickPath(center, r * 0.8f), if (i % 4 == 0) Rk.Red else Rk.Amber)
        } else {
            drawPath(boltPath(Offset(center.x + r * 0.3f, center.y - r), Offset(center.x - r * 0.3f, center.y + r), 3, r * 0.5f, i), Rk.Amber, style = Stroke(r * 0.3f, cap = StrokeCap.Round))
        }
    }

    override fun DrawScope.transition(p: Float) {
        // Lightning strike: a white flash and a bolt across the cover.
        val flash = if (p < 0.15f) p / 0.15f else ((1f - p) / 0.85f)
        drawRect(Color.White, alpha = 0.6f * flash * flash)
        val bolt = boltPath(Offset(size.width * 0.6f, 0f), Offset(size.width * 0.35f, size.height), 6, size.width * 0.12f, (p * 10).toInt())
        drawPath(bolt, Rk.Amber, alpha = flash, style = Stroke(6f * density, cap = StrokeCap.Round))
        drawPath(bolt, Color.White, alpha = flash, style = Stroke(2f * density, cap = StrokeCap.Round))
    }

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawRockStage(size.height * 0.62f, t * 0.6f, level)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Rk.Black), startY = size.height * 0.6f, endY = size.height * 0.78f))
    }

    // A square cover with cut corners, like a road-case lid.
    override val artFraction = 0.6f
    override val artShape: Shape = CutCornerShape(14.dp)
    override fun artCorner(size: DpSize): Dp = 4.dp
    override val haloFraction = 0.86f

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        val pad = art.width * 0.06f
        val outer = Rect(art.left - pad, art.top - pad, art.right + pad, art.bottom + pad)
        val cut = art.width * 0.1f
        val p = Path().apply {
            moveTo(outer.left + cut, outer.top); lineTo(outer.right - cut, outer.top); lineTo(outer.right, outer.top + cut)
            lineTo(outer.right, outer.bottom - cut); lineTo(outer.right - cut, outer.bottom); lineTo(outer.left + cut, outer.bottom)
            lineTo(outer.left, outer.bottom - cut); lineTo(outer.left, outer.top + cut); close()
        }
        drawPath(p, Rk.Red, alpha = 0.18f + 0.35f * level, style = Stroke(10f * density))
        drawPath(p, Color(0xFF1B1818))
        drawPath(p, Rk.Steel, alpha = 0.6f, style = Stroke(1.5f * density))
        // Corner rivets.
        for ((x, y) in listOf(outer.left + cut * 0.7f to outer.top + pad * 0.5f, outer.right - cut * 0.7f to outer.top + pad * 0.5f, outer.left + cut * 0.7f to outer.bottom - pad * 0.5f, outer.right - cut * 0.7f to outer.bottom - pad * 0.5f)) {
            drawCircle(Rk.Steel, pad * 0.18f, Offset(x, y))
        }
    }

    override fun DrawScope.artOver(t: Float, level: Float) {
        drawRect(Brush.verticalGradient(listOf(Rk.Red.copy(alpha = 0.18f * level), Color.Transparent, Color.Black.copy(alpha = 0.35f))))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        // A big red guitar pick.
        val r = size.minDimension * 0.44f
        val c = Offset(center.x, center.y - r * 0.08f)
        drawPath(pickPath(Offset(c.x, c.y + 3f * density), r), Color(0xFF6E0F13))
        drawPath(pickPath(c, r), Brush.linearGradient(listOf(Color(0xFFFF5A5F), Rk.Red, Color(0xFF9E1218)), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)))
        drawPath(pickPath(c, r * 0.86f), Color.White, alpha = 0.18f, style = Stroke(1.2f * density))
    }

    override val playGlyph = Color.White
    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Rk.Red, Rk.Amber))
    override val seekThumb = Rk.Amber
    override val upNextShape: Shape = CutCornerShape(8.dp)
    override val heartOn = Rk.Red
    override val pulseDot = Rk.Steel

    override fun DrawScope.navBack() {
        drawRect(Rk.Card)
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Rk.Red, Color.Transparent)), Offset(0f, 0f), Size(size.width, 2f * density))
    }

    override fun DrawScope.navMark(sel: Float) {
        val cut = size.height * 0.3f
        val p = Path().apply {
            moveTo(cut, 0f); lineTo(size.width, 0f); lineTo(size.width - cut, size.height); lineTo(0f, size.height); close()
        }
        drawPath(p, Rk.Red, alpha = sel)
    }

    override fun DrawScope.splashScene() = drawRockStage(size.height * 0.36f, 1f, 0f, amps = false, bolt = Offset(size.width * 0.5f, size.height * 0.17f), boltH = size.height * 0.2f)
    override fun DrawScope.aboutScene() = drawRockStage(size.height * 0.86f, 1f, 0.3f, bolt = Offset(size.width * 0.72f, size.height * 0.42f), boltH = size.height * 0.6f)
}
