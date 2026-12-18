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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * Dark: Emo / Gothic. Black smoke under a red moon, gothic spires and crows on the horizon,
 * falling petals, glowing red outlines and a faint glitch on titles. Shared pieces live in
 * EmoKit.kt.
 */
object DarkTheme : ThemeUi {
    override val mode = ThemeMode.DARK
    override val kitTheme = KitThemeMode.NOTHING_DARK
    override val cardCorner: Dp = 14.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.16f

    override val colors = NmColors(
        isDark = true,
        background = Em.Black,
        surface = Em.Card,
        surfaceHigh = Color(0xFF1C1C1C),
        textPrimary = Em.White,
        textSecondary = Em.Muted,
        textTertiary = Color(0xFF707070),
        accent = Em.Red,
        onAccent = Color.White,
        divider = Em.Border,
        inverse = Em.White,
        onInverse = Em.Black,
        accent2 = Em.Blood,
        accent3 = Em.Red,
    )

    /** Inter throughout: clean, minimalist type that lets the scenery carry the mood. */
    private val Inter = FontFamily(
        Font(com.centimusic.player.R.font.inter_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.inter_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.inter_semibold, FontWeight.SemiBold),
    )
    override val type = NmType(
        hero = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.02).em),
        screenTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.01).em),
        trackTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.01).em),
        brand = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
        sectionTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
        dotCaption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em),
        title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
        body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp),
        caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
    )

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawEmoScene(Offset(size.width * 0.84f, size.height * 0.09f), size.width * 0.11f, skyline = true, petals = 14)
            // Keep the middle calm for lists.
            drawRect(Em.Black.copy(alpha = 0.35f))
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(
            modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xF00A0A0A), Color(0xFF050505))))
                .drawBehind {
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, Em.Red, Color.Transparent)),
                        Offset(0f, 0f),
                        Offset(size.width, 0f),
                        strokeWidth = 1f * density,
                        alpha = 0.6f,
                    )
                }
                .navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Em.Red else Em.Muted, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (selected) {
                                Canvas(Modifier.size(36.dp)) {
                                    drawCircle(Brush.radialGradient(listOf(Em.Red.copy(alpha = 0.35f), Color.Transparent)), radius = size.minDimension / 2f)
                                }
                            }
                            Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp))
                        }
                        Text(tab.label, style = type.caption.copy(fontWeight = FontWeight.Medium), color = tint)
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
            // The scene: a lone swordsman before the red moon, smoke, crows; petals drift with the music.
            Canvas(Modifier.heroScene(if (compact) 300.dp else 380.dp)) {
                val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                drawEmoScene(
                    Offset(size.width * 0.72f, size.height * 0.4f),
                    size.width * (0.2f + 0.008f * level),
                    skyline = false,
                    petals = 0,
                    figure = true,
                    drift = clock.phase * 0.01f,
                )
                for (k in 0 until 16) {
                    val x = size.width * frac01(k * 0.618f + 0.1f) + sin(clock.phase * 1.3f + k) * 12f * density
                    val y = size.height * frac01(k * 0.37f + clock.phase * (0.04f + 0.02f * (k % 3)))
                    petalAt(Offset(x, y), (5f + 3f * (k % 3)) * density, clock.phase * 50f + k * 40f, if (k % 5 == 0) Em.White else Em.Red, 0.35f + 0.5f * level)
                }
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Em.Black.copy(alpha = 0.9f)), startY = size.height * 0.6f, endY = size.height))
                drawRect(Brush.horizontalGradient(listOf(Em.Black.copy(alpha = 0.55f), Color.Transparent), endX = size.width * 0.6f))
            }
            }
            HeroHeader(onSettings) {
                HeroTitle(
                    mascot = { Mascot { emoCrowMascot(it, Em.Red) } },
                    title = { HeroBrand("CentiMusic", base = Em.White, accent = Em.Red, style = type.brand) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(
                    lines.first().trimEnd(','),
                    style = type.hero.copy(fontSize = if (compact) 30.sp else 34.sp, lineHeight = if (compact) 36.sp else 40.sp, fontWeight = FontWeight.Bold),
                    color = Em.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    if (lines.size > 1) "${lines.drop(1).joinToString(" ")} · Feel the Music… \u266A" else "Feel the Music… \u266A",
                    style = type.body,
                    color = Color(0xFFBDBDBD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = DarkNowPlaying(model)
}

private fun frac01(x: Float) = ((x % 1f) + 1f) % 1f

private fun androidx.compose.ui.graphics.drawscope.DrawScope.petalAt(at: Offset, len: Float, deg: Float, color: Color, alpha: Float) {
    rotate(deg, at) {
        drawOval(color, topLeft = Offset(at.x - len / 2f, at.y - len * 0.28f), size = Size(len, len * 0.56f), alpha = alpha.coerceIn(0f, 1f))
    }
}

@Composable
private fun DarkNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(Modifier.fillMaxSize()) {
        // Grey smoke under a red glow, crows overhead.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0B0B), Color(0xFF130E0F), Color(0xFF0A0707), Em.Black)))
            val c = Offset(size.width * 0.5f, size.height * 0.3f)
            drawSmoke(28, warmAt = c, alpha = 1.1f, drift = model.motion.phase * 0.004f)
            drawCircle(Brush.radialGradient(listOf(Em.Red.copy(alpha = 0.26f), Em.Blood.copy(alpha = 0.12f), Color.Transparent), center = c, radius = size.width * 0.72f), radius = size.width * 0.72f, center = c)
            drawCrow(Offset(size.width * 0.14f, size.height * 0.09f), size.width * 0.035f, Color.Black, 0.9f)
            drawCrow(Offset(size.width * 0.24f, size.height * 0.06f), size.width * 0.022f, Color.Black, 0.85f)
            drawCrow(Offset(size.width * 0.86f, size.height * 0.08f), size.width * 0.028f, Color.Black, 0.85f)
        }
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.ChevronDown, "Close player", model.actions.close)
                EmoMark(18.dp)
                Spacer(Modifier.width(Spacing.s))
                Text("CentiMusic", style = type.brand, color = Em.White, modifier = Modifier.weight(1f))
                NmIconButton(outputIcon(model.output.kind), "Output: ${model.output.name}", model.actions.outputSettings, tint = Em.Muted, iconSize = 20.dp)
                NmIconButton(NmIcons.Queue, "Queue", model.actions.openQueue, tint = Em.White, iconSize = 22.dp)
                NowPlayingMoreButton(model)
            }
            if (model.status.isNotEmpty()) {
                Text(model.status, style = type.caption, color = Em.Red, modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // The cover takes the full width when there's room; the rest goes to the spectrum below.
                val halo = minOf(maxWidth, maxHeight - 300.dp).coerceAtLeast(180.dp)
                val side = halo * DARK_ART
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.fillMaxWidth().height(halo).nowPlayingGestures(model, scope) { haptics.gesture() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(halo), contentAlignment = Alignment.Center) {
                            PulseHalo(
                                pulse = model.pulse,
                                artworkFraction = DARK_ART,
                                timeSec = { model.motion.phase },
                                modifier = Modifier.fillMaxSize(),
                                dotColor = Em.White,
                                accent = Em.Red,
                                restColor = Em.White,
                                accent2 = Em.Blood,
                            )
                            Canvas(Modifier.size(side * 1.05f)) {
                                val r = size.minDimension / 2f - 2f * density
                                val bass = model.pulse.bands.let { b -> if (b.size > 2) (b[0] + b[1] + b[2]) / 3f else 0f } * model.pulse.activity
                                drawCircle(Em.Red, radius = r, alpha = 0.14f + 0.16f * bass, style = Stroke(width = 10f * density))
                                drawCircle(Em.Red, radius = r, alpha = 0.7f + 0.3f * bass, style = Stroke(width = 2f * density))
                            }
                            Box(Modifier.size(side).clip(CircleShape)) {
                                NowPlayingArtwork(model, side, Modifier.fillMaxSize(), degreesPerSecond = 4f)
                            }
                            Canvas(Modifier.size(side)) {
                                drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.4f)), radius = size.minDimension / 2f))
                            }
                        }
                        // Petals and white embers drifting past the cover.
                        Canvas(Modifier.fillMaxSize()) {
                            val t = model.motion.phase
                            val lv = model.pulse.level * model.pulse.activity
                            for (k in 0 until 12) {
                                val x = size.width * frac01(k * 0.618f + 0.07f) + sin(t * 1.1f + k) * 14f * density
                                val y = size.height * frac01(k * 0.41f + t * (0.035f + 0.015f * (k % 3)))
                                if (k % 4 == 0) {
                                    drawCircle(Em.White, radius = 1.4f * density, center = Offset(x, y), alpha = 0.25f + 0.5f * lv)
                                } else {
                                    petalAt(Offset(x, y), (5f + 3f * (k % 3)) * density, t * 45f + k * 37f, Em.Red, 0.3f + 0.55f * lv)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(Spacing.s))
                    // Title and artist centred, add-to-playlist and favourite either side.
                    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                        NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = Em.Muted, iconSize = 22.dp)
                        AnimatedContent(
                            model.song,
                            transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) },
                            contentKey = { it.id },
                            label = "emoTitle",
                            modifier = Modifier.weight(1f),
                        ) { s ->
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                MarqueeText(s.title, style = type.trackTitle.copy(textAlign = TextAlign.Center), color = Em.White)
                                Text(s.artist, style = type.body, color = Em.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        NmIconButton(
                            if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
                            if (model.isLiked) "Remove from favorites" else "Add to favorites",
                            model.actions.toggleLike,
                            tint = Em.Red,
                            iconSize = 26.dp,
                        )
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Column(Modifier.padding(horizontal = Spacing.gutter)) {
                        LineSeekBar(
                            model,
                            track = Color(0xFF3A3A3A),
                            played = Em.Red,
                            thumb = Em.Red,
                            thickness = 3.dp,
                            thumbRadius = 6.dp,
                            playedBrush = Brush.horizontalGradient(listOf(Em.Blood, Em.Red)),
                            thumbRing = Color(0x66FF1744),
                        )
                        Row(Modifier.fillMaxWidth()) {
                            Text(model.shownPositionMs.formatDuration(), style = type.caption, color = if (model.scrubbing) Em.Red else Em.Muted)
                            Spacer(Modifier.weight(1f))
                            Text(model.playback.durationMs.formatDuration(), style = type.caption, color = Em.Muted)
                        }
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.m),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NmIconButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, tint = if (model.playback.shuffle) Em.Red else Em.White)
                        NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, tint = Em.White, iconSize = 28.dp)
                        EmoPlayRing(model.playback.isPlaying, model.actions.togglePlay, 72.dp)
                        NmIconButton(NmIcons.Next, "Next track", model.actions.next, tint = Em.White, iconSize = 28.dp, enabled = model.playback.hasNext)
                        NmIconButton(
                            if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat,
                            model.repeatLabel,
                            model.actions.cycleRepeat,
                            tint = if (model.repeatOn) Em.Red else Em.White,
                        )
                    }
                    // The red spectrum rising out of a dark forest and castle.
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCastle(size.width * 0.8f, size.height, size.height * 0.5f, Color(0xFF060505), 0.95f)
                            drawPineForest(size.height, size.height * 0.55f, Color(0xFF0A0808), 0.95f, salt = 3)
                            drawDeadTree(Offset(size.width * 0.12f, size.height), size.height * 0.9f, Color(0xFF050404), 0.9f)
                        }
                        EmoWaveform(model.pulse, Modifier.fillMaxSize().padding(horizontal = Spacing.s), bars = 52)
                    }
                }
            }
        }
    }
}

private const val DARK_ART = 0.74f
