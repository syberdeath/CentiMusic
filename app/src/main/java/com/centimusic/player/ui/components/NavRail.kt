package com.centimusic.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.themes.AppTabs

/** Width of [NavRail], not counting a cut-out beside it. */
val RailWidth = 76.dp

/** Home, Search and Library down the side, for a phone lying on its side. Wears the theme's colours. */
@Composable
fun NavRail(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val haptics = rememberHaptics()
    Column(
        modifier
            .fillMaxHeight()
            .background(colors.surface.copy(alpha = 0.72f))
            .drawBehind { drawLine(colors.divider, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx()) }
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(RailWidth),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppTabs.forEach { tab ->
            val selected = tab.route == selectedTab
            val tint by animateColorAsState(if (selected) colors.accent else colors.textSecondary, label = "railTint")
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(selected, role = Role.Tab) {
                        if (!selected) haptics.tick()
                        onSelect(tab.route)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.size(width = 52.dp, height = 30.dp).clip(RoundedCornerShape(15.dp))
                        .background(if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
                Text(tab.label, style = NmTheme.type.label, color = if (selected) colors.textPrimary else colors.textSecondary, maxLines = 1)
            }
        }
    }
}
