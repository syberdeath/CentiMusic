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
import com.centimusic.player.ui.components.NmIconButton

/**
 * Ocean: a calm sea at dusk. Deep teal water, sea-foam and sand, a low sun, waves that roll with
 * the music, rounded Comfortaa titles over Nunito, and a little whale for a mascot.
 */
object OceanTheme : ThemeUi {
    override val mode = ThemeMode.OCEAN
    override val kitTheme = KitThemeMode.OCEAN
    override val cardCorner: Dp = 22.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.32f

    override val colors = NmColors(
        isDark = true,
        background = Oc.Abyss,
        surface = Oc.Card,
        surfaceHigh = Oc.Raised,
        textPrimary = Oc.Foam,
        textSecondary = Oc.Muted,
        textTertiary = Oc.Faint,
        accent = Oc.Teal,
        onAccent = Oc.Abyss,
        divider = Oc.Line,
        inverse = Oc.Teal,
        onInverse = Oc.Abyss,
        accent2 = Oc.Sand,
        accent3 = Oc.Coral,
    )

    private val Soft = FontFamily(
        Font(com.centimusic.player.R.font.comfortaa_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.comfortaa_bold, FontWeight.Bold),
    )
    private val Round = FontFamily(
        Font(com.centimusic.player.R.font.nunito_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.nunito_semibold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.nunito_bold, FontWeight.Bold),
    )
    override val type: NmType by NmType(
        hero = TextStyle(fontFamily = Soft, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
        screenTitle = TextStyle(fontFamily = Soft, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
        trackTitle = TextStyle(fontFamily = Soft, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
        brand = TextStyle(fontFamily = Soft, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp),
        sectionTitle = TextStyle(fontFamily = Soft, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp),
        dotCaption = TextStyle(fontFamily = Round, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em),
        title = TextStyle(fontFamily = Round, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        body = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Round, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp),
        caption = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
    )

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B4A5A), Oc.Deep, Oc.Abyss)))
            val light = Offset(size.width * 0.85f, -size.height * 0.05f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF7FF0E0).copy(alpha = 0.16f), Color.Transparent), light, size.width * 0.9f), size.width * 0.9f, light)
            drawOceanWaves(size.height * 0.88f, t = 0f, bubbles = 10, layers = 3)
            drawRect(Oc.Abyss.copy(alpha = 0.3f))
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Box(modifier.fillMaxWidth()) {
            // A wavy top edge.
            Canvas(Modifier.matchParentSize()) {
                val amp = 4f * density
                val p = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, amp)
                    var x = 0f
                    while (x <= size.width) { lineTo(x, amp + sin(x / size.width * 6f * kotlin.math.PI.toFloat()) * amp); x += 6f }
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(p, Oc.Card)
                val crest = Path().apply {
                    moveTo(0f, amp)
                    var x = 0f
                    while (x <= size.width) { lineTo(x, amp + sin(x / size.width * 6f * kotlin.math.PI.toFloat()) * amp); x += 6f }
                }
                drawPath(crest, Oc.Teal, alpha = 0.6f, style = Stroke(1.4f * density))
            }
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 6.dp).height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Oc.Abyss else Oc.Faint, label = "tab")
                    val bubble by animateColorAsState(if (selected) Oc.Teal else Color.Transparent, label = "bubble")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(width = 52.dp, height = 30.dp).clip(RoundedCornerShape(15.dp)).background(bubble), contentAlignment = Alignment.Center) {
                            Icon(tab.icon, null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(tab.label, style = type.caption.copy(fontSize = 10.sp), color = if (selected) Oc.Foam else Oc.Faint)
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
                    val horizon = size.height * 0.56f
                    drawOceanSky(horizon, size.width * 0.78f, size.width * 0.1f, clock.phase * 4f, level)
                    drawOceanWaves(horizon, clock.phase * 6f, level, sunX = size.width * 0.78f)
                }
            }
            HeroHeader(onSettings, tint = Oc.Foam) {
                HeroTitle(
                    mascot = { Mascot { oceanWhaleMascot(it) } },
                    title = { HeroBrand("CentiMusic", base = Oc.Foam, accent = Oc.Sand, style = type.brand, fontSize = 22f, accents = listOf(Oc.Teal, Oc.Sand, Oc.Coral)) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(
                    lines.first().trimEnd(','),
                    style = type.hero.copy(fontSize = if (compact) 28.sp else 32.sp, lineHeight = if (compact) 34.sp else 38.sp),
                    color = Oc.Foam,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                val name = lines.drop(1).joinToString(" ")
                Text(
                    buildAnnotatedString {
                        if (name.isNotBlank()) append("$name · ")
                        append("Let the music ")
                        withStyle(SpanStyle(color = Oc.Sand, fontWeight = FontWeight.Bold)) { append("roll in") }
                    },
                    style = type.bodySmall,
                    color = Oc.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = OceanNowPlaying(model)
}

@Composable
private fun OceanNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(Modifier.fillMaxSize().background(Oc.Abyss)) {
        // Sky and sea; the waves roll with the music.
        Canvas(Modifier.fillMaxSize()) {
            val horizon = size.height * 0.5f
            drawOceanSky(horizon, size.width * 0.82f, size.width * 0.08f, model.motion.phase * 0.5f)
            val level = if (model.pulse.mode == PulseMode.LIVE) model.pulse.level else 0f
            drawOceanWaves(horizon, model.motion.phase * 0.9f, level, sunX = size.width * 0.82f, bubbles = 18)
        }
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = Oc.Foam, title = {
                Text("Now drifting", style = type.brand.copy(fontSize = 17.sp, lineHeight = 21.sp), maxLines = 1, color = Oc.Foam)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = Oc.Sand)
            }) { PlayerTopActions(model, tint = Oc.Foam, dim = Oc.Muted) }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val side = area * OCEAN_ART
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = OCEAN_ART * 1.14f,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = Oc.Foam,
                        accent = Oc.Teal,
                        restColor = Oc.Sand,
                        accent2 = Oc.Sand,
                    )
                    // A brass porthole round the cover.
                    Canvas(Modifier.size(side * 1.14f)) {
                        val r = size.minDimension / 2f
                        drawCircle(Brush.linearGradient(listOf(Color(0xFFF7E3BC), Oc.Sand, Color(0xFFB8935A)), Offset(0f, 0f), Offset(size.width, size.height)), r)
                        drawCircle(Color(0xFF8C6E3E), r, style = Stroke(1.5f * density))
                        for (i in 0 until 10) {
                            val a = i * 36f * kotlin.math.PI.toFloat() / 180f
                            val p = Offset(center.x + kotlin.math.cos(a) * r * 0.93f, center.y + sin(a) * r * 0.93f)
                            drawCircle(Color(0xFF8C6E3E), r * 0.03f, p)
                            drawCircle(Color.White, r * 0.012f, Offset(p.x - r * 0.008f, p.y - r * 0.008f), alpha = 0.6f)
                        }
                    }
                    Box(Modifier.size(side).clip(CircleShape)) {
                        NowPlayingArtwork(model, side, Modifier.fillMaxSize(), rotate = false)
                        // Glass glare.
                        Canvas(Modifier.fillMaxSize()) {
                            drawArc(Color.White, 200f, 50f, false, Offset(size.width * 0.12f, size.height * 0.12f), Size(size.width * 0.76f, size.height * 0.76f), alpha = 0.35f, style = Stroke(4f * density, cap = StrokeCap.Round))
                        }
                    }
                }
            }

            PlayerTitle(
                model,
                titleStyle = type.trackTitle,
                artistStyle = type.body,
                titleColor = Oc.Foam,
                artistColor = Oc.Sand,
                heartOn = Oc.Coral,
                heartOff = Oc.Muted,
                modifier = Modifier.padding(start = PlayerSide, end = Spacing.s),
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerSeek(
                model,
                track = Oc.Foam.copy(alpha = 0.2f),
                played = Oc.Teal,
                thumb = Oc.Foam,
                timeStyle = type.dotCaption,
                timeColor = Oc.Muted,
                activeTime = Oc.Sand,
                modifier = Modifier.padding(horizontal = PlayerSide),
                thickness = 4.dp,
                thumbRadius = 6.dp,
                playedBrush = Brush.horizontalGradient(listOf(Oc.Teal, Color(0xFF7FF0E0))),
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerTransport(model, ink = Oc.Foam, on = Oc.Sand, off = Oc.Faint, modifier = Modifier.padding(horizontal = Spacing.l)) {
                // A life ring.
                Box(Modifier.size(76.dp).springClick(onClick = model.actions.togglePlay), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val ring = r * 0.3f
                        drawCircle(Oc.Abyss.copy(alpha = 0.35f), r, Offset(center.x, center.y + 3f * density))
                        drawCircle(Color.White, r - ring / 2f, style = Stroke(ring))
                        for (k in 0 until 4) {
                            drawArc(Oc.Coral, k * 90f + 25f, 40f, false, Offset(ring / 2f, ring / 2f), Size(size.width - ring, size.height - ring), style = Stroke(ring))
                        }
                        drawCircle(Oc.Teal, r - ring)
                    }
                    PlayPauseGlyph(model, Oc.Abyss, 24.dp)
                }
            }
            Spacer(Modifier.height(Spacing.s))
            OceanUpNext(model)
            SpectrumFooter(model.pulse)
        }
    }
}

/** The next song on a frosted sea-glass card; tap to open the queue. */
@Composable
private fun OceanUpNext(model: NowPlayingModel) {
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.s)
            .clip(shape)
            .background(Oc.Foam.copy(alpha = 0.1f))
            .border(1.dp, Oc.Foam.copy(alpha = 0.22f), shape)
            .springClick(onClick = model.actions.openQueue)
            .padding(horizontal = Spacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.centimusic.player.ui.components.Artwork(next, Modifier.size(34.dp), corner = 17.dp, sizeHint = 48.dp)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text("Next wave", style = NmTheme.type.dotCaption.copy(fontSize = 9.sp), color = Oc.Sand)
            Text("${next.title} · ${next.artist}", style = NmTheme.type.bodySmall, color = Oc.Foam, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(NmIcons.Queue, null, tint = Oc.Muted, modifier = Modifier.size(18.dp))
    }
}

private const val OCEAN_ART = 0.6f
