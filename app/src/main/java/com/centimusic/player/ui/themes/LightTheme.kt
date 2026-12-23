package com.centimusic.player.ui.themes

import com.centimusic.player.ui.player.LyricsButton
import com.centimusic.player.ui.theme.isWideScreen
import com.centimusic.player.ui.theme.screenInsets
import com.centimusic.player.ui.player.PlayerColumn
import com.centimusic.player.ui.components.likeBurst
import com.centimusic.player.ui.components.DancingRobot
import com.centimusic.player.ui.components.HeroBrand
import com.centimusic.player.ui.components.HeroTitle
import com.centimusic.player.ui.components.Mascot
import com.centimusic.player.ui.components.RobotColors
import com.centimusic.player.ui.components.emoCrowMascot
import com.centimusic.player.ui.components.reggaeDrumMascot
import com.centimusic.player.ui.components.zenDarumaMascot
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.centimusic.player.ui.components.MarqueeText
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
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * Light: Japanese minimalism. Warm white paper, misty mountains under a pale sun, cherry
 * blossoms, a small red seal, thin lines and soft shadows, Playfair titles over Inter. Shared
 * pieces live in ZenKit.kt.
 */
object LightTheme : ThemeUi {
    override val mode = ThemeMode.LIGHT
    override val kitTheme = KitThemeMode.NOTHING_LIGHT
    override val cardCorner: Dp = 16.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.2f

    override val colors = NmColors(
        isDark = false,
        background = Zn.Paper,
        surface = Zn.Card,
        surfaceHigh = Zn.Mist,
        textPrimary = Zn.Ink,
        textSecondary = Zn.Muted,
        textTertiary = Color(0xFF8E8E8E),
        accent = Zn.Sakura,
        onAccent = Color.White,
        divider = Zn.Border,
        inverse = Zn.Ink,
        onInverse = Color.White,
        accent2 = Zn.Blossom,
        accent3 = Zn.Sakura,
    )

    /** Inter for text, Playfair Display for titles (both bundled, OFL). */
    private val Inter = FontFamily(
        Font(com.centimusic.player.R.font.inter_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.inter_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.inter_semibold, FontWeight.SemiBold),
    )
    private val Playfair = FontFamily(
        Font(com.centimusic.player.R.font.playfair_semibold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.playfair_bold, FontWeight.Bold),
    )
    override val type = NmType(
        hero = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 42.sp),
        screenTitle = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
        trackTitle = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.SemiBold, fontSize = 25.sp, lineHeight = 31.sp),
        brand = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp),
        sectionTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp),
        dotCaption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.18.em),
        title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
        body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp),
        caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
    )

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawZenScene(Offset(size.width * 0.22f, size.height * 0.78f), size.width * 0.09f, mountains = true, branch = true, petals = 10, torii = false)
            // Paper wash so lists stay quiet.
            drawRect(Zn.Paper.copy(alpha = 0.45f))
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(
            modifier
                .fillMaxWidth()
                .background(Zn.Card.copy(alpha = 0.96f))
                .drawBehind { drawLine(Zn.Border, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1f * density) }
                .navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().height(62.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Zn.Ink else Color(0xFFA3A3A3), label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(tab.icon, null, tint = tint, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(tab.label, style = type.caption, color = tint)
                        Spacer(Modifier.height(3.dp))
                        // A single sakura dot under the open tab.
                        Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) Zn.Sakura else Color.Transparent))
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
            Box(Modifier.fillMaxSize().fadeBottom(56.dp)) {
            // Mountains and a pale sun, a cherry branch above; a few petals drift while music plays.
            Canvas(Modifier.heroScene(if (compact) 280.dp else 360.dp)) {
                val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                drawZenScene(Offset(size.width * 0.7f, size.height * 0.48f), size.width * (0.12f + 0.005f * level), mountains = true, branch = true, petals = 0)
                for (k in 0 until 8) {
                    val x = size.width * zfrac(k * 0.618f + 0.2f) + sin(clock.phase * 0.8f + k) * 10f * density
                    val y = size.height * zfrac(k * 0.37f + clock.phase * 0.025f)
                    val len = (5f + 2f * (k % 3)) * density
                    rotate(clock.phase * 30f + k * 50f, Offset(x, y)) {
                        drawOval(if (k % 2 == 0) Zn.Blossom else Zn.Pale, topLeft = Offset(x - len / 2f, y - len * 0.3f), size = Size(len, len * 0.6f), alpha = 0.8f)
                    }
                }
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Zn.Paper), startY = size.height * 0.62f, endY = size.height))
            }
            }
            HeroHeader(onSettings) {
                HeroTitle(
                    mascot = { Mascot { zenDarumaMascot(it, Zn.Sakura, Zn.Ink) } },
                    title = { HeroBrand("CentiMusic", base = Zn.Ink, accent = Zn.Sakura, style = type.brand) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(lines.first().trimEnd(','), style = type.hero.copy(fontSize = if (compact) 30.sp else 34.sp, lineHeight = if (compact) 36.sp else 40.sp), color = Zn.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(Spacing.s))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(18.dp).height(1.dp).background(Zn.Sakura))
                    Spacer(Modifier.width(Spacing.s))
                    Text(
                        if (lines.size > 1) "${lines.drop(1).joinToString(" ")} · a quiet moment for music" else "A quiet moment for music",
                        style = type.bodySmall,
                        color = Zn.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = LightNowPlaying(model)
}

private fun zfrac(x: Float) = ((x % 1f) + 1f) % 1f

@Composable
private fun LightNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawZenScene(Offset(size.width * 0.18f, size.height * 0.86f), size.width * 0.07f, mountains = true, branch = false, petals = 8, torii = false)
            // A small cherry branch in the corner, below the top bar and clear of the cover.
            drawSakuraBranch(Offset(size.width * 1.02f, size.height * 0.09f), size.width * 0.38f, 165f, 0.8f)
            drawRect(Zn.Paper.copy(alpha = 0.35f))
        }
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = Zn.Ink, title = {
                Text("NOW PLAYING", style = type.dotCaption.copy(fontSize = 16.sp, lineHeight = 20.sp), maxLines = 1, color = Zn.Muted)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = Zn.Sakura)
            }) {
                LyricsButton(model, tint = Zn.Muted)
                NmIconButton(NmIcons.Queue, "Queue", model.actions.openQueue, tint = Zn.Ink, iconSize = 20.dp)
                NowPlayingMoreButton(model, tint = Zn.Ink)
            }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val side = area * LIGHT_ART
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = LIGHT_ART,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = Zn.Ink,
                        accent = Zn.Sakura,
                        restColor = Zn.Ink,
                        accent2 = Zn.Blossom,
                    )
                    // A white mat round the cover, lifted on a soft shadow.
                    Box(
                        Modifier
                            .size(side * 1.04f)
                            .shadow(24.dp, CircleShape, ambientColor = Color(0x22000000), spotColor = Color(0x33000000))
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                    Box(Modifier.size(side).clip(CircleShape)) {
                        NowPlayingArtwork(model, side, Modifier.fillMaxSize(), degreesPerSecond = 3f, breathe = false)
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = Zn.Muted, iconSize = 21.dp)
                AnimatedContent(
                    model.song,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) },
                    contentKey = { it.id },
                    label = "zenTitle",
                    modifier = Modifier.weight(1f),
                ) { s ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        MarqueeText(s.title, style = type.trackTitle.copy(textAlign = TextAlign.Center), color = Zn.Ink)
                        Spacer(Modifier.height(2.dp))
                        Text(s.artist, style = type.body, color = Zn.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                NmIconButton(
                    if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
                    if (model.isLiked) "Remove from favorites" else "Add to favorites",
                    model.actions.toggleLike,
                    modifier = Modifier.likeBurst(model.isLiked, model.song.id),
                    tint = if (model.isLiked) Zn.Sakura else Zn.Muted,
                    iconSize = 22.dp,
                )
            }
            Spacer(Modifier.height(Spacing.l))
            Column(Modifier.padding(horizontal = 28.dp)) {
                LineSeekBar(model, track = Zn.Border, played = Zn.Ink, thumb = Zn.Sakura, thickness = 2.dp, thumbRadius = 5.dp, thumbRing = Color.White)
                Row(Modifier.fillMaxWidth()) {
                    Text(model.shownPositionMs.formatDuration(), style = type.caption, color = if (model.scrubbing) Zn.Sakura else Zn.Muted)
                    Spacer(Modifier.weight(1f))
                    Text(model.playback.durationMs.formatDuration(), style = type.caption, color = Zn.Muted)
                }
            }
            Spacer(Modifier.height(Spacing.m))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.l),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, tint = if (model.playback.shuffle) Zn.Sakura else Color(0xFFA3A3A3), iconSize = 20.dp)
                NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, tint = Zn.Ink, iconSize = 26.dp)
                ZenPlayButton(model.playback.isPlaying, model.actions.togglePlay, 66.dp)
                NmIconButton(NmIcons.Next, "Next track", model.actions.next, tint = Zn.Ink, iconSize = 26.dp, enabled = model.playback.hasNext)
                NmIconButton(
                    if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat,
                    model.repeatLabel,
                    model.actions.cycleRepeat,
                    tint = if (model.repeatOn) Zn.Sakura else Color(0xFFA3A3A3),
                    iconSize = 20.dp,
                )
            }
            Spacer(Modifier.height(Spacing.s))
            Column(Modifier.padding(horizontal = Spacing.gutter)) {
                if (!isWideScreen) ZenWaveform(model.pulse, Modifier.fillMaxWidth().height(28.dp))
                UpNextStrip(model)
            }
        }
    }
}

/** The next song in the queue on a quiet white card; tap to open the queue. */
@Composable
private fun UpNextStrip(model: NowPlayingModel) {
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = Spacing.xs, bottom = Spacing.s)
            .zenCard(shape, 2.dp)
            .springClick(onClick = model.actions.openQueue)
            .padding(horizontal = Spacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.centimusic.player.ui.components.Artwork(next, Modifier.size(34.dp), corner = 8.dp, sizeHint = 48.dp)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text("UP NEXT", style = NmTheme.type.dotCaption.copy(fontSize = 9.sp), color = Zn.Sakura)
            Text("${next.title}  ·  ${next.artist}", style = NmTheme.type.bodySmall, color = Zn.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(NmIcons.Queue, null, tint = Zn.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Fine paper grain: a fixed scatter of tiny dots (no allocation per frame, drawn once). */
fun Modifier.paperGrain(alpha: Float = 0.05f): Modifier = this.drawBehind {
    var i = 0
    while (i < 900) {
        val x = ((i * 7919) % 1009) / 1009f * size.width
        val y = ((i * 104729) % 997) / 997f * size.height
        drawCircle(Color.Black, radius = (0.5f + ((i * 31) % 7) / 10f) * density, center = Offset(x, y), alpha = alpha * (0.5f + ((i * 13) % 5) / 8f))
        i++
    }
}

private const val LIGHT_ART = 0.7f
