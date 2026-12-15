package com.centimusic.player.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.centi.kit.components.Dock
import com.centi.kit.components.DockItem
import com.centi.kit.components.SuiteLinks
import com.centi.kit.components.SuiteTab
import com.centi.kit.theme.DialIcons
import com.centimusic.player.navigation.Routes
import com.centimusic.player.ui.theme.NmIcons
import com.centi.kit.theme.NmTheme as KitTheme

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", NmIcons.Home),
    Tab(Routes.SEARCH, "Search", NmIcons.Search),
    Tab(Routes.LIBRARY, "Library", NmIcons.Library),
)

/** The other CentiSuite apps, reached from the Suite item. */
private val suiteApps = listOf(
    Triple("CentiDial", DialIcons.Dialpad, SuiteTab.DIALER),
    Triple("CentiContact", DialIcons.Person, SuiteTab.CONTACTS),
    Triple("CentiMessage", DialIcons.Message, SuiteTab.MESSAGES),
)

/**
 * The CentiSuite bar, the same full-width dock as CentiDial, CentiContact and CentiMessage:
 * Home · Search · Library, then Suite, which opens the other apps. The active tab lights red.
 */
@Composable
fun BottomNavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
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
        DockItem("Suite", selected = false, onClick = { haptics.tick(); menu = true }) { tint ->
            Box {
                Icon(DialIcons.Dialpad, null, tint = tint, modifier = Modifier.size(22.dp))
                DropdownMenu(
                    expanded = menu,
                    onDismissRequest = { menu = false },
                    containerColor = KitTheme.colors.surfaceHigh,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    suiteApps.forEach { (name, icon, target) ->
                        DropdownMenuItem(
                            text = { Text(name, style = KitTheme.type.body, color = KitTheme.colors.textPrimary) },
                            leadingIcon = { Icon(icon, null, tint = KitTheme.colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = { menu = false; SuiteLinks.open(context, target) },
                        )
                    }
                }
            }
        }
    }
}
