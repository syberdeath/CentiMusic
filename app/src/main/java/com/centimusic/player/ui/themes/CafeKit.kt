package com.centimusic.player.ui.themes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Lo-fi Café: latte cream, espresso ink, caramel, sage and a rainy-window blue. */
object Cf {
    val Paper = Color(0xFFF4EADB)
    val Cream = Color(0xFFFBF4EA)
    val Latte = Color(0xFFEBDDC9)
    val Ink = Color(0xFF3A2A21)
    val Muted = Color(0xFF6E5A4C)
    val Faint = Color(0xFF7D6A5C)
    val Line = Color(0xFFE2D3BF)
    val Caramel = Color(0xFFB8652B)
    val Sage = Color(0xFF6F8F6A)
    val Rose = Color(0xFFD58A7C)
    val Rain = Color(0xFF7C8FA6)
    val Wood = Color(0xFF8A6A52)
    val Lamp = Color(0xFFF2B872)
    val Night = Color(0xFF4A5874)
}

private fun crnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/**
 * The café corner: a warm wall, a hanging lamp, and an arched window onto a rainy night with
 * blurred city lights. Rain falls with [t]; [level] warms the lamp. [window] is where the window sits.
 */
fun DrawScope.drawCafeScene(window: Rect, t: Float, level: Float = 0f, lamp: Offset? = null, plant: Boolean = true) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF7EFE3), Cf.Paper, Color(0xFFEEDFCB))))
    // Lamp glow on the wall.
    if (lamp != null) {
        drawCircle(Brush.radialGradient(listOf(Cf.Lamp.copy(alpha = 0.45f + 0.2f * level), Color.Transparent), lamp, w * 0.55f), w * 0.55f, lamp)
    }
    // Window: an arch with night outside.
    val arch = Path().apply {
        val r = window.width / 2f
        moveTo(window.left, window.bottom)
        lineTo(window.left, window.top + r)
        arcTo(Rect(window.left, window.top, window.right, window.top + 2f * r), 180f, 180f, false)
        lineTo(window.right, window.bottom)
        close()
    }
    clipPath(arch) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2F3A52), Cf.Night, Color(0xFF8C8FA0)), startY = window.top, endY = window.bottom), window.topLeft, window.size)
        // Bokeh city lights.
        for (k in 0 until 14) {
            val c = Offset(window.left + window.width * crnd(k, 1), window.top + window.height * (0.45f + 0.5f * crnd(k, 2)))
            val r = window.width * (0.04f + 0.06f * crnd(k, 3))
            val col = if (k % 3 == 0) Cf.Lamp else if (k % 3 == 1) Color(0xFFFFD9A0) else Cf.Rose
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.55f), Color.Transparent), c, r), r, c)
        }
        // Rain streaks and drops on the glass.
        val streaks = 34
        for (k in 0 until streaks) {
            val x = window.left + window.width * crnd(k, 5)
            val y = window.top + window.height * ((crnd(k, 6) + t * (0.35f + 0.3f * crnd(k, 7))) % 1f)
            drawLine(Color.White, Offset(x, y), Offset(x - window.width * 0.02f, y + window.height * 0.07f), 1f * density, alpha = 0.35f)
        }
        for (k in 0 until 12) {
            val c = Offset(window.left + window.width * crnd(k, 9), window.top + window.height * crnd(k, 10))
            drawCircle(Color.White, (1.2f + 1.6f * crnd(k, 11)) * density, c, alpha = 0.5f)
        }
    }
    // Frame and mullions.
    val frame = 3.5f * density
    drawPath(arch, Cf.Wood, style = Stroke(frame * 1.6f))
    drawLine(Cf.Wood, Offset(window.center.x, window.top), Offset(window.center.x, window.bottom), frame)
    drawLine(Cf.Wood, Offset(window.left, window.top + window.height * 0.55f), Offset(window.right, window.top + window.height * 0.55f), frame)
    // Sill.
    drawRoundRect(Cf.Wood, Offset(window.left - frame * 3f, window.bottom - frame * 0.5f), Size(window.width + frame * 6f, frame * 3f), CornerRadius(frame))
    if (plant) {
        // A little potted plant on the sill.
        val pot = Offset(window.right - window.width * 0.18f, window.bottom - frame * 0.5f)
        val ps = window.width * 0.13f
        val potPath = Path().apply {
            moveTo(pot.x - ps * 0.5f, pot.y - ps * 0.8f)
            lineTo(pot.x + ps * 0.5f, pot.y - ps * 0.8f)
            lineTo(pot.x + ps * 0.38f, pot.y)
            lineTo(pot.x - ps * 0.38f, pot.y)
            close()
        }
        for (k in 0 until 5) {
            val a = (-150f + k * 30f) * PI.toFloat() / 180f
            val sway = sin(t * 1.3f + k) * 3f
            rotate(sway, Offset(pot.x, pot.y - ps * 0.8f)) {
                val tip = Offset(pot.x + kotlin.math.cos(a) * ps * 1.1f, pot.y - ps * 0.8f + sin(a) * ps * 1.1f)
                drawLine(Cf.Sage, Offset(pot.x, pot.y - ps * 0.8f), tip, ps * 0.28f, StrokeCap.Round)
            }
        }
        drawPath(potPath, Cf.Caramel)
    }
    // Hanging lamp.
    if (lamp != null) {
        drawLine(Cf.Ink, Offset(lamp.x, 0f), Offset(lamp.x, lamp.y - w * 0.04f), 1.2f * density, alpha = 0.7f)
        val shade = Path().apply {
            moveTo(lamp.x - w * 0.02f, lamp.y - w * 0.045f)
            lineTo(lamp.x + w * 0.02f, lamp.y - w * 0.045f)
            lineTo(lamp.x + w * 0.06f, lamp.y)
            lineTo(lamp.x - w * 0.06f, lamp.y)
            close()
        }
        drawPath(shade, Cf.Ink)
        drawCircle(Color(0xFFFFE6B8), w * 0.018f, Offset(lamp.x, lamp.y + w * 0.008f))
    }
}

/**
 * Lo-fi Café mascot: a cream mug with a caramel band and a sleepy smile, swaying to the beat while
 * steam curls up from it.
 */
fun DrawScope.cafeMugMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val bounce = abs(sin(t * 2f * PI.toFloat() * 0.8f)) * h * 0.05f
    val tilt = sin(t * 2f * PI.toFloat() * 0.4f) * 6f
    // Steam.
    for (k in 0 until 3) {
        val life = (t * 0.5f + k / 3f) % 1f
        val x0 = w * (0.36f + 0.12f * k)
        val y0 = h * 0.34f - bounce
        val p = Path().apply {
            moveTo(x0, y0)
            cubicTo(x0 - w * 0.07f, y0 - h * 0.08f, x0 + w * 0.07f, y0 - h * 0.14f, x0 + sin(t * 3f + k) * w * 0.03f, y0 - h * 0.24f)
        }
        drawPath(p, Cf.Muted, alpha = (0.75f - 0.6f * life), style = Stroke(2f * px, cap = StrokeCap.Round))
    }
    rotate(tilt, Offset(w / 2f, h * 0.9f)) {
        val left = w * 0.2f
        val top = h * 0.36f - bounce
        val mw = w * 0.5f
        val mh = h * 0.5f
        // Handle.
        drawArc(Cf.Ink, -90f, 180f, false, Offset(left + mw - w * 0.1f, top + mh * 0.18f), Size(w * 0.22f, mh * 0.5f), style = Stroke(3.2f * px))
        // Body.
        drawRoundRect(Cf.Cream, Offset(left, top), Size(mw, mh), CornerRadius(mw * 0.12f, mw * 0.2f))
        drawRoundRect(Cf.Caramel, Offset(left, top + mh * 0.62f), Size(mw, mh * 0.14f))
        drawRoundRect(Cf.Ink, Offset(left, top), Size(mw, mh), CornerRadius(mw * 0.12f, mw * 0.2f), style = Stroke(2.4f * px))
        // Coffee at the rim.
        drawOval(Color(0xFF6B4532), Offset(left + mw * 0.06f, top - mh * 0.04f), Size(mw * 0.88f, mh * 0.12f))
        drawOval(Cf.Ink, Offset(left, top - mh * 0.06f), Size(mw, mh * 0.16f), style = Stroke(2.4f * px))
        // Face: closed happy eyes, blush and a little smile.
        val ey = top + mh * 0.36f
        for (s in listOf(-1f, 1f)) {
            val ex = left + mw / 2f + s * mw * 0.18f
            drawArc(Cf.Ink, 200f, 140f, false, Offset(ex - mw * 0.07f, ey - mh * 0.04f), Size(mw * 0.14f, mh * 0.1f), style = Stroke(2f * px, cap = StrokeCap.Round))
            drawCircle(Cf.Rose, mw * 0.06f, Offset(ex + s * mw * 0.04f, ey + mh * 0.1f), alpha = 0.7f)
        }
        drawArc(Cf.Ink, 20f, 140f, false, Offset(left + mw * 0.42f, ey + mh * 0.04f), Size(mw * 0.16f, mh * 0.1f), style = Stroke(2f * px, cap = StrokeCap.Round))
    }
}
