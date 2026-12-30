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

/**
 * Lo-fi Café: a cosy corner on a rainy evening. Latte cream paper, espresso ink, caramel and sage,
 * a hand-written Caveat headline over rounded Nunito, and a steaming mug for a mascot.
 */
object CafeTheme : ThemeUi {
    override val mode = ThemeMode.CAFE
    override val kitTheme = KitThemeMode.CAFE
    override val cardCorner: Dp = 18.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.26f

    override val colors = NmColors(
        isDark = false,
        background = Cf.Paper,
        surface = Cf.Cream,
        surfaceHigh = Cf.Latte,
        textPrimary = Cf.Ink,
        textSecondary = Cf.Muted,
        textTertiary = Cf.Faint,
        accent = Cf.Caramel,
        onAccent = Color.White,
        divider = Cf.Line,
        inverse = Cf.Ink,
        onInverse = Cf.Paper,
        accent2 = Cf.Sage,
        accent3 = Cf.Rose,
    )

    private val Hand = FontFamily(
        Font(com.centimusic.player.R.font.caveat_semibold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.caveat_bold, FontWeight.Bold),
    )
    private val Round = FontFamily(
        Font(com.centimusic.player.R.font.nunito_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.nunito_semibold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.nunito_bold, FontWeight.Bold),
    )
    override val type: NmType by NmType(
        hero = TextStyle(fontFamily = Hand, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp),
        screenTitle = TextStyle(fontFamily = Hand, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 42.sp),
        trackTitle = TextStyle(fontFamily = Hand, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp),
        brand = TextStyle(fontFamily = Hand, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 26.sp),
        sectionTitle = TextStyle(fontFamily = Round, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp),
        dotCaption = TextStyle(fontFamily = Round, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.08.em),
        title = TextStyle(fontFamily = Round, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        body = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Round, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp),
        caption = TextStyle(fontFamily = Round, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
    )

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF7EFE3), Cf.Paper, Color(0xFFEFE2CF))))
            // A soft lamp glow in the corner and a faint coffee ring.
            val lamp = Offset(size.width * 0.92f, size.height * 0.06f)
            drawCircle(Brush.radialGradient(listOf(Cf.Lamp.copy(alpha = 0.3f), Color.Transparent), lamp, size.width * 0.6f), size.width * 0.6f, lamp)
            val ring = Offset(size.width * 0.1f, size.height * 0.88f)
            drawCircle(Cf.Caramel, size.width * 0.14f, ring, alpha = 0.08f, style = Stroke(5f * density))
            drawCircle(Cf.Caramel, size.width * 0.13f, ring, alpha = 0.05f, style = Stroke(2f * density))
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Spacing.l, vertical = Spacing.s)) {
            val shape = RoundedCornerShape(28.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, shape, ambientColor = Cf.Ink.copy(alpha = 0.2f), spotColor = Cf.Ink.copy(alpha = 0.25f))
                    .clip(shape)
                    .background(Cf.Cream)
                    .border(1.dp, Cf.Line, shape)
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val bg by animateColorAsState(if (selected) Cf.Caramel else Color.Transparent, label = "tabBg")
                    val tint by animateColorAsState(if (selected) Color.White else Cf.Muted, label = "tab")
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(bg)
                                .clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(tab.icon, null, tint = tint, modifier = Modifier.size(20.dp))
                            if (selected) {
                                Spacer(Modifier.width(6.dp))
                                Text(tab.label, style = type.label, color = tint, maxLines = 1)
                            }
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
        Box(modifier.fillMaxWidth().clipToBounds().height(if (compact) 250.dp else 290.dp)) {
            Box(Modifier.fillMaxSize().fadeBottom(64.dp)) {
                Canvas(Modifier.heroScene(if (compact) 300.dp else 360.dp)) {
                    val level = if (pulse.mode == PulseMode.LIVE) pulse.level else 0f
                    val ww = size.width * 0.3f
                    drawCafeScene(
                        Rect(Offset(size.width * 0.66f, size.height * 0.2f), Size(ww, ww * 1.1f)),
                        t = clock.phase * 4f,
                        level = level,
                        lamp = Offset(size.width * 0.56f, size.height * 0.27f),
                    )
                }
            }
            HeroHeader(onSettings, tint = Cf.Ink) {
                HeroTitle(
                    mascot = { Mascot { cafeMugMascot(it) } },
                    title = { HeroBrand("CentiMusic", base = Cf.Ink, accent = Cf.Caramel, style = type.brand, fontSize = 30f) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(
                    lines.first().trimEnd(','),
                    style = type.hero.copy(fontSize = if (compact) 38.sp else 44.sp, lineHeight = if (compact) 40.sp else 46.sp),
                    color = Cf.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.xs))
                val name = lines.drop(1).joinToString(" ")
                Text(
                    buildAnnotatedString {
                        if (name.isNotBlank()) append("$name · ")
                        append("Pour a cup, ")
                        withStyle(SpanStyle(color = Cf.Caramel, fontWeight = FontWeight.Bold)) { append("press play") }
                    },
                    style = type.bodySmall,
                    color = Cf.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = CafeNowPlaying(model)
}

@Composable
private fun CafeNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(Modifier.fillMaxSize().background(Cf.Paper)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF7EFE3), Cf.Paper, Color(0xFFEDDFCB))))
            val lamp = Offset(size.width * 0.5f, size.height * 0.3f)
            drawCircle(Brush.radialGradient(listOf(Cf.Lamp.copy(alpha = 0.28f), Color.Transparent), lamp, size.width * 0.75f), size.width * 0.75f, lamp)
        }
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = Cf.Ink, title = {
                Text("Now brewing", style = type.brand.copy(fontSize = 24.sp, lineHeight = 26.sp), maxLines = 1, color = Cf.Ink)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = Cf.Caramel)
            }) { PlayerTopActions(model, tint = Cf.Ink, dim = Cf.Muted) }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val side = area * CAFE_ART
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = CAFE_ART * 1.18f,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = Cf.Ink,
                        accent = Cf.Caramel,
                        restColor = Cf.Caramel,
                        accent2 = Cf.Sage,
                    )
                    // The cover as a cup seen from above: a saucer, the rim and a handle.
                    Canvas(Modifier.size(side * 1.2f)) {
                        val c = center
                        val r = size.minDimension / 2f
                        drawCircle(Cf.Ink.copy(alpha = 0.10f), r * 0.98f, Offset(c.x + 3f * density, c.y + 6f * density))
                        drawCircle(Cf.Cream, r * 0.96f, c)
                        drawCircle(Cf.Line, r * 0.96f, c, style = Stroke(1.5f * density))
                        drawCircle(Cf.Line, r * 0.86f, c, style = Stroke(1f * density))
                        // Handle at four o'clock.
                        val hx = c.x + r * 0.8f
                        val hy = c.y + r * 0.42f
                        drawRoundRect(Cf.Cream, Offset(hx - r * 0.1f, hy - r * 0.08f), Size(r * 0.28f, r * 0.16f), androidx.compose.ui.geometry.CornerRadius(r * 0.08f))
                        drawRoundRect(Cf.Ink.copy(alpha = 0.25f), Offset(hx - r * 0.1f, hy - r * 0.08f), Size(r * 0.28f, r * 0.16f), androidx.compose.ui.geometry.CornerRadius(r * 0.08f), style = Stroke(1.2f * density))
                        drawCircle(Color.White, side.toPx() / 2f + r * 0.06f, c)
                        drawCircle(Cf.Caramel, side.toPx() / 2f + r * 0.06f, c, style = Stroke(2.4f * density))
                    }
                    Box(Modifier.size(side).clip(CircleShape)) {
                        NowPlayingArtwork(model, side, Modifier.fillMaxSize(), degreesPerSecond = 4f)
                    }
                    // Steam curling up over the cup while it plays.
                    Canvas(Modifier.size(area)) {
                        val t = model.motion.phase
                        val top = center.y - side.toPx() * 0.66f
                        val lift = if (model.playback.isPlaying) 1f else 0.4f
                        for (k in 0 until 3) {
                            val x0 = center.x + (k - 1) * side.toPx() * 0.16f
                            val life = (t * 0.25f + k / 3f) % 1f
                            val p = Path().apply {
                                moveTo(x0, top)
                                cubicTo(x0 - 14f * density, top - 20f * density, x0 + 14f * density, top - 34f * density, x0 + sin(t + k) * 8f * density, top - 52f * density * lift)
                            }
                            drawPath(p, Cf.Muted, alpha = (0.5f - 0.35f * life) * lift, style = Stroke(2.4f * density, cap = StrokeCap.Round))
                        }
                    }
                }
            }

            PlayerTitle(
                model,
                titleStyle = type.trackTitle,
                artistStyle = type.body,
                titleColor = Cf.Ink,
                artistColor = Cf.Caramel,
                heartOn = Cf.Rose,
                heartOff = Cf.Muted,
                modifier = Modifier.padding(start = PlayerSide, end = Spacing.s),
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerSeek(
                model,
                track = Cf.Line,
                played = Cf.Caramel,
                thumb = Cf.Ink,
                timeStyle = type.dotCaption,
                timeColor = Cf.Muted,
                activeTime = Cf.Caramel,
                modifier = Modifier.padding(horizontal = PlayerSide),
                thickness = 5.dp,
                thumbRadius = 7.dp,
                thumbRing = Cf.Cream,
            )
            Spacer(Modifier.height(Spacing.s))
            // Controls on a little wooden tray.
            Box(
                Modifier
                    .padding(horizontal = Spacing.m)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(36.dp))
                    .background(Cf.Cream)
                    .border(1.dp, Cf.Line, RoundedCornerShape(36.dp))
                    .padding(horizontal = Spacing.s, vertical = 6.dp),
            ) {
                PlayerTransport(model, ink = Cf.Ink, on = Cf.Caramel, off = Cf.Faint) {
                    Box(
                        Modifier
                            .size(66.dp)
                            .shadow(8.dp, CircleShape, spotColor = Cf.Ink.copy(alpha = 0.4f))
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(Color(0xFF5A4134), Cf.Ink)))
                            .springClick(onClick = model.actions.togglePlay),
                        contentAlignment = Alignment.Center,
                    ) { PlayPauseGlyph(model, Cf.Paper) }
                }
            }
            Spacer(Modifier.height(Spacing.m))
            CafeUpNext(model)
            SpectrumFooter(model.pulse)
        }
    }
}

/** "Up next" chalked on a little blackboard menu; tap to open the queue. */
@Composable
private fun CafeUpNext(model: NowPlayingModel) {
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.s)
            .clip(shape)
            .background(Color(0xFF34403A))
            .border(3.dp, Cf.Wood, shape)
            .springClick(onClick = model.actions.openQueue)
            .padding(horizontal = Spacing.m, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Next up", style = NmTheme.type.brand.copy(fontSize = 20.sp, lineHeight = 22.sp), color = Cf.Lamp)
        Spacer(Modifier.width(Spacing.m))
        Text("${next.title} · ${next.artist}", style = NmTheme.type.bodySmall, color = Color(0xFFF1EDE4), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(NmIcons.Queue, null, tint = Color(0xFFC9D1CB), modifier = Modifier.size(18.dp))
    }
}

private const val CAFE_ART = 0.56f
