package com.centimusic.player.ui.themes

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Text
import com.centimusic.player.data.media.ArtworkLoader
import com.centimusic.player.data.media.Song
import com.centimusic.player.ui.pulse.ArtworkPulse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// Colours from the cover
// ---------------------------------------------------------------------------------------------

/** Colours taken from a song's artwork: its most vivid hue, its overall tone, and a deep shade. */
@Stable
data class ArtColors(val vibrant: Color, val muted: Color, val deep: Color)

/**
 * The cover's colours, animated as songs change. Without artwork it falls back to [fallback], so
 * the theme's own accent shows. The cover is read at 32 px on a background thread.
 */
@Composable
fun rememberArtColors(song: Song?, fallback: Color): ArtColors {
    val context = LocalContext.current
    val extracted by produceState<ArtColors?>(null, song?.artworkKey) {
        value = song?.let { s ->
            withContext(Dispatchers.Default) {
                runCatching { ArtworkLoader.load(context, s, 32)?.let { extractArtColors(it) } }.getOrNull()
            }
        }
    }
    val target = extracted ?: ArtColors(fallback, fallback.copy(alpha = 1f), fallback)
    val vibrant by animateColorAsState(target.vibrant, tween(700), label = "artVibrant")
    val muted by animateColorAsState(target.muted, tween(700), label = "artMuted")
    val deep by animateColorAsState(target.deep, tween(700), label = "artDeep")
    return ArtColors(vibrant, muted, deep)
}

/** Picks the strongest hue family (12 buckets weighted by saturation × brightness) and the average tone. */
internal fun extractArtColors(bitmap: android.graphics.Bitmap): ArtColors? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val buckets = 12
    val weight = FloatArray(buckets)
    val sumR = FloatArray(buckets); val sumG = FloatArray(buckets); val sumB = FloatArray(buckets)
    var aR = 0f; var aG = 0f; var aB = 0f
    val hsv = FloatArray(3)
    for (p in pixels) {
        val r = (p shr 16 and 0xFF) / 255f
        val g = (p shr 8 and 0xFF) / 255f
        val b = (p and 0xFF) / 255f
        aR += r; aG += g; aB += b
        android.graphics.Color.colorToHSV(p, hsv)
        val wgt = hsv[1] * hsv[2] * (1f - abs(hsv[2] - 0.65f))
        if (wgt <= 0.02f) continue
        val k = ((hsv[0] / 360f) * buckets).toInt().coerceIn(0, buckets - 1)
        weight[k] += wgt; sumR[k] += r * wgt; sumG[k] += g * wgt; sumB[k] += b * wgt
    }
    val n = pixels.size.toFloat()
    val avg = Color(aR / n, aG / n, aB / n)
    val best = weight.indices.maxByOrNull { weight[it] } ?: return null
    val vibrant = if (weight[best] < 0.5f) {
        avg
    } else {
        val c = Color(sumR[best] / weight[best], sumG[best] / weight[best], sumB[best] / weight[best])
        // Lift saturation and brightness a little so it glows.
        android.graphics.Color.colorToHSV(c.toArgb(), hsv)
        hsv[1] = min(1f, hsv[1] * 1.25f + 0.1f)
        hsv[2] = max(0.75f, hsv[2])
        Color(android.graphics.Color.HSVToColor(hsv))
    }
    android.graphics.Color.colorToHSV(avg.toArgb(), hsv)
    hsv[2] = min(hsv[2], 0.22f)
    val deep = Color(android.graphics.Color.HSVToColor(hsv))
    return ArtColors(vibrant, avg, deep)
}

// ---------------------------------------------------------------------------------------------
// Press feedback
// ---------------------------------------------------------------------------------------------

/** Clickable that springs down to 92% while pressed, with the theme's ripple. */
fun Modifier.springClick(enabled: Boolean = true, role: Role = Role.Button, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "press")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled, role = role, onClick = onClick)
}

// ---------------------------------------------------------------------------------------------
// Live readouts: level in dBFS and an estimated tempo
// ---------------------------------------------------------------------------------------------

/** What the HUD reads out, refreshed a few times a second (not every frame). */
@Stable
class AudioReadout {
    /** Smoothed level in dBFS (the meter's range is −48…0), or null when silent / paused. */
    var dbfs by mutableStateOf<Int?>(null)
        internal set

    /** Tempo estimated from the gaps between detected beats, or null until it has enough beats. */
    var bpm by mutableStateOf<Int?>(null)
        internal set
}

/**
 * Tracks beats from the measured loudness (a beat is the level jumping above its recent average)
 * and turns the median gap between beats into a tempo, folded into 70–180 BPM.
 */
@Composable
fun rememberAudioReadout(pulse: ArtworkPulse, playing: Boolean, trackKey: Any?): AudioReadout {
    val readout = remember(trackKey) { AudioReadout() }
    LaunchedEffect(readout, playing) {
        if (!playing) {
            readout.dbfs = null
            return@LaunchedEffect
        }
        val gaps = FloatArray(16)
        var gapCount = 0
        var lastBeat = -1f
        var armed = true
        var clock = 0f
        var last = withFrameNanos { it }
        var publish = 0f
        while (true) {
            withFrameNanos { now ->
                val dt = (now - last) / 1_000_000_000f
                last = now
                clock += dt
                val h = pulse.history
                val level = pulse.level
                var onset = 0f
                if (h.size >= 4) {
                    val n = min(12, h.size - 1)
                    var sum = 0f
                    for (k in 1..n) sum += h[h.lastIndex - k]
                    onset = ((level - sum / n) * 3f).coerceIn(0f, 1f)
                }
                if (armed && onset > 0.3f && (lastBeat < 0f || clock - lastBeat > 0.28f)) {
                    if (lastBeat >= 0f) {
                        val gap = clock - lastBeat
                        if (gap in 0.28f..1.6f) {
                            gaps[gapCount % gaps.size] = gap
                            gapCount++
                        }
                    }
                    lastBeat = clock
                    armed = false
                }
                if (onset < 0.12f) armed = true
                publish += dt
                if (publish >= 0.25f) {
                    publish = 0f
                    readout.dbfs = if (pulse.activity < 0.05f || level <= 0.001f) null else (level * 48f - 48f).toInt()
                    if (gapCount >= 6) {
                        val used = min(gapCount, gaps.size)
                        val sorted = gaps.copyOf(used).sorted()
                        var bpm = 60f / sorted[used / 2]
                        while (bpm < 70f) bpm *= 2f
                        while (bpm > 180f) bpm /= 2f
                        readout.bpm = bpm.toInt()
                    }
                }
            }
        }
    }
    return readout
}

// ---------------------------------------------------------------------------------------------
// Rolling tape counter
// ---------------------------------------------------------------------------------------------

/** Text whose characters roll vertically when they change, like a tape-deck counter. */
@Composable
fun RollingText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    Row(modifier) {
        text.forEachIndexed { i, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    (slideInVertically(tween(260)) { -it } + fadeIn(tween(260))) togetherWith
                        (slideOutVertically(tween(260)) { it } + fadeOut(tween(200)))
                },
                label = "roll$i",
            ) { c -> Text(c.toString(), style = style, color = color) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Analog VU meter
// ---------------------------------------------------------------------------------------------

/**
 * A needle VU meter on a cream face. [value] is read in the draw phase every frame (0..1); the
 * needle swings over a −20…+3 style scale with the last third in red.
 */
@Composable
fun VuMeter(label: String, value: () -> Float, modifier: Modifier, face: Color, ink: Color, red: Color) {
    // Plain storage (not state), so the needle only redraws when the audio values change.
    val needle = remember { FloatArray(1) }
    Canvas(modifier) {
        // Simple needle ballistics: fast attack, slower fall, like a real meter.
        val target = value().coerceIn(0f, 1f)
        val cur = needle[0]
        needle[0] = if (target > cur) cur + (target - cur) * 0.5f else cur + (target - cur) * 0.12f
        drawVu(label, needle[0], face, ink, red)
    }
}

private fun DrawScope.drawVu(label: String, v: Float, face: Color, ink: Color, red: Color) {
    val corner = androidx.compose.ui.geometry.CornerRadius(10f * density)
    drawRoundRect(face, cornerRadius = corner)
    drawRoundRect(ink, cornerRadius = corner, alpha = 0.35f, style = Stroke(width = 1.5f * density))
    // Pivot below the face so the scale is a wide, shallow arc with room for the labels.
    val r = min(size.width * 0.6f, size.height * 1.15f)
    val pivot = Offset(size.width / 2f, size.height * 0.16f + r)
    val start = -PI.toFloat() * 0.78f
    val end = -PI.toFloat() * 0.22f
    // Scale ticks: 15 marks, the last third red.
    for (i in 0..14) {
        val f = i / 14f
        val a = start + (end - start) * f
        val c = if (f > 0.68f) red else ink
        val len = if (i % 2 == 0) 0.16f else 0.09f
        drawLine(c, Offset(pivot.x + cos(a) * r, pivot.y + sin(a) * r), Offset(pivot.x + cos(a) * r * (1f - len), pivot.y + sin(a) * r * (1f - len)), strokeWidth = 1.4f * density)
    }
    drawArc(ink, Math.toDegrees(start.toDouble()).toFloat(), Math.toDegrees((end - start) * 0.68).toFloat(), false, Offset(pivot.x - r, pivot.y - r), androidx.compose.ui.geometry.Size(r * 2, r * 2), alpha = 0.6f, style = Stroke(width = 1f * density))
    drawArc(red, Math.toDegrees((start + (end - start) * 0.68f).toDouble()).toFloat(), Math.toDegrees((end - start) * 0.32).toFloat(), false, Offset(pivot.x - r, pivot.y - r), androidx.compose.ui.geometry.Size(r * 2, r * 2), style = Stroke(width = 2.5f * density))
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            textSize = 9f * density
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.15f
        }
        // Label bottom-left, "VU" bottom-right: clear of the needle's sweep.
        val base = size.height - 7f * density
        canvas.nativeCanvas.drawText(label, 9f * density, base, paint)
        paint.color = red.toArgb()
        paint.textAlign = Paint.Align.RIGHT
        canvas.nativeCanvas.drawText("VU", size.width - 9f * density, base, paint)
    }
    val a = start + (end - start) * v
    drawLine(Color(0xFF1A120A), pivot, Offset(pivot.x + cos(a) * r * 1.02f, pivot.y + sin(a) * r * 1.02f), strokeWidth = 1.8f * density, cap = StrokeCap.Round)
}

// ---------------------------------------------------------------------------------------------
// Text printed round a circle (record labels)
// ---------------------------------------------------------------------------------------------

/** Draws [text] clockwise around a circle of [radius], starting at the top, like a record label. */
fun DrawScope.drawCircularText(text: String, radius: Float, color: Color, sizePx: Float, typeface: Typeface?) {
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            textSize = sizePx
            this.typeface = typeface ?: Typeface.SERIF
            letterSpacing = 0.12f
        }
        val path = android.graphics.Path().apply {
            addCircle(center.x, center.y, radius, android.graphics.Path.Direction.CW)
        }
        val circumference = (2 * PI * radius).toFloat()
        // Long titles are cut to fit most of the way round, ending with an ellipsis.
        val room = circumference * 0.9f
        val fitted = if (paint.measureText(text) <= room) text else {
            val n = paint.breakText(text, true, room - paint.measureText("…"), null)
            text.take(n).trimEnd() + "…"
        }
        val textWidth = paint.measureText(fitted)
        // Centre the text on 12 o'clock (path starts at 3 o'clock).
        val offset = circumference * 0.75f - textWidth / 2f
        canvas.nativeCanvas.drawTextOnPath(fitted, path, offset, 0f, paint)
    }
}
