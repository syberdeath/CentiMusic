package com.centimusic.player.ui.components

import com.centimusic.player.ui.themes.springClick
import com.centimusic.player.ui.themes.emoGlowBorder
import androidx.compose.ui.draw.shadow
import com.centimusic.player.ui.themes.reggaeGlowBorder
import com.centimusic.player.ui.themes.drawReggaeRule
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.border
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing

/** 48dp touch target around a 24dp icon. */
@Composable
fun NmIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NmTheme.colors.textPrimary,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(Spacing.touchTarget)
            .clip(CircleShape)
            .springClick(enabled = enabled, ripple = true, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = if (enabled) tint else tint.copy(alpha = 0.3f), modifier = Modifier.size(iconSize))
    }
}

/** Icon on a soft circular surface — used for library categories and settings rows. */
@Composable
fun CircleIcon(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 48.dp, tint: Color = NmTheme.colors.textPrimary) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        Box(modifier) { com.centimusic.player.ui.themes.EmoIconDisc(icon, size) }
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        Box(modifier) { com.centimusic.player.ui.themes.ZenIconDisc(icon, size) }
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        Box(modifier) { com.centimusic.player.ui.themes.ReggaeIconDisc(icon, size) }
        return
    }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) NmTheme.colors.surfaceHigh else NmTheme.colors.surface)
            .then(if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) Modifier else Modifier.border(1.dp, NmTheme.colors.divider, CircleShape))
            .hudTick(NmTheme.colors.accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

/** The red circular play button used on collection headers. */
@Composable
fun AccentPlayButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 52.dp, contentDescription: String = "Play") {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        Box(modifier.size(size).springClick(onClick = onClick).emoGlowBorder(CircleShape, 1.5.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(com.centimusic.player.ui.themes.Em.Red, com.centimusic.player.ui.themes.Em.Blood))), contentAlignment = Alignment.Center) { Icon(NmIcons.Play, contentDescription, tint = Color.White, modifier = Modifier.size(size * 0.42f)) }
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        Box(modifier.size(size).springClick(onClick = onClick).shadow(8.dp, CircleShape, clip = false).clip(CircleShape).background(com.centimusic.player.ui.themes.Zn.Ink), contentAlignment = Alignment.Center) { Icon(NmIcons.Play, contentDescription, tint = Color.White, modifier = Modifier.size(size * 0.4f)) }
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        Box(
            modifier
                .size(size)
                .springClick(onClick = onClick)
                .reggaeGlowBorder(CircleShape, 1.5.dp)
                .clip(CircleShape)
                .background(com.centimusic.player.ui.themes.Rg.Yellow),
            contentAlignment = Alignment.Center,
        ) { Icon(NmIcons.Play, contentDescription, tint = com.centimusic.player.ui.themes.Rg.Black, modifier = Modifier.size(size * 0.42f)) }
        return
    }
    Box(
        modifier
            .size(size)
            .neonGlow(NmTheme.colors.accent)
            .clip(CircleShape)
            .background(if (NmTheme.mode.flatPlay) NmTheme.colors.inverse else NmTheme.colors.accent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(NmIcons.Play, contentDescription, tint = if (NmTheme.mode.flatPlay) NmTheme.colors.onInverse else NmTheme.colors.onAccent, modifier = Modifier.size(size * 0.42f))
    }
}

/** Compact outlined pill used for secondary actions (Shuffle, Add songs, Browse files). */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = false,
    trailingIcon: ImageVector? = null,
) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        com.centimusic.player.ui.themes.EmoButton(text, onClick, modifier, icon, filled, trailingIcon)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        com.centimusic.player.ui.themes.ZenButton(text, onClick, modifier, icon, filled, trailingIcon)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        com.centimusic.player.ui.themes.ReggaeButton(text, onClick, modifier, icon, filled, trailingIcon)
        return
    }
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .height(40.dp)
            .clip(shape)
            .background(if (filled) colors.inverse else colors.surface)
            .border(1.dp, if (filled) colors.inverse else colors.divider, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val content = if (filled) colors.onInverse else colors.textPrimary
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = NmTheme.type.label, color = content)
        if (trailingIcon != null) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(trailingIcon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun NmDivider(modifier: Modifier = Modifier, startIndent: Dp = 0.dp) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        androidx.compose.foundation.Canvas(modifier.padding(start = startIndent).fillMaxWidth().height(2.dp)) { drawLine(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(com.centimusic.player.ui.themes.Em.Border, com.centimusic.player.ui.themes.Em.Blood.copy(alpha = 0.6f), com.centimusic.player.ui.themes.Em.Border)), androidx.compose.ui.geometry.Offset(0f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width, size.height / 2f), strokeWidth = 1f * density) }
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        androidx.compose.foundation.Canvas(modifier.padding(start = startIndent).fillMaxWidth().height(2.dp)) { drawLine(com.centimusic.player.ui.themes.Zn.Border, androidx.compose.ui.geometry.Offset(0f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width, size.height / 2f), strokeWidth = 1f * density) }
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        androidx.compose.foundation.Canvas(modifier.padding(start = startIndent).fillMaxWidth().height(4.dp)) {
            drawReggaeRule()
        }
        return
    }
    // Nothing OS-style dotted rule.
    val color = NmTheme.colors.textPrimary
    androidx.compose.foundation.Canvas(
        modifier
            .padding(start = startIndent)
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val step = 5.dp.toPx()
        val r = 0.7.dp.toPx()
        var x = r
        while (x < size.width) {
            drawCircle(color, radius = r, center = androidx.compose.ui.geometry.Offset(x, size.height / 2), alpha = 0.22f)
            x += step
        }
    }
}

/** Small uppercase dot-matrix label: "COLLECTION". */
@Composable
fun Kicker(text: String, modifier: Modifier = Modifier) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        Text(text.uppercase(), style = NmTheme.type.dotCaption, color = com.centimusic.player.ui.themes.Em.Red, modifier = modifier)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        Text(text.uppercase(), style = NmTheme.type.dotCaption, color = com.centimusic.player.ui.themes.Zn.Sakura, modifier = modifier)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        Text(text.uppercase(), style = NmTheme.type.dotCaption, color = com.centimusic.player.ui.themes.Rg.Yellow, modifier = modifier)
        return
    }
    Text(text.uppercase(), style = NmTheme.type.dotCaption, color = NmTheme.colors.textSecondary, modifier = modifier)
}

/** Faint dot lattice drawn behind content, like Nothing OS wallpapers and widgets. */
fun Modifier.dotGrid(color: androidx.compose.ui.graphics.Color, spacing: Dp = 18.dp, alpha: Float = 0.07f): Modifier =
    this.then(
        Modifier.drawBehind {
            val step = spacing.toPx()
            val r = 0.9.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) {
                    drawCircle(color, radius = r, center = androidx.compose.ui.geometry.Offset(x, y), alpha = alpha)
                    x += step
                }
                y += step
            }
        },
    )

/**
 * Nothing-style widget tile: rounded surface, icon in a circle, a big dot-matrix value and a small
 * uppercase label.
 */
@Composable
fun StatTile(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: androidx.compose.ui.graphics.Color = NmTheme.colors.textPrimary,
    height: Dp = 118.dp,
) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        com.centimusic.player.ui.themes.EmoStatTile(icon, value, label, onClick, modifier, height)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        com.centimusic.player.ui.themes.ZenStatTile(icon, value, label, onClick, modifier, height)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        com.centimusic.player.ui.themes.ReggaeStatTile(icon, value, label, onClick, modifier, height)
        return
    }
    val colors = NmTheme.colors
    Column(
        modifier
            // At least [height]; taller when a theme's fonts need it, so the label never clips.
            .heightIn(min = height)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .border(1.dp, colors.divider, RoundedCornerShape(24.dp))
            .hudCorner(colors.accent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.surfaceHigh)
                .border(1.dp, colors.accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
        }
        Column {
            Text(value, style = NmTheme.type.screenTitle.copy(fontSize = 34.sp, lineHeight = 36.sp), color = colors.textPrimary, maxLines = 1)
            Text(label.uppercase(), style = NmTheme.type.dotCaption.copy(fontSize = 11.sp), color = colors.textSecondary, maxLines = 1)
        }
    }
}

/** "Recently Played ........ See all" */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    /** Spec-sheet numbering, "01", "02"…, shown before the title. */
    number: Int? = null,
) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        com.centimusic.player.ui.themes.EmoSectionHeader(title, modifier, action, onAction, number)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        com.centimusic.player.ui.themes.ZenSectionHeader(title, modifier, action, onAction, number)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        com.centimusic.player.ui.themes.ReggaeSectionHeader(title, modifier, action, onAction, number)
        return
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Section marker in the theme's voice: HUD bar, Nothing red dot, Reggae tricolour, none on Light.
        when (NmTheme.mode) {
            com.centimusic.player.data.preferences.ThemeMode.JARVIS -> Box(
                Modifier
                    .padding(end = Spacing.s)
                    .size(width = 3.dp, height = 16.dp)
                    .neonGlow(NmTheme.colors.accent, shape = RoundedCornerShape(2.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(NmTheme.colors.accent),
            )
            com.centimusic.player.data.preferences.ThemeMode.DARK -> Box(
                Modifier.padding(end = Spacing.s).size(6.dp).clip(CircleShape).background(NmTheme.colors.accent),
            )
            com.centimusic.player.data.preferences.ThemeMode.REGGAE -> Row(Modifier.padding(end = Spacing.s), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(Color(0xFF009B3A), Color(0xFFFCD116), Color(0xFFE31B23)).forEach {
                    Box(Modifier.size(width = 3.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(it))
                }
            }
            com.centimusic.player.data.preferences.ThemeMode.LIGHT -> Unit
            com.centimusic.player.data.preferences.ThemeMode.NOTHING_DARK,
            com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT -> Box(
                Modifier.padding(end = Spacing.s).size(6.dp).clip(CircleShape).background(NmTheme.colors.accent),
            )
            com.centimusic.player.data.preferences.ThemeMode.NEON -> Box(
                Modifier
                    .padding(end = Spacing.s)
                    .size(width = 3.dp, height = 16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(NmTheme.colors.accent, NmTheme.colors.accent2))),
            )
            // Lo-fi Café: a caramel coffee bean.
            com.centimusic.player.data.preferences.ThemeMode.CAFE -> Box(
                Modifier.padding(end = Spacing.s).size(width = 9.dp, height = 6.dp).clip(CircleShape).background(NmTheme.colors.accent),
            )
            // Galaxy: a small glowing planet.
            com.centimusic.player.data.preferences.ThemeMode.GALAXY -> Box(
                Modifier
                    .padding(end = Spacing.s)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(NmTheme.colors.accent3, NmTheme.colors.accent))),
            )
            // Jazz Noir: a gold deco diamond.
            com.centimusic.player.data.preferences.ThemeMode.JAZZ -> Box(
                Modifier
                    .padding(start = 2.dp, end = Spacing.s)
                    .graphicsLayer { rotationZ = 45f }
                    .size(7.dp)
                    .background(NmTheme.colors.accent),
            )
            // The later themes draw their own little token: a pixel, a leaf, a snowflake, a pick...
            com.centimusic.player.data.preferences.ThemeMode.ARCADE,
            com.centimusic.player.data.preferences.ThemeMode.SYNTH,
            com.centimusic.player.data.preferences.ThemeMode.FOREST,
            com.centimusic.player.data.preferences.ThemeMode.WINTER,
            com.centimusic.player.data.preferences.ThemeMode.CASSETTE,
            com.centimusic.player.data.preferences.ThemeMode.ROCK,
            com.centimusic.player.data.preferences.ThemeMode.GRAFFITI,
            com.centimusic.player.data.preferences.ThemeMode.KAWAII,
            com.centimusic.player.data.preferences.ThemeMode.WESTERN,
            com.centimusic.player.data.preferences.ThemeMode.CLASSICAL,
            com.centimusic.player.data.preferences.ThemeMode.CLOVER,
            com.centimusic.player.data.preferences.ThemeMode.WALLPAPER -> {
                val st = com.centimusic.player.ui.themes.sceneTheme(NmTheme.mode)
                androidx.compose.foundation.Canvas(Modifier.padding(end = Spacing.s).size(14.dp)) {
                    if (st != null) with(st) { token(center, size.minDimension * 0.5f, 0) }
                }
            }
            // Ocean: a teal wave bar.
            com.centimusic.player.data.preferences.ThemeMode.OCEAN -> Box(
                Modifier
                    .padding(end = Spacing.s)
                    .size(width = 3.dp, height = 16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(NmTheme.colors.accent2, NmTheme.colors.accent))),
            )
        }
        if (number != null) {
            Text(
                number.toString().padStart(2, '0'),
                style = NmTheme.type.dotCaption,
                color = NmTheme.colors.accent,
                modifier = Modifier.padding(end = Spacing.s),
            )
        }
        Text(title, style = NmTheme.type.sectionTitle, color = NmTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = NmTheme.type.dotCaption,
                color = NmTheme.colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.s),
            )
        }
    }
}

/** Large dot-matrix screen title with optional trailing actions (Library, Search, Settings). */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        com.centimusic.player.ui.themes.EmoScreenTitle(title, modifier, actions)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        com.centimusic.player.ui.themes.ZenScreenTitle(title, modifier, actions)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        com.centimusic.player.ui.themes.ReggaeScreenTitle(title, modifier, actions)
        return
    }
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = NmTheme.type.screenTitle, color = NmTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Back arrow + optional small title + actions, for detail screens. */
@Composable
fun TopBar(onBack: () -> Unit, modifier: Modifier = Modifier, title: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NmIconButton(NmIcons.Back, "Back", onBack)
        Text(
            title.orEmpty(),
            style = NmTheme.type.title,
            color = NmTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** List row with a circular icon, title, subtitle and chevron (Library categories, Settings). */
@Composable
fun NavigationRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    iconSize: Dp = 48.dp,
    showChevron: Boolean = true,
) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        com.centimusic.player.ui.themes.EmoNavigationRow(icon, title, onClick, modifier, subtitle, value, iconSize, showChevron)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        com.centimusic.player.ui.themes.ZenNavigationRow(icon, title, onClick, modifier, subtitle, value, iconSize, showChevron)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        com.centimusic.player.ui.themes.ReggaeNavigationRow(icon, title, onClick, modifier, subtitle, value, iconSize, showChevron)
        return
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 3.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(NmTheme.colors.surface.copy(alpha = 0.7f))
            .border(1.dp, NmTheme.colors.divider, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(icon, size = iconSize)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = NmTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(subtitle, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Text(value, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary)
            Spacer(Modifier.width(Spacing.xs))
        }
        if (showChevron) {
            Icon(NmIcons.ChevronRight, contentDescription = null, tint = NmTheme.colors.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

/** Centered message with an optional action, for empty and error states. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = NmIcons.Note,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xxxl, vertical = Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (NmTheme.mode) {
            com.centimusic.player.data.preferences.ThemeMode.REGGAE -> com.centimusic.player.ui.themes.ReggaeEmptyArt(icon)
            com.centimusic.player.data.preferences.ThemeMode.DARK -> com.centimusic.player.ui.themes.EmoEmptyArt(icon)
            com.centimusic.player.data.preferences.ThemeMode.LIGHT -> com.centimusic.player.ui.themes.ZenEmptyArt(icon)
            com.centimusic.player.data.preferences.ThemeMode.CAFE,
            com.centimusic.player.data.preferences.ThemeMode.GALAXY,
            com.centimusic.player.data.preferences.ThemeMode.JAZZ,
            com.centimusic.player.data.preferences.ThemeMode.OCEAN -> com.centimusic.player.ui.themes.MascotEmptyArt(NmTheme.mode)
            else -> if (com.centimusic.player.ui.themes.sceneTheme(NmTheme.mode) != null) com.centimusic.player.ui.themes.MascotEmptyArt(NmTheme.mode) else DotMatrixIcon(icon)
        }
        Spacer(Modifier.height(Spacing.xl))
        Text(title, style = NmTheme.type.sectionTitle, color = NmTheme.colors.textPrimary)
        Spacer(Modifier.height(Spacing.s))
        Text(
            message,
            style = NmTheme.type.body,
            color = NmTheme.colors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            PillButton(actionLabel, onAction, filled = true)
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(Spacing.s))
            PillButton(secondaryLabel, onSecondary)
        }
    }
}

/** Dot-matrix "listening" loader: a 5×5 grid of dots bouncing like a tiny equalizer. Purely decorative. */
@Composable
fun DotLoader(modifier: Modifier = Modifier) {
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK) {
        com.centimusic.player.ui.themes.EmoLoader(modifier)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT) {
        com.centimusic.player.ui.themes.ZenLoader(modifier)
        return
    }
    if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) {
        com.centimusic.player.ui.themes.ReggaeLoader(modifier)
        return
    }
    val color = NmTheme.colors.textPrimary
    val accent = NmTheme.colors.accent
    val phase by rememberInfiniteTransition(label = "loader").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_100, easing = androidx.compose.animation.core.LinearEasing)),
        label = "phase",
    )
    androidx.compose.foundation.Canvas(modifier.size(width = 40.dp, height = 28.dp)) {
        val cols = 5
        val rows = 5
        val sx = size.width / cols
        val sy = size.height / rows
        val r = minOf(sx, sy) * 0.3f
        for (c in 0 until cols) {
            val wave = 0.5f + 0.5f * kotlin.math.sin(2f * kotlin.math.PI.toFloat() * (phase + c * 0.19f))
            val lit = 1 + (wave * (rows - 1)).toInt()
            for (row in 0 until rows) {
                val on = row < lit
                val top = row == lit - 1 && c == 2
                drawCircle(
                    color,
                    radius = r,
                    center = androidx.compose.ui.geometry.Offset(sx * (c + 0.5f), size.height - sy * (row + 0.5f)),
                    alpha = if (on) 0.95f else 0.12f,
                )
            }
        }
    }
}

@Composable
fun LoadingState(label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DotLoader()
        Spacer(Modifier.height(Spacing.l))
        Text(label, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary)
    }
}

fun bottomContentPadding(chrome: Dp, extra: Dp = Spacing.l) = PaddingValues(bottom = chrome + extra)

/** Soft neon halo drawn just outside the element (call before clip). */
fun Modifier.neonGlow(color: Color, shape: androidx.compose.ui.graphics.Shape = CircleShape, spread: Dp = 6.dp): Modifier = this.composed {
    // Neon belongs to JARVIS (and a warm version to Reggae); Nothing Dark and Light stay flat.
    val mode = com.centimusic.player.ui.theme.LocalThemeMode.current
    // Print-style Reggae has hard shadows instead of glows.
    if (mode != com.centimusic.player.data.preferences.ThemeMode.JARVIS) return@composed Modifier
    Modifier.drawBehind {
        val grow = spread.toPx()
        for (k in 1..3) {
            val g = grow * k / 3f
            val outline = shape.createOutline(
                androidx.compose.ui.geometry.Size(size.width + g * 2f, size.height + g * 2f),
                layoutDirection,
                this,
            )
            translate(-g, -g) { drawOutline(outline, color, alpha = 0.09f) }
        }
    }
}

/** A short red arc at the top-right of a circle: the HUD tick on icon circles. */
fun Modifier.hudTick(color: Color): Modifier = this.composed {
    if (com.centimusic.player.ui.theme.LocalThemeMode.current != com.centimusic.player.data.preferences.ThemeMode.JARVIS) Modifier else Modifier.hudTickDraw(color)
}

private fun Modifier.hudTickDraw(color: Color): Modifier = this.drawWithContent {
    drawContent()
    val w = 1.5.dp.toPx()
    drawArc(
        color,
        startAngle = -70f,
        sweepAngle = 50f,
        useCenter = false,
        topLeft = androidx.compose.ui.geometry.Offset(w / 2f, w / 2f),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = w, cap = androidx.compose.ui.graphics.StrokeCap.Round),
    )
}

/** A small red corner bracket at the top-right of a card. */
fun Modifier.hudCorner(color: Color): Modifier = this.drawWithContent {
    drawContent()
    val w = 1.5.dp.toPx()
    val len = 14.dp.toPx()
    val inset = 10.dp.toPx()
    val x = size.width - inset
    val y = inset
    drawLine(color, androidx.compose.ui.geometry.Offset(x - len, y), androidx.compose.ui.geometry.Offset(x, y), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(x, y + len), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
}

/** Nothing Dark and Light use a flat black/white play button rather than an accent one. */
internal val com.centimusic.player.data.preferences.ThemeMode.flatPlay: Boolean
    get() = this == com.centimusic.player.data.preferences.ThemeMode.DARK || this == com.centimusic.player.data.preferences.ThemeMode.LIGHT ||
        this == com.centimusic.player.data.preferences.ThemeMode.NOTHING_DARK || this == com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT
