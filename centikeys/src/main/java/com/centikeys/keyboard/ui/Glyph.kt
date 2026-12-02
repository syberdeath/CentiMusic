package com.centikeys.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import com.centikeys.keyboard.GlyphStyle
import kotlin.math.exp
import kotlin.math.roundToInt

/** How lit one dot is (0..1) for a pulse of [age] (0..1) at [x]. */
private fun intensity(style: GlyphStyle, fx: Float, index: Int, p: GlyphState.Pulse, age: Float, boost: Float): Float {
    val fade = (1f - age) * (0.6f + 0.4f * boost)
    val spread = 0.85f + 0.6f * boost
    return when (style) {
        // The light spreads outwards as it fades.
        GlyphStyle.RIPPLE -> {
            val d = (fx - p.x) / ((0.05f + 0.12f * age) * spread)
            exp(-d * d) * fade
        }
        // Two bright heads race from the key to both edges.
        GlyphStyle.SWEEP -> {
            val travel = age * 1.1f
            val a = (fx - (p.x - travel)) / 0.035f
            val b = (fx - (p.x + travel)) / 0.035f
            val origin = (fx - p.x) / 0.04f
            maxOf(exp(-a * a), exp(-b * b), exp(-origin * origin) * 0.6f) * fade
        }
        // A scatter of dots near the key twinkles on and off.
        GlyphStyle.SPARKLE -> {
            val near = kotlin.math.abs(fx - p.x) < 0.22f
            val seed = ((index * 73856093) xor (p.startNs / 1_000_000L).toInt() * 19349663) and 0x7fffffff
            if (!near || seed % 100 > 34) 0f else {
                val phase = (seed % 17) / 17f
                val twinkle = kotlin.math.sin(((age * 2.5f + phase) * kotlin.math.PI).toFloat()).coerceAtLeast(0f)
                twinkle * fade
            }
        }
        // The whole bar flashes, brightest at the key.
        GlyphStyle.PULSE -> {
            val d = (fx - p.x) / 0.3f
            (0.35f + 0.65f * exp(-d * d)) * fade * fade
        }
        // Drawn by drawBlaster instead.
        GlyphStyle.BLASTER, GlyphStyle.WAVE -> 0f
    }
}

/** Lets a key report "pressed at x" (0..1 across the keyboard) to the Glyph light; null when off. */
internal val LocalGlyphPulse = staticCompositionLocalOf<((Float) -> Unit)?> { null }

private const val LIFE_NS = 650_000_000L

internal class GlyphState {
    class Pulse(val x: Float, val startNs: Long)

    val pulses = mutableStateListOf<Pulse>()
    val blaster = Blaster()
    val speed = com.centikeys.keyboard.TypingSpeed(windowMs = 3_000L)

    /** A key press at [x] (or, with [fromKey] false, a decorative pulse like the boot sweep). */
    fun pulse(x: Float, fromKey: Boolean = true) {
        val now = System.nanoTime()
        pulses.add(Pulse(x, now))
        if (pulses.size > 10) pulses.removeAt(0)
        if (fromKey) {
            blaster.fire(x, now)
            speed.press(now / 1_000_000L)
        }
    }
}

/**
 * The Blaster glyph: a dot ship on the left of a three-row strip. Each key press moves it to the lane
 * matching where the key is (left / middle / right of the keyboard) and fires a shot; dots drift in
 * from the right while typing and burst when hit. Positions are fractions of the strip width.
 */
internal class Blaster {
    class Shot(var x: Float, val row: Int)
    class Enemy(var x: Float, val row: Int, val bornNs: Long)
    class Boom(val x: Float, val row: Int, val startNs: Long)

    var shipRow = 1
        private set
    val shots = ArrayList<Shot>()
    val enemies = ArrayList<Enemy>()
    val booms = ArrayList<Boom>()
    private var lastFireNs = 0L
    private var lastStepNs = 0L
    private val random = java.util.Random()

    val active: Boolean get() = shots.isNotEmpty() || enemies.isNotEmpty() || booms.isNotEmpty()

    fun fire(keyX: Float, now: Long) {
        shipRow = when {
            keyX < 0.34f -> 0
            keyX < 0.67f -> 1
            else -> 2
        }
        if (shots.size < 12) shots.add(Shot(SHIP_X + 0.02f, shipRow))
        if (!active || lastStepNs == 0L) lastStepNs = now
        lastFireNs = now
    }

    /** Advances the game to [now]. */
    fun step(now: Long) {
        val dt = ((now - lastStepNs).coerceAtLeast(0L) / 1e9f).coerceAtMost(0.05f)
        lastStepNs = now
        shots.forEach { it.x += SHOT_SPEED * dt }
        shots.removeAll { it.x > 1.02f }
        enemies.forEach { it.x -= ENEMY_SPEED * dt }
        enemies.removeAll { it.x < SHIP_X }
        // New targets only while typing; they leave once typing stops.
        val typing = now - lastFireNs < TYPING_NS
        if (typing && enemies.size < 3 && random.nextFloat() < dt * 1.2f) {
            enemies.add(Enemy(1f, random.nextInt(3), now))
        }
        if (!typing) enemies.clear()
        // Hits.
        val shotIterator = shots.iterator()
        while (shotIterator.hasNext()) {
            val shot = shotIterator.next()
            val hit = enemies.firstOrNull { it.row == shot.row && kotlin.math.abs(it.x - shot.x) < 0.025f } ?: continue
            enemies.remove(hit)
            shotIterator.remove()
            booms.add(Boom(hit.x, hit.row, now))
        }
        booms.removeAll { now - it.startNs > BOOM_NS }
    }

    companion object {
        const val ROWS = 3
        const val SHIP_X = 0.02f
        private const val SHOT_SPEED = 1.5f
        private const val ENEMY_SPEED = 0.16f
        private const val TYPING_NS = 3_000_000_000L
        const val BOOM_NS = 420_000_000L
    }
}

/**
 * A row of dots that lights up around each key press and fades, like the Glyph lights on Nothing
 * phones. Only animates while a pulse is alive.
 */
@Composable
internal fun GlyphBar(state: GlyphState, style: GlyphStyle, lit: Color, idle: Color, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(state, style) {
        while (true) {
            snapshotFlow { state.pulses.size }.first { it > 0 }
            while (state.pulses.isNotEmpty() || (style == GlyphStyle.BLASTER && state.blaster.active)) {
                withFrameNanos {
                    now = it
                    if (style == GlyphStyle.BLASTER) state.blaster.step(it)
                }
                state.pulses.removeAll { now - it.startNs > LIFE_NS }
            }
        }
    }
    if (style == GlyphStyle.WAVE) {
        Canvas(modifier) { drawWave(state, now, lit, idle) }
        return
    }
    if (style == GlyphStyle.BLASTER) {
        Canvas(modifier) { drawBlaster(state.blaster, now, lit, idle) }
        return
    }
    Canvas(modifier) {
        val spacing = 7.dp.toPx()
        val count = (size.width / spacing).toInt().coerceAtLeast(1)
        val start = (size.width - (count - 1) * spacing) / 2
        val y = size.height / 2
        val r = 1.3.dp.toPx()
        val pulses = state.pulses.toList()
        val t = now
        // Faster typing = brighter, wider light.
        val boost = state.speed.intensity(t / 1_000_000L)
        for (i in 0 until count) {
            val x = start + i * spacing
            val fx = x / size.width
            var glow = 0f
            for (p in pulses) {
                val age = ((t - p.startNs).coerceAtLeast(0L)).toFloat() / LIFE_NS
                if (age >= 1f) continue
                glow = maxOf(glow, intensity(style, fx, i, p, age, boost))
            }
            drawCircle(
                lerp(idle.copy(alpha = 0.10f), lit, glow.coerceIn(0f, 1f)),
                radius = r * (1f + 0.35f * glow),
                center = Offset(x, y),
            )
        }
    }
}

/** Draws the Blaster strip: three rows of dots with the ship, shots, targets and bursts lit. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBlaster(game: Blaster, now: Long, lit: Color, idle: Color) {
    val spacing = 7.dp.toPx()
    val cols = (size.width / spacing).toInt().coerceAtLeast(4)
    val startX = (size.width - (cols - 1) * spacing) / 2
    val rowStep = size.height / Blaster.ROWS
    val r = 1.3.dp.toPx()
    fun col(x: Float) = (x * (cols - 1)).roundToInt().coerceIn(0, cols - 1)
    val glow = Array(Blaster.ROWS) { FloatArray(cols) }
    val hot = Array(Blaster.ROWS) { BooleanArray(cols) }
    fun light(row: Int, c: Int, v: Float, accent: Boolean = true) {
        if (row !in 0 until Blaster.ROWS || c !in 0 until cols) return
        if (v > glow[row][c]) {
            glow[row][c] = v
            hot[row][c] = accent
        }
    }
    // Ship: a little arrow pointing right.
    light(game.shipRow, 0, 1f)
    light(game.shipRow, 1, 1f)
    light(game.shipRow - 1, 0, 0.55f)
    light(game.shipRow + 1, 0, 0.55f)
    // Shots with a short trail.
    game.shots.forEach {
        light(it.row, col(it.x), 1f)
        light(it.row, col(it.x) - 1, 0.35f)
    }
    // Targets blink in the key colour.
    val blink = if ((now / 160_000_000L) % 2 == 0L) 1f else 0.55f
    game.enemies.forEach { light(it.row, col(it.x), blink, accent = false) }
    // Bursts: a ring of dots spreading out and fading.
    game.booms.forEach { b ->
        val age = ((now - b.startNs).coerceAtLeast(0L)).toFloat() / Blaster.BOOM_NS
        val radius = 1 + (age * 3).toInt()
        val fade = 1f - age
        val c = col(b.x)
        for (dr in -1..1) for (dc in -radius..radius) {
            if (kotlin.math.abs(dc) >= radius - 1 || dr != 0) light(b.row + dr, c + dc, fade * 0.9f)
        }
    }
    for (row in 0 until Blaster.ROWS) {
        val y = rowStep * (row + 0.5f)
        for (c in 0 until cols) {
            val g = glow[row][c]
            val color = if (hot[row][c]) lit else idle
            drawCircle(lerp(idle.copy(alpha = 0.08f), color, g.coerceIn(0f, 1f)), r * (1f + 0.3f * g), Offset(startX + c * spacing, y))
        }
    }
}

/** Wave glyph: a line of dots shaped like a sound wave; each key press makes it jump, then it settles. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWave(state: GlyphState, now: Long, lit: Color, idle: Color) {
    val spacing = 6.dp.toPx()
    val count = (size.width / spacing).toInt().coerceAtLeast(4)
    val start = (size.width - (count - 1) * spacing) / 2
    val mid = size.height / 2
    val r = 1.2.dp.toPx()
    var energy = 0f
    var centre = 0.5f
    for (p in state.pulses) {
        val age = ((now - p.startNs).coerceAtLeast(0L)).toFloat() / LIFE_NS
        if (age < 1f) {
            val e = (1f - age) * 0.7f
            if (e > energy) centre = p.x
            energy += e
        }
    }
    val boost = state.speed.intensity(now / 1_000_000L)
    val amplitude = (energy * (0.6f + 0.6f * boost)).coerceIn(0f, 1f)
    val phase = (now / 1_000_000L % 100_000L) / 1000f * 9f
    for (i in 0 until count) {
        val fx = i.toFloat() / (count - 1)
        // Tallest near the last key, tapering towards the edges.
        val envelope = exp(-((fx - centre) / 0.35f).let { it * it })
        val wave = kotlin.math.sin(fx * 26f + phase) * kotlin.math.sin(fx * 7f - phase * 0.6f)
        val y = mid + wave * envelope * amplitude * (size.height / 2 - r)
        val glow = (0.15f + 0.85f * amplitude * envelope).coerceIn(0f, 1f)
        drawCircle(lerp(idle.copy(alpha = 0.1f), lit, glow), r, Offset(start + i * spacing, y))
    }
}
