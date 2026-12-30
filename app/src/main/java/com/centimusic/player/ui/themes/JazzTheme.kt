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
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign

/**
 * Jazz Noir: a smoky late-night club. Black walls, wine curtains, a spotlight and brass gold,
 * Limelight marquee titles with Playfair and Inter, a spinning record and a saxophone cat.
 */
object JazzTheme : ThemeUi {
    override val mode = ThemeMode.JAZZ
    override val kitTheme = KitThemeMode.JAZZ
    override val cardCorner: Dp = 6.dp
    override fun thumbCorner(size: Dp): Dp = size * 0.1f

    override val colors = NmColors(
        isDark = true,
        background = Jz.Black,
        surface = Jz.Card,
        surfaceHigh = Jz.Raised,
        textPrimary = Jz.Cream,
        textSecondary = Jz.Muted,
        textTertiary = Jz.Faint,
        accent = Jz.Gold,
        onAccent = Jz.Black,
        divider = Jz.Line,
        inverse = Jz.Gold,
        onInverse = Jz.Black,
        accent2 = Jz.WineHi,
        accent3 = Jz.Brass,
    )

    private val Marquee = FontFamily(Font(com.centimusic.player.R.font.limelight_regular, FontWeight.Normal))
    private val Serif = FontFamily(
        Font(com.centimusic.player.R.font.playfair_semibold, FontWeight.SemiBold),
        Font(com.centimusic.player.R.font.playfair_bold, FontWeight.Bold),
    )
    private val Inter = FontFamily(
        Font(com.centimusic.player.R.font.inter_regular, FontWeight.Normal),
        Font(com.centimusic.player.R.font.inter_medium, FontWeight.Medium),
        Font(com.centimusic.player.R.font.inter_semibold, FontWeight.SemiBold),
    )
    override val type: NmType by NmType(
        hero = TextStyle(fontFamily = Marquee, fontSize = 34.sp, lineHeight = 40.sp),
        screenTitle = TextStyle(fontFamily = Marquee, fontSize = 30.sp, lineHeight = 36.sp),
        trackTitle = TextStyle(fontFamily = Marquee, fontSize = 26.sp, lineHeight = 32.sp),
        brand = TextStyle(fontFamily = Marquee, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = 0.04.em),
        sectionTitle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp),
        dotCaption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.22.em),
        title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
        body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.04.em),
        caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
    )

    @Composable
    override fun Backdrop() {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawJazzClub(Offset(size.width * 0.82f, size.height * 0.12f), size.width * 0.3f, t = 0f, curtains = false)
            drawRect(Jz.Black.copy(alpha = 0.35f))
        }
    }

    @Composable
    override fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier) {
        val haptics = rememberHaptics()
        Column(modifier.fillMaxWidth().background(Jz.Black).navigationBarsPadding()) {
            // Gold double rule.
            Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Jz.Gold, Color.Transparent))))
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Jz.Gold.copy(alpha = 0.4f), Color.Transparent))))
            Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTabs.forEach { tab ->
                    val selected = tab.route == selectedTab
                    val tint by animateColorAsState(if (selected) Jz.Gold else Jz.Faint, label = "tab")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { if (!selected) haptics.tick(); onSelect(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // A deco diamond above the selected tab.
                        Canvas(Modifier.size(width = 30.dp, height = 6.dp)) {
                            if (!selected) return@Canvas
                            val c = center
                            val d = size.height / 2f
                            drawLine(Jz.Gold, Offset(0f, c.y), Offset(c.x - d * 1.6f, c.y), 1f * density)
                            drawLine(Jz.Gold, Offset(c.x + d * 1.6f, c.y), Offset(size.width, c.y), 1f * density)
                            drawPath(Path().apply { moveTo(c.x, 0f); lineTo(c.x + d, c.y); lineTo(c.x, size.height); lineTo(c.x - d, c.y); close() }, Jz.Gold)
                        }
                        Spacer(Modifier.height(3.dp))
                        Icon(tab.icon, null, tint = tint, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(2.dp))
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
                    val rc = Offset(size.width * 0.82f, size.height * 0.32f)
                    val rr = size.width * 0.16f
                    drawJazzClub(rc, rr, t = clock.phase * 4f, level = level)
                    drawJazzRecord(rc, rr, spin = clock.phase * 120f)
                    for (k in 0 until 3) {
                        val life = (clock.phase * 0.8f + k / 3f) % 1f
                        jazzNote(Offset(rc.x - rr * (0.9f + 0.4f * life), rc.y - rr * (0.4f + 1.1f * life)), 7f * density, (1f - life) * 0.9f)
                    }
                }
            }
            HeroHeader(onSettings, tint = Jz.Cream) {
                HeroTitle(
                    mascot = { Mascot { jazzCatMascot(it) } },
                    title = { HeroBrand("CentiMusic", base = Jz.Cream, accent = Jz.Gold, style = type.brand, fontSize = 24f) },
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl)) {
                val lines = greeting.split("\n")
                Text(
                    lines.first().trimEnd(','),
                    style = type.hero.copy(fontSize = if (compact) 30.sp else 34.sp, lineHeight = if (compact) 36.sp else 40.sp),
                    color = Jz.Cream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                val name = lines.drop(1).joinToString(" ")
                Text(
                    buildAnnotatedString {
                        if (name.isNotBlank()) append("$name · ")
                        append("The band is ")
                        withStyle(SpanStyle(color = Jz.Gold, fontWeight = FontWeight.SemiBold)) { append("warming up") }
                    },
                    style = type.bodySmall,
                    color = Jz.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s))
                Canvas(Modifier.size(width = 72.dp, height = 8.dp)) {
                    val y = size.height / 2f
                    drawLine(Jz.Gold, Offset(0f, y), Offset(size.width * 0.42f, y), 1f * density)
                    drawLine(Jz.Gold, Offset(size.width * 0.58f, y), Offset(size.width, y), 1f * density)
                    drawPath(Path().apply { moveTo(size.width / 2f, 0f); lineTo(size.width / 2f + y, y); lineTo(size.width / 2f, size.height); lineTo(size.width / 2f - y, y); close() }, Jz.Gold)
                }
            }
        }
    }

    @Composable
    override fun NowPlaying(model: NowPlayingModel) = JazzNowPlaying(model)
}

@Composable
private fun JazzNowPlaying(model: NowPlayingModel) {
    val type = NmTheme.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val arm by animateFloatAsState(if (model.playback.isPlaying) 1f else 0f, tween(700), label = "tonearm")
    Box(Modifier.fillMaxSize().background(Jz.Black)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawJazzClub(Offset(size.width * 0.5f, size.height * 0.36f), size.width * 0.42f, t = 0f, pelmet = false)
        }
        PlayerColumn(Modifier.fillMaxSize().screenInsets()) {
            NowPlayingTopBar(model, closeTint = Jz.Cream, title = {
                Text("Now spinning", style = type.brand.copy(fontSize = 18.sp, lineHeight = 22.sp), maxLines = 1, color = Jz.Gold)
                if (model.status.isNotEmpty()) Text(model.status, style = type.caption, color = Jz.WineHi)
            }) { PlayerTopActions(model, tint = Jz.Cream, dim = Jz.Muted) }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.m).nowPlayingGestures(model, scope) { haptics.gesture() },
                contentAlignment = Alignment.Center,
            ) {
                val area = minOf(maxWidth, maxHeight)
                val label = area * JAZZ_RECORD * 0.64f
                Box(Modifier.size(area), contentAlignment = Alignment.Center) {
                    PulseHalo(
                        pulse = model.pulse,
                        artworkFraction = JAZZ_RECORD,
                        timeSec = { model.motion.phase },
                        modifier = Modifier.fillMaxSize(),
                        dotColor = Jz.Cream,
                        accent = Jz.Gold,
                        restColor = Jz.Gold,
                        accent2 = Jz.WineHi,
                    )
                    // The record, turning while it plays.
                    Canvas(Modifier.size(area)) {
                        drawJazzRecord(center, size.minDimension / 2f * JAZZ_RECORD, spin = model.motion.phase * 90f, label = false)
                    }
                    // The cover is the record's label.
                    Box(Modifier.size(label).clip(CircleShape).border(2.dp, Jz.Gold, CircleShape)) {
                        NowPlayingArtwork(model, label, Modifier.fillMaxSize(), degreesPerSecond = 90f, breathe = false)
                    }
                    Canvas(Modifier.size(10.dp)) { drawCircle(Jz.Black); drawCircle(Jz.Gold, style = Stroke(1.5f * density)) }
                    // The tonearm swings onto the record when the music starts.
                    Canvas(Modifier.size(area)) {
                        val rr = size.minDimension / 2f * JAZZ_RECORD
                        val pivot = Offset(center.x + rr * 1.02f, center.y - rr * 0.92f)
                        drawCircle(Jz.Raised, 14f * density, pivot)
                        drawCircle(Jz.Gold, 14f * density, pivot, style = Stroke(2f * density))
                        // Lifted off the record when paused; resting on the outer grooves when playing.
                        rotate(-10f + 28f * arm, pivot) {
                            val elbow = Offset(pivot.x - rr * 0.02f, pivot.y + rr * 0.5f)
                            val head = Offset(pivot.x - rr * 0.1f, pivot.y + rr * 0.7f)
                            drawLine(Jz.Gold, pivot, elbow, 4f * density, StrokeCap.Round)
                            drawLine(Jz.Gold, elbow, head, 4f * density, StrokeCap.Round)
                            rotate(35f, head) {
                                drawRoundRect(Jz.Brass, Offset(head.x - 6f * density, head.y - 10f * density), Size(12f * density, 20f * density), androidx.compose.ui.geometry.CornerRadius(3f * density))
                            }
                        }
                        drawCircle(Jz.Gold, 4f * density, pivot)
                    }
                }
            }

            PlayerTitle(
                model,
                titleStyle = type.trackTitle,
                artistStyle = type.body.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                titleColor = Jz.Cream,
                artistColor = Jz.Gold,
                heartOn = Jz.WineHi,
                heartOff = Jz.Muted,
                centered = true,
                kicker = model.trackLabel.takeIf { it.isNotEmpty() }?.let { "SIDE A  ·  TRACK $it" },
                kickerStyle = type.dotCaption,
                kickerColor = Jz.Muted,
                modifier = Modifier.padding(horizontal = Spacing.s),
                leading = { NmIconButton(NmIcons.PlaylistAdd, "Add to playlist", model.actions.addToPlaylist, tint = Jz.Muted, iconSize = 21.dp) },
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerSeek(
                model,
                track = Jz.Line,
                played = Jz.Gold,
                thumb = Jz.Gold,
                timeStyle = type.dotCaption,
                timeColor = Jz.Muted,
                activeTime = Jz.Gold,
                modifier = Modifier.padding(horizontal = PlayerSide),
                thickness = 2.dp,
                thumbRadius = 6.dp,
                thumbRing = Jz.Black,
            )
            Spacer(Modifier.height(Spacing.s))
            PlayerTransport(model, ink = Jz.Cream, on = Jz.Gold, off = Jz.Faint, modifier = Modifier.padding(horizontal = Spacing.l)) {
                Box(
                    Modifier
                        .size(76.dp)
                        .border(1.dp, Jz.Gold.copy(alpha = 0.5f), CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFFE8C766), Jz.Gold, Jz.Brass)))
                        .springClick(onClick = model.actions.togglePlay),
                    contentAlignment = Alignment.Center,
                ) { PlayPauseGlyph(model, Jz.Black) }
            }
            Spacer(Modifier.height(Spacing.s))
            JazzUpNext(model)
            SpectrumFooter(model.pulse)
        }
    }
}

/** The next song on the setlist, in a black card with gold deco corners; tap to open the queue. */
@Composable
private fun JazzUpNext(model: NowPlayingModel) {
    val next = model.playback.upNext.firstOrNull()?.song ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.s)
            .background(Jz.Card)
            .border(1.dp, Jz.Line)
            .springClick(onClick = model.actions.openQueue)
            .drawDecoCorners()
            .padding(horizontal = Spacing.m, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("NEXT ON THE SETLIST", style = NmTheme.type.dotCaption.copy(fontSize = 8.sp), color = Jz.Gold)
        Spacer(Modifier.width(Spacing.m))
        Text("${next.title} · ${next.artist}", style = NmTheme.type.bodySmall, color = Jz.Cream, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(NmIcons.Queue, null, tint = Jz.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Little gold L-shaped corners, art-deco style. */
private fun Modifier.drawDecoCorners(): Modifier = this.then(
    Modifier.drawWithContentCompat {
        val l = 8f * density
        val s = 1.5f * density
        val w = size.width
        val h = size.height
        for ((x, y, dx, dy) in listOf(Quad(0f, 0f, 1f, 1f), Quad(w, 0f, -1f, 1f), Quad(0f, h, 1f, -1f), Quad(w, h, -1f, -1f))) {
            drawLine(Jz.Gold, Offset(x, y), Offset(x + dx * l, y), s)
            drawLine(Jz.Gold, Offset(x, y), Offset(x, y + dy * l), s)
        }
    },
)

private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)

private fun Modifier.drawWithContentCompat(block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit): Modifier =
    this.then(androidx.compose.ui.Modifier.drawWithContent { drawContent(); block() })

private const val JAZZ_RECORD = 0.74f
