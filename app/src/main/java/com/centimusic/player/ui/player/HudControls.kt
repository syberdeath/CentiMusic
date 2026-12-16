package com.centimusic.player.ui.player

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import kotlin.math.roundToInt

/**
 * Thin neon seek bar: grey track, red glowing fill and a glowing thumb that grows while dragged.
 * Tap or drag to seek; [onScrub] reports the fraction while dragging (null when released).
 */
@Composable
fun NeonSeekBar(
    positionMs: Long,
    durationMs: Long,
    playing: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onScrub: (Float?) -> Unit = {},
) {
    val colors = NmTheme.colors
    val duration by rememberUpdatedState(durationMs)
    val seek by rememberUpdatedState(onSeek)
    val scrub by rememberUpdatedState(onScrub)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val actual = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    // Ticks arrive every 250 ms; glide between them while playing so the fill moves continuously.
    val smooth by animateFloatAsState(
        targetValue = actual,
        animationSpec = if (playing) tween(260, easing = LinearEasing) else tween(0),
        label = "seekFill",
    )
    val shown = dragFraction ?: smooth
    val thumb by animateFloatAsState(if (dragFraction != null) 1f else 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "thumb")
    Canvas(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .semantics {
                contentDescription = "Seek"
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                setProgress { v -> seek((v.coerceIn(0f, 1f) * duration).toLong()); true }
            }
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    if (duration > 0) seek(((o.x / size.width).coerceIn(0f, 1f) * duration).toLong())
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragFraction = (o.x / size.width).coerceIn(0f, 1f); scrub(dragFraction) },
                    onDragEnd = {
                        dragFraction?.let { if (duration > 0) seek((it * duration).toLong()) }
                        dragFraction = null
                        scrub(null)
                    },
                    onDragCancel = { dragFraction = null; scrub(null) },
                ) { change, dx ->
                    change.consume()
                    dragFraction = ((dragFraction ?: 0f) + dx / size.width).coerceIn(0f, 1f)
                    scrub(dragFraction)
                },
            },
    ) {
        val y = size.height / 2f
        val px = density
        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f * px, cap = StrokeCap.Round)
        val x = size.width * shown
        if (x > 0f) {
            val fill = Brush.horizontalGradient(listOf(colors.accent.copy(alpha = 0.35f), colors.accent), startX = 0f, endX = x.coerceAtLeast(1f))
            drawLine(colors.accent, Offset(0f, y), Offset(x, y), strokeWidth = 8f * px, cap = StrokeCap.Round, alpha = 0.12f)
            drawLine(fill, Offset(0f, y), Offset(x, y), strokeWidth = 2.6f * px, cap = StrokeCap.Round)
        }
        // Thumb: soft halo, red ring and a white core.
        drawCircle(colors.accent, radius = (9f + 5f * thumb) * px, center = Offset(x, y), alpha = 0.18f)
        drawCircle(colors.accent, radius = (5f + 2f * thumb) * px, center = Offset(x, y))
        drawCircle(Color.White, radius = (2f + 1f * thumb) * px, center = Offset(x, y))
    }
}

/**
 * Mirrored waveform of the recently heard audio (newest on the right), with a scan line. Reads
 * the pulse only in the draw phase, so it animates without recomposing.
 */
@Composable
fun WaveformStrip(pulse: ArtworkPulse, modifier: Modifier = Modifier, bars: Int = 56) {
    val colors = NmTheme.colors
    Canvas(modifier.fillMaxWidth().height(34.dp)) {
        val history = pulse.history
        val bands = pulse.bands
        val a = pulse.activity
        val mid = size.height / 2f
        val step = size.width / bars
        val w = step * 0.42f
        for (i in 0 until bars) {
            val h = if (history.isEmpty()) 0f else history[(i * history.size / bars).coerceIn(0, history.lastIndex)]
            // Newest bars also carry a little texture from the bands so the edge feels alive.
            val tex = if (bands.isEmpty()) 0f else bands[i % bands.size] * 0.25f * (i.toFloat() / bars)
            val v = ((h + tex) * a).coerceIn(0f, 1f)
            val half = (1.5f * density + v * (mid - 2f * density))
            val x = step * i + step / 2f
            val recent = i > bars * 0.8f
            drawLine(
                if (recent) colors.accent else colors.textPrimary,
                Offset(x, mid - half),
                Offset(x, mid + half),
                strokeWidth = w,
                cap = StrokeCap.Round,
                alpha = (if (recent) 0.55f + 0.45f * v else 0.18f + 0.5f * v).coerceIn(0f, 1f),
            )
        }
        drawLine(colors.accent, Offset(size.width - step / 2f, 0f), Offset(size.width - step / 2f, size.height), strokeWidth = 1f * density, alpha = 0.6f * a)
    }
}

/** Media volume (STREAM_MUSIC) with a neon slider; follows hardware volume keys too. */
@Composable
fun VolumeControl(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember(audio) { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    DisposableEffect(audio) {
        // Volume changes are written to Settings.System, so this also sees the hardware keys.
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    fun set(fraction: Float) {
        val v = (fraction.coerceIn(0f, 1f) * max).roundToInt()
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0) }
        volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
    }
    val fraction = dragFraction ?: (volume.toFloat() / max)
    val shown by animateFloatAsState(fraction, if (dragFraction != null) tween(0) else tween(180), label = "volume")
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (volume == 0) NmIcons.VolumeOff else NmIcons.Volume,
            contentDescription = if (volume == 0) "Unmute" else "Mute",
            tint = colors.textSecondary,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { set(if (volume == 0) 0.4f else 0f) }
                .padding(6.dp),
        )
        Spacer(Modifier.width(8.dp))
        Canvas(
            Modifier
                .weight(1f)
                .height(28.dp)
                .semantics {
                    contentDescription = "Volume"
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f, steps = max - 1)
                    setProgress { v -> set(v); true }
                }
                .pointerInput(Unit) { detectTapGestures { o -> set(o.x / size.width) } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> dragFraction = (o.x / size.width).coerceIn(0f, 1f); set(dragFraction!!) },
                        onDragEnd = { dragFraction = null },
                        onDragCancel = { dragFraction = null },
                    ) { change, dx ->
                        change.consume()
                        val f = ((dragFraction ?: 0f) + dx / size.width).coerceIn(0f, 1f)
                        dragFraction = f
                        set(f)
                    }
                },
        ) {
            val y = size.height / 2f
            val px = density
            // Segmented track, Nothing style: short dashes that light up to the current volume.
            val segments = 24
            val gap = 3f * px
            val segW = (size.width - gap * (segments - 1)) / segments
            for (i in 0 until segments) {
                val x0 = i * (segW + gap)
                val on = ((shown * segments) - i).coerceIn(0f, 1f)
                drawLine(colors.divider, Offset(x0, y), Offset(x0 + segW, y), strokeWidth = 3f * px, cap = StrokeCap.Round)
                if (on > 0f) drawLine(colors.accent, Offset(x0, y), Offset(x0 + segW * on, y), strokeWidth = 3f * px, cap = StrokeCap.Round)
            }
            drawCircle(colors.accent, radius = 8f * px, center = Offset(size.width * shown, y), alpha = 0.16f)
            drawCircle(Color.White, radius = 3f * px, center = Offset(size.width * shown, y))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "${(fraction * 100).roundToInt()}",
            style = NmTheme.type.dotCaption,
            color = colors.textSecondary,
            modifier = Modifier.width(28.dp),
        )
    }
}

/** Minimal circular control: thin outline, subtle glow when [active], press-to-shrink. */
@Composable
fun HudButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
) {
    val colors = NmTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "press")
    val tint = when {
        !enabled -> colors.textTertiary.copy(alpha = 0.5f)
        active -> colors.accent
        else -> colors.textPrimary
    }
    Box(
        modifier
            .size(size)
            .scale(scale)
            .drawBehindGlow(if (active) colors.accent else Color.Transparent)
            .clip(CircleShape)
            .background(colors.surface.copy(alpha = 0.6f))
            .border(1.dp, if (active) colors.accent.copy(alpha = 0.7f) else colors.divider, CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

private fun Modifier.drawBehindGlow(color: Color): Modifier = if (color == Color.Transparent) this else this.drawBehind {
    val r = size.minDimension / 2f
    drawCircle(color, radius = r * 1.25f, alpha = 0.10f)
    drawCircle(color, radius = r * 1.1f, alpha = 0.12f)
}

/**
 * Primary play/pause: red disc with glow rings that pulse with the music, an orbiting tick ring,
 * and an icon that morphs (rotate + scale) between play and pause.
 */
@Composable
fun HudPlayButton(isPlaying: Boolean, pulse: ArtworkPulse, timeSec: () -> Float, diameter: Dp = 78.dp, onClick: () -> Unit) {
    val colors = NmTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), label = "press")
    Box(Modifier.size(diameter + 28.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = diameter.toPx() / 2f
            val level = pulse.level
            val a = pulse.activity
            val t = timeSec()
            drawCircle(colors.accent, radius = r * (1.12f + 0.16f * level), alpha = 0.10f + 0.12f * level * a)
            drawCircle(colors.accent, radius = r * (1.04f + 0.08f * level), alpha = 0.18f)
            // Orbiting tick ring around the button.
            val rr = r * 1.22f
            for (i in 0 until 36) {
                val ang = Math.toRadians((i * 10f + t * 40f).toDouble()).toFloat()
                val major = i % 9 == 0
                drawCircle(
                    if (major) colors.accent else colors.textPrimary,
                    radius = (if (major) 1.8f else 1f) * density,
                    center = Offset(center.x + kotlin.math.cos(ang) * rr, center.y + kotlin.math.sin(ang) * rr),
                    alpha = if (major) 0.9f else 0.2f + 0.4f * a,
                )
            }
            drawCircle(Color.White, radius = r, alpha = 0.18f, style = Stroke(width = 1f * density))
        }
        Box(
            Modifier
                .size(diameter)
                .scale(scale)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(colors.accent, colors.accent.copy(red = colors.accent.red * 0.62f))))
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                isPlaying,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.6f)) togetherWith
                        (fadeOut(tween(120)) + scaleOut(tween(160), targetScale = 0.6f))
                },
                label = "playPause",
            ) { playing ->
                Icon(
                    if (playing) NmIcons.Pause else NmIcons.Play,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = colors.onAccent,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}
