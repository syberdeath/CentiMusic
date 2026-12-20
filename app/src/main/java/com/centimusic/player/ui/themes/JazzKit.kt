package com.centimusic.player.ui.themes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Jazz Noir: smoky black, brass gold, cream and deep wine. */
object Jz {
    val Black = Color(0xFF0B0908)
    val Smoke = Color(0xFF17120F)
    val Card = Color(0xFF17120F)
    val Raised = Color(0xFF231B15)
    val Cream = Color(0xFFF1E6CF)
    val Muted = Color(0xFFB5A68A)
    val Faint = Color(0xFF948670)
    val Line = Color(0xFF2E251C)
    val Gold = Color(0xFFD4AF37)
    val Brass = Color(0xFFB8893A)
    val Wine = Color(0xFF7A1E2C)
    val WineHi = Color(0xFF9B2638)
}

private fun jrnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/**
 * The club: black walls, wine curtains at the sides, smoke and a spotlight falling on [spot].
 * [curtains] draws the drapes; [level] brightens the spot.
 */
fun DrawScope.drawJazzClub(spot: Offset, spotR: Float, t: Float, level: Float = 0f, curtains: Boolean = true, smoke: Boolean = true, pelmet: Boolean = true) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF15100D), Jz.Black, Color(0xFF100A09))))
    if (curtains) {
        for (side in 0..1) {
            val x0 = if (side == 0) 0f else w * 0.86f
            val folds = 4
            for (k in 0 until folds) {
                val fx = x0 + w * 0.035f * k
                drawRect(
                    Brush.horizontalGradient(listOf(Jz.Wine.copy(alpha = 0.9f), Color(0xFF3A0C14), Jz.Wine.copy(alpha = 0.9f)), startX = fx, endX = fx + w * 0.035f),
                    Offset(fx, 0f), Size(w * 0.035f, h),
                )
            }
            drawLine(Jz.Gold, Offset(if (side == 0) w * 0.14f else w * 0.86f, 0f), Offset(if (side == 0) w * 0.14f else w * 0.86f, h), 1f * density, alpha = 0.45f)
        }
        // Gold pelmet with scallops.
        if (pelmet) drawRect(Color(0xFF2A0910), Offset.Zero, Size(w, h * 0.025f))
        if (pelmet) for (k in 0 until 12) {
            drawArc(Jz.Gold, 0f, 180f, false, Offset(w * k / 12f, h * 0.012f), Size(w / 12f, h * 0.025f), alpha = 0.55f, style = Stroke(1.2f * density))
        }
    }
    // Spotlight cone from above.
    val cone = Path().apply {
        moveTo(spot.x - spotR * 0.15f, 0f)
        lineTo(spot.x + spotR * 0.15f, 0f)
        lineTo(spot.x + spotR * 1.25f, spot.y + spotR * 0.3f)
        lineTo(spot.x - spotR * 1.25f, spot.y + spotR * 0.3f)
        close()
    }
    drawPath(cone, Brush.verticalGradient(listOf(Jz.Cream.copy(alpha = 0.16f + 0.1f * level), Jz.Cream.copy(alpha = 0.04f)), 0f, spot.y + spotR))
    drawCircle(Brush.radialGradient(listOf(Jz.Cream.copy(alpha = 0.14f + 0.1f * level), Color.Transparent), spot, spotR * 1.4f), spotR * 1.4f, spot)
    if (smoke) {
        for (k in 0 until 6) {
            val c = Offset(w * (0.1f + 0.16f * k) + sin(t * 0.3f + k) * w * 0.05f, h * (0.35f + 0.5f * jrnd(k, 3)) - (t * 8f * density + k * 40f) % (h * 0.3f))
            val r = w * (0.18f + 0.1f * jrnd(k, 4))
            drawCircle(Brush.radialGradient(listOf(Jz.Cream.copy(alpha = 0.05f), Color.Transparent), c, r), r, c)
        }
    }
}

/** A vinyl record at [c]: grooves, a turning sheen and a wine label with a gold ring. */
fun DrawScope.drawJazzRecord(c: Offset, r: Float, spin: Float, label: Boolean = true) {
    drawCircle(Color(0xFF050404), r, c)
    for (k in 0 until 14) drawCircle(Color(0xFF2A2420), r * (0.42f + 0.04f * k), c, style = Stroke(0.7f * density))
    rotate(spin, c) {
        drawArc(Color.White, -60f, 35f, false, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 1.8f), alpha = 0.12f, style = Stroke(r * 0.36f))
        drawArc(Color.White, 120f, 35f, false, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 1.8f), alpha = 0.08f, style = Stroke(r * 0.36f))
    }
    drawCircle(Jz.Gold, r, c, alpha = 0.55f, style = Stroke(1.2f * density))
    if (label) {
        drawCircle(Jz.Wine, r * 0.34f, c)
        drawCircle(Jz.Gold, r * 0.34f, c, style = Stroke(r * 0.02f))
        drawCircle(Jz.Gold, r * 0.26f, c, alpha = 0.5f, style = Stroke(r * 0.01f))
        drawCircle(Jz.Black, r * 0.03f, c)
    }
}

/** A gold note drifting up from a point, for the club scenery. */
fun DrawScope.jazzNote(c: Offset, s: Float, alpha: Float, color: Color = Jz.Gold) {
    val al = alpha.coerceIn(0f, 1f)
    rotate(-20f, c) { drawOval(color, Offset(c.x - s * 0.5f, c.y - s * 0.34f), Size(s, s * 0.68f), alpha = al) }
    drawLine(color, Offset(c.x + s * 0.44f, c.y), Offset(c.x + s * 0.44f, c.y - s * 2f), s * 0.16f, alpha = al)
    drawLine(color, Offset(c.x + s * 0.44f, c.y - s * 2f), Offset(c.x + s * 1f, c.y - s * 1.5f), s * 0.16f, StrokeCap.Round, alpha = al)
}

/** An art-deco fan: rays spreading up from [c], as on a club sign. */
fun DrawScope.drawDecoFan(c: Offset, r: Float, color: Color = Jz.Gold, alpha: Float = 1f) {
    for (k in 0..8) {
        val a = (180f + k * 22.5f) * PI.toFloat() / 180f
        drawLine(color, c, Offset(c.x + kotlin.math.cos(a) * r, c.y + sin(a) * r), 1.2f * density, alpha = alpha * (if (k % 2 == 0) 1f else 0.5f))
    }
    drawArc(color, 180f, 180f, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), alpha = alpha, style = Stroke(1.2f * density))
    drawArc(color, 180f, 180f, false, Offset(c.x - r * 0.6f, c.y - r * 0.6f), Size(r * 1.2f, r * 1.2f), alpha = alpha * 0.6f, style = Stroke(1f * density))
}

/**
 * Jazz Noir mascot: a black cat with gold eyes playing a brass saxophone, tail swishing and notes
 * floating out of the bell.
 */
fun DrawScope.jazzCatMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val bob = abs(sin(t * 2f * PI.toFloat() * 0.7f)) * h * 0.04f
    val sway = sin(t * 2f * PI.toFloat() * 0.35f) * 7f
    val fur = Color(0xFF2A221C)
    val rim = Jz.Cream.copy(alpha = 0.85f)
    rotate(sway, Offset(w * 0.45f, h * 0.92f)) {
        // Tail.
        val tail = Path().apply {
            moveTo(w * 0.3f, h * 0.86f - bob)
            cubicTo(w * 0.05f, h * 0.85f, w * 0.06f + sin(t * 4f) * w * 0.06f, h * 0.55f, w * 0.14f, h * 0.48f)
        }
        drawPath(tail, fur, style = Stroke(w * 0.07f, cap = StrokeCap.Round))
        drawPath(tail, rim, style = Stroke(1f * px, cap = StrokeCap.Round))
        // Body.
        drawOval(fur, Offset(w * 0.24f, h * 0.5f - bob), Size(w * 0.4f, h * 0.42f))
        drawOval(rim, Offset(w * 0.24f, h * 0.5f - bob), Size(w * 0.4f, h * 0.42f), style = Stroke(1f * px))
        // Head with ears.
        val hc = Offset(w * 0.44f, h * 0.38f - bob)
        val hr = w * 0.17f
        for (s in listOf(-1f, 1f)) {
            val ear = Path().apply {
                moveTo(hc.x + s * hr * 0.85f, hc.y - hr * 0.2f)
                lineTo(hc.x + s * hr * 0.75f, hc.y - hr * 1.25f)
                lineTo(hc.x + s * hr * 0.15f, hc.y - hr * 0.75f)
                close()
            }
            drawPath(ear, fur)
            drawPath(ear, rim, style = Stroke(1f * px, join = StrokeJoin.Round))
        }
        drawCircle(fur, hr, hc)
        drawCircle(rim, hr, hc, style = Stroke(1f * px))
        // Gold eyes, half closed in the groove.
        for (s in listOf(-1f, 1f)) {
            drawArc(Jz.Gold, 0f, 180f, true, Offset(hc.x + s * hr * 0.42f - hr * 0.2f, hc.y - hr * 0.2f), Size(hr * 0.4f, hr * 0.32f))
        }
        drawCircle(Jz.Wine, hr * 0.08f, Offset(hc.x, hc.y + hr * 0.25f))
        // Saxophone: a brass J with a bell, held across the body.
        val sax = Path().apply {
            moveTo(hc.x + hr * 0.2f, hc.y + hr * 0.45f)
            lineTo(w * 0.58f, h * 0.62f - bob)
            cubicTo(w * 0.62f, h * 0.84f - bob, w * 0.78f, h * 0.86f - bob, w * 0.78f, h * 0.66f - bob)
        }
        drawPath(sax, Jz.Gold, style = Stroke(w * 0.065f, cap = StrokeCap.Round))
        drawPath(sax, Color(0xFFFFE9A8), alpha = 0.5f, style = Stroke(w * 0.015f, cap = StrokeCap.Round))
        val bell = Path().apply {
            moveTo(w * 0.72f, h * 0.66f - bob)
            lineTo(w * 0.84f, h * 0.66f - bob)
            lineTo(w * 0.88f, h * 0.56f - bob)
            lineTo(w * 0.68f, h * 0.56f - bob)
            close()
        }
        drawPath(bell, Jz.Gold)
        for (k in 0 until 3) drawCircle(Jz.Black, w * 0.012f, Offset(w * (0.6f + 0.02f * k), h * (0.66f + 0.05f * k) - bob))
        // Paw on the keys.
        drawCircle(fur, w * 0.05f, Offset(w * 0.6f, h * 0.7f - bob))
    }
    // Notes from the bell.
    for (k in 0 until 2) {
        val life = (t * 0.45f + k / 2f) % 1f
        jazzNote(Offset(w * (0.8f + 0.1f * life), h * (0.5f - 0.38f * life)), w * 0.07f, 1f - life)
    }
}
