package com.centimusic.player.ui.themes

import com.centimusic.player.ui.theme.screenInsets
import com.centimusic.player.ui.player.PlayerColumn
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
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
import com.centi.kit.look.ThemeMode as KitThemeMode
import com.centi.kit.theme.CentiFont

/** The colours of a [SceneTheme]. */
class SceneColors(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val raised: Color,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val accent2: Color,
    val accent3: Color,
)

/**
 * The frame the later themes (Retro Arcade to Classical Concert Hall) are built on. The layout is
 * shared, but each theme brings its own scenery, nav-bar marker, cover frame, play button,
 * mascot, kicker lines and particles, so every one looks like a different app.
 */
abstract class SceneTheme(
    final override val mode: ThemeMode,
    final override val kitTheme: KitThemeMode,
    val c: SceneColors,
    display: FontFamily,
    body: FontFamily,
    final override val cardCorner: Dp,
    private val thumbRatio: Float,
    displayWeight: FontWeight = FontWeight.Bold,
    displayScale: Float = 1f,
    displayTracking: Float = 0f,
) : ThemeUi {
    override fun thumbCorner(size: Dp): Dp = size * thumbRatio

    override val colors = NmColors(
        isDark = c.isDark,
        background = c.bg,
        surface = c.card,
        surfaceHigh = c.raised,
        textPrimary = c.ink,
        textSecondary = c.muted,
        textTertiary = c.faint,
        accent = c.accent,
        onAccent = c.onAccent,
        divider = c.line,
        inverse = c.accent,
        onInverse = c.onAccent,
        accent2 = c.accent2,
        accent3 = c.accent3,
    )

    /** The theme's own type, or the font chosen in Settings. */
    override val type: NmType get() = ownType.inFont(CentiFont.choice)

    private val ownType: NmType = run {
        fun d(size: Float) = TextStyle(
            fontFamily = display,
            fontWeight = displayWeight,
            fontSize = (size * displayScale).sp,
            lineHeight = (size * displayScale * 1.2f).sp,
            letterSpacing = displayTracking.em,
        )
        NmType(
            hero = d(32f),
            screenTitle = d(28f),
            trackTitle = d(24f),
            brand = d(19f),
            sectionTitle = d(17f),
            dotCaption = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em),
            title = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
            body = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
            bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
            label = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp),
            caption = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
        )
    }

    // ---- Scenery --------------------------------------------------------------------------------

    /** Behind every screen. Keep the middle calm so lists stay readable. */
    abstract fun DrawScope.backdrop()

    /** The home header scene; [t] is a slow clock, [level] the live loudness (0 when paused). */
    abstract fun DrawScope.hero(t: Float, level: Float)

    /** The theme's mascot, drawn into a square. */
    abstract fun DrawScope.mascot(t: Float)

    /** A small particle: the like burst, the section marker and the track-change shower use it. */
    abstract fun DrawScope.token(center: Offset, r: Float, i: Int)

    /** The track-change transition over the cover; [p] runs 0 to 1. */
    open fun DrawScope.transition(p: Float) {
        val fade = if (p < 0.5f) p * 2f else (1f - p) * 2f
        drawRect(c.bg, alpha = 0.35f * fade)
        for (i in 0 until 14) {
            val x = size.width * ((i * 0.37f + 0.1f) % 1f)
            val y = -size.height * 0.1f + size.height * 1.2f * ((p * (1.2f + (i % 3) * 0.25f) + i * 0.07f) % 1.2f)
            token(Offset(x, y), size.minDimension * 0.05f, i)
        }
    }

    /** The second half of the home greeting: plain text, then the highlighted words. */
    abstract val tagline: Pair<String, String>

    /** What the Now Playing header says. */
    abstract val npTitle: String

    /** Label on the next-song card. */
    abstract val upNextLabel: String

    /** A line above the song title, or null. */
    open fun kicker(model: NowPlayingModel): String? = null

    /** Behind the whole Now Playing screen. */
    abstract fun DrawScope.npBackground(t: Float, level: Float)

    /** Drawn round the cover; [art] is where the cover sits in this canvas. */
    open fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {}

    /** Drawn on top of the cover, clipped to it. */
    open fun DrawScope.artOver(t: Float, level: Float) {}

    /** The play button's face, drawn into a [playSize] square. */
    abstract fun DrawScope.playFace(t: Float, playing: Boolean)

    open val playSize: Dp = 76.dp
    open val playGlyph: Color get() = c.onAccent

    /** Share of the square stage the cover takes. */
    open val artFraction: Float = 0.6f
    open val artShape: Shape = RoundedCornerShape(50)
    /** Corner the cover itself is drawn with (for its track-change clip). */
    open fun artCorner(size: DpSize): Dp = size.width / 2

    /** Cover size on a square stage [area] wide; override for a wide label (Cassette) or a poster. */
    open fun artSize(area: Dp): DpSize = DpSize(area * artFraction, area * artFraction)

    /** Vertical nudge of the cover inside its stage, as a share of the stage. */
    open val artShiftY: Float = 0f
    open val haloFraction: Float get() = artFraction * 1.16f
    open val rotateArt: Boolean = false

    open val seekPlayed: Brush get() = Brush.horizontalGradient(listOf(c.accent, c.accent2))
    open val seekThumb: Color get() = c.ink
    open val seekThickness: Dp = 4.dp
    /** The played part of the seek line ripples while music plays. */
    open val seekWave: Boolean = false
    open val upNextShape: Shape = RoundedCornerShape(18.dp)
    open val npInk: Color get() = c.ink
    open val npMuted: Color get() = c.muted
    open val pulseDot: Color get() = c.ink
    open val pulseAccent: Color get() = c.accent
    open val pulseAccent2: Color get() = c.accent2
    open val heartOn: Color get() = c.accent3
    open val upNextBg: Color get() = c.card.copy(alpha = 0.85f)

    // ---- Nav bar --------------------------------------------------------------------------------

    /** Fill behind the tabs. */
    open fun DrawScope.navBack() {
        drawRect(c.card)
        drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1f * density)
    }

    /** The marker behind the selected tab's icon, faded in by [sel]. */
    open fun DrawScope.navMark(sel: Float) {
        drawRoundRect(c.accent, alpha = sel, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f))
    }

    open val navIconOn: Color get() = c.onAccent
    open val navUpper: Boolean = false

    // ---- About and splash -----------------------------------------------------------------------

    abstract val aboutTagline: String
    abstract val quote: String
    abstract val quoteBy: String
    open val upperTitle: Boolean = false

    /** The About banner and the splash scene default to the home scene at rest. */
    open fun DrawScope.aboutScene() = hero(1.2f, 0f)
    open fun DrawScope.splashScene() = hero(1.2f, 0f)
    open val aboutMascotAt: Pair<Float, Float> = 0.28f to 0.55f

    // ---- ThemeUi --------------------------------------------------------------------------------

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) { backdrop() }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Box(modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) { navBack() }
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 4.dp).height(62.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val sel by animateFloatAsState(if (selected) 1f else 0f, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(width = 54.dp, height = 32.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) { navMark(sel) }
                            Icon(tab.icon, null, tint = androidx.compose.ui.graphics.lerp(c.faint, navIconOn, sel), modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (navUpper) tab.label.uppercase() else tab.label,
                            style = type.caption.copy(fontSize = 10.sp),
                            color = if (selected) c.ink else c.faint,
                        )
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
                    hero(clock.phase * 4f, if (pulse.mode == PulseMode.LIVE) pulse.level else 0f)
                }
            }
            HeroHeader(onSettings, tint = c.ink) {
                HeroTitle(
                    mascot = { Mascot { t -> mascot(t) } },
                    title = { HeroBrand("CentiMusic", base = c.ink, accent = c.accent, style = type.brand, fontSize = 22f * brandScale, accents = listOf(c.accent, c.accent2, c.accent3)) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                val first = lines.first().trimEnd(',')
                Text(
                    if (upperTitle) first.uppercase() else first,
                    style = type.hero.copy(fontSize = type.hero.fontSize * (if (compact) 0.88f else 1f), lineHeight = type.hero.lineHeight * (if (compact) 0.88f else 1f)),
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                val name = lines.drop(1).joinToString(" ")
                Text(
                    buildAnnotatedString {
                        if (name.isNotBlank()) append("$name · ")
                        append(tagline.first)
                        withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.Bold)) { append(tagline.second) }
                    },
                    style = type.bodySmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    /** Pixel and stencil fonts run wide; they shrink the brand a little. */
    open val brandScale: Float = 1f

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = SceneNowPlaying(this, model)
}

/** The scene theme for [mode], or null for the older hand-built themes. */
fun sceneTheme(mode: ThemeMode): SceneTheme? = themeUi(mode) as? SceneTheme

@Composable
private fun SceneNowPlaying(st: SceneTheme, model: NowPlayingModel) {
    val type = NmTheme.type
    val c = st.c
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    fun level() = if (model.pulse.mode == PulseMode.LIVE) model.pulse.level else 0f
    Box(Modifier.fillMaxSize().background(c.bg)) {
        Canvas(Modifier.fillMaxSize()) { with(st) { npBackground(model.motion.phase, level()) } }
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = st.npInk, title = {
                Text(st.npTitle, style = type.brand.copy(fontSize = type.brand.fontSize * 0.9f, lineHeight = type.brand.lineHeight * 0.9f), maxLines = 1, color = st.npInk)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = c.accent)
            }) { PlayerTopActions(model, tint = st.npInk, dim = st.npMuted) }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val art = st.artSize(area)
                val shift = area * st.artShiftY
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = st.haloFraction,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = st.pulseDot,
                        accent = st.pulseAccent,
                        restColor = st.npMuted,
                        accent2 = st.pulseAccent2,
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val w = art.width.toPx()
                        val h = art.height.toPx()
                        val cy = center.y + shift.toPx()
                        with(st) { artFrame(model.motion.phase, level(), Rect(center.x - w / 2f, cy - h / 2f, center.x + w / 2f, cy + h / 2f)) }
                    }
                    Box(Modifier.offset(y = shift).size(art).clip(st.artShape)) {
                        NowPlayingArtwork(model, art.width, Modifier.fillMaxSize(), corner = st.artCorner(art), rotate = st.rotateArt)
                        Canvas(Modifier.fillMaxSize()) { with(st) { artOver(model.motion.phase, level()) } }
                    }
                }
            }

            PlayerTitle(
                model,
                titleStyle = type.trackTitle,
                artistStyle = type.body,
                titleColor = st.npInk,
                artistColor = c.accent,
                heartOn = st.heartOn,
                heartOff = st.npMuted,
                modifier = Modifier.padding(start = PlayerSide, end = Spacing.s),
                kicker = st.kicker(model),
                kickerStyle = type.dotCaption,
                kickerColor = st.npMuted,
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerSeek(
                model,
                track = st.npInk.copy(alpha = 0.18f),
                played = c.accent,
                thumb = st.seekThumb,
                timeStyle = type.dotCaption,
                timeColor = st.npMuted,
                activeTime = c.accent,
                modifier = Modifier.padding(horizontal = PlayerSide),
                thickness = st.seekThickness,
                thumbRadius = 6.dp,
                playedBrush = st.seekPlayed,
                wave = st.seekWave,
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerTransport(model, ink = st.npInk, on = c.accent, off = st.npMuted.copy(alpha = 0.8f), modifier = Modifier.padding(horizontal = Spacing.l)) {
                Box(Modifier.size(st.playSize).springClick(onClick = model.actions.togglePlay), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) { with(st) { playFace(model.motion.phase, model.playback.isPlaying) } }
                    PlayPauseGlyph(model, st.playGlyph, 24.dp)
                }
            }
            Spacer(Modifier.height(Spacing.s))
            SceneUpNext(st, model)
            SpectrumFooter(model.pulse)
        }
    }
}

/** The next song on a card in the theme's shape; tap to open the queue. */
@Composable
private fun SceneUpNext(st: SceneTheme, model: NowPlayingModel) {
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    val c = st.c
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.s)
            .clip(st.upNextShape)
            .background(st.upNextBg)
            .border(1.dp, c.accent.copy(alpha = 0.35f), st.upNextShape)
            .springClick(onClick = model.actions.openQueue)
            .padding(horizontal = Spacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            com.centimusic.player.ui.components.Artwork(next, Modifier.size(34.dp), corner = st.thumbCorner(34.dp), sizeHint = 48.dp)
        }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(st.upNextLabel, style = NmTheme.type.dotCaption.copy(fontSize = 9.sp), color = c.accent)
            Text("${next.title} · ${next.artist}", style = NmTheme.type.bodySmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(NmIcons.Queue, null, tint = c.muted, modifier = Modifier.size(18.dp))
    }
}

/** A mascot of a scene theme for the splash, About and empty states. */
@Composable
fun SceneMascot(st: SceneTheme, modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Mascot(modifier, size = size, reactive = false) { t -> with(st) { mascot(t) } }
}
