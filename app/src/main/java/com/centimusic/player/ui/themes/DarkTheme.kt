package com.centimusic.player.ui.themes

import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.media.formatDuration
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.ui.components.MarqueeText
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.components.dotGrid
import com.centimusic.player.ui.components.rememberEmissionClock
import com.centimusic.player.ui.components.rememberHaptics
import com.centimusic.player.ui.player.NowPlayingArtwork
import com.centimusic.player.ui.player.NowPlayingModel
import com.centimusic.player.ui.player.NowPlayingMoreButton
import com.centimusic.player.ui.player.nowPlayingGestures
import com.centimusic.player.ui.pulse.PulseHalo
import com.centimusic.player.ui.pulse.PulseMode
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.theme.DefaultNmType
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.ThemeUi
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * Dark: Nothing OS minimalism. Pure black, white dot-matrix type, grey secondary text, thin
 * lines and circles, and a single small red accent.
 */
object DarkTheme : ThemeUi {
    override val mode = ThemeMode.DARK
    override val kitTheme = KitThemeMode.NOTHING_DARK
    override val cardCorner: Dp = 6.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.12f

    override val colors = NmColors(
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF0F0F0F),
        surfaceHigh = Color(0xFF1A1A1A),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF8C8C8C),
        textTertiary = Color(0xFF707070),
        accent = Color(0xFFD71921),
        onAccent = Color.White,
        divider = Color(0xFF242424),
        inverse = Color(0xFFFFFFFF),
        onInverse = Color(0xFF000000),
    )
    override val type = DefaultNmType

    @Composable
    override fun Backdrop() {
        // A faint dot lattice, like Nothing OS wallpapers.
        Box(Modifier.fillMaxSize().dotGrid(colors.textPrimary, spacing = 22.dp, alpha = 0.05f))
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(modifier.fillMaxWidth().background(colors.background).navigationBarsPadding()) {
            // Dotted hairline on top.
            Canvas(Modifier.fillMaxWidth().height(1.dp)) {
                var x = 0f
                while (x < size.width) { drawCircle(colors.textPrimary, 0.6f * density, Offset(x, 0.5f * density), alpha = 0.25f); x += 5f * density }
            }
            Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            tab.label.uppercase(),
                            style = type.dotCaption.copy(fontSize = 13.sp),
                            color = if (selected) colors.textPrimary else colors.textTertiary,
                        )
                        Spacer(Modifier.height(6.dp))
                        val dot by animateDpAsState(if (selected) 5.dp else 0.dp, label = "tabDot")
                        Box(Modifier.size(dot).clip(CircleShape).background(colors.accent))
                    }
                }
            }
        }
    }

    @Composable
    override fun HomeHero(compact: Boolean, greeting: String, onSettings: () -> Unit, modifier: Modifier) {
        val playback by LocalAppContainer.current.player.state.collectAsStateWithLifecycle()
        val clock = rememberEmissionClock(playing = playback.isPlaying)
        val pulse = rememberArtworkPulse(playing = playback.isPlaying, trackKey = playback.current?.id)
        Box(modifier.fillMaxWidth().height(if (compact) 300.dp else 420.dp)) {
            // Glyph: a round dot matrix, its rings lighting outward with the music.
            Canvas(Modifier.align(Alignment.CenterEnd).padding(end = Spacing.gutter).size(if (compact) 150.dp else 190.dp)) {
                val n = 15
                val step = size.minDimension / n
                val c = size.minDimension / 2f
                val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                val wave = clock.phase
                for (i in 0 until n) for (j in 0 until n) {
                    val x = step * (i + 0.5f)
                    val y = step * (j + 0.5f)
                    val d = sqrt((x - c) * (x - c) + (y - c) * (y - c)) / c
                    if (d > 1f) continue
                    val ring = 0.5f + 0.5f * sin(d * 9f - wave * 6.28f * 1.5f)
                    val lit = (0.12f + 0.55f * ring * (0.3f + 0.7f * level)).coerceIn(0f, 1f)
                    drawCircle(colors.textPrimary, radius = step * 0.3f, center = Offset(x, y), alpha = lit)
                }
                val ang = wave * 6.28f
                drawCircle(colors.accent, radius = step * 0.36f, center = Offset(c + cos(ang) * c * 0.92f, c + sin(ang) * c * 0.92f))
            }
            HeroHeader(onSettings) {
                Text("CentiMusic", style = type.brand, color = colors.textPrimary)
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, bottom = Spacing.xxl)) {
                Text(
                    if (compact) greeting.uppercase() else "MUSIC\nFOR A\nCLEARER\nMIND",
                    style = if (compact) type.hero.copy(fontSize = 30.sp, lineHeight = 33.sp) else type.hero,
                    color = colors.textPrimary,
                )
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = DarkNowPlaying(model)
}

@Composable
private fun DarkNowPlaying(model: NowPlayingModel) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            NmIconButton(NmIcons.ChevronDown, "Close player", model.actions.close)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(model.status.ifEmpty { "NOW PLAYING" }, style = type.dotCaption, color = colors.textTertiary, textAlign = TextAlign.Center)
                if (model.trackLabel.isNotEmpty()) Text(model.trackLabel.replace(" ", ""), style = type.dotCaption, color = colors.textSecondary)
            }
            NowPlayingMoreButton(model)
        }

        // Cover and title as one group, centred in the free space, so the gaps above and below
        // are equal and small rather than one large hole.
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l),
            contentAlignment = Alignment.Center,
        ) {
            val titleBlock = 84.dp
            val area = minOf(maxWidth, maxHeight - titleBlock - Spacing.m)
            val side = area * DARK_ART
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(area).nowPlayingGestures(model, scope) { haptics.gesture() },
                    contentAlignment = Alignment.Center,
                ) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = DARK_ART,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = colors.textPrimary,
                        accent = colors.accent,
                        restColor = colors.textPrimary,
                    )
                    NowPlayingArtwork(model, side, Modifier.size(side), degreesPerSecond = 5f)
                }
                Spacer(Modifier.height(Spacing.m))
                AnimatedContent(
                    model.song,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) },
                    contentKey = { it.id },
                    label = "darkTitle",
                ) { s ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().height(titleBlock).padding(horizontal = Spacing.l)) {
                        MarqueeText(s.title, style = type.trackTitle.copy(fontSize = 26.sp, textAlign = TextAlign.Center), color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(s.artist, style = type.title, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Glyph-style progress: a dot matrix line, the only red on the screen is its head.
            com.centimusic.player.ui.visualizer.DotProgress(
                positionMs = model.positionMs,
                durationMs = model.playback.durationMs,
                playing = model.playback.isPlaying,
                onSeek = model.actions.seek,
                onScrub = model.actions.scrub,
                playedColor = colors.textPrimary,
                restColor = colors.textTertiary,
                accent = colors.accent,
            )
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                Text(model.shownPositionMs.formatDuration(), style = type.dotCaption.copy(fontSize = 14.sp), color = colors.textPrimary)
                Spacer(Modifier.weight(1f))
                Text(model.playback.durationMs.formatDuration(), style = type.dotCaption.copy(fontSize = 14.sp), color = colors.textTertiary)
            }
            Spacer(Modifier.height(Spacing.m))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, iconSize = 26.dp)
                Box(
                    Modifier.size(68.dp).clip(CircleShape).background(colors.textPrimary).springClick(onClick = model.actions.togglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(model.playback.isPlaying, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.7f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.7f)) }, label = "darkPlay") { playing ->
                        Icon(if (playing) NmIcons.Pause else NmIcons.Play, if (playing) "Pause" else "Play", tint = colors.background, modifier = Modifier.size(26.dp))
                    }
                }
                NmIconButton(NmIcons.Next, "Next track", model.actions.next, enabled = model.playback.hasNext, iconSize = 26.dp)
            }
            Spacer(Modifier.height(Spacing.m))
            // Secondary controls: white when on (with a dot under them), grey when off. No red here.
            Row(Modifier.fillMaxWidth().padding(bottom = Spacing.s), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                DarkToggle(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.playback.shuffle, model.actions.toggleShuffle)
                DarkToggle(if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat, model.repeatLabel, model.repeatOn, model.actions.cycleRepeat)
                DarkToggle(if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart, if (model.isLiked) "Remove from Liked Songs" else "Add to Liked Songs", model.isLiked, model.actions.toggleLike)
                DarkToggle(NmIcons.PlaylistAdd, "Add to playlist", false, model.actions.addToPlaylist)
                DarkToggle(outputIcon(model.output.kind), "Output: ${model.output.name}", false, model.actions.outputSettings)
                DarkToggle(NmIcons.Queue, "Queue", false, model.actions.openQueue)
            }
        }
    }
}

/** Icon button with a small white dot underneath while it's on. */
@Composable
private fun DarkToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, on: Boolean, onClick: () -> Unit) {
    val colors = NmTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NmIconButton(icon, description, onClick, tint = if (on) colors.textPrimary else colors.textTertiary, iconSize = 20.dp)
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (on) colors.textPrimary else Color.Transparent))
    }
}

private const val DARK_ART = 0.68f
