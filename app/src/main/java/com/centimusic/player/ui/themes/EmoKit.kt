package com.centimusic.player.ui.themes

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.player.data.media.formatTotalDuration
import com.centimusic.player.data.media.pluralSongs
import com.centimusic.player.data.repository.Playlist
import com.centimusic.player.ui.playlists.PlaylistCover
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/*
 * The Dark design language: Emo / Gothic. Near-black smoke, a red moon, falling petals, gothic
 * spires and crows, glowing red outlines and a faint glitch on titles. Used only when the Dark
 * theme is selected; the shared components call these Emo versions behind a theme check, so
 * Light, JARVIS and Reggae are untouched.
 */

/** The Emo palette. */
object Em {
    val Black = Color(0xFF050505)
    val Night = Color(0xFF101010)
    val Card = Color(0xFF151515)
    val White = Color(0xFFFFFFFF)
    val Muted = Color(0xFF999999)
    val Red = Color(0xFFFF1744)
    val Blood = Color(0xFF8B0000)
    val Border = Color(0xFF292929)
}

// ---------------------------------------------------------------------------------------------
// Effects
// ---------------------------------------------------------------------------------------------

/** A glowing red outline drawn over and around the content (apply before clip). */
fun Modifier.emoGlowBorder(shape: Shape, width: Dp = 1.2.dp, strength: Float = 1f): Modifier = this.drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val w = width.toPx()
    drawOutline(outline, Em.Red, alpha = 0.08f * strength, style = Stroke(width = w * 7f))
    drawOutline(outline, Em.Red, alpha = 0.18f * strength, style = Stroke(width = w * 3f))
    drawOutline(outline, Em.Red, alpha = 0.9f * strength, style = Stroke(width = w))
}

/** Dark card: #151515 fading to #101010 with a #292929 hairline. */
fun Modifier.emoCard(shape: Shape): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Em.Card, Em.Night)))
    .border(1.dp, Em.Border, shape)

/** The red moon with its glow and a few craters. */
fun DrawScope.drawRedMoon(center: Offset, radius: Float, glow: Float = 1f) {
    drawCircle(Brush.radialGradient(listOf(Em.Red.copy(alpha = 0.38f * glow), Em.Blood.copy(alpha = 0.16f * glow), Color.Transparent), center = center, radius = radius * 3.2f), radius = radius * 3.2f, center = center)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFF4D63), Color(0xFFD0102E), Color(0xFF6A0014)), center = center - Offset(radius * 0.3f, radius * 0.3f), radius = radius * 1.4f),
        radius = radius,
        center = center,
    )
    val craters = listOf(Triple(-0.35f, -0.2f, 0.16f), Triple(0.25f, 0.1f, 0.22f), Triple(-0.05f, 0.45f, 0.12f), Triple(0.42f, -0.38f, 0.09f))
    for ((x, y, r) in craters) drawCircle(Color(0xFF5A0012), radius = radius * r, center = center + Offset(radius * x, radius * y), alpha = 0.35f)
}

/** A crow in flight: two curved wings. */
fun DrawScope.drawCrow(at: Offset, span: Float, color: Color, alpha: Float = 1f) {
    val p = Path().apply {
        moveTo(at.x - span, at.y - span * 0.15f)
        quadraticTo(at.x - span * 0.45f, at.y - span * 0.5f, at.x, at.y)
        quadraticTo(at.x + span * 0.45f, at.y - span * 0.5f, at.x + span, at.y - span * 0.15f)
        quadraticTo(at.x + span * 0.45f, at.y - span * 0.25f, at.x, at.y + span * 0.12f)
        quadraticTo(at.x - span * 0.45f, at.y - span * 0.25f, at.x - span, at.y - span * 0.15f)
        close()
    }
    drawPath(p, color, alpha = alpha)
}

/** A bare, twisted tree. */
fun DrawScope.drawDeadTree(base: Offset, height: Float, color: Color, alpha: Float = 1f) {
    fun branch(from: Offset, len: Float, deg: Float, w: Float, depth: Int) {
        val a = (deg * PI / 180f).toFloat()
        val to = Offset(from.x + kotlin.math.cos(a) * len, from.y + sin(a) * len)
        drawLine(color, from, to, strokeWidth = w, cap = StrokeCap.Round, alpha = alpha)
        if (depth == 0) return
        branch(to, len * 0.68f, deg - 28f, w * 0.62f, depth - 1)
        branch(to, len * 0.62f, deg + 24f, w * 0.6f, depth - 1)
    }
    branch(base, height * 0.42f, -92f, height * 0.05f, 4)
}

/** Gothic skyline: spires, a rose-window cathedral and towers, standing on [baseY]. */
fun DrawScope.drawGothicSkyline(baseY: Float, color: Color, alpha: Float = 1f) {
    val w = size.width
    val p = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, baseY)
        fun tower(x: Float, tw: Float, th: Float, spire: Float) {
            lineTo(x, baseY)
            lineTo(x, baseY - th)
            lineTo(x + tw / 2f, baseY - th - spire)
            lineTo(x + tw, baseY - th)
            lineTo(x + tw, baseY)
        }
        tower(w * 0.04f, w * 0.05f, w * 0.10f, w * 0.08f)
        tower(w * 0.12f, w * 0.08f, w * 0.16f, w * 0.14f)
        tower(w * 0.22f, w * 0.04f, w * 0.08f, w * 0.06f)
        tower(w * 0.62f, w * 0.06f, w * 0.12f, w * 0.10f)
        tower(w * 0.70f, w * 0.10f, w * 0.22f, w * 0.18f)
        tower(w * 0.82f, w * 0.06f, w * 0.13f, w * 0.10f)
        tower(w * 0.91f, w * 0.04f, w * 0.07f, w * 0.05f)
        lineTo(w, baseY)
        lineTo(w, size.height)
        close()
    }
    drawPath(p, color, alpha = alpha)
}

/** Petals scattered at fixed places (a still frame of the fall). */
fun DrawScope.drawStillPetals(count: Int, alpha: Float = 0.7f, shift: Float = 0f) {
    for (k in 0 until count) {
        val x = size.width * seed(k, 1)
        val y = size.height * ((seed(k, 2) + shift) % 1f)
        val len = (4f + 6f * seed(k, 3)) * density
        rotate(seed(k, 4) * 360f, Offset(x, y)) {
            drawOval(if (k % 6 == 0) Em.Blood else Em.Red, topLeft = Offset(x - len / 2f, y - len * 0.28f), size = Size(len, len * 0.56f), alpha = alpha * (0.4f + 0.6f * seed(k, 5)))
        }
    }
}

private fun seed(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** Grey smoke clouds drifting across the dark, with a faint red cast near [warmAt]. */
fun DrawScope.drawSmoke(blobs: Int = 26, warmAt: Offset? = null, alpha: Float = 1f, drift: Float = 0f) {
    for (k in 0 until blobs) {
        val x = size.width * (((seed(k, 11) + drift * (0.3f + 0.4f * seed(k, 15))) % 1.2f) - 0.1f)
        val y = size.height * seed(k, 12)
        val r = size.width * (0.14f + 0.3f * seed(k, 13))
        val c = Offset(x, y)
        val warm = warmAt != null && (c - warmAt).getDistance() < size.width * 0.55f && k % 3 == 0
        val tint = if (warm) Color(0xFF4A1418) else if (k % 2 == 0) Color(0xFF3A3A3A) else Color(0xFF2A2A2A)
        val a = (0.10f + 0.16f * seed(k, 14)) * alpha
        drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = a), tint.copy(alpha = a * 0.4f), Color.Transparent), center = c, radius = r), radius = r, center = c)
    }
}

/** A ragged line of pine trees standing on [baseY], up to [height] tall. */
fun DrawScope.drawPineForest(baseY: Float, height: Float, color: Color, alpha: Float = 1f, salt: Int = 0) {
    val p = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, baseY)
        var x = -size.width * 0.02f
        var k = 0
        while (x < size.width * 1.04f) {
            val w = size.width * (0.035f + 0.03f * seed(k, 21 + salt))
            val h = height * (0.45f + 0.55f * seed(k, 22 + salt))
            // Three tiers of branches per tree.
            lineTo(x, baseY)
            lineTo(x + w * 0.1f, baseY - h * 0.35f)
            lineTo(x - w * 0.05f, baseY - h * 0.35f)
            lineTo(x + w * 0.2f, baseY - h * 0.65f)
            lineTo(x + w * 0.08f, baseY - h * 0.65f)
            lineTo(x + w * 0.5f, baseY - h)
            lineTo(x + w * 0.92f, baseY - h * 0.65f)
            lineTo(x + w * 0.8f, baseY - h * 0.65f)
            lineTo(x + w * 1.05f, baseY - h * 0.35f)
            lineTo(x + w * 0.9f, baseY - h * 0.35f)
            lineTo(x + w, baseY)
            x += w * (0.7f + 0.3f * seed(k, 23 + salt))
            k++
        }
        lineTo(size.width, baseY)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(p, color, alpha = alpha)
}

/** A gothic castle: a tall keep between spired towers, a few windows lit red. Feet on [baseY]. */
fun DrawScope.drawCastle(cx: Float, baseY: Float, scale: Float, color: Color, alpha: Float = 1f, windows: Boolean = true) {
    val u = scale
    val p = Path()
    fun tower(x: Float, w: Float, h: Float, roof: Float) {
        p.moveTo(cx + x * u, baseY)
        p.lineTo(cx + x * u, baseY - h * u)
        p.lineTo(cx + (x + w / 2f) * u, baseY - (h + roof) * u)
        p.lineTo(cx + (x + w) * u, baseY - h * u)
        p.lineTo(cx + (x + w) * u, baseY)
        p.close()
    }
    // Curtain wall.
    p.addRect(androidx.compose.ui.geometry.Rect(cx - 0.9f * u, baseY - 0.38f * u, cx + 0.9f * u, baseY))
    tower(-0.95f, 0.22f, 0.7f, 0.35f)
    tower(-0.6f, 0.2f, 0.95f, 0.4f)
    tower(-0.2f, 0.4f, 1.3f, 0.6f)
    tower(0.35f, 0.2f, 0.9f, 0.42f)
    tower(0.72f, 0.24f, 0.62f, 0.32f)
    drawPath(p, color, alpha = alpha)
    if (windows) {
        val lit = listOf(Offset(-0.02f, 0.9f), Offset(0.08f, 0.6f), Offset(-0.52f, 0.6f), Offset(0.43f, 0.55f))
        for (w in lit) {
            val c = Offset(cx + w.x * u, baseY - w.y * u)
            drawRect(Em.Red, topLeft = c - Offset(0.01f * u, 0.02f * u), size = Size(0.02f * u, 0.04f * u), alpha = 0.45f * alpha)
        }
    }
}

/**
 * A lone cloaked swordsman seen in silhouette, cloak streaming in the wind, standing on a ledge.
 * [feet] is where he stands, [height] his full height.
 */
fun DrawScope.drawCloakedFigure(feet: Offset, height: Float, color: Color, alpha: Float = 1f, wind: Float = 0f) {
    val h = height
    fun o(x: Float, y: Float) = Offset(feet.x + x * h, feet.y + y * h)
    val w = wind * 0.04f
    val body = Path().apply {
        o(0.02f, -0.98f).let { moveTo(it.x, it.y) }
        o(0.11f, -0.95f).let { a -> o(0.1f, -0.85f).let { b -> quadraticTo(a.x, a.y, b.x, b.y) } }
        o(0.07f, -0.8f).let { lineTo(it.x, it.y) }
        o(0.13f, -0.74f).let { a -> o(0.12f, -0.55f).let { b -> quadraticTo(a.x, a.y, b.x, b.y) } }
        o(0.13f, -0.02f).let { lineTo(it.x, it.y) }
        o(0.04f, 0f).let { lineTo(it.x, it.y) }
        o(-0.03f, -0.02f).let { lineTo(it.x, it.y) }
        // The cloak streams back in tattered points.
        o(-0.2f, -0.05f + w).let { lineTo(it.x, it.y) }
        o(-0.34f, -0.18f + w).let { a -> o(-0.46f, -0.3f + w).let { b -> quadraticTo(a.x, a.y, b.x, b.y) } }
        o(-0.36f, -0.33f + w).let { lineTo(it.x, it.y) }
        o(-0.48f, -0.46f + w).let { lineTo(it.x, it.y) }
        o(-0.34f, -0.48f + w).let { lineTo(it.x, it.y) }
        o(-0.42f, -0.62f + w).let { lineTo(it.x, it.y) }
        o(-0.2f, -0.66f).let { a -> o(-0.08f, -0.8f).let { b -> quadraticTo(a.x, a.y, b.x, b.y) } }
        // Hood with a few loose strands of hair.
        o(-0.12f, -0.86f).let { lineTo(it.x, it.y) }
        o(-0.07f, -0.9f).let { lineTo(it.x, it.y) }
        o(-0.13f, -0.95f).let { lineTo(it.x, it.y) }
        o(-0.05f, -0.97f).let { lineTo(it.x, it.y) }
        o(-0.04f, -1.02f).let { a -> o(0.02f, -0.98f).let { b -> quadraticTo(a.x, a.y, b.x, b.y) } }
        close()
    }
    drawPath(body, color, alpha = alpha)
    // A long blade held low.
    drawLine(color, o(0.1f, -0.52f), o(0.52f, -0.16f), strokeWidth = h * 0.018f, cap = StrokeCap.Round, alpha = alpha)
    drawLine(color, o(0.06f, -0.6f), o(0.12f, -0.5f), strokeWidth = h * 0.03f, cap = StrokeCap.Round, alpha = alpha)
    // A jagged rock spire under his feet, tapering into the smoke.
    val ledge = Path().apply {
        o(-0.32f, 0.03f).let { moveTo(it.x, it.y) }
        o(-0.12f, -0.01f).let { lineTo(it.x, it.y) }
        o(0.18f, 0.0f).let { lineTo(it.x, it.y) }
        o(0.34f, 0.05f).let { lineTo(it.x, it.y) }
        o(0.24f, 0.12f).let { lineTo(it.x, it.y) }
        o(0.16f, 0.24f).let { lineTo(it.x, it.y) }
        o(0.06f, 0.2f).let { lineTo(it.x, it.y) }
        o(-0.02f, 0.34f).let { lineTo(it.x, it.y) }
        o(-0.12f, 0.16f).let { lineTo(it.x, it.y) }
        o(-0.24f, 0.1f).let { lineTo(it.x, it.y) }
        close()
    }
    drawPath(ledge, color, alpha = alpha)
}

/**
 * The Emo scene: grey smoke, a red moon at [moon] of radius [moonR], clouds drifting across it,
 * crows, gothic spires and dead trees on the horizon, and petals. [figure] adds the cloaked
 * swordsman in front of the moon.
 */
fun DrawScope.drawEmoScene(moon: Offset, moonR: Float, skyline: Boolean = true, petals: Int = 18, figure: Boolean = false, drift: Float = 0f) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0B0B), Color(0xFF141012), Color(0xFF120809), Em.Black)))
    drawSmoke(24, warmAt = moon, drift = drift)
    drawRedMoon(moon, moonR)
    // Grey clouds across the moon.
    for (k in 0 until 3) {
        val cy = moon.y + moonR * (0.2f + 0.38f * k)
        val cx = moon.x - moonR * (1.5f - 0.45f * k) + moonR * 0.3f * sin(drift * 6f + k)
        drawOval(
            Brush.verticalGradient(listOf(Color(0xFF3A3434), Color(0xFF151313)), startY = cy, endY = cy + moonR * 0.34f),
            topLeft = Offset(cx, cy),
            size = Size(moonR * (2.3f + 0.3f * k), moonR * 0.34f),
            alpha = 0.78f,
        )
    }
    if (figure) drawCloakedFigure(Offset(moon.x - moonR * 0.15f, moon.y + moonR * 1.05f), moonR * 1.25f, Color(0xFF040404), 0.97f, wind = sin(drift * 9f))
    drawCrow(moon + Offset(-moonR * 1.5f, -moonR * 0.6f), moonR * 0.2f, Color.Black, 0.9f)
    drawCrow(moon + Offset(-moonR * 1.0f, -moonR * 0.95f), moonR * 0.13f, Color.Black, 0.85f)
    drawCrow(moon + Offset(moonR * 1.4f, -moonR * 0.25f), moonR * 0.16f, Color.Black, 0.85f)
    if (skyline) {
        drawPineForest(size.height * 0.96f, size.height * 0.12f, Color(0xFF080707), 0.95f)
        drawGothicSkyline(size.height * 0.97f, Color(0xFF030303), 0.95f)
        drawDeadTree(Offset(size.width * 0.5f, size.height * 0.98f), size.height * 0.18f, Color(0xFF020202), 0.95f)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Em.Black), startY = size.height * 0.88f, endY = size.height), topLeft = Offset(0f, size.height * 0.88f), size = Size(size.width, size.height * 0.12f))
    }
    if (petals > 0) drawStillPetals(petals, 0.55f)
}

/**
 * The bottom waveform: red bars mirrored about the centre, bass in the middle, a white glint on
 * the loud ones and a dim reflection. Redraws per audio frame only.
 */
@Composable
fun EmoWaveform(pulse: ArtworkPulse, modifier: Modifier, bars: Int = 56) {
    val sens = com.centimusic.player.ui.pulse.LocalPulseSettings.current.sensitivity
    Canvas(modifier) {
        val bands = pulse.bands
        val a = pulse.activity
        pulse.level // per-frame tick
        val step = size.width / bars
        val w = step * 0.5f
        val base = size.height * 0.8f
        for (i in 0 until bars) {
            val d = abs(i - (bars - 1) / 2f) / ((bars - 1) / 2f)
            val v = if (bands.isEmpty()) 0f else {
                val x = d * (bands.size - 1)
                val lo = x.toInt().coerceIn(0, bands.size - 1)
                val hi = (lo + 1).coerceAtMost(bands.size - 1)
                ((bands[lo] + (bands[hi] - bands[lo]) * (x - lo)) * sens).coerceIn(0f, 1f)
            }
            val h = 2.dp.toPx() + base * 0.95f * v * a * (1f - 0.35f * d)
            val x = step * i + (step - w) / 2f
            drawRoundRect(Em.Red, topLeft = Offset(x - w, base - h), size = Size(w * 3f, h), cornerRadius = CornerRadius(w), alpha = 0.08f * a)
            drawRoundRect(Brush.verticalGradient(listOf(Em.Red, Em.Blood), startY = base - h, endY = base), topLeft = Offset(x, base - h), size = Size(w, h), cornerRadius = CornerRadius(w / 2f), alpha = 0.6f + 0.4f * a)
            if (v > 0.55f) drawCircle(Em.White, radius = w * 0.45f, center = Offset(x + w / 2f, base - h), alpha = a * (v - 0.4f))
            drawRoundRect(Em.Red, topLeft = Offset(x, base + 2.dp.toPx()), size = Size(w, h * 0.2f), cornerRadius = CornerRadius(w / 2f), alpha = 0.14f * a)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Components (called by the shared components when the Dark theme is on)
// ---------------------------------------------------------------------------------------------

/** A title drawn with a faint red and white glitch offset behind it. */
@Composable
fun EmoGlitchText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Em.White, maxLines: Int = Int.MAX_VALUE) {
    Box(modifier) {
        Text(text, style = style, color = Em.Red.copy(alpha = 0.55f), maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.offset(x = (-1.5).dp, y = 0.5.dp))
        Text(text, style = style, color = Color(0xFF7FE7FF).copy(alpha = 0.18f), maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.offset(x = 1.2.dp))
        Text(text, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/** Pill button: solid red glowing, or dark with a red edge. */
@Composable
fun EmoButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, filled: Boolean = false, trailingIcon: ImageVector? = null) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .height(44.dp)
            .springClick(onClick = onClick)
            .emoGlowBorder(shape, 1.dp, if (filled) 0.9f else 0.5f)
            .clip(shape)
            .background(if (filled) Brush.horizontalGradient(listOf(Em.Blood, Em.Red)) else Brush.verticalGradient(listOf(Em.Card, Em.Night)))
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Em.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = NmTheme.type.label, color = Em.White)
        if (trailingIcon != null) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(trailingIcon, contentDescription = null, tint = Em.White, modifier = Modifier.size(16.dp))
        }
    }
}

/** White title, red "See All →". */
@Composable
fun EmoSectionHeader(title: String, modifier: Modifier, action: String?, onAction: (() -> Unit)?, number: Int?) {
    Row(modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
        if (number != null) {
            Text(number.toString().padStart(2, '0'), style = NmTheme.type.sectionTitle, color = Em.Red)
            Spacer(Modifier.width(Spacing.s))
        }
        Text(title, style = NmTheme.type.sectionTitle, color = Em.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                "$action →",
                style = NmTheme.type.label.copy(fontSize = 13.sp),
                color = Em.Red,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.s),
            )
        }
    }
}

/** The CentiMusic note, white with a red glow. */
@Composable
fun EmoMark(size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 1.4f)) {
            drawCircle(Brush.radialGradient(listOf(Em.Red.copy(alpha = 0.35f), Color.Transparent)), radius = this.size.minDimension / 2f)
        }
        Icon(NmIcons.Note, null, tint = Em.White, modifier = Modifier.size(size))
    }
}

@Composable
fun EmoScreenTitle(title: String, modifier: Modifier, actions: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmoMark(22.dp)
        Spacer(Modifier.width(Spacing.m))
        EmoGlitchText(title, NmTheme.type.screenTitle, Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

/** Stat card: dark card with a red edge, red icon, big number, grey label. */
@Composable
fun EmoStatTile(icon: ImageVector, value: String, label: String, onClick: () -> Unit, modifier: Modifier, height: Dp) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .height(height)
            .springClick(onClick = onClick)
            .emoGlowBorder(shape, 1.dp, 0.45f)
            .emoCard(shape)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, null, tint = Em.Red, modifier = Modifier.size(24.dp))
        Column {
            Text(value, style = NmTheme.type.screenTitle.copy(fontSize = 30.sp, lineHeight = 34.sp), color = Em.White, maxLines = 1)
            Text(label, style = NmTheme.type.bodySmall, color = Em.Muted, maxLines = 1)
        }
    }
}

/** Icon in a dark disc with a thin red ring. */
@Composable
fun EmoIconDisc(icon: ImageVector, size: Dp, tint: Color = Em.Red) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(Em.Night, radius = r)
            drawCircle(Em.Red, radius = r - 1f * density, alpha = 0.18f, style = Stroke(width = 4f * density))
            drawCircle(Em.Red, radius = r - 1f * density, alpha = 0.8f, style = Stroke(width = 1.2f * density))
        }
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.44f))
    }
}

@Composable
fun EmoNavigationRow(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier, subtitle: String?, value: String?, iconSize: Dp, showChevron: Boolean) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 4.dp)
            .emoCard(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmoIconDisc(icon, iconSize)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = Em.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(subtitle, style = NmTheme.type.bodySmall, color = Em.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Text(value, style = NmTheme.type.bodySmall, color = Em.Muted)
            Spacer(Modifier.width(Spacing.xs))
        }
        if (showChevron) Icon(NmIcons.ChevronRight, contentDescription = null, tint = Em.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Empty-state art: the red moon behind clouds, a crow and petals, with the screen's icon. */
@Composable
fun EmoEmptyArt(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.3f
            drawRedMoon(center, r, 0.8f)
            drawOval(Color(0xFF070707), topLeft = Offset(center.x - r * 1.5f, center.y + r * 0.45f), size = Size(r * 2.4f, r * 0.34f), alpha = 0.85f)
            drawCrow(center + Offset(r * 1.15f, -r * 0.9f), r * 0.22f, Color.Black, 0.9f)
            drawStillPetals(7, 0.8f)
        }
        Box(Modifier.size(40.dp).clip(CircleShape).background(Em.Black.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Em.White, modifier = Modifier.size(20.dp))
        }
    }
}

/** Loader: three red bars that rise and fall in turn. */
@Composable
fun EmoLoader(modifier: Modifier = Modifier) {
    val phase = rememberInfiniteTransition(label = "emo").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "p",
    )
    Canvas(modifier.size(44.dp)) {
        val w = size.width / 7f
        for (k in 0 until 5) {
            val v = 0.3f + 0.7f * (0.5f + 0.5f * sin(phase.value * 2f * PI.toFloat() - k * 0.9f))
            val h = size.height * v
            drawRoundRect(if (k == 2) Em.White else Em.Red, topLeft = Offset(w * (0.5f + k * 1.3f), (size.height - h) / 2f), size = Size(w, h), cornerRadius = CornerRadius(w / 2f))
        }
    }
}

/** Chip: red-outlined when selected with a glow, dark otherwise. */
@Composable
fun EmoChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .height(36.dp)
            .springClick(onClick = onClick)
            .then(if (selected) Modifier.emoGlowBorder(shape, 1.2.dp, 1f) else Modifier)
            .clip(shape)
            .background(if (selected) Em.Blood.copy(alpha = 0.35f) else Em.Card)
            .border(1.dp, if (selected) Color.Transparent else Em.Border, shape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = NmTheme.type.label.copy(fontSize = 13.sp), color = if (selected) Em.White else Em.Muted, maxLines = 1)
    }
}

/** The play/pause button: dark centre inside a glowing red ring. */
@Composable
fun EmoPlayRing(playing: Boolean, onClick: () -> Unit, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .springClick(onClick = onClick)
            .drawWithContent {
                val r = this.size.minDimension / 2f
                drawCircle(Brush.radialGradient(listOf(Em.Red.copy(alpha = 0.35f), Color.Transparent)), radius = r)
                drawCircle(Color(0xFF0A0A0A), radius = r - 6f * density)
                drawCircle(Em.Red, radius = r - 5f * density, alpha = 0.25f, style = Stroke(width = 7f * density))
                drawCircle(Em.Red, radius = r - 5f * density, style = Stroke(width = 2.2f * density))
                drawContent()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (playing) NmIcons.Pause else NmIcons.Play, if (playing) "Pause" else "Play", tint = Em.White, modifier = Modifier.size(size * 0.34f))
    }
}

/** Playlist card: cover (or a red icon tile), name, song count and a menu dot. */
@Composable
fun EmoPlaylistRow(playlist: Playlist, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val fav = playlist.name.contains("fav", true) || playlist.name.contains("love", true)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 4.dp)
            .emoCard(shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(58.dp).clip(RoundedCornerShape(10.dp)).background(Em.Night), contentAlignment = Alignment.Center) {
            if (playlist.songs.isNotEmpty()) {
                PlaylistCover(playlist, 58.dp, corner = 10.dp)
            } else {
                Canvas(Modifier.fillMaxSize()) { drawRedMoon(Offset(size.width * 0.62f, size.height * 0.38f), size.minDimension * 0.18f, 0.6f) }
                Icon(if (fav) NmIcons.HeartFilled else NmIcons.Note, null, tint = Em.Red, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = NmTheme.type.title, color = Em.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${playlist.songs.size.pluralSongs()} · ${playlist.durationMs.formatTotalDuration()}", style = NmTheme.type.bodySmall, color = Em.Muted)
        }
        Icon(NmIcons.ChevronRight, contentDescription = null, tint = Em.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Library shortcuts as a row of chips. */
@Composable
fun EmoLibraryChips(onSongs: () -> Unit, onAlbums: () -> Unit, onArtists: () -> Unit, onPlaylists: () -> Unit, onFavorites: () -> Unit, onRecent: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        EmoChip("All Songs", true, onSongs)
        EmoChip("Albums", false, onAlbums)
        EmoChip("Artists", false, onArtists)
        EmoChip("Playlists", false, onPlaylists)
        EmoChip("Favorites", false, onFavorites)
        EmoChip("Recent", false, onRecent)
    }
}

/** One "My Library" tile on the Emo home: a red icon, a name and a count, in a dark glowing card. */
@Composable
private fun EmoHomeTile(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .height(64.dp)
            .emoGlowBorder(shape, 1.dp, 0.35f)
            .emoCard(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Brush.radialGradient(listOf(Em.Red.copy(alpha = 0.4f), Color.Transparent)), radius = size.minDimension / 2f)
            }
            Icon(icon, null, tint = Em.Red, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(Spacing.s))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = Em.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = NmTheme.type.caption, color = Em.Muted, maxLines = 1)
        }
    }
}

/** The Emo home's "My Library" grid: favourites, history, all songs and playlists. */
@Composable
fun EmoHomeTiles(
    likedCount: Int,
    playedCount: Int,
    songCount: Int,
    onFavorites: () -> Unit,
    onRecent: () -> Unit,
    onSongs: () -> Unit,
    onPlaylists: () -> Unit,
    onSeeAll: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        EmoSectionHeader("My Library", Modifier, "See All", onSeeAll, null)
        Spacer(Modifier.height(Spacing.s))
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            EmoHomeTile(NmIcons.HeartFilled, "Favorites", likedCount.pluralSongs(), onFavorites, Modifier.weight(1f))
            EmoHomeTile(NmIcons.Clock, "Recently Played", playedCount.pluralSongs(), onRecent, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Spacing.s))
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            EmoHomeTile(NmIcons.Note, "All Songs", songCount.pluralSongs(), onSongs, Modifier.weight(1f))
            EmoHomeTile(NmIcons.Queue, "Playlists", "Your mixes", onPlaylists, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Spacing.xxl))
    }
}
