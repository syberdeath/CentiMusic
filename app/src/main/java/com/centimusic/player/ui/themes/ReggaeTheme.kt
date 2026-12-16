package com.centimusic.player.ui.themes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.ThemeUi
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * Reggae: a dancehall sound-system poster. Ink-dark walls under red-gold-green sunbursts and
 * halftone print, condensed poster type and slab woodtype, cream poster-paper blocks with hard
 * print shadows, torn tricolour brush stripes, sticker tags and speaker boxes. See ReggaeKit.kt
 * for the shared pieces.
 */
object ReggaeTheme : ThemeUi {
    override val mode = ThemeMode.REGGAE
    override val kitTheme = KitThemeMode.NOTHING_DARK
    override val cardCorner: Dp = 6.dp
    override fun thumbCorner(size: Dp): Dp = 4.dp

    val Red = Color(0xFFE31B23)
    val Gold = Color(0xFFFCD116)
    val Green = Color(0xFF009B3A)
    val Orange = Color(0xFFF7941D)
    val tri = listOf(Red, Gold, Green)

    override val colors = NmColors(
        isDark = true,
        background = Color(0xFF130D07),
        surface = Color(0xFF21170D),
        surfaceHigh = Color(0xFF2E2114),
        textPrimary = Color(0xFFF6E7C8),
        textSecondary = Color(0xFFCDB993),
        textTertiary = Color(0xFF9C8865),
        accent = Gold,
        onAccent = Color(0xFF160F08),
        divider = Color(0xFF3D2E1C),
        inverse = Color(0xFFF6E7C8),
        onInverse = Color(0xFF160F08),
        accent2 = Green,
        accent3 = Red,
    )

    private val Poster = FontFamily(Font(com.centimusic.player.R.font.anton, FontWeight.Normal))
    private val Slab = FontFamily(Font(com.centimusic.player.R.font.alfa_slab_one, FontWeight.Normal))
    private val Sans = FontFamily(
        Font(com.centimusic.player.R.font.nunito_sans_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.nunito_sans_regular, FontWeight.Medium),
        Font(com.centimusic.player.R.font.nunito_sans_bold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.nunito_sans_bold, FontWeight.Bold),
    )
    override val type = NmType(
        hero = TextStyle(fontFamily = Poster, fontSize = 60.sp, lineHeight = 60.sp),
        screenTitle = TextStyle(fontFamily = Poster, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = 0.01.em),
        trackTitle = TextStyle(fontFamily = Slab, fontSize = 27.sp, lineHeight = 32.sp),
        brand = TextStyle(fontFamily = Slab, fontSize = 20.sp, lineHeight = 24.sp),
        sectionTitle = TextStyle(fontFamily = Poster, fontSize = 22.sp, lineHeight = 26.sp, letterSpacing = 0.03.em),
        dotCaption = TextStyle(fontFamily = Poster, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.14.em),
        title = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
        body = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Poster, fontSize = 15.sp, lineHeight = 18.sp, letterSpacing = 0.06.em),
        caption = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 15.sp),
    )

    @Composable
    override fun Backdrop() {
        // Ink wall, a sunburst rising from the top, halftone print towards the bottom, grain.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF221709), colors.background, Color(0xFF0C0804))))
            drawSunburst(Offset(size.width * 0.5f, -size.height * 0.06f), size.height * 0.85f, rays = 32, alpha = 0.075f)
            drawHalftone(Gold, alpha = 0.05f, step = 8f * density, fromTop = false, top = size.height * 0.55f)
            var i = 0
            while (i < 240) {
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
        Column(modifier.fillMaxWidth()) {
            // A torn brush stripe along the top edge.
            BrushStripe(Modifier.fillMaxWidth().height(10.dp), seed = 21)
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E0905))
                    .drawBehind { drawHalftone(Gold, alpha = 0.06f, step = 6f * density, fromTop = true) }
                    .navigationBarsPadding()
                    .height(66.dp)
                    .padding(horizontal = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) ReggaeInk else colors.textSecondary, label = "tab")
                    Box(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        contentAlignment = Alignment.Center,
                    ) {
                        // The selected tab is a gold sticker with a red print shadow.
                        Column(
                            Modifier
                                .then(if (selected) Modifier.posterShadow(Red, 6.dp, 3.dp, 3.dp) else Modifier)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) Gold else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(tab.icon, null, tint = tint, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(tab.label.uppercase(), style = type.dotCaption.copy(fontSize = 10.sp), color = tint)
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
        Box(modifier.fillMaxWidth().height(if (compact) 330.dp else 440.dp)) {
            val record = if (compact) 250.dp else 310.dp
            // Sunburst radiating from the record.
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width - (record * 0.12f).toPx(), size.height * 0.42f)
                drawSunburst(c, size.maxDimension * 1.1f, rays = 36, rotation = clock.phase * 4f, alpha = 0.16f)
            }
            // A record turning half off the right edge, with a tricolour label.
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = record * 0.38f, y = -(record * 0.08f))
                    .size(record)
                    .graphicsLayer { rotationZ = clock.phase * 120f },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                    val r = size.minDimension / 2f
                    drawCircle(Color.Black.copy(alpha = 0.5f), radius = r, center = center + Offset(6f * density, 8f * density))
                    drawCircle(Color(0xFF070504), radius = r)
                    var g = r * 0.42f
                    while (g < r * 0.97f) { drawCircle(colors.textPrimary, radius = g, alpha = 0.06f, style = Stroke(width = 0.8f * density)); g += 4f * density }
                    drawArc(colors.textPrimary, -20f, 30f, false, Offset(center.x - r * 0.7f, center.y - r * 0.7f), Size(r * 1.4f, r * 1.4f), alpha = 0.10f, style = Stroke(width = r * 0.5f))
                    for (k in 0 until 3) drawArc(tri[k], k * 120f, 120f, true, Offset(center.x - r * 0.38f, center.y - r * 0.38f), Size(r * 0.76f, r * 0.76f))
                    drawCircle(ReggaePaper, radius = r * (0.39f + 0.03f * level), style = Stroke(width = 2f * density), alpha = 0.8f)
                    drawCircle(Color(0xFF070504), radius = r * 0.04f)
                }
            }
            HeroHeader(onSettings) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { tri.forEach { Box(Modifier.size(width = 5.dp, height = 20.dp).clip(RoundedCornerShape(1.dp)).background(it)) } }
                Spacer(Modifier.width(Spacing.m))
                Text("CentiMusic", style = type.brand, color = colors.textPrimary)
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, bottom = Spacing.xxl)) {
                StickerTag("★ Roots · Dub · Riddim ★", Gold, tilt = -3f)
                Spacer(Modifier.height(Spacing.m))
                PosterText(
                    if (compact) greeting.uppercase() else "FEEL THE\nRIDDIM",
                    type.hero.copy(fontSize = if (compact) 40.sp else 64.sp, lineHeight = if (compact) 42.sp else 62.sp),
                    ReggaePaper,
                    Red,
                    offset = 4.dp,
                )
                Spacer(Modifier.height(Spacing.s))
                BrushStripe(Modifier.width(132.dp).height(11.dp), seed = 4)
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

// ---------------------------------------------------------------------------------------------
// Now Playing: the record on a sunburst poster
// ---------------------------------------------------------------------------------------------

@Composable
private fun ReggaeNowPlaying(model: NowPlayingModel) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val art = rememberArtColors(model.song, ReggaeTheme.Gold)
    val playing = model.playback.isPlaying
    // The tonearm lowers onto the record when playing and swings back to its rest when paused.
    val armOn by animateFloatAsState(if (playing) 1f else 0f, tween(1100, easing = FastOutSlowInEasing), label = "tonearm")
    Box(Modifier.fillMaxSize()) {
        ReggaeTheme.Backdrop()
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                NmIconButton(NmIcons.ChevronDown, "Close player", model.actions.close)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    StickerTag("★ Now Spinning ★", ReggaeTheme.Gold, tilt = -2f)
                    if (model.status.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(model.status, style = type.caption, color = ReggaeTheme.Orange)
                    }
                }
                NowPlayingMoreButton(model)
            }

            // The record on a sunburst, the pulse around it, the tonearm tracking the song.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val halo = minOf(maxWidth, maxHeight)
                val disc = halo * REGGAE_DISC
                Canvas(Modifier.fillMaxSize()) {
                    val spin = if (model.motion.enabled) model.motion.phase * 5f else 0f
                    drawSunburst(center, size.maxDimension * 0.75f, rays = 36, rotation = spin, alpha = 0.18f)
                    drawCircle(Brush.radialGradient(listOf(art.vibrant.copy(alpha = 0.30f), Color.Transparent), center = center, radius = halo.toPx() * 0.6f), radius = halo.toPx() * 0.6f)
                }
                Box(Modifier.size(halo), contentAlignment = Alignment.Center) {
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
                    Canvas(Modifier.size(disc).graphicsLayer { scaleX = model.cardScale; scaleY = model.cardScale }) {
                        val r = size.minDimension / 2f
                        drawCircle(ReggaeInk, radius = r, center = center + Offset(5f * density, 7f * density), alpha = 0.7f)
                        drawCircle(Color(0xFF070504), radius = r)
                        var g = r * 0.47f
                        var k = 0
                        while (g < r * 0.97f) {
                            val lv = model.pulse.history.let { h -> if (h.isEmpty()) 0f else h[(h.size - 1 - k * 2).coerceAtLeast(0)] }
                            drawCircle(colors.textPrimary, radius = g, alpha = 0.045f + 0.11f * lv * model.pulse.activity, style = Stroke(width = 0.7f * density))
                            g += 3f * density
                            k++
                        }
                        // Light catching the vinyl stays still while the record turns.
                        drawArc(colors.textPrimary, -40f, 30f, false, Offset(center.x - r * 0.75f, center.y - r * 0.75f), Size(r * 1.5f, r * 1.5f), alpha = 0.10f, style = Stroke(width = r * 0.4f))
                        drawArc(colors.textPrimary, 140f, 30f, false, Offset(center.x - r * 0.75f, center.y - r * 0.75f), Size(r * 1.5f, r * 1.5f), alpha = 0.05f, style = Stroke(width = r * 0.4f))
                        // Red, gold and green rings round the label.
                        for (k2 in 0 until 3) drawCircle(ReggaeTheme.tri[k2], radius = r * (0.475f - k2 * 0.018f), style = Stroke(width = 0.018f * r * 1.1f))
                    }
                    // The cover is the label.
                    Box(Modifier.size(disc * 0.42f).clip(CircleShape)) {
                        NowPlayingArtwork(model, disc * 0.42f, Modifier.fillMaxSize(), rotate = true, degreesPerSecond = RPM_DEG, breathe = false)
                    }
                    Canvas(Modifier.size(disc * 0.42f)) {
                        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.3f)), radius = size.minDimension / 2f))
                        drawCircle(Brush.sweepGradient(listOf(Color(0xFFE8E2D6), Color(0xFF7D776E), Color(0xFFE8E2D6))), radius = 3.6f * density)
                    }
                }
                Canvas(Modifier.fillMaxSize()) {
                    drawTonearm(center, (disc / 2f).toPx() * model.cardScale, model.progress, armOn)
                }
            }

            Column(Modifier.padding(horizontal = Spacing.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(model.song, transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) }, contentKey = { it.id }, label = "reggaeTitle") { s ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        val long = s.title.length > 20
                        PosterText(
                            s.title,
                            type.trackTitle.copy(textAlign = TextAlign.Center, fontSize = if (long) 21.sp else 27.sp, lineHeight = if (long) 26.sp else 32.sp),
                            ReggaePaper,
                            ReggaeTheme.Red,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(s.artist.uppercase(), style = type.label.copy(fontSize = 17.sp, letterSpacing = 0.08.em), color = ReggaeTheme.Gold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val album = listOfNotNull(s.album.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }, s.year.takeIf { it > 0 }?.toString()).joinToString("  ★  ")
                        if (album.isNotEmpty()) Text(album.uppercase(), style = type.dotCaption.copy(fontSize = 10.sp), color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(Spacing.m))
                LineSeekBar(
                    model,
                    track = Color(0xFF2E2114),
                    played = ReggaeTheme.Gold,
                    thumb = ReggaeTheme.Gold,
                    thickness = 6.dp,
                    thumbRadius = 8.dp,
                    playedBrush = Brush.horizontalGradient(listOf(ReggaeTheme.Red, ReggaeTheme.Gold, ReggaeTheme.Green)),
                    thumbRing = ReggaeInk,
                )
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    StickerTag(model.shownPositionMs.formatDuration(), if (model.scrubbing) ReggaeTheme.Gold else ReggaePaper, tilt = -2f)
                    Spacer(Modifier.weight(1f))
                    StickerTag(model.playback.durationMs.formatDuration(), ReggaeTheme.Gold, tilt = 2f)
                }
                Spacer(Modifier.height(Spacing.m))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    PosterKey(NmIcons.Previous, "Previous track", model.actions.previous, ReggaeTheme.Green)
                    PosterPlay(model)
                    PosterKey(NmIcons.Next, "Next track", model.actions.next, ReggaeTheme.Red, enabled = model.playback.hasNext)
                }
                VolumeControl()
                // Sticker keys.
                Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = Spacing.s), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickerKey(NmIcons.Shuffle, "Shuffle", model.playback.shuffle, ReggaeTheme.Green, model.actions.toggleShuffle, Modifier.weight(1f))
                    StickerKey(if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat, "Repeat", model.repeatOn, ReggaeTheme.Gold, model.actions.cycleRepeat, Modifier.weight(1f))
                    StickerKey(if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart, "Love", model.isLiked, ReggaeTheme.Red, model.actions.toggleLike, Modifier.weight(1f))
                    StickerKey(NmIcons.PlaylistAdd, "List", false, ReggaeTheme.Gold, model.actions.addToPlaylist, Modifier.weight(1f))
                    StickerKey(NmIcons.Queue, "Queue", false, ReggaeTheme.Gold, model.actions.openQueue, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Square poster key with a cream outline and a coloured print shadow. */
@Composable
private fun PosterKey(icon: ImageVector, description: String, onClick: () -> Unit, shadow: Color, enabled: Boolean = true) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .size(58.dp)
            .springClick(enabled = enabled, onClick = onClick)
            .posterShadow(if (enabled) shadow else ReggaeTheme.colors.divider, 8.dp, 4.dp, 4.dp)
            .clip(shape)
            .background(Color(0xFF1A120A))
            .border(2.dp, if (enabled) ReggaePaper else ReggaeTheme.colors.divider, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (enabled) ReggaePaper else ReggaeTheme.colors.textTertiary, modifier = Modifier.size(24.dp))
    }
}

/** The big play button: a gold disc with a red print shadow, ringed by red-gold-green that swells with the bass. */
@Composable
private fun PosterPlay(model: NowPlayingModel) {
    Box(
        Modifier
            .size(96.dp)
            .drawBehind {
                val r = size.minDimension / 2f - 2f * density
                val bands = model.pulse.bands
                val bass = (if (bands.size > 3) (bands[0] + bands[1] + bands[2]) / 3f else 0f) * model.pulse.activity
                for (k in 0 until 3) {
                    drawArc(ReggaeTheme.tri[k], -90f + k * 120f + model.motion.phase * 30f, 108f, false, Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(width = (3f + 4f * bass) * density, cap = StrokeCap.Round))
                }
            }
            .padding(10.dp)
            .springClick(onClick = model.actions.togglePlay)
            .posterShadow(ReggaeTheme.Red, 38.dp, 4.dp, 4.dp)
            .clip(CircleShape)
            .background(ReggaeTheme.Gold),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(model.playback.isPlaying, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.6f)) }, label = "reggaePlay") { playing ->
            Icon(if (playing) NmIcons.Pause else NmIcons.Play, if (playing) "Pause" else "Play", tint = ReggaeInk, modifier = Modifier.size(34.dp))
        }
    }
}

/** A sticker key: filled in its colour when on, a cream outline when off, poster-caps label. */
@Composable
private fun StickerKey(icon: ImageVector, label: String, on: Boolean, color: Color, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(6.dp)
    Column(modifier.springClick(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .then(if (on) Modifier.posterShadow(ReggaeInk, 6.dp, 3.dp, 3.dp) else Modifier)
                .clip(shape)
                .background(if (on) color else Color(0xFF1A120A))
                .border(1.5.dp, if (on) color else ReggaePaper.copy(alpha = 0.35f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, tint = if (on) (if (color == ReggaeTheme.Gold) ReggaeInk else ReggaePaper) else ReggaePaper.copy(alpha = 0.8f), modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label.uppercase(), style = NmTheme.type.dotCaption.copy(fontSize = 9.sp), color = if (on) color else NmTheme.colors.textTertiary, maxLines = 1)
    }
}

/** Tonearm geometry: the stylus moves from the lead-in groove to the run-out as the song plays. */
private fun DrawScope.drawTonearm(center: Offset, recordR: Float, progress: Float, on: Float) {
    val pivot = Offset(size.width - 56f * density, 58f * density)
    val len = hypot(center.x - pivot.x, center.y - pivot.y)
    val toCentre = atan2(center.y - pivot.y, center.x - pivot.x)
    // Swing of the arm so the stylus is `rr` from the record centre (chord of the arm's arc).
    fun swing(rr: Float) = 2f * asin((rr / (2f * len)).coerceIn(0f, 0.99f))
    val groove = recordR * (0.93f - 0.45f * progress.coerceIn(0f, 1f))
    val playAngle = toCentre - swing(groove)
    val restAngle = min((PI / 2).toFloat(), toCentre - swing(recordR * 0.93f) - 0.26f)
    val a = restAngle + (playAngle - restAngle) * on
    val deg = a * 180f / PI.toFloat()

    // Arm rest post.
    val rest = Offset(pivot.x + cos(restAngle) * len * 0.8f, pivot.y + sin(restAngle) * len * 0.8f)
    drawCircle(Color(0xFF120B06), radius = 5f * density, center = rest)
    drawCircle(ReggaeTheme.Gold, radius = 5f * density, center = rest, alpha = 0.7f, style = Stroke(width = 1f * density))

    // Shadow first (the arm floats a little above the record), then the arm itself.
    translate(4f * density, 7f * density) {
        rotate(deg, pivot) { drawArm(pivot, len, shadow = true) }
    }
    rotate(deg, pivot) { drawArm(pivot, len, shadow = false) }

    // Pivot base: brushed metal with knurled rim and a brass cap.
    drawCircle(Color.Black.copy(alpha = 0.4f), radius = 19f * density, center = pivot + Offset(2f * density, 4f * density))
    drawCircle(Brush.sweepGradient(listOf(Color(0xFFD6D0C4), Color(0xFF6E6A62), Color(0xFFE6E0D4), Color(0xFF5E5A53), Color(0xFFD6D0C4)), center = pivot), radius = 18f * density, center = pivot)
    for (i in 0 until 48) {
        val t = (i * 2.0 * PI / 48).toFloat()
        drawLine(Color.Black.copy(alpha = 0.25f), Offset(pivot.x + cos(t) * 15f * density, pivot.y + sin(t) * 15f * density), Offset(pivot.x + cos(t) * 18f * density, pivot.y + sin(t) * 18f * density), strokeWidth = 0.8f * density)
    }
    drawCircle(Brush.radialGradient(listOf(ReggaeTheme.Gold, Color(0xFF8A6A10)), center = pivot - Offset(2f * density, 2f * density), radius = 8f * density), radius = 7f * density, center = pivot)
}

private fun DrawScope.drawArm(pivot: Offset, len: Float, shadow: Boolean) {
    val metal = if (shadow) Color.Black.copy(alpha = 0.35f) else Color(0xFFC9C3B8)
    // Counterweight behind the pivot.
    drawRoundRect(
        if (shadow) SolidBrush(metal) else Brush.verticalGradient(listOf(Color(0xFFE2DCD0), Color(0xFF5E5A53)), startY = pivot.y - 9f * density, endY = pivot.y + 9f * density),
        topLeft = Offset(pivot.x - 46f * density, pivot.y - 9f * density),
        size = Size(24f * density, 18f * density),
        cornerRadius = CornerRadius(4f * density),
    )
    // Tube.
    drawLine(metal, Offset(pivot.x - 24f * density, pivot.y), Offset(pivot.x + len * 0.86f, pivot.y), strokeWidth = 3.6f * density, cap = StrokeCap.Round)
    if (!shadow) drawLine(Color.White.copy(alpha = 0.6f), Offset(pivot.x - 20f * density, pivot.y - 1f * density), Offset(pivot.x + len * 0.86f, pivot.y - 1f * density), strokeWidth = 1f * density)
    // Headshell, angled like a real offset arm, with the finger lift.
    val stylus = Offset(pivot.x + len, pivot.y)
    rotate(-20f, stylus) {
        drawRoundRect(
            if (shadow) metal else Color(0xFF2A2520),
            topLeft = Offset(stylus.x - len * 0.16f, stylus.y - 5.5f * density),
            size = Size(len * 0.18f, 11f * density),
            cornerRadius = CornerRadius(2.5f * density),
        )
        if (!shadow) {
            drawLine(ReggaeTheme.Gold, Offset(stylus.x - len * 0.13f, stylus.y - 5.5f * density), Offset(stylus.x - len * 0.07f, stylus.y - 13f * density), strokeWidth = 1.6f * density, cap = StrokeCap.Round)
            drawCircle(ReggaeTheme.Red, radius = 1.8f * density, center = Offset(stylus.x - len * 0.03f, stylus.y))
        }
    }
    drawLine(metal, Offset(pivot.x + len * 0.86f, pivot.y), Offset(stylus.x - len * 0.15f, stylus.y + len * 0.02f), strokeWidth = 3.2f * density, cap = StrokeCap.Round)
}

@Suppress("FunctionName")
private fun SolidBrush(c: Color): Brush = androidx.compose.ui.graphics.SolidColor(c)

/** Record turning speed on screen, in degrees per second of motion phase. */
private const val RPM_DEG = 40f
private const val REGGAE_DISC = 0.66f
