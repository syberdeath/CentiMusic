package com.centimusic.messages.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.Scene
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * CentiMessage's emblem in CentiMusic's later themes: a disc in the theme's colours with a charge
 * ring and the theme's own motif in the middle (a pixel heart, a striped sun, a leaf, a
 * snowflake, a tape reel, a bolt, a paint splat, a heart, a sheriff's star or a note).
 */
internal fun DrawScope.moreEmblem(c: NmColors, charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val o = Offset(size.width / 2f, size.height / 2f)
    drawCircle(c.surfaceHigh, r * 0.86f, o)
    drawCircle(c.divider, r * 0.86f, o, style = Stroke(r * 0.08f))
    drawArc(c.accent, -90f, 360f * charge.coerceIn(0f, 1f), false, Offset(o.x - r * 0.86f, o.y - r * 0.86f), Size(r * 1.72f, r * 1.72f), style = Stroke(r * 0.08f, cap = StrokeCap.Round))
    rotate(spin, o) {
        for (k in 0 until 12) {
            val a = k * PI.toFloat() / 6f
            drawCircle(c.gold, r * 0.025f, Offset(o.x + cos(a) * r * 0.72f, o.y + sin(a) * r * 0.72f), alpha = 0.7f)
        }
    }
    val s = r * 0.42f * (0.92f + 0.08f * pulse)
    when (c.scene) {
        Scene.ARCADE -> {
            val px = s / 3.5f
            val rows = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
            rows.forEachIndexed { y, row -> row.forEachIndexed { x, ch -> if (ch == '#') drawRect(c.accent, Offset(o.x - px * 2.5f + x * px, o.y - px * 2.5f + y * px), Size(px + 0.5f, px + 0.5f)) } }
        }
        Scene.SYNTH -> {
            drawCircle(c.accent, s, o)
            for (k in 0 until 4) drawRect(c.surfaceHigh, Offset(o.x - s, o.y + s * (0.05f + 0.22f * k)), Size(s * 2f, s * 0.05f * (k + 1)))
        }
        Scene.FOREST -> {
            val p = Path().apply {
                moveTo(o.x - s, o.y + s * 0.4f)
                cubicTo(o.x - s * 0.4f, o.y - s * 0.9f, o.x + s * 0.6f, o.y - s * 0.9f, o.x + s, o.y - s * 0.6f)
                cubicTo(o.x + s * 0.7f, o.y + s * 0.5f, o.x - s * 0.2f, o.y + s * 0.9f, o.x - s, o.y + s * 0.4f)
                close()
            }
            drawPath(p, c.accent)
            drawLine(c.surfaceHigh, Offset(o.x - s * 0.8f, o.y + s * 0.35f), Offset(o.x + s * 0.7f, o.y - s * 0.45f), r * 0.04f)
        }
        Scene.WINTER -> rotate(spin * 0.5f, o) {
            for (k in 0 until 6) {
                val a = k * PI.toFloat() / 3f
                val tip = Offset(o.x + cos(a) * s, o.y + sin(a) * s)
                drawLine(c.accent, o, tip, r * 0.06f, StrokeCap.Round)
                val m = Offset(o.x + cos(a) * s * 0.55f, o.y + sin(a) * s * 0.55f)
                for (d in listOf(-0.7f, 0.7f)) drawLine(c.accent, m, Offset(m.x + cos(a + d) * s * 0.3f, m.y + sin(a + d) * s * 0.3f), r * 0.05f, StrokeCap.Round)
            }
        }
        Scene.CASSETTE -> {
            drawCircle(Color(0xFF4A2E1E), s, o)
            drawCircle(Color(0xFFF7F3EA), s * 0.55f, o)
            rotate(spin * 3f, o) { for (k in 0 until 6) { val a = k * PI.toFloat() / 3f; drawLine(c.textPrimary, Offset(o.x + cos(a) * s * 0.15f, o.y + sin(a) * s * 0.15f), Offset(o.x + cos(a) * s * 0.45f, o.y + sin(a) * s * 0.45f), r * 0.05f, StrokeCap.Round) } }
        }
        Scene.ROCK -> {
            val p = Path().apply {
                moveTo(o.x + s * 0.3f, o.y - s); lineTo(o.x - s * 0.45f, o.y + s * 0.1f); lineTo(o.x - s * 0.02f, o.y + s * 0.1f)
                lineTo(o.x - s * 0.3f, o.y + s); lineTo(o.x + s * 0.5f, o.y - s * 0.15f); lineTo(o.x + s * 0.05f, o.y - s * 0.15f); close()
            }
            drawPath(p, c.gold)
            drawPath(p, c.accent, style = Stroke(r * 0.04f))
        }
        Scene.GRAFFITI -> {
            for (k in 0 until 12) {
                val a = k * PI.toFloat() / 6f
                drawCircle(c.accent, s * (0.25f + 0.12f * ((k * 7) % 3)), Offset(o.x + cos(a) * s * 0.55f, o.y + sin(a) * s * 0.55f))
            }
            drawCircle(c.accent, s * 0.65f, o)
            drawCircle(c.gold, s * 0.2f, Offset(o.x + s * 0.9f, o.y - s * 0.8f))
        }
        Scene.KAWAII -> {
            val p = Path().apply {
                moveTo(o.x, o.y + s * 0.9f)
                cubicTo(o.x - s * 1.3f, o.y + s * 0.1f, o.x - s * 0.9f, o.y - s * 1.1f, o.x, o.y - s * 0.4f)
                cubicTo(o.x + s * 0.9f, o.y - s * 1.1f, o.x + s * 1.3f, o.y + s * 0.1f, o.x, o.y + s * 0.9f)
                close()
            }
            drawPath(p, c.accent)
            drawCircle(Color.White, s * 0.14f, Offset(o.x - s * 0.45f, o.y - s * 0.3f), alpha = 0.8f)
        }
        Scene.WESTERN -> {
            val p = Path()
            for (i in 0 until 12) {
                val rr = if (i % 2 == 0) s else s * 0.5f
                val a = (-90f + i * 30f) * PI.toFloat() / 180f
                if (i == 0) p.moveTo(o.x + cos(a) * rr, o.y + sin(a) * rr) else p.lineTo(o.x + cos(a) * rr, o.y + sin(a) * rr)
            }
            p.close()
            drawPath(p, c.gold)
            drawCircle(c.accent, s * 0.25f, o)
        }
        Scene.CLASSICAL -> {
            drawOval(c.accent, Offset(o.x - s * 0.6f, o.y + s * 0.2f), Size(s * 0.8f, s * 0.55f))
            drawLine(c.accent, Offset(o.x + s * 0.15f, o.y + s * 0.45f), Offset(o.x + s * 0.15f, o.y - s * 0.9f), r * 0.06f)
            drawLine(c.accent, Offset(o.x + s * 0.15f, o.y - s * 0.9f), Offset(o.x + s * 0.7f, o.y - s * 0.4f), r * 0.06f, StrokeCap.Round)
        }
        Scene.CLOVER -> drawPath(com.centi.kit.components.cloverPath(o, s * 1.15f, spin * 0.5f), c.accent)
        Scene.WALLPAPER -> drawPath(com.centi.kit.components.cookie(o, s * 1.1f, 8, spin * 0.01f, 0.1f), c.accent)
        else -> drawCircle(c.accent, s, o)
    }
}
