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
import com.centimusic.player.ui.visualizer.DotProgress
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
import kotlin.math.cos
import kotlin.math.sin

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
            Text(
                status.ifEmpty { "NOW PLAYING" },
                style = NmTheme.type.dotCaption,
                color = if (status.isEmpty()) colors.textTertiary else colors.accent,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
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
                        text = { Text("Pulse style", color = colors.textPrimary) },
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
                            // Circular, so it sits fully inside the pulse ring like a record.
                            Artwork(
                                current,
                                Modifier.fillMaxSize(),
                                corner = side / 2,
                                sizeHint = 1024.dp,
                                contentModifier = Modifier.graphicsLayer {
                                    // Ken Burns drift: always zoomed in enough that the edges never show.
                                    if (!motion.enabled) return@graphicsLayer
                                    val t = motion.phase
                                    val zoom = 1.10f + 0.05f * sin(t * 0.21f)
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = size.width * 0.035f * sin(t * 0.13f)
                                    translationY = size.height * 0.035f * cos(t * 0.17f)
                                },
                            )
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

            Spacer(Modifier.height(Spacing.m))
            DotProgress(
                positionMs = position,
                durationMs = playback.durationMs,
                playing = playback.isPlaying,
                onSeek = player::seekTo,
                onScrub = { scrubFraction = it },
                dots = 40,
                playedColor = colors.textPrimary,
                restColor = colors.textPrimary,
                accent = colors.accent,
            )
            Row(Modifier.fillMaxWidth()) {
                Text(shownPosition.formatDuration(), style = NmTheme.type.dotCaption, color = colors.textSecondary)
                Spacer(Modifier.weight(1f))
                Text(playback.durationMs.formatDuration(), style = NmTheme.type.dotCaption, color = colors.textSecondary)
            }

            Spacer(Modifier.height(Spacing.l))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(
                    NmIcons.Shuffle,
                    if (playback.shuffle) "Shuffle on" else "Shuffle off",
                    { haptics.tick(); player.toggleShuffle() },
                    tint = if (playback.shuffle) colors.accent else colors.textPrimary,
                )
                NmIconButton(NmIcons.Previous, "Previous track", { haptics.tick(); player.previous() }, iconSize = 28.dp)
                PlayPauseButton(playback.isPlaying) { haptics.tick(); player.togglePlayPause() }
                NmIconButton(NmIcons.Next, "Next track", { haptics.tick(); player.next() }, enabled = playback.hasNext, iconSize = 28.dp)
                NmIconButton(
                    if (playback.repeatMode == Player.REPEAT_MODE_ONE) NmIcons.RepeatOne else NmIcons.Repeat,
                    when (playback.repeatMode) {
                        Player.REPEAT_MODE_ALL -> "Repeat all"
                        Player.REPEAT_MODE_ONE -> "Repeat one"
                        else -> "Repeat off"
                    },
                    { haptics.tick(); player.cycleRepeat() },
                    tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) colors.accent else colors.textPrimary,
                )
            }

            Spacer(Modifier.height(Spacing.l))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", { menu.pickPlaylistFor(listOf(song)) }, iconSize = 22.dp)
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Button) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        .padding(vertical = Spacing.s),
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
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(Spacing.s))
                    Text(output.name, style = NmTheme.type.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                NmIconButton(NmIcons.Queue, "Queue", navigator::queue, iconSize = 22.dp)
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

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
    val colors = NmTheme.colors
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(colors.accent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(isPlaying, transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) }, label = "playPause") { playing ->
            Icon(
                if (playing) NmIcons.Pause else NmIcons.Play,
                contentDescription = if (playing) "Pause" else "Play",
                tint = colors.onAccent,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

/** Artwork diameter relative to the square area it sits in; the rest is room for the pulse ring and dots. */
private const val ARTWORK_FRACTION = 0.76f
