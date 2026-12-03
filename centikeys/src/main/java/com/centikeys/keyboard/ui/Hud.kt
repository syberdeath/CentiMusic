package com.centikeys.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centikeys.keyboard.HudEffects
import com.centikeys.ui.theme.DotFamily
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Shared HUD state for one keyboard: the light trail, the radial menu and the reactor's flare. */
internal class HudState {
    class TrailPoint(val at: Offset, val startNs: Long)

    val trail = mutableStateListOf<TrailPoint>()
    var flareNs by mutableLongStateOf(0L)
    val speed = com.centikeys.keyboard.TypingSpeed(windowMs = 3_000L)

    /** Radial menu: where it's centred (root coordinates), and which item the finger is over. */
    var radialCenter by mutableStateOf<Offset?>(null)
    var radialHover by mutableIntStateOf(-1)
    var radialItemCount = 0
    var onRadialSelect: (Int) -> Unit = {}

    fun press(at: Offset) {
        speed.press(System.nanoTime() / 1_000_000L)
        trail.add(TrailPoint(at, System.nanoTime()))
        if (trail.size > TRAIL_MAX) trail.removeAt(0)
    }

    fun flare() {
        flareNs = System.nanoTime()
    }

    fun openRadial(center: Offset) {
        radialCenter = center
        radialHover = -1
    }

    /** Finger moved: pick the closest item within reach. */
    fun hoverRadial(at: Offset, radiusPx: Float, itemReachPx: Float) {
        val c = radialCenter ?: return
        radialHover = (0 until radialItemCount).minByOrNull { (radialItem(c, it, radiusPx) - at).getDistance() }
            ?.takeIf { (radialItem(c, it, radiusPx) - at).getDistance() < itemReachPx } ?: -1
    }

    /** Finger lifted: runs the hovered item, if any, and closes. */
    fun releaseRadial() {
        val pick = radialHover
        radialCenter = null
        radialHover = -1
        if (pick >= 0) onRadialSelect(pick)
    }

    fun radialItem(center: Offset, index: Int, radiusPx: Float): Offset {
        // Spread over the upper half circle, left to right.
        val count = radialItemCount.coerceAtLeast(1)
        val angle = PI + (index + 0.5) * PI / count
        return Offset(center.x + (cos(angle) * radiusPx).toFloat(), center.y + (sin(angle) * radiusPx).toFloat())
    }

    companion object {
        const val TRAIL_MAX = 6
        const val TRAIL_NS = 900_000_000L
    }
}

/** HUD effects and state for the keys of one keyboard. */
internal class HudContext(val effects: HudEffects, val state: HudState, val intensity: () -> Float)

internal val LocalHud = staticCompositionLocalOf<HudContext?> { null }

/** Corner brackets, tick marks and a faint grid: a targeting-display frame. */
internal fun Modifier.hudFrame(color: Color, enabled: Boolean): Modifier = if (!enabled) this else this.drawBehind {
    val grid = 28.dp.toPx()
    var x = grid
    while (x < size.width) {
        drawLine(color.copy(alpha = 0.035f), Offset(x, 0f), Offset(x, size.height), 1f)
        x += grid
    }
    var y = grid
    while (y < size.height) {
        drawLine(color.copy(alpha = 0.035f), Offset(0f, y), Offset(size.width, y), 1f)
        y += grid
    }
    // Tick marks along the top edge.
    val tick = 24.dp.toPx()
    var t = tick
    while (t < size.width - tick) {
        drawLine(color.copy(alpha = 0.25f), Offset(t, 2.dp.toPx()), Offset(t, 5.dp.toPx()), 1.dp.toPx())
        t += tick
    }
    // Corner brackets.
    val inset = 3.dp.toPx()
    val len = 16.dp.toPx()
    val w = 1.6.dp.toPx()
    val c = color.copy(alpha = 0.8f)
    fun bracket(cx: Float, cy: Float, dx: Float, dy: Float) {
        drawLine(c, Offset(cx, cy), Offset(cx + dx * len, cy), w, StrokeCap.Round)
        drawLine(c, Offset(cx, cy), Offset(cx, cy + dy * len), w, StrokeCap.Round)
    }
    bracket(inset, inset, 1f, 1f)
    bracket(size.width - inset, inset, -1f, 1f)
    bracket(inset, size.height - inset, 1f, -1f)
    bracket(size.width - inset, size.height - inset, -1f, -1f)
}

/**
 * Core themes: an armour-panel frame. Angled corner pieces, short notches half-way down each side and
 * a "///" mark at the top, all in the accent with a soft glow.
 */
internal fun Modifier.armorFrame(color: Color, enabled: Boolean, glint: Color = color, topMark: Boolean = true): Modifier = if (!enabled) this else this.drawBehind {
    val w = 1.8.dp.toPx()
    val glow = 5.dp.toPx()
    val inset = 2.dp.toPx()
    val run = 34.dp.toPx()
    val cut = 10.dp.toPx()
    fun stroke(points: List<Offset>, c: Color = color) {
        for (i in 1 until points.size) {
            drawLine(c.copy(alpha = 0.18f), points[i - 1], points[i], glow, StrokeCap.Round)
            drawLine(c.copy(alpha = 0.9f), points[i - 1], points[i], w, StrokeCap.Round)
        }
    }
    val r = size.width - inset
    val b = size.height - inset
    // Corners: an angled bracket at each.
    stroke(listOf(Offset(inset, inset + run), Offset(inset, inset + cut), Offset(inset + cut, inset), Offset(inset + run, inset)))
    stroke(listOf(Offset(r, inset + run), Offset(r, inset + cut), Offset(r - cut, inset), Offset(r - run, inset)))
    stroke(listOf(Offset(inset, b - run), Offset(inset, b - cut), Offset(inset + cut, b), Offset(inset + run, b)))
    stroke(listOf(Offset(r, b - run), Offset(r, b - cut), Offset(r - cut, b), Offset(r - run, b)))
    // Glints: the angled corner cuts in the second colour.
    if (glint != color) {
        stroke(listOf(Offset(inset, inset + cut), Offset(inset + cut, inset)), glint)
        stroke(listOf(Offset(r, inset + cut), Offset(r - cut, inset)), glint)
        stroke(listOf(Offset(inset, b - cut), Offset(inset + cut, b)), glint)
        stroke(listOf(Offset(r, b - cut), Offset(r - cut, b)), glint)
    }
    // Side notches.
    val midY = size.height * 0.5f
    val notch = 14.dp.toPx()
    stroke(listOf(Offset(inset, midY - notch), Offset(inset + 4.dp.toPx(), midY - notch + 4.dp.toPx()), Offset(inset + 4.dp.toPx(), midY + notch - 4.dp.toPx()), Offset(inset, midY + notch)), glint)
    stroke(listOf(Offset(r, midY - notch), Offset(r - 4.dp.toPx(), midY - notch + 4.dp.toPx()), Offset(r - 4.dp.toPx(), midY + notch - 4.dp.toPx()), Offset(r, midY + notch)), glint)
    // "///" at the top, slightly left of centre (left out when a header draws its own).
    if (!topMark) return@drawBehind
    val barW = 7.dp.toPx()
    val barH = 3.dp.toPx()
    val startX = size.width * 0.42f
    for (i in 0 until 3) {
        val x = startX + i * (barW + 3.dp.toPx())
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(x + barH, inset)
            lineTo(x + barW + barH, inset)
            lineTo(x + barW, inset + barH)
            lineTo(x, inset + barH)
            close()
        }
        drawPath(path, color.copy(alpha = 0.9f - i * 0.2f))
    }
}

/** Hologram theme: fine scan lines over everything and a brighter band sweeping down. */
internal fun Modifier.hologramOverlay(color: Color, enabled: Boolean, sweep: () -> Float): Modifier = if (!enabled) this else this.drawWithContent {
    drawContent()
    val step = 3.dp.toPx()
    var y = 0f
    while (y < size.height) {
        drawLine(color.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), 1f)
        y += step
    }
    val band = sweep() * size.height
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, color.copy(alpha = 0.08f), Color.Transparent), startY = band - 30.dp.toPx(), endY = band + 30.dp.toPx()),
        topLeft = Offset(0f, band - 30.dp.toPx()),
        size = Size(size.width, 60.dp.toPx()),
    )
}

/** Theme change glitch: the keyboard jumps sideways and coloured slices flash, for a moment. */
internal fun Modifier.glitch(amount: () -> Float, color: Color): Modifier = this.drawWithContent {
    val a = amount()
    if (a <= 0f) {
        drawContent()
        return@drawWithContent
    }
    val shift = (sin(a * 47.0) * 10.dp.toPx() * a).toFloat()
    val content = this
    translate(left = shift, top = 0f) { content.drawContent() }
    for (i in 0 until 3) {
        val y = ((sin((a * 13 + i * 1.7)) + 1) / 2).toFloat() * size.height
        drawRect(color.copy(alpha = 0.28f * a), topLeft = Offset(0f, y), size = Size(size.width, (4 + i * 3).dp.toPx()))
    }
}

/** The reactor core in the space bar: rings and spinning arcs; brighter and faster with [power]. */
internal fun DrawScope.drawReactor(center: Offset, radius: Float, color: Color, spin: Float, power: Float, hexagon: Boolean = false) {
    val p = power.coerceIn(0f, 1f)
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.25f + 0.45f * p), Color.Transparent), center, radius * 1.6f), radius * 1.6f, center)
    drawCircle(color.copy(alpha = 0.55f + 0.45f * p), radius * 0.32f, center)
    if (hexagon) {
        drawPath(hexagonPath(center, radius), color.copy(alpha = 0.8f), style = Stroke(1.6.dp.toPx()))
        drawPath(hexagonPath(center, radius * 1.18f), color.copy(alpha = 0.3f), style = Stroke(1.dp.toPx()))
    } else {
        drawCircle(color.copy(alpha = 0.7f), radius, center, style = Stroke(1.4.dp.toPx()))
    }
    val arcRadius = radius * 0.7f
    for (i in 0 until 3) {
        drawArc(
            color.copy(alpha = 0.6f + 0.4f * p),
            startAngle = spin + i * 120f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
            size = Size(arcRadius * 2, arcRadius * 2),
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

/** The light trail over the keys: a fading line through the last few presses. */
@Composable
internal fun TrailOverlay(state: HudState, color: Color, modifier: Modifier) {
    var now by remember { mutableLongStateOf(System.nanoTime()) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(state) {
        while (true) {
            snapshotFlow { state.trail.size }.first { it > 0 }
            while (state.trail.isNotEmpty()) {
                withFrameNanos { now = it }
                state.trail.removeAll { now - it.startNs > HudState.TRAIL_NS }
            }
        }
    }
    Canvas(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        val points = state.trail.toList()
        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            val age = ((now - b.startNs).coerceAtLeast(0L)).toFloat() / HudState.TRAIL_NS
            if (age >= 1f) continue
            drawLine(color.copy(alpha = 0.55f * (1f - age)), a.at - origin, b.at - origin, 2.dp.toPx(), StrokeCap.Round)
        }
        points.lastOrNull()?.let { last ->
            val age = ((now - last.startNs).coerceAtLeast(0L)).toFloat() / HudState.TRAIL_NS
            if (age < 1f) drawCircle(color.copy(alpha = 0.8f * (1f - age)), 3.dp.toPx(), last.at - origin)
        }
    }
}

/** One radial menu item. */
internal data class RadialItem(val label: String, val icon: ImageVector, val run: () -> Unit)

/** The radial command menu drawn over the keyboard while it's open. */
@Composable
internal fun RadialOverlay(state: HudState, items: List<RadialItem>, colors: KeyboardColors, modifier: Modifier) {
    state.radialItemCount = items.size
    state.onRadialSelect = { items.getOrNull(it)?.run?.invoke() }
    val center = state.radialCenter ?: return
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val radiusPx = with(density) { RADIAL_RADIUS.toPx() }
    Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center - origin
            drawCircle(Brush.radialGradient(listOf(colors.background.copy(alpha = 0.92f), colors.background.copy(alpha = 0.6f)), c, radiusPx * 1.5f), radiusPx * 1.5f, c)
            drawCircle(colors.accent.copy(alpha = 0.5f), radiusPx, c, style = Stroke(1.dp.toPx()))
            drawCircle(colors.accent.copy(alpha = 0.8f), 5.dp.toPx(), c)
        }
        items.forEachIndexed { i, item ->
            val p = state.radialItem(center, i, radiusPx) - origin
            val hovered = i == state.radialHover
            val size = if (hovered) 52.dp else 44.dp
            val half = with(density) { (size / 2).toPx() }
            Column(
                Modifier.offset { IntOffset((p.x - half).toInt(), (p.y - half).toInt()) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(size)
                        .background(if (hovered) colors.accent else colors.key, CircleShape)
                        .border(1.dp, colors.accent.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    DotIcon(item.icon, if (hovered) colors.onAccent else colors.text, Modifier.size(size * 0.5f))
                }
                Text(item.label.uppercase(), style = TextStyle(fontFamily = DotFamily, fontSize = 9.sp), color = colors.text)
            }
        }
    }
}

internal val RADIAL_RADIUS = 92.dp

/** A flat-topped hexagon around [center]. */
internal fun hexagonPath(center: Offset, radius: Float) = androidx.compose.ui.graphics.Path().apply {
    for (i in 0 until 6) {
        val a = Math.toRadians(60.0 * i)
        val x = center.x + (cos(a) * radius).toFloat()
        val y = center.y + (sin(a) * radius).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Crimson Plate header: "TITLE × TAG" in dot-matrix (title in the key colour, tag in the accent),
 * then a "///" mark, an angled rule and a tagline.
 */
@Composable
internal fun PlateHeader(colors: KeyboardColors, title: String, tag: String, tagline: String, modifier: Modifier) {
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            title.uppercase(),
            style = TextStyle(fontFamily = DotFamily, fontSize = 12.sp, letterSpacing = 1.sp),
            color = colors.text,
            maxLines = 1,
        )
        if (tag.isNotBlank()) {
            Text(" × ", style = TextStyle(fontFamily = DotFamily, fontSize = 10.sp), color = colors.text.copy(alpha = 0.55f))
            Text(tag.uppercase(), style = TextStyle(fontFamily = DotFamily, fontSize = 12.sp, letterSpacing = 1.sp), color = colors.accent, maxLines = 1)
        }
        // "///" and a short angled rule, in a fixed slot so nothing runs into it.
        Canvas(
            Modifier
                .padding(horizontal = 8.dp)
                .width(40.dp)
                .height(12.dp),
        ) {
            val y = size.height / 2
            val bar = 5.dp.toPx()
            val gap = 2.5.dp.toPx()
            var x = 0f
            for (i in 0 until 3) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x + 3.dp.toPx(), y - 3.dp.toPx())
                    lineTo(x + bar + 3.dp.toPx(), y - 3.dp.toPx())
                    lineTo(x + bar, y + 3.dp.toPx())
                    lineTo(x, y + 3.dp.toPx())
                    close()
                }
                drawPath(path, colors.accent.copy(alpha = 0.95f - i * 0.2f))
                x += bar + gap
            }
            drawLine(colors.accent.copy(alpha = 0.5f), Offset(x + 2.dp.toPx(), y + 3.dp.toPx()), Offset(size.width, y - 3.dp.toPx()), 1.dp.toPx())
        }
        Text(
            tagline.uppercase(),
            style = TextStyle(fontSize = 8.5.sp, letterSpacing = 0.8.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End),
            color = colors.text.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Crimson Plate corner emblem: an original hexagon badge, nested rings and a glowing dot-matrix core
 * that slowly breathes.
 */
@Composable
internal fun PlateEmblem(colors: KeyboardColors, modifier: Modifier) {
    val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "emblem").animateFloat(
        0.6f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1800), androidx.compose.animation.core.RepeatMode.Reverse), label = "pulse",
    )
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 * 0.86f
        drawCircle(Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.28f * pulse), Color.Transparent), c, r * 1.25f), r * 1.25f, c)
        drawPath(hexagonPath(c, r), colors.accent.copy(alpha = 0.9f), style = Stroke(2.dp.toPx()))
        drawPath(hexagonPath(c, r * 0.78f), colors.glint.copy(alpha = 0.7f), style = Stroke(1.dp.toPx()))
        drawPath(hexagonPath(c, r * 0.56f), colors.accent.copy(alpha = 0.35f), style = Stroke(1.dp.toPx()))
        // Dot-matrix core: a small diamond of dots.
        val step = r * 0.14f
        for (dy in -2..2) for (dx in -2..2) {
            if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 2) continue
            val bright = dx == 0 && dy == 0
            drawCircle(
                (if (bright) colors.core else colors.accent).copy(alpha = if (bright) pulse else 0.55f * pulse),
                step * (if (bright) 0.42f else 0.3f),
                Offset(c.x + dx * step, c.y + dy * step),
            )
        }
    }
}
