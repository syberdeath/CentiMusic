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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.draw.clipToBounds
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
import com.centikeys.keyboard.ui.MiniKeyboard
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

/** The "K" on the keycap, as a 5×7 dot-matrix letter (row by row; X = a dot). */
private val KDots = listOf(
    "X...X",
    "X..X.",
    "X.X..",
    "XX...",
    "X.X..",
    "X..X.",
    "X...X",
)

private val KDotCount = KDots.sumOf { row -> row.count { it == 'X' } }

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBrandMark(t: Float, cap: Color, ink: Color, accent: Color) {
    val u = size.minDimension / 48f
    // A short press around 60–70% of the loop.
    val press = if (t in 0.6f..0.7f) sin(((t - 0.6f) / 0.1f) * PI).toFloat() * 2.2f * u else 0f
    // Skirt (the side of the key), then the face on top.
    drawRoundRect(cap.copy(alpha = 0.38f), Offset(2 * u, 8 * u), Size(44 * u, 38 * u), CornerRadius(11 * u))
    drawRoundRect(cap, Offset(2 * u, 3 * u + press), Size(44 * u, 38 * u), CornerRadius(11 * u))
    // The K types itself in during the first third of the loop, then stays.
    val step = 4.4f * u
    val cx = 22 * u
    val cy = 22 * u + press
    var n = 0
    for (r in KDots.indices) for (c in 0 until 5) {
        if (KDots[r][c] != 'X') continue
        n++
        val appear = ((t * 3.2f) - n / (KDotCount + 1f)).coerceIn(0f, 0.12f) / 0.12f
        drawCircle(ink, radius = 1.65f * u * appear, center = Offset(cx + (c - 2) * step, cy + (r - 3) * step))
    }
    // The status light in the corner, breathing.
    val breathe = 0.82f + 0.18f * sin(t * 2 * PI * 2).toFloat()
    drawCircle(accent, radius = 2.6f * u * breathe, center = Offset(39 * u, 10 * u + press))
}

/** The top of every page: the mark, the page's name, and whether CentiKeys is the keyboard in use. */
@Composable
internal fun PageHeader(tab: SettingsTab, active: Boolean, showStatus: Boolean) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .statusBarsPadding()
            .centered()
            .padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xxl, bottom = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Text(tab.label, style = NmTheme.type.screenTitle, color = colors.textPrimary, maxLines = 1, modifier = Modifier.weight(1f))
        if (showStatus) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (active) colors.accent else colors.textTertiary))
            Spacer(Modifier.width(Spacing.s))
            Text(if (active) "Active" else "Not set up", style = NmTheme.type.dotCaption, color = colors.textSecondary)
        }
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
                            tab.label,
                            style = NmTheme.type.label,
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
            .height(60.dp)
            .shadow(14.dp, shape, ambientColor = colors.accent.copy(alpha = 0.5f), spotColor = colors.accent.copy(alpha = 0.5f))
            .clip(shape)
            .background(colors.accent)
            .clickable(role = Role.Button, onClick = onApply)
            .padding(horizontal = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Previewing", style = NmTheme.type.dotCaption.copy(fontSize = 12.sp, lineHeight = 16.sp), color = colors.onAccent.copy(alpha = 0.75f))
            Text(label, style = NmTheme.type.title, color = colors.onAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("Apply", style = NmTheme.type.label.copy(fontSize = 16.sp), color = colors.onAccent)
        Spacer(Modifier.width(Spacing.s))
        Icon(NmIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
    }
}

// ---- Theme gallery -------------------------------------------------------------------------------

/**
 * The selected theme, large: its keyboard in its own scenery, with the name underneath. Tops both
 * Themes and Style, so every change shows where it's made.
 */
@Composable
internal fun ThemePreview(selected: KeyboardThemeId, palette: KeyboardPalette, inUse: Boolean, wide: Boolean) {
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .centered()
            .padding(horizontal = Spacing.gutter)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider.copy(alpha = 0.6f), shape),
    ) {
        AnimatedContent(
            targetState = selected to palette,
            transitionSpec = { (fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 1.04f)) togetherWith fadeOut(tween(200)) },
            label = "preview",
            modifier = Modifier.fillMaxWidth().aspectRatio(if (wide) 2.8f else 1.8f).clipToBounds(),
        ) { (id, pal) ->
            MiniKeyboard(
                pal,
                scene = id,
                modifier = Modifier.fillMaxSize(),
                padding = PaddingValues(horizontal = if (wide) 140.dp else 18.dp, vertical = 16.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(selected.label, style = NmTheme.type.sectionTitle, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(selected.tagline, modifier = Modifier.padding(top = Spacing.xxs), style = NmTheme.type.caption, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (inUse) {
                Spacer(Modifier.width(Spacing.m))
                Icon(NmIcons.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("In use", style = NmTheme.type.dotCaption, color = colors.textPrimary)
            }
        }
    }
}

/** The gallery: every theme in one grid, a row at a time so only what's on screen draws. */
internal fun LazyListScope.themeGallery(
    state: KeyboardSettingsUi,
    columns: Int,
    onSelect: (KeyboardThemeId) -> Unit,
) {
    item(key = "gallery-head") { Box(Modifier.centered()) { SectionTitle("All themes") } }
    KeyboardThemeId.entries.chunked(columns).forEachIndexed { r, row ->
        item(key = "gallery-$r") {
            Row(
                Modifier.centered().padding(horizontal = Spacing.gutter).padding(bottom = Spacing.l),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                row.forEach { id ->
                    ThemeTile(
                        id = id,
                        palette = state.saved.paletteOf(id, state.custom),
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
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.25f)
                .border(ringWidth.dp, ring, RoundedCornerShape(20.dp))
                .padding(4.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            MiniKeyboard(palette, Modifier.fillMaxSize(), scene = id, simple = true, padding = PaddingValues(start = 10.dp, end = 10.dp, top = 22.dp, bottom = 10.dp))
            if (inUse) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(NmIcons.Check, contentDescription = "In use", tint = colors.onAccent, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.height(Spacing.s))
        Text(
            // The long name doesn't fit a tile; the preview above shows it in full.
            if (id == KeyboardThemeId.CENTIMUSIC) "CentiMusic" else id.label,
            style = NmTheme.type.dotCaption,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
    }
}
