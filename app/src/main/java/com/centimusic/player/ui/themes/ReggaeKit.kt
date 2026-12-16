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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The Reggae design language: a dancehall sound-system poster. Condensed poster type (Anton) and
 * slab woodtype (Alfa Slab One), cream poster-paper blocks with hard, slightly misregistered
 * print shadows, torn red-gold-green brush stripes, sunbursts, halftone print dots, stars, and
 * speaker boxes instead of icons.
 */

/** Poster fonts, both SIL Open Font License, bundled. */
object ReggaeFonts {
    val Poster = FontFamily(Font(com.centimusic.player.R.font.anton, FontWeight.Normal))
    val Slab = FontFamily(Font(com.centimusic.player.R.font.alfa_slab_one, FontWeight.Normal))
}

/** Poster ink and paper. */
val ReggaeInk = Color(0xFF160F08)
val ReggaePaper = Color(0xFFF6E7C8)

// ---------------------------------------------------------------------------------------------
// Print effects
// ---------------------------------------------------------------------------------------------

/** A hard, offset print shadow behind the element (apply before clip/background). */
fun Modifier.posterShadow(color: Color, corner: Dp = 8.dp, dx: Dp = 4.dp, dy: Dp = 4.dp): Modifier = this.drawBehind {
    drawRoundRect(color, topLeft = Offset(dx.toPx(), dy.toPx()), size = size, cornerRadius = CornerRadius(corner.toPx()))
}

/** Halftone print dots, growing towards the bottom (or the top when [fromTop]). */
fun Modifier.halftone(color: Color, alpha: Float = 0.10f, step: Dp = 7.dp, fromTop: Boolean = false): Modifier = this.drawBehind {
    drawHalftone(color, alpha, step.toPx(), fromTop)
}

fun DrawScope.drawHalftone(color: Color, alpha: Float, step: Float, fromTop: Boolean, top: Float = 0f) {
    var y = top + step / 2f
    var row = 0
    while (y < size.height) {
        val t = ((y - top) / (size.height - top)).coerceIn(0f, 1f)
        val f = if (fromTop) 1f - t else t
        val r = step * 0.46f * f * f
        if (r > 0.35f) {
            var x = if (row % 2 == 0) step / 2f else step
            while (x < size.width) {
                drawCircle(color, radius = r, center = Offset(x, y), alpha = alpha)
                x += step
            }
        }
        y += step
        row++
    }
}

/** Alternating red, gold and green rays fading out from [center]. */
fun DrawScope.drawSunburst(center: Offset, radius: Float, rays: Int = 28, rotation: Float = 0f, alpha: Float = 0.10f) {
    val step = 360f / rays
    for (i in 0 until rays step 2) {
        val c = ReggaeTheme.tri[(i / 2) % 3]
        drawArc(
            Brush.radialGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = alpha * 0.4f), Color.Transparent), center = center, radius = radius),
            rotation + i * step, step, true,
            topLeft = Offset(center.x - radius, center.y - radius), size = Size(radius * 2, radius * 2),
        )
    }
}

/** Three torn bands, red over gold over green, like a brushed stripe on a poster. */
fun DrawScope.drawBrushStripe(seed: Int = 3) {
    val rnd = java.util.Random(seed.toLong())
    val bh = size.height / 3f
    for (b in 0 until 3) {
        val top = b * bh
        val bottom = top + bh + 0.5f
        val path = Path().apply {
            moveTo(rnd.nextFloat() * bh * 1.4f, top)
            var x = 0f
            // Ragged top edge.
            while (x < size.width) {
                lineTo(x, top + (rnd.nextFloat() - 0.5f) * bh * 0.18f)
                x += bh * 1.6f
            }
            lineTo(size.width - rnd.nextFloat() * bh * 2f, top)
            lineTo(size.width - rnd.nextFloat() * bh * 2f, bottom)
            lineTo(rnd.nextFloat() * bh * 1.4f, bottom)
            close()
        }
        drawPath(path, ReggaeTheme.tri[b])
    }
}

@Composable
fun BrushStripe(modifier: Modifier, seed: Int = 3) {
    Canvas(modifier) { drawBrushStripe(seed) }
}

/** Fine paper speckle for cream poster blocks. */
fun Modifier.paperSpeckle(seed: Int = 5): Modifier = this.drawBehind {
    val rnd = java.util.Random(seed.toLong())
    val n = (size.width * size.height / (90f * density * density)).toInt().coerceAtMost(600)
    repeat(n) {
        drawCircle(ReggaeInk, radius = (0.4f + rnd.nextFloat() * 0.8f) * density, center = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), alpha = 0.06f)
    }
}

/** Text with a hard, offset copy behind it in [shadow], like two-colour poster print. */
@Composable
fun PosterText(
    text: String,
    style: TextStyle,
    color: Color,
    shadow: Color,
    modifier: Modifier = Modifier,
    offset: Dp = 3.dp,
    maxLines: Int = Int.MAX_VALUE,
) {
    Box(modifier) {
        Text(text, style = style, color = shadow, maxLines = maxLines, overflow = TextOverflow.Clip, modifier = Modifier.padding(start = offset, top = offset))
        Text(text, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Clip, modifier = Modifier.padding(end = offset, bottom = offset))
    }
}

// ---------------------------------------------------------------------------------------------
// Components (used by the shared components when the Reggae theme is on)
// ---------------------------------------------------------------------------------------------

private val PosterCorner = 6.dp

/** Poster button: gold block with a red print shadow, or a cream outline. Text in poster caps. */
@Composable
fun ReggaeButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, filled: Boolean = false, trailingIcon: ImageVector? = null) {
    val shape = RoundedCornerShape(PosterCorner)
    val content = if (filled) ReggaeInk else ReggaePaper
    Row(
        modifier
            .height(42.dp)
            .springClick(onClick = onClick)
            .then(if (filled) Modifier.posterShadow(ReggaeTheme.Red, PosterCorner, 3.dp, 3.dp) else Modifier)
            .clip(shape)
            .background(if (filled) ReggaeTheme.Gold else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(1.5.dp, ReggaePaper.copy(alpha = 0.8f), shape))
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text.uppercase(), style = NmTheme.type.label, color = content)
        if (trailingIcon != null) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(trailingIcon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        }
    }
}

/** ★ TITLE with a short torn stripe under it, and a gold action. */
@Composable
fun ReggaeSectionHeader(title: String, modifier: Modifier, action: String?, onAction: (() -> Unit)?, number: Int?) {
    Row(modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (number != null) number.toString().padStart(2, '0') else "★", style = NmTheme.type.sectionTitle, color = ReggaeTheme.Gold)
                Spacer(Modifier.width(Spacing.s))
                Text(title.uppercase(), style = NmTheme.type.sectionTitle, color = ReggaePaper, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(3.dp))
            BrushStripe(Modifier.width(54.dp).height(6.dp), seed = title.length)
        }
        if (action != null && onAction != null) {
            Text(
                action.uppercase() + " ›",
                style = NmTheme.type.dotCaption,
                color = ReggaeTheme.Gold,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.s),
            )
        }
    }
}

/** Big poster screen title with a torn stripe. */
@Composable
fun ReggaeScreenTitle(title: String, modifier: Modifier, actions: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            PosterText(title.uppercase(), NmTheme.type.screenTitle, ReggaePaper, ReggaeTheme.Red, maxLines = 1)
            BrushStripe(Modifier.width(84.dp).height(8.dp), seed = title.length + 11)
        }
        actions()
    }
}

/** Poster-paper stat card: ink on cream, a red stamp for the icon, a print shadow in green. */
@Composable
fun ReggaeStatTile(icon: ImageVector, value: String, label: String, onClick: () -> Unit, modifier: Modifier, height: Dp) {
    val shape = RoundedCornerShape(PosterCorner)
    val shadow = if (label.length % 2 == 0) ReggaeTheme.Green else ReggaeTheme.Red
    Box(
        modifier
            .height(height)
            .springClick(onClick = onClick)
            .posterShadow(shadow, PosterCorner, 5.dp, 5.dp)
            .clip(shape)
            .background(ReggaePaper)
            .paperSpeckle(label.length)
            .padding(Spacing.m),
    ) {
        Box(
            Modifier
                .rotate(-8f)
                .size(36.dp)
                .clip(CircleShape)
                .background(ReggaeTheme.Red)
                .border(2.dp, ReggaePaper, CircleShape)
                .border(3.5.dp, ReggaeTheme.Red.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = ReggaePaper, modifier = Modifier.size(17.dp)) }
        Text("★", style = NmTheme.type.label, color = ReggaeTheme.Gold, modifier = Modifier.align(Alignment.TopEnd))
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(value, style = NmTheme.type.screenTitle.copy(fontSize = 38.sp, lineHeight = 40.sp), color = ReggaeInk, maxLines = 1)
            Text(label.uppercase(), style = NmTheme.type.dotCaption, color = ReggaeInk.copy(alpha = 0.7f), maxLines = 1)
        }
    }
}

/** A small record: grooved black disc, a red-gold-green label and the icon on it. */
@Composable
fun ReggaeIconDisc(icon: ImageVector, size: Dp, tint: Color = ReggaePaper) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(Color(0xFF070504), radius = r)
            var g = r * 0.72f
            while (g < r * 0.96f) {
                drawCircle(ReggaePaper, radius = g, alpha = 0.10f, style = Stroke(width = 0.6f * density))
                g += 2.2f * density
            }
            val lr = r * 0.62f
            for (k in 0 until 3) drawArc(ReggaeTheme.tri[k], -90f + k * 120f, 120f, true, Offset(center.x - lr, center.y - lr), Size(lr * 2, lr * 2))
            drawCircle(Color(0xFF070504), radius = lr * 0.78f)
        }
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.36f))
    }
}

/** List row: record icon, bold title, gold count, and a red-gold-green edge on the left. */
@Composable
fun ReggaeNavigationRow(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier, subtitle: String?, value: String?, iconSize: Dp, showChevron: Boolean) {
    val shape = RoundedCornerShape(PosterCorner)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 4.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF2A1E12), Color(0xFF1A130B))))
            .clickable(onClick = onClick)
            .drawBehind {
                val w = 3.dp.toPx()
                for (k in 0 until 3) drawRect(ReggaeTheme.tri[k], topLeft = Offset(k * w, 0f), size = Size(w, size.height))
            }
            .padding(start = Spacing.m + 9.dp, end = Spacing.m, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReggaeIconDisc(icon, iconSize)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title.uppercase(), style = NmTheme.type.label.copy(fontSize = 17.sp, lineHeight = 21.sp), color = ReggaePaper, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(subtitle, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Text(value, style = NmTheme.type.label.copy(fontSize = 18.sp), color = ReggaeTheme.Gold)
            Spacer(Modifier.width(Spacing.xs))
        }
        if (showChevron) Icon(NmIcons.ChevronRight, contentDescription = null, tint = ReggaeTheme.Gold, modifier = Modifier.size(18.dp))
    }
}

/**
 * Empty-state art: a sound-system speaker box (two cones, a horn and a red-gold-green top),
 * with the screen's icon on a gold badge.
 */
@Composable
fun ReggaeSpeakerArt(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(modifier.size(width = 128.dp, height = 140.dp)) {
        Canvas(Modifier.size(width = 112.dp, height = 132.dp).align(Alignment.BottomStart)) {
            val w = size.width
            val h = size.height
            val cr = CornerRadius(8f * density)
            // Print shadow, cabinet, stripe on top.
            drawRoundRect(ReggaeTheme.Green, topLeft = Offset(5f * density, 5f * density), size = Size(w - 5f * density, h - 5f * density), cornerRadius = cr)
            val cab = Size(w - 5f * density, h - 5f * density)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF4A2D18), Color(0xFF26170B))), size = cab, cornerRadius = cr)
            drawRoundRect(ReggaePaper, size = cab, cornerRadius = cr, style = Stroke(width = 2f * density))
            val bh = 4f * density
            for (k in 0 until 3) drawRect(ReggaeTheme.tri[k], topLeft = Offset(6f * density, 6f * density + k * bh), size = Size(cab.width - 12f * density, bh))
            // Horn.
            val hornTop = 22f * density
            val horn = Path().apply {
                moveTo(cab.width * 0.28f, hornTop)
                lineTo(cab.width * 0.72f, hornTop)
                lineTo(cab.width * 0.58f, hornTop + 14f * density)
                lineTo(cab.width * 0.42f, hornTop + 14f * density)
                close()
            }
            drawPath(horn, Color(0xFF0B0704))
            drawPath(horn, ReggaeTheme.Gold, style = Stroke(width = 1.4f * density))
            // Two cones.
            fun cone(cy: Float, r: Float) {
                val c = Offset(cab.width / 2f, cy)
                drawCircle(Color(0xFF0B0704), radius = r, center = c)
                drawCircle(ReggaeTheme.Gold, radius = r, center = c, style = Stroke(width = 1.6f * density))
                drawCircle(ReggaePaper, radius = r * 0.78f, center = c, alpha = 0.16f, style = Stroke(width = 1f * density))
                drawCircle(ReggaePaper, radius = r * 0.56f, center = c, alpha = 0.10f, style = Stroke(width = 1f * density))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF5A4630), Color(0xFF0B0704)), center = c, radius = r * 0.3f), radius = r * 0.3f, center = c)
            }
            cone(hornTop + 14f * density + 24f * density, 21f * density)
            cone(cab.height - 25f * density, 19f * density)
            // Screws.
            for (p in listOf(Offset(9f, 26f), Offset(cab.width / density - 9f, 26f), Offset(9f, cab.height / density - 9f), Offset(cab.width / density - 9f, cab.height / density - 9f))) {
                drawCircle(ReggaePaper, radius = 1.6f * density, center = Offset(p.x * density, p.y * density), alpha = 0.5f)
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .rotate(10f)
                .size(42.dp)
                .posterShadow(ReggaeTheme.Red, 21.dp, 2.dp, 2.dp)
                .clip(CircleShape)
                .background(ReggaeTheme.Gold),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = ReggaeInk, modifier = Modifier.size(20.dp)) }
    }
}

/** Loader: the three colours bouncing like a skank. */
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
            drawRoundRect(ReggaeTheme.tri[k], topLeft = Offset(w * (0.5f + k * 1.6f), size.height - h), size = Size(w, h), cornerRadius = CornerRadius(2f * density))
        }
    }
}

/** Poster rule: a row of tiny gold stars and dashes. */
fun DrawScope.drawReggaeRule() {
    val step = 10f * density
    var x = 0f
    var i = 0
    while (x < size.width) {
        drawRect(ReggaeTheme.Gold, topLeft = Offset(x, size.height / 2f - 0.6f * density), size = Size(step * 0.55f, 1.2f * density), alpha = if (i % 3 == 0) 0.35f else 0.18f)
        x += step
        i++
    }
}

/** A tilted sticker tag: [text] in poster caps on a coloured block with a print shadow. */
@Composable
fun StickerTag(text: String, color: Color, modifier: Modifier = Modifier, ink: Color = ReggaeInk, tilt: Float = -3f) {
    Box(
        modifier
            .rotate(tilt)
            .posterShadow(ReggaeInk.copy(alpha = 0.8f), 3.dp, 2.dp, 2.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(color)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(text.uppercase(), style = NmTheme.type.dotCaption, color = ink, maxLines = 1)
    }
}

/** Position on a circle, for drawing helpers. */
internal fun polar(center: Offset, r: Float, angleRad: Float) = Offset(center.x + cos(angleRad) * r, center.y + sin(angleRad) * r)
