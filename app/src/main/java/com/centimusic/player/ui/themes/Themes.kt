package com.centimusic.player.ui.themes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.navigation.Routes
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.ThemeUi

/** The theme module for [mode]. */
fun themeUi(mode: ThemeMode): ThemeUi = when (mode) {
    ThemeMode.DARK -> DarkTheme
    ThemeMode.LIGHT -> LightTheme
    ThemeMode.JARVIS -> JarvisTheme
    ThemeMode.REGGAE -> ReggaeTheme
    ThemeMode.NOTHING_DARK -> NothingDarkTheme
    ThemeMode.NOTHING_LIGHT -> NothingLightTheme
    ThemeMode.NEON -> NeonTheme
    ThemeMode.CAFE -> CafeTheme
    ThemeMode.GALAXY -> GalaxyTheme
    ThemeMode.JAZZ -> JazzTheme
    ThemeMode.OCEAN -> OceanTheme
    ThemeMode.ARCADE -> ArcadeTheme
    ThemeMode.SYNTH -> SynthTheme
    ThemeMode.FOREST -> ForestTheme
    ThemeMode.WINTER -> WinterTheme
    ThemeMode.CASSETTE -> CassetteTheme
    ThemeMode.ROCK -> RockTheme
    ThemeMode.GRAFFITI -> GraffitiTheme
    ThemeMode.KAWAII -> KawaiiTheme
    ThemeMode.WESTERN -> WesternTheme
    ThemeMode.CLASSICAL -> ClassicalTheme
    ThemeMode.CLOVER -> CloverTheme
}

data class AppTab(val route: String, val label: String, val icon: ImageVector)

/** The three main tabs; every theme's navigation bar shows these. */
val AppTabs = listOf(
    AppTab(Routes.HOME, "Home", NmIcons.Home),
    AppTab(Routes.SEARCH, "Search", NmIcons.Search),
    AppTab(Routes.LIBRARY, "Library", NmIcons.Library),
)

/** Brand row at the top of a hero, with the Settings button on the right. */
@Composable
internal fun HeroHeader(onSettings: () -> Unit, tint: Color = NmTheme.colors.textPrimary, brand: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.xs, top = Spacing.l),
        verticalAlignment = Alignment.Top,
    ) {
        Row(Modifier.weight(1f).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, content = brand)
        NmIconButton(NmIcons.MoreVertical, "Settings", onSettings, tint = tint)
    }
}

/**
 * A seek line each theme can style: [track] and [played] colours (or [playedBrush]), line
 * [thickness] and a round thumb. Tap or drag to seek; reports scrubbing through the model.
 */
@Composable
internal fun LineSeekBar(
    model: com.centimusic.player.ui.player.NowPlayingModel,
    track: Color,
    played: Color,
    thumb: Color,
    modifier: Modifier = Modifier,
    thickness: androidx.compose.ui.unit.Dp = 2.dp,
    thumbRadius: androidx.compose.ui.unit.Dp = 5.dp,
    playedBrush: androidx.compose.ui.graphics.Brush? = null,
    thumbRing: Color? = null,
) {
    val durationState = androidx.compose.runtime.rememberUpdatedState(model.playback.durationMs)
    val actions = model.actions
    var drag by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Float?>(null) }
    val target = model.progress
    val smooth by androidx.compose.animation.core.animateFloatAsState(
        target,
        if (model.playback.isPlaying) androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.LinearEasing) else androidx.compose.animation.core.tween(0),
        label = "seek",
    )
    val shown = drag ?: smooth
    androidx.compose.foundation.Canvas(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .androidx_semanticsSeek(shown) { v -> actions.seek((v * durationState.value).toLong()) }
            .pointerInputSeek(
                onTap = { f -> if (durationState.value > 0) actions.seek((f * durationState.value).toLong()) },
                onDrag = { f -> drag = f; actions.scrub(f) },
                onEnd = {
                    drag?.let { if (durationState.value > 0) actions.seek((it * durationState.value).toLong()) }
                    drag = null
                    actions.scrub(null)
                },
            ),
    ) {
        val y = size.height / 2f
        val th = thickness.toPx()
        drawLine(track, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = th, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val x = size.width * shown
        if (x > 0f) {
            if (playedBrush != null) {
                drawLine(playedBrush, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(x, y), strokeWidth = th, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            } else {
                drawLine(played, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(x, y), strokeWidth = th, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
        val r = thumbRadius.toPx() * (if (drag != null) 1.4f else 1f)
        if (thumbRing != null) drawCircle(thumbRing, radius = r + 2.5f * density, center = androidx.compose.ui.geometry.Offset(x, y))
        drawCircle(thumb, radius = r, center = androidx.compose.ui.geometry.Offset(x, y))
    }
}

private fun Modifier.androidx_semanticsSeek(value: Float, set: (Float) -> Unit): Modifier = this.semantics {
    contentDescription = "Seek"
    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
    setProgress { v -> set(v.coerceIn(0f, 1f)); true }
}

private fun Modifier.pointerInputSeek(onTap: (Float) -> Unit, onDrag: (Float) -> Unit, onEnd: () -> Unit): Modifier = this
    .pointerInput(Unit) { detectTapGestures { o -> onTap((o.x / size.width).coerceIn(0f, 1f)) } }
    .pointerInput(Unit) {
        var f = 0f
        detectHorizontalDragGestures(
            onDragStart = { o -> f = (o.x / size.width).coerceIn(0f, 1f); onDrag(f) },
            onDragEnd = onEnd,
            onDragCancel = onEnd,
        ) { change, dx ->
            change.consume()
            f = (f + dx / size.width).coerceIn(0f, 1f)
            onDrag(f)
        }
    }

/**
 * Frequency bars from the measured bands, bass on the left. [colorFor] picks each segment's
 * colour from its height fraction (so themes can do mono, grey or red-gold-green meters).
 */
@Composable
internal fun BandBars(
    pulse: com.centimusic.player.ui.pulse.ArtworkPulse,
    modifier: Modifier = Modifier,
    bars: Int = 32,
    segments: Int = 0,
    mirrored: Boolean = false,
    rest: Color,
    colorFor: (Float) -> Color,
) {
    val sens = com.centimusic.player.ui.pulse.LocalPulseSettings.current.sensitivity
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth()) {
        val bands = pulse.bands
        val a = pulse.activity
        pulse.level // per-frame ticks
        // Contrast: stretch the current spectrum between its quietest and loudest band.
        var bMin = 1f
        var bMax = 0f
        for (b in bands) { if (b < bMin) bMin = b; if (b > bMax) bMax = b }
        val range = (bMax - bMin).coerceAtLeast(0.3f)
        val step = size.width / bars
        val w = step * 0.55f
        val h = size.height
        for (i in 0 until bars) {
            val x01 = i / (bars - 1f)
            val v = if (bands.isEmpty()) 0f else {
                val x = x01 * (bands.size - 1)
                val lo = x.toInt().coerceIn(0, bands.size - 1)
                val hi = (lo + 1).coerceAtMost(bands.size - 1)
                val raw = bands[lo] + (bands[hi] - bands[lo]) * (x - lo)
                (((raw - bMin) / range) * 0.75f + raw * 0.25f) * sens
            }
            val value = (v * a).coerceIn(0f, 1f)
            val cx = step * i + step / 2f
            if (segments > 0) {
                val segH = h / segments
                for (s in 0 until segments) {
                    val frac = (s + 0.5f) / segments
                    val on = value * segments - s
                    val top = h - segH * (s + 1) + segH * 0.18f
                    val bottom = h - segH * s - segH * 0.18f
                    drawLine(
                        if (on > 0f) colorFor(frac) else rest,
                        androidx.compose.ui.geometry.Offset(cx, top),
                        androidx.compose.ui.geometry.Offset(cx, bottom),
                        strokeWidth = w,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        alpha = if (on > 0f) on.coerceIn(0.35f, 1f) else 1f,
                    )
                }
            } else {
                val len = (2f * density + value * (if (mirrored) h / 2f else h - 2f * density))
                val yTop = if (mirrored) h / 2f - len / 2f else h - len
                drawLine(rest, androidx.compose.ui.geometry.Offset(cx, if (mirrored) h / 2f - h / 4f else 0f), androidx.compose.ui.geometry.Offset(cx, if (mirrored) h / 2f + h / 4f else h), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(
                    colorFor(value),
                    androidx.compose.ui.geometry.Offset(cx, yTop),
                    androidx.compose.ui.geometry.Offset(cx, yTop + len),
                    strokeWidth = w,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
    }
}

/**
 * Lets the home hero's scenery keep the size it had when the hero was taller: the scene is laid
 * out [height] tall from the top and the shorter hero crops its bottom.
 */
internal fun Modifier.heroScene(height: androidx.compose.ui.unit.Dp): Modifier =
    this.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).height(height)

/** Fades the bottom [length] of this element out, so cropped scenery doesn't end on a hard edge. */
internal fun Modifier.fadeBottom(length: androidx.compose.ui.unit.Dp): Modifier =
    this.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val start = size.height - length.toPx()
            drawRect(
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = start, endY = size.height),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }

/**
 * The Now Playing top bar every theme uses: the minimize arrow with the [title] right beside it,
 * and the theme's actions on the right.
 */
@Composable
internal fun NowPlayingTopBar(
    model: com.centimusic.player.ui.player.NowPlayingModel,
    closeTint: Color,
    title: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(Spacing.xs)
            .heightIn(min = Spacing.touchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NmIconButton(NmIcons.ChevronDown, "Close player", model.actions.close, tint = closeTint)
        androidx.compose.foundation.layout.Column(
            Modifier.weight(1f).padding(start = 2.dp, end = Spacing.xs),
            horizontalAlignment = Alignment.Start,
            content = title,
        )
        actions()
    }
}
