package com.centimusic.player.ui.components

import androidx.compose.ui.draw.shadow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.themes.reggaeGlowBorder
import com.centimusic.player.ui.themes.emoGlowBorder
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.playback.PlaybackState
import com.centimusic.player.playback.PlayerConnection
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing

@Composable
fun MiniPlayer(
    state: PlaybackState,
    player: PlayerConnection,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = state.current ?: return
    val colors = NmTheme.colors
    val mode = NmTheme.mode
    val reggae = mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE
    val light = mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT
    val jarvis = mode == com.centimusic.player.data.preferences.ThemeMode.JARVIS
    val emo = mode == com.centimusic.player.data.preferences.ThemeMode.DARK
    val tri = com.centimusic.player.ui.themes.Rg.tri
    val shape = RoundedCornerShape(if (light) 20.dp else if (emo) 16.dp else if (jarvis) 22.dp else if (reggae) 18.dp else 20.dp)
    val position by remember(player) { player.positionTicker(500) }.collectAsStateWithLifecycle(0L)
    val pulse = rememberArtworkPulse(playing = state.isPlaying, trackKey = song.id)
    val motion = com.centimusic.player.ui.player.rememberArtworkMotion(playing = state.isPlaying)
    val progress = if (state.durationMs > 0) (position.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val swipe = remember { Animatable(0f) }

    Column(
        modifier
            .padding(horizontal = Spacing.m)
            .fillMaxWidth()
            // Each theme's own card: JARVIS glass, Nothing black, Light floating white, Reggae wood.
            .then(if (light) Modifier.shadow(14.dp, shape, ambientColor = androidx.compose.ui.graphics.Color(0x33000000), spotColor = androidx.compose.ui.graphics.Color(0x33000000)) else Modifier)
            // Reggae: a red-yellow-green neon edge.
            .then(if (reggae) Modifier.reggaeGlowBorder(shape, 1.5.dp) else Modifier)
            // Emo: a glowing red outline.
            .then(if (emo) Modifier.emoGlowBorder(shape, 1.2.dp, 0.8f) else Modifier)
            .clip(shape)
            .background(
                when {
                    light -> Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.White, androidx.compose.ui.graphics.Color.White))
                    emo -> Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.Color(0xFF1A0B0D), com.centimusic.player.ui.themes.Em.Card))
                    reggae -> Brush.horizontalGradient(listOf(com.centimusic.player.ui.themes.Rg.CardHigh, com.centimusic.player.ui.themes.Rg.Card))
                    jarvis -> Brush.verticalGradient(listOf(colors.surfaceHigh, colors.surface))
                    else -> Brush.verticalGradient(listOf(colors.surface, colors.surface))
                },
            )
            .then(if (light) Modifier.border(1.dp, colors.divider, shape) else if (emo) Modifier else Modifier.border(1.dp, if (reggae) colors.divider else colors.divider, shape)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clickable(onClick = onOpen)
                // Swipe left/right to skip, up to open Now Playing.
                .pointerInput(Unit) {
                    val threshold = 56.dp.toPx()
                    var dy = 0f
                    detectDragGestures(
                        onDragStart = { dy = 0f },
                        onDragEnd = {
                            val dx = swipe.value
                            when {
                                -dy > threshold && -dy > kotlin.math.abs(dx) -> { haptics.gesture(); onOpen() }
                                dx < -threshold -> { haptics.gesture(); player.next() }
                                dx > threshold -> { haptics.gesture(); player.previous() }
                            }
                            scope.launch { swipe.animateTo(0f, spring(dampingRatio = 0.7f)) }
                        },
                        onDragCancel = { scope.launch { swipe.animateTo(0f) } },
                    ) { change, drag ->
                        change.consume()
                        dy += drag.y
                        scope.launch { swipe.snapTo(swipe.value + drag.x) }
                    }
                }
                .graphicsLayer {
                    translationX = swipe.value * 0.4f
                    alpha = 1f - (kotlin.math.abs(swipe.value) / (size.width * 0.8f)).coerceIn(0f, 0.6f)
                }
                .padding(start = Spacing.s, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Circular art turning slowly while playing, inside a red progress ring.
            Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(50.dp)) {
                    val stroke = 2.dp.toPx()
                    val r = size.minDimension / 2f - stroke
                    drawCircle(colors.divider, radius = r, style = Stroke(width = stroke))
                    if (reggae) {
                        for (k in 0 until 3) drawArc(
                            tri[k], -90f + k * 120f * progress, 120f * progress, false,
                            Offset(center.x - r, center.y - r), Size(r * 2f, r * 2f), style = Stroke(width = stroke),
                        )
                    } else drawArc(
                        colors.accent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    if (jarvis || reggae || emo) drawCircle(colors.accent, radius = r + stroke * 2f, alpha = 0.10f * pulse.level, style = Stroke(width = stroke * 2f))
                }
                Box(Modifier.size(40.dp).sharedArt(NOW_ART_KEY)) {
                    AnimatedContent(song, transitionSpec = { fadeIn() togetherWith fadeOut() }, contentKey = { it.id }, label = "miniArt") { s ->
                        Artwork(
                            s,
                            Modifier
                                .size(40.dp)
                                .graphicsLayer {
                                    if (motion.enabled && !light) rotationZ = (motion.phase * 24f) % 360f
                                    // Restrained: at most 4% larger at full loudness.
                                    val k = 1f + 0.04f * pulse.level
                                    scaleX = k
                                    scaleY = k
                                },
                            corner = if (light) 10.dp else 20.dp,
                            sizeHint = 48.dp,
                        )
                    }
                }
            }
            Spacer(Modifier.width(Spacing.m))
            Column(Modifier.weight(1f)) {
                Text(song.title, style = if (reggae) NmTheme.type.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 15.sp) else NmTheme.type.body, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, style = NmTheme.type.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // Mini spectrum: five bars from the measured frequency bands.
            Canvas(Modifier.size(width = 26.dp, height = 22.dp)) {
                val bands = pulse.bands
                val a = pulse.activity
                val n = 5
                val step = size.width / n
                for (i in 0 until n) {
                    val v = if (bands.isEmpty()) 0f else bands[(i * bands.size / n).coerceIn(0, bands.lastIndex)]
                    val h = (2.dp.toPx() + (size.height - 2.dp.toPx()) * (v * a).coerceIn(0f, 1f))
                    val x = step * i + step / 2f
                    drawLine(
                        if (reggae) tri[i % 3] else if (light) colors.textPrimary else if (jarvis || emo) colors.accent else colors.textPrimary,
                        Offset(x, size.height),
                        Offset(x, size.height - h),
                        strokeWidth = step * 0.5f,
                        cap = StrokeCap.Round,
                        alpha = 0.5f + 0.5f * a,
                    )
                }
            }
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        player.togglePlayPause()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (jarvis || reggae || emo) colors.accent else colors.inverse),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.isPlaying) NmIcons.Pause else NmIcons.Play,
                        if (state.isPlaying) "Pause" else "Play",
                        tint = if (jarvis || reggae || emo) colors.onAccent else colors.onInverse,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            NmIconButton(NmIcons.Next, "Next track", { haptics.tick(); player.next() }, enabled = state.hasNext, iconSize = 20.dp)
        }
        // Neon progress along the bottom edge.
        Canvas(
            Modifier
                .padding(horizontal = 18.dp)
                .padding(bottom = 6.dp)
                .fillMaxWidth()
                .height(4.dp),
        ) {
            val y = size.height / 2f
            drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
            if (progress > 0f) {
                val end = Offset(size.width * progress, y)
                when {
                    reggae -> drawLine(Brush.horizontalGradient(tri, endX = size.width), Offset(0f, y), end, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    light -> drawLine(colors.accent, Offset(0f, y), end, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    jarvis || emo -> {
                        drawLine(colors.accent, Offset(0f, y), end, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round, alpha = 0.18f)
                        drawLine(colors.accent, Offset(0f, y), end, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    }
                    else -> drawLine(colors.textPrimary, Offset(0f, y), end, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}

/** Shared-element key for the playing track's artwork (mini-player ⇄ Now Playing). */
const val NOW_ART_KEY = "now-art"
