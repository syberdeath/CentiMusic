package com.centimusic.player.ui.themes

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.player.playback.AudioLevelMeter
import com.centimusic.player.ui.player.NowPlayingArtwork
import com.centimusic.player.ui.player.NowPlayingModel
import com.centimusic.player.ui.pulse.PulseHalo
import com.centimusic.player.ui.pulse.rememberIsVisible
import com.centimusic.player.ui.pulse.rememberMotionEnabled
import com.centimusic.player.ui.theme.NmTheme
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// Stereo VU meters, driven by the real left/right RMS levels with standard VU ballistics
// ---------------------------------------------------------------------------------------------

/** The VU scale: needle position is proportional to signal voltage, as on a real meter. */
object VuScale {
    /** Calibration: a steady RMS level of −12 dBFS reads 0 VU (suits modern mastered music). */
    const val REF_DBFS = -12f
    const val MIN_VU = -20f
    const val MAX_VU = 3f
    private val full = 10f.pow(MAX_VU / 20f)

    /** 0..1 across the scale for a reading in VU (−20 ≈ 0.07, 0 VU ≈ 0.71, +3 = 1). */
    fun position(vu: Float): Float = 10f.pow(vu / 20f) / full

    /** Needle target for an RMS level in dBFS; slightly past +3 pins against the stop. */
    fun fromDbfs(dbfs: Float): Float =
        if (dbfs <= AudioLevelMeter.SILENT_DB) 0f else position(dbfs - REF_DBFS).coerceIn(0f, 1.06f)
}

/** Needle positions (0..1 on the scale) and peak lamps of a stereo pair of VU meters. */
@Stable
class StereoVu {
    var left by mutableFloatStateOf(0f)
        internal set
    var right by mutableFloatStateOf(0f)
        internal set
    /** Peak lamp brightness, 0..1: lights when a channel goes past +3 VU, then fades. */
    var peakLeft by mutableFloatStateOf(0f)
        internal set
    var peakRight by mutableFloatStateOf(0f)
        internal set
    internal val velocity = FloatArray(2)
}

// VU ballistics (IEC 60268-17): a step reaches 99% in 300 ms with ~1-1.5% overshoot. A second-order
// needle with damping ζ ≈ 0.8 and ω ≈ 19 rad/s behaves that way.
private const val VU_OMEGA = 19f
private const val VU_ZETA = 0.8f

/**
 * Reads the left/right levels of the audio actually being heard and moves two needles with real
 * VU ballistics. Runs only while playing and on screen; after a pause the needles fall to rest.
 */
@Composable
fun rememberStereoVu(playing: Boolean): StereoVu {
    val vu = remember { StereoVu() }
    val visible = rememberIsVisible()
    val motion = rememberMotionEnabled()
    val live = playing && visible
    DisposableEffect(live) {
        if (live) AudioLevelMeter.acquire()
        onDispose { if (live) AudioLevelMeter.release() }
    }
    LaunchedEffect(live, motion) {
        val db = FloatArray(2)
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val frameDt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
            last = now
            val got = live && AudioLevelMeter.snapshotStereo(db)
            val tl = if (got) VuScale.fromDbfs(db[0]) else 0f
            val tr = if (got) VuScale.fromDbfs(db[1]) else 0f
            if (!motion) {
                vu.left = tl
                vu.right = tr
            } else {
                var l = vu.left
                var r = vu.right
                var dt = frameDt
                while (dt > 0f) {
                    val h = min(0.004f, dt)
                    dt -= h
                    vu.velocity[0] += (VU_OMEGA * VU_OMEGA * (tl - l) - 2f * VU_ZETA * VU_OMEGA * vu.velocity[0]) * h
                    vu.velocity[1] += (VU_OMEGA * VU_OMEGA * (tr - r) - 2f * VU_ZETA * VU_OMEGA * vu.velocity[1]) * h
                    l += vu.velocity[0] * h
                    r += vu.velocity[1] * h
                    // Mechanical stops at both ends of the scale.
                    if (l < 0f) { l = 0f; vu.velocity[0] = 0f }
                    if (r < 0f) { r = 0f; vu.velocity[1] = 0f }
                    if (l > 1.08f) { l = 1.08f; vu.velocity[0] = 0f }
                    if (r > 1.08f) { r = 1.08f; vu.velocity[1] = 0f }
                }
                vu.left = l
                vu.right = r
            }
            vu.peakLeft = if (got && db[0] - VuScale.REF_DBFS > VuScale.MAX_VU) 1f else max(0f, vu.peakLeft - frameDt * 2.5f)
            vu.peakRight = if (got && db[1] - VuScale.REF_DBFS > VuScale.MAX_VU) 1f else max(0f, vu.peakRight - frameDt * 2.5f)
            val atRest = vu.left < 0.002f && vu.right < 0.002f && vu.peakLeft == 0f && vu.peakRight == 0f &&
                kotlin.math.abs(vu.velocity[0]) < 0.01f && kotlin.math.abs(vu.velocity[1]) < 0.01f
            if (!live && atRest) break
        }
    }
    return vu
}

/**
 * A vintage VU meter: warm backlit cream face, −20…+3 scale with the red zone, percentage scale,
 * a black needle over the "VU" legend, a pivot dome, a peak lamp and a glass reflection.
 */
@Composable
fun VintageVuMeter(
    channel: String,
    needle: () -> Float,
    peak: () -> Float,
    backlight: () -> Float,
    modifier: Modifier,
    typeface: Typeface?,
) {
    Canvas(modifier) { drawVintageVu(channel, needle(), peak(), backlight(), typeface) }
}

private val VuInk = Color(0xFF231810)
private val VuRed = Color(0xFFC8261E)
private val VuMarks = floatArrayOf(-20f, -10f, -7f, -5f, -3f, -2f, -1f, 0f, 1f, 2f, 3f)
private val VuLabels = arrayOf("20", "10", "7", "5", "3", "2", "1", "0", "1", "2", "3")

private fun DrawScope.drawVintageVu(channel: String, v: Float, peak: Float, glow: Float, typeface: Typeface?) {
    val w = size.width
    val h = size.height
    // Face: cream card, lit warmly from below when the amp is on.
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF7E9C6), Color(0xFFE8D19C))))
    drawRect(Brush.radialGradient(listOf(Color(0xFFFFB347).copy(alpha = 0.42f * glow), Color.Transparent), center = Offset(w / 2f, h), radius = w * 0.75f))

    val r = min(w * 0.62f, h * 1.05f)
    val pivot = Offset(w / 2f, h * 0.30f + r)
    val sweep = 47f // degrees either side of vertical
    fun angle(p: Float): Float = (-90f - sweep + 2f * sweep * p) * (PI.toFloat() / 180f)
    fun at(p: Float, radius: Float) = Offset(pivot.x + cos(angle(p)) * radius, pivot.y + sin(angle(p)) * radius)
    val startDeg = -90f - sweep
    val zero = VuScale.position(0f)
    val lo = VuScale.position(VuScale.MIN_VU)

    // Main scale arc, then the thicker red band from 0 VU to +3.
    drawArc(VuInk, startDeg + 2f * sweep * lo, 2f * sweep * (zero - lo), false, Offset(pivot.x - r, pivot.y - r), Size(r * 2, r * 2), style = Stroke(width = 1.1f * density))
    val rb = r + 2.2f * density
    drawArc(VuRed, startDeg + 2f * sweep * zero, 2f * sweep * (1f - zero), false, Offset(pivot.x - rb, pivot.y - rb), Size(rb * 2, rb * 2), style = Stroke(width = 4.4f * density))
    // Percentage scale just inside.
    val rp = r - 9f * density
    drawArc(VuInk, startDeg + 2f * sweep * 0f, 2f * sweep * zero, false, Offset(pivot.x - rp, pivot.y - rp), Size(rp * 2, rp * 2), alpha = 0.55f, style = Stroke(width = 0.8f * density))
    for (pct in 0..10) {
        val p = zero * pct / 10f
        drawLine(VuInk, at(p, rp), at(p, rp - (if (pct % 5 == 0) 4f else 2.4f) * density), strokeWidth = 0.8f * density, alpha = 0.55f)
    }

    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            this.typeface = typeface ?: Typeface.SERIF
        }
        // Major ticks and numbers.
        paint.textSize = 8.5f * density
        VuMarks.forEachIndexed { i, vu ->
            val p = VuScale.position(vu)
            val red = vu > 0f
            drawLine(if (red) VuRed else VuInk, at(p, r), at(p, r + 6f * density), strokeWidth = 1.3f * density)
            val t = at(p, r + 12.5f * density)
            paint.color = (if (red) VuRed else VuInk).toArgb()
            canvas.nativeCanvas.drawText(VuLabels[i], t.x, t.y + 3f * density, paint)
        }
        // Minor ticks between −20 and −10, and halfway marks near the top.
        for (vu in floatArrayOf(-15f, -4f, -0.5f, 0.5f, 1.5f, 2.5f)) {
            val p = VuScale.position(vu)
            drawLine(if (vu > 0f) VuRed else VuInk, at(p, r), at(p, r + 3.5f * density), strokeWidth = 1f * density)
        }
        // − and + at the ends, percentage labels, the VU legend and the channel.
        paint.textSize = 10f * density
        paint.color = VuInk.toArgb()
        val minus = at(lo, r + 12f * density)
        canvas.nativeCanvas.drawText("−", minus.x - 9f * density, minus.y + 9f * density, paint)
        paint.color = VuRed.toArgb()
        val plus = at(1f, r + 12f * density)
        canvas.nativeCanvas.drawText("+", plus.x + 9f * density, plus.y + 9f * density, paint)
        paint.textSize = 6f * density
        paint.color = VuInk.copy(alpha = 0.6f).toArgb()
        val p50 = at(zero * 0.5f, rp - 9f * density)
        canvas.nativeCanvas.drawText("50", p50.x, p50.y + 2f * density, paint)
        val p100 = at(zero, rp - 9f * density)
        canvas.nativeCanvas.drawText("100", p100.x, p100.y + 2f * density, paint)
        paint.textSize = 15f * density
        paint.color = VuInk.toArgb()
        canvas.nativeCanvas.drawText("VU", w / 2f, h * 0.74f, paint)
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 9f * density
        canvas.nativeCanvas.drawText(channel, 7f * density, h - 6f * density, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 6.5f * density
        paint.color = VuRed.copy(alpha = 0.8f).toArgb()
        canvas.nativeCanvas.drawText("PEAK", w - 16f * density, h - 6.5f * density, paint)
    }
    // Peak lamp.
    val lamp = Offset(w - 10f * density, h - 9f * density)
    drawCircle(Color(0xFF5A1410), radius = 3.2f * density, center = lamp)
    if (peak > 0f) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFF4A3A).copy(alpha = peak), Color.Transparent), center = lamp, radius = 9f * density), radius = 9f * density, center = lamp)
        drawCircle(Color(0xFFFF5A48), radius = 3.2f * density, center = lamp, alpha = peak)
    }

    // Needle with a faint shadow on the face; the pivot sits under a dark dome.
    val tip = at(v.coerceIn(0f, 1.08f), r + 3f * density)
    drawLine(Color.Black.copy(alpha = 0.18f), pivot + Offset(2.5f * density, 2f * density), tip + Offset(2.5f * density, 2f * density), strokeWidth = 1.6f * density)
    drawLine(Color(0xFF120B06), pivot, tip, strokeWidth = 1.5f * density, cap = StrokeCap.Round)
    val domeR = pivot.y - h * 0.84f
    drawCircle(Brush.verticalGradient(listOf(Color(0xFF3A2A1C), Color(0xFF120B06)), startY = h * 0.84f, endY = h), radius = domeR, center = pivot)
    // Glass: a diagonal reflection and darker edges.
    drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f), Color.Transparent), start = Offset(0f, 0f), end = Offset(w * 0.55f, h)))
    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent), endY = h * 0.18f))
}

// ---------------------------------------------------------------------------------------------
// Turntable: walnut plinth, platter with strobe dots, record with the cover as its label, and a
// tonearm that tracks the song's progress across the grooves
// ---------------------------------------------------------------------------------------------

@Composable
internal fun Turntable(model: NowPlayingModel, art: ArtColors, modifier: Modifier) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    val playing = model.playback.isPlaying
    // The arm lowers onto the record when playing and swings back to its rest when paused.
    val armOn by animateFloatAsState(if (playing) 1f else 0f, tween(1100, easing = FastOutSlowInEasing), label = "tonearm")
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF4A2D18), Color(0xFF2E1B0D), Color(0xFF1E1108))))
            .woodGrain(7, lines = 22)
            .drawBehind {
                // Cover-coloured light falling on the wood, and a lacquer sheen.
                drawRect(Brush.radialGradient(listOf(art.vibrant.copy(alpha = 0.22f), Color.Transparent), center = Offset(size.width * 0.4f, size.height * 0.5f), radius = size.maxDimension * 0.6f))
                drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent), start = Offset.Zero, end = Offset(size.width * 0.5f, size.height * 0.5f)))
            }
            .border(1.5.dp, Brush.linearGradient(listOf(ReggaeTheme.Gold.copy(alpha = 0.8f), ReggaeTheme.Orange.copy(alpha = 0.35f), ReggaeTheme.Gold.copy(alpha = 0.6f))), shape),
    ) {
        val halo = minOf(maxHeight - 30.dp, maxWidth * 0.86f).coerceAtLeast(80.dp)
        val disc = halo * REGGAE_DECK_DISC
        val haloLeft = (maxWidth * 0.43f - halo / 2f).coerceAtLeast(0.dp)
        val haloTop = (maxHeight - 22.dp - halo) / 2f
        // Pulse around the record.
        Box(Modifier.offset(haloLeft, haloTop).size(halo), contentAlignment = Alignment.Center) {
            PulseHalo(
                pulse = model.pulse,
                artworkFraction = REGGAE_DECK_DISC * 1.06f,
                timeSec = { model.motion.phase },
                modifier = Modifier.fillMaxSize(),
                dotColor = colors.textPrimary,
                accent = ReggaeTheme.Gold,
                restColor = colors.textPrimary,
                accent2 = ReggaeTheme.Green,
            )
            // Platter, strobe dots and the record.
            Canvas(Modifier.size(disc * 1.06f)) {
                val pr = size.minDimension / 2f
                val r = pr / 1.06f
                val spin = if (model.motion.enabled) (model.motion.phase * RPM_DEG) % 360f else 0f
                drawCircle(Color.Black.copy(alpha = 0.45f), radius = pr, center = center + Offset(3f * density, 6f * density))
                drawCircle(Brush.sweepGradient(listOf(Color(0xFF9C978F), Color(0xFF55514B), Color(0xFFC9C3B8), Color(0xFF4A4741), Color(0xFF9C978F))), radius = pr)
                rotate(spin) {
                    val dots = 72
                    for (i in 0 until dots) {
                        val a = (i * 2.0 * PI / dots).toFloat()
                        drawCircle(Color(0xFF1A1510), radius = 1.1f * density, center = Offset(center.x + cos(a) * pr * 0.965f, center.y + sin(a) * pr * 0.965f))
                    }
                }
                drawCircle(Color(0xFF070504), radius = r)
                var g = r * 0.47f
                var k = 0
                while (g < r * 0.97f) {
                    val lv = model.pulse.history.let { h -> if (h.isEmpty()) 0f else h[(h.size - 1 - k * 2).coerceAtLeast(0)] }
                    drawCircle(colors.textPrimary, radius = g, alpha = 0.045f + 0.11f * lv * model.pulse.activity, style = Stroke(width = 0.7f * density))
                    g += 3f * density
                    k++
                }
                // Light catching the vinyl stays still while the record turns.
                drawArc(colors.textPrimary, -40f, 30f, false, Offset(center.x - r * 0.75f, center.y - r * 0.75f), Size(r * 1.5f, r * 1.5f), alpha = 0.10f, style = Stroke(width = r * 0.4f))
                drawArc(colors.textPrimary, 140f, 30f, false, Offset(center.x - r * 0.75f, center.y - r * 0.75f), Size(r * 1.5f, r * 1.5f), alpha = 0.05f, style = Stroke(width = r * 0.4f))
                drawCircle(ReggaeTheme.Gold, radius = r * 0.445f, alpha = 0.85f, style = Stroke(width = 1.6f * density))
            }
            // The cover is the label.
            Box(Modifier.size(disc * 0.42f).clip(CircleShape)) {
                NowPlayingArtwork(model, disc * 0.42f, Modifier.fillMaxSize(), rotate = true, degreesPerSecond = RPM_DEG, breathe = false)
            }
            Canvas(Modifier.size(disc * 0.42f)) {
                drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), radius = size.minDimension / 2f))
                drawCircle(Brush.sweepGradient(listOf(Color(0xFFE8E2D6), Color(0xFF7D776E), Color(0xFFE8E2D6))), radius = 3.6f * density)
            }
        }
        // Tonearm over everything.
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset((haloLeft + halo / 2f).toPx(), (haloTop + halo / 2f).toPx())
            val recordR = (disc / 2f).toPx()
            drawTonearm(c, recordR, model.progress, armOn)
        }
        // Speed, power lamp and maker's plate along the bottom edge.
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier.size(7.dp).clip(CircleShape)
                    .background(if (playing) ReggaeTheme.Green else Color(0xFF1C3A22))
                    .border(0.5.dp, Color.Black.copy(alpha = 0.5f), CircleShape),
            )
            Text("33⅓", style = type.dotCaption.copy(fontSize = 9.sp), color = if (playing) ReggaeTheme.Gold else colors.textTertiary)
        }
        Text(
            "ROOTS HI-FI",
            style = type.dotCaption.copy(fontSize = 9.sp),
            color = ReggaeTheme.Gold.copy(alpha = 0.75f),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 9.dp),
        )
    }
}

/** Tonearm geometry: the stylus moves from the lead-in groove to the run-out as the song plays. */
private fun DrawScope.drawTonearm(center: Offset, recordR: Float, progress: Float, on: Float) {
    val pivot = Offset(size.width - 38f * density, 40f * density)
    val len = hypot(center.x - pivot.x, center.y - pivot.y)
    val toCentre = atan2(center.y - pivot.y, center.x - pivot.x)
    // Swing of the arm so the stylus is `rr` from the record centre (chord of the arm's arc).
    fun swing(rr: Float) = 2f * asin((rr / (2f * len)).coerceIn(0f, 0.99f))
    val groove = recordR * (0.93f - 0.45f * progress.coerceIn(0f, 1f))
    val playAngle = toCentre - swing(groove)
    val restAngle = min((PI / 2).toFloat(), toCentre - swing(recordR * 0.93f) - 0.26f)
    val a = restAngle + (playAngle - restAngle) * on
    val deg = a * 180f / PI.toFloat()

    // Arm rest post.
    val rest = Offset(pivot.x + cos(restAngle) * len * 0.8f, pivot.y + sin(restAngle) * len * 0.8f)
    drawCircle(Color(0xFF120B06), radius = 5f * density, center = rest)
    drawCircle(ReggaeTheme.Gold, radius = 5f * density, center = rest, alpha = 0.7f, style = Stroke(width = 1f * density))

    // Shadow first (the arm floats a little above the record), then the arm itself.
    translate(4f * density, 7f * density) {
        rotate(deg, pivot) { drawArm(pivot, len, shadow = true) }
    }
    rotate(deg, pivot) { drawArm(pivot, len, shadow = false) }

    // Pivot base: brushed metal with knurled rim and a brass cap.
    drawCircle(Color.Black.copy(alpha = 0.4f), radius = 19f * density, center = pivot + Offset(2f * density, 4f * density))
    drawCircle(Brush.sweepGradient(listOf(Color(0xFFD6D0C4), Color(0xFF6E6A62), Color(0xFFE6E0D4), Color(0xFF5E5A53), Color(0xFFD6D0C4)), center = pivot), radius = 18f * density, center = pivot)
    for (i in 0 until 48) {
        val t = (i * 2.0 * PI / 48).toFloat()
        drawLine(Color.Black.copy(alpha = 0.25f), Offset(pivot.x + cos(t) * 15f * density, pivot.y + sin(t) * 15f * density), Offset(pivot.x + cos(t) * 18f * density, pivot.y + sin(t) * 18f * density), strokeWidth = 0.8f * density)
    }
    drawCircle(Brush.radialGradient(listOf(ReggaeTheme.Gold, Color(0xFF8A6A10)), center = pivot - Offset(2f * density, 2f * density), radius = 8f * density), radius = 7f * density, center = pivot)
}

private fun DrawScope.drawArm(pivot: Offset, len: Float, shadow: Boolean) {
    val metal = if (shadow) Color.Black.copy(alpha = 0.35f) else Color(0xFFC9C3B8)
    // Counterweight behind the pivot.
    drawRoundRect(
        if (shadow) SolidBrush(metal) else Brush.verticalGradient(listOf(Color(0xFFE2DCD0), Color(0xFF5E5A53)), startY = pivot.y - 9f * density, endY = pivot.y + 9f * density),
        topLeft = Offset(pivot.x - 46f * density, pivot.y - 9f * density),
        size = Size(24f * density, 18f * density),
        cornerRadius = CornerRadius(4f * density),
    )
    // Tube.
    drawLine(metal, Offset(pivot.x - 24f * density, pivot.y), Offset(pivot.x + len * 0.86f, pivot.y), strokeWidth = 3.6f * density, cap = StrokeCap.Round)
    if (!shadow) drawLine(Color.White.copy(alpha = 0.6f), Offset(pivot.x - 20f * density, pivot.y - 1f * density), Offset(pivot.x + len * 0.86f, pivot.y - 1f * density), strokeWidth = 1f * density)
    // Headshell, angled like a real offset arm, with the finger lift.
    val stylus = Offset(pivot.x + len, pivot.y)
    rotate(-20f, stylus) {
        drawRoundRect(
            if (shadow) metal else Color(0xFF2A2520),
            topLeft = Offset(stylus.x - len * 0.16f, stylus.y - 5.5f * density),
            size = Size(len * 0.18f, 11f * density),
            cornerRadius = CornerRadius(2.5f * density),
        )
        if (!shadow) {
            drawLine(ReggaeTheme.Gold, Offset(stylus.x - len * 0.13f, stylus.y - 5.5f * density), Offset(stylus.x - len * 0.07f, stylus.y - 13f * density), strokeWidth = 1.6f * density, cap = StrokeCap.Round)
            drawCircle(ReggaeTheme.Red, radius = 1.8f * density, center = Offset(stylus.x - len * 0.03f, stylus.y))
        }
    }
    drawLine(metal, Offset(pivot.x + len * 0.86f, pivot.y), Offset(stylus.x - len * 0.15f, stylus.y + len * 0.02f), strokeWidth = 3.2f * density, cap = StrokeCap.Round)
}

@Suppress("FunctionName")
private fun SolidBrush(c: Color): Brush = androidx.compose.ui.graphics.SolidColor(c)

/** Fine horizontal brushing, for the amplifier faceplate. */
internal fun Modifier.brushedMetal(): Modifier = this.drawBehind {
    val rnd = java.util.Random(11)
    var y = 0f
    while (y < size.height) {
        drawLine(if (rnd.nextBoolean()) Color.White.copy(alpha = 0.025f) else Color.Black.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += 1.5f * density + rnd.nextFloat() * 1.5f * density
    }
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.Transparent, Color.Black.copy(alpha = 0.2f))))
}

/** Record turning speed on screen, in degrees per second of [ArtworkMotion] phase. */
private const val RPM_DEG = 40f
private const val REGGAE_DECK_DISC = 0.66f
