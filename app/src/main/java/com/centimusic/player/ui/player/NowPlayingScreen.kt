package com.centimusic.player.ui.player

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.centimusic.player.data.media.formatDuration
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.navigation.LocalNavigator
import com.centimusic.player.navigation.LocalSongMenu
import com.centimusic.player.playback.OutputKind
import com.centimusic.player.ui.components.Artwork
import com.centimusic.player.ui.components.MarqueeText
import com.centimusic.player.ui.components.NOW_ART_KEY
import com.centimusic.player.ui.components.sharedArt
import com.centimusic.player.ui.components.rememberHaptics
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberUpdatedState
import com.centimusic.player.data.preferences.UserPreferences
import com.centimusic.player.navigation.LocalMessenger
import androidx.compose.ui.input.pointer.pointerInput
import com.centimusic.player.ui.pulse.PulseHalo
import com.centimusic.player.ui.pulse.PulsePickerSheet
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen() {
    val container = LocalAppContainer.current
    val navigator = LocalNavigator.current
    val menu = LocalSongMenu.current
    val context = LocalContext.current
    val colors = NmTheme.colors
    val player = container.player
    val playback by player.state.collectAsStateWithLifecycle()
    val liked by container.favorites.likedIds.collectAsStateWithLifecycle()
    val output by container.audioOutput.device.collectAsStateWithLifecycle()
    val position by remember(player) { player.positionTicker() }.collectAsStateWithLifecycle(0L)
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val motion = rememberArtworkMotion(playing = playback.isPlaying)
    val haptics = rememberHaptics()
    val message = LocalMessenger.current
    val prefs by container.preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val currentGlyph by rememberUpdatedState(prefs.glyphArtwork)
    var showPulsePicker by remember { mutableStateOf(false) }
    var showSleepSpeed by remember { mutableStateOf(false) }
    val sleep by player.sleep.collectAsStateWithLifecycle()
    val swipeX = remember { Animatable(0f) }
    val swipeY = remember { Animatable(0f) }
    val pulse = rememberArtworkPulse(playing = playback.isPlaying, trackKey = playback.current?.id, historySize = 72)
    // Shrinks a little on pause and springs back when playback resumes.
    val cardScale by animateFloatAsState(
        targetValue = if (playback.isPlaying) 1f else 0.9f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "cardScale",
    )

    val song = playback.current
    if (song == null) {
        // Queue was cleared (or playback never started): nothing to show.
        LaunchedEffect(Unit) { navigator.back() }
        return
    }
    val library by container.music.library.collectAsStateWithLifecycle()
    val isLiked = song.id in container.favorites.likedSongIds(liked, library)
    val shownPosition = scrubFraction?.let { (it * playback.durationMs).toLong() } ?: position

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            // A faint red bloom behind the artwork; the rest stays pure black.
            .drawBehind {
                val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.34f)
                drawRect(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        0f to colors.accent.copy(alpha = 0.14f),
                        0.5f to colors.accent.copy(alpha = 0.035f),
                        1f to androidx.compose.ui.graphics.Color.Transparent,
                        center = c,
                        radius = size.width * 0.85f,
                    ),
                )
            }
            .systemBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NmIconButton(NmIcons.ChevronDown, "Close player", navigator::back)
            // The header doubles as status: a running sleep timer and a non-normal speed show here.
            val status = listOfNotNull(
                sleepCaption(sleep),
                speedLabel(playback.speed).takeIf { kotlin.math.abs(playback.speed - 1f) > 0.01f },
            ).joinToString("  ·  ")
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NOW PLAYING", style = NmTheme.type.dotCaption, color = colors.textSecondary)
                Text(
                    status.ifEmpty { if (playback.queuePosition >= 0) "TRACK ${playback.queuePosition + 1} / ${playback.queue.size}" else "" },
                    style = NmTheme.type.caption,
                    color = if (status.isEmpty()) colors.textTertiary else colors.accent,
                    maxLines = 1,
                )
            }
            NmIconButton(NmIcons.Pulse, "Visualizer style", { showPulsePicker = true }, tint = colors.accent)
            // One menu for the rare options, so the header stays quiet.
            Box {
                var showMore by remember { mutableStateOf(false) }
                NmIconButton(NmIcons.MoreVertical, "More options", { showMore = true })
                androidx.compose.material3.DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }, containerColor = colors.surface) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Song options", color = colors.textPrimary) },
                        leadingIcon = { Icon(NmIcons.MoreVertical, null, tint = colors.textPrimary) },
                        onClick = { showMore = false; menu.open(song) },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Sleep timer & speed", color = colors.textPrimary) },
                        leadingIcon = { Icon(NmIcons.Clock, null, tint = colors.textPrimary) },
                        onClick = { showMore = false; showSleepSpeed = true },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Visualizer style", color = colors.textPrimary) },
                        leadingIcon = { Icon(NmIcons.Pulse, null, tint = colors.textPrimary) },
                        onClick = { showMore = false; showPulsePicker = true },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(if (prefs.glyphArtwork) "Show artwork" else "Show Glyph Matrix", color = colors.textPrimary) },
                        leadingIcon = { Icon(NmIcons.Waveform, null, tint = colors.textPrimary) },
                        onClick = {
                            showMore = false
                            scope.launch { container.preferences.setGlyphArtwork(!prefs.glyphArtwork) }
                        },
                    )
                }
            }
        }

        // Artwork takes all the room that's left, as a square.
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Spacing.s, vertical = Spacing.s)
                .pointerInput(Unit) {
                    detectTapGestures(
                        // Tap the artwork to switch between the photo and the Glyph Matrix.
                        onTap = {
                            haptics.tick()
                            val glyph = !currentGlyph
                            scope.launch { container.preferences.setGlyphArtwork(glyph) }
                            message(if (glyph) "Glyph Matrix" else "Artwork")
                        },
                    )
                }
                // Swipe the artwork: left/right to change track, down to close the player.
                .pointerInput(Unit) {
                    val threshold = 72.dp.toPx()
                    detectDragGestures(
                        onDragEnd = {
                            val dx = swipeX.value
                            val dy = swipeY.value
                            when {
                                dy > threshold * 1.4f && dy > kotlin.math.abs(dx) -> {
                                    haptics.gesture()
                                    navigator.back()
                                }
                                dx < -threshold -> { haptics.gesture(); player.next() }
                                dx > threshold -> { haptics.gesture(); player.previous() }
                            }
                            scope.launch { swipeX.animateTo(0f, spring(dampingRatio = 0.7f)) }
                            scope.launch { swipeY.animateTo(0f, spring(dampingRatio = 0.7f)) }
                        },
                        onDragCancel = {
                            scope.launch { swipeX.animateTo(0f) }
                            scope.launch { swipeY.animateTo(0f) }
                        },
                    ) { change, drag ->
                        change.consume()
                        scope.launch { swipeX.snapTo(swipeX.value + drag.x) }
                        scope.launch { swipeY.snapTo((swipeY.value + drag.y).coerceAtLeast(0f)) }
                    }
                }
                .graphicsLayer {
                    // The artwork follows the finger, with resistance.
                    translationX = swipeX.value * 0.45f
                    translationY = swipeY.value * 0.35f
                    alpha = 1f - (kotlin.math.abs(swipeX.value) / (size.width * 1.6f)).coerceIn(0f, 0.5f)
                },
            contentAlignment = Alignment.Center,
        ) {
            val area = minOf(maxWidth, maxHeight)
            val side = area * ARTWORK_FRACTION
            Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                // Behind the artwork: red ring + dot halo, driven by the audible audio level.
                PulseHalo(
                    pulse = pulse,
                    artworkFraction = ARTWORK_FRACTION,
                    timeSec = { motion.phase },
                    style = prefs.pulseStyle,
                    modifier = Modifier.fillMaxSize(),
                    dotColor = colors.textPrimary,
                    accent = colors.accent,
                    restColor = colors.textPrimary,
                )
                Box(
                    Modifier
                        .size(side)
                        .graphicsLayer {
                            // Shrinks on pause; breathes very slightly with the pulse while playing.
                            val s = cardScale * (1f + 0.025f * pulse.level)
                            scaleX = s
                            scaleY = s
                        },
                ) {
                    Box(Modifier.fillMaxSize().sharedArt(NOW_ART_KEY)) {
                        AnimatedContent(
                            targetState = song,
                            transitionSpec = {
                                (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.94f)) togetherWith
                                    (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.98f))
                            },
                            contentKey = { it.id },
                            label = "artwork",
                        ) { current ->
                            if (prefs.glyphArtwork) {
                                GlyphMatrixArt(
                                    song = current,
                                    level = { pulse.level },
                                    progress = { if (playback.durationMs > 0) position.toFloat() / playback.durationMs else 0f },
                                    timeSec = { motion.phase },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                            // Circular, and slowly turning while music plays, like a record.
                            Box(Modifier.fillMaxSize()) {
                                Artwork(
                                    current,
                                    Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (!motion.enabled) return@graphicsLayer
                                            rotationZ = (motion.phase * ROTATION_DEG_PER_SEC) % 360f
                                        },
                                    corner = side / 2,
                                    sizeHint = 1024.dp,
                                )
                                // Spindle: a black hole with a red rim, so the turning reads clearly.
                                Box(
                                    Modifier
                                        .align(Alignment.Center)
                                        .size(side * 0.13f)
                                        .clip(CircleShape)
                                        .background(colors.background.copy(alpha = 0.85f))
                                        .border(1.5.dp, colors.accent, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(Modifier.size(side * 0.03f).clip(CircleShape).background(colors.textPrimary))
                                }
                            }
                            }
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = 28.dp)) {
            NowPlayingPages(
                song = song,
                isLiked = isLiked,
                onToggleLike = {
                    haptics.confirm()
                    scope.launch { container.favorites.setLiked(song, !isLiked, library) }
                },
            )

            Spacer(Modifier.height(Spacing.s))
            WaveformStrip(pulse)
            NeonSeekBar(
                positionMs = position,
                durationMs = playback.durationMs,
                playing = playback.isPlaying,
                onSeek = player::seekTo,
                onScrub = { scrubFraction = it },
            )
            Row(Modifier.fillMaxWidth()) {
                Text(shownPosition.formatDuration(), style = NmTheme.type.dotCaption, color = if (scrubFraction != null) colors.accent else colors.textSecondary)
                Spacer(Modifier.weight(1f))
                Text(playback.durationMs.formatDuration(), style = NmTheme.type.dotCaption, color = colors.textSecondary)
            }

            Spacer(Modifier.height(Spacing.s))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudButton(
                    NmIcons.Shuffle,
                    if (playback.shuffle) "Shuffle on" else "Shuffle off",
                    { haptics.tick(); player.toggleShuffle() },
                    active = playback.shuffle,
                    size = 44.dp,
                    iconSize = 20.dp,
                )
                HudButton(NmIcons.Previous, "Previous track", { haptics.tick(); player.previous() }, size = 54.dp, iconSize = 24.dp)
                HudPlayButton(playback.isPlaying, pulse, { motion.phase }) { haptics.tick(); player.togglePlayPause() }
                HudButton(NmIcons.Next, "Next track", { haptics.tick(); player.next() }, enabled = playback.hasNext, size = 54.dp, iconSize = 24.dp)
                HudButton(
                    if (playback.repeatMode == Player.REPEAT_MODE_ONE) NmIcons.RepeatOne else NmIcons.Repeat,
                    when (playback.repeatMode) {
                        Player.REPEAT_MODE_ALL -> "Repeat all"
                        Player.REPEAT_MODE_ONE -> "Repeat one"
                        else -> "Repeat off"
                    },
                    { haptics.tick(); player.cycleRepeat() },
                    active = playback.repeatMode != Player.REPEAT_MODE_OFF,
                    size = 44.dp,
                    iconSize = 20.dp,
                )
            }

            VolumeControl()

            Spacer(Modifier.height(Spacing.xs))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                HudButton(NmIcons.PlaylistAdd, "Add to playlist", { menu.pickPlaylistFor(listOf(song)) }, size = 40.dp, iconSize = 18.dp)
                Row(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, colors.divider, RoundedCornerShape(50))
                        .clickable(role = Role.Button) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        .padding(horizontal = Spacing.m),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        when (output.kind) {
                            OutputKind.BLUETOOTH -> NmIcons.Bluetooth
                            OutputKind.WIRED, OutputKind.USB -> NmIcons.Headphones
                            else -> NmIcons.Phone
                        },
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(Spacing.s))
                    Text(output.name, style = NmTheme.type.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HudButton(NmIcons.Queue, "Queue", navigator::queue, size = 40.dp, iconSize = 18.dp)
                HudButton(NmIcons.MoreHorizontal, "More options", { menu.open(song) }, size = 40.dp, iconSize = 18.dp)
            }
        }
    }

    if (showSleepSpeed) {
        SleepSpeedSheet(
            timer = sleep,
            speed = playback.speed,
            onSleepMinutes = { haptics.confirm(); player.startSleepTimer(it); message("Sleep in $it min") },
            onSleepEndOfSong = { haptics.confirm(); player.sleepAtEndOfSong(); message("Sleep after this song") },
            onSleepOff = { haptics.tick(); player.cancelSleepTimer() },
            onSpeed = { haptics.tick(); player.setSpeed(it) },
            onDismiss = { showSleepSpeed = false },
        )
    }

    if (showPulsePicker) {
        PulsePickerSheet(
            current = prefs.pulseStyle,
            song = song,
            pulse = pulse,
            timeSec = { motion.phase },
            onSelect = {
                haptics.confirm()
                scope.launch { container.preferences.setPulseStyle(it) }
            },
            onDismiss = { showPulsePicker = false },
        )
    }
}

/** Artwork diameter relative to the square area it sits in; the rest is room for the pulse ring and dots. */
private const val ARTWORK_FRACTION = 0.70f

/** One slow turn every 45 seconds. */
private const val ROTATION_DEG_PER_SEC = 8f
