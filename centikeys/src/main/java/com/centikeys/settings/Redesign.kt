package com.centikeys.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.SuiteScene
import com.centikeys.keyboard.ui.KeyboardColors
import com.centikeys.keyboard.ui.MiniKeyboard
import com.centikeys.keyboard.ui.keyboardBackdrop
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.sin

// ---- Brand ---------------------------------------------------------------------------------------

/**
 * The CentiKeys mark: a keycap seen from the front with a dot-matrix "K" on its face and one
 * accent dot. Alive: the dots type themselves in, the key presses down now and then, and the
 * accent dot breathes. Same symbol as the launcher icon.
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 36.dp, animate: Boolean = true) {
    val colors = NmTheme.colors
    val t = if (animate) {
        val v by rememberInfiniteTransition(label = "brand").animateFloat(
            0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "t",
        )
        v
    } else 0.5f
    val cap = colors.textPrimary
    val ink = colors.background
    val accent = colors.accent
    Canvas(modifier.size(size)) { drawBrandMark(t, cap, ink, accent) }
}

/** The "K" on the keycap, as a 5×5 dot grid (row by row; true = a dot). */
private val KDots = listOf(
    "X...X",
    "X..X.",
    "XXX..",
    "X..X.",
    "X...X",
)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBrandMark(t: Float, cap: Color, ink: Color, accent: Color) {
    val u = size.minDimension / 48f
    // A short press around 60–70% of the loop.
    val press = if (t in 0.6f..0.7f) sin(((t - 0.6f) / 0.1f) * PI).toFloat() * 2.2f * u else 0f
    // Skirt (the side of the key), then the face on top.
    drawRoundRect(cap.copy(alpha = 0.38f), Offset(4 * u, 8 * u), Size(40 * u, 38 * u), CornerRadius(11 * u))
    drawRoundRect(cap, Offset(4 * u, 3 * u + press), Size(40 * u, 38 * u), CornerRadius(11 * u))
    // The dots type in during the first third, then stay.
    val step = 6.2f * u
    val cx = 24 * u
    val cy = 22 * u + press
    var n = 0
    val total = KDots.sumOf { row -> row.count { it == 'X' } } + 1
    for (r in 0 until 5) for (c in 0 until 5) {
        val isAccent = r == 0 && c == 4
        if (KDots[r][c] != 'X') continue
        n++
        val appear = ((t * 3.2f) - n / total.toFloat()).coerceIn(0f, 0.12f) / 0.12f
        val x = cx + (c - 2) * step
        val y = cy + (r - 2) * step
        if (isAccent) {
            val breathe = 1f + 0.18f * sin(t * 2 * PI * 2).toFloat()
            drawCircle(accent, radius = 2.5f * u * breathe * appear, center = Offset(x, y))
        } else {
            drawCircle(ink, radius = 2.1f * u * appear, center = Offset(x, y))
        }
    }
}

/** Brand row at the top of every page: the mark, the name, and whether CentiKeys is the keyboard. */
@Composable
internal fun TopBar(active: Boolean) {
    val colors = NmTheme.colors
    val pulse by rememberInfiniteTransition(label = "status").animateFloat(
        1f, 0.3f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse",
    )
    Row(
        Modifier
            .statusBarsPadding()
            .centered()
            .padding(start = Spacing.gutter, end = Spacing.l, top = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(size = 34.dp)
        Spacer(Modifier.width(Spacing.m))
        Text("CENTIKEYS", style = NmTheme.type.brand.copy(fontSize = 17.sp), color = colors.textPrimary, modifier = Modifier.weight(1f))
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.surface)
                .border(1.dp, colors.divider, RoundedCornerShape(50))
                .padding(horizontal = Spacing.m, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = if (active) pulse else 1f }
                    .clip(CircleShape)
                    .background(if (active) colors.accent else colors.textTertiary),
            )
            Spacer(Modifier.width(Spacing.s))
            Text(if (active) "ACTIVE" else "NOT SET UP", style = NmTheme.type.dotCaption.copy(fontSize = 11.sp), color = colors.textSecondary)
        }
    }
}

/** Big page title with a numbered kicker, Nothing-style. */
@Composable
internal fun PageHeader(tab: SettingsTab) {
    val colors = NmTheme.colors
    val (kicker, subtitle) = when (tab) {
        SettingsTab.THEMES -> "GALLERY" to "${KeyboardThemeId.entries.size} looks, each with its own colours, scenery and mascot."
        SettingsTab.STYLE -> "APPEARANCE" to "Shape, borders, size and effects."
        SettingsTab.TYPING -> "INPUT" to "Layout, feel, words and voice."
        SettingsTab.ABOUT -> "INFO" to "What's new, and who made it."
    }
    Column(Modifier.centered().padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xxl, bottom = Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("0${tab.ordinal + 1}", style = NmTheme.type.dotCaption, color = colors.accent)
            Spacer(Modifier.width(Spacing.s))
            Box(Modifier.width(18.dp).height(1.dp).background(colors.textTertiary))
            Spacer(Modifier.width(Spacing.s))
            Text(kicker, style = NmTheme.type.dotCaption, color = colors.textTertiary)
        }
        Spacer(Modifier.height(Spacing.s))
        Text(tab.label, style = NmTheme.type.screenTitle.copy(fontSize = 40.sp, lineHeight = 44.sp), color = colors.textPrimary)
        Spacer(Modifier.height(Spacing.xs))
        Text(subtitle, style = NmTheme.type.body, color = colors.textSecondary)
    }
}

// ---- Navigation ----------------------------------------------------------------------------------

private val SettingsTab.icon: ImageVector
    get() = when (this) {
        SettingsTab.THEMES -> NmIcons.Palette
        SettingsTab.STYLE -> NmIcons.Appearance
        SettingsTab.TYPING -> NmIcons.Keyboard
        SettingsTab.ABOUT -> NmIcons.Info
    }

/** Floating dock at the bottom: the open page widens into a pill with its name. */
@Composable
internal fun Dock(selected: SettingsTab, aboutDot: Boolean, onSelect: (SettingsTab) -> Unit) {
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(32.dp)
    Row(
        Modifier
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(64.dp)
            .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider, shape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsTab.entries.forEach { tab ->
            val on = tab == selected
            val weight by animateFloatAsState(if (on) 1.7f else 1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow), label = "dockWeight")
            val fill by animateColorAsState(if (on) colors.accent else Color.Transparent, label = "dockFill")
            val ink by animateColorAsState(if (on) colors.onAccent else colors.textSecondary, label = "dockInk")
            Box(
                Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(fill)
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics { this.selected = on; contentDescription = tab.label },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        Icon(tab.icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                        if (tab == SettingsTab.ABOUT && aboutDot && !on) {
                            Box(Modifier.align(Alignment.TopEnd).size(7.dp).clip(CircleShape).background(colors.accent))
                        }
                    }
                    AnimatedVisibility(on, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                        Text(
                            tab.label.uppercase(),
                            style = NmTheme.type.dotCaption,
                            color = ink,
                            maxLines = 1,
                            modifier = Modifier.padding(start = Spacing.s),
                        )
                    }
                }
            }
        }
    }
}

/** "Apply" pill floating above the dock while a picked theme or colour isn't saved yet. */
@Composable
internal fun ApplyPill(label: String, onApply: () -> Unit) {
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .padding(horizontal = Spacing.l)
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(54.dp)
            .shadow(14.dp, shape, ambientColor = colors.accent.copy(alpha = 0.5f), spotColor = colors.accent.copy(alpha = 0.5f))
            .clip(shape)
            .background(colors.accent)
            .clickable(role = Role.Button, onClick = onApply)
            .padding(horizontal = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("PREVIEWING", style = NmTheme.type.dotCaption.copy(fontSize = 10.sp), color = colors.onAccent.copy(alpha = 0.75f))
            Text(label, style = NmTheme.type.title, color = colors.onAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("APPLY", style = NmTheme.type.label.copy(fontSize = 15.sp), color = colors.onAccent)
        Spacer(Modifier.width(Spacing.s))
        Icon(NmIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
    }
}

// ---- Theme gallery -------------------------------------------------------------------------------

enum class GalleryFilter(val label: String) { ALL("All"), MUSIC("CentiMusic"), KEYBOARD("Keyboard") }

private fun GalleryFilter.themes(): List<KeyboardThemeId> = when (this) {
    GalleryFilter.ALL -> KeyboardThemeId.entries
    GalleryFilter.MUSIC -> KeyboardThemeId.entries.filter { it.hasScene }
    GalleryFilter.KEYBOARD -> KeyboardThemeId.entries.filterNot { it.hasScene }
}

/**
 * The selected theme, large: its scenery, its moving mascot and the keyboard in its colours, with
 * its name and a line about it. Crossfades when another theme is picked.
 */
@Composable
internal fun Spotlight(selected: KeyboardThemeId, palette: KeyboardPalette, inUse: Boolean, wide: Boolean) {
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(30.dp)
    Column(Modifier.centered().padding(horizontal = Spacing.l, vertical = Spacing.m)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (wide) 2.1f else 1.18f)
                .clip(shape)
                .border(1.dp, colors.divider, shape),
        ) {
            AnimatedContent(
                targetState = selected to palette,
                transitionSpec = { (fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 1.04f)) togetherWith fadeOut(tween(240)) },
                label = "spotlight",
            ) { (id, pal) ->
                val keys = remember(pal) { KeyboardColors.from(pal) }
                Box(Modifier.fillMaxSize().keyboardBackdrop(keys)) {
                    if (id.hasScene) SuiteScene(id)
                    Box(Modifier.align(Alignment.TopStart).padding(Spacing.l)) {
                        ThemeCardMascot(id, pal, animate = true, size = if (wide) 92.dp else 84.dp)
                    }
                    MiniKeyboard(
                        pal,
                        scene = id,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(if (wide) 0.6f else 1f)
                            .fillMaxHeight(0.52f),
                    )
                }
            }
            Text(
                if (inUse) "● IN USE" else "PREVIEW",
                style = NmTheme.type.dotCaption.copy(fontSize = 11.sp),
                color = if (inUse) colors.onAccent else colors.textPrimary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.m)
                    .clip(RoundedCornerShape(50))
                    .background(if (inUse) colors.accent else colors.surface.copy(alpha = 0.85f))
                    .padding(horizontal = Spacing.m, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(Spacing.l))
        AnimatedContent(selected, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) }, label = "spotlightText") { id ->
            Column(Modifier.padding(horizontal = Spacing.xs)) {
                Text(
                    if (id.hasScene) "CENTIMUSIC THEME" else "KEYBOARD THEME",
                    style = NmTheme.type.dotCaption.copy(fontSize = 11.sp),
                    color = colors.textTertiary,
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(id.label, style = NmTheme.type.sectionTitle.copy(fontSize = 26.sp, lineHeight = 30.sp), color = colors.textPrimary)
                Spacer(Modifier.height(Spacing.xxs))
                Text(id.tagline, style = NmTheme.type.body, color = colors.textSecondary)
            }
        }
    }
}

/** The gallery: filter chips, then tiles a row at a time so only what's on screen draws. */
internal fun LazyListScope.themeGallery(
    state: KeyboardSettingsUi,
    filter: GalleryFilter,
    columns: Int,
    onFilter: (GalleryFilter) -> Unit,
    onSelect: (KeyboardThemeId) -> Unit,
) {
    item(key = "gallery-filter") {
        Row(
            Modifier.centered().padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryFilter.entries.forEach { f ->
                Chip("${f.label}  ${f.themes().size}", f == filter) { onFilter(f) }
            }
        }
    }
    filter.themes().chunked(columns).forEachIndexed { r, row ->
        item(key = "gallery-${filter.name}-$r") {
            Row(
                Modifier.centered().padding(horizontal = Spacing.l).padding(bottom = Spacing.l),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                row.forEach { id ->
                    ThemeTile(
                        id = id,
                        palette = id.palette(state.custom),
                        selected = id == state.selected,
                        inUse = state.loaded && id == state.saved.theme,
                        onClick = { onSelect(id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A gallery tile: a small poster of the theme and its name. Springs when pressed; ringed when picked. */
@Composable
private fun ThemeTile(id: KeyboardThemeId, palette: KeyboardPalette, selected: Boolean, inUse: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.55f, stiffness = 420f), label = "tileScale")
    val ring by animateColorAsState(if (selected) colors.accent else colors.divider, tween(260), label = "tileRing")
    val ringWidth by animateFloatAsState(if (selected) 2.5f else 1f, label = "tileRingWidth")
    val keys = remember(palette) { KeyboardColors.from(palette) }
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.84f)
                .border(ringWidth.dp, ring, RoundedCornerShape(24.dp))
                .padding(4.dp)
                .clip(RoundedCornerShape(20.dp))
                .keyboardBackdrop(keys),
        ) {
            if (id.hasScene) SuiteScene(id)
            Box(Modifier.align(Alignment.TopStart).padding(Spacing.s)) {
                ThemeCardMascot(id, palette, animate = true, size = 44.dp)
            }
            MiniKeyboard(
                palette,
                scene = id,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.55f),
            )
            if (inUse) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.s)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(NmIcons.Check, contentDescription = "In use", tint = colors.onAccent, modifier = Modifier.size(15.dp))
                }
            }
        }
        Spacer(Modifier.height(Spacing.s))
        Text(
            id.label,
            style = NmTheme.type.label.let { if (id.label.length > 13) it.copy(fontSize = it.fontSize * 0.82f) else it },
            color = if (selected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
    }
}

/** A live look at the keyboard as it's set now, at the top of Style. */
@Composable
internal fun StylePreview(selected: KeyboardThemeId, palette: KeyboardPalette, wide: Boolean) {
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(26.dp)
    val keys = remember(palette) { KeyboardColors.from(palette) }
    Box(
        Modifier
            .centered()
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
            .fillMaxWidth()
            .aspectRatio(if (wide) 3.2f else 2.1f)
            .clip(shape)
            .border(1.dp, colors.divider, shape)
            .keyboardBackdrop(keys),
    ) {
        if (selected.hasScene) SuiteScene(selected)
        MiniKeyboard(
            palette,
            scene = selected,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(if (wide) 0.6f else 1f).fillMaxHeight(0.78f),
        )
    }
}
