package com.centimusic.player.ui.themes

import com.centimusic.player.ui.player.LyricsButton
import com.centimusic.player.ui.theme.isWideScreen
import com.centimusic.player.ui.theme.screenInsets
import com.centimusic.player.ui.player.PlayerColumn
import com.centimusic.player.ui.components.likeBurst
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.media.formatDuration
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.ui.components.HeroBrand
import com.centimusic.player.ui.components.HeroTitle
import com.centimusic.player.ui.components.MarqueeText
import com.centimusic.player.ui.components.Mascot
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.components.rememberEmissionClock
import com.centimusic.player.ui.components.rememberHaptics
import com.centimusic.player.ui.player.NowPlayingArtwork
import com.centimusic.player.ui.player.NowPlayingModel
import com.centimusic.player.ui.player.NowPlayingMoreButton
import com.centimusic.player.ui.player.nowPlayingGestures
import com.centimusic.player.ui.pulse.PulseHalo
import com.centimusic.player.ui.pulse.PulseMode
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.NmType
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.ThemeUi
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * Neon: synthwave nights. A violet-black sky, a striped sunset sun, a magenta grid floor and
 * glowing magenta and cyan tubes on every control. Chakra Petch titles over Inter.
 */
object NeonTheme : ThemeUi {
    override val mode = ThemeMode.NEON
    override val kitTheme = KitThemeMode.NEON
    override val cardCorner: Dp = 16.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.22f

    override val colors = NmColors(
        isDark = true,
        background = Nn.Night,
        surface = Nn.Card,
        surfaceHigh = Nn.Raised,
        textPrimary = Nn.White,
        textSecondary = Nn.Muted,
        textTertiary = Nn.Faint,
        accent = Nn.Magenta,
        onAccent = Color.White,
        divider = Nn.Line,
        inverse = Nn.Magenta,
        onInverse = Color.White,
        accent2 = Nn.Cyan,
        accent3 = Nn.Violet,
    )

    private val Display = FontFamily(
        Font(com.centimusic.player.R.font.chakra_petch_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.chakra_petch_bold, FontWeight.Bold),
    )
    private val Inter = FontFamily(
        Font(com.centimusic.player.R.font.inter_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.inter_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.inter_semibold, FontWeight.SemiBold),
    )
    private val tube = Shadow(Nn.Magenta.copy(alpha = 0.85f), Offset.Zero, 18f)
    override val type = NmType(
        hero = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp, shadow = tube),
        screenTitle = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, shadow = tube),
        trackTitle = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp, shadow = tube),
        brand = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = 0.02.em),
        sectionTitle = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp),
        dotCaption = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.2.em),
        title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
        body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.04.em),
        caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
    )

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawNeonScene(size.width * 0.5f, size.height * 0.84f, size.width * 0.16f, t = 0f, stars = 50, sun = false)
            // Night wash so lists stay readable.
            drawRect(Nn.Night.copy(alpha = 0.6f))
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(
            modifier
                .fillMaxWidth()
                .background(Nn.Night.copy(alpha = 0.94f))
                .drawBehind {
                    drawLine(Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Violet, Nn.Cyan)), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.5f * density)
                    drawLine(Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Violet, Nn.Cyan)), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 6f * density, alpha = 0.15f)
                }
                .navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().height(62.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Nn.Cyan else Nn.Faint, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            // Selected icon sits in a soft cyan glow.
                            if (selected) Box(Modifier.size(34.dp).background(Brush.radialGradient(listOf(Nn.Cyan.copy(alpha = 0.3f), Color.Transparent)), CircleShape))
                            Icon(tab.icon, null, tint = tint, modifier = Modifier.size(21.dp))
                        }
                        Text(tab.label.uppercase(), style = type.dotCaption.copy(fontSize = 9.sp, letterSpacing = 0.15.em), color = tint)
                        Spacer(Modifier.height(3.dp))
                        Box(
                            Modifier.size(width = 16.dp, height = 2.dp).clip(RoundedCornerShape(1.dp))
                                .background(if (selected) Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Cyan)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))),
                        )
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
        Box(modifier.fillMaxWidth().clipToBounds().height(if (compact) 250.dp else 290.dp)) {
            Box(Modifier.fillMaxSize().fadeBottom(64.dp)) {
                // Sunset over a scrolling grid; the sun glows brighter with the music.
                Canvas(Modifier.heroScene(if (compact) 300.dp else 360.dp)) {
                    val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                    drawNeonScene(size.width * 0.72f, size.height * 0.5f, size.width * (0.2f + 0.01f * level), t = clock.phase, level = level)
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Nn.Night.copy(alpha = 0.7f)), startY = size.height * 0.5f, endY = size.height))
                }
            }
            HeroHeader(onSettings, tint = Nn.White) {
                HeroTitle(
                    mascot = { Mascot { neonCassetteMascot(it) } },
                    title = { HeroBrand("CentiMusic", base = Nn.White, accent = Nn.Cyan, style = type.brand, accents = listOf(Nn.Magenta, Nn.Violet, Nn.Cyan)) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(
                    lines.first().trimEnd(','),
                    style = type.hero.copy(fontSize = if (compact) 30.sp else 34.sp, lineHeight = if (compact) 36.sp else 40.sp),
                    color = Nn.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                val name = lines.drop(1).joinToString(" ")
                Text(
                    buildAnnotatedString {
                        if (name.isNotBlank()) append("$name · ")
                        append("Turn up the ")
                        withStyle(SpanStyle(brush = Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Cyan)), fontWeight = FontWeight.SemiBold)) { append("night") }
                    },
                    style = type.bodySmall,
                    color = Nn.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                Box(Modifier.size(width = 54.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Violet, Nn.Cyan))))
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = NeonNowPlaying(model)
}

@Composable
private fun NeonNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(Modifier.fillMaxSize()) {
        // Drawn once: a still backdrop doesn't need redrawing every frame while the cover spins.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawNeonScene(size.width * 0.5f, size.height * 0.88f, size.width * 0.14f, t = 0f, stars = 60, sun = false)
            drawRect(Nn.Night.copy(alpha = 0.45f))
        }
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = Nn.White, title = {
                Text("NOW PLAYING", style = type.dotCaption.copy(fontSize = 16.sp, lineHeight = 20.sp), maxLines = 1, color = Nn.Cyan)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = Nn.Magenta)
            }) {
                LyricsButton(model, tint = Nn.Muted)
                NmIconButton(NmIcons.Queue, "Queue", model.actions.openQueue, tint = Nn.White, iconSize = 20.dp)
                NowPlayingMoreButton(model, tint = Nn.White)
            }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val side = area * NEON_ART
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = NEON_ART,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = Nn.Cyan,
                        accent = Nn.Magenta,
                        restColor = Nn.Magenta,
                        accent2 = Nn.Cyan,
                    )
                    // A glowing tube round the cover.
                    Box(Modifier.size(side * 1.04f).neonBorder(CircleShape, Nn.Magenta, 2.dp))
                    Box(Modifier.size(side).clip(CircleShape)) {
                        NowPlayingArtwork(model, side, Modifier.fillMaxSize(), degreesPerSecond = 6f)
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = Nn.Muted, iconSize = 21.dp)
                AnimatedContent(
                    model.song,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) },
                    contentKey = { it.id },
                    label = "neonTitle",
                    modifier = Modifier.weight(1f),
                ) { s ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        MarqueeText(s.title, style = type.trackTitle.copy(textAlign = TextAlign.Center), color = Nn.White)
                        Spacer(Modifier.height(2.dp))
                        Text(s.artist, style = type.body, color = Nn.Cyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                NmIconButton(
                    if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
                    if (model.isLiked) "Remove from favorites" else "Add to favorites",
                    model.actions.toggleLike,
                    modifier = Modifier.likeBurst(model.isLiked, model.song.id),
                    tint = if (model.isLiked) Nn.Magenta else Nn.Muted,
                    iconSize = 22.dp,
                )
            }
            Spacer(Modifier.height(Spacing.l))
            Column(Modifier.padding(horizontal = 28.dp)) {
                LineSeekBar(
                    model,
                    track = Nn.Line,
                    played = Nn.Magenta,
                    thumb = Color.White,
                    thickness = 3.dp,
                    thumbRadius = 5.dp,
                    playedBrush = Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Violet, Nn.Cyan)),
                    thumbRing = Nn.Cyan.copy(alpha = 0.5f),
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(model.shownPositionMs.formatDuration(), style = type.dotCaption, color = if (model.scrubbing) Nn.Cyan else Nn.Muted)
                    Spacer(Modifier.weight(1f))
                    Text(model.playback.durationMs.formatDuration(), style = type.dotCaption, color = Nn.Muted)
                }
            }
            Spacer(Modifier.height(Spacing.m))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.l),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, tint = if (model.playback.shuffle) Nn.Cyan else Nn.Faint, iconSize = 20.dp)
                NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, tint = Nn.White, iconSize = 26.dp)
                // Play: a gradient disc in a glowing cyan tube.
                Box(
                    Modifier
                        .size(68.dp)
                        .springClick(onClick = model.actions.togglePlay)
                        .neonBorder(CircleShape, Nn.Cyan, 1.5.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Nn.Magenta, Nn.Violet))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (model.playback.isPlaying) NmIcons.Pause else NmIcons.Play,
                        if (model.playback.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                NmIconButton(NmIcons.Next, "Next track", model.actions.next, tint = Nn.White, iconSize = 26.dp, enabled = model.playback.hasNext)
                NmIconButton(
                    if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat,
                    model.repeatLabel,
                    model.actions.cycleRepeat,
                    tint = if (model.repeatOn) Nn.Cyan else Nn.Faint,
                    iconSize = 20.dp,
                )
            }
            Spacer(Modifier.height(Spacing.m))
            if (!isWideScreen) BandBars(model.pulse, Modifier.padding(horizontal = Spacing.gutter).height(30.dp), bars = 40, mirrored = true, rest = Nn.Line) { f ->
                androidx.compose.ui.graphics.lerp(Nn.Cyan, Nn.Magenta, f)
            }
            Spacer(Modifier.height(Spacing.s))
            NeonUpNext(model)
        }
    }
}

/** The next song on a dark card with a glowing violet edge; tap to open the queue. */
@Composable
private fun NeonUpNext(model: NowPlayingModel) {
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.s)
            .neonBorder(shape, Nn.Violet, 1.dp, 0.8f)
            .clip(shape)
            .background(Nn.Card.copy(alpha = 0.9f))
            .springClick(onClick = model.actions.openQueue)
            .padding(horizontal = Spacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.centimusic.player.ui.components.Artwork(next, Modifier.size(34.dp), corner = 8.dp, sizeHint = 48.dp)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text("UP NEXT", style = NmTheme.type.dotCaption.copy(fontSize = 9.sp), color = Nn.Cyan)
            Text("${next.title}  ·  ${next.artist}", style = NmTheme.type.bodySmall, color = Nn.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(NmIcons.Queue, null, tint = Nn.Muted, modifier = Modifier.size(18.dp))
    }
}

private const val NEON_ART = 0.68f
