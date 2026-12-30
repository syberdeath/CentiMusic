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
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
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

/**
 * Clickable that springs down to 92% while pressed. Android's [ripple] fills the whole box, which
 * shows as a square behind round buttons and pills, so only ask for it after clipping to a shape.
 */
fun Modifier.springClick(enabled: Boolean = true, role: Role = Role.Button, ripple: Boolean = false, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "press")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = if (ripple) LocalIndication.current else null, enabled = enabled, role = role, onClick = onClick)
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
    // A still picture (preview, screenshot test) has no audio to measure and would never settle.
    val still = androidx.compose.ui.platform.LocalInspectionMode.current
    LaunchedEffect(readout, playing) {
        if (still) return@LaunchedEffect
        if (!playing) {
            readout.dbfs = null
            return@LaunchedEffect
        }
        val gaps = FloatArray(16)
        var gapCount = 0
        var lastBeat = -1f
        var armed = true
        var clock = 0f
        // An endless per-frame loop: marked as an infinite animation so idle checks (tests,
        // accessibility tooling) don't wait on it forever. Runs exactly the same on the phone.
        var last = withInfiniteAnimationFrameNanos { it }
        var publish = 0f
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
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
