package com.centimusic.player.ui.themes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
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
import com.centimusic.player.ui.components.Artwork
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
import kotlin.math.cos
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * Reggae: roots, dub and vintage sound-system vinyl. Dark earthy browns, red-gold-green with a
 * warm orange, heavy serif type, organic rounded shapes and amp-knob controls.
 */
object ReggaeTheme : ThemeUi {
    override val mode = ThemeMode.REGGAE
    override val kitTheme = KitThemeMode.NOTHING_DARK
    override val cardCorner: Dp = 26.dp
    override fun thumbCorner(size: Dp): Dp = size / 2

    val Red = Color(0xFFE31B23)
    val Gold = Color(0xFFFCD116)
    val Green = Color(0xFF009B3A)
    val Orange = Color(0xFFF7941D)
    val tri = listOf(Red, Gold, Green)

    override val colors = NmColors(
        isDark = true,
        background = Color(0xFF120D08),
        surface = Color(0xFF1F170F),
        surfaceHigh = Color(0xFF2B2016),
        textPrimary = Color(0xFFFFF3DC),
        textSecondary = Color(0xFFCDBB98),
        textTertiary = Color(0xFFA08E6E),
        accent = Gold,
        onAccent = Color(0xFF120D08),
        divider = Color(0xFF3A2C1C),
        inverse = Color(0xFFFFF3DC),
        onInverse = Color(0xFF120D08),
        accent2 = Green,
        accent3 = Red,
    )

    private val Serif = FontFamily.Serif
    override val type = NmType(
        hero = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 44.sp),
        screenTitle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Black, fontSize = 32.sp, lineHeight = 38.sp),
        trackTitle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp),
        brand = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Black, fontSize = 20.sp, lineHeight = 24.sp),
        sectionTitle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp),
        dotCaption = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.16.em),
        title = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp),
        body = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp),
        caption = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 12.sp, lineHeight = 15.sp),
    )

    @Composable
    override fun Backdrop() {
        // Earthy gradient, soft sunrise rays in the three colours from the top corner, a little grain.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1C140B), colors.background, Color(0xFF0C0805))))
            val origin = Offset(size.width * 1.05f, -size.height * 0.05f)
            for (k in 0 until 3) {
                drawCircle(
                    Brush.radialGradient(listOf(tri[k].copy(alpha = 0.10f), Color.Transparent), center = origin, radius = size.width * (0.9f + 0.35f * k)),
                    radius = size.width * (0.9f + 0.35f * k),
                    center = origin,
                )
            }
            var i = 0
            while (i < 260) {
                val x = ((i * 7919) % 1000) / 1000f * size.width
                val y = ((i * 104729) % 1000) / 1000f * size.height
                drawCircle(colors.textPrimary, radius = 0.7f * density, center = Offset(x, y), alpha = 0.035f)
                i++
            }
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(colors.surface)
                .navigationBarsPadding(),
        ) {
            TriStripe(Modifier.fillMaxWidth().height(6.dp))
            Row(Modifier.fillMaxWidth().height(62.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Gold else colors.textTertiary, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(tab.label, style = type.caption.copy(fontStyle = FontStyle.Normal, fontWeight = FontWeight.Bold), color = tint)
                        if (selected) {
                            Spacer(Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { tri.forEach { Box(Modifier.size(width = 6.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(it)) } }
                        }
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
        Box(modifier.fillMaxWidth().height(if (compact) 320.dp else 430.dp)) {
            // A big record turning half off the right edge, its label in the three colours.
            val record = if (compact) 260.dp else 320.dp
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = record * 0.38f)
                    .size(record)
                    .graphicsLayer { rotationZ = clock.phase * 120f },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                    val r = size.minDimension / 2f
                    drawCircle(Color(0xFF070504), radius = r)
                    var g = r * 0.42f
                    while (g < r * 0.97f) { drawCircle(colors.textPrimary, radius = g, alpha = 0.06f, style = Stroke(width = 0.8f * density)); g += 4f * density }
                    drawArc(colors.textPrimary, -20f, 30f, false, Offset(center.x - r * 0.7f, center.y - r * 0.7f), androidx.compose.ui.geometry.Size(r * 1.4f, r * 1.4f), alpha = 0.10f, style = Stroke(width = r * 0.5f))
                    for (k in 0 until 3) drawArc(tri[k], k * 120f, 120f, true, Offset(center.x - r * 0.38f, center.y - r * 0.38f), androidx.compose.ui.geometry.Size(r * 0.76f, r * 0.76f))
                    drawCircle(Orange, radius = r * (0.40f + 0.03f * level), style = Stroke(width = 2f * density), alpha = 0.8f)
                    drawCircle(Color(0xFF070504), radius = r * 0.04f)
                }
            }
            HeroHeader(onSettings) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { tri.forEach { Box(Modifier.size(width = 5.dp, height = 20.dp).clip(RoundedCornerShape(3.dp)).background(it)) } }
                Spacer(Modifier.width(Spacing.m))
                Text("CentiMusic", style = type.brand, color = colors.textPrimary)
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, bottom = Spacing.xxl)) {
                Text("ROOTS · DUB · RIDDIM", style = type.dotCaption, color = Gold)
                Spacer(Modifier.height(Spacing.s))
                Text(if (compact) greeting else "Feel the\nriddim", style = type.hero.copy(fontSize = if (compact) 32.sp else 42.sp), color = colors.textPrimary)
                Spacer(Modifier.height(Spacing.m))
                TriStripe(Modifier.width(72.dp).height(6.dp).clip(RoundedCornerShape(3.dp)))
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = ReggaeNowPlaying(model)
}

/** Red, gold and green bands side by side. */
@Composable
fun TriStripe(modifier: Modifier) {
    Row(modifier) { ReggaeTheme.tri.forEach { Box(Modifier.weight(1f).fillMaxSize().background(it)) } }
}

@Composable
private fun ReggaeNowPlaying(model: NowPlayingModel) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(Modifier.fillMaxSize()) {
        ReggaeTheme.Backdrop()
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.ChevronDown, "Close player", model.actions.close)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("NOW SPINNING", style = type.dotCaption, color = ReggaeTheme.Gold)
                    if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = ReggaeTheme.Orange)
                }
                NowPlayingMoreButton(model)
            }

            // The turntable: record with the cover as its label, the reggae pulse around it.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(Spacing.s).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val disc = area * REGGAE_DISC
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = REGGAE_DISC,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = colors.textPrimary,
                        accent = ReggaeTheme.Gold,
                        restColor = colors.textPrimary,
                        accent2 = ReggaeTheme.Green,
                    )
                    Box(
                        Modifier.size(disc).graphicsLayer {
                            if (model.motion.enabled) rotationZ = (model.motion.phase * 40f) % 360f
                            scaleX = model.cardScale
                            scaleY = model.cardScale
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            drawCircle(Color(0xFF070504), radius = r)
                            var g = r * 0.56f
                            var k = 0
                            while (g < r * 0.97f) {
                                val v = model.pulse.history.let { h -> if (h.isEmpty()) 0f else h[(h.size - 1 - k * 2).coerceAtLeast(0)] }
                                drawCircle(colors.textPrimary, radius = g, alpha = 0.05f + 0.12f * v * model.pulse.activity, style = Stroke(width = 0.8f * density))
                                g += 3.5f * density
                                k++
                            }
                            drawArc(colors.textPrimary, -30f, 34f, false, Offset(center.x - r * 0.78f, center.y - r * 0.78f), androidx.compose.ui.geometry.Size(r * 1.56f, r * 1.56f), alpha = 0.09f, style = Stroke(width = r * 0.36f))
                            drawCircle(ReggaeTheme.Gold, radius = r * 0.54f, alpha = 0.9f, style = Stroke(width = 2.5f * density))
                        }
                        Box(Modifier.size(disc * 0.5f)) {
                            NowPlayingArtwork(model, disc * 0.5f, Modifier.fillMaxSize(), rotate = false, breathe = false)
                        }
                        Box(Modifier.size(disc * 0.05f).clip(CircleShape).background(Color(0xFF070504)).border(1.dp, ReggaeTheme.Gold, CircleShape))
                    }
                }
            }

            Column(Modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(model.song, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith (fadeOut() + scaleOut(targetScale = 1.02f)) }, contentKey = { it.id }, label = "reggaeTitle") { s ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        MarqueeText(s.title, style = type.trackTitle.copy(textAlign = TextAlign.Center), color = colors.textPrimary)
                        Text(s.artist, style = type.title, color = ReggaeTheme.Gold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(Spacing.s))
                // Roots equalizer: green at the bottom, gold, red on top.
                BandBars(
                    model.pulse,
                    Modifier.height(40.dp),
                    bars = 24,
                    segments = 6,
                    rest = colors.divider,
                    colorFor = { f -> if (f < 0.34f) ReggaeTheme.Green else if (f < 0.67f) ReggaeTheme.Gold else ReggaeTheme.Red },
                )
                LineSeekBar(
                    model,
                    track = colors.divider,
                    played = ReggaeTheme.Gold,
                    thumb = ReggaeTheme.Gold,
                    thickness = 5.dp,
                    thumbRadius = 7.dp,
                    playedBrush = Brush.horizontalGradient(listOf(ReggaeTheme.Green, ReggaeTheme.Gold, ReggaeTheme.Red)),
                    thumbRing = Color(0xFF070504),
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(model.shownPositionMs.formatDuration(), style = type.caption, color = if (model.scrubbing) ReggaeTheme.Gold else colors.textSecondary)
                    Spacer(Modifier.weight(1f))
                    Text(model.playback.durationMs.formatDuration(), style = type.caption, color = colors.textSecondary)
                }
                Spacer(Modifier.height(Spacing.xs))
                // Vintage amp knobs.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Knob(NmIcons.Previous, "Previous track", model.actions.previous, 54.dp)
                    PlayKnob(model)
                    Knob(NmIcons.Next, "Next track", model.actions.next, 54.dp, enabled = model.playback.hasNext)
                }
                VolumeControl()
                // Tape-deck keys.
                Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = Spacing.s), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeckKey(NmIcons.Shuffle, "SHUF", model.playback.shuffle, ReggaeTheme.Green, model.actions.toggleShuffle, Modifier.weight(1f))
                    DeckKey(if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat, "RPT", model.repeatOn, ReggaeTheme.Gold, model.actions.cycleRepeat, Modifier.weight(1f))
                    DeckKey(if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart, "LOVE", model.isLiked, ReggaeTheme.Red, model.actions.toggleLike, Modifier.weight(1f))
                    DeckKey(NmIcons.PlaylistAdd, "LIST", false, ReggaeTheme.Gold, model.actions.addToPlaylist, Modifier.weight(1f))
                    DeckKey(NmIcons.Queue, "QUEUE", false, ReggaeTheme.Gold, model.actions.openQueue, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Round amp knob with a brass ring and a tick. */
@Composable
private fun Knob(icon: ImageVector, description: String, onClick: () -> Unit, size: Dp, enabled: Boolean = true) {
    val colors = NmTheme.colors
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF3A2C1C), Color(0xFF15100A))))
            .border(2.dp, Brush.sweepGradient(listOf(ReggaeTheme.Gold, ReggaeTheme.Orange, ReggaeTheme.Gold)), CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (enabled) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(size * 0.4f))
    }
}

/** The big play knob: a red-gold-green ring that pulses with the bass. */
@Composable
private fun PlayKnob(model: NowPlayingModel) {
    Box(
        Modifier
            .size(84.dp)
            .drawBehind {
                val r = size.minDimension / 2f
                val bass = model.pulse.bands.let { if (it.size > 3) (it[0] + it[1] + it[2]) / 3f else 0f } * model.pulse.activity
                for (k in 0 until 3) {
                    drawArc(ReggaeTheme.tri[k], -90f + k * 120f + model.motion.phase * 30f, 112f, false, Offset(center.x - r, center.y - r), size = androidx.compose.ui.geometry.Size(r * 2, r * 2), style = Stroke(width = (4f + 3f * bass) * density))
                }
            }
            .padding(9.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF3A2C1C), Color(0xFF0E0A06))))
            .clickable(role = Role.Button, onClick = model.actions.togglePlay),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(model.playback.isPlaying, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.6f)) }, label = "reggaePlay") { playing ->
            Icon(if (playing) NmIcons.Pause else NmIcons.Play, if (playing) "Pause" else "Play", tint = ReggaeTheme.Gold, modifier = Modifier.size(30.dp))
        }
    }
}

/** Tape-deck key: rectangular rounded button with an icon, a stamped label and a lamp. */
@Composable
private fun DeckKey(icon: ImageVector, label: String, on: Boolean, lamp: Color, onClick: () -> Unit, modifier: Modifier) {
    val colors = NmTheme.colors
    Column(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF34271A), Color(0xFF1C150D))))
            .border(1.dp, if (on) lamp.copy(alpha = 0.8f) else colors.divider, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, label, tint = if (on) lamp else colors.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = NmTheme.type.dotCaption.copy(fontSize = 8.sp), color = if (on) lamp else colors.textTertiary)
    }
}

private const val REGGAE_DISC = 0.70f
