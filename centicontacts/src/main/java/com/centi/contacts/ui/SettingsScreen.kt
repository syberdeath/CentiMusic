package com.centi.contacts.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.centi.contacts.data.AvatarStyle
import com.centi.contacts.data.CallAction
import com.centi.contacts.data.StartPage
import com.centi.contacts.data.ThemeMode
import com.centi.contacts.ui.components.CardDivider
import com.centi.contacts.ui.components.ChoiceDialog
import com.centi.contacts.ui.components.CircleIcon
import com.centi.contacts.ui.components.GroupLabel
import com.centi.contacts.ui.components.Kicker
import com.centi.contacts.ui.components.NmDivider
import com.centi.contacts.ui.components.LocalSettings
import com.centi.contacts.ui.components.NavigationRow
import com.centi.contacts.ui.components.PillButton
import com.centi.contacts.ui.components.SettingsCard
import com.centi.contacts.ui.components.ToggleRow
import com.centi.contacts.ui.components.TopBar
import com.centi.contacts.ui.theme.DialIcons
import com.centi.contacts.ui.theme.DotGlyphs
import com.centi.contacts.ui.theme.DotIcon
import com.centi.contacts.ui.theme.NmTheme
import com.centi.contacts.ui.theme.Spacing

private enum class Picker { Theme, Avatar, Start, Call }

@Composable
fun SettingsScreen(state: ContactsUiState, vm: ContactsViewModel, nav: Nav) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val settings = LocalSettings.current
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    var dialInstalled by remember { mutableStateOf(ContactActions.isInstalled(context, ContactActions.CENTI_DIAL)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        dialInstalled = ContactActions.isInstalled(context, ContactActions.CENTI_DIAL)
    }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(nav.back)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = Spacing.xxxl),
        ) {
            Text(
                "Settings",
                style = NmTheme.type.screenTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = Spacing.gutter),
            )
            Spacer(Modifier.height(Spacing.xl))

            // CentiDial's "Phone app" row, here showing the link to CentiDial.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIcon(DialIcons.Phone, size = 56.dp, tint = if (dialInstalled) colors.textPrimary else colors.accent)
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text("CentiDial", style = NmTheme.type.title, color = colors.textPrimary)
                    Text(
                        if (dialInstalled) "Calls and the Dialer tab open CentiDial" else "Not installed — calls use your default phone app",
                        style = NmTheme.type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (dialInstalled) {
                    Spacer(Modifier.width(Spacing.s))
                    PillButton("Open", { ContactActions.openDialer(context) }, accent = true)
                }
            }
            Spacer(Modifier.height(Spacing.m))
            NmDivider(Modifier.padding(horizontal = Spacing.gutter))

            GroupLabel("Appearance")
            SettingsCard {
                NavigationRow(DialIcons.Appearance, "Theme", { picker = Picker.Theme }, value = settings.theme.label)
                CardDivider()
                NavigationRow(DialIcons.Person, "Contact pictures", { picker = Picker.Avatar }, value = settings.avatarStyle.label)
                CardDivider()
                NavigationRow(DialIcons.Star, "Open on", { picker = Picker.Start }, value = settings.startPage.label)
            }

            GroupLabel("List")
            SettingsCard {
                ToggleRow(DialIcons.Swap, "Sort by last name", "Group people under their surname", settings.sortByLastName) { on ->
                    vm.updateSettings { it.copy(sortByLastName = on) }
                }
                CardDivider()
                ToggleRow(DialIcons.PhoneOutline, "Show numbers", "Phone number under each name", settings.showNumbers) { on ->
                    vm.updateSettings { it.copy(showNumbers = on) }
                }
            }

            GroupLabel("Calls")
            SettingsCard {
                NavigationRow(DialIcons.Phone, "Call buttons", { picker = Picker.Call }, value = settings.callAction.label, subtitle = settings.callAction.description)
            }

            GroupLabel("Feel")
            SettingsCard {
                ToggleRow(DialIcons.Vibrate, "Haptics", "A light tick on taps and the A–Z scroller", settings.haptics) { on ->
                    vm.updateSettings { it.copy(haptics = on) }
                }
            }

            GroupLabel("Contacts")
            SettingsCard {
                NavigationRow(DialIcons.PersonAdd, "New contact", { ContactActions.add(context) })
                CardDivider()
                NavigationRow(DialIcons.Account, "Accounts, import & export", { ContactActions.openSystemContacts(context) }, subtitle = "In the system contacts app")
                CardDivider()
                NavigationRow(DialIcons.Shield, "App permissions", { ContactActions.appSettings(context) })
            }

            GroupLabel("About")
            SettingsCard {
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                    CircleIcon(DialIcons.Info, size = 40.dp)
                    Spacer(Modifier.width(Spacing.l))
                    Column(Modifier.weight(1f)) {
                        Text("CentiContacts", style = NmTheme.type.title, color = colors.textPrimary)
                        Kicker("Version $version")
                    }
                }
            }
        }
    }

    when (picker) {
        Picker.Theme -> ChoiceDialog(
            "Theme", ThemeMode.entries, settings.theme, { it.label },
            onSelect = { mode -> vm.updateSettings { it.copy(theme = mode) }; picker = null },
            onDismiss = { picker = null },
        )
        Picker.Avatar -> ChoiceDialog(
            "Contact pictures", AvatarStyle.entries, settings.avatarStyle, { it.label },
            onSelect = { style -> vm.updateSettings { it.copy(avatarStyle = style) }; picker = null },
            onDismiss = { picker = null },
        )
        Picker.Start -> ChoiceDialog(
            "Open on", StartPage.entries, settings.startPage, { it.label },
            onSelect = { page -> vm.updateSettings { it.copy(startPage = page) }; picker = null },
            onDismiss = { picker = null },
        )
        Picker.Call -> ChoiceDialog(
            "Call buttons", CallAction.entries, settings.callAction, { it.label },
            onSelect = { action -> vm.updateSettings { it.copy(callAction = action) }; picker = null },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}
