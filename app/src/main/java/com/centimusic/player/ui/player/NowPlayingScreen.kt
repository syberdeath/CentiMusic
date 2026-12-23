package com.centimusic.player.ui.player

import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.centimusic.player.data.media.Song
import com.centimusic.player.data.preferences.UserPreferences
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.navigation.LocalMessenger
import com.centimusic.player.navigation.LocalNavigator
import com.centimusic.player.navigation.LocalSongMenu
import com.centimusic.player.playback.OutputDevice
import com.centimusic.player.playback.PlaybackState
import com.centimusic.player.ui.components.Artwork
import com.centimusic.player.ui.components.NOW_ART_KEY
import com.centimusic.player.ui.components.rememberHaptics
import com.centimusic.player.ui.components.sharedArt
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.pulse.PulsePickerSheet
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.theme.LocalThemeUi
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import kotlinx.coroutines.launch

/** Everything a theme's Now Playing layout needs to draw, wired to the real player. */
@Stable
class NowPlayingModel(
    val song: Song,
    val playback: PlaybackState,
    /** Position from the player (ticks every 250 ms). */
    val positionMs: Long,
    /** [positionMs], or the scrub position while the user drags a seek bar. */
    val shownPositionMs: Long,
    val scrubbing: Boolean,
    val isLiked: Boolean,
    val pulse: ArtworkPulse,
    val motion: ArtworkMotion,
    val output: OutputDevice,
    /** Sleep timer / speed status, empty when neither is active. */
    val status: String,
    /** Shrinks a little while paused. */
    val cardScale: Float,
    val glyphArtwork: Boolean,
    val swipeX: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    val swipeY: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    val actions: NowPlayingActions,
    /** Nothing theme option: artwork in black and white. */
    val monochromeArt: Boolean = false,
) {
    val progress: Float get() = if (playback.durationMs > 0) (positionMs.toFloat() / playback.durationMs).coerceIn(0f, 1f) else 0f
    val trackLabel: String get() = if (playback.queuePosition >= 0) "${playback.queuePosition + 1} / ${playback.queue.size}" else ""
    val repeatOne: Boolean get() = playback.repeatMode == Player.REPEAT_MODE_ONE
    val repeatOn: Boolean get() = playback.repeatMode != Player.REPEAT_MODE_OFF
    val repeatLabel: String
        get() = when (playback.repeatMode) {
            Player.REPEAT_MODE_ALL -> "Repeat all"
            Player.REPEAT_MODE_ONE -> "Repeat one"
            else -> "Repeat off"
        }
}

/** The player commands behind every theme's buttons. */
class NowPlayingActions(
    val close: () -> Unit,
    val togglePlay: () -> Unit,
    val next: () -> Unit,
    val previous: () -> Unit,
    val toggleShuffle: () -> Unit,
    val cycleRepeat: () -> Unit,
    val seek: (Long) -> Unit,
    val scrub: (Float?) -> Unit,
    val toggleLike: () -> Unit,
    val addToPlaylist: () -> Unit,
    val openQueue: () -> Unit,
    val songOptions: () -> Unit,
    val sleepAndSpeed: () -> Unit,
    val visualizer: () -> Unit,
    val visualizerSettings: () -> Unit,
    val outputSettings: () -> Unit,
    val toggleGlyph: () -> Unit,
    val toggleMonochrome: () -> Unit = {},
    val equalizer: () -> Unit = {},
    val lyrics: () -> Unit = {},
)

@Composable
fun NowPlayingScreen() {
    val container = LocalAppContainer.current
    val navigator = LocalNavigator.current
    val menu = LocalSongMenu.current
    val context = LocalContext.current
    val player = container.player
    val playback by player.state.collectAsStateWithLifecycle()
    val liked by container.favorites.likedIds.collectAsStateWithLifecycle()
    val output by container.audioOutput.device.collectAsStateWithLifecycle()
    val position by remember(player) { player.positionTicker() }.collectAsStateWithLifecycle(0L)
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val scope = rememberCoroutineScope()
    val motion = rememberArtworkMotion(playing = playback.isPlaying)
    val haptics = rememberHaptics()
    val message = LocalMessenger.current
    val prefs by container.preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    var showPulsePicker by remember { mutableStateOf(false) }
    // Survives turning the phone, and the next song starting.
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showSleepSpeed by remember { mutableStateOf(false) }
    val sleep by player.sleep.collectAsStateWithLifecycle()
    val swipeX = remember { Animatable(0f) }
    val swipeY = remember { Animatable(0f) }
    val pulse = rememberArtworkPulse(playing = playback.isPlaying, trackKey = playback.current?.id, historySize = 72)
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
    val currentSong by rememberUpdatedState(song)
    val currentLiked by rememberUpdatedState(isLiked)
    val currentGlyph by rememberUpdatedState(prefs.glyphArtwork)
    val currentMono by rememberUpdatedState(prefs.monochromeArt)

    val actions = remember(player, navigator, menu) {
        NowPlayingActions(
            close = navigator::back,
            togglePlay = { haptics.tick(); player.togglePlayPause() },
            next = { haptics.tick(); player.next() },
            previous = { haptics.tick(); player.previous() },
            toggleShuffle = { haptics.tick(); player.toggleShuffle() },
            cycleRepeat = { haptics.tick(); player.cycleRepeat() },
            seek = player::seekTo,
            scrub = { scrubFraction = it },
            toggleLike = {
                haptics.confirm()
                scope.launch { container.favorites.setLiked(currentSong, !currentLiked, container.music.library.value) }
            },
            addToPlaylist = { menu.pickPlaylistFor(listOf(currentSong)) },
            openQueue = navigator::queue,
            songOptions = { menu.open(currentSong) },
            sleepAndSpeed = { showSleepSpeed = true },
            visualizer = { showPulsePicker = true },
            visualizerSettings = navigator::visualizer,
            equalizer = navigator::equalizer,
            lyrics = { haptics.tick(); showLyrics = true },
            outputSettings = {
                runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            },
            toggleGlyph = {
                haptics.tick()
                val glyph = !currentGlyph
                scope.launch { container.preferences.setGlyphArtwork(glyph) }
                message(if (glyph) "Glyph Matrix" else "Artwork")
            },
            toggleMonochrome = {
                haptics.tick()
                scope.launch { container.preferences.setMonochromeArt(!currentMono) }
            },
        )
    }
    val status = listOfNotNull(
        sleepCaption(sleep),
        speedLabel(playback.speed).takeIf { kotlin.math.abs(playback.speed - 1f) > 0.01f },
    ).joinToString("  ·  ")

    val model = NowPlayingModel(
        song = song,
        playback = playback,
        positionMs = position,
        shownPositionMs = scrubFraction?.let { (it * playback.durationMs).toLong() } ?: position,
        scrubbing = scrubFraction != null,
        isLiked = isLiked,
        pulse = pulse,
        motion = motion,
        output = output,
        status = status,
        cardScale = cardScale,
        glyphArtwork = false,
        swipeX = swipeX,
        swipeY = swipeY,
        actions = actions,
        monochromeArt = prefs.monochromeArt && prefs.themeMode == com.centimusic.player.data.preferences.ThemeMode.DARK,
    )

    // Each theme brings its own Now Playing layout; all drive the same player.
    // Kept composed under the lyrics, so closing them returns to the player as it was.
    Box(Modifier.fillMaxSize()) {
        LocalThemeUi.current.NowPlaying(model)
        AnimatedVisibility(
            showLyrics,
            enter = fadeIn(tween(220)) + slideInVertically(tween(280)) { it / 8 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(220)) { it / 8 },
        ) { LyricsScreen(model, onClose = { showLyrics = false }) }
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
                scope.launch { container.preferences.setPulseStyle(prefs.themeMode, it) }
            },
            onMoreSettings = { showPulsePicker = false; navigator.visualizer() },
            onDismiss = { showPulsePicker = false },
        )
    }
}

/**
 * Swipe the artwork left/right to change track and down to close. The artwork follows the
 * finger with resistance.
 */
fun Modifier.nowPlayingGestures(model: NowPlayingModel, scope: kotlinx.coroutines.CoroutineScope, onGesture: () -> Unit): Modifier = this
    .pointerInput(Unit) {
        val threshold = 72.dp.toPx()
        detectDragGestures(
            onDragEnd = {
                val dx = model.swipeX.value
                val dy = model.swipeY.value
                when {
                    dy > threshold * 1.4f && dy > kotlin.math.abs(dx) -> { onGesture(); model.actions.close() }
                    dx < -threshold -> { onGesture(); model.actions.next() }
                    dx > threshold -> { onGesture(); model.actions.previous() }
                }
                scope.launch { model.swipeX.animateTo(0f, spring(dampingRatio = 0.7f)) }
                scope.launch { model.swipeY.animateTo(0f, spring(dampingRatio = 0.7f)) }
            },
            onDragCancel = {
                scope.launch { model.swipeX.animateTo(0f) }
                scope.launch { model.swipeY.animateTo(0f) }
            },
        ) { change, drag ->
            change.consume()
            scope.launch { model.swipeX.snapTo(model.swipeX.value + drag.x) }
            scope.launch { model.swipeY.snapTo((model.swipeY.value + drag.y).coerceAtLeast(0f)) }
        }
    }
    .graphicsLayer {
        translationX = model.swipeX.value * 0.45f
        translationY = model.swipeY.value * 0.35f
        alpha = 1f - (kotlin.math.abs(model.swipeX.value) / (size.width * 1.6f)).coerceIn(0f, 0.5f)
    }

/**
 * The current song's cover, cross-fading between tracks. Circular when
 * [corner] is half of [side]; turns slowly while playing when [rotate].
 */
@Composable
fun NowPlayingArtwork(
    model: NowPlayingModel,
    side: Dp,
    modifier: Modifier = Modifier,
    corner: Dp = side / 2,
    rotate: Boolean = true,
    degreesPerSecond: Float = 8f,
    breathe: Boolean = true,
) {
    Box(
        modifier.graphicsLayer {
            val s = model.cardScale * (if (breathe) 1f + 0.025f * model.pulse.level else 1f)
            scaleX = s
            scaleY = s
        },
    ) {
        Box(Modifier.fillMaxSize().sharedArt(NOW_ART_KEY)) {
            AnimatedContent(
                targetState = model.song,
                transitionSpec = {
                    (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.94f)) togetherWith
                        (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.98f))
                },
                contentKey = { it.id },
                label = "artwork",
            ) { current ->
                run {
                    Artwork(
                        current,
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (!rotate || !model.motion.enabled) return@graphicsLayer
                                rotationZ = (model.motion.phase * degreesPerSecond) % 360f
                            },
                        corner = corner,
                        sizeHint = 1024.dp,
                        colorFilter = if (model.monochromeArt) MonochromeFilter else null,
                    )
                }
            }
            // The theme's track-change transition plays over the cover when the song changes.
            com.centimusic.player.ui.components.TrackChangeOverlay(
                songKey = model.song.id,
                enabled = model.motion.enabled,
                modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(corner)),
            )
        }
    }
}

/** The ⋮ menu shared by every theme: song options, sleep & speed, visualizer and equalizer. */
@Composable
fun NowPlayingMenu(model: NowPlayingModel, expanded: Boolean, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = colors.surface) {
        DropdownMenuItem(
            text = { Text("Song options", color = colors.textPrimary) },
            leadingIcon = { Icon(NmIcons.MoreVertical, null, tint = colors.textPrimary) },
            onClick = { onDismiss(); model.actions.songOptions() },
        )
        DropdownMenuItem(
            text = { Text("Sleep timer & speed", color = colors.textPrimary) },
            leadingIcon = { Icon(NmIcons.Clock, null, tint = colors.textPrimary) },
            onClick = { onDismiss(); model.actions.sleepAndSpeed() },
        )
        DropdownMenuItem(
            text = { Text("Audio output · ${model.output.name}", color = colors.textPrimary) },
            leadingIcon = { Icon(NmIcons.Headphones, null, tint = colors.textPrimary) },
            onClick = { onDismiss(); model.actions.outputSettings() },
        )
        DropdownMenuItem(
            text = { Text("Visualizer", color = colors.textPrimary) },
            leadingIcon = { Icon(NmIcons.Pulse, null, tint = colors.textPrimary) },
            onClick = { onDismiss(); model.actions.visualizer() },
        )
        DropdownMenuItem(
            text = { Text("Visualizer settings", color = colors.textPrimary) },
            leadingIcon = { Icon(NmIcons.Settings, null, tint = colors.textPrimary) },
            onClick = { onDismiss(); model.actions.visualizerSettings() },
        )
        DropdownMenuItem(
            text = { Text("Equalizer", color = colors.textPrimary) },
            leadingIcon = { Icon(NmIcons.Waveform, null, tint = colors.textPrimary) },
            onClick = { onDismiss(); model.actions.equalizer() },
        )
        if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
            DropdownMenuItem(
                text = { Text(if (model.monochromeArt) "Colour artwork" else "Monochrome artwork", color = colors.textPrimary) },
                leadingIcon = { Icon(NmIcons.Appearance, null, tint = colors.textPrimary) },
                onClick = { onDismiss(); model.actions.toggleMonochrome() },
            )
        }
    }
}

/** ⋮ button that opens [NowPlayingMenu]. */
@Composable
fun NowPlayingMoreButton(model: NowPlayingModel, tint: androidx.compose.ui.graphics.Color = NmTheme.colors.textPrimary) {
    Box {
        var open by remember { mutableStateOf(false) }
        com.centimusic.player.ui.components.NmIconButton(NmIcons.MoreVertical, "More options", { open = true }, tint = tint)
        NowPlayingMenu(model, open) { open = false }
    }
}

/** Black-and-white filter for the Nothing theme's monochrome artwork. */
val MonochromeFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) })
