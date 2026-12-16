package com.centimusic.player.ui.themes

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.sin

/*
 * The Reggae design language: a night-time roots session. Deep black and forest green, a tropical
 * sunset glow, palm silhouettes, red-yellow-green neon edges and rings, vinyl, and tricolour
 * frequency bars. Used only when the Reggae theme is selected; the shared components call these
 * Reggae versions behind a theme check, so Dark, Light and JARVIS are untouched.
 */

/** The Reggae palette. */
object Rg {
    val Black = Color(0xFF080A08)
    val Forest = Color(0xFF102A16)
    val Green = Color(0xFF00C853)
    val Yellow = Color(0xFFFFD600)
    val Red = Color(0xFFFF3030)
    val Orange = Color(0xFFFF9800)
    val White = Color(0xFFFFFFFF)
    val Card = Color(0xFF0F1A11)
    val CardHigh = Color(0xFF16261A)
    val Muted = Color(0xFFA9B5AB)
    val tri = listOf(Red, Yellow, Green)
}

/** Red → yellow → green across a width (or the whole element when [width] is unknown). */
fun tricolor(startX: Float = 0f, endX: Float = Float.POSITIVE_INFINITY): Brush = Brush.horizontalGradient(Rg.tri, startX = startX, endX = endX)

// ---------------------------------------------------------------------------------------------
// Effects
// ---------------------------------------------------------------------------------------------

/**
 * A red-yellow-green neon edge with a soft glow, drawn over the content and outside it (apply
 * before clip). [strength] 0..1 dims it for quiet cards.
 */
fun Modifier.reggaeGlowBorder(shape: Shape, width: Dp = 1.5.dp, strength: Float = 1f): Modifier = this.drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val brush = Brush.linearGradient(Rg.tri, start = Offset.Zero, end = Offset(size.width, size.height))
    val w = width.toPx()
    // Glow: wider, fainter strokes under the line.
    drawOutline(outline, brush, alpha = 0.10f * strength, style = Stroke(width = w * 6f))
    drawOutline(outline, brush, alpha = 0.18f * strength, style = Stroke(width = w * 3f))
    drawOutline(outline, brush, alpha = strength, style = Stroke(width = w))
}

/** Dark green-black card surface. */
fun Modifier.reggaeCardBackground(): Modifier = this.background(Brush.verticalGradient(listOf(Rg.CardHigh, Rg.Card)))

/** A palm tree silhouette rooted at [base], [height] tall, leaning by [lean] (−1…1). */
fun DrawScope.drawPalm(base: Offset, height: Float, lean: Float, color: Color, alpha: Float = 1f) {
    val top = Offset(base.x + lean * height * 0.35f, base.y - height)
    // Trunk: a tapered curve.
    val trunk = Path().apply {
        val w0 = height * 0.045f
        val w1 = height * 0.018f
        moveTo(base.x - w0, base.y)
        quadraticTo(base.x + lean * height * 0.25f - w0, base.y - height * 0.55f, top.x - w1, top.y)
        lineTo(top.x + w1, top.y)
        quadraticTo(base.x + lean * height * 0.25f + w0, base.y - height * 0.55f, base.x + w0, base.y)
        close()
    }
    drawPath(trunk, color, alpha = alpha)
    // Fronds: curved leaves drooping out of the crown.
    val angles = floatArrayOf(-170f, -140f, -110f, -75f, -40f, -10f, 20f)
    for ((i, deg) in angles.withIndex()) {
        val a = (deg * PI / 180f).toFloat()
        val len = height * (0.42f + 0.08f * ((i * 37) % 3))
        val tip = Offset(top.x + kotlin.math.cos(a) * len, top.y + sin(a) * len * 0.55f + len * 0.35f)
        val ctrl = Offset(top.x + kotlin.math.cos(a) * len * 0.55f, top.y + sin(a) * len * 0.7f - len * 0.12f)
        val leaf = Path().apply {
            moveTo(top.x, top.y)
            quadraticTo(ctrl.x, ctrl.y - height * 0.05f, tip.x, tip.y)
            quadraticTo(ctrl.x, ctrl.y + height * 0.03f, top.x, top.y)
            close()
        }
        drawPath(leaf, color, alpha = alpha)
    }
}

/** The sunset: a warm orange-red glow sinking behind the scene. */
fun DrawScope.drawSunset(center: Offset, radius: Float, strength: Float = 1f) {
    drawCircle(
        Brush.radialGradient(
            listOf(Rg.Orange.copy(alpha = 0.55f * strength), Rg.Red.copy(alpha = 0.22f * strength), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(Brush.radialGradient(listOf(Rg.Yellow.copy(alpha = 0.35f * strength), Color.Transparent), center = center, radius = radius * 0.35f), radius = radius * 0.35f, center = center)
}

/** The Reggae backdrop scene: black to forest green, a sunset, palms at the edges. */
fun DrawScope.drawReggaeScene(sunset: Offset, sunsetRadius: Float, palms: Boolean = true) {
    drawRect(Brush.verticalGradient(listOf(Rg.Black, Color(0xFF0A140C), Rg.Forest.copy(alpha = 0.9f), Rg.Black)))
    drawSunset(sunset, sunsetRadius)
    if (palms) {
        val ink = Color(0xFF030503)
        drawPalm(Offset(-size.width * 0.02f, size.height * 1.02f), size.height * 0.42f, 0.55f, ink, 0.9f)
        drawPalm(Offset(size.width * 0.08f, size.height * 1.02f), size.height * 0.30f, 0.3f, ink, 0.85f)
        drawPalm(Offset(size.width * 1.03f, size.height * 1.02f), size.height * 0.38f, -0.5f, ink, 0.9f)
    }
}

/** A thin red-yellow-green rule. */
fun DrawScope.drawReggaeRule() {
    drawLine(tricolor(endX = size.width), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1f * density, alpha = 0.45f)
}

/**
 * The bottom frequency visualizer: bars from the measured spectrum, bass on the left, coloured
 * red to yellow to green across, with a faint reflection. Redraws per audio frame only.
 */
@Composable
fun ReggaeFrequencyBars(pulse: ArtworkPulse, modifier: Modifier, bars: Int = 48) {
    val sens = com.centimusic.player.ui.pulse.LocalPulseSettings.current.sensitivity
    Canvas(modifier) {
        val bands = pulse.bands
        val a = pulse.activity
        pulse.level // per-frame tick
        val step = size.width / bars
        val w = step * 0.62f
        val base = size.height * 0.78f
        val brush = tricolor(endX = size.width)
        for (i in 0 until bars) {
            val x01 = i / (bars - 1f)
            val v = if (bands.isEmpty()) 0f else {
                val x = x01 * (bands.size - 1)
                val lo = x.toInt().coerceIn(0, bands.size - 1)
                val hi = (lo + 1).coerceAtMost(bands.size - 1)
                (bands[lo] + (bands[hi] - bands[lo]) * (x - lo)) * sens
            }
            val h = (2.dp.toPx() + base * 0.96f * (v * a).coerceIn(0f, 1f))
            val x = step * i + (step - w) / 2f
            drawRoundRect(brush, topLeft = Offset(x, base - h), size = Size(w, h), cornerRadius = CornerRadius(w / 2f), alpha = 0.55f + 0.45f * a)
            // Reflection.
            drawRoundRect(brush, topLeft = Offset(x, base + 2.dp.toPx()), size = Size(w, h * 0.22f), cornerRadius = CornerRadius(w / 2f), alpha = 0.16f * a)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Components (called by the shared components when the Reggae theme is on)
// ---------------------------------------------------------------------------------------------

/** Pill button: yellow fill with dark text, or a dark pill with a neon edge. */
@Composable
fun ReggaeButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, filled: Boolean = false, trailingIcon: ImageVector? = null) {
    val shape = RoundedCornerShape(50)
    val content = if (filled) Rg.Black else Rg.White
    Row(
        modifier
            .height(44.dp)
            .springClick(onClick = onClick)
            .then(if (filled) Modifier else Modifier.reggaeGlowBorder(shape, 1.2.dp, 0.8f))
            .clip(shape)
            .background(if (filled) Brush.horizontalGradient(listOf(Rg.Yellow, Color(0xFFFFE34D))) else Brush.verticalGradient(listOf(Rg.CardHigh, Rg.Card)))
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = NmTheme.type.label, color = content)
        if (trailingIcon != null) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(trailingIcon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        }
    }
}

/** Bold white title with a yellow "See all →". */
@Composable
fun ReggaeSectionHeader(title: String, modifier: Modifier, action: String?, onAction: (() -> Unit)?, number: Int?) {
    Row(modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
        if (number != null) {
            Text(number.toString().padStart(2, '0'), style = NmTheme.type.sectionTitle, color = Rg.Yellow)
            Spacer(Modifier.width(Spacing.s))
        }
        Text(title, style = NmTheme.type.sectionTitle, color = Rg.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                "$action →",
                style = NmTheme.type.label.copy(fontSize = 13.sp),
                color = Rg.Yellow,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.s),
            )
        }
    }
}

/** Screen title with the note mark, like the reference header. */
@Composable
fun ReggaeScreenTitle(title: String, modifier: Modifier, actions: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReggaeMark(26.dp)
        Spacer(Modifier.width(Spacing.m))
        Text(title, style = NmTheme.type.screenTitle, color = Rg.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        actions()
    }
}

/** The CentiMusic note in red-yellow-green. */
@Composable
fun ReggaeMark(size: Dp) {
    Icon(
        NmIcons.Note,
        null,
        tint = Color.White,
        modifier = Modifier
            .size(size)
            // Tint the white note with the gradient, in its own layer so only the note is coloured.
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(listOf(Rg.Red, Rg.Yellow, Rg.Green)), blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
            },
    )
}

/** Stat card: dark green card with a neon edge, a coloured icon, a big number and a label. */
@Composable
fun ReggaeStatTile(icon: ImageVector, value: String, label: String, onClick: () -> Unit, modifier: Modifier, height: Dp) {
    val shape = RoundedCornerShape(18.dp)
    val tint = if (label.contains("Liked", true) || label.contains("Favo", true)) Rg.Red else Rg.Yellow
    Column(
        modifier
            .height(height)
            .springClick(onClick = onClick)
            .reggaeGlowBorder(shape, 1.2.dp, 0.7f)
            .clip(shape)
            .reggaeCardBackground()
            .padding(Spacing.l),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
        Column {
            Text(value, style = NmTheme.type.screenTitle.copy(fontSize = 30.sp, lineHeight = 34.sp), color = Rg.White, maxLines = 1)
            Text(label, style = NmTheme.type.bodySmall, color = Rg.Muted, maxLines = 1)
        }
    }
}

/** Icon on a small dark disc with a red-yellow-green ring. */
@Composable
fun ReggaeIconDisc(icon: ImageVector, size: Dp, tint: Color = Rg.Yellow) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(Rg.Card, radius = r)
            drawCircle(Brush.sweepGradient(Rg.tri + Rg.tri.first(), center = center), radius = r - 1f * density, style = Stroke(width = 1.6f * density))
        }
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.44f))
    }
}

/** List row card: icon, title, count, chevron, on dark green with a faint neon edge. */
@Composable
fun ReggaeNavigationRow(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier, subtitle: String?, value: String?, iconSize: Dp, showChevron: Boolean) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 4.dp)
            .reggaeGlowBorder(shape, 1.dp, 0.35f)
            .clip(shape)
            .reggaeCardBackground()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReggaeIconDisc(icon, iconSize)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = Rg.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(subtitle, style = NmTheme.type.bodySmall, color = Rg.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Text(value, style = NmTheme.type.bodySmall, color = Rg.Muted)
            Spacer(Modifier.width(Spacing.xs))
        }
        if (showChevron) Icon(NmIcons.ChevronRight, contentDescription = null, tint = Rg.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Empty-state art: a vinyl record ringed red-yellow-green on a sunset, with the screen's icon. */
@Composable
fun ReggaeEmptyArt(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawSunset(center, size.minDimension * 0.6f, 0.7f)
            val r = size.minDimension * 0.36f
            drawCircle(Color(0xFF050605), radius = r)
            var g = r * 0.5f
            while (g < r * 0.96f) {
                drawCircle(Color.White, radius = g, alpha = 0.07f, style = Stroke(width = 0.7f * density))
                g += 2.6f * density
            }
            for (k in 0 until 3) {
                drawArc(Rg.tri[k], -90f + k * 120f, 112f, false, Offset(center.x - r * 1.14f, center.y - r * 1.14f), Size(r * 2.28f, r * 2.28f), style = Stroke(width = 3f * density, cap = StrokeCap.Round))
            }
            drawCircle(Brush.sweepGradient(Rg.tri + Rg.tri.first(), center = center), radius = r * 0.36f)
            drawCircle(Color(0xFF050605), radius = r * 0.27f)
        }
        Icon(icon, null, tint = Rg.Yellow, modifier = Modifier.size(22.dp))
    }
}

/** Loader: three bars in the three colours, rising and falling in turn. */
@Composable
fun ReggaeLoader(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "skank")
    val phase = t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "p",
    )
    Canvas(modifier.size(44.dp)) {
        val w = size.width / 5f
        for (k in 0 until 3) {
            val v = 0.35f + 0.65f * (0.5f + 0.5f * sin((phase.value * 2f * PI.toFloat()) - k * 1.1f))
            val h = size.height * v
            drawRoundRect(Rg.tri[k], topLeft = Offset(w * (0.5f + k * 1.6f), size.height - h), size = Size(w, h), cornerRadius = CornerRadius(w / 2f))
        }
    }
}

/** Yellow chip, selected or outlined (Library filters). */
@Composable
fun ReggaeChip(text: String, icon: ImageVector?, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .height(38.dp)
            .springClick(onClick = onClick)
            .then(if (selected) Modifier else Modifier.reggaeGlowBorder(shape, 1.dp, 0.4f))
            .clip(shape)
            .background(if (selected) Rg.Yellow else Rg.Card)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (selected) Rg.Black else Rg.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = NmTheme.type.label.copy(fontSize = 13.sp), color = if (selected) Rg.Black else Rg.White, maxLines = 1)
    }
}

/** A circular glowing play/pause: dark centre inside a red-yellow-green ring. */
@Composable
fun ReggaePlayRing(playing: Boolean, onClick: () -> Unit, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .springClick(onClick = onClick)
            .drawWithContent {
                val r = this.size.minDimension / 2f
                val ring = Brush.sweepGradient(listOf(Rg.Red, Rg.Yellow, Rg.Green, Rg.Red), center = center)
                drawCircle(ring, radius = r - 2f * density, alpha = 0.25f, style = Stroke(width = 8f * density))
                drawCircle(Color(0xFF0B0F0B), radius = r - 5f * density)
                drawCircle(ring, radius = r - 3f * density, style = Stroke(width = 3f * density))
                drawContent()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (playing) NmIcons.Pause else NmIcons.Play, if (playing) "Pause" else "Play", tint = Rg.White, modifier = Modifier.size(size * 0.36f))
    }
}
