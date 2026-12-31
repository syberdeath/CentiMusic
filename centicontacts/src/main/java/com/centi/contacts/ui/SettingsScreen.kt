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
import com.centi.kit.components.CardDivider
import com.centi.kit.components.ChoiceDialog
import com.centi.kit.components.CircleIcon
import com.centi.kit.components.GroupLabel
import com.centi.kit.components.Kicker
import com.centi.kit.components.NmDivider
import com.centi.kit.components.LookSection
import com.centi.kit.look.LookStore
import com.centi.kit.look.rememberSharedLook
import com.centi.contacts.ui.components.LocalSettings
import com.centi.kit.components.NavigationRow
import com.centi.kit.components.PillButton
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.ToggleRow
import com.centi.kit.components.TopBar
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.DotGlyphs
import com.centi.kit.theme.DotIcon
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

private enum class Picker { Avatar, Start, Call }

@Composable
fun SettingsScreen(state: ContactsUiState, vm: ContactsViewModel, nav: Nav) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val settings = LocalSettings.current
    val look = rememberSharedLook()
    val lookStore = remember { LookStore.get(context) }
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

            // The same status row as CentiDial's "Phone app", here for the link to CentiDial.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIcon(DialIcons.Phone, size = 56.dp, tint = if (dialInstalled) colors.textPrimary else colors.accent)
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text("CentiDial", style = NmTheme.type.title, color = colors.textPrimary)
                    Text(
                        if (dialInstalled) "Linked — calls and the Dialer tab open CentiDial" else "Not installed — calls use your default phone app",
                        style = NmTheme.type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (dialInstalled) {
                    Spacer(Modifier.width(Spacing.s))
                    PillButton("Open", { ContactActions.openDialer(context) }, filled = true)
                }
            }
            Spacer(Modifier.height(Spacing.m))
            NmDivider(Modifier.padding(horizontal = Spacing.gutter))

            LookSection(look, onChange = { change -> lookStore.update(change) })

            GroupLabel("Appearance")
            SettingsCard {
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
                ToggleRow(DialIcons.Vibrate, "Haptics", "A light tick on taps", settings.haptics) { on ->
                    vm.updateSettings { it.copy(haptics = on) }
                }
            }

            GroupLabel("Contacts")
            SettingsCard {
                NavigationRow(DialIcons.PersonAdd, "New contact", { nav.open(Page.Edit()) })
                CardDivider()
                NavigationRow(DialIcons.Merge, "Merge duplicates", { nav.open(Page.DuplicatesPage) }, subtitle = "Find people saved more than once")
                CardDivider()
                NavigationRow(
                    DialIcons.Cake, "Birthdays", { nav.open(Page.Birthdays) },
                    subtitle = if (settings.birthdayReminders) "Reminders at %02d:00".format(settings.birthdayHour) else "Reminders are off",
                )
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
                        Text("CentiContact", style = NmTheme.type.title, color = colors.textPrimary)
                        Kicker("Version $version")
                    }
                }
            }
        }
    }

    when (picker) {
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
