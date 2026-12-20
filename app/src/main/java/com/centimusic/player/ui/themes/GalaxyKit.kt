package com.centimusic.player.ui.themes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Galaxy: deep space navy, nebula purple, star blue, a little pink and gold. */
object Gx {
    val Space = Color(0xFF070818)
    val Deep = Color(0xFF12123A)
    val Card = Color(0xFF111433)
    val Raised = Color(0xFF1A1E48)
    val White = Color(0xFFF2F0FF)
    val Muted = Color(0xFFA9A8D6)
    val Faint = Color(0xFF8584B8)
    val Line = Color(0xFF262A5C)
    val Nebula = Color(0xFFB65CFF)
    val Star = Color(0xFF5CC8FF)
    val Pink = Color(0xFFFF7AC8)
    val Gold = Color(0xFFFFD27A)
}

private fun grnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** Space: twinkling stars, nebula clouds and now and then a shooting star. */
fun DrawScope.drawGalaxySky(t: Float, stars: Int = 90, level: Float = 0f) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0C2A), Gx.Space, Color(0xFF0A0920))))
    val clouds = listOf(Triple(Offset(w * 0.85f, h * 0.2f), Gx.Nebula, 0.75f), Triple(Offset(w * 0.1f, h * 0.55f), Gx.Star, 0.6f), Triple(Offset(w * 0.6f, h * 0.9f), Gx.Pink, 0.55f))
    for ((c, col, s) in clouds) {
        val r = w * s
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.26f + 0.1f * level), Color.Transparent), c, r), r, c)
    }
    for (k in 0 until stars) {
        val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * (1f + grnd(k, 3) * 2.5f) + k))
        drawCircle(if (k % 7 == 0) Gx.Star else if (k % 11 == 0) Gx.Gold else Color.White, (0.5f + grnd(k, 4) * 1.2f) * density, Offset(w * grnd(k, 1), h * grnd(k, 2)), alpha = 0.8f * tw)
    }
    // A shooting star crosses every few seconds.
    val s = (t * 0.18f) % 1f
    if (s < 0.25f) {
        val p = s / 0.25f
        val start = Offset(w * (0.1f + 0.6f * p), h * (0.08f + 0.2f * p))
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White), Offset(start.x - w * 0.12f, start.y - h * 0.04f), start), Offset(start.x - w * 0.12f, start.y - h * 0.04f), start, 1.5f * density, alpha = 1f - p)
    }
}

/**
 * A ringed planet at [c] of radius [r] with a moon orbiting on [t]; the ring passes behind the
 * planet and in front of it.
 */
fun DrawScope.drawGalaxyPlanet(c: Offset, r: Float, t: Float, level: Float = 0f, moon: Boolean = true) {
    drawCircle(Brush.radialGradient(listOf(Gx.Nebula.copy(alpha = 0.35f + 0.25f * level), Color.Transparent), c, r * 2.2f), r * 2.2f, c)
    val ringSize = Size(r * 3.4f, r * 0.9f)
    val ringTl = Offset(c.x - ringSize.width / 2f, c.y - ringSize.height / 2f)
    rotate(-16f, c) {
        // Back half of the ring.
        clipRect(bottom = c.y) { drawOval(Gx.Star, ringTl, ringSize, alpha = 0.55f, style = Stroke(r * 0.07f)) }
    }
    drawCircle(Brush.linearGradient(listOf(Gx.Pink, Gx.Nebula, Color(0xFF3B1A78)), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)), r, c)
    // Bands.
    rotate(-16f, c) {
        clipRect(c.x - r, c.y - r, c.x + r, c.y + r) {
            for (k in 0 until 3) drawOval(Color.White, Offset(c.x - r * 1.1f, c.y - r * (0.5f - 0.35f * k)), Size(r * 2.2f, r * 0.18f), alpha = 0.08f)
        }
        clipRect(top = c.y) { drawOval(Gx.Star, ringTl, ringSize, alpha = 0.8f, style = Stroke(r * 0.07f)) }
        drawOval(Color.White, ringTl, ringSize, alpha = 0.25f, style = Stroke(r * 0.015f))
    }
    drawCircle(Color.White, r * 0.22f, Offset(c.x - r * 0.4f, c.y - r * 0.42f), alpha = 0.18f)
    if (moon) {
        val a = t * 0.9f
        val m = Offset(c.x + cos(a) * r * 2.1f, c.y + sin(a) * r * 0.75f)
        val mr = r * 0.16f
        drawCircle(Brush.radialGradient(listOf(Color.White, Gx.Muted), Offset(m.x - mr * 0.3f, m.y - mr * 0.3f), mr * 1.4f), mr, m)
    }
}

/**
 * Galaxy mascot: a little astronaut drifting in zero-g, waving, with a glowing visor and a star
 * on its antenna.
 */
fun DrawScope.galaxyAstronautMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val float = sin(t * 2f * PI.toFloat() * 0.5f) * h * 0.05f
    val tilt = sin(t * 2f * PI.toFloat() * 0.35f) * 10f
    val wave = sin(t * 2f * PI.toFloat() * 1.2f) * 30f
    val c = Offset(w / 2f, h * 0.55f + float)
    rotate(tilt, c) {
        // Backpack.
        drawRoundRect(Color(0xFFB9B8D9), Offset(c.x - w * 0.24f, c.y - h * 0.08f), Size(w * 0.48f, h * 0.3f), CornerRadius(w * 0.08f))
        // Body.
        drawRoundRect(Color.White, Offset(c.x - w * 0.18f, c.y), Size(w * 0.36f, h * 0.3f), CornerRadius(w * 0.12f))
        drawCircle(Gx.Pink, w * 0.035f, Offset(c.x - w * 0.06f, c.y + h * 0.12f))
        drawCircle(Gx.Star, w * 0.035f, Offset(c.x + w * 0.05f, c.y + h * 0.12f))
        // Arms: one waving.
        drawLine(Color.White, Offset(c.x - w * 0.16f, c.y + h * 0.06f), Offset(c.x - w * 0.32f, c.y + h * 0.18f), w * 0.1f, StrokeCap.Round)
        rotate(-wave, Offset(c.x + w * 0.16f, c.y + h * 0.06f)) {
            drawLine(Color.White, Offset(c.x + w * 0.16f, c.y + h * 0.06f), Offset(c.x + w * 0.34f, c.y - h * 0.08f), w * 0.1f, StrokeCap.Round)
        }
        // Helmet and visor.
        val hc = Offset(c.x, c.y - h * 0.1f)
        val hr = w * 0.24f
        drawCircle(Color.White, hr, hc)
        drawRoundRect(
            Brush.linearGradient(listOf(Gx.Star, Gx.Nebula, Color(0xFF231A5C)), Offset(hc.x - hr, hc.y - hr), Offset(hc.x + hr, hc.y + hr)),
            Offset(hc.x - hr * 0.72f, hc.y - hr * 0.5f), Size(hr * 1.44f, hr * 0.95f), CornerRadius(hr * 0.45f),
        )
        drawRoundRect(Color.White, Offset(hc.x - hr * 0.5f, hc.y - hr * 0.35f), Size(hr * 0.3f, hr * 0.14f), CornerRadius(hr * 0.07f), alpha = 0.7f)
        // Antenna with a star.
        drawLine(Color(0xFFB9B8D9), Offset(hc.x + hr * 0.5f, hc.y - hr * 0.8f), Offset(hc.x + hr * 0.75f, hc.y - hr * 1.35f), 1.6f * px, StrokeCap.Round)
        val star = Offset(hc.x + hr * 0.75f, hc.y - hr * 1.35f)
        val sr = hr * (0.2f + 0.05f * sin(t * 6f))
        drawLine(Gx.Gold, Offset(star.x - sr, star.y), Offset(star.x + sr, star.y), sr * 0.45f, StrokeCap.Round)
        drawLine(Gx.Gold, Offset(star.x, star.y - sr), Offset(star.x, star.y + sr), sr * 0.45f, StrokeCap.Round)
    }
    // Twinkles around.
    for (k in 0 until 3) {
        val life = (t * 0.6f + k / 3f) % 1f
        val p = Offset(w * (0.12f + 0.38f * k), h * (0.2f + 0.25f * ((k * 7) % 3) / 2f))
        drawCircle(Color.White, (1.8f * (1f - life)) * px, p, alpha = 1f - life)
    }
}
