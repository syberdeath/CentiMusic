package com.centi.contacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.centi.contacts.data.Contact
import com.centi.contacts.data.Settings
import com.centi.contacts.data.sortedForList
import com.centi.contacts.ui.components.LocalSettings
import com.centi.kit.components.AppHeader
import com.centi.kit.components.Dock
import com.centi.kit.components.DockItem
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.dotField
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.CentiTheme
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.DotGlyphs
import com.centi.kit.theme.DotIcon
import com.centi.kit.theme.NmTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the main screens to build/screenshots/ so the design can be checked without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class ScreenshotTest {
    private var id = 0L
    private fun c(name: String, phone: String?, starred: Boolean = false) =
        Contact(++id, "k$id", name, null, starred, phone)

    private val people = listOf(
        c("Aki Tanaka", "+971 54 353 4538", starred = true),
        c("Ava Lindqvist", "+46 70 123 45 67"),
        c("Benjamin Alexander Featherstonehaugh", "+1 555-010-2030"),
        c("Claire Dunn", "+44 20 7946 0958", starred = true),
        c("Dad", "+63 917 123 4567", starred = true),
        c("Kofi Mensah", "+233 20 123 4567"),
        c("Marco Rossi", "+39 347 123 4567"),
        c("Mira Okada", "+81 90 1234 5678"),
        c("Zoë Martin", "+33 6 12 34 56 78", starred = true),
        c("911", "911"),
    ).sortedForList(false)

    private val state = ContactsUiState(loading = false, granted = true, contacts = people)
    private val nav = Nav(open = {}, back = {}, openContact = {})

    private fun shot(name: String, theme: ThemeMode = ThemeMode.IRON_MAN, content: @Composable () -> Unit) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiTheme(Look(theme = theme)) {
                CompositionLocalProvider(LocalSettings provides Settings()) {
                    Box(Modifier.fillMaxSize().background(NmTheme.colors.background).dotField()) { content() }
                }
            }
        }
    }

    /** The home screen as ContactsApp lays it out: header, list, floating dock. */
    @Composable
    private fun Home(tab: Tab) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                AppHeader("Contacts", if (tab == Tab.Contacts) "All  ·  ${people.size}" else "Favourites  ·  ${state.favourites.size}") {
                    NmIconButton(DialIcons.Search, "Search", {})
                    NmIconButton(DialIcons.PersonAdd, "New contact", {})
                    NmIconButton(DialIcons.Settings, "Settings", {})
                }
                Box(Modifier.weight(1f)) {
                    if (tab == Tab.Contacts) ContactsScreen(state, nav) else FavouritesScreen(state, nav)
                }
            }
            Dock(Modifier.align(Alignment.BottomCenter)) {
                DockItem("Contacts", tab == Tab.Contacts, {}) { Icon(DialIcons.Person, null, tint = it, modifier = Modifier.size(22.dp)) }
                DockItem("Favourites", tab == Tab.Favourites, {}) { Icon(DialIcons.Star, null, tint = it, modifier = Modifier.size(22.dp)) }
                DockItem("Dialer", false, {}) { DotIcon(DotGlyphs.ArcReactor, it, size = 22.dp, showGrid = false) }
            }
        }
    }

    @Test fun contactsIronMan() = shot("01_contacts_ironman") { Home(Tab.Contacts) }
    @Test fun favouritesIronMan() = shot("02_favourites_ironman") { Home(Tab.Favourites) }
    @Test fun contactsNothingDark() = shot("03_contacts_nothing_dark", ThemeMode.NOTHING_DARK) { Home(Tab.Contacts) }
    @Test fun contactsNothingLight() = shot("04_contacts_nothing_light", ThemeMode.NOTHING_LIGHT) { Home(Tab.Contacts) }
    @Test fun settings() = shot("05_settings_ironman") {
        SettingsScreen(state, ContactsViewModel(RuntimeEnvironment.getApplication()), nav)
    }
}
