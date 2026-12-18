package com.centimusic.player.ui.themes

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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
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
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * Reggae: a night-time roots session. Deep black and forest green under a tropical sunset, palm
 * silhouettes, red-yellow-green neon rings and edges, vinyl, and tricolour frequency bars, in
 * Poppins. Shared pieces live in ReggaeKit.kt and ReggaeScreens.kt.
 */
object ReggaeTheme : ThemeUi {
    override val mode = ThemeMode.REGGAE
    override val kitTheme = KitThemeMode.NOTHING_DARK
    override val cardCorner: Dp = 14.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.22f

    val Red = Rg.Red
    val Gold = Rg.Yellow
    val Green = Rg.Green
    val Orange = Rg.Orange
    val tri = Rg.tri

    override val colors = NmColors(
        isDark = true,
        background = Rg.Black,
        surface = Rg.Card,
        surfaceHigh = Rg.CardHigh,
        textPrimary = Rg.White,
        textSecondary = Rg.Muted,
        textTertiary = Color(0xFF6F7D72),
        accent = Rg.Yellow,
        onAccent = Rg.Black,
        divider = Color(0xFF1E3323),
        inverse = Rg.White,
        onInverse = Rg.Black,
        accent2 = Rg.Green,
        accent3 = Rg.Red,
    )

    private val Poppins = FontFamily(
        Font(com.centimusic.player.R.font.poppins_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.poppins_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.poppins_semibold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.poppins_bold, FontWeight.Bold),
    )
    override val type = NmType(
        hero = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp),
        screenTitle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
        trackTitle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 31.sp),
        brand = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 24.sp),
        sectionTitle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
        dotCaption = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.08.em),
        title = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
        body = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
        caption = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    )

    @Composable
    override fun Backdrop() {
        // Black into forest green, a sunset glowing in the top corner, palms along the bottom.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawReggaeScene(Offset(size.width * 0.95f, size.height * 0.02f), size.width * 0.95f)
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(
            modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xF20B110C), Color(0xFF060806))))
                .drawBehind { drawLine(tricolor(endX = size.width), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.5f * density, alpha = 0.8f) }
                .navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Rg.Yellow else Rg.Muted, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (selected) {
                                Canvas(Modifier.size(34.dp)) {
                                    drawCircle(Brush.radialGradient(listOf(Rg.Yellow.copy(alpha = 0.28f), Color.Transparent)), radius = size.minDimension / 2f)
                                }
                            }
                            Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp))
                        }
                        Text(tab.label, style = type.dotCaption.copy(letterSpacing = 0.02.em), color = tint)
                    }
                }
            }
        }
    }

    @Composable
    override fun HomeHero(compact: Boolean, greeting: String, onSettings: () -> Unit, modifier: Modifier) {
        val container = LocalAppContainer.current
        val playback by container.player.state.collectAsStateWithLifecycle()
        val clock = rememberEmissionClock(playing = playback.isPlaying)
        val pulse = rememberArtworkPulse(playing = playback.isPlaying, trackKey = playback.current?.id)
        Box(modifier.fillMaxWidth().clipToBounds().height(if (compact) 250.dp else 290.dp)) {
            val record = if (compact) 220.dp else 270.dp
            val oldHeight = if (compact) 300.dp else 380.dp
            Box(Modifier.fillMaxSize().fadeBottom(56.dp)) {
            // A record turning in the sunset, ringed red-yellow-green, half off the right edge.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = record * 0.3f, y = (oldHeight - record) / 2 + record * 0.06f)
                    .size(record),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                    val r = size.minDimension / 2f
                    drawSunset(center, r * 1.5f, 0.8f)
                    for (k in 0 until 3) {
                        val rr = r * (0.98f + 0.06f * k + 0.03f * level)
                        drawArc(tri[k], clock.phase * 30f + k * 120f, 100f, false, Offset(center.x - rr, center.y - rr), Size(rr * 2, rr * 2), alpha = 0.25f, style = Stroke(width = 8f * density, cap = StrokeCap.Round))
                        drawArc(tri[k], clock.phase * 30f + k * 120f, 100f, false, Offset(center.x - rr, center.y - rr), Size(rr * 2, rr * 2), style = Stroke(width = 2.5f * density, cap = StrokeCap.Round))
                    }
                }
                Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = clock.phase * 90f }) {
                    val r = size.minDimension / 2f * 0.92f
                    drawCircle(Color(0xFF050605), radius = r)
                    var g = r * 0.42f
                    while (g < r * 0.97f) { drawCircle(Color.White, radius = g, alpha = 0.06f, style = Stroke(width = 0.8f * density)); g += 4f * density }
                    drawArc(Color.White, -20f, 30f, false, Offset(center.x - r * 0.7f, center.y - r * 0.7f), Size(r * 1.4f, r * 1.4f), alpha = 0.08f, style = Stroke(width = r * 0.5f))
                    for (k in 0 until 3) drawArc(tri[k], k * 120f, 120f, true, Offset(center.x - r * 0.36f, center.y - r * 0.36f), Size(r * 0.72f, r * 0.72f))
                    drawCircle(Color(0xFF050605), radius = r * 0.05f)
                }
            }
            }
            HeroHeader(onSettings) {
                HeroTitle(
                    mascot = { Mascot { reggaeDrumMascot(it, Rg.tri) } },
                    title = { HeroBrand("CentiMusic", base = Rg.White, accent = Rg.Yellow, style = type.brand, accents = Rg.tri) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text("ROOTS · DUB · CULTURE", style = type.dotCaption, color = Rg.Yellow)
                Spacer(Modifier.height(Spacing.s))
                Text(
                    lines.first().trimEnd(','),
                    style = type.hero.copy(fontSize = if (compact) 30.sp else 34.sp, lineHeight = if (compact) 36.sp else 40.sp),
                    color = Rg.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    buildAnnotatedString {
                        if (lines.size > 1) append("${lines.drop(1).joinToString(" ")} · ")
                        append("Feel the ")
                        withStyle(SpanStyle(brush = Brush.horizontalGradient(Rg.tri))) { append("vibe") }
                    },
                    style = type.body,
                    color = Rg.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.m))
                Box(Modifier.width(84.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(tricolor()))
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = ReggaeNowPlaying(model)
}

/** Red, yellow and green bands side by side. */
@Composable
fun TriStripe(modifier: Modifier) {
    Row(modifier) { ReggaeTheme.tri.forEach { Box(Modifier.weight(1f).fillMaxSize().background(it)) } }
}

// ---------------------------------------------------------------------------------------------
// Now Playing
// ---------------------------------------------------------------------------------------------

@Composable
private fun ReggaeNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val art = rememberArtColors(model.song, Rg.Orange)
    Box(Modifier.fillMaxSize()) {
        // The scene, with the sunset sinking behind the artwork.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawReggaeScene(Offset(size.width * 0.5f, size.height * 0.36f), size.width * 0.9f)
        }
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.ChevronDown, "Close player", model.actions.close)
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    ReggaeMark(20.dp)
                    Spacer(Modifier.width(Spacing.s))
                    Text("CentiMusic", style = type.brand.copy(fontSize = 17.sp), color = Rg.White)
                }
                NmIconButton(NmIcons.Queue, "Queue", model.actions.openQueue, tint = Rg.Yellow, iconSize = 22.dp)
                NowPlayingMoreButton(model)
            }
            if (model.status.isNotEmpty()) {
                Text(model.status, style = type.caption, color = Rg.Orange, modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            // Artwork: the cover as a turning record, the Reggae Pulse around it, three neon rings.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val halo = minOf(maxWidth, maxHeight)
                val disc = halo * REGGAE_DISC
                Box(Modifier.size(halo), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Brush.radialGradient(listOf(art.vibrant.copy(alpha = 0.28f), Color.Transparent), radius = size.minDimension * 0.5f), radius = size.minDimension * 0.5f)
                    }
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = REGGAE_DISC,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = Rg.White,
                        accent = Rg.Yellow,
                        restColor = Rg.White,
                        accent2 = Rg.Green,
                    )
                    // Animated red, yellow and green outer rings, swelling with the bass.
                    Canvas(Modifier.size(disc * 1.1f)) {
                        val r = size.minDimension / 2f - 4f * density
                        val bands = model.pulse.bands
                        val bass = (if (bands.size > 3) (bands[0] + bands[1] + bands[2]) / 3f else 0f) * model.pulse.activity
                        val spin = if (model.motion.enabled) model.motion.phase * 24f else 0f
                        for (k in 0 until 3) {
                            val start = spin + k * 120f
                            val box = Offset(center.x - r, center.y - r)
                            drawArc(tri(k), start, 104f, false, box, Size(r * 2, r * 2), alpha = 0.22f, style = Stroke(width = (9f + 8f * bass) * density, cap = StrokeCap.Round))
                            drawArc(tri(k), start, 104f, false, box, Size(r * 2, r * 2), style = Stroke(width = (2.5f + 1.5f * bass) * density, cap = StrokeCap.Round))
                        }
                    }
                    // The record: grooved vinyl rim around the cover.
                    Canvas(Modifier.size(disc).graphicsLayer { scaleX = model.cardScale; scaleY = model.cardScale }) {
                        val r = size.minDimension / 2f
                        drawCircle(Color(0xFF050605), radius = r)
                        var g = r * 0.84f
                        while (g < r * 0.98f) {
                            drawCircle(Color.White, radius = g, alpha = 0.08f, style = Stroke(width = 0.7f * density))
                            g += 2.4f * density
                        }
                    }
                    Box(Modifier.size(disc * 0.82f).clip(CircleShape)) {
                        NowPlayingArtwork(model, disc * 0.82f, Modifier.fillMaxSize(), rotate = true, degreesPerSecond = 10f, breathe = false)
                    }
                    Canvas(Modifier.size(disc * 0.82f)) {
                        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.35f)), radius = size.minDimension / 2f))
                    }
                }
            }

            // Title, artist, favourite and add-to-playlist.
            Row(Modifier.fillMaxWidth().padding(start = Spacing.gutter, end = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    model.song,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) },
                    contentKey = { it.id },
                    label = "reggaeTitle",
                    modifier = Modifier.weight(1f),
                ) { s ->
                    Column(Modifier.fillMaxWidth()) {
                        MarqueeText(s.title, style = type.trackTitle, color = Rg.White)
                        Text(s.artist, style = type.body, color = Rg.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = Rg.White, iconSize = 22.dp)
                NmIconButton(
                    if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
                    if (model.isLiked) "Remove from favorites" else "Add to favorites",
                    model.actions.toggleLike,
                    tint = if (model.isLiked) Rg.Red else Rg.White,
                    iconSize = 26.dp,
                )
            }
            Spacer(Modifier.height(Spacing.s))
            Column(Modifier.padding(horizontal = Spacing.gutter)) {
                LineSeekBar(
                    model,
                    track = Color(0x33FFFFFF),
                    played = Rg.Yellow,
                    thumb = Rg.Yellow,
                    thickness = 4.dp,
                    thumbRadius = 7.dp,
                    playedBrush = Brush.horizontalGradient(listOf(Rg.Red, Rg.Orange, Rg.Yellow)),
                    thumbRing = Rg.Black,
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(model.shownPositionMs.formatDuration(), style = type.caption, color = if (model.scrubbing) Rg.Yellow else Rg.Muted)
                    Spacer(Modifier.weight(1f))
                    Text(model.playback.durationMs.formatDuration(), style = type.caption, color = Rg.Muted)
                }
            }
            Spacer(Modifier.height(Spacing.s))
            // Shuffle, previous, play/pause, next, repeat.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.m),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, tint = if (model.playback.shuffle) Rg.Green else Rg.White)
                NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, tint = Rg.White, iconSize = 30.dp)
                ReggaePlayRing(model.playback.isPlaying, model.actions.togglePlay, 78.dp)
                NmIconButton(NmIcons.Next, "Next track", model.actions.next, tint = Rg.White, iconSize = 30.dp, enabled = model.playback.hasNext)
                NmIconButton(
                    if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat,
                    model.repeatLabel,
                    model.actions.cycleRepeat,
                    tint = if (model.repeatOn) Rg.Yellow else Rg.White,
                )
            }
            // Bottom frequency visualizer.
            ReggaeFrequencyBars(model.pulse, Modifier.fillMaxWidth().height(70.dp).padding(horizontal = Spacing.s))
        }
    }
}

private fun tri(k: Int) = Rg.tri[k]

private const val REGGAE_DISC = 0.64f
