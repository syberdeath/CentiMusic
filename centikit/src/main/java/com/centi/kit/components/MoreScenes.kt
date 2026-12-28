package com.centi.kit.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.centi.kit.theme.Scene
import com.centi.kit.theme.WallpaperColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Backdrops for the later CentiMusic themes in the suite apps. Each keeps its scenery to the
 * edges and corners and stays faint, so lists, the dial pad and message bubbles read clearly.
 */

private fun rnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** True for the scenes drawn here. */
internal val Scene.isMore: Boolean
    get() = when (this) {
        Scene.ARCADE, Scene.SYNTH, Scene.FOREST, Scene.WINTER, Scene.CASSETTE,
        Scene.ROCK, Scene.GRAFFITI, Scene.KAWAII, Scene.WESTERN, Scene.CLASSICAL, Scene.CLOVER, Scene.WALLPAPER -> true
        else -> false
    }

internal fun DrawScope.moreScene(scene: Scene, intensity: Float) {
    when (scene) {
        Scene.ARCADE -> arcadeScene(intensity)
        Scene.SYNTH -> synthScene(intensity)
        Scene.FOREST -> forestScene(intensity)
        Scene.WINTER -> winterScene(intensity)
        Scene.CASSETTE -> cassetteScene(intensity)
        Scene.ROCK -> rockScene(intensity)
        Scene.GRAFFITI -> graffitiScene(intensity)
        Scene.KAWAII -> kawaiiScene(intensity)
        Scene.WESTERN -> westernScene(intensity)
        Scene.CLASSICAL -> classicalScene(intensity)
        Scene.CLOVER -> cloverScene(intensity * 0.55f)
        Scene.WALLPAPER -> wallpaperScene(WallpaperColors.palette, intensity)
        else -> Unit
    }
}

/** The ring colour round the big call button in each later theme. */
internal fun moreCallRing(scene: Scene): Brush? = when (scene) {
    Scene.ARCADE -> Brush.sweepGradient(listOf(Color(0xFFFFE14D), Color(0xFF39FF88), Color(0xFFFF4D8D), Color(0xFFFFE14D)))
    Scene.SYNTH -> Brush.sweepGradient(listOf(Color(0xFFFF5FA2), Color(0xFFFFA24C), Color(0xFF6CF2FF), Color(0xFFFF5FA2)))
    Scene.KAWAII -> Brush.sweepGradient(listOf(Color(0xFFFF9EB5), Color(0xFFFFE07A), Color(0xFFA8E6B5), Color(0xFF9FD8FF), Color(0xFFC8B4FF), Color(0xFFFF9EB5)))
    Scene.GRAFFITI -> Brush.sweepGradient(listOf(Color(0xFFFF3EA5), Color(0xFF2EE6A6), Color(0xFFFFD23F), Color(0xFFFF3EA5)))
    Scene.FOREST -> Brush.sweepGradient(listOf(Color(0xFF8CCF6E), Color(0xFFF4E285), Color(0xFF8CCF6E)))
    Scene.WINTER -> Brush.sweepGradient(listOf(Color(0xFF9ED3F0), Color(0xFF2F7FCF), Color(0xFF9ED3F0)))
    Scene.CASSETTE -> Brush.sweepGradient(listOf(Color(0xFFE8601C), Color(0xFF2F5F9E), Color(0xFFE0A82E), Color(0xFFE8601C)))
    Scene.ROCK -> Brush.sweepGradient(listOf(Color(0xFFE3262E), Color(0xFFF5B83D), Color(0xFFE3262E)))
    Scene.WESTERN -> Brush.sweepGradient(listOf(Color(0xFFF2C14E), Color(0xFFE5803A), Color(0xFFF2C14E)))
    Scene.CLASSICAL -> Brush.sweepGradient(listOf(Color(0xFFF7DE8E), Color(0xFFD9B45A), Color(0xFF8A6A24), Color(0xFFF7DE8E)))
    Scene.WALLPAPER -> WallpaperColors.palette.run { Brush.sweepGradient(listOf(accent, accent2, accent)) }
    Scene.CLOVER -> Brush.sweepGradient(listOf(Color(0xFFB5D3A1), Color(0xFF457A40), Color(0xFFB5D3A1)))
    else -> null
}

private fun DrawScope.arcadeScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF0F0B24))
    val px = 3f * density
    for (k in 0 until 40) drawRect(if (k % 5 == 0) Color(0xFF3DD6FF) else Color.White, Offset(w * rnd(k, 1), h * rnd(k, 2)), Size(px, px), alpha = 0.25f * i)
    val glow = Offset(w * 0.95f, 0f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFF4D8D).copy(alpha = 0.18f * i), Color.Transparent), glow, w * 0.7f), w * 0.7f, glow)
    // Pixel floor along the bottom.
    var x = 0f
    while (x < w) {
        drawRect(Color(0xFFFF4D8D), Offset(x, h - px * 3f), Size(px * 6f, px), alpha = 0.5f * i)
        x += px * 8f
    }
    var y = 0f
    while (y < h) { drawRect(Color.Black, Offset(0f, y), Size(w, 1f * density), alpha = 0.12f); y += 4f * density }
}

private fun DrawScope.synthScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A0B3E), Color(0xFF140626), Color(0xFF0E0420))))
    val top = h * 0.9f
    // A striped sun setting on the horizon, clear of the header buttons.
    val sc = Offset(w * 0.18f, top)
    val r = w * 0.15f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFF5FA2).copy(alpha = 0.3f * i), Color.Transparent), sc, r * 2.2f), r * 2.2f, sc)
    drawArc(Brush.verticalGradient(listOf(Color(0xFFFFD36B), Color(0xFFFF5FA2)), sc.y - r, sc.y), 180f, 180f, true, Offset(sc.x - r, sc.y - r), Size(r * 2f, r * 2f), alpha = 0.35f * i)
    for (k in 0 until 3) drawRect(Color(0xFF140626), Offset(sc.x - r, sc.y - r * (0.75f - 0.25f * k)), Size(r * 2f, r * 0.05f * (k + 1)), alpha = 0.9f)
    val vx = w / 2f
    for (k in -8..8) drawLine(Color(0xFFFF5FA2), Offset(vx + k * w * 0.03f, top), Offset(vx + k * w * 0.2f, h), 1f * density, alpha = 0.25f * i)
    for (k in 0 until 4) {
        val y = top + (h - top) * (k / 4f) * (k / 4f)
        drawLine(Color(0xFFFF5FA2), Offset(0f, y), Offset(w, y), 1f * density, alpha = 0.25f * i)
    }
}

private fun DrawScope.pine(x: Float, base: Float, hgt: Float, color: Color, alpha: Float) {
    for (t in 0 until 3) {
        val y = base - hgt * (0.2f + 0.25f * t)
        val tw = hgt * 0.42f * (1f - 0.22f * t)
        val p = Path().apply { moveTo(x, y - hgt * 0.32f); lineTo(x + tw / 2f, y); lineTo(x - tw / 2f, y); close() }
        drawPath(p, color, alpha = alpha)
    }
    drawRect(color, Offset(x - hgt * 0.03f, base - hgt * 0.2f), Size(hgt * 0.06f, hgt * 0.2f), alpha = alpha)
}

private fun DrawScope.forestScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0E2420), Color(0xFF0B1A14), Color(0xFF0A1711))))
    val glow = Offset(w * 0.1f, 0f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFF4E285).copy(alpha = 0.12f * i), Color.Transparent), glow, w * 0.8f), w * 0.8f, glow)
    for (k in 0 until 9) pine(w * (k / 8f), h * 1.01f, h * (0.1f + 0.06f * rnd(k, 3)), Color(0xFF15372B), i)
    for (k in 0 until 14) {
        val p = Offset(w * rnd(k, 5), h * rnd(k, 6))
        drawCircle(Color(0xFFF4E285), 6f * density, p, alpha = 0.08f * i)
        drawCircle(Color(0xFFF4E285), 1.6f * density, p, alpha = 0.6f * i * rnd(k, 7))
    }
}

private fun DrawScope.flake(c: Offset, r: Float, color: Color, alpha: Float) {
    for (k in 0 until 6) {
        val a = k * PI.toFloat() / 3f
        drawLine(color, c, Offset(c.x + cos(a) * r, c.y + sin(a) * r), r * 0.16f, StrokeCap.Round, alpha = alpha)
    }
}

private fun DrawScope.winterScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFE2F0FA), Color(0xFFEFF6FC), Color(0xFFF7FBFE))))
    val hill = Path().apply {
        moveTo(0f, h)
        var x = 0f
        while (x <= w + 8f) { lineTo(x, h * 0.94f + sin(x / w * 6f) * h * 0.012f); x += 8f }
        lineTo(w, h); close()
    }
    drawPath(hill, Color.White)
    for (k in 0 until 3) pine(w * (0.8f + 0.08f * k), h * 0.96f, h * (0.08f + 0.02f * k), Color(0xFF7FA9C4), 0.6f * i)
    for (k in 0 until 36) {
        val p = Offset(w * rnd(k, 1), h * rnd(k, 2))
        if (k % 4 == 0) flake(p, 5f * density, Color(0xFF9ED3F0), 0.6f * i) else drawCircle(Color(0xFF9ED3F0), (1f + 1.5f * rnd(k, 3)) * density, p, alpha = 0.5f * i)
    }
}

private fun DrawScope.cassetteScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFFE9E1D3))
    for (k in 0 until 120) drawCircle(Color.Black, 0.6f * density, Offset(w * rnd(k, 1), h * rnd(k, 2)), alpha = 0.05f * i)
    val stripes = listOf(Color(0xFFE0A82E), Color(0xFFE8601C), Color(0xFF2F5F9E))
    for (k in 0 until 3) drawRect(stripes[k], Offset(0f, h * (0.965f + 0.008f * k)), Size(w, h * 0.006f), alpha = 0.55f * i)
    // A tape reel in the bottom-left corner, clear of the header buttons.
    val c = Offset(w * 0.02f, h * 0.95f)
    val r = w * 0.16f
    drawCircle(Color(0xFF4A2E1E), r, c, alpha = 0.12f * i)
    drawCircle(Color(0xFF2B2622), r * 0.35f, c, alpha = 0.18f * i, style = Stroke(2f * density))
}

private fun DrawScope.rockScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF0A0909))
    for (k in 0 until 3) {
        val ox = w * (0.15f + 0.35f * k)
        val beam = Path().apply { moveTo(ox - w * 0.01f, 0f); lineTo(ox + w * 0.01f, 0f); lineTo(ox + w * 0.18f, h * 0.45f); lineTo(ox - w * 0.08f, h * 0.45f); close() }
        drawPath(beam, Brush.verticalGradient(listOf((if (k % 2 == 0) Color(0xFFE3262E) else Color(0xFFF5B83D)).copy(alpha = 0.14f * i), Color.Transparent), 0f, h * 0.45f))
    }
    val base = Offset(w * 0.5f, h * 1.05f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFE3262E).copy(alpha = 0.14f * i), Color.Transparent), base, w * 0.7f), w * 0.7f, base)
}

private fun DrawScope.graffitiScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF1E1A1A))
    val bh = 16f * density
    val bw = 38f * density
    var y = 0f
    var row = 0
    while (y < h) {
        var x = if (row % 2 == 0) 0f else -bw / 2f
        while (x < w) {
            drawRect(Color(0xFF3A2A26), Offset(x + density, y + density), Size(bw - 2f * density, bh - 2f * density), alpha = 0.35f * i * (0.75f + 0.25f * rnd(row * 31 + (x / bw).toInt(), 5)))
            x += bw
        }
        y += bh
        row++
    }
    for ((k, c) in listOf(Offset(w * 1.0f, h * 0.42f), Offset(w * 0.0f, h * 0.95f)).withIndex()) {
        drawCircle(if (k == 0) Color(0xFFFF3EA5) else Color(0xFF2EE6A6), w * 0.05f, c, alpha = 0.22f * i)
        for (d in 0 until 3) drawLine(if (k == 0) Color(0xFFFF3EA5) else Color(0xFF2EE6A6), Offset(c.x - w * 0.03f + d * w * 0.03f, c.y), Offset(c.x - w * 0.03f + d * w * 0.03f, c.y + w * (0.08f + 0.04f * d)), 3f * density, StrokeCap.Round, alpha = 0.22f * i)
    }
}

private fun DrawScope.kawaiiScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE9F2), Color(0xFFFFF1F6), Color(0xFFF4EEFF))))
    val step = 28f * density
    var y = 0f
    var row = 0
    while (y < h) {
        var x = if (row % 2 == 0) 0f else step / 2f
        while (x < w) { drawCircle(Color(0xFFFF6FAE), 2f * density, Offset(x, y), alpha = 0.12f * i); x += step }
        y += step
        row++
    }
    // A rainbow corner.
    val cols = listOf(Color(0xFFFF9EB5), Color(0xFFFFC48A), Color(0xFFFFE07A), Color(0xFFA8E6B5), Color(0xFF9FD8FF), Color(0xFFC8B4FF))
    val c = Offset(w, h)
    cols.forEachIndexed { k, col ->
        val r = w * 0.34f - k * w * 0.025f
        drawArc(col, 180f, 90f, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), alpha = 0.45f * i, style = Stroke(w * 0.025f))
    }
}

private fun DrawScope.westernScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A1E22), Color(0xFF24150F), Color(0xFF1C100B))))
    val sun = Offset(w * 0.88f, h * 0.03f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFE5803A).copy(alpha = 0.22f * i), Color.Transparent), sun, w * 0.8f), w * 0.8f, sun)
    // A mesa silhouette along the bottom.
    val m = Path().apply {
        moveTo(0f, h); lineTo(0f, h * 0.95f); lineTo(w * 0.18f, h * 0.95f); lineTo(w * 0.22f, h * 0.975f); lineTo(w * 0.66f, h * 0.975f)
        lineTo(w * 0.7f, h * 0.93f); lineTo(w * 0.86f, h * 0.93f); lineTo(w * 0.9f, h * 0.975f); lineTo(w, h * 0.975f); lineTo(w, h); close()
    }
    drawPath(m, Color(0xFF8E3B24), alpha = 0.55f * i)
}

private fun DrawScope.classicalScene(i: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A0D14), Color(0xFF1C0A0E), Color(0xFF12060A))))
    val step = 34f * density
    var y = 0f
    var row = 0
    while (y < h) {
        var x = if (row % 2 == 0) 0f else step / 2f
        while (x < w) {
            drawPath(Path().apply { moveTo(x, y - 4f * density); lineTo(x + 4f * density, y); lineTo(x, y + 4f * density); lineTo(x - 4f * density, y); close() }, Color(0xFFD9B45A), alpha = 0.06f * i)
            x += step
        }
        y += step
        row++
    }
    // A chandelier glow top-right.
    val c = Offset(w * 0.9f, h * 0.02f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFF2DFA6).copy(alpha = 0.18f * i), Color.Transparent), c, w * 0.6f), w * 0.6f, c)
}
