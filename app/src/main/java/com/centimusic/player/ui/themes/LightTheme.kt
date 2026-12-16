package com.centimusic.player.ui.themes

import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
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
import com.centimusic.player.ui.player.VolumeControl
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
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * Light: elegant premium minimalism. Warm white surfaces, black type with light weights,
 * soft shadows, rounded cards and generous spacing; one muted terracotta accent.
 */
object LightTheme : ThemeUi {
    override val mode = ThemeMode.LIGHT
    override val kitTheme = KitThemeMode.NOTHING_LIGHT
    override val cardCorner: Dp = 22.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.28f

    override val colors = NmColors(
        isDark = false,
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFAF8F5),
        surfaceHigh = Color(0xFFF1EEE9),
        textPrimary = Color(0xFF141414),
        textSecondary = Color(0xFF6B6B6B),
        textTertiary = Color(0xFF767676),
        accent = Color(0xFFB4532F),
        onAccent = Color.White,
        divider = Color(0xFFE9E5DF),
        inverse = Color(0xFF141414),
        onInverse = Color(0xFFFFFFFF),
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
        hero = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-0.01).em),
        screenTitle = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.sp),
        trackTitle = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
        brand = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp),
        sectionTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp, letterSpacing = (-0.01).em),
        dotCaption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.14.em),
        title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp),
        body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp),
        caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
    )

    @Composable
    override fun Backdrop() {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White, colors.surface))).paperGrain())
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        // A floating white pill with a soft shadow; the open tab is a black capsule.
        Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 10.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .shadow(18.dp, RoundedCornerShape(30.dp), ambientColor = Color(0x33000000), spotColor = Color(0x22000000))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val bg by animateColorAsState(if (selected) colors.inverse else Color.Transparent, label = "tabBg")
                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .background(bg)
                            .clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(tab.icon, null, tint = if (selected) colors.onInverse else colors.textSecondary, modifier = Modifier.size(20.dp))
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Text(tab.label, style = type.label, color = colors.onInverse)
                        }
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
        Box(modifier.fillMaxWidth().height(if (compact) 280.dp else 380.dp)) {
            // Soft concentric rings breathing slowly in the corner.
            Canvas(Modifier.align(Alignment.TopEnd).size(260.dp)) {
                val c = Offset(size.width * 0.78f, size.height * 0.32f)
                val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                for (k in 0 until 6) {
                    val p = ((clock.phase * 0.5f + k / 6f) % 1f)
                    drawCircle(colors.textPrimary, radius = 30f * density + p * size.width * 0.55f, center = c, alpha = (1f - p) * (0.06f + 0.08f * level), style = Stroke(width = 1f * density))
                }
                drawCircle(colors.accent, radius = 5f * density, center = c, alpha = 0.8f)
            }
            HeroHeader(onSettings) { Text("CentiMusic", style = type.brand, color = colors.textPrimary) }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xl)) {
                if (compact) {
                    val lines = greeting.split("\n")
                    Text(lines.first(), style = type.hero.copy(fontSize = 34.sp), color = colors.textPrimary)
                    if (lines.size > 1) Text(lines.drop(1).joinToString(" "), style = type.hero.copy(fontSize = 34.sp, fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                } else {
                    Text("Music,", style = type.hero, color = colors.textPrimary)
                    Text("beautifully.", style = type.hero.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                }
                Spacer(Modifier.height(Spacing.s))
                Text("Your library, offline and yours.", style = type.bodySmall, color = colors.textSecondary)
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = LightNowPlaying(model)
}

@Composable
private fun LightNowPlaying(model: NowPlayingModel) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val art = rememberArtColors(model.song, colors.accent)
    Box(Modifier.fillMaxSize()) {
    // Background on its own static layer: paper grain and a faint wash of the cover's colour.
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White, colors.surface))).paperGrain())
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.verticalGradient(listOf(art.vibrant.copy(alpha = 0.16f), art.muted.copy(alpha = 0.06f), Color.Transparent), endY = size.height * 0.7f))
        },
    )
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            NmIconButton(NmIcons.ChevronDown, "Close player", model.actions.close)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NOW PLAYING", style = type.dotCaption, color = colors.textTertiary)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = colors.accent)
            }
            NowPlayingMoreButton(model)
        }

        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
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
                    dotColor = colors.textPrimary,
                    accent = colors.accent,
                    restColor = colors.textPrimary,
                )
                // Large rounded-square cover floating on a long shadow tinted by its own colour.
                val shape = RoundedCornerShape(side * 0.1f)
                Box(
                    Modifier
                        .size(side * 0.92f)
                        .offset(y = side * 0.06f)
                        .shadow(40.dp, shape, ambientColor = art.vibrant.copy(alpha = 0.55f), spotColor = art.vibrant.copy(alpha = 0.7f)),
                )
                NowPlayingArtwork(model, side, Modifier.size(side), corner = side * 0.1f, rotate = false)
            }
        }

        Column(Modifier.padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(model.song, transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) }, contentKey = { it.id }, label = "lightTitle") { s ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MarqueeText(s.title, style = type.trackTitle.copy(textAlign = TextAlign.Center), color = colors.textPrimary)
                    Text(s.artist, style = type.title, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(Spacing.m))
            LightWave(model)
            LineSeekBar(model, track = colors.divider, played = colors.textPrimary, thumb = colors.textPrimary, thickness = 4.dp, thumbRadius = 7.dp, thumbRing = Color.White)
            Row(Modifier.fillMaxWidth()) {
                Text(model.shownPositionMs.formatDuration(), style = type.caption, color = if (model.scrubbing) colors.accent else colors.textSecondary)
                Spacer(Modifier.weight(1f))
                Text("-" + (model.playback.durationMs - model.shownPositionMs).coerceAtLeast(0).formatDuration(), style = type.caption, color = colors.textSecondary)
            }
            Spacer(Modifier.height(Spacing.s))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, iconSize = 30.dp)
                Box(
                    Modifier
                        .size(76.dp)
                        .shadow(16.dp, CircleShape, ambientColor = Color(0x55000000), spotColor = Color(0x44000000))
                        .clip(CircleShape)
                        .background(colors.inverse)
                        .springClick(onClick = model.actions.togglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(model.playback.isPlaying, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "lightPlay") { playing ->
                        Icon(if (playing) NmIcons.Pause else NmIcons.Play, if (playing) "Pause" else "Play", tint = colors.onInverse, modifier = Modifier.size(30.dp))
                    }
                }
                NmIconButton(NmIcons.Next, "Next track", model.actions.next, enabled = model.playback.hasNext, iconSize = 30.dp)
            }
            Spacer(Modifier.height(Spacing.s))
            VolumeControl()
            // Secondary actions on a soft white card.
            Row(
                Modifier
                    .padding(top = Spacing.xs, bottom = Spacing.s)
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x22000000), spotColor = Color(0x18000000))
                    .clip(RoundedCornerShape(24.dp))
                    // Frosted glass: translucent white over the tinted paper, with a bright edge.
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.86f), Color.White.copy(alpha = 0.66f))))
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White, colors.divider)), RoundedCornerShape(24.dp))
                    .padding(horizontal = Spacing.s, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, tint = if (model.playback.shuffle) colors.accent else colors.textSecondary, iconSize = 20.dp)
                NmIconButton(if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat, model.repeatLabel, model.actions.cycleRepeat, tint = if (model.repeatOn) colors.accent else colors.textSecondary, iconSize = 20.dp)
                NmIconButton(
                    if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
                    if (model.isLiked) "Remove from Liked Songs" else "Add to Liked Songs",
                    model.actions.toggleLike,
                    tint = if (model.isLiked) colors.accent else colors.textSecondary,
                    iconSize = 20.dp,
                )
                NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = colors.textSecondary, iconSize = 20.dp)
                NmIconButton(outputIcon(model.output.kind), "Output: ${model.output.name}", model.actions.outputSettings, tint = colors.textSecondary, iconSize = 20.dp)
                NmIconButton(NmIcons.Queue, "Queue", model.actions.openQueue, tint = colors.textSecondary, iconSize = 20.dp)
            }
            UpNextStrip(model)
        }
    }
    }
}

/** The next song in the queue; tap to open the queue. */
@Composable
private fun UpNextStrip(model: NowPlayingModel) {
    val colors = NmTheme.colors
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.s)
            .clip(RoundedCornerShape(16.dp))
            .springClick(onClick = model.actions.openQueue)
            .padding(horizontal = Spacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.centimusic.player.ui.components.Artwork(next, Modifier.size(34.dp), corner = 9.dp, sizeHint = 48.dp)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text("UP NEXT", style = NmTheme.type.dotCaption.copy(fontSize = 9.sp), color = colors.textTertiary)
            Text("${next.title}  ·  ${next.artist}", style = NmTheme.type.bodySmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(NmIcons.ChevronRight, null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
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

/** Soft animated waveform: a smooth grey curve drawn from the measured bands. */
@Composable
private fun LightWave(model: NowPlayingModel) {
    val colors = NmTheme.colors
    Canvas(Modifier.fillMaxWidth().height(36.dp)) {
        val bands = model.pulse.bands
        val a = model.pulse.activity
        val t = model.motion.phase
        val mid = size.height / 2f
        for (layer in 0 until 2) {
            val path = Path()
            val n = 64
            for (i in 0..n) {
                val x01 = i / n.toFloat()
                val b = if (bands.isEmpty()) 0f else bands[(x01 * (bands.size - 1)).toInt()]
                val env = sin(x01 * Math.PI.toFloat()) // tapered ends
                val y = mid + sin(x01 * 18f + t * (2f + layer) + layer) * mid * 0.85f * b * a * env
                if (i == 0) path.moveTo(0f, y) else path.lineTo(size.width * x01, y)
            }
            drawPath(path, if (layer == 0) colors.textPrimary else colors.accent, alpha = if (layer == 0) 0.35f else 0.5f, style = Stroke(width = (if (layer == 0) 1.5f else 1f) * density))
        }
    }
}

private const val LIGHT_ART = 0.72f
