package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.centi.kit.components.clover
import com.centi.kit.components.cloverFrame
import com.centi.kit.components.cookie
import com.centi.kit.components.wallShape
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.ui.themes.boltPath
import com.centimusic.player.ui.themes.heartPath
import com.centimusic.player.ui.themes.leaf
import com.centimusic.player.ui.themes.noteMark
import com.centimusic.player.ui.themes.snowflake
import com.centimusic.player.ui.themes.splat
import com.centimusic.player.ui.themes.starPath
import com.centimusic.player.ui.themes.twinkle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Visualizers for the later themes: Retro Arcade, Synthwave Sunset, Enchanted Forest, Winter
 * Wonderland, Cassette Walkman, Rock Stage, Street Graffiti, Kawaii Pastel, Desert Western,
 * Classical Concert Hall (six each) and Clover (eight), built from a few shared moves (radial bars, orbiting tokens,
 * bursts, falling bits, wave rings) dressed in each theme's own shapes and colours.
 */

private val Pastels = listOf(Color(0xFFFF9EB5), Color(0xFFFFC48A), Color(0xFFFFE07A), Color(0xFFA8E6B5), Color(0xFF9FD8FF), Color(0xFFC8B4FF))
private val Spray = listOf(Color(0xFFFF3EA5), Color(0xFF2EE6A6), Color(0xFFFFD23F), Color(0xFF3FA9FF))
private val Leds = listOf(Color(0xFF39D353), Color(0xFFF2C14E), Color(0xFFE5483B))

internal object MorePulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dot: Color, accent: Color) {
        val a2 = g.alt(accent)
        when (style) {
            // Retro Arcade.
            PulseStyle.PIXEL_BARS -> pixelBars(g, accent, a2, dot)
            PulseStyle.BLOCK_STACK -> blockStack(g, accent, a2)
            PulseStyle.PIXEL_SNAKE -> pixelSnake(g, a2, accent)
            PulseStyle.STAR_SHOOTER -> burst(g, 26, 0.5f) { p, r, i, al -> drawRect(if (i % 2 == 0) accent else dot, Offset(p.x - r * 0.5f, p.y - r * 0.5f), Size(r, r), alpha = al) }
            PulseStyle.POWER_METER -> segmentRing(g, 28, accent, a2, Color(0xFFFF4D8D), round = false)
            PulseStyle.HIGH_SCORE -> burst(g, 18, 0.35f) { p, r, i, al -> if (i % 3 == 0) twinkle(p, r * 1.4f, dot, al) else coin(p, r * 1.1f, accent, al) }

            // Synthwave Sunset.
            PulseStyle.GRID_WAVE -> gridWave(g, accent, a2)
            PulseStyle.SUN_STRIPES -> sunStripes(g, accent, a2)
            PulseStyle.SUN_LASERS -> lasers(g, accent, dot)
            PulseStyle.CHROME_EQ -> radialBars(g, 48, { i, _ -> lerp(a2, accent, i / 48f) }, 3.5f, StrokeCap.Round, cap = Color(0xFFE8E8FF))
            PulseStyle.VHS_GLITCH -> vhsGlitch(g, accent, dot)
            PulseStyle.MOUNTAIN_LINE -> mountainLine(g, accent, dot)

            // Enchanted Forest.
            PulseStyle.FIREFLIES -> fireflies(g, a2)
            PulseStyle.GROWING_VINES -> vines(g, accent)
            PulseStyle.LEAF_FALL -> fall(g, 30) { p, r, i, al -> leaf(p, r * 2.4f, if (i % 3 == 0) Color(0xFFD9A441) else accent, g.time * 60f + i * 40f, al) }
            PulseStyle.MUSHROOM_RING -> orbit(g, 9, 0.35f, 0.1f) { p, r, i, al -> mushroom(p, r * (1f + 0.6f * g.band(i, 9)), al) }
            PulseStyle.POND_RIPPLES -> waterRipples(g, accent, dot)
            PulseStyle.TREE_RINGS -> treeRings(g, Color(0xFF8A6243), accent)

            // Winter Wonderland.
            PulseStyle.SNOWFALL -> fall(g, 40) { p, r, i, al -> if (i % 5 == 0) snowflake(p, r * 1.8f, dot, al, g.time * 30f + i) else drawCircle(dot, r * 0.6f, p, alpha = al) }
            PulseStyle.ICE_CRYSTALS -> iceCrystals(g, accent, dot)
            PulseStyle.AURORA -> aurora(g)
            PulseStyle.FROST_BARS -> icicles(g, accent, dot)
            PulseStyle.SNOWFLAKE_BLOOM -> snowBloom(g, accent, dot)
            PulseStyle.JINGLE_BELLS -> orbit(g, 8, 0.5f, 0.15f) { p, r, i, al -> bell(p, r * (1f + 0.5f * g.onset), if (i % 2 == 0) Color(0xFFF2C14E) else a2, al, sin(g.time * 8f + i) * 20f * g.drive) }

            // Cassette Walkman.
            PulseStyle.TAPE_REELS -> reels(g, accent, dot)
            PulseStyle.VU_NEEDLE -> vuNeedles(g, accent, dot)
            PulseStyle.LED_LADDER -> segmentRing(g, 40, Leds[0], Leds[1], Leds[2], round = true)
            PulseStyle.TAPE_HISS -> hiss(g, dot, accent)
            PulseStyle.REWIND_BLUR -> rewind(g, accent, a2)
            PulseStyle.MIXTAPE_STICKERS -> burst(g, 14, 0.25f) { p, r, i, al -> sticker(p, r * 1.6f, listOf(accent, a2, Color(0xFFE0A82E))[i % 3], al, i * 23f) }

            // Rock Stage.
            PulseStyle.AMP_BARS -> radialBars(g, 40, { i, v -> if (v > 0.65f) a2 else accent }, 4.5f, StrokeCap.Butt)
            PulseStyle.LIGHTNING -> lightning(g, a2, dot)
            PulseStyle.PYRO -> pyro(g, accent, a2)
            PulseStyle.STRING_SHAKE -> strings(g, 6, dot, accent)
            PulseStyle.CROWD_HANDS -> crowd(g, dot, accent)
            PulseStyle.STAGE_SWEEP -> stageSweep(g, accent, a2)

            // Street Graffiti.
            PulseStyle.SPRAY_SPLATTER -> burst(g, 16, 0.3f) { p, r, i, al -> splat(p, r * 1.1f, Spray[i % 4], i, al) }
            PulseStyle.BOOMBOX_BARS -> radialBars(g, 32, { i, _ -> Spray[i % 4] }, 6f, StrokeCap.Round)
            PulseStyle.PAINT_DRIPS -> drips(g)
            PulseStyle.STOMP -> stomp(g, accent, a2)
            PulseStyle.PAINT_RIPPLES -> colorRipples(g, Spray)
            PulseStyle.STICKER_BOMB -> orbit(g, 10, 0.45f, 0.06f) { p, r, i, al -> sticker(p, r * (1.3f + 0.8f * g.band(i, 10)), Spray[i % 4], al, i * 31f) }

            // Kawaii Pastel.
            PulseStyle.HEART_BOUNCE -> orbit(g, 12, 0.4f, 0.12f) { p, r, i, al -> drawPath(heartPath(Offset(p.x, p.y - abs(sin(g.time * 4f + i)) * r * g.drive * 2f), r * (0.9f + 0.7f * g.band(i, 12))), Pastels[i % 6], alpha = al) }
            PulseStyle.CANDY_BARS -> radialBars(g, 36, { i, _ -> Pastels[i % 6] }, 6f, StrokeCap.Round, cap = Color.White)
            PulseStyle.SPARKLE_BURST -> burst(g, 22, 0.4f) { p, r, i, al -> twinkle(p, r * 1.5f, Pastels[i % 6], al) }
            PulseStyle.RAINBOW_ARC -> rainbowRings(g)
            PulseStyle.BUBBLE_POP -> bubbles(g)
            PulseStyle.STAR_RAIN -> fall(g, 30) { p, r, i, al -> drawPath(starPath(p, r * 1.4f, r * 0.6f, 5, -90f + g.time * 40f), Pastels[i % 6], alpha = al) }

            // Desert Western.
            PulseStyle.HEAT_HAZE -> haze(g, accent, a2)
            PulseStyle.SAND_DUNES -> dunes(g, accent, a2)
            PulseStyle.CAMPFIRE -> campfire(g, accent, a2)
            PulseStyle.SHERIFF_STAR -> sheriff(g, a2)
            PulseStyle.CANYON_ECHO -> echo(g, accent, dot)
            PulseStyle.TUMBLEWEED -> orbit(g, 6, 0.55f, 0.2f) { p, r, i, al -> weed(p, r * (1.4f + 0.6f * g.bass), g.time * 180f + i * 50f, al) }

            // Classical Concert Hall.
            PulseStyle.SHEET_MUSIC -> sheet(g, accent, dot)
            PulseStyle.VIOLIN_STRINGS -> strings(g, 4, accent, dot)
            PulseStyle.CHANDELIER -> crystals(g, accent, dot)
            PulseStyle.HARP_STRINGS -> harp(g, accent, dot)
            PulseStyle.METRONOME -> metronome(g, accent, dot)
            PulseStyle.ORCHESTRA_WAVE -> orchestra(g, accent, a2, dot)

            // Wallpaper.
            PulseStyle.SCALLOP_BLOOM -> for (k in 0 until 3) {
                val r = g.bandStart + g.room * (0.14f + 0.18f * k + (0.34f - 0.06f * k) * (if (k == 0) g.bass else if (k == 1) g.mid else g.treble))
                val path = cookie(center, r, 12, g.time * (if (k % 2 == 0) 0.35f else -0.28f))
                // Rings leave the cover one after the other.
                val life = frac(g.time * 0.35f + k / 3f)
                drawPath(cookie(center, g.bandStart + g.room * life, 12, g.time * 0.35f), accent, g.activity * 0.6f * (1f - life), Stroke(2f * density))
                if (k == 0) drawPath(path, accent, 0.14f * g.activity)
                drawPath(path, if (k == 1) a2 else accent, g.activity * (0.95f - 0.25f * k), Stroke((3f - 0.6f * k) * density))
            }
            PulseStyle.PILL_BARS -> for (i in 0 until 32) {
                val v = g.band(i, 32)
                val dir = Offset(cos(angle(i, 32)), sin(angle(i, 32)))
                // The round ends reach past the line by half its width.
                val from = g.bandStart + 4f * density
                drawLine(if (i % 4 == 3) a2 else accent, center + dir * from, center + dir * (from + g.room * (0.06f + 0.66f * v)), 7f * density, StrokeCap.Round, alpha = g.activity * (0.6f + 0.4f * v))
            }
            PulseStyle.SHAPE_PARADE -> orbit(g, 14, 0.45f, 0.06f) { p, r, i, al -> wallShape(p, r * (0.8f + 1.5f * g.band(i, 14)), i, if (i % 3 == 1) a2 else accent, al, g.time * 1.2f + i) }
            PulseStyle.TONAL_RINGS -> listOf(g.treble to 0.62f, g.mid to 0.38f, g.bass to 0.16f).forEachIndexed { k, (v, at) ->
                val turn = g.time * (if (k == 1) -0.4f else 0.3f)
                drawPath(cookie(center, g.bandStart + g.room * (at + 0.12f + 0.36f * v), 8 + 2 * k, turn), if (k == 1) a2 else accent, g.activity * (0.16f + 0.13f * k))
            }
            PulseStyle.WAVY_RING -> {
                waveRing(g, g.bandStart + g.room * 0.30f, g.room * 0.26f, 9f, 3f, accent, 4.5f * density, g.activity)
                waveRing(g, g.bandStart + g.room * 0.66f, g.room * 0.22f, 11f, -2.4f, a2, 3f * density, g.activity * 0.8f)
            }
            PulseStyle.PILL_ORBIT -> for (k in 0 until 2) for (i in 0 until 8) {
                val v = g.band(i + k * 8, 16)
                val turn = g.time * (if (k == 0) 16f else -12f)
                arcAt(if (k == 0) accent else a2, g.bandStart + g.room * (0.28f + 0.4f * k), i * 45f + turn, 12f + 18f * v, (3f + 8f * v) * density, g.activity * (0.5f + 0.5f * v), StrokeCap.Round)
            }
            PulseStyle.SHAPE_CONFETTI -> burst(g, 26, 0.4f) { p, r, i, al -> wallShape(p, r * 1.5f, i, if (i % 3 == 1) a2 else accent, (al * 1.6f).coerceAtMost(1f), g.time + i) }
            PulseStyle.PEBBLE_DRIFT -> fall(g, 32) { p, r, i, al -> wallShape(p, r * 1.7f, i, if (i % 3 == 1) a2 else accent, al, g.time * 0.6f + i) }

            // Clover.
            PulseStyle.CLOVER_BLOOM -> cloverBloom(g, accent, a2)
            PulseStyle.CLOVER_RING -> orbit(g, 16, 0.4f, 0.03f) { p, r, i, al -> clover(p, r * (0.9f + 1.5f * g.band(i, 16)), if (i % 4 == 0) a2 else accent, al, g.time * 20f + i * 30f) }
            PulseStyle.STEM_BARS -> radialBars(g, 60, { _, _ -> accent }, 2f, StrokeCap.Round, cap = a2)
            PulseStyle.LUCKY_FRAME -> luckyFrame(g, accent, a2)
            PulseStyle.DASHED_ORBIT -> dashedOrbit(g, accent, a2)
            PulseStyle.CLOVER_DRIFT -> fall(g, 30) { p, r, i, al -> clover(p, r * 2f, if (i % 5 == 0) a2 else accent, al, g.time * 40f + i * 50f, line = if (i % 2 == 0) 1.2f * density else null) }
            PulseStyle.MEADOW_WAVE -> for (k in 0 until 5) waveRing(g, g.bandStart + g.room * (0.12f + 0.16f * k), g.room * 0.12f, 4f + k, 1.2f - 0.4f * k, if (k == 2) a2 else accent, 1.4f * density, g.activity * (0.95f - 0.15f * k))
            PulseStyle.COZY_HEARTS -> {
                drawCircle(accent, g.bandStart + g.room * 0.08f * g.level, center, g.activity * 0.7f, Stroke(1.4f * density))
                burst(g, 20, 0.3f) { p, r, i, al -> drawPath(heartPath(p, r * 1.5f), if (i % 3 == 0) a2 else accent, al, if (i % 2 == 0) Stroke(1.4f * density) else androidx.compose.ui.graphics.drawscope.Fill) }
            }

            else -> radialBars(g, 40, { _, _ -> accent }, 3f, StrokeCap.Round)
        }
    }
}

// ---- Shared moves --------------------------------------------------------------------------------

private val Geometry.room get() = bandEnd - bandStart

/** Bars round the cover, one per band slice; [cap] adds a dot at each tip. */
private fun DrawScope.radialBars(g: Geometry, n: Int, color: (Int, Float) -> Color, width: Float, stroke: StrokeCap, cap: Color? = null) {
    val a = g.activity
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val r2 = g.bandStart + g.room * (0.1f + 0.78f * v)
        ray(color(i, v), ang, g.bandStart, r2, width * density, a * (0.5f + 0.5f * v))
        if (cap != null) dotAt(cap, ang, r2 + width * density, width * 0.5f * density, a)
    }
}

/** [n] tokens circling at [radius] (share of the band) at [speed] turns a second. */
private fun DrawScope.orbit(g: Geometry, n: Int, radius: Float, speed: Float, draw: DrawScope.(Offset, Float, Int, Float) -> Unit) {
    val r = g.bandStart + g.room * radius
    val size = 5f * density * (0.8f + 0.5f * g.drive)
    for (i in 0 until n) {
        val ang = angle(i, n) + g.time * speed * TAU
        draw(Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), size, i, g.activity)
    }
}

/** Particles flying out from the cover; quicker and more of them when it's loud. */
private fun DrawScope.burst(g: Geometry, n: Int, speed: Float, draw: DrawScope.(Offset, Float, Int, Float) -> Unit) {
    val count = g.count(n)
    for (k in 0 until count) {
        val life = frac(rnd(k, 61) + g.time * speed * (0.5f + g.drive))
        val ang = rnd(k, 62) * TAU
        val r = g.bandStart + g.room * life
        val al = g.activity * (1f - life) * (0.5f + 0.5f * g.level)
        draw(Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), (3f + 3f * rnd(k, 63)) * density, k, al.coerceIn(0f, 1f))
    }
}

/** Bits falling down through the ring round the cover. */
private fun DrawScope.fall(g: Geometry, n: Int, draw: DrawScope.(Offset, Float, Int, Float) -> Unit) {
    val count = g.count(n)
    for (k in 0 until count) {
        val life = frac(rnd(k, 71) + g.time * (0.08f + 0.1f * rnd(k, 72)) * (0.6f + g.drive))
        val x = center.x + (rnd(k, 73) * 2f - 1f) * g.half * 0.95f + sin(g.time + k) * 5f * density
        val y = center.y - g.half + life * g.half * 2f
        val d = kotlin.math.hypot(x - center.x, y - center.y)
        if (d < g.bandStart || d > g.bandEnd) continue
        draw(Offset(x, y), (2.5f + 2.5f * rnd(k, 74)) * density, k, g.activity * (0.5f + 0.5f * g.level))
    }
}

/** A closed ring at [base] that wobbles [freq] times round with the bands. */
private fun DrawScope.waveRing(g: Geometry, base: Float, amp: Float, freq: Float, speed: Float, color: Color, width: Float, alpha: Float) {
    val path = polarRing(center.x, center.y, 120) { i, ang -> base + amp * sin(ang * freq + g.time * speed) * (0.4f + g.band(i, 120)) }
    drawPath(path, color, alpha = alpha.coerceIn(0f, 1f), style = Stroke(width, cap = StrokeCap.Round))
}

/** A ring of segments lit from the bottom like a level meter: [low], [mid] and [high] colours. */
private fun DrawScope.segmentRing(g: Geometry, n: Int, low: Color, mid: Color, high: Color, round: Boolean) {
    val lit = (g.level * n * 1.1f).toInt()
    val r = g.bandStart + g.room * 0.28f
    val sweep = 360f / n
    for (i in 0 until n) {
        val col = when {
            i < n * 0.6f -> low
            i < n * 0.85f -> mid
            else -> high
        }
        val on = i < lit
        arcAt(col, r, 90f + i * sweep + 2f, sweep - 4f, (if (round) 7f else 9f) * density, g.activity * (if (on) 1f else 0.15f), if (round) StrokeCap.Round else StrokeCap.Butt)
        if (on && i == lit - 1) arcAt(col, r, 90f + i * sweep + 2f, sweep - 4f, 18f * density, g.activity * 0.25f)
    }
}

// ---- Retro Arcade ------------------------------------------------------------------------------

private fun DrawScope.pixelBars(g: Geometry, accent: Color, a2: Color, dot: Color) {
    val n = 32
    val px = 5f * density
    for (i in 0 until n) {
        val v = g.band(i, n)
        val blocks = (1 + v * 7).toInt()
        val ang = angle(i, n)
        for (b in 0 until blocks) {
            val r = g.bandStart + px * 0.6f + b * px * 1.4f
            val col = when { b >= 6 -> dot; b >= 4 -> accent; else -> a2 }
            val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
            drawRect(col, Offset(p.x - px / 2f, p.y - px / 2f), Size(px, px), alpha = g.activity)
        }
    }
}

private fun DrawScope.blockStack(g: Geometry, accent: Color, a2: Color) {
    val cols = 12
    val px = 9f * density
    for (c in 0 until cols) {
        val v = g.band(c, cols)
        val stack = (1 + v * 5).toInt()
        val ang = angle(c, cols) + g.time * 0.05f
        for (b in 0 until stack) {
            val r = g.bandStart + px * 0.7f + b * px * 1.15f
            val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
            rotate(ang * 57.3f + 90f, p) {
                drawRect(if ((b + c) % 2 == 0) accent else a2, Offset(p.x - px / 2f, p.y - px / 2f), Size(px, px), alpha = g.activity)
                drawRect(Color.Black, Offset(p.x - px / 2f, p.y - px / 2f), Size(px, px), alpha = g.activity * 0.3f, style = Stroke(1.5f * density))
            }
        }
    }
}

private fun DrawScope.pixelSnake(g: Geometry, body: Color, head: Color) {
    val px = 7f * density
    val len = 14 + (g.level * 10).toInt()
    val r = g.bandStart + g.room * 0.32f
    for (k in 0 until len) {
        val ang = g.time * 1.4f - k * 0.13f
        val wob = sin(g.time * 6f - k * 0.6f) * px * g.drive
        val p = Offset(center.x + cos(ang) * (r + wob), center.y + sin(ang) * (r + wob))
        val s = if (k == 0) px * 1.3f else px
        drawRect(if (k == 0) head else body, Offset(p.x - s / 2f, p.y - s / 2f), Size(s, s), alpha = g.activity * (1f - k / (len * 1.4f)))
    }
    // An apple to chase.
    val ap = g.time * 1.4f + 0.9f
    val p = Offset(center.x + cos(ap) * r, center.y + sin(ap) * r)
    drawRect(Color(0xFFFF4D8D), Offset(p.x - px / 2f, p.y - px / 2f), Size(px, px), alpha = g.activity * (0.5f + 0.5f * g.onset))
}

private fun DrawScope.coin(p: Offset, r: Float, color: Color, alpha: Float) {
    drawOval(color, Offset(p.x - r * 0.7f, p.y - r), Size(r * 1.4f, r * 2f), alpha = alpha)
    drawRect(Color(0xFFB8860B), Offset(p.x - r * 0.12f, p.y - r * 0.5f), Size(r * 0.24f, r), alpha = alpha)
}

// ---- Synthwave Sunset ------------------------------------------------------------------------

private fun DrawScope.gridWave(g: Geometry, pink: Color, orange: Color) {
    for (k in 0 until 4) {
        val base = g.bandStart + g.room * (0.12f + 0.22f * k)
        waveRing(g, base, g.room * 0.06f * (1f + g.bass), 8f, 2f + k, if (k % 2 == 0) pink else orange, 1.5f * density, g.activity * (0.7f - 0.12f * k))
    }
    for (i in 0 until 24) ray(pink, angle(i, 24) + g.time * 0.1f, g.bandStart, g.bandEnd, 1f * density, g.activity * 0.25f)
}

private fun DrawScope.sunStripes(g: Geometry, pink: Color, orange: Color) {
    val n = 18
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val col = lerp(Color(0xFFFFD36B), pink, i / n.toFloat())
        val r2 = g.bandStart + g.room * (0.2f + 0.75f * v)
        ray(col, ang, g.bandStart, r2, 10f * density * (0.6f + 0.4f * v), g.activity * 0.85f)
        ray(Color(0xFF140626), ang, g.bandStart + (r2 - g.bandStart) * 0.5f, r2, 2f * density, g.activity)
    }
    drawCircle(orange, g.artHalf * 1.05f, center, alpha = g.activity * 0.6f, style = Stroke(2f * density))
}

private fun DrawScope.lasers(g: Geometry, pink: Color, cyan: Color) {
    val n = 12
    for (i in 0 until n) {
        val v = g.band(i * 2, n * 2)
        val ang = angle(i, n) + sin(g.time * 0.7f + i) * 0.15f
        glowRay(if (i % 2 == 0) pink else Color(0xFF6CF2FF), ang, g.bandStart, g.bandStart + g.room * (0.3f + 0.7f * v), 1.6f * density, g.activity * (0.5f + 0.5f * v))
    }
    glowCircle(cyan, g.artHalf * 1.04f, 1.2f * density, g.activity * (0.3f + 0.6f * g.bass))
}

private fun DrawScope.vhsGlitch(g: Geometry, pink: Color, cyan: Color) {
    val off = 3f * density * (1f + 4f * g.onset)
    val base = g.bandStart + g.room * 0.25f
    val path = polarRing(center.x, center.y, 90) { i, _ -> base + g.room * 0.4f * g.band(i, 90) }
    rotate(0f) {
        drawPath(path, Color(0xFFFF2B6A), alpha = g.activity * 0.7f, style = Stroke(2f * density))
    }
    val shifted = polarRing(center.x + off, center.y, 90) { i, _ -> base + g.room * 0.4f * g.band(i, 90) }
    drawPath(shifted, Color(0xFF6CF2FF), alpha = g.activity * 0.7f, style = Stroke(2f * density))
    // Tracking bands.
    for (k in 0 until 3) {
        val y = center.y - g.half + g.half * 2f * frac(g.time * 0.3f + k / 3f)
        drawRect(cyan, Offset(center.x - g.half, y), Size(g.half * 2f, 2f * density), alpha = g.activity * 0.25f * (0.4f + g.level))
    }
}

private fun DrawScope.mountainLine(g: Geometry, pink: Color, cyan: Color) {
    val n = 36
    val path = Path()
    for (i in 0..n) {
        val ang = angle(i % n, n)
        val v = g.band(i % n, n)
        val r = g.bandStart + g.room * (if (i % 2 == 0) 0.1f + 0.75f * v else 0.06f)
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    glowPath(pink, path, 1.6f * density, g.activity, core = cyan)
}

// ---- Enchanted Forest --------------------------------------------------------------------------

private fun DrawScope.fireflies(g: Geometry, glow: Color) {
    val n = g.count(34)
    for (k in 0 until n) {
        val ang = rnd(k, 81) * TAU + g.time * (0.1f + 0.2f * rnd(k, 82)) * (if (k % 2 == 0) 1f else -1f)
        val r = g.bandStart + g.room * (0.1f + 0.8f * rnd(k, 83)) + sin(g.time * 2f + k) * 6f * density
        val blink = (0.5f + 0.5f * sin(g.time * (2f + 3f * rnd(k, 84)) + k)) * (0.4f + 0.6f * g.drive)
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        drawCircle(glow, 8f * density, p, alpha = g.activity * 0.15f * blink)
        drawCircle(glow, 2f * density, p, alpha = g.activity * blink)
    }
}

private fun DrawScope.vines(g: Geometry, moss: Color) {
    val n = 6
    for (k in 0 until n) {
        val a0 = angle(k, n)
        val len = 0.3f + 0.7f * g.band(k * 2, n * 2)
        val path = Path()
        val steps = 20
        for (s in 0..steps) {
            val f = s / steps.toFloat() * len
            val r = g.bandStart + g.room * f
            val ang = a0 + sin(f * 9f + g.time) * 0.25f
            val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
            if (s == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            if (s % 5 == 4) leaf(p, 9f * density, moss, ang * 57.3f + (if (s % 10 == 4) 60f else -60f), g.activity)
        }
        drawPath(path, Color(0xFF4F8A3A), alpha = g.activity, style = Stroke(2f * density, cap = StrokeCap.Round))
    }
}

private fun DrawScope.mushroom(p: Offset, r: Float, alpha: Float) {
    drawRect(Color(0xFFF4EBDC), Offset(p.x - r * 0.3f, p.y - r * 0.2f), Size(r * 0.6f, r * 0.9f), alpha = alpha)
    drawArc(Color(0xFFE5604D), 180f, 180f, true, Offset(p.x - r, p.y - r * 0.9f), Size(r * 2f, r * 1.4f), alpha = alpha)
    drawCircle(Color.White, r * 0.16f, Offset(p.x - r * 0.35f, p.y - r * 0.5f), alpha = alpha)
    drawCircle(Color.White, r * 0.12f, Offset(p.x + r * 0.3f, p.y - r * 0.6f), alpha = alpha)
}

private fun DrawScope.waterRipples(g: Geometry, moss: Color, ink: Color) {
    for (k in 0 until 5) {
        val p = frac(g.time * 0.3f * (0.6f + g.drive) + k / 5f)
        val r = g.bandStart + g.room * p
        drawCircle(if (k % 2 == 0) ink else moss, r, center, alpha = g.activity * (1f - p) * (0.3f + 0.5f * g.level), style = Stroke((1f + 2f * (1f - p)) * density))
    }
    for (k in 0 until 3) leaf(Offset(center.x + cos(g.time * 0.2f + k * 2f) * g.bandEnd * 0.8f, center.y + sin(g.time * 0.2f + k * 2f) * g.bandEnd * 0.8f), 14f * density, moss, g.time * 20f + k * 90f, g.activity)
}

private fun DrawScope.treeRings(g: Geometry, bark: Color, moss: Color) {
    for (k in 0 until 7) {
        val base = g.bandStart + g.room * (0.06f + 0.13f * k) * (0.85f + 0.3f * g.bass)
        waveRing(g, base, g.room * 0.015f, 5f + k, 0.3f, if (k % 3 == 0) moss else bark, (1.5f + (k % 2)) * density, g.activity * (0.85f - 0.08f * k))
    }
}

// ---- Winter Wonderland --------------------------------------------------------------------------

private fun DrawScope.iceCrystals(g: Geometry, ice: Color, white: Color) {
    val n = 12
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val len = g.room * (0.2f + 0.7f * v)
        val r1 = g.bandStart
        ray(ice, ang, r1, r1 + len, 2f * density, g.activity)
        for (b in 1..3) {
            val rb = r1 + len * b / 4f
            val base = Offset(center.x + cos(ang) * rb, center.y + sin(ang) * rb)
            for (s in listOf(-1f, 1f)) {
                val a = ang + s * 0.7f
                drawLine(white, base, Offset(base.x + cos(a) * len * 0.18f, base.y + sin(a) * len * 0.18f), 1.4f * density, StrokeCap.Round, alpha = g.activity * 0.9f)
            }
        }
    }
}

private fun DrawScope.aurora(g: Geometry) {
    val cols = listOf(Color(0xFF5CF2B0), Color(0xFF6CC8FF), Color(0xFFB07CFF))
    for (k in 0 until 3) {
        val base = g.bandStart + g.room * (0.2f + 0.25f * k)
        val path = polarRing(center.x, center.y, 120) { i, ang -> base + g.room * 0.1f * sin(ang * 3f + g.time * (0.6f + 0.3f * k) + k) * (0.5f + g.band(i, 120)) }
        drawPath(path, cols[k], alpha = g.activity * 0.15f, style = Stroke(16f * density))
        drawPath(path, cols[k], alpha = g.activity * 0.7f, style = Stroke(2f * density))
    }
}

private fun DrawScope.icicles(g: Geometry, ice: Color, white: Color) {
    val n = 40
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val r2 = g.bandStart + g.room * (0.08f + 0.7f * v)
        val w = 5f * density
        val a = Offset(center.x + cos(ang) * g.bandStart, center.y + sin(ang) * g.bandStart)
        val tip = Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2)
        val nx = -sin(ang) * w / 2f
        val ny = cos(ang) * w / 2f
        val p = Path().apply { moveTo(a.x + nx, a.y + ny); lineTo(tip.x, tip.y); lineTo(a.x - nx, a.y - ny); close() }
        drawPath(p, Brush.linearGradient(listOf(white, ice), a, tip), alpha = g.activity * (0.6f + 0.4f * v))
    }
    drawCircle(white, g.bandStart, center, alpha = g.activity * 0.8f, style = Stroke(3f * density))
}

private fun DrawScope.snowBloom(g: Geometry, ice: Color, white: Color) {
    val r = g.bandStart + g.room * (0.3f + 0.6f * g.drive)
    snowflake(center, r, ice, g.activity * 0.8f, g.time * 10f)
    snowflake(center, r * 0.7f, white, g.activity * 0.6f, -g.time * 14f + 30f)
    for (k in 0 until 6) {
        val ang = angle(k, 6) + g.time * 0.2f
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        snowflake(p, 6f * density * (1f + g.onset), white, g.activity, g.time * 40f)
    }
}

private fun DrawScope.bell(p: Offset, r: Float, color: Color, alpha: Float, swing: Float) {
    rotate(swing, Offset(p.x, p.y - r)) {
        val path = Path().apply {
            moveTo(p.x - r, p.y + r * 0.6f)
            cubicTo(p.x - r * 0.9f, p.y - r * 0.2f, p.x - r * 0.6f, p.y - r, p.x, p.y - r)
            cubicTo(p.x + r * 0.6f, p.y - r, p.x + r * 0.9f, p.y - r * 0.2f, p.x + r, p.y + r * 0.6f)
            close()
        }
        drawPath(path, color, alpha = alpha)
        drawCircle(Color(0xFF8A6A24), r * 0.22f, Offset(p.x, p.y + r * 0.7f), alpha = alpha)
        drawCircle(Color(0xFFD9414F), r * 0.2f, Offset(p.x, p.y - r * 1.1f), alpha = alpha)
    }
}

// ---- Cassette Walkman --------------------------------------------------------------------------

private fun DrawScope.reels(g: Geometry, orange: Color, ink: Color) {
    val rr = g.room * 0.34f
    for (s in listOf(-1f, 1f)) {
        val c = Offset(center.x + s * (g.artHalf + rr * 0.9f) * 0.72f, center.y + g.artHalf + rr * 0.2f)
        val spin = g.time * 200f * g.drive * s
        drawCircle(Color(0xFF4A2E1E), rr * (0.6f + 0.35f * g.bass), c, alpha = g.activity)
        drawCircle(Color(0xFFF7F3EA), rr * 0.5f, c, alpha = g.activity)
        rotate(spin, c) {
            for (k in 0 until 6) {
                val a = k * 60f * kotlin.math.PI.toFloat() / 180f
                drawLine(ink, Offset(c.x + cos(a) * rr * 0.16f, c.y + sin(a) * rr * 0.16f), Offset(c.x + cos(a) * rr * 0.4f, c.y + sin(a) * rr * 0.4f), rr * 0.08f, StrokeCap.Round, alpha = g.activity)
            }
        }
    }
    drawCircle(orange, g.artHalf * 1.04f, center, alpha = g.activity * (0.4f + 0.6f * g.level), style = Stroke(3f * density))
    radialBars(g, 40, { _, _ -> orange }, 2f, StrokeCap.Round)
}

private fun DrawScope.vuNeedles(g: Geometry, orange: Color, ink: Color) {
    // Two VU scales wrap the halo: left channel over the top, right under the bottom.
    // A pointer rides each scale with the level; the last stretch is the red zone.
    val inner = g.bandStart + g.room * 0.12f
    val outer = g.bandStart + g.room * 0.42f
    val deg = kotlin.math.PI.toFloat() / 180f
    for ((k, from) in listOf(200f, 20f).withIndex()) {
        val v = (if (k == 0) g.bass else g.treble).coerceIn(0f, 1f)
        val tl = Offset(center.x - outer, center.y - outer)
        drawArc(Color(0xFFF2E6C9), from, 140f, false, tl, Size(outer * 2f, outer * 2f), alpha = g.activity * 0.5f, style = Stroke((outer - inner) * 0.35f))
        drawArc(Color(0xFFE5483B), from + 110f, 30f, false, tl, Size(outer * 2f, outer * 2f), alpha = g.activity, style = Stroke(3f * density))
        for (t in 0..14) {
            val a = (from + t * 10f) * deg
            val long = t % 2 == 0
            val r0 = if (long) inner else (inner + outer) / 2f
            drawLine(if (t >= 11) Color(0xFFE5483B) else ink, Offset(center.x + cos(a) * r0, center.y + sin(a) * r0), Offset(center.x + cos(a) * outer, center.y + sin(a) * outer), (if (long) 1.6f else 1f) * density, alpha = g.activity)
        }
        val na = (from + 140f * v) * deg
        val tip = outer + g.room * 0.12f
        drawLine(orange, Offset(center.x + cos(na) * (inner - g.room * 0.06f), center.y + sin(na) * (inner - g.room * 0.06f)), Offset(center.x + cos(na) * tip, center.y + sin(na) * tip), 2.5f * density, StrokeCap.Round, alpha = g.activity)
        drawCircle(orange, 3.5f * density, Offset(center.x + cos(na) * tip, center.y + sin(na) * tip), alpha = g.activity)
    }
}

private fun DrawScope.hiss(g: Geometry, ink: Color, orange: Color) {
    for (k in 0 until 3) {
        val base = g.bandStart + g.room * (0.15f + 0.25f * k)
        val path = polarRing(center.x, center.y, 160) { i, _ -> base + (rnd(i + (g.time * 12f).toInt() * 7, k) - 0.5f) * g.room * 0.08f * (0.3f + g.treble) }
        drawPath(path, if (k == 1) orange else ink, alpha = g.activity * 0.45f, style = Stroke(1f * density))
    }
}

private fun DrawScope.rewind(g: Geometry, orange: Color, blue: Color) {
    val n = 16
    for (i in 0 until n) {
        val ang0 = angle(i, n) - g.time * 2.5f * g.drive
        val r = g.bandStart + g.room * (0.15f + 0.6f * rnd(i, 91))
        val sweep = 25f + 40f * g.band(i, n)
        arcAt(if (i % 2 == 0) orange else blue, r, ang0 * 57.3f, sweep, 2.5f * density, g.activity * 0.8f, StrokeCap.Round)
    }
}

private fun DrawScope.sticker(p: Offset, r: Float, color: Color, alpha: Float, rot: Float) {
    rotate(rot, p) {
        drawRoundRect(color, Offset(p.x - r, p.y - r * 0.7f), Size(r * 2f, r * 1.4f), androidx.compose.ui.geometry.CornerRadius(r * 0.3f), alpha = alpha)
        drawCircle(Color.White, r * 0.3f, p, alpha = alpha * 0.9f)
    }
}

// ---- Rock Stage ----------------------------------------------------------------------------------

private fun DrawScope.lightning(g: Geometry, amber: Color, white: Color) {
    val n = 5
    for (k in 0 until n) {
        val strength = g.band(k * 3, n * 3)
        if (strength < 0.25f) continue
        val ang = angle(k, n) + (g.time * 0.5f).toInt() * 0.7f
        val a = Offset(center.x + cos(ang) * g.bandStart, center.y + sin(ang) * g.bandStart)
        val len = g.room * (0.4f + 0.6f * strength)
        val b = Offset(center.x + cos(ang) * (g.bandStart + len), center.y + sin(ang) * (g.bandStart + len))
        val p = boltPath(a, b, 5, len * 0.18f, k + (g.time * 6f).toInt())
        drawPath(p, amber, alpha = g.activity * 0.3f, style = Stroke(8f * density, cap = StrokeCap.Round))
        drawPath(p, white, alpha = g.activity * strength, style = Stroke(2f * density, cap = StrokeCap.Round))
    }
    drawCircle(amber, g.artHalf * 1.05f, center, alpha = g.activity * g.onset, style = Stroke(4f * density))
}

private fun DrawScope.pyro(g: Geometry, red: Color, amber: Color) {
    val n = 10
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val h = g.room * (0.2f + 0.8f * v)
        for (f in 0 until 3) {
            val r = g.bandStart + h * (0.3f + 0.3f * f)
            val wob = sin(g.time * 9f + i + f) * 0.06f
            val p = Offset(center.x + cos(ang + wob) * r, center.y + sin(ang + wob) * r)
            drawCircle(listOf(red, amber, Color(0xFFFFF2C4))[f], (9f - 2.5f * f) * density * (0.6f + v), p, alpha = g.activity * (0.8f - 0.15f * f))
        }
    }
    burstSparks(g, amber)
}

private fun DrawScope.burstSparks(g: Geometry, color: Color) {
    val count = g.count(20)
    for (k in 0 until count) {
        val life = frac(rnd(k, 95) + g.time * 0.6f)
        val ang = rnd(k, 96) * TAU
        val r = g.bandStart + g.room * life
        dotAt(color, ang, r, 1.6f * density, g.activity * (1f - life) * g.drive)
    }
}

private fun DrawScope.strings(g: Geometry, n: Int, color: Color, glint: Color) {
    for (k in 0 until n) {
        val base = g.bandStart + g.room * (0.1f + 0.8f * k / n)
        val v = g.band(k * 3 + 1, n * 3)
        val path = polarRing(center.x, center.y, 160) { i, ang -> base + g.room * 0.05f * v * sin(ang * (10f + k * 4f) + g.time * (12f + k * 3f)) }
        drawPath(path, color, alpha = g.activity * (0.45f + 0.5f * v), style = Stroke((0.8f + 0.35f * (n - k)) * density))
    }
    drawCircle(glint, g.artHalf * 1.04f, center, alpha = g.activity * 0.5f, style = Stroke(1f * density))
}

private fun DrawScope.crowd(g: Geometry, ink: Color, red: Color) {
    val n = 22
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val lift = g.room * (0.25f + 0.55f * v) * (0.6f + 0.4f * abs(sin(g.time * 5f + i)))
        val base = g.bandStart + g.room * 0.05f
        ray(ink, ang, base, base + lift, 3f * density, g.activity * 0.8f)
        val tip = Offset(center.x + cos(ang) * (base + lift), center.y + sin(ang) * (base + lift))
        drawCircle(if (i % 4 == 0) red else ink, 4f * density, tip, alpha = g.activity)
        // Horns up: two fingers.
        for (s in listOf(-0.12f, 0.12f)) {
            val a = ang + s
            drawLine(ink, tip, Offset(tip.x + cos(a) * 6f * density, tip.y + sin(a) * 6f * density), 1.6f * density, StrokeCap.Round, alpha = g.activity)
        }
    }
}

private fun DrawScope.stageSweep(g: Geometry, red: Color, amber: Color) {
    for (k in 0 until 4) {
        val ang = g.time * (0.6f + 0.15f * k) * (if (k % 2 == 0) 1f else -1f) + k * 1.6f
        val spread = 0.18f + 0.1f * g.level
        val p = Path().apply {
            moveTo(center.x + cos(ang - spread * 0.3f) * g.bandStart, center.y + sin(ang - spread * 0.3f) * g.bandStart)
            lineTo(center.x + cos(ang - spread) * g.bandEnd, center.y + sin(ang - spread) * g.bandEnd)
            lineTo(center.x + cos(ang + spread) * g.bandEnd, center.y + sin(ang + spread) * g.bandEnd)
            lineTo(center.x + cos(ang + spread * 0.3f) * g.bandStart, center.y + sin(ang + spread * 0.3f) * g.bandStart)
            close()
        }
        drawPath(p, if (k % 2 == 0) red else amber, alpha = g.activity * (0.2f + 0.35f * g.drive))
    }
    drawCircle(amber, g.artHalf * 1.05f, center, alpha = g.activity * 0.6f, style = Stroke(2f * density))
}

// ---- Street Graffiti -------------------------------------------------------------------------------

private fun DrawScope.drips(g: Geometry) {
    val n = 28
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val col = Spray[i % 4]
        val r2 = g.bandStart + g.room * (0.1f + 0.75f * v)
        ray(col, ang, g.bandStart, r2, 4f * density, g.activity)
        dotAt(col, ang, r2, 3.5f * density, g.activity)
    }
    drawCircle(Spray[0], g.artHalf * 1.04f, center, alpha = g.activity, style = Stroke(5f * density))
}

private fun DrawScope.stomp(g: Geometry, pink: Color, mint: Color) {
    for (k in 0 until 3) {
        val p = frac(g.time * 0.8f + k / 3f)
        val r = g.bandStart + g.room * p * (0.6f + 0.4f * g.bass)
        drawCircle(if (k % 2 == 0) pink else mint, r, center, alpha = g.activity * (1f - p) * (0.4f + 0.6f * g.onset + 0.3f * g.level), style = Stroke((8f * (1f - p) + 1f) * density))
    }
}

private fun DrawScope.colorRipples(g: Geometry, cols: List<Color>) {
    for (k in 0 until 4) {
        val base = g.bandStart + g.room * (0.1f + 0.22f * k)
        waveRing(g, base, g.room * 0.05f * g.drive, 6f + k * 2f, 1.5f + k, cols[k % cols.size], 4f * density, g.activity * 0.8f)
    }
}

// ---- Kawaii Pastel ---------------------------------------------------------------------------------

private fun DrawScope.rainbowRings(g: Geometry) {
    Pastels.forEachIndexed { k, col ->
        val r = g.bandStart + g.room * (0.1f + 0.13f * k) * (0.8f + 0.4f * g.drive)
        drawCircle(col, r, center, alpha = g.activity * 0.85f, style = Stroke((5f + 2f * g.band(k * 2, 12)) * density))
    }
}

private fun DrawScope.bubbles(g: Geometry) {
    val count = g.count(30)
    for (k in 0 until count) {
        val life = frac(rnd(k, 101) + g.time * (0.1f + 0.15f * rnd(k, 102)) * (0.6f + g.drive))
        val ang = rnd(k, 103) * TAU
        val r = g.bandStart + g.room * life
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        val s = (4f + 8f * rnd(k, 104)) * density * (if (life > 0.85f) 1f + (life - 0.85f) * 4f else 1f)
        val col = Pastels[k % 6]
        val al = g.activity * (if (life > 0.85f) (1f - life) * 6f else 1f)
        drawCircle(col, s, p, alpha = al * 0.35f)
        drawCircle(col, s, p, alpha = al, style = Stroke(1.5f * density))
        drawCircle(Color.White, s * 0.25f, Offset(p.x - s * 0.35f, p.y - s * 0.35f), alpha = al)
    }
}

// ---- Desert Western --------------------------------------------------------------------------------

private fun DrawScope.haze(g: Geometry, orange: Color, gold: Color) {
    for (k in 0 until 5) {
        val base = g.bandStart + g.room * (0.08f + 0.17f * k)
        waveRing(g, base, g.room * 0.03f * (1f + g.level), 14f + k * 3f, 3f + k, if (k % 2 == 0) orange else gold, 1.4f * density, g.activity * (0.6f - 0.08f * k))
    }
}

private fun DrawScope.dunes(g: Geometry, orange: Color, gold: Color) {
    for (k in 0 until 3) {
        val base = g.bandStart + g.room * (0.05f + 0.2f * k)
        val path = polarRing(center.x, center.y, 120) { i, ang -> base + g.room * (0.05f + 0.25f * g.band(i, 120)) * (0.5f + 0.5f * sin(ang * 4f + k + g.time * 0.3f)) }
        drawPath(path, lerp(gold, orange, k / 2f), alpha = g.activity * (0.5f - 0.1f * k))
    }
}

private fun DrawScope.campfire(g: Geometry, orange: Color, gold: Color) {
    val n = 16
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val h = g.room * (0.25f + 0.6f * v) * (0.85f + 0.15f * sin(g.time * 10f + i))
        val base = Offset(center.x + cos(ang) * g.bandStart, center.y + sin(ang) * g.bandStart)
        val tip = Offset(center.x + cos(ang) * (g.bandStart + h), center.y + sin(ang) * (g.bandStart + h))
        val w = 8f * density
        val nx = -sin(ang) * w
        val ny = cos(ang) * w
        val p = Path().apply {
            moveTo(base.x + nx, base.y + ny)
            cubicTo(base.x + nx, base.y + ny, tip.x + nx * 0.6f, tip.y + ny * 0.6f, tip.x, tip.y)
            cubicTo(tip.x - nx * 0.6f, tip.y - ny * 0.6f, base.x - nx, base.y - ny, base.x - nx, base.y - ny)
            close()
        }
        drawPath(p, Brush.linearGradient(listOf(Color(0xFFFFE3A0), gold, orange, Color.Transparent), base, tip), alpha = g.activity)
    }
    burstSparks(g, gold)
}

private fun DrawScope.sheriff(g: Geometry, gold: Color) {
    val n = 8
    val r = g.bandStart + g.room * 0.45f
    for (i in 0 until n) {
        val ang = angle(i, n) + g.time * 0.3f
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        val s = 9f * density * (0.8f + 0.8f * g.band(i, n))
        drawPath(starPath(p, s, s * 0.5f, 6, -90f + g.time * 40f), gold, alpha = g.activity)
    }
    drawCircle(gold, g.artHalf * 1.05f, center, alpha = g.activity * 0.7f, style = Stroke(2f * density))
    drawCircle(gold, r, center, alpha = g.activity * 0.25f, style = Stroke(1f * density))
}

private fun DrawScope.echo(g: Geometry, orange: Color, ink: Color) {
    for (k in 0 until 6) {
        val p = frac(g.time * 0.25f + k / 6f)
        val r = g.bandStart + g.room * p
        val sweep = 60f + 60f * g.level
        for (q in 0 until 3) arcAt(if (k % 2 == 0) orange else ink, r, q * 120f + p * 90f, sweep, 2f * density, g.activity * (1f - p) * 0.9f, StrokeCap.Round)
    }
}

private fun DrawScope.weed(p: Offset, r: Float, spin: Float, alpha: Float) {
    rotate(spin, p) {
        for (k in 0 until 5) rotate(k * 36f, p) { drawOval(Color(0xFFC59A62), Offset(p.x - r, p.y - r * 0.5f), Size(r * 2f, r), alpha = alpha, style = Stroke(1.2f * density)) }
    }
}

// ---- Classical Concert Hall ----------------------------------------------------------------------

private fun DrawScope.sheet(g: Geometry, gold: Color, ivory: Color) {
    for (k in 0 until 5) {
        val r = g.bandStart + g.room * (0.18f + 0.07f * k)
        drawCircle(gold, r, center, alpha = g.activity * 0.5f, style = Stroke(0.9f * density))
    }
    val n = 12
    for (i in 0 until n) {
        val ang = angle(i, n) + g.time * 0.25f
        val line = (g.band(i, n) * 4.9f).toInt()
        val r = g.bandStart + g.room * (0.18f + 0.07f * line)
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        noteMark(p, 6f * density, if (i % 3 == 0) gold else ivory, g.activity)
    }
}

private fun DrawScope.crystals(g: Geometry, gold: Color, ivory: Color) {
    val n = 18
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val r2 = g.bandStart + g.room * (0.15f + 0.6f * v)
        ray(gold, ang, g.bandStart, r2, 1f * density, g.activity * 0.7f)
        val p = Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2)
        rotate(ang * 57.3f + 90f, p) {
            drawPath(Path().apply { moveTo(p.x, p.y - 7f * density); lineTo(p.x + 3.5f * density, p.y); lineTo(p.x, p.y + 7f * density); lineTo(p.x - 3.5f * density, p.y); close() }, ivory, alpha = g.activity)
        }
        if ((i + (g.time * 4f).toInt()) % 5 == 0) twinkle(p, 6f * density * (1f + g.onset), Color.White, g.activity)
    }
}

private fun DrawScope.harp(g: Geometry, gold: Color, ivory: Color) {
    val n = 24
    val sweep = 300f
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = (-90f - sweep / 2f + sweep * i / (n - 1)) * kotlin.math.PI.toFloat() / 180f
        val len = g.room * (0.3f + 0.6f * (1f - abs(i - n / 2f) / (n / 2f)))
        val wob = sin(g.time * 20f + i) * 3f * density * v
        val a = Offset(center.x + cos(ang) * g.bandStart, center.y + sin(ang) * g.bandStart)
        val b = Offset(center.x + cos(ang) * (g.bandStart + len) + wob, center.y + sin(ang) * (g.bandStart + len))
        drawLine(if (i % 7 == 0) Color(0xFF9E2235) else ivory, a, b, (0.8f + 1.4f * v) * density, StrokeCap.Round, alpha = g.activity * (0.5f + 0.5f * v))
    }
    arcAt(gold, g.bandEnd * 0.95f, -90f - sweep / 2f, sweep, 3f * density, g.activity, StrokeCap.Round)
}

private fun DrawScope.metronome(g: Geometry, gold: Color, ivory: Color) {
    val swing = sin(g.time * 3.2f) * 0.6f
    val pivot = Offset(center.x, center.y + g.artHalf * 0.2f)
    val len = g.bandEnd * 0.95f
    val ang = -kotlin.math.PI.toFloat() / 2f + swing
    val tip = Offset(pivot.x + cos(ang) * len, pivot.y + sin(ang) * len)
    drawLine(gold, pivot, tip, 2f * density, StrokeCap.Round, alpha = g.activity * 0.7f)
    val bob = Offset(pivot.x + cos(ang) * len * 0.85f, pivot.y + sin(ang) * len * 0.85f)
    drawRect(gold, Offset(bob.x - 6f * density, bob.y - 4f * density), Size(12f * density, 8f * density), alpha = g.activity)
    for (k in -4..4) {
        val a = -kotlin.math.PI.toFloat() / 2f + k * 0.15f
        val r1 = len * 0.97f
        drawLine(ivory, Offset(pivot.x + cos(a) * r1, pivot.y + sin(a) * r1), Offset(pivot.x + cos(a) * (r1 + 6f * density), pivot.y + sin(a) * (r1 + 6f * density)), 1.2f * density, alpha = g.activity * (0.4f + 0.6f * g.band(k + 4, 9)))
    }
    drawCircle(gold, g.artHalf * 1.04f, center, alpha = g.activity * (0.3f + 0.6f * g.onset), style = Stroke(2f * density))
}

private fun DrawScope.orchestra(g: Geometry, gold: Color, red: Color, ivory: Color) {
    val parts = floatArrayOf(g.bass, g.mid, g.treble)
    val cols = listOf(red, gold, ivory)
    for (k in 0 until 3) {
        val base = g.bandStart + g.room * (0.15f + 0.28f * k)
        waveRing(g, base, g.room * 0.08f * (0.3f + parts[k]), 5f + 3f * k, 1f + 0.6f * k, cols[k], (1.5f + 1.5f * parts[k]) * density, g.activity * (0.5f + 0.5f * parts[k]))
    }
}

// ---- Clover --------------------------------------------------------------------------------------

/** Four rounded leaves opening round the cover, in three fine outlines that follow each other. */
private fun DrawScope.cloverBloom(g: Geometry, sage: Color, butter: Color) {
    for (k in 0 until 3) {
        val open = g.room * (0.30f + 0.42f * g.bass + 0.12f * g.level) * (1f - 0.24f * k)
        val turn = g.time * 0.12f + k * 0.06f
        val path = polarRing(center.x, center.y, 160) { i, ang ->
            g.bandStart + g.room * 0.05f * k + open * abs(sin(ang * 2f + turn)) + g.room * 0.12f * g.band(i, 160)
        }
        if (k == 0) drawPath(path, sage, 0.10f * g.activity)
        drawPath(path, sage, g.activity * (1f - 0.28f * k), Stroke((2f - 0.4f * k) * density))
    }
    // A dewdrop in each fold.
    for (i in 0 until 4) {
        val a = (i * TAU / 4f) - g.time * 0.06f
        dotAt(butter, a, g.bandStart + g.room * (0.16f + 0.4f * g.onset), (1.8f + 1.6f * g.level) * density, g.activity * (0.5f + 0.5f * g.level))
    }
}

/** Square frames with corner handles turning between thin rings. */
private fun DrawScope.luckyFrame(g: Geometry, sage: Color, butter: Color) {
    for (k in 0 until 2) {
        // A square's corners reach 1.41 times its half side, so this keeps them on the canvas.
        val half = (g.bandEnd - 3f * density) / 1.42f * (0.93f + 0.07f * (if (k == 0) g.bass else g.treble))
        rotate((if (k == 0) 1f else -1f) * g.time * 9f + 45f * k, center) { cloverFrame(center, half, if (k == 0) sage else butter, g.activity * (0.9f - 0.35f * k), gap = 4f * density) }
    }
    drawCircle(sage, g.bandStart + g.room * 0.30f * g.level, center, g.activity * 0.8f, Stroke(1.6f * density))
}

/** Dashed rings, each driven by its own part of the sound. */
private fun DrawScope.dashedOrbit(g: Geometry, sage: Color, butter: Color) {
    val parts = listOf(g.bass, g.mid, g.treble, g.level)
    parts.forEachIndexed { k, v ->
        val r = g.bandStart + g.room * (0.10f + 0.24f * k) + g.room * 0.10f * v
        val n = 20 + 8 * k
        val turn = g.time * (if (k % 2 == 0) 14f else -10f)
        for (i in 0 until n) arcAt(if (k == 2) butter else sage, r, i * 360f / n + turn, 360f / n * (0.35f + 0.35f * v), (1.4f + 2.6f * v) * density, g.activity * (0.45f + 0.55f * v), StrokeCap.Round)
    }
}
