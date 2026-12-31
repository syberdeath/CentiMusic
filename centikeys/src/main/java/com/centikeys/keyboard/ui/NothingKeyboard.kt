package com.centikeys.keyboard.ui

import android.content.res.Configuration
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.centikeys.keyboard.KeyGeometry
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.centikeys.keyboard.SwipePoint
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centikeys.keyboard.KeyAction
import com.centikeys.keyboard.KeyKind
import com.centikeys.keyboard.KeySpec
import com.centikeys.keyboard.KeyboardLayer
import com.centikeys.keyboard.KeyboardSettings
import com.centikeys.keyboard.LetterLayout
import com.centikeys.keyboard.BorderStyle
import com.centikeys.keyboard.GlyphStyle
import com.centikeys.keyboard.KeyShape
import androidx.compose.ui.graphics.drawscope.clipPath
import com.centikeys.keyboard.PressStyle
import com.centikeys.keyboard.KeyFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalDensity
import com.centikeys.keyboard.gif.GifUi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.centikeys.keyboard.KeyboardOption
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.ToolbarAction
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import com.centikeys.keyboard.KeyboardLayouts
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.KeyboardState
import com.centikeys.keyboard.ShiftState
import com.centikeys.ui.dotGrid
import com.centikeys.keyboard.SuiteScene
import com.centi.kit.theme.CentiFont
import com.centi.kit.theme.FontChoice
import com.centikeys.ui.theme.DotFamily
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.SansFamily
import kotlinx.coroutines.Job
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import com.centikeys.keyboard.ClipAction
import com.centikeys.keyboard.KeyboardMode
import com.centikeys.keyboard.HudEffects
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.collectLatest
import com.centikeys.keyboard.CommandOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the enter key shows, from the editor's IME action. */
enum class EnterKind { RETURN, SEARCH, SEND, GO, NEXT, DONE }

/** Compose colours derived once from a [KeyboardPalette]. */
@Immutable
data class KeyboardColors(
    val background: Color,
    val key: Color,
    val functionKey: Color,
    val text: Color,
    val accent: Color,
    val onAccent: Color,
    val border: Color,
    val shadow: Color,
    val highlight: Color,
    val isLight: Boolean,
    val glow: Boolean,
    val dotted: Boolean,
    val multicolor: Boolean = false,
    val hud: Boolean = false,
    val hologram: Boolean = false,
    val edgeGlow: Boolean = false,
    val armorFrame: Boolean = false,
    /** Reactor core colour in the space bar. */
    val core: Color = Color.Unspecified,
    val plated: Boolean = false,
    /** Second colour for frame glints (gold on Crimson Plate). */
    val glint: Color = Color.Unspecified,
    /** Letter-key colours by row, in turn; empty = [key]. */
    val rowKeys: List<Int> = emptyList(),
    /** Outline colour of the Glow border; the halo around it is always the accent. */
    val glowLine: Color = Color.Unspecified,
) {
    /** Letter colour on a row-coloured key: the theme's own when it reads well there. */
    fun inkOn(fill: Int): Color {
        val a = KeyboardPalette.luminance(fill)
        val b = KeyboardPalette.luminance(text.toArgb())
        val contrast = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
        return if (contrast >= 4.5f) text else Color(KeyboardPalette.contentOn(fill))
    }

    /** The solid colour of a letter key in [row], when the theme colours its rows. */
    fun rowKey(row: Int): Int? = if (rowKeys.isEmpty() || row < 0) null else rowKeys[Math.floorMod(row, rowKeys.size)]

    companion object {
        fun from(p: KeyboardPalette): KeyboardColors {
            val key = Color(p.key)
            val text = Color(p.keyText)
            val light = p.isLight
            return KeyboardColors(
                background = Color(p.background),
                // Translucent "glass": the background (and its light) shows through a little.
                key = key.copy(alpha = if (p.multicolor) 1f else if (p.hologram) 0.38f else if (light) 0.94f else 0.80f),
                functionKey = lerp(key, text, if (light) 0.07f else 0.09f).copy(alpha = if (light) 0.94f else 0.82f),
                text = text,
                accent = Color(p.accent),
                onAccent = Color(KeyboardPalette.contentOn(p.accent)),
                border = Color(p.border),
                shadow = Color.Black.copy(alpha = if (light) 0.06f else 0.3f),
                highlight = Color.White.copy(alpha = if (light) 0.4f else 0.04f),
                isLight = light,
                glow = p.glow,
                dotted = p.dotted,
                multicolor = p.multicolor,
                hud = p.hud,
                hologram = p.hologram,
                edgeGlow = p.edgeGlow,
                armorFrame = p.armorFrame,
                core = if (p.coreColor != 0) Color(p.coreColor) else Color(p.accent),
                plated = p.plated,
                glint = if (p.glint != 0) Color(p.glint) else Color(p.accent),
                rowKeys = p.rows,
                glowLine = if (p.glowLine != 0) Color(p.glowLine) else Color(p.accent),
            )
        }
    }
}

/** Key sizes for the current screen: comfortable on phones, shorter in landscape, capped on tablets. */
@Immutable
data class KeyboardMetrics(val keyHeight: Dp, val rowGap: Dp, val keyGap: Dp, val barHeight: Dp, val corner: Dp, val maxWidth: Dp)

@Composable
fun rememberKeyboardMetrics(compact: Boolean = false, heightPercent: Int = 100, shape: KeyShape = KeyShape.ROUNDED): KeyboardMetrics {
    val config = LocalConfiguration.current
    return remember(config.screenHeightDp, config.screenWidthDp, config.orientation, compact, heightPercent, shape) {
        val landscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
        // Keys stay close to square on phones: tall keys look stretched next to their narrow width.
        val base = if (landscape) {
            (config.screenHeightDp * 0.095f).coerceIn(32f, 42f)
        } else {
            (config.screenHeightDp * 0.052f).coerceIn(40f, 48f)
        }
        val scaled = base * heightPercent / 100f
        val h = if (compact) scaled * 0.82f else scaled
        val bar = if (compact) base * 0.82f else base
        KeyboardMetrics(
            keyHeight = h.dp,
            rowGap = (h * 0.2f).coerceIn(6f, 11f).dp,
            keyGap = if (config.screenWidthDp < 360) 4.dp else 5.dp,
            barHeight = (bar * 0.95f).dp,
            corner = shape.corner(h).dp,
            maxWidth = if (landscape) 900.dp else 720.dp,
        )
    }
}

/**
 * The CentiKeys keyboard: a toolbar (or word suggestions while typing) above the key rows or an open
 * panel, drawn for [palette]. Stateless apart from press feedback, so the input method and the
 * settings preview share it.
 */
@Composable
fun NothingKeyboard(
    palette: KeyboardPalette,
    state: KeyboardState,
    onKey: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    numberRow: Boolean = false,
    suggestions: List<String> = emptyList(),
    onSuggestion: (String) -> Unit = {},
    onToolbar: (ToolbarAction) -> Unit = {},
    enterKind: EnterKind = EnterKind.RETURN,
    haptics: Boolean = true,
    compact: Boolean = false,
    heightPercent: Int = 100,
    recentEmoji: List<String> = emptyList(),
    keyPopup: Boolean = true,
    suggestionsOn: Boolean = true,
    clipboard: List<String> = emptyList(),
    theme: KeyboardThemeId = KeyboardThemeId.NOTHING,
    customPalette: KeyboardPalette = palette,
    /** Inside the input method: the themed background also fills the navigation bar strip below. */
    fillNavigationBar: Boolean = false,
    /** Extra space under the bottom row, in dp. */
    bottomSpace: Int = 0,
    /** Photo behind the keys, and how much the theme colour covers it (0..1). */
    backgroundImage: ImageBitmap? = null,
    backgroundDim: Float = 0.45f,
    glyphLight: Boolean = true,
    /** Text editing panel: arrows extend the selection. */
    selecting: Boolean = false,
    /** The label at the left of the toolbar. */
    toolbarText: String = KeyboardSettings.DEFAULT_TOOLBAR_TEXT,
    layout: LetterLayout = LetterLayout.QWERTY,
    borderStyle: BorderStyle = palette.borders,
    keyShape: KeyShape = palette.shape,
    glyphStyle: GlyphStyle = GlyphStyle.RIPPLE,
    /** GIF panel contents, and the search being typed (keys go into it instead of the app). */
    gif: GifUi = GifUi(),
    gifTyping: Boolean = false,
    gifQuery: String = "",
    gifImageLoader: coil3.ImageLoader? = null,
    /** Smart clipboard: actions for something just copied (codes, links, numbers). */
    clipActions: List<ClipAction> = emptyList(),
    /** Changes each time the keyboard opens; plays the boot animation when it does. */
    bootKey: Int = 0,
    mode: KeyboardMode = KeyboardMode.FULL,
    oneHandedRight: Boolean = true,
    floatX: Float = 0.08f,
    floatY: Float = 0.25f,
    /** Floating mode: where the keyboard card is on screen (window pixels), for touch handling. */
    onFloatingBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    hudEffects: HudEffects = HudEffects(),
    /** Rows power on when the keyboard opens (the [bootKey] change still drives other effects). */
    bootAnimation: Boolean = true,
    /** `/command` results, shown in place of word suggestions. */
    commandOptions: List<CommandOption> = emptyList(),
    onCommand: (CommandOption) -> Unit = {},
    /** Crimson Plate texts: header title and tag, tagline, and the space bar label. */
    headerTitle: String = "CENTI",
    headerTag: String = "CORE",
    headerTagline: String = "",
    spaceLabel: String = "",
    voice: VoiceUi = VoiceUi(),
    stickers: Boolean = false,
    pressStyle: PressStyle = PressStyle.SINK,
    keyFont: KeyFont = KeyFont.DOT,
    /** Plays the key sound; the argument is true for space, delete and enter. Null = silent. */
    onKeySound: ((Boolean) -> Unit)? = null,
    /** Sliding over the letters types a word. */
    swipeTyping: Boolean = false,
) {
    val hudState = remember { HudState() }
    // Remembered so keys don't all redraw whenever anything else on the keyboard changes.
    val hudContext = remember(hudEffects, hudState) {
        HudContext(hudEffects, hudState) { hudState.speed.intensity(System.nanoTime() / 1_000_000L) }
    }
    // Terminal boot line: the toolbar briefly types a status message when the keyboard opens.
    var terminalText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(bootKey) {
        if (bootKey == 0 || !hudEffects.terminal) return@LaunchedEffect
        val message = "CENTIKEYS // SYSTEMS ONLINE"
        for (i in 1..message.length) {
            terminalText = message.take(i) + "_"
            delay(26)
        }
        delay(900)
        terminalText = null
    }
    // Theme change glitch (not on the first frame).
    val glitch = remember { androidx.compose.animation.core.Animatable(0f) }
    var lastPalette by remember { mutableStateOf(palette) }
    LaunchedEffect(palette) {
        // A new key shape or border on the same theme isn't a theme change.
        val sameTheme = palette.copy(shape = lastPalette.shape, borders = lastPalette.borders) == lastPalette
        if (sameTheme) {
            lastPalette = palette
            return@LaunchedEffect
        }
        lastPalette = palette
        if (!hudEffects.glitch) return@LaunchedEffect
        glitch.snapTo(1f)
        glitch.animateTo(0f, tween(260))
    }
    val glyphState = remember { GlyphState() }
    val pendingPress = remember { PendingPress() }
    val swipe = remember { SwipeStroke() }
    val keyPulse: (Float) -> Unit = remember(glyphState) { { x -> glyphState.pulse(x) } }
    // Boot animation: rows rise in from the centre outwards while the Glyph strip sweeps.
    val boot = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(bootKey) {
        if (bootKey == 0 || !bootAnimation) return@LaunchedEffect
        boot.snapTo(0f)
        // Let the system finish sliding the keyboard up, so the power-on is actually seen.
        delay(BOOT_DELAY_MS)
        if (glyphLight) {
            launch {
                for ((i, x) in listOf(0.5f, 0.35f, 0.65f, 0.2f, 0.8f, 0.05f, 0.95f).withIndex()) {
                    glyphState.pulse(x, fromKey = false)
                    if (i % 2 == 0) delay(45)
                }
            }
        }
        boot.animateTo(1f, tween(BOOT_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    val colors = remember(palette) { KeyboardColors.from(palette) }
    val metrics = rememberKeyboardMetrics(compact, heightPercent, keyShape)
    // Room for system buttons the phone draws over the keyboard without reserving space for them:
    // the tappable system area at the bottom, minus the navigation bar padding already applied.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val tappableBottom = WindowInsets.tappableElement.getBottom(density)
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    // The Blaster glyph needs three rows of dots; the others fit in the gap above the toolbar.
    val glyphHeight = if (glyphLight && (glyphStyle == GlyphStyle.BLASTER || glyphStyle == GlyphStyle.WAVE)) maxOf(metrics.rowGap, 18.dp) else metrics.rowGap
    val systemButtonsGap = if (fillNavigationBar) with(density) { (tappableBottom - navBottom).coerceAtLeast(0).toDp() } else 0.dp
    val rows = remember(state.layer, state.upperCase, numberRow, layout) { KeyboardLayouts.rows(state, numberRow, layout) }

    // Hologram theme: a band sweeps down and the image flickers now and then.
    val holoSweep = if (colors.hologram) {
        rememberInfiniteTransition(label = "holo").animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "holoSweep")
    } else {
        null
    }
    var flicker by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(colors.hologram) {
        if (!colors.hologram) return@LaunchedEffect
        val random = java.util.Random()
        while (true) {
            delay(2_500L + random.nextInt(4_000))
            flicker = 0.72f
            delay(60)
            flicker = 1f
            delay(70)
            flicker = 0.85f
            delay(40)
            flicker = 1f
        }
    }
    val floating = mode == KeyboardMode.FLOATING
    val oneHanded = mode == KeyboardMode.ONE_HANDED
    FloatingFrame(floating, floatX, floatY, colors, onToolbar, onFloatingBounds) { frame ->
    Box(
        modifier
            .then(frame)
            .fillMaxWidth()
            .graphicsLayer { alpha = flicker }
            .glitch({ glitch.value }, colors.accent)
            .hologramOverlay(colors.accent, colors.hologram) { holoSweep?.value ?: 0f }
            .keyboardBackdrop(colors, backgroundImage, backgroundDim)
            .then(if (fillNavigationBar && !floating) Modifier.navigationBarsPadding() else Modifier)
            // The gap kept clear for system buttons stays outside the frames, as plain background.
            .padding(bottom = bottomSpace.dp + systemButtonsGap)
            // Frames wrap the keys only.
            .hudFrame(colors.accent, hudEffects.frame && !colors.armorFrame)
            .armorFrame(colors.accent, colors.armorFrame, colors.glint, topMark = !colors.plated),
        contentAlignment = Alignment.TopCenter,
    ) {
      // The CentiMusic theme: the scenery of the theme CentiMusic is wearing, behind the keys.
      if (theme.hasScene && backgroundImage == null) SuiteScene(theme)
      CompositionLocalProvider(
          LocalGlyphPulse provides if (glyphLight) keyPulse else null,
          LocalBorderStyle provides borderStyle,
          LocalKeyShape provides keyShape,
          LocalHud provides hudContext,
          LocalPressStyle provides pressStyle,
          LocalKeyFont provides keyFont,
          LocalKeySound provides onKeySound,
          LocalPendingPress provides pendingPress,
          LocalSwipe provides if (swipeTyping) swipe else null,
      ) {
        if (oneHanded) {
            OneHandedRail(
                colors,
                onRight = oneHandedRight,
                onToolbar = onToolbar,
                modifier = Modifier
                    .align(if (oneHandedRight) Alignment.CenterStart else Alignment.CenterEnd)
                    .fillMaxWidth(0.16f),
            )
        }
        Column(
            Modifier
                .then(
                    if (oneHanded) {
                        Modifier
                            .align(if (oneHandedRight) Alignment.TopEnd else Alignment.TopStart)
                            .fillMaxWidth(0.84f)
                    } else {
                        Modifier
                    },
                )
                .widthIn(max = metrics.maxWidth)
                .fillMaxWidth()
                .padding(top = glyphHeight),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = KEYS_SIDE),
                verticalArrangement = Arrangement.spacedBy(metrics.rowGap),
            ) {
                if (colors.plated) {
                    PlateHeader(
                        colors,
                        headerTitle,
                        headerTag,
                        headerTagline,
                        Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .padding(start = 12.dp, end = 58.dp, top = 4.dp),
                    )
                }
                if (gifTyping) {
                    GifSearchBar(colors, metrics, gifQuery, onToolbar, placeholder = if (stickers) "Type your sticker text" else "Search GIFs")
                } else if (commandOptions.isNotEmpty() && !state.layer.isPanel) {
                    CommandStrip(colors, metrics, commandOptions, onCommand)
                } else if (suggestions.isNotEmpty() && !state.layer.isPanel) {
                    SuggestionStrip(colors, metrics, suggestions, onSuggestion)
                } else if (clipActions.isNotEmpty() && !state.layer.isPanel) {
                    ClipStrip(colors, metrics, clipActions, onToolbar)
                } else {
                    Toolbar(colors, metrics, terminalText ?: toolbarText, state.layer, onKey, onToolbar)
                }
                if (state.layer.isPanel) {
                    // Panels take the same height as the letter rows, so the keyboard doesn't jump.
                    val rowCount = KeyboardLayouts.letterRowCount(numberRow)
                    val panelModifier = Modifier.height(metrics.keyHeight * rowCount + metrics.rowGap * (rowCount - 1))
                    when (state.layer) {
                        KeyboardLayer.EMOJI -> EmojiPanel(colors, metrics, recentEmoji, haptics, onKey, panelModifier)
                        KeyboardLayer.CLIPBOARD -> ClipboardPanel(colors, metrics, clipboard, haptics, onKey, onToolbar, panelModifier)
                        KeyboardLayer.THEMES -> ThemesPanel(colors, metrics, theme, customPalette, haptics, onKey, onToolbar, panelModifier)
                        KeyboardLayer.GIF -> GifPanel(colors, metrics, gif, gifImageLoader, haptics, onKey, onToolbar, panelModifier, stickers)
                        KeyboardLayer.VOICE -> VoicePanel(colors, metrics, voice, onToolbar, panelModifier)
                        KeyboardLayer.EDIT -> EditPanel(colors, metrics, selecting, haptics, onKey, panelModifier)
                        KeyboardLayer.MORE -> MorePanel(
                            colors, metrics, haptics, onKey, onToolbar, panelModifier,
                            options = mapOf(
                                KeyboardOption.NUMBER_ROW to numberRow,
                                KeyboardOption.KEY_POPUP to keyPopup,
                                KeyboardOption.HAPTICS to haptics,
                                KeyboardOption.SUGGESTIONS to suggestionsOn,
                                KeyboardOption.GLYPH to glyphLight,
                            ),
                        )
                        else -> Unit
                    }
                }
            }
            // The keys share out all the space around them, so a touch between two keys always
            // lands on one. Half the gap under the bar belongs to the bar, half to the top row.
            Spacer(Modifier.height(if (rows.isEmpty()) metrics.rowGap else metrics.rowGap / 2))
            rows.forEachIndexed { rowIndex, row ->
                KeyRow(
                    row,
                    metrics,
                    above = if (rowIndex == 0) metrics.rowGap / 2 else metrics.rowGap * KeyGeometry.GAP_ABOVE,
                    below = if (rowIndex == rows.lastIndex) metrics.rowGap else metrics.rowGap * (1f - KeyGeometry.GAP_ABOVE),
                    modifier = Modifier.graphicsLayer {
                        // Each row appears a little after the one above it.
                        val p = ((boot.value * 1.8f) - rowIndex * 0.2f).coerceIn(0f, 1f)
                        alpha = p
                        translationY = (1f - p) * 16.dp.toPx()
                        scaleX = 0.92f + 0.08f * p
                    },
                ) { column, spec, face ->
                    val curve = if (oneHanded && hudEffects.curved) (column + 0.5f) / row.size - 0.5f else null
                    KeyBox(
                        spec, state.shift, enterKind, colors, metrics, haptics, onKey, Modifier, keyPopup,
                        rowIndex, column, curve, striped = row.none { it.kind == KeyKind.SPACE }, face = face,
                    )
                }
            }
        }
        if (colors.plated) {
            PlateEmblem(colors, Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 14.dp).size(40.dp))
        }
        if (swipeTyping) SwipeTrail(swipe, colors.accent, Modifier.matchParentSize())
        if (hudEffects.trail) TrailOverlay(hudState, colors.accent, Modifier.matchParentSize())
        RadialOverlay(
            hudState,
            listOf(
                RadialItem("Clips", NmIcons.Clipboard) { onKey(KeyAction.Layer(KeyboardLayer.CLIPBOARD)) },
                RadialItem("GIF", NmIcons.Smile) { onKey(KeyAction.Layer(KeyboardLayer.GIF)) },
                RadialItem("Edit", NmIcons.Edit) { onKey(KeyAction.Layer(KeyboardLayer.EDIT)) },
                RadialItem("Themes", NmIcons.Palette) { onKey(KeyAction.Layer(KeyboardLayer.THEMES)) },
                RadialItem(if (oneHanded) "Full" else "One hand", NmIcons.Keyboard) {
                    onToolbar(ToolbarAction.SetMode(if (oneHanded) KeyboardMode.FULL else KeyboardMode.ONE_HANDED))
                },
                RadialItem("Settings", NmIcons.Gear) { onToolbar(ToolbarAction.OpenSettings) },
            ),
            colors,
            Modifier.matchParentSize(),
        )
        if (glyphLight) {
            // Sits in the gap above the toolbar, so it adds no height.
            GlyphBar(
                glyphState,
                glyphStyle,
                if (colors.dotted || colors.glow) colors.accent else colors.text,
                colors.text,
                Modifier
                    .widthIn(max = metrics.maxWidth)
                    .fillMaxWidth()
                    .height(glyphHeight)
                    .padding(horizontal = 12.dp),
            )
        }
      }
    }
    }
}

/** One-handed mode: the strip beside the keys, to swap sides or go back to the full keyboard. */
@Composable
private fun OneHandedRail(colors: KeyboardColors, onRight: Boolean, onToolbar: (ToolbarAction) -> Unit, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        PressableBox(onClick = { onToolbar(ToolbarAction.SwapHand) }, modifier = Modifier.size(48.dp), label = "Move keyboard to the other side") {
            Icon(if (onRight) NmIcons.Back else NmIcons.ChevronRight, null, tint = colors.text, modifier = Modifier.size(26.dp))
        }
        PressableBox(onClick = { onToolbar(ToolbarAction.SetMode(KeyboardMode.FULL)) }, modifier = Modifier.size(48.dp), label = "Full width keyboard") {
            DotIcon(NmIcons.Keyboard, colors.text, Modifier.size(26.dp))
        }
    }
}

/**
 * Floating mode: a full-height transparent area with the keyboard as a card that can be dragged by its
 * handle. Reports the card's bounds so only the card takes touches. Otherwise just shows [content].
 */
@Composable
private fun FloatingFrame(
    enabled: Boolean,
    floatX: Float,
    floatY: Float,
    colors: KeyboardColors,
    onToolbar: (ToolbarAction) -> Unit,
    onBounds: (androidx.compose.ui.geometry.Rect) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    if (!enabled) {
        content(Modifier)
        return
    }
    val config = LocalConfiguration.current
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(config.screenHeightDp.dp)) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val cardWidth = minOf(maxWidth * 0.88f, 440.dp)
        val cardWidthPx = with(density) { cardWidth.toPx() }
        var cardHeight by remember { mutableIntStateOf(0) }
        val maxX = (constraints.maxWidth - cardWidthPx).coerceAtLeast(0f)
        val maxY = (constraints.maxHeight - cardHeight).toFloat().coerceAtLeast(0f)
        // Saved position as fractions: x from the left, y up from the bottom.
        var drag by remember { mutableStateOf<Offset?>(null) }
        val position = drag ?: Offset(floatX * maxX, (1f - floatY) * maxY)
        val currentOnToolbar by rememberUpdatedState(onToolbar)
        Column(
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(position.x.toInt(), position.y.toInt()) }
                .width(cardWidth)
                .onSizeChanged { cardHeight = it.height }
                .onGloballyPositioned { onBounds(it.boundsInWindow()) }
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .background(colors.background),
        ) {
            // Drag handle, with a button back to the docked keyboard.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .pointerInput(maxX, maxY) {
                        detectDragGestures(
                            onDragEnd = {
                                val p = drag ?: return@detectDragGestures
                                val x = if (maxX > 0f) p.x / maxX else 0f
                                val y = if (maxY > 0f) 1f - p.y / maxY else 0f
                                currentOnToolbar(ToolbarAction.FloatMoved(x, y))
                            },
                        ) { change, amount ->
                            change.consume()
                            val start = drag ?: position
                            drag = Offset((start.x + amount.x).coerceIn(0f, maxX), (start.y + amount.y).coerceIn(0f, maxY))
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(width = 44.dp, height = 4.dp).background(colors.text.copy(alpha = 0.35f), RoundedCornerShape(50)))
                PressableBox(
                    onClick = { onToolbar(ToolbarAction.SetMode(KeyboardMode.FULL)) },
                    modifier = Modifier.align(Alignment.CenterEnd).size(width = 44.dp, height = 26.dp),
                    label = "Dock keyboard",
                ) {
                    Icon(NmIcons.ChevronDown, null, tint = colors.text.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
            content(Modifier)
        }
    }
}

/** `/command` results and matching commands, HUD-style. */
@Composable
private fun CommandStrip(colors: KeyboardColors, metrics: KeyboardMetrics, options: List<CommandOption>, onCommand: (CommandOption) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(metrics.barHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("›", style = labelStyle((metrics.barHeight.value * 0.5f).sp, sans = false), color = colors.accent, modifier = Modifier.padding(start = 8.dp))
        options.forEach { option ->
            val shape = RoundedCornerShape(50)
            PressableBox(
                onClick = { onCommand(option) },
                modifier = Modifier
                    .weight(1f)
                    .height(metrics.barHeight * 0.72f)
                    .clip(shape)
                    .background(if (option.complete) colors.accent.copy(alpha = 0.18f) else colors.key, shape)
                    .border(1.dp, colors.accent.copy(alpha = if (option.complete) 0.9f else 0.4f), shape),
                label = option.label,
            ) {
                Text(
                    option.label,
                    style = TextStyle(fontFamily = if (option.complete) SansFamily else DotFamily, fontSize = 14.sp),
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

/** Smart clipboard: one-tap actions for what was just copied, with a close button. */
@Composable
private fun ClipStrip(colors: KeyboardColors, metrics: KeyboardMetrics, actions: List<ClipAction>, onToolbar: (ToolbarAction) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(metrics.barHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DotIcon(NmIcons.Clipboard, colors.accent, Modifier.padding(start = 6.dp).size(metrics.barHeight * 0.45f))
        androidx.compose.foundation.lazy.LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(actions.size) { i ->
                val action = actions[i]
                val shape = RoundedCornerShape(50)
                PressableBox(
                    onClick = { onToolbar(ToolbarAction.UseClip(action)) },
                    modifier = Modifier
                        .height(metrics.barHeight * 0.72f)
                        .clip(shape)
                        .background(colors.key, shape)
                        .border(1.dp, colors.accent.copy(alpha = 0.6f), shape)
                        .padding(horizontal = 14.dp),
                    label = action.label,
                ) {
                    Text(
                        action.label,
                        style = TextStyle(fontFamily = SansFamily, fontSize = 14.sp),
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 220.dp),
                    )
                }
            }
        }
        PressableBox(onClick = { onToolbar(ToolbarAction.DismissClip) }, modifier = Modifier.size(metrics.barHeight), label = "Dismiss") {
            Icon(NmIcons.Close, null, tint = colors.text.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        }
    }
}

/** Background colour, soft light falling across it, and the dot lattice for dotted themes. */
fun Modifier.keyboardBackdrop(colors: KeyboardColors, image: ImageBitmap? = null, dim: Float = 0.45f): Modifier = this
    .background(colors.background)
    .drawBehind {
        if (image != null) {
            // Cover-crop the photo, then lay the theme colour over it so keys stay readable.
            val scale = maxOf(size.width / image.width, size.height / image.height)
            val srcW = (size.width / scale).toInt().coerceIn(1, image.width)
            val srcH = (size.height / scale).toInt().coerceIn(1, image.height)
            drawImage(
                image,
                srcOffset = IntOffset((image.width - srcW) / 2, (image.height - srcH) / 2),
                srcSize = IntSize(srcW, srcH),
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            )
            drawRect(colors.background.copy(alpha = dim.coerceIn(0f, 1f)))
        }
        val glowColor = if (colors.glow) colors.accent else if (colors.isLight) Color.White else colors.text
        val glowAlpha = when {
            colors.glow -> 0.10f
            colors.isLight -> 0.6f
            else -> 0.06f
        }
        drawRect(
            Brush.radialGradient(
                listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.15f),
                radius = size.maxDimension * 0.55f,
            ),
        )
        drawRect(
            Brush.radialGradient(
                listOf(glowColor.copy(alpha = glowAlpha * 0.8f), Color.Transparent),
                center = Offset(size.width * 0.1f, size.height * 0.95f),
                radius = size.maxDimension * 0.45f,
            ),
        )
    }
    .then(if (colors.dotted) Modifier.dotGrid(colors.text, spacing = 14.dp, alpha = 0.08f) else Modifier)

/** Dot-matrix wordmark, emoji, clipboard, settings, themes and more. The open panel's icon is lit. */
@Composable
private fun Toolbar(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    toolbarText: String,
    layer: KeyboardLayer,
    onKey: (KeyAction) -> Unit,
    onToolbar: (ToolbarAction) -> Unit,
) {
    fun toggle(panel: KeyboardLayer) = onKey(KeyAction.Layer(if (layer == panel) KeyboardLayer.LETTERS else panel))
    Row(
        Modifier
            .fillMaxWidth()
            .height(metrics.barHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The user's own text (set in the app); just a label, settings has its own icon.
        Box(
            Modifier
                .weight(1.9f)
                .fillMaxHeight()
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                toolbarText,
                style = labelStyle((metrics.barHeight.value * 0.33f).sp, sans = false).copy(letterSpacing = 0.06.sp),
                color = colors.text.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ToolbarButton(NmIcons.Clipboard, "Clipboard", layer == KeyboardLayer.CLIPBOARD, colors, metrics) { toggle(KeyboardLayer.CLIPBOARD) }
        ToolbarButton(NmIcons.Mic, "Voice typing", layer == KeyboardLayer.VOICE, colors, metrics) {
            onToolbar(if (layer == KeyboardLayer.VOICE) ToolbarAction.VoiceStop else ToolbarAction.Voice)
        }
        // GIF: a dot-matrix word, like the reference toolbar.
        PressableBox(onClick = { toggle(KeyboardLayer.GIF) }, modifier = Modifier.weight(1f).fillMaxHeight(), label = "GIFs") {
            Box(
                Modifier
                    .size(width = metrics.barHeight * 1.05f, height = metrics.barHeight * 0.78f)
                    .background(if (layer == KeyboardLayer.GIF) colors.key else Color.Transparent, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "GIF",
                    style = labelStyle((metrics.barHeight.value * 0.36f).sp, sans = false),
                    color = if (layer == KeyboardLayer.GIF) colors.accent else colors.text.copy(alpha = 0.9f),
                )
            }
        }
        ToolbarButton(NmIcons.Gear, "Settings", false, colors, metrics) { onToolbar(ToolbarAction.OpenSettings) }
        ToolbarButton(NmIcons.Palette, "Themes", layer == KeyboardLayer.THEMES, colors, metrics) { toggle(KeyboardLayer.THEMES) }
        PressableBox(
            onClick = { toggle(KeyboardLayer.MORE) },
            modifier = Modifier.weight(0.8f).fillMaxHeight(),
            label = "More",
        ) {
            Icon(
                NmIcons.MoreHorizontal,
                contentDescription = null,
                tint = if (layer == KeyboardLayer.MORE) colors.accent else colors.text,
                modifier = Modifier.size(metrics.barHeight * 0.55f),
            )
        }
        // Hide keyboard, so the system's chevron under the keyboard isn't needed.
        PressableBox(
            onClick = { onToolbar(ToolbarAction.Hide) },
            modifier = Modifier.weight(0.8f).fillMaxHeight(),
            label = "Hide keyboard",
        ) {
            DotIcon(NmIcons.ChevronDown, colors.text, Modifier.size(metrics.barHeight * 0.5f))
        }
    }
}

@Composable
private fun RowScope.ToolbarButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    onClick: () -> Unit,
) {
    PressableBox(onClick = onClick, modifier = Modifier.weight(1f).fillMaxHeight(), label = label) {
        // The open panel's icon sits on a soft pill in the key colour.
        Box(
            Modifier
                .size(width = metrics.barHeight * 1.05f, height = metrics.barHeight * 0.78f)
                .background(if (active) colors.key else Color.Transparent, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            DotIcon(icon, if (active) colors.accent else colors.text.copy(alpha = 0.9f), Modifier.size(metrics.barHeight * 0.5f))
        }
    }
}

/** Three suggestions separated by thin rules; the middle (best) one is brighter. */
@Composable
private fun SuggestionStrip(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    suggestions: List<String>,
    onSuggestion: (String) -> Unit,
) {
    if (suggestions.any { '@' in it }) {
        // Email addresses are long: each takes the room it needs and the row scrolls.
        Row(
            Modifier.fillMaxWidth().height(metrics.barHeight).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            suggestions.forEachIndexed { i, text ->
                if (i > 0) BarDivider(colors)
                PressableBox({ onSuggestion(text) }, Modifier.fillMaxHeight().widthIn(min = 48.dp), label = text) {
                    Text(
                        text,
                        style = TextStyle(fontFamily = SansFamily, fontSize = 16.sp),
                        color = colors.text,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
        }
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(metrics.barHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until 3) {
            val word = suggestions.getOrNull(i)
            PressableBox(
                onClick = { if (word != null) onSuggestion(word) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                label = word,
            ) {
                if (word != null) {
                    Text(
                        word,
                        style = TextStyle(
                            fontFamily = SansFamily,
                            fontSize = 17.sp,
                            fontWeight = if (i == 1) FontWeight.Medium else FontWeight.Normal,
                        ),
                        color = colors.text.copy(alpha = if (i == 1) 1f else 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
            if (i < 2) BarDivider(colors)
        }
    }
}

/**
 * Draws an [NmIcons] glyph as a line of dots instead of a solid stroke, like Nothing's dot-matrix
 * icons.
 */
@Composable
fun DotIcon(icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    val paths = remember(icon) {
        buildList {
            fun walk(group: VectorGroup) {
                for (node in group) {
                    when (node) {
                        is VectorPath -> add(PathParser().addPathNodes(node.pathData).toPath())
                        is VectorGroup -> walk(node)
                    }
                }
            }
            walk(icon.root)
        }
    }
    Canvas(modifier) {
        val unit = size.minDimension / icon.viewportWidth
        val dots = Stroke(
            width = 1.75f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, 2.55f)),
        )
        withTransform({ scale(unit, unit, pivot = Offset.Zero) }) {
            paths.forEach { drawPath(it, color, style = dots) }
        }
    }
}

@Composable
private fun BarDivider(colors: KeyboardColors) {
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight(0.42f)
            .background(colors.text.copy(alpha = 0.18f)),
    )
}

/**
 * CentiKeys' mark: a keyboard drawn in dots, a rounded outline, two rows of keys and a space bar,
 * with one red key. '#' = outline, 'k' = key, 's' = space bar, 'R' = the red key.
 */
internal object KeyboardMark {
    val rows = listOf(
        ".#########.",
        "#.........#",
        "#.k.k.k.R.#",
        "#.........#",
        "#..k.k.k..#",
        "#.........#",
        "#..sssss..#",
        "#.........#",
        ".#########.",
    )
    val columns = rows[0].length

    /** Grid cells of each kind, as (row, column). */
    fun cells(kind: Char) = rows.flatMapIndexed { r, line -> line.mapIndexedNotNull { c, ch -> if (ch == kind) r to c else null } }

    /** Outline cells in order around the frame, clockwise from top left, for tracing animations. */
    val outline: List<Pair<Int, Int>> by lazy {
        val all = cells('#').toSet()
        val cy = (rows.size - 1) / 2f
        val cx = (columns - 1) / 2f
        all.sortedBy { (r, c) -> (Math.atan2((r - cy).toDouble(), (c - cx).toDouble()) + Math.PI * 1.5) % (Math.PI * 2) }
    }
}

/** The CentiKeys mark, still. */
@Composable
fun DotLogo(colors: KeyboardColors, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val step = minOf(size.width / KeyboardMark.columns, size.height / KeyboardMark.rows.size)
        val r = step * 0.34f
        val left = (size.width - step * KeyboardMark.columns) / 2
        val top = (size.height - step * KeyboardMark.rows.size) / 2
        KeyboardMark.rows.forEachIndexed { y, line ->
            line.forEachIndexed { x, ch ->
                if (ch == '.') return@forEachIndexed
                val color = if (ch == 'R') colors.accent else colors.text
                drawCircle(color, if (ch == 'R') r * 1.2f else r, Offset(left + step * (x + 0.5f), top + step * (y + 0.5f)))
            }
        }
    }
}

/**
 * One row of keys. Each child gets its whole touch area (see [KeyGeometry]); `face` tells it where
 * inside that area the key itself is drawn.
 */
@Composable
private fun KeyRow(
    row: List<KeySpec>,
    metrics: KeyboardMetrics,
    above: Dp,
    below: Dp,
    modifier: Modifier,
    key: @Composable (column: Int, spec: KeySpec, face: () -> IntRect) -> Unit,
) {
    // Written while measuring, just before each key is measured and reads its own entry.
    val faces = remember { ArrayList<IntRect>() }
    androidx.compose.ui.layout.Layout(
        content = {
            var n = 0
            row.forEachIndexed { column, spec ->
                if (spec.kind != KeyKind.GAP) {
                    val i = n++
                    key(column, spec) { faces[i] }
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val cells = KeyGeometry.cells(row, constraints.maxWidth, KEYS_SIDE.toPx(), metrics.keyGap.toPx())
        val top = above.roundToPx()
        val keyHeight = metrics.keyHeight.roundToPx()
        val height = top + keyHeight + below.roundToPx()
        faces.clear()
        cells.mapTo(faces) { IntRect(it.keyLeft - it.left, top, it.keyRight - it.left, top + keyHeight) }
        val placeables = measurables.mapIndexed { i, m ->
            m.measure(androidx.compose.ui.unit.Constraints.fixed(cells[i].right - cells[i].left, height))
        }
        layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { i, p -> p.place(cells[i].left, 0) }
        }
    }
}

/** One key: glass drawing, press animation, haptics, and backspace repeat. */
@Composable
internal fun KeyBox(
    spec: KeySpec,
    shift: ShiftState,
    enterKind: EnterKind,
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    modifier: Modifier,
    popup: Boolean = false,
    /** Grid position, for themes that colour keys individually; -1 outside the key rows. */
    row: Int = -1,
    column: Int = -1,
    /** Curved one-handed rows: this key's position from the row's middle (-0.5..0.5); null = flat. */
    curve: Float? = null,
    /** False for the bottom row: its comma and period keep the function-key colour on row-coloured themes. */
    striped: Boolean = true,
    /** Where the key is drawn inside its touch area; null = it fills it. */
    face: (() -> IntRect)? = null,
) {
    val hud = LocalHud.current
    val reactorOn = hud?.effects?.reactor == true && spec.kind == KeyKind.SPACE
    // The reactor spins for a moment after each key press, faster when typing fast, and rests
    // otherwise, so it doesn't keep the phone drawing frames while idle.
    val spin = if (reactorOn) remember { mutableFloatStateOf(0f) } else null
    if (spin != null && hud != null) {
        LaunchedEffect(hud.state) {
            snapshotFlow { hud.state.lastPressNs }.collectLatest { pressNs ->
                if (pressNs == 0L) return@collectLatest
                var last = 0L
                while (System.nanoTime() - hud.state.lastPressNs < REACTOR_SPIN_NS) {
                    withFrameNanos { t ->
                        if (last != 0L) spin.floatValue = (spin.floatValue + (t - last) / 1e9f * 220f * (1f + 2f * hud.intensity())) % 360f
                        last = t
                    }
                }
            }
        }
    }
    // Shockwave: a ring from the touch point after each press.
    val shock = remember { androidx.compose.animation.core.Animatable(1f) }
    var shockAt by remember { mutableStateOf(Offset.Zero) }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val currentOnKey by rememberUpdatedState(onKey)
    // The gesture handler is installed once and reads the latest key through this, so a key changing
    // (e.g. lower to upper case after auto-capitals) never cancels a press that's in progress.
    val currentSpec by rememberUpdatedState(spec)
    var pressed by remember { mutableStateOf(false) }
    // Held long enough to type the corner hint (a digit) instead of the letter.
    var longPressed by remember { mutableStateOf(false) }
    // Long-press accents and symbols: the choices, the one under the finger, and where they're drawn.
    var alternates by remember { mutableStateOf<List<String>>(emptyList()) }
    var altIndex by remember { mutableIntStateOf(0) }
    var altLeft by remember { mutableFloatStateOf(0f) }
    var altCell by remember { mutableFloatStateOf(1f) }
    val pressStyle = LocalPressStyle.current
    val currentPressStyle by rememberUpdatedState(pressStyle)
    val currentHaptics by rememberUpdatedState(haptics)
    val currentHud by rememberUpdatedState(hud)
    // Read through state so a key always plays the current sound, even mid-gesture after a change.
    val keySound by rememberUpdatedState(LocalKeySound.current)
    // Ripple press style: a ring from the finger.
    val ripple = remember { androidx.compose.animation.core.Animatable(1f) }
    var rippleAt by remember { mutableStateOf(Offset.Zero) }
    // While swiping left from backspace: how many words will go.
    var swipeWords by remember { mutableIntStateOf(0) }
    // Last layout position; only turned into a fraction on press, not on every layout pass.
    val position = remember { PositionHolder() }
    val presses by rememberUpdatedState(LocalPendingPress.current)
    val swipe = LocalSwipe.current
    val currentSwipe by rememberUpdatedState(swipe)
    // Letters tell the stroke where they are; it asks only when a word has been drawn.
    val letter = (spec.action as? KeyAction.Text)?.text?.singleOrNull()?.lowercaseChar()?.takeIf { it.isLetter() && row >= 0 }
    if (swipe != null && letter != null) {
        DisposableEffect(swipe, letter) {
            val centre = { position.centerInRoot() }
            swipe.letters[letter] = centre
            onDispose { if (swipe.letters[letter] === centre) swipe.letters.remove(letter) }
        }
    }
    val glyph = LocalGlyphPulse.current
    val currentGlyph by rememberUpdatedState(glyph)
    val borderStyle = LocalBorderStyle.current
    val keyShape = LocalKeyShape.current
    // HUD themes: a scan line drifts across the space bar.
    val scan = if (colors.hud && spec.kind == KeyKind.SPACE) {
        rememberInfiniteTransition(label = "scan").animateFloat(
            initialValue = -0.1f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "scanX",
        )
    } else {
        null
    }
    val scale by animateFloatAsState(
        if (!pressed) {
            1f
        } else {
            when (pressStyle) {
                PressStyle.SINK -> 0.92f
                PressStyle.POP -> 1.1f
                PressStyle.RIPPLE -> 0.97f
                PressStyle.GLOW -> 1f
            }
        },
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "keyScale",
    )
    // Multicolour themes: every key except space and enter gets its own solid colour.
    val ownColor = if (colors.multicolor && row >= 0 && spec.kind != KeyKind.ACCENT && spec.kind != KeyKind.SPACE) {
        KeyboardPalettes.multicolorKey(row, column)
    } else if (striped && spec.kind == KeyKind.CHARACTER) {
        // Row-coloured themes (Reggae): each row of letters in its own colour.
        colors.rowKey(row)
    } else {
        null
    }
    val fill = when {
        ownColor != null -> Color(ownColor)
        spec.kind == KeyKind.ACCENT -> colors.accent
        spec.kind == KeyKind.FUNCTION -> colors.functionKey
        else -> colors.key
    }
    val content = when {
        ownColor != null -> if (colors.multicolor) Color(KeyboardPalette.contentOn(ownColor)) else colors.inkOn(ownColor)
        spec.kind == KeyKind.ACCENT -> colors.onAccent
        else -> colors.text
    }
    val corner = metrics.corner

    // The outer box is the touch area; the key is drawn in the one inside it.
    Box(
        modifier
            .zIndex(if (pressed) 1f else 0f)
            // Swiping left from backspace starts at the screen edge; keep it from being a Back gesture.
            .then(if (spec.action == KeyAction.Backspace) Modifier.systemGestureExclusion() else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = keyDescription(spec, shift)
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // Typing with two thumbs: a key still held under the other one is typed first,
                    // so letters come out in the order they were touched, not the order of lifting.
                    val queue = presses
                    queue.flush()
                    val spec = currentSpec
                    val faceAt = Offset(position.face.left.toFloat(), position.face.top.toFloat())
                    // This handler is installed once; read settings fresh for every press.
                    val haptics = currentHaptics
                    val hud = currentHud
                    val glyph = currentGlyph
                    val pressStyle = currentPressStyle
                    var altMoved = false
                    val repeats = spec.action == KeyAction.Backspace
                    pressed = true
                    if (haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    keySound?.invoke(spec.kind == KeyKind.SPACE || repeats || spec.action == KeyAction.Enter)
                    if (pressStyle == PressStyle.RIPPLE) {
                        rippleAt = down.position - faceAt
                        scope.launch {
                            ripple.snapTo(0f)
                            ripple.animateTo(1f, tween(420))
                        }
                    }
                    glyph?.invoke(position.centerFraction())
                    if (hud != null) {
                        position.centerInRoot()?.let { hud.state.press(it) }
                        if (spec.action == KeyAction.Enter) hud.state.flare()
                        if (hud.effects.shockwave) {
                            shockAt = down.position - faceAt
                            scope.launch {
                                shock.snapTo(0f)
                                shock.animateTo(1f, tween(380))
                            }
                        }
                    }
                    var repeatJob: Job? = null
                    longPressed = false
                    if (spec.action == KeyAction.Space || repeats) {
                        // Space: slide to move the cursor. Backspace: hold to repeat, swipe left to
                        // delete whole words (one more word for every further step left).
                        val space = spec.action == KeyAction.Space
                        val slop = viewConfiguration.touchSlop * 1.5f
                        val step = if (space) 9.dp.toPx() else 32.dp.toPx()
                        var repeated = false
                        var sliding = false
                        var lastX = down.position.x
                        var words = 0
                        if (repeats) {
                            repeatJob = scope.launch {
                                delay(420)
                                repeated = true
                                while (true) {
                                    currentOnKey(KeyAction.Backspace)
                                    delay(55)
                                }
                            }
                        }
                        var released = false
                        var done = false
                        val typeNow = {
                            if (!sliding && !repeated && !done) {
                                done = true
                                repeatJob?.cancel()
                                currentOnKey(spec.action)
                            }
                        }
                        queue.pending = typeNow
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                released = true
                                break
                            }
                            val dx = change.position.x - down.position.x
                            if (!sliding && !repeated && !done && kotlin.math.abs(dx) > slop && (space || dx < 0)) {
                                sliding = true
                                repeatJob?.cancel()
                                lastX = change.position.x
                            }
                            if (sliding) {
                                change.consume()
                                if (space) {
                                    val steps = ((change.position.x - lastX) / step).toInt()
                                    if (steps != 0) {
                                        currentOnKey(KeyAction.MoveCursor(steps))
                                        lastX += steps * step
                                        if (haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                } else {
                                    val n = 1 + ((-dx - slop) / step).toInt().coerceAtLeast(0)
                                    if (n != words) {
                                        words = n
                                        swipeWords = n
                                        if (haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                }
                            }
                        }
                        queue.drop(typeNow)
                        repeatJob?.cancel()
                        pressed = false
                        swipeWords = 0
                        if (released) {
                            when {
                                done -> Unit
                                space && !sliding -> currentOnKey(KeyAction.Space)
                                !space && sliding -> currentOnKey(KeyAction.DeleteWords(words))
                                !space && !repeated -> currentOnKey(KeyAction.Backspace)
                            }
                        }
                        return@awaitEachGesture
                    }
                    val hint = spec.hint
                    // Emoji key: hold to open the radial command menu.
                    val radialKey = hud != null && spec.action == KeyAction.Layer(KeyboardLayer.EMOJI)
                    var radialOpen = false
                    if (radialKey) {
                        repeatJob = scope.launch {
                            delay(420)
                            position.centerInRoot()?.let {
                                hud!!.state.openRadial(Offset(maxOf(it.x, RADIAL_RADIUS.toPx() + 24.dp.toPx()), it.y))
                                radialOpen = true
                                if (haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            }
                        }
                    }
                    val alts = spec.alternates
                    if (alts.isNotEmpty()) {
                        // Hold: a row of choices above the key; slide to one and lift to type it.
                        val keyWidth = position.face.width.toFloat()
                        val cell = maxOf(keyWidth, 30.dp.toPx())
                        repeatJob = scope.launch {
                            delay(LONG_PRESS_MS)
                            // The first choice (the digit on the top row) sits over the key, and the row runs
                            // right; near the right edge it runs left instead, mirrored. Then it's nudged
                            // (and squeezed if needed) to stay on screen.
                            val edge = 4.dp.toPx()
                            val (keyX, screenWidth) = position.horizontalSpan() ?: (0f to keyWidth * 10f)
                            val fit = minOf(cell, (screenWidth - edge * 2) / alts.size)
                            val rowWidth = fit * alts.size
                            val runLeft = keyX + rowWidth > screenWidth - edge
                            val shown = if (runLeft) alts.reversed() else alts
                            altLeft = (if (runLeft) keyWidth - rowWidth else 0f)
                                .coerceAtMost(screenWidth - edge - keyX - rowWidth)
                                .coerceAtLeast(edge - keyX)
                            altCell = fit
                            altIndex = if (runLeft) shown.lastIndex else 0
                            altMoved = false
                            alternates = shown
                            longPressed = true
                            if (haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    } else if (hint != null) {
                        repeatJob = scope.launch {
                            delay(LONG_PRESS_MS)
                            longPressed = true
                            if (haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    }
                    // Type on release even if the finger drifted off the key (common when typing fast);
                    // only a cancelled gesture (e.g. the keyboard closing) types nothing.
                    var released = false
                    var done = false
                    val typeNow = {
                        if (!done) {
                            done = true
                            repeatJob?.cancel()
                            val chosen = alternates.getOrNull(altIndex)
                            // A capital that came or went during the press (after a shifted letter, or
                            // at the start of a sentence) counts; any other change of key doesn't.
                            val latest = currentSpec.action
                            val own = spec.action
                            val sameLetter = own is KeyAction.Text && latest is KeyAction.Text && own.text.equals(latest.text, ignoreCase = true)
                            currentOnKey(
                                when {
                                    chosen != null -> KeyAction.Text(chosen)
                                    longPressed && hint != null -> KeyAction.Text(hint)
                                    sameLetter -> latest
                                    else -> own
                                },
                            )
                            alternates = emptyList()
                            longPressed = false
                        }
                    }
                    // Layer keys wait for the finger to lift: switching early would swap the keys mid-press.
                    if (spec.action !is KeyAction.Layer) queue.pending = typeNow
                    // Sliding well past the key draws a word instead; until then it is an ordinary press.
                    val stroke = currentSwipe?.takeIf { (spec.action as? KeyAction.Text)?.text?.singleOrNull()?.isLetter() == true }
                    val keyWidth = position.face.width.toFloat()
                    val origin = position.originInRoot()
                    val drawn = if (stroke != null && origin != null) arrayListOf(origin + down.position - faceAt) else null
                    var sliding = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (drawn != null && stroke != null && origin != null && !done && alternates.isEmpty()) {
                            drawn += origin + change.position - faceAt
                            if (!sliding && (change.position - down.position).getDistance() > keyWidth * SWIPE_START) {
                                sliding = true
                                repeatJob?.cancel()
                                longPressed = false
                                pressed = false
                                // Another finger no longer types this key's own letter.
                                queue.drop(typeNow)
                            }
                            if (sliding) {
                                change.consume()
                                stroke.show(drawn)
                            }
                        }
                        if (alternates.isNotEmpty()) {
                            change.consume()
                            // Holding still keeps the first choice; sliding picks the one under the finger.
                            if (kotlin.math.abs(change.position.x - down.position.x) > viewConfiguration.touchSlop / 2) altMoved = true
                            val i = ((change.position.x - faceAt.x - altLeft) / altCell).toInt().coerceIn(0, alternates.size - 1)
                            if (altMoved && i != altIndex) {
                                altIndex = i
                                if (haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                        if (radialOpen) {
                            change.consume()
                            position.originInRoot()?.let { o ->
                                hud!!.state.hoverRadial(o + change.position - faceAt, RADIAL_RADIUS.toPx(), 40.dp.toPx())
                            }
                        }
                        if (!change.pressed) {
                            released = true
                            break
                        }
                    }
                    queue.drop(typeNow)
                    repeatJob?.cancel()
                    pressed = false
                    if (radialOpen) {
                        // Lifting on an item runs it; a cancelled gesture just closes the menu.
                        if (released) {
                            hud!!.state.releaseRadial()
                        } else {
                            hud!!.state.radialCenter = null
                        }
                    } else if (sliding && stroke != null && drawn != null) {
                        stroke.end()
                        if (released) currentOnKey(stroke.toAction(drawn, keyWidth))
                    } else if (released) {
                        typeNow()
                    }
                    alternates = emptyList()
                    longPressed = false
                }
            },
    ) {
    Box(
        Modifier
            .layout { measurable, c ->
                val r = face?.invoke() ?: IntRect(0, 0, c.maxWidth, c.maxHeight)
                position.face = r
                val p = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(r.width, r.height))
                layout(c.maxWidth, c.maxHeight) { p.place(r.left, r.top) }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (curve != null) {
                    // A gentle smile-shaped arc: edges lower and tilted, like a thumb's sweep.
                    translationY = curve * curve * 4f * 9.dp.toPx()
                    rotationZ = curve * 9f
                }
            }
            .drawWithCache {
                val rPx = corner.toPx()
                val stroke = 1.dp.toPx()
                val shine = Brush.verticalGradient(0f to colors.highlight, 0.55f to Color.Transparent)
                val glowWidth = 3.dp.toPx()
                val dotted = Stroke(
                    width = 1.7.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, 4.2.dp.toPx())),
                )
                val outlineOnly = keyShape == KeyShape.OUTLINE && spec.kind != KeyKind.ACCENT
                val glowOn = borderStyle == BorderStyle.GLOW
                // Raised keys: the face stops short of the bottom, and the front edge shows below it.
                val raised = borderStyle == BorderStyle.RAISED && !outlineOnly
                val faceBottom = if (raised) size.height - 3.dp.toPx() else size.height
                val body = keyOutline(0f, 0f, size.width, faceBottom, rPx, keyShape)
                val lip = if (raised) {
                    val whole = keyOutline(0f, 0f, size.width, size.height, rPx, keyShape)
                    androidx.compose.ui.graphics.Path().apply { op(whole, body, androidx.compose.ui.graphics.PathOperation.Difference) }
                } else {
                    null
                }
                val lipColor = raisedEdge(fill, colors.isLight)
                val shadowPath = keyOutline(0f, 1.dp.toPx(), size.width, size.height + 1.dp.toPx(), rPx, keyShape)
                val glowPath = keyOutline(-glowWidth / 2, -glowWidth / 2, size.width + glowWidth / 2, faceBottom + glowWidth / 2, rPx + glowWidth / 2, keyShape)
                val lineWidth = when {
                    borderStyle == BorderStyle.BOLD || outlineOnly -> stroke * 2f
                    else -> stroke
                }
                val linePath = keyOutline(lineWidth / 2, lineWidth / 2, size.width - lineWidth / 2, faceBottom - lineWidth / 2, rPx - lineWidth / 2, keyShape)
                val inset = 3.5.dp.toPx()
                val innerPath = if (borderStyle == BorderStyle.DOUBLE) keyOutline(inset, inset, size.width - inset, size.height - inset, rPx - inset / 2, keyShape) else null
                onDrawBehind {
                    if (!outlineOnly) drawPath(shadowPath, colors.shadow)
                    if (glowOn) drawPath(glowPath, colors.accent.copy(alpha = if (pressed) 0.45f else 0.16f), style = Stroke(glowWidth))
                    if (!outlineOnly) {
                        if (lip != null) drawPath(lip, lipColor)
                        drawPath(body, fill)
                        if (spec.kind != KeyKind.ACCENT) drawPath(body, shine)
                    }
                    if (pressed && pressStyle == PressStyle.GLOW) {
                        drawPath(body, colors.accent.copy(alpha = 0.32f))
                        drawPath(glowPath, colors.accent.copy(alpha = 0.75f), style = Stroke(glowWidth * 1.4f))
                    } else if (pressed) {
                        // HUD themes flash the accent; others darken or lighten slightly.
                        drawPath(body, if (colors.hud) colors.accent.copy(alpha = 0.22f) else content.copy(alpha = 0.14f))
                    }
                    if (ripple.value < 1f) {
                        val t = ripple.value
                        clipPath(body) {
                            drawCircle(
                                colors.accent.copy(alpha = 0.4f * (1f - t)),
                                radius = maxOf(size.width, size.height) * 1.1f * t,
                                center = rippleAt,
                            )
                        }
                    }
                    // Space bar scan line on HUD themes.
                    if (scan != null) {
                        val x = scan.value * size.width
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, colors.accent.copy(alpha = 0.35f), Color.Transparent),
                                startX = x - 24.dp.toPx(),
                                endX = x + 24.dp.toPx(),
                            ),
                            topLeft = Offset(x - 24.dp.toPx(), 2.dp.toPx()),
                            size = Size(48.dp.toPx(), size.height - 4.dp.toPx()),
                        )
                    }
                    if (spin != null && hud != null) {
                        val flare = ((System.nanoTime() - hud.state.flareNs) / 1e9f).let { if (it in 0f..0.5f) 1f - it * 2f else 0f }
                        drawReactor(center, size.height * 0.3f, colors.core, spin.floatValue, hud.intensity() + flare, hexagon = colors.plated)
                    }
                    if (shock.value < 1f) {
                        val t = shock.value
                        drawCircle(
                            colors.accent.copy(alpha = 0.6f * (1f - t)),
                            radius = maxOf(size.width, size.height) * (0.2f + 0.8f * t),
                            center = shockAt,
                            style = Stroke(1.5.dp.toPx()),
                        )
                    }
                    if (pressed && hud?.effects?.shockwave == true) {
                        // Targeting reticle: corner marks just inside the key.
                        val i = 3.dp.toPx()
                        val l = 7.dp.toPx()
                        val w = 1.5.dp.toPx()
                        val c = colors.accent
                        drawLine(c, Offset(i, i), Offset(i + l, i), w)
                        drawLine(c, Offset(i, i), Offset(i, i + l), w)
                        drawLine(c, Offset(size.width - i, i), Offset(size.width - i - l, i), w)
                        drawLine(c, Offset(size.width - i, i), Offset(size.width - i, i + l), w)
                        drawLine(c, Offset(i, size.height - i), Offset(i + l, size.height - i), w)
                        drawLine(c, Offset(i, size.height - i), Offset(i, size.height - i - l), w)
                        drawLine(c, Offset(size.width - i, size.height - i), Offset(size.width - i - l, size.height - i), w)
                        drawLine(c, Offset(size.width - i, size.height - i), Offset(size.width - i, size.height - i - l), w)
                    }
                    // Core themes: light gathers along the key's lower edge.
                    val edgeLit = borderStyle == BorderStyle.EDGE && !outlineOnly
                    if (edgeLit) {
                        if (spec.kind == KeyKind.ACCENT) {
                            drawPath(glowPath, colors.accent.copy(alpha = if (pressed) 0.5f else 0.28f), style = Stroke(glowWidth))
                        } else {
                            drawPath(body, Brush.verticalGradient(0.55f to Color.Transparent, 1f to colors.accent.copy(alpha = if (pressed) 0.38f else 0.22f)))
                            drawPath(
                                linePath,
                                Brush.verticalGradient(0f to colors.border.copy(alpha = 0.55f), 0.6f to colors.border.copy(alpha = 0.7f), 1f to colors.accent),
                                style = Stroke(lineWidth * 1.4f),
                            )
                        }
                    }
                    if (colors.plated && spec.kind != KeyKind.ACCENT) {
                        // Bevel: a lit upper inner edge and a red underglow rising from the lower left.
                        drawPath(
                            linePath,
                            Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.35f to Color.Transparent),
                            style = Stroke(lineWidth * 2.2f),
                        )
                        drawPath(
                            body,
                            Brush.linearGradient(
                                0f to colors.accent.copy(alpha = 0.3f),
                                0.45f to Color.Transparent,
                                start = Offset(0f, size.height),
                                end = Offset(size.width * 0.6f, size.height * 0.2f),
                            ),
                        )
                        if (spec.kind == KeyKind.SPACE) {
                            // Armour panel: an angled red rail and chevrons along the bottom.
                            val y = size.height - 4.dp.toPx()
                            val mid = size.width / 2
                            val gapHalf = size.height * 0.5f
                            drawLine(colors.accent.copy(alpha = 0.85f), Offset(size.width * 0.12f, y), Offset(mid - gapHalf, y), 2.dp.toPx())
                            drawLine(colors.accent.copy(alpha = 0.85f), Offset(mid + gapHalf, y), Offset(size.width * 0.88f, y), 2.dp.toPx())
                            for (side in listOf(-1f, 1f)) {
                                val x = mid + side * gapHalf
                                val chevron = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(x, y)
                                    lineTo(x - side * 8.dp.toPx(), y - 6.dp.toPx())
                                    lineTo(x - side * 14.dp.toPx(), y - 6.dp.toPx())
                                    lineTo(x - side * 6.dp.toPx(), y)
                                    close()
                                }
                                drawPath(chevron, colors.accent.copy(alpha = 0.7f))
                            }
                            drawLine(colors.text.copy(alpha = 0.12f), Offset(size.width * 0.08f, 6.dp.toPx()), Offset(size.width * 0.35f, 6.dp.toPx()), 1.dp.toPx())
                            drawLine(colors.text.copy(alpha = 0.12f), Offset(size.width * 0.65f, 6.dp.toPx()), Offset(size.width * 0.92f, 6.dp.toPx()), 1.dp.toPx())
                        }
                    }
                    // The outline, per the chosen border style. Enter (accent fill) only shows it when glowing.
                    val accentKey = spec.kind == KeyKind.ACCENT
                    val lineColor = when {
                        glowOn -> colors.glowLine.copy(alpha = 0.85f)
                        pressed -> colors.accent.copy(alpha = 0.6f)
                        outlineOnly -> lerp(colors.border, colors.text, 0.35f)
                        borderStyle == BorderStyle.DOTTED -> lerp(colors.border, colors.text, 0.45f)
                        borderStyle == BorderStyle.BOLD || borderStyle == BorderStyle.DOUBLE -> colors.border.copy(alpha = 1f)
                        else -> colors.border.copy(alpha = 0.5f)
                    }
                    val visible = when {
                        edgeLit -> false
                        outlineOnly -> true
                        borderStyle == BorderStyle.NONE -> pressed
                        accentKey -> glowOn
                        else -> true
                    }
                    if (visible) {
                        drawPath(
                            linePath,
                            lineColor,
                            style = if (borderStyle == BorderStyle.DOTTED && !pressed && !glowOn && !outlineOnly) dotted else Stroke(lineWidth),
                        )
                        if (innerPath != null && !outlineOnly) drawPath(innerPath, lineColor.copy(alpha = lineColor.alpha * 0.6f), style = Stroke(stroke * 0.8f))
                    }
                }
            }
            .onGloballyPositioned { position.coords = it },
        contentAlignment = Alignment.Center,
    ) {
        if (swipeWords > 0) {
            Text(
                if (swipeWords == 1) "−1 word" else "−$swipeWords words",
                style = TextStyle(fontFamily = SansFamily, fontSize = 12.sp),
                color = colors.accent,
                maxLines = 1,
            )
        } else if (!reactorOn) {
            KeyContent(spec, shift, enterKind, content, colors, metrics)
        }

        if (spec.hint != null) {
            // Clear of the corner on shapes that cut or round it away.
            val (hintTop, hintEnd) = when (keyShape) {
                KeyShape.HEX -> 0.06f to 0.27f
                KeyShape.TICKET -> 0.12f to 0.24f
                KeyShape.CHAMFER, KeyShape.PILL, KeyShape.SOFT, KeyShape.ARCH -> 0.1f to 0.2f
                else -> 0.07f to 0.14f
            }
            Text(
                spec.hint,
                style = TextStyle(fontFamily = SansFamily, fontSize = (metrics.keyHeight.value * 0.2f).sp),
                color = content.copy(alpha = 0.4f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = metrics.keyHeight * hintTop, end = metrics.keyHeight * hintEnd),
            )
        }
        if (alternates.isNotEmpty()) {
            AlternatesPopup(alternates, altIndex, altLeft, altCell, colors, metrics)
        } else if (pressed && ((spec.kind == KeyKind.CHARACTER && popup) || (longPressed && spec.hint != null))) {
            // The popup shows on long-press even when popups are off, so the digit choice is visible.
            KeyPopup(if (longPressed && spec.hint != null) spec.hint else spec.label, colors, metrics)
        }
    }
    }
}

/**
 * The pressed letter, enlarged in a bubble above the key so it isn't hidden by the finger. Drawn
 * outside the key's bounds (over the row above, or the suggestion bar for the top row).
 */
@Composable
private fun BoxScope.KeyPopup(label: String, colors: KeyboardColors, metrics: KeyboardMetrics) {
    val width = metrics.keyHeight * 1.05f
    val height = metrics.keyHeight * 1.15f
    val shape = RoundedCornerShape(metrics.corner + 2.dp)
    val fill = remember(colors) { lerp(colors.key.copy(alpha = 1f), colors.background, 0.15f).let { if (colors.isLight) Color.White else lerp(it, colors.text, 0.08f) } }
    Box(
        Modifier
            .matchParentSize()
            .wrapContentSize(Alignment.BottomCenter, unbounded = true)
            .zIndex(2f),
    ) {
        Box(
            Modifier
                .offset(y = -(metrics.keyHeight * 0.85f))
                .requiredSize(width, height)
                .drawBehind {
                    drawRoundRect(
                        Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.5f),
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius((metrics.corner + 2.dp).toPx()),
                    )
                }
                .background(fill, shape)
                .border(1.dp, if (colors.glow) colors.accent else colors.border, shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = labelStyle((metrics.keyHeight.value * 0.66f).sp, sans = false, font = LocalKeyFont.current),
                color = colors.text,
                maxLines = 1,
            )
        }
    }
}

/** Long-press choices in a row above the key; the one under the finger is lit. */
@Composable
private fun BoxScope.AlternatesPopup(
    items: List<String>,
    selected: Int,
    leftPx: Float,
    cellPx: Float,
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
) {
    val density = LocalDensity.current
    val cell = with(density) { cellPx.toDp() }
    val left = with(density) { leftPx.toDp() }
    val shape = RoundedCornerShape(metrics.corner + 2.dp)
    val font = LocalKeyFont.current
    val fill = remember(colors) { if (colors.isLight) Color.White else lerp(colors.key.copy(alpha = 1f), colors.text, 0.08f) }
    Box(
        Modifier
            .matchParentSize()
            .wrapContentSize(Alignment.BottomStart, unbounded = true)
            .zIndex(3f),
    ) {
        Row(
            Modifier
                .offset(x = left, y = -(metrics.keyHeight + 6.dp))
                .requiredSize(cell * items.size, metrics.keyHeight * 1.05f)
                .drawBehind {
                    drawRoundRect(
                        Color.Black.copy(alpha = if (colors.isLight) 0.14f else 0.5f),
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius((metrics.corner + 2.dp).toPx()),
                    )
                }
                .background(fill, shape)
                .border(1.dp, if (colors.glow) colors.accent else colors.border, shape)
                .padding(3.dp),
        ) {
            items.forEachIndexed { i, item ->
                val on = i == selected
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (on) colors.accent else Color.Transparent, RoundedCornerShape(metrics.corner)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        item,
                        style = labelStyle((metrics.keyHeight.value * 0.44f).sp, sans = false, font = font),
                        color = if (on) colors.onAccent else colors.text,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyContent(spec: KeySpec, shift: ShiftState, enterKind: EnterKind, content: Color, colors: KeyboardColors, metrics: KeyboardMetrics) {
    val iconSize = metrics.keyHeight * 0.46f
    when (val action = spec.action) {
        KeyAction.Shift -> {
            val icon = when (shift) {
                ShiftState.OFF -> NmIcons.Shift
                ShiftState.ONCE -> NmIcons.ShiftFilled
                ShiftState.LOCKED -> NmIcons.CapsLock
            }
            val lockTint = if (shift == ShiftState.LOCKED && (colors.dotted || colors.glow)) colors.accent else content
            Icon(icon, null, tint = lockTint, modifier = Modifier.size(iconSize))
        }
        KeyAction.Backspace -> Icon(NmIcons.Backspace, null, tint = content, modifier = Modifier.size(iconSize * 1.05f))
        KeyAction.Enter -> Icon(enterIcon(enterKind), null, tint = content, modifier = Modifier.size(iconSize))
        KeyAction.Space -> if (spec.kind == KeyKind.SPACE && colors.plated) {
            // Crimson Plate: just the name.
            Text(
                "CENTIKEYS",
                style = labelStyle((metrics.keyHeight.value * 0.26f).sp, sans = false).copy(letterSpacing = 0.1.sp),
                color = content.copy(alpha = 0.7f),
                maxLines = 1,
            )
        } else if (spec.kind == KeyKind.SPACE) {
            SpaceLabel(content, colors.accent, metrics)
        } else {
            Text(spec.label, style = labelStyle(15.sp, sans = true), color = content, maxLines = 1)
        }
        is KeyAction.Layer -> if (action.target == KeyboardLayer.EMOJI) {
            Icon(NmIcons.Smile, null, tint = content, modifier = Modifier.size(iconSize))
        } else {
            Text(spec.label, style = labelStyle(15.sp, sans = true), color = content, maxLines = 1)
        }
        is KeyAction.Emoji -> Text(action.text, fontSize = (metrics.keyHeight.value * 0.5f).sp)
        // Gesture results, never the action a key is built with.
        is KeyAction.MoveCursor, is KeyAction.DeleteWords, is KeyAction.Edit, is KeyAction.Swipe -> Unit
        is KeyAction.Text -> {
            val letter = spec.label.length == 1 && spec.label[0].isLetter()
            Text(
                spec.label,
                style = labelStyle(if (letter) (metrics.keyHeight.value * 0.48f).sp else (metrics.keyHeight.value * 0.42f).sp, sans = false, font = LocalKeyFont.current),
                color = content,
                maxLines = 1,
            )
        }
    }
}

private fun labelStyle(size: TextUnit, sans: Boolean, font: KeyFont = KeyFont.DOT) = TextStyle(
    fontFamily = CentiFont.choice.family ?: when {
        sans -> SansFamily
        font == KeyFont.CLEAN -> SansFamily
        font == KeyFont.MONO -> FontFamily.Monospace
        else -> DotFamily
    },
    fontWeight = when {
        CentiFont.choice != FontChoice.THEME -> FontWeight.Medium
        sans -> FontWeight.Normal
        font == KeyFont.CLEAN -> FontWeight.Medium
        font == KeyFont.MONO -> FontWeight.SemiBold
        else -> FontWeight.Bold
    },
    fontSize = CentiFont.choice.sized(size),
    lineHeight = size,
    textAlign = TextAlign.Center,
)

private fun enterIcon(kind: EnterKind): ImageVector = when (kind) {
    EnterKind.RETURN -> NmIcons.Return
    EnterKind.SEARCH -> NmIcons.Search
    EnterKind.SEND -> NmIcons.Send
    EnterKind.GO, EnterKind.NEXT -> NmIcons.ChevronRight
    EnterKind.DONE -> NmIcons.Check
}

private fun keyDescription(spec: KeySpec, shift: ShiftState): String = when (val a = spec.action) {
    KeyAction.Shift -> when (shift) {
        ShiftState.OFF -> "Shift"
        ShiftState.ONCE -> "Shift on"
        ShiftState.LOCKED -> "Caps lock on"
    }
    KeyAction.Backspace -> "Delete"
    KeyAction.Space -> "Space"
    KeyAction.Enter -> "Enter"
    is KeyAction.Emoji -> a.text
    is KeyAction.MoveCursor -> "Move cursor"
    is KeyAction.DeleteWords -> "Delete words"
    is KeyAction.Edit -> a.command.name.lowercase().replace('_', ' ')
    is KeyAction.Swipe -> ""
    is KeyAction.Layer -> when {
        a.target == KeyboardLayer.EMOJI -> "Emoji"
        spec.label == "ABC" -> "Letters"
        spec.label == "?123" -> "Symbols"
        else -> "More symbols"
    }
    is KeyAction.Text -> a.text
}

private const val LONG_PRESS_MS = 380L
private const val REACTOR_SPIN_NS = 1_400_000_000L
private const val BOOT_DELAY_MS = 160L
private const val BOOT_MS = 620

/** The key outline style for every key in this keyboard. */
internal val LocalBorderStyle = androidx.compose.runtime.staticCompositionLocalOf { BorderStyle.THIN }

/** Key shape, for drawing cut (chamfered) corners and outline-only keys. */
internal val LocalKeyShape = androidx.compose.runtime.staticCompositionLocalOf { KeyShape.ROUNDED }
internal val LocalPressStyle = androidx.compose.runtime.staticCompositionLocalOf { PressStyle.SINK }
internal val LocalKeyFont = androidx.compose.runtime.staticCompositionLocalOf { KeyFont.DOT }
internal val LocalKeySound = androidx.compose.runtime.staticCompositionLocalOf<((Boolean) -> Unit)?> { null }

/** A key's outline: a rounded rectangle, or one with cut corners when [chamfer]. */
internal fun keyOutline(left: Float, top: Float, right: Float, bottom: Float, radius: Float, shape: KeyShape): androidx.compose.ui.graphics.Path {
    val path = androidx.compose.ui.graphics.Path()
    val r = radius.coerceIn(0f, minOf(right - left, bottom - top) / 2)
    if (shape == KeyShape.HEX) {
        // Points at the left and right edges, flat top and bottom.
        val c = minOf((bottom - top) * 0.3f, (right - left) * 0.3f)
        val mid = (top + bottom) / 2
        path.moveTo(left, mid)
        path.lineTo(left + c, top)
        path.lineTo(right - c, top)
        path.lineTo(right, mid)
        path.lineTo(right - c, bottom)
        path.lineTo(left + c, bottom)
        path.close()
        return path
    }
    if (shape == KeyShape.SLANT) {
        // Leans to the right.
        val s = minOf((bottom - top) * 0.2f, (right - left) * 0.2f)
        path.moveTo(left + s, top)
        path.lineTo(right, top)
        path.lineTo(right - s, bottom)
        path.lineTo(left, bottom)
        path.close()
        return path
    }
    if (shape == KeyShape.TICKET) {
        fun corner(x: Float, y: Float, start: Float) = path.arcTo(androidx.compose.ui.geometry.Rect(Offset(x, y), r), start, -90f, false)
        path.moveTo(left + r, top)
        path.lineTo(right - r, top)
        corner(right, top, 180f)
        path.lineTo(right, bottom - r)
        corner(right, bottom, 270f)
        path.lineTo(left + r, bottom)
        corner(left, bottom, 360f)
        path.lineTo(left, top + r)
        corner(left, top, 90f)
        path.close()
        return path
    }
    if (shape == KeyShape.LEAF || shape == KeyShape.ARCH || shape == KeyShape.PICK) {
        val big = CornerRadius(r)
        val small = CornerRadius(r * 0.24f)
        path.addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left, top, right, bottom,
                topLeftCornerRadius = if (shape == KeyShape.PICK) small else big,
                topRightCornerRadius = if (shape == KeyShape.ARCH) big else small,
                bottomRightCornerRadius = if (shape == KeyShape.ARCH) small else big,
                bottomLeftCornerRadius = if (shape == KeyShape.PICK) big else small,
            ),
        )
        return path
    }
    if (shape == KeyShape.CHAMFER) {
        path.moveTo(left + r, top)
        path.lineTo(right - r, top)
        path.lineTo(right, top + r)
        path.lineTo(right, bottom - r)
        path.lineTo(right - r, bottom)
        path.lineTo(left + r, bottom)
        path.lineTo(left, bottom - r)
        path.lineTo(left, top + r)
        path.close()
    } else {
        path.addRoundRect(androidx.compose.ui.geometry.RoundRect(left, top, right, bottom, CornerRadius(r)))
    }
    return path
}

/** The front edge of a raised key whose face is [fill]. */
private fun raisedEdge(fill: Color, light: Boolean): Color = lerp(fill.copy(alpha = 1f), Color.Black, if (light) 0.2f else 0.42f)

/** One key drawn small, in its theme's shape and borders: for theme previews and the pickers in settings. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSampleKey(
    colors: KeyboardColors,
    fill: Color,
    shape: KeyShape,
    borders: BorderStyle,
    topLeft: Offset,
    keySize: Size,
    /** Thickness of a thin outline, in px. */
    line: Float,
    accentKey: Boolean = false,
) {
    val left = topLeft.x
    val top = topLeft.y
    val right = left + keySize.width
    val bottom = top + keySize.height
    val r = shape.corner(keySize.height)
    val outlineOnly = shape == KeyShape.OUTLINE && !accentKey
    val lip = if (borders == BorderStyle.RAISED && !outlineOnly) maxOf(line * 2f, keySize.height * 0.09f) else 0f
    val face = keyOutline(left, top, right, bottom - lip, r, shape)
    if (borders == BorderStyle.GLOW) {
        val g = line * 1.5f
        drawPath(keyOutline(left - g, top - g, right + g, bottom + g, r + g, shape), colors.accent.copy(alpha = 0.25f), style = Stroke(g * 2))
    }
    if (!outlineOnly) {
        if (lip > 0f) {
            drawPath(keyOutline(left, top, right, bottom, r, shape), raisedEdge(fill, colors.isLight))
            drawPath(face, fill.copy(alpha = 1f))
        } else {
            drawPath(face, fill)
        }
    }
    if (borders == BorderStyle.EDGE && !outlineOnly) {
        drawPath(face, Brush.verticalGradient(0.5f to Color.Transparent, 1f to colors.accent.copy(alpha = 0.3f), startY = top, endY = bottom))
        drawPath(face, Brush.verticalGradient(0f to colors.border.copy(alpha = 0.6f), 1f to colors.accent, startY = top, endY = bottom), style = Stroke(line * 1.3f))
        return
    }
    if ((borders == BorderStyle.NONE && !outlineOnly) || (accentKey && borders != BorderStyle.GLOW)) return
    val color = when {
        borders == BorderStyle.GLOW -> colors.glowLine
        outlineOnly -> lerp(colors.border, colors.text, 0.35f)
        borders == BorderStyle.DOTTED -> lerp(colors.border, colors.text, 0.45f)
        borders == BorderStyle.BOLD || borders == BorderStyle.DOUBLE -> colors.border.copy(alpha = 1f)
        else -> colors.border.copy(alpha = 0.6f)
    }
    val w = if (borders == BorderStyle.BOLD || outlineOnly) line * 1.8f else line
    val style = if (borders == BorderStyle.DOTTED && !outlineOnly) {
        Stroke(line * 1.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, line * 4f)))
    } else {
        Stroke(w)
    }
    drawPath(keyOutline(left + w / 2, top + w / 2, right - w / 2, bottom - lip - w / 2, r - w / 2, shape), color, style = style)
    if (borders == BorderStyle.DOUBLE && !outlineOnly) {
        val i = line * 3f
        drawPath(keyOutline(left + i, top + i, right - i, bottom - i, r - i / 2, shape), color.copy(alpha = 0.6f), style = Stroke(line * 0.7f))
    }
}

/** Space between the keys and the sides of the keyboard. */
private val KEYS_SIDE = 6.dp

/** The key held down right now, typed early if another one is touched before it's let go. */
internal class PendingPress {
    var pending: (() -> Unit)? = null

    fun flush() {
        val p = pending
        pending = null
        p?.invoke()
    }

    fun drop(own: () -> Unit) {
        if (pending === own) pending = null
    }
}

/** How far, in key widths, a finger slides before it is drawing a word. */
private const val SWIPE_START = 1.4f

/** The word being drawn over the letters: where they are, and the line so far (root coordinates). */
internal class SwipeStroke {
    val letters = HashMap<Char, () -> Offset?>()
    var line by mutableStateOf<List<Offset>>(emptyList())
        private set
    var drawing by mutableStateOf(false)
        private set

    fun show(points: List<Offset>) {
        line = points.toList()
        drawing = true
    }

    /** The line stays where it is and fades. */
    fun end() {
        drawing = false
    }

    fun toAction(points: List<Offset>, keyWidth: Float): KeyAction.Swipe {
        val unit = keyWidth.coerceAtLeast(1f)
        fun Offset.scaled() = SwipePoint(x / unit, y / unit)
        val keys = letters.mapNotNull { (c, centre) -> centre()?.let { c to it.scaled() } }.toMap()
        return KeyAction.Swipe(points.map { it.scaled() }, keys)
    }
}

private val LocalSwipe = androidx.compose.runtime.staticCompositionLocalOf<SwipeStroke?> { null }

/** The line under the finger, thinner towards where it began. */
@Composable
private fun SwipeTrail(stroke: SwipeStroke, color: Color, modifier: Modifier) {
    val shown by animateFloatAsState(if (stroke.drawing) 1f else 0f, tween(if (stroke.drawing) 40 else 220), label = "swipe")
    var origin by remember { mutableStateOf(Offset.Zero) }
    androidx.compose.foundation.Canvas(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        if (shown <= 0f) return@Canvas
        val points = stroke.line.takeLast(TRAIL_POINTS)
        for (i in 1 until points.size) {
            val t = i / points.size.toFloat()
            drawLine(color.copy(alpha = 0.85f * t * shown), points[i - 1] - origin, points[i] - origin, (2f + 4f * t).dp.toPx(), StrokeCap.Round)
        }
    }
}

private const val TRAIL_POINTS = 60

private val LocalPendingPress = androidx.compose.runtime.staticCompositionLocalOf { PendingPress() }

/** A key's last layout coordinates, read only when it's pressed. */
private class PositionHolder {
    var coords: androidx.compose.ui.layout.LayoutCoordinates? = null

    /** The drawn key inside its touch area. */
    var face = IntRect.Zero

    fun originInRoot(): Offset? = coords?.takeIf { it.isAttached }?.positionInRoot()

    fun centerInRoot(): Offset? = coords?.takeIf { it.isAttached }?.let {
        it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)
    }

    /** The key's left edge and the screen width, in px. */
    fun horizontalSpan(): Pair<Float, Float>? {
        val c = coords?.takeIf { it.isAttached } ?: return null
        val rootWidth = c.findRootCoordinates().size.width.toFloat()
        return if (rootWidth > 0f) c.positionInRoot().x to rootWidth else null
    }

    /** Where the key's centre sits across the keyboard, 0..1 (for the Glyph light). */
    fun centerFraction(): Float {
        val c = coords?.takeIf { it.isAttached } ?: return 0.5f
        val rootWidth = c.findRootCoordinates().size.width
        return if (rootWidth > 0) (c.positionInRoot().x + c.size.width / 2f) / rootWidth else 0.5f
    }
}

/** The space bar: small dot-matrix wordmark with the accent dot. */
@Composable
private fun SpaceLabel(content: Color, accent: Color, metrics: KeyboardMetrics, text: String = "CENTIKEYS") {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                style = labelStyle((metrics.keyHeight.value * 0.25f).sp, sans = false),
                color = content.copy(alpha = 0.55f),
                maxLines = 1,
            )
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size((metrics.keyHeight.value * 0.13f).dp)
                    .background(accent, androidx.compose.foundation.shape.CircleShape),
            )
        }
    }
}

/** A box that fades while pressed and calls [onClick] on release. */
@Composable
internal fun PressableBox(onClick: () -> Unit, modifier: Modifier, label: String?, content: @Composable () -> Unit) {
    val currentOnClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (pressed) 0.45f else 1f, label = "pressAlpha")
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha }
            .semantics {
                role = Role.Button
                if (label != null) contentDescription = label
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    val up = waitForUpOrCancellation()
                    pressed = false
                    if (up != null) currentOnClick()
                }
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A small static keyboard drawing for theme cards. */
@Composable
fun MiniKeyboard(
    palette: KeyboardPalette,
    modifier: Modifier = Modifier,
    scene: KeyboardThemeId? = null,
    /** For small tiles: fewer, larger keys and no suggestion bar, so the shape and colours still read. */
    simple: Boolean = false,
    padding: PaddingValues = PaddingValues(8.dp),
) {
    val colors = remember(palette) { KeyboardColors.from(palette) }
    Box(modifier.keyboardBackdrop(colors)) {
        if (scene != null && scene.hasScene) SuiteScene(scene)
        Canvas(Modifier.fillMaxSize().padding(padding)) {
            val rows = if (simple) listOf(6, 5, 4) else listOf(10, 9, 9, 5)
            val bar = if (simple) 0 else 1
            val gap = 3.dp.toPx()
            val rowH = (size.height - gap * (rows.size + bar - 1)) / (rows.size + bar)
            val line = 0.6.dp.toPx()
            // Suggestions: three short words.
            if (!simple) {
                for (k in 0 until 3) {
                    val w = size.width * 0.14f
                    val h = rowH * 0.16f
                    val x = size.width * (k * 2 + 1) / 6f - w / 2
                    drawRoundRect(colors.text.copy(alpha = if (k == 1) 0.7f else 0.35f), Offset(x, (rowH - h) / 2), Size(w, h), CornerRadius(h / 2))
                }
            }
            rows.forEachIndexed { i, count ->
                val top = (rowH + gap) * (i + bar)
                if (i == rows.lastIndex) {
                    val weights = if (simple) listOf(1.3f, 3.4f, 1.3f) else listOf(1.5f, 1f, 1f, 4f, 1f, 1.5f)
                    val unit = (size.width - gap * weights.lastIndex) / weights.sum()
                    var x = 0f
                    weights.forEachIndexed { j, w ->
                        val color = if (j == weights.lastIndex) colors.accent else if (j == 0 || (j == 1 && !simple)) colors.functionKey else colors.key
                        drawSampleKey(colors, color, palette.shape, palette.borders, Offset(x, top), Size(unit * w, rowH), line, accentKey = j == weights.lastIndex)
                        x += unit * w + gap
                    }
                } else {
                    val inset = if (i == 1) size.width * (if (simple) 0.08f else 0.05f) else 0f
                    val w = (size.width - inset * 2 - gap * (count - 1)) / count
                    for (k in 0 until count) {
                        val x = inset + k * (w + gap)
                        val rowKey = colors.rowKey(i)
                        val keyColor = if (colors.multicolor) Color(KeyboardPalettes.multicolorKey(i, k)) else rowKey?.let { Color(it) } ?: colors.key
                        drawSampleKey(colors, keyColor, palette.shape, palette.borders, Offset(x, top), Size(w, rowH), line)
                        // A dot for the letter.
                        val dot = if (colors.multicolor) Color(KeyboardPalette.contentOn(KeyboardPalettes.multicolorKey(i, k))) else rowKey?.let { colors.inkOn(it) } ?: colors.text
                        if (!simple) drawCircle(dot, rowH * 0.09f, Offset(x + w / 2, top + rowH / 2))
                    }
                }
            }
        }
    }
}
