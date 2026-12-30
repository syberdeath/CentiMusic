package com.centimusic.player.ui.themes

import com.centimusic.player.ui.theme.screenInsets
import com.centimusic.player.ui.player.PlayerColumn
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.ui.components.HeroBrand
import com.centimusic.player.ui.components.HeroTitle
import com.centimusic.player.ui.components.Mascot
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.components.rememberEmissionClock
import com.centimusic.player.ui.components.rememberHaptics
import com.centimusic.player.ui.player.NowPlayingArtwork
import com.centimusic.player.ui.player.NowPlayingModel
import com.centimusic.player.ui.player.SpectrumFooter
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign

/**
 * Galaxy: deep space. A navy sky with nebula clouds and twinkling stars, a ringed planet with an
 * orbiting moon, wide Orbitron titles over Nunito, and a little astronaut for a mascot.
 */
object GalaxyTheme : ThemeUi {
    override val mode = ThemeMode.GALAXY
    override val kitTheme = KitThemeMode.GALAXY
    override val cardCorner: Dp = 20.dp
    override fun thumbCorner(size: Dp): Dp = size / 2

    override val colors = NmColors(
        isDark = true,
        background = Gx.Space,
        surface = Gx.Card,
        surfaceHigh = Gx.Raised,
        textPrimary = Gx.White,
        textSecondary = Gx.Muted,
        textTertiary = Gx.Faint,
        accent = Gx.Nebula,
        onAccent = Color.White,
        divider = Gx.Line,
        inverse = Gx.Nebula,
        onInverse = Color.White,
        accent2 = Gx.Star,
        accent3 = Gx.Pink,
    )

    private val Space = FontFamily(
        Font(com.centimusic.player.R.font.orbitron_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.orbitron_bold, FontWeight.Bold),
    )
    private val Round = FontFamily(
        Font(com.centimusic.player.R.font.nunito_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.nunito_semibold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.nunito_bold, FontWeight.Bold),
    )
    private val starGlow = Shadow(Gx.Nebula.copy(alpha = 0.7f), Offset.Zero, 16f)
    override val type: NmType by NmType(
        hero = TextStyle(fontFamily = Space, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, shadow = starGlow),
        screenTitle = TextStyle(fontFamily = Space, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, shadow = starGlow),
        trackTitle = TextStyle(fontFamily = Space, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, shadow = starGlow),
        brand = TextStyle(fontFamily = Space, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp, letterSpacing = 0.04.em),
        sectionTitle = TextStyle(fontFamily = Space, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.04.em),
        dotCaption = TextStyle(fontFamily = Space, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.16.em),
        title = TextStyle(fontFamily = Round, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        body = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Round, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp),
        caption = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
    )

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawGalaxySky(t = 0f, stars = 70)
            drawRect(Gx.Space.copy(alpha = 0.45f))
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(
            modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Gx.Space.copy(alpha = 0.85f), Gx.Space)))
                .navigationBarsPadding(),
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Gx.Nebula, Gx.Star, Color.Transparent))))
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Gx.White else Gx.Faint, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                            // The selected tab sits inside a little orbit with a moon.
                            if (selected) Canvas(Modifier.fillMaxSize()) {
                                drawCircle(Brush.radialGradient(listOf(Gx.Nebula.copy(alpha = 0.45f), Color.Transparent)), size.minDimension / 2f)
                                rotate(-20f) { drawOval(Gx.Star, Offset(2f, size.height * 0.3f), Size(size.width - 4f, size.height * 0.4f), alpha = 0.7f, style = Stroke(1.2f * density)) }
                                drawCircle(Gx.Gold, 2.2f * density, Offset(size.width * 0.9f, size.height * 0.38f))
                            }
                            Icon(tab.icon, null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                        Text(tab.label.uppercase(), style = type.dotCaption.copy(fontSize = 8.sp), color = tint)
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
                Canvas(Modifier.heroScene(if (compact) 300.dp else 360.dp)) {
                    val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                    drawGalaxySky(t = clock.phase * 4f, level = level)
                    drawGalaxyPlanet(Offset(size.width * 0.76f, size.height * 0.42f), size.width * (0.12f + 0.006f * level), clock.phase * 3f, level)
                }
            }
            HeroHeader(onSettings, tint = Gx.White) {
                HeroTitle(
                    mascot = { Mascot { galaxyAstronautMascot(it) } },
                    title = { HeroBrand("CentiMusic", base = Gx.White, accent = Gx.Star, style = type.brand, fontSize = 20f, accents = listOf(Gx.Nebula, Gx.Star, Gx.Pink)) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(
                    lines.first().trimEnd(',').uppercase(),
                    style = type.hero.copy(fontSize = if (compact) 24.sp else 28.sp, lineHeight = if (compact) 30.sp else 34.sp),
                    color = Gx.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                val name = lines.drop(1).joinToString(" ")
                Text(
                    buildAnnotatedString {
                        if (name.isNotBlank()) append("$name · ")
                        append("Drift through ")
                        withStyle(SpanStyle(brush = Brush.horizontalGradient(listOf(Gx.Nebula, Gx.Star)), fontWeight = FontWeight.Bold)) { append("the stars") }
                    },
                    style = type.bodySmall,
                    color = Gx.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = GalaxyNowPlaying(model)
}

@Composable
private fun GalaxyNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(Modifier.fillMaxSize().background(Gx.Space)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) { drawGalaxySky(t = 0f, stars = 110) }
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = Gx.White, title = {
                Text("NOW ORBITING", style = type.dotCaption.copy(fontSize = 13.sp, lineHeight = 17.sp), maxLines = 1, color = Gx.Star)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = Gx.Pink)
            }) { PlayerTopActions(model, tint = Gx.White, dim = Gx.Muted) }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val side = area * GALAXY_ART
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = GALAXY_ART,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = Gx.White,
                        accent = Gx.Nebula,
                        restColor = Gx.Star,
                        accent2 = Gx.Star,
                    )
                    // The back half of the planet's ring passes behind the cover...
                    Canvas(Modifier.size(area)) { galaxyRing(side.toPx() / 2f, model.motion.phase, front = false) }
                    Box(Modifier.size(side).clip(CircleShape)) {
                        NowPlayingArtwork(model, side, Modifier.fillMaxSize(), degreesPerSecond = 5f)
                        // Night-side shading so the cover reads as a planet.
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(Brush.linearGradient(listOf(Color.Transparent, Color.Transparent, Gx.Space.copy(alpha = 0.55f)), Offset(0f, 0f), Offset(size.width, size.height)))
                        }
                    }
                    // ...and the front half in front of it, carrying a moon.
                    Canvas(Modifier.size(area)) { galaxyRing(side.toPx() / 2f, model.motion.phase, front = true) }
                }
            }

            PlayerTitle(
                model,
                titleStyle = type.trackTitle,
                artistStyle = type.body,
                titleColor = Gx.White,
                artistColor = Gx.Star,
                heartOn = Gx.Pink,
                heartOff = Gx.Muted,
                centered = true,
                modifier = Modifier.padding(horizontal = Spacing.s),
                leading = { NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = Gx.Muted, iconSize = 21.dp) },
            )
            Spacer(Modifier.height(Spacing.m))
            PlayerSeek(
                model,
                track = Gx.Line,
                played = Gx.Nebula,
                thumb = Color.White,
                timeStyle = type.dotCaption,
                timeColor = Gx.Muted,
                activeTime = Gx.Star,
                modifier = Modifier.padding(horizontal = PlayerSide),
                playedBrush = Brush.horizontalGradient(listOf(Gx.Nebula, Gx.Star)),
                thumbRing = Gx.Star.copy(alpha = 0.45f),
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerTransport(model, ink = Gx.White, on = Gx.Star, off = Gx.Faint, modifier = Modifier.padding(horizontal = Spacing.l)) {
                Box(Modifier.size(84.dp).springClick(onClick = model.actions.togglePlay), contentAlignment = Alignment.Center) {
                    // A glowing planet with a ring that turns while the music plays.
                    Canvas(Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.34f
                        drawCircle(Brush.radialGradient(listOf(Gx.Nebula.copy(alpha = 0.45f), Color.Transparent)), size.minDimension / 2f)
                        drawCircle(Brush.linearGradient(listOf(Gx.Pink, Gx.Nebula, Color(0xFF4A2A9E)), Offset(center.x - r, center.y - r), Offset(center.x + r, center.y + r)), r)
                        rotate(-18f + model.motion.phase * 12f) {
                            drawOval(Gx.Star, Offset(center.x - r * 1.45f, center.y - r * 0.36f), Size(r * 2.9f, r * 0.72f), alpha = 0.8f, style = Stroke(1.4f * density))
                        }
                    }
                    PlayPauseGlyph(model, Color.White, 24.dp)
                }
            }
            Spacer(Modifier.height(Spacing.s))
            GalaxyUpNext(model)
            SpectrumFooter(model.pulse)
        }
    }
}

/** A tilted ring of radius [r] round the cover; only its back or front half, with a moon on it. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.galaxyRing(r: Float, t: Float, front: Boolean) {
    val ring = Size(r * 2.5f, r * 0.62f)
    val tl = Offset(center.x - ring.width / 2f, center.y - ring.height / 2f)
    rotate(-14f) {
        clipRect(top = if (front) center.y else 0f, bottom = if (front) size.height else center.y) {
            drawOval(Gx.Star, tl, ring, alpha = if (front) 0.75f else 0.4f, style = Stroke(2f * density))
            drawOval(Gx.Nebula, tl, ring, alpha = 0.18f, style = Stroke(8f * density))
        }
        val a = t * 0.5f
        val sinA = sin(a)
        if ((sinA > 0f) == front) {
            val m = Offset(center.x + kotlin.math.cos(a) * ring.width / 2f, center.y + sinA * ring.height / 2f)
            drawCircle(Brush.radialGradient(listOf(Gx.Gold.copy(alpha = 0.5f), Color.Transparent), m, 14f * density), 14f * density, m)
            drawCircle(Color.White, 4.5f * density, m)
        }
    }
}

/** The next song on a dark glass pill with a tiny planet; tap to open the queue. */
@Composable
private fun GalaxyUpNext(model: NowPlayingModel) {
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.s)
            .clip(shape)
            .background(Gx.Card.copy(alpha = 0.85f))
            .border(1.dp, Brush.horizontalGradient(listOf(Gx.Nebula, Gx.Star)), shape)
            .springClick(onClick = model.actions.openQueue)
            .padding(horizontal = Spacing.m, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(16.dp)) {
            drawCircle(Brush.linearGradient(listOf(Gx.Pink, Gx.Nebula)), size.minDimension * 0.34f)
            drawOval(Gx.Star, Offset(0f, size.height * 0.4f), Size(size.width, size.height * 0.2f), style = Stroke(1f * density))
        }
        Spacer(Modifier.width(Spacing.s))
        Text("NEXT", style = NmTheme.type.dotCaption, color = Gx.Star)
        Spacer(Modifier.width(Spacing.s))
        Text("${next.title} · ${next.artist}", style = NmTheme.type.bodySmall, color = Gx.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(NmIcons.Queue, null, tint = Gx.Muted, modifier = Modifier.size(18.dp))
    }
}

private const val GALAXY_ART = 0.6f
