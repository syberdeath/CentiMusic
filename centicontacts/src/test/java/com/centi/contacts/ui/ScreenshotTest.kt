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
import com.centi.kit.components.FilterPills
import com.centi.kit.components.LocalArcMotion
import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SearchField
import com.centi.kit.components.SuiteApp
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.components.SuiteFab
import com.centi.kit.components.SuiteNavBar
import com.centi.kit.components.SuiteTab
import com.centi.kit.theme.Spacing
import com.centi.contacts.data.ContactGroup
import androidx.compose.foundation.layout.padding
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

    private val groups = listOf(
        ContactGroup(1, "Family", people.filter { it.name in setOf("Dad", "Aki Tanaka") }.map { it.id }.toSet()),
        ContactGroup(2, "Friends", people.filter { it.name in setOf("Claire Dunn", "Kofi Mensah", "Mira Okada", "Zoë Martin") }.map { it.id }.toSet()),
        ContactGroup(3, "Work", people.filter { it.name in setOf("Marco Rossi", "Benjamin Alexander Featherstonehaugh") }.map { it.id }.toSet()),
    )
    private val state = ContactsUiState(loading = false, granted = true, contacts = people, groups = groups)
    private val nav = Nav(open = {}, back = {}, openContact = {})

    private fun shot(name: String, theme: ThemeMode = ThemeMode.IRON_MAN, font: com.centi.kit.theme.FontChoice = com.centi.kit.theme.FontChoice.THEME, content: @Composable () -> Unit) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiTheme(Look(theme = theme, font = font)) {
                CompositionLocalProvider(
                    LocalSettings provides Settings(),
                    LocalSuiteApp provides SuiteApp.CONTACT,
                    LocalArcMotion provides false,
                ) {
                    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) { content() }
                }
            }
        }
    }

    /** The home screen as ContactsApp lays it out. */
    @Composable
    private fun Home(tab: Tab, openGroup: Long? = null) {
        Box(Modifier.fillMaxSize()) {
            SuiteBackdrop()
            Column(Modifier.fillMaxSize()) {
                AppHeader("CentiContact", "${people.size} contacts") {
                    NmIconButton(DialIcons.More, "More options", {})
                }
                SearchField("", {}, placeholder = "Search contacts...", autoFocus = false, modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs))
                FilterPills(
                    Tab.entries, tab, { it.title }, {},
                    icon = { t -> when (t) { Tab.Contacts -> null; Tab.Favourites -> DialIcons.StarFilled; Tab.Groups -> DialIcons.Account } },
                )
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.Contacts -> ContactsScreen(state, nav)
                        Tab.Favourites -> FavouritesScreen(state, nav)
                        Tab.Groups -> GroupsScreen(state, openGroup, {}, nav)
                    }
                }
            }
            SuiteFab(DialIcons.Plus, "New contact", {}, Modifier.align(Alignment.BottomEnd).padding(end = Spacing.xl, bottom = 80.dp))
            SuiteNavBar(SuiteTab.CONTACTS, { true }, Modifier.align(Alignment.BottomCenter), tabs = listOf(SuiteTab.DIALER, SuiteTab.RECENTS, SuiteTab.CONTACTS))
        }
    }

    private fun editing(contactId: Long?) = com.centi.contacts.data.ContactDraft(
        first = if (contactId == null) "" else "Maria dela", last = if (contactId == null) "" else "Cruz",
        phones = listOf(com.centi.contacts.data.DraftField(1, "+971 56 000 0000", 2)) +
            if (contactId == null) emptyList() else listOf(com.centi.contacts.data.DraftField(2, "+63 917 000 0000", 1)),
        emails = if (contactId == null) emptyList() else listOf(com.centi.contacts.data.DraftField(3, "maria@example.com", 2)),
        company = if (contactId == null) "" else "Centi Studio",
    ).let { d ->
        EditingState(
            Page.Edit(contactId), loading = false, draft = d, opened = d,
            source = com.centi.contacts.data.ContactSource(contactId = contactId, rawId = contactId),
            accounts = listOf(com.centi.contacts.data.ContactAccount("someone@example.com", "com.google"), com.centi.contacts.data.ContactAccount.PHONE),
        )
    }

    @Composable private fun Editor(contactId: Long?) = EditForm(editing(contactId), {}, {}, {}, {}, {})

    private val day = java.time.LocalDate.of(2026, 5, 12)
    private fun card(name: String, phone: String?, email: String? = null) =
        com.centi.contacts.data.ContactCard(c(name, phone), listOfNotNull(phone), listOfNotNull(email))
    private val doubles = listOf(
        com.centi.contacts.data.DuplicateGroup(com.centi.contacts.data.SameThing.NAME, listOf(card("Claire Dunn", "+44 20 7946 0958"), card("Claire Dunn", null, "claire@example.com"))),
        com.centi.contacts.data.DuplicateGroup(com.centi.contacts.data.SameThing.NAME, listOf(card("Marco Rossi", "+39 347 123 4567"), card("Marco rossi", "+39 347 123 4568"))),
        com.centi.contacts.data.DuplicateGroup(com.centi.contacts.data.SameThing.NUMBER, listOf(card("Dad", "+63 917 123 4567"), card("Papa", "0917 123 4567"))),
    )
    private fun birthdays() = listOf(
        com.centi.contacts.data.BirthdayPerson(people[0], com.centi.contacts.data.Birthday(5, 12, 1990)),
        com.centi.contacts.data.BirthdayPerson(people[2], com.centi.contacts.data.Birthday(5, 13)),
        com.centi.contacts.data.BirthdayPerson(people[4], com.centi.contacts.data.Birthday(9, 1, 1961)),
    )

    @Test fun birthdaysReggae() = shot("17_birthdays_reggae", ThemeMode.REGGAE) { BirthdaysContent(birthdays(), Settings(), false, day, nav, {}, {}) }
    @Test fun birthdaysLight() = shot("17_birthdays_nothing_light", ThemeMode.NOTHING_LIGHT) { BirthdaysContent(birthdays(), Settings(), true, day, nav, {}, {}) }
    @Test fun duplicatesReggae() = shot("18_duplicates_reggae", ThemeMode.REGGAE) { DuplicatesContent(doubles, 1, nav, {}, {}, {}) }
    @Test fun duplicatesNone() = shot("18_duplicates_none") { DuplicatesContent(emptyList(), 0, nav, {}, {}, {}) }
    @Test fun newContact() = shot("16_new_contact_wallpaper", ThemeMode.WALLPAPER) { Editor(null) }
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun editContact() = shot("16_edit_contact_nothing_light", ThemeMode.NOTHING_LIGHT) { Editor(7) }
    @Test fun editContactJarvis() = shot("16_edit_contact_jarvis") { Editor(7) }
    @Test fun fontNunito() = shot("50_font_nunito", ThemeMode.WALLPAPER, com.centi.kit.theme.FontChoice.NUNITO) { Home(Tab.Contacts) }
    @Test fun fontOrbitron() = shot("50_font_orbitron", font = com.centi.kit.theme.FontChoice.ORBITRON) { Home(Tab.Contacts) }
    @Test fun fontList() = shot("50_font_list", ThemeMode.NOTHING_LIGHT) {
        com.centi.kit.components.FontList(com.centi.kit.theme.FontChoice.LORA, {}, Modifier.fillMaxSize())
    }
    @Test fun contactsIronMan() = shot("01_contacts_suite") { Home(Tab.Contacts) }
    @Test fun favouritesIronMan() = shot("02_favourites_suite") { Home(Tab.Favourites) }
    @Test fun groups() = shot("03_groups_suite") { Home(Tab.Groups) }
    @Test fun groupOpen() = shot("04_group_open_suite") { Home(Tab.Groups, openGroup = 2) }
    @Test fun contactsNothingLight() = shot("06_contacts_light_zen", ThemeMode.ZEN) { Home(Tab.Contacts) }
    @Test fun contactsEmo() = shot("07_contacts_dark_emo", ThemeMode.EMO) { Home(Tab.Contacts) }
    @Test fun contactsReggae() = shot("08_contacts_reggae", ThemeMode.REGGAE) { Home(Tab.Contacts) }
    @Test fun contactsNothingDark() = shot("09_contacts_nothing_dark", ThemeMode.NOTHING_DARK) { Home(Tab.Contacts) }
    @Test fun contactsNeon() = shot("10_contacts_neon", ThemeMode.NEON) { Home(Tab.Contacts) }
    @Test fun contactsCafe() = shot("11_contacts_cafe", ThemeMode.CAFE) { Home(Tab.Contacts) }
    @Test fun contactsGalaxy() = shot("12_contacts_galaxy", ThemeMode.GALAXY) { Home(Tab.Contacts) }
    @Test fun contactsJazz() = shot("13_contacts_jazz", ThemeMode.JAZZ) { Home(Tab.Contacts) }
    @Test fun contactsOcean() = shot("14_contacts_ocean", ThemeMode.OCEAN) { Home(Tab.Contacts) }
    @Test fun contactsRock() = shot("15_contacts_rock", ThemeMode.ROCK) { Home(Tab.Contacts) }
    @Test fun contactsGraffiti() = shot("15_contacts_graffiti", ThemeMode.GRAFFITI) { Home(Tab.Contacts) }
    @Test fun contactsWallpaper() = shot("15_contacts_wallpaper", ThemeMode.WALLPAPER) { Home(Tab.Contacts) }
    @Test fun contactsClover() = shot("15_contacts_clover", ThemeMode.CLOVER) { Home(Tab.Contacts) }
    @Test fun contactsKawaii() = shot("15_contacts_kawaii", ThemeMode.KAWAII) { Home(Tab.Contacts) }
    @Test fun contactsWestern() = shot("15_contacts_western", ThemeMode.WESTERN) { Home(Tab.Contacts) }
    @Test fun contactsClassical() = shot("15_contacts_classical", ThemeMode.CLASSICAL) { Home(Tab.Contacts) }
    @Test fun favouritesEmo() = shot("09_favourites_dark_emo", ThemeMode.EMO) { Home(Tab.Favourites) }
    @Test fun settings() = shot("05_settings_ironman") {
        SettingsScreen(state, ContactsViewModel(RuntimeEnvironment.getApplication()), nav)
    }
}
