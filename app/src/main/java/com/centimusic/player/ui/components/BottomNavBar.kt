package com.centimusic.player.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.centi.kit.components.Dock
import com.centi.kit.components.DockItem
import com.centimusic.player.navigation.Routes
import com.centimusic.player.ui.theme.NmIcons

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", NmIcons.Home),
    Tab(Routes.SEARCH, "Search", NmIcons.Search),
    Tab(Routes.LIBRARY, "Library", NmIcons.Library),
)

/**
 * CentiMusic's bar on the CentiSuite dock (the same full-width dock as CentiDial, CentiContact and
 * CentiMessage): Home · Search · Library. The active tab lights red.
 */
@Composable
fun BottomNavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    Dock(modifier) {
        tabs.forEach { tab ->
            val selected = tab.route == selectedTab
            DockItem(
                tab.label,
                selected = selected,
                onClick = {
                    if (!selected) haptics.tick()
                    onSelect(tab.route)
                },
            ) { tint -> Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
        }
    }
}
