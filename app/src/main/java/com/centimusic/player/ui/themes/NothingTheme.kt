package com.centimusic.player.ui.themes

import com.centimusic.player.ui.player.LyricsButton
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
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.centimusic.player.ui.player.SpectrumFooter
import com.centimusic.player.ui.player.NowPlayingMoreButton
import com.centimusic.player.ui.player.nowPlayingGestures
import com.centimusic.player.ui.pulse.PulseHalo
import com.centimusic.player.ui.pulse.PulseMode
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.theme.DefaultNmType
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.NmType
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.ThemeUi
import com.centi.kit.look.ThemeMode as KitThemeMode
import com.centi.kit.theme.CentiFont

/** Nothing Dark: pure black, white type and one red light. */
val NothingDarkTheme: ThemeUi = NothingTheme(dark = true)

/** Nothing Light: the same language in ink on clean white paper. */
val NothingLightTheme: ThemeUi = NothingTheme(dark = false)

/**
 * The Nothing themes: monochrome, plain paper, clean Inter type with the dot-matrix Doto saved for
 * the big greeting, flat black/white controls and a single red accent. Dark and Light differ only
 * in their ink and paper.
 */
private class NothingTheme(private val dark: Boolean) : ThemeUi {
    override val mode = if (dark) ThemeMode.NOTHING_DARK else ThemeMode.NOTHING_LIGHT
    override val kitTheme = if (dark) KitThemeMode.NOTHING_DARK else KitThemeMode.NOTHING_LIGHT
    override val cardCorner: Dp = 14.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.18f

    val ink = if (dark) Nd.White else Nl.Ink
    val paper = if (dark) Nd.Black else Nl.Paper
    val red = if (dark) Nd.Red else Nl.Red
    val muted = if (dark) Nd.Muted else Nl.Muted
    val line = if (dark) Nd.Line else Nl.Line
    val card = if (dark) Nd.Card else Nl.Card

    override val colors = NmColors(
        isDark = dark,
        background = paper,
        surface = card,
        surfaceHigh = if (dark) Nd.Raised else Nl.Raised,
        textPrimary = ink,
        textSecondary = muted,
        textTertiary = if (dark) Nd.Faint else Nl.Faint,
        accent = red,
        onAccent = Color.White,
        divider = line,
        inverse = ink,
        onInverse = paper,
        accent2 = red,
        accent3 = red,
    )

    // A getter: NothingType is declared further down this file, so it is not ready yet when the
    // theme objects at the top are built.
    override val type: NmType get() = NothingType.inFont(CentiFont.choice)

    // Plain paper: no dot grid behind the lists, so the content does the talking.
    @Composable
    override fun Backdrop() = Unit

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(
            modifier
                .fillMaxWidth()
                .background(paper.copy(alpha = 0.96f))
                .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1f * density) }
                .navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().height(62.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) ink else muted, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // The red dot sits above the open tab, like a recording light.
                        Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) red else Color.Transparent))
                        Spacer(Modifier.height(4.dp))
                        Icon(tab.icon, null, tint = tint, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(tab.label.uppercase(), style = type.dotCaption.copy(fontSize = 10.sp), color = tint)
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
                // One thin ring off to the right with a level arc and the red dot going round.
                Canvas(Modifier.heroScene(if (compact) 300.dp else 360.dp)) {
                    val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                    drawNothingScene(
                        Offset(size.width * 0.8f, size.height * 0.36f),
                        size.width * 0.13f,
                        ink,
                        red,
                        t = clock.phase,
                        level = level,
                        halftone = !dark,
                    )
                }
            }
            HeroHeader(onSettings, tint = ink) {
                HeroTitle(
                    mascot = { Mascot { nothingMascot(it, ink, red, card) } },
                    title = { HeroBrand("CentiMusic", base = ink, accent = red, style = type.brand) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(
                    lines.first().trimEnd(',').uppercase(),
                    style = type.hero.copy(fontSize = if (compact) 30.sp else 34.sp, lineHeight = if (compact) 36.sp else 40.sp),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(red))
                    Spacer(Modifier.width(Spacing.s))
                    Text(
                        if (lines.size > 1) "${lines.drop(1).joinToString(" ")} · Nothing but music" else "Nothing but music",
                        style = type.bodySmall,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = NothingNowPlaying(model, this)
}

@Composable
private fun NothingNowPlaying(model: NowPlayingModel, t: NothingTheme) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val ink = t.ink
    val red = t.red
    val muted = t.muted
    Box(Modifier.fillMaxSize().background(t.paper)) {
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = ink, title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (model.playback.isPlaying) red else muted))
                    Spacer(Modifier.width(8.dp))
                    Text("Now playing", style = type.sectionTitle.copy(fontSize = 17.sp, lineHeight = 21.sp), maxLines = 1, color = ink)
                }
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = red)
            }) {
                LyricsButton(model, tint = muted)
                NowPlayingMoreButton(model, tint = ink)
            }

            // The cover, its pulse and nothing else.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val side = area * NOTHING_ART
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = NOTHING_ART,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = ink,
                        accent = red,
                        restColor = ink,
                        accent2 = red,
                    )
                    Box(Modifier.size(side).clip(CircleShape).border(1.dp, t.line, CircleShape)) {
                        NowPlayingArtwork(model, side, Modifier.fillMaxSize(), degreesPerSecond = 4f, breathe = false)
                    }
                }
            }

            // Title block, left-aligned like a Nothing widget: track number, title, artist, heart.
            Row(Modifier.fillMaxWidth().padding(start = Spacing.gutter, end = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    model.song,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 4 }) togetherWith (fadeOut() + slideOutVertically { -it / 4 }) },
                    contentKey = { it.id },
                    label = "nothingTitle",
                    modifier = Modifier.weight(1f),
                ) { s ->
                    Column(Modifier.fillMaxWidth()) {
                        if (model.trackLabel.isNotEmpty()) {
                            Text("TRACK ${model.trackLabel}", style = type.dotCaption, color = muted, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                        }
                        MarqueeText(s.title, style = type.trackTitle, color = ink)
                        Text(s.artist, style = type.body.copy(fontSize = 15.sp), color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                NmIconButton(
                    if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
                    if (model.isLiked) "Remove from favorites" else "Add to favorites",
                    model.actions.toggleLike,
                    modifier = Modifier.likeBurst(model.isLiked, model.song.id),
                    tint = if (model.isLiked) red else ink,
                    iconSize = 24.dp,
                )
            }
            Spacer(Modifier.height(Spacing.l))
            Column(Modifier.padding(horizontal = Spacing.gutter)) {
                LineSeekBar(model, track = t.line, played = ink, thumb = red, thickness = 2.dp, thumbRadius = 5.dp)
                Row(Modifier.fillMaxWidth()) {
                    Text(model.shownPositionMs.formatDuration(), style = type.dotCaption, color = if (model.scrubbing) red else muted)
                    Spacer(Modifier.weight(1f))
                    Text(model.playback.durationMs.formatDuration(), style = type.dotCaption, color = muted)
                }
            }
            Spacer(Modifier.height(Spacing.m))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.l),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, tint = if (model.playback.shuffle) red else muted, iconSize = 20.dp)
                NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, tint = ink, iconSize = 26.dp)
                // Flat ink disc: white on black, black on white.
                Box(
                    Modifier.size(72.dp).springClick(onClick = model.actions.togglePlay).clip(CircleShape).background(ink),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (model.playback.isPlaying) NmIcons.Pause else NmIcons.Play,
                        if (model.playback.isPlaying) "Pause" else "Play",
                        tint = t.paper,
                        modifier = Modifier.size(26.dp),
                    )
                }
                NmIconButton(NmIcons.Next, "Next track", model.actions.next, tint = ink, iconSize = 26.dp, enabled = model.playback.hasNext)
                NmIconButton(
                    if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat,
                    model.repeatLabel,
                    model.actions.cycleRepeat,
                    tint = if (model.repeatOn) red else muted,
                    iconSize = 20.dp,
                )
            }
            Spacer(Modifier.height(Spacing.m))
            NothingUpNext(model, t)
            SpectrumFooter(model.pulse)
        }
    }
}

/** One quiet line at the bottom: what's next, the queue and add-to-playlist. */
@Composable
private fun NothingUpNext(model: NowPlayingModel, t: NothingTheme) {
    val next = model.playback.upNext.firstOrNull()?.song
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(t.line, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1f * density) }
            .padding(start = Spacing.gutter, end = Spacing.s, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).clickable(role = Role.Button, onClick = model.actions.openQueue).padding(vertical = 6.dp)) {
            Text("Next", style = NmTheme.type.dotCaption, color = t.red)
            Text(
                next?.let { "${it.title}  ·  ${it.artist}" } ?: "Nothing queued",
                style = NmTheme.type.bodySmall,
                color = if (next != null) t.ink else t.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = t.muted, iconSize = 21.dp)
        NmIconButton(NmIcons.Queue, "Queue", model.actions.openQueue, tint = t.ink, iconSize = 20.dp)
    }
}

/** Inter for everything; the dot-matrix Doto only for the big home greeting. */
private val InterFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(com.centimusic.player.R.font.inter_regular, androidx.compose.ui.text.font.FontWeight.Normal),
    androidx.compose.ui.text.font.Font(com.centimusic.player.R.font.inter_medium, androidx.compose.ui.text.font.FontWeight.Medium),
    androidx.compose.ui.text.font.Font(com.centimusic.player.R.font.inter_semibold, androidx.compose.ui.text.font.FontWeight.SemiBold),
)

private val NothingType: NmType = run {
    val semi = androidx.compose.ui.text.font.FontWeight.SemiBold
    val med = androidx.compose.ui.text.font.FontWeight.Medium
    val em = 0.08.em
    DefaultNmType.copy(
        screenTitle = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = semi, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
        trackTitle = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = semi, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp),
        brand = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = semi, fontSize = 19.sp, lineHeight = 22.sp),
        sectionTitle = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = semi, fontSize = 18.sp, lineHeight = 22.sp),
        dotCaption = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = med, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = em),
        title = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp),
        body = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
        label = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = med, fontSize = 13.sp, lineHeight = 16.sp),
        caption = androidx.compose.ui.text.TextStyle(fontFamily = InterFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
    )
}

private const val NOTHING_ART = 0.72f
