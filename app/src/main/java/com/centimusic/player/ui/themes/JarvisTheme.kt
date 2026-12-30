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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.Font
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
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
import com.centimusic.player.playback.OutputKind
import com.centimusic.player.ui.components.HeroOrb
import com.centimusic.player.ui.components.MarqueeText
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.components.rememberEmissionClock
import com.centimusic.player.ui.components.rememberHaptics
import com.centimusic.player.ui.player.HudButton
import com.centimusic.player.ui.player.HudPlayButton
import com.centimusic.player.ui.player.NeonSeekBar
import com.centimusic.player.ui.player.NowPlayingArtwork
import com.centimusic.player.ui.player.NowPlayingModel
import com.centimusic.player.ui.player.NowPlayingMoreButton
import com.centimusic.player.ui.player.VolumeControl
import com.centimusic.player.ui.player.SpectrumFooter
import com.centimusic.player.ui.player.nowPlayingGestures
import com.centimusic.player.ui.pulse.PulseHalo
import com.centimusic.player.ui.pulse.PulseMode
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.NmType
import com.centimusic.player.ui.theme.SansFamily
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.ThemeUi
import com.centi.kit.components.DockItem
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * JARVIS: an advanced AI entertainment system. Pure black, red and orange neon, monospaced
 * readouts, mechanical rings and a reactor around the artwork.
 */
object JarvisTheme : ThemeUi {
    override val mode = ThemeMode.JARVIS
    override val kitTheme = KitThemeMode.IRON_MAN
    override val cardCorner: Dp = 18.dp
    override fun thumbCorner(size: Dp): Dp = size / 2

    val Red = Color(0xFFFF2438)
    /** Second red: a lighter, hotter red for highlights and gradients (JARVIS is red only). */
    val Orange = Color(0xFFFF5A64)

    override val colors = NmColors(
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF0E0A0A),
        surfaceHigh = Color(0xFF1B1212),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFA3A3A3),
        textTertiary = Color(0xFF7D7D7D),
        accent = Red,
        onAccent = Color.White,
        divider = Color(0xFF2B1D1D),
        inverse = Color(0xFFFFFFFF),
        onInverse = Color(0xFF000000),
        accent2 = Orange,
        accent3 = Red,
    )

    /** Chakra Petch for display text, Share Tech Mono for readouts (both bundled, OFL). */
    private val Display = FontFamily(
        Font(com.centimusic.player.R.font.chakra_petch_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.chakra_petch_bold, FontWeight.Bold),
    )
    private val Readout = FontFamily(Font(com.centimusic.player.R.font.share_tech_mono, FontWeight.Normal))
    private val Mono = Display
    override val type: NmType by NmType(
        hero = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = 0.08.em),
        screenTitle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = 0.12.em),
        trackTitle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = 0.06.em),
        brand = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp, letterSpacing = 0.2.em),
        sectionTitle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.14.em),
        dotCaption = TextStyle(fontFamily = Readout, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.18.em),
        title = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp),
        body = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.em),
        caption = TextStyle(fontFamily = Readout, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.04.em),
    )

    @Composable
    override fun Backdrop() {
        // CentiSuite armour plates with faint red seams, plus a slow scan grid.
        com.centi.kit.components.SuiteBackdrop(moving = false)
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        com.centi.kit.components.Dock(modifier) {
            AppTabs.forEach { tab ->
                val selected = tab.route == selectedTab
                DockItem(
                    tab.label.uppercase(),
                    selected = selected,
                    onClick = {
                        if (!selected) haptics.tick()
                        onSelect(tab.route)
                    },
                ) { tint -> Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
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
                HeroOrb(Modifier.heroScene(if (compact) 320.dp else 460.dp), clock = clock, level = { if (pulse.mode == PulseMode.LIVE) pulse.level else 0f })
            }
            HeroHeader(onSettings) {
                HeroTitle(
                    mascot = { DancingRobot(RobotColors(body = Color(0xFF2A2A2E), panel = Color.Black, outline = colors.textSecondary, eye = colors.accent, light = colors.accent)) },
                    title = { HeroBrand("CENTIMUSIC", base = colors.textPrimary, accent = colors.accent, style = type.brand, fontSize = 23f) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text("// SYSTEM ONLINE", style = type.dotCaption, color = colors.accent2)
                Spacer(Modifier.height(Spacing.s))
                Text(
                    lines.first().trimEnd(',').uppercase(),
                    style = type.hero.copy(fontSize = if (compact) 26.sp else 30.sp, lineHeight = if (compact) 32.sp else 36.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    (if (lines.size > 1) "${lines.drop(1).joinToString(" ")} · music systems ready" else "Music systems ready").uppercase(),
                    style = type.dotCaption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.l))
                Box(Modifier.size(width = 56.dp, height = 3.dp).background(Brush.horizontalGradient(listOf(colors.accent, colors.accent2))))
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = JarvisNowPlaying(model)
}

@Composable
private fun JarvisNowPlaying(model: NowPlayingModel) {
    val colors = NmTheme.colors
    val wide = isWideScreen
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val song = model.song
    val art = rememberArtColors(song, colors.accent)
    val readout = rememberAudioReadout(model.pulse, model.playback.isPlaying, song.id)
    val details = com.centimusic.player.ui.player.rememberFileDetails(song)
    // Boot-up: the reactor powers on when Now Playing opens; a scan line sweeps each new cover.
    val boot = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (model.motion.enabled) 0f else 1f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { boot.animateTo(1f, androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    val scan = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(song.id) {
        if (!model.motion.enabled) return@LaunchedEffect
        scan.snapTo(0f)
        scan.animateTo(1f, androidx.compose.animation.core.tween(950, easing = androidx.compose.animation.core.LinearEasing))
    }
    PlayerColumn(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .drawBehind {
                val c = Offset(size.width / 2f, size.height * 0.34f)
                drawRect(
                    Brush.radialGradient(
                        0f to colors.accent.copy(alpha = 0.14f),
                        0.5f to colors.accent2.copy(alpha = 0.03f),
                        1f to Color.Transparent,
                        center = c,
                        radius = size.width * 0.85f,
                    ),
                )
            }
            .screenInsets(),
    ) {
        NowPlayingTopBar(model, closeTint = NmTheme.colors.textPrimary, title = {
            Text("[ NOW PLAYING ]", style = type.dotCaption.copy(fontSize = 16.sp, lineHeight = 20.sp), maxLines = 1, color = colors.textSecondary)
            val sub = model.status.ifEmpty { if (model.trackLabel.isNotEmpty()) "TRK ${model.trackLabel}" else "" }
            if (sub.isNotEmpty()) Text(
            sub,
            style = type.caption,
            color = colors.accent,
            maxLines = 1,
            )
        }) {
            LyricsButton(model, tint = colors.textSecondary)
            NmIconButton(NmIcons.Pulse, "Visualizer", model.actions.visualizer, tint = colors.accent)
            NowPlayingMoreButton(model)
        }

        // The reactor: visualizer, circular progress ring and the turning cover in the middle.
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(Spacing.s)
                .nowPlayingGestures(model, scope) { haptics.gesture() },
            contentAlignment = Alignment.Center,
        ) {
            val area = minOf(maxWidth, maxHeight)
            val side = area * JARVIS_ART
            // Live readouts in the four corners: real file and audio values.
            HudReadout("SRC", listOfNotNull(details?.format, details?.bitrate).joinToString(" · ").ifEmpty { "…" }, Modifier.align(Alignment.TopStart))
            HudReadout("LVL", readout.dbfs?.let { "$it dBFS" } ?: "-- dBFS", Modifier.align(Alignment.TopEnd), end = true)
            HudReadout("TEMPO", readout.bpm?.let { "≈ $it BPM" } ?: "-- BPM", Modifier.align(Alignment.BottomStart))
            HudReadout("RATE", details?.sampleRate ?: "…", Modifier.align(Alignment.BottomEnd), end = true)
            Box(
                Modifier.size(area).graphicsLayer {
                    val b = boot.value
                    alpha = b
                    scaleX = 0.84f + 0.16f * b
                    scaleY = 0.84f + 0.16f * b
                    rotationZ = (1f - b) * -30f
                },
                contentAlignment = Alignment.Center,
            ) {
                // The cover's own colour glows softly behind it; the HUD itself stays red.
                Canvas(Modifier.size(side * 1.5f)) {
                    drawCircle(Brush.radialGradient(listOf(art.vibrant.copy(alpha = 0.28f), Color.Transparent)))
                }
                PulseHalo(
                    pulse = model.pulse,
                    artworkFraction = JARVIS_ART,
                    timeSec = { model.motion.phase },
                    modifier = Modifier.fillMaxSize(),
                    dotColor = colors.textPrimary,
                    accent = colors.accent,
                    restColor = colors.textPrimary,
                    accent2 = colors.accent2,
                )
                // Circular progress indicator just outside the cover.
                Canvas(Modifier.size(side * 1.07f)) {
                    val w = 2.5f * density
                    val r = size.minDimension / 2f - w
                    drawCircle(colors.divider, radius = r, style = Stroke(width = w))
                    drawArc(
                        Brush.sweepGradient(listOf(colors.accent2, colors.accent, colors.accent2)),
                        startAngle = -90f,
                        sweepAngle = 360f * model.progress,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2, r * 2),
                        style = Stroke(width = w, cap = StrokeCap.Round),
                    )
                }
                NowPlayingArtwork(model, side, Modifier.size(side))
                // Scan line across the new cover.
                Canvas(Modifier.size(side).clip(CircleShape)) {
                    val p = scan.value
                    if (p >= 1f) return@Canvas
                    val y = size.height * p
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Transparent, colors.accent.copy(alpha = 0.28f)), startY = y - size.height * 0.25f, endY = y),
                        topLeft = Offset(0f, y - size.height * 0.25f),
                        size = Size(size.width, size.height * 0.25f),
                    )
                    drawLine(colors.textPrimary, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f * density, alpha = 0.9f)
                    drawLine(colors.accent, Offset(0f, y), Offset(size.width, y), strokeWidth = 5f * density, alpha = 0.35f)
                }
                // Spindle: a black core with a red rim.
                Box(
                    Modifier.size(side * 0.13f).clip(CircleShape).background(colors.background.copy(alpha = 0.85f)).border(1.5.dp, colors.accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(side * 0.03f).clip(CircleShape).background(colors.accent2)) }
            }
        }

        Column(Modifier.padding(horizontal = 24.dp)) {
            // HUD-style song information: corner brackets around title and artist, the same width
            // as the analyzer below it.
            Box(
                Modifier
                    .fillMaxWidth()
                    .hudBrackets(colors.accent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Column {
                    MarqueeText(song.title.uppercase(), style = type.trackTitle, color = colors.textPrimary)
                    Text(song.artist, style = type.title, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(Spacing.s))
            NeonSeekBar(model.positionMs, model.playback.durationMs, model.playback.isPlaying, model.actions.seek, onScrub = model.actions.scrub)
            Row(Modifier.fillMaxWidth()) {
                Text(model.shownPositionMs.formatDuration(), style = type.dotCaption, color = if (model.scrubbing) colors.accent else colors.textSecondary)
                Spacer(Modifier.weight(1f))
                Text(model.playback.durationMs.formatDuration(), style = type.dotCaption, color = colors.textSecondary)
            }
            Spacer(Modifier.height(Spacing.s))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                HudButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, active = model.playback.shuffle, size = 44.dp, iconSize = 20.dp)
                HudButton(NmIcons.Previous, "Previous track", model.actions.previous, size = 54.dp, iconSize = 24.dp)
                HudPlayButton(model.playback.isPlaying, model.pulse, { model.motion.phase }, onClick = model.actions.togglePlay)
                HudButton(NmIcons.Next, "Next track", model.actions.next, enabled = model.playback.hasNext, size = 54.dp, iconSize = 24.dp)
                HudButton(if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat, model.repeatLabel, model.actions.cycleRepeat, active = model.repeatOn, size = 44.dp, iconSize = 20.dp)
            }
            // On its side the phone's own volume keys do this job.
            if (!wide) VolumeControl()
            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.xs, bottom = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                HudButton(
                    if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
                    if (model.isLiked) "Remove from Liked Songs" else "Add to Liked Songs",
                    model.actions.toggleLike,
                    modifier = Modifier.likeBurst(model.isLiked, model.song.id),
                    active = model.isLiked,
                    size = 40.dp,
                    iconSize = 18.dp,
                )
                HudButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, size = 40.dp, iconSize = 18.dp)
                Row(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, colors.divider, RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClick = model.actions.outputSettings)
                        .padding(horizontal = Spacing.m),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(outputIcon(model.output.kind), null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(Spacing.s))
                    Text(model.output.name.uppercase(), style = type.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
                HudButton(NmIcons.Queue, "Queue", model.actions.openQueue, size = 40.dp, iconSize = 18.dp)
                HudButton(NmIcons.MoreHorizontal, "Song options", model.actions.songOptions, size = 40.dp, iconSize = 18.dp)
            }
            SpectrumFooter(model.pulse)
        }
    }
}

/** Corner brackets drawn around a box: the JARVIS readout frame. */
fun Modifier.hudBrackets(color: Color, length: Dp = 12.dp): Modifier = this.drawBehind {
    val w = 1.5.dp.toPx()
    val l = length.toPx()
    val pts = listOf(Offset(0f, 0f) to Offset(1f, 1f), Offset(size.width, 0f) to Offset(-1f, 1f), Offset(0f, size.height) to Offset(1f, -1f), Offset(size.width, size.height) to Offset(-1f, -1f))
    pts.forEach { (p, d) ->
        drawLine(color, p, Offset(p.x + d.x * l, p.y), strokeWidth = w)
        drawLine(color, p, Offset(p.x, p.y + d.y * l), strokeWidth = w)
    }
}

fun outputIcon(kind: OutputKind) = when (kind) {
    OutputKind.BLUETOOTH -> NmIcons.Bluetooth
    OutputKind.WIRED, OutputKind.USB -> NmIcons.Headphones
    else -> NmIcons.Phone
}

private const val JARVIS_ART = 0.66f

/** A small HUD readout: an accent label over a value, for the corners of the reactor. */
@Composable
private fun HudReadout(label: String, value: String, modifier: Modifier, end: Boolean = false) {
    val colors = NmTheme.colors
    Column(modifier.padding(4.dp), horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
        Text(label, style = NmTheme.type.caption.copy(fontSize = 10.sp, letterSpacing = 0.2.em), color = colors.accent)
        Text(value, style = NmTheme.type.caption, color = colors.textSecondary, maxLines = 1)
    }
}
