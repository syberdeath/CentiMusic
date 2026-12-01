package com.centi.contacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.centi.contacts.data.Settings
import com.centi.contacts.data.StartPage
import com.centi.contacts.data.ThemeMode
import com.centi.contacts.ui.components.DotLine
import com.centi.contacts.ui.components.DotToggle
import com.centi.contacts.ui.components.Label
import com.centi.contacts.ui.components.SegmentedSwitch
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.CIcons

@Composable
fun SettingsPage(state: ContactsUiState, settings: Settings, onChange: ((Settings) -> Settings) -> Unit) {
    val context = LocalContext.current
    val colors = C.colors
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = C.gutter, end = C.gutter, bottom = 24.dp),
    ) {
        item(key = "look") {
            Section("01", "Look") {
                ChoiceRow(
                    "Theme",
                    listOf("System", "Light", "Dark"),
                    settings.theme.ordinal,
                ) { i -> onChange { it.copy(theme = ThemeMode.entries[i]) } }
                DotLine(Modifier.padding(horizontal = 20.dp))
                ChoiceRow(
                    "Open on",
                    listOf("People", "Starred", "Keypad"),
                    settings.startPage.ordinal,
                ) { i -> onChange { it.copy(startPage = StartPage.entries[i]) } }
            }
        }
        item(key = "list") {
            Section("02", "List") {
                ToggleRow("Sort by last name", "Group people under their surname", settings.sortByLastName) { v ->
                    onChange { it.copy(sortByLastName = v) }
                }
                DotLine(Modifier.padding(horizontal = 20.dp))
                ToggleRow("Show phone numbers", "Under each name in People", settings.showNumbers) { v ->
                    onChange { it.copy(showNumbers = v) }
                }
            }
        }
        item(key = "feel") {
            Section("03", "Feel") {
                ToggleRow("Haptic feedback", "Ticks on keys, switches and the scroller", settings.haptics) { v ->
                    onChange { it.copy(haptics = v) }
                }
            }
        }
        item(key = "contacts") {
            Section("04", "Contacts") {
                LinkRow("New contact", CIcons.PersonAdd) { ContactActions.add(context) }
                DotLine(Modifier.padding(horizontal = 20.dp))
                LinkRow("Accounts, import & export", CIcons.ArrowOut) { ContactActions.openSystemContacts(context) }
                DotLine(Modifier.padding(horizontal = 20.dp))
                LinkRow("App permissions", CIcons.Lock) { ContactActions.appSettings(context) }
            }
        }
        item(key = "about") {
            val version = remember {
                runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0"
            }
            Section("05", "About") {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("CENTI", style = C.type.dot, color = colors.text)
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(7.dp).clip(CircleShape).background(colors.red))
                    }
                    Spacer(Modifier.height(10.dp))
                    Label("CentiContacts  /  v$version", color = colors.textDim)
                    Spacer(Modifier.height(4.dp))
                    Label("${state.contacts.size} people  /  ${state.favourites.size} starred")
                    Spacer(Modifier.height(4.dp))
                    Label("Offline. Nothing leaves this phone.")
                }
            }
        }
        item(key = "pad") { Spacer(Modifier.navigationBarsPadding()) }
    }
}

/** "01  LOOK" over a rounded card. */
@Composable
private fun Section(number: String, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 6.dp, top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Label(number)
            Spacer(Modifier.width(10.dp))
            Label(title, color = C.colors.text)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(C.cardRadius))
                .background(C.colors.card)
                .padding(vertical = 6.dp),
            content = content,
        )
    }
}

@Composable
private fun ChoiceRow(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(title, style = C.type.body, color = C.colors.text)
        Spacer(Modifier.height(10.dp))
        SegmentedSwitch(options, selected.toFloat(), onSelect, height = 42.dp, track = C.colors.cardHigh)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = C.type.body, color = C.colors.text)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = C.type.bodySmall, color = C.colors.textDim)
        }
        Spacer(Modifier.width(12.dp))
        DotToggle(checked, onChange)
    }
}

@Composable
private fun LinkRow(title: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = C.type.body, color = C.colors.text, modifier = Modifier.weight(1f))
        Icon(icon, contentDescription = null, tint = C.colors.textDim, modifier = Modifier.size(20.dp))
    }
}
