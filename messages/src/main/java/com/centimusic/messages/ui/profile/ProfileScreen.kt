package com.centimusic.messages.ui.profile

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.ContactInfo
import com.centimusic.messages.data.Sms
import com.centimusic.messages.data.SmsClassifier
import com.centimusic.messages.sms.copyToClipboard
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.TechLines
import com.centimusic.messages.ui.components.TopIcon
import com.centimusic.messages.ui.components.clockTime
import com.centimusic.messages.ui.components.dayLabel
import com.centimusic.messages.ui.components.pressable
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

private val LINK = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"]+""")

/** Web links in a conversation, newest first, with the message they came from. */
fun linksIn(messages: List<Sms>): List<Pair<String, Sms>> =
    messages.asReversed().flatMap { m -> LINK.findAll(m.body).map { it.value.trimEnd('.', ',', ')', '!', '?') to m }.toList() }

private enum class Panel { LINKS, CODES, STARRED }

/**
 * A contact's profile: big photo, name, four shortcuts (call, contact, mute, search), cards for
 * theme, chat settings, links, codes and starred messages, and a red Block action.
 */
@Composable
fun ProfileScreen(
    address: String,
    name: String,
    info: ContactInfo,
    messages: List<Sms>,
    starred: Set<Long>,
    muted: Boolean,
    blocked: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onMute: (Boolean) -> Unit,
    onBlock: (Boolean) -> Unit,
    onTheme: () -> Unit,
    onChatSettings: () -> Unit,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    val business = SmsClassifier.isBusiness(address)
    val saved = info.lookupUri != null
    var menu by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<Panel?>(null) }

    val links = remember(messages) { linksIn(messages) }
    val codes = remember(messages) { messages.asReversed().filter { it.otp != null } }
    val stars = remember(messages, starred) { messages.asReversed().filter { it.id in starred } }

    fun launch(intent: Intent) {
        try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { } catch (_: SecurityException) { }
    }
    val openContact = {
        if (saved) launch(Intent(Intent.ACTION_VIEW, Uri.parse(info.lookupUri)))
        else launch(
            Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                putExtra(ContactsContract.Intents.Insert.PHONE, address)
            },
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            TopIcon(NmIcons.Back, "Back", onBack)
            Spacer(Modifier.weight(1f))
            Box {
                TopIcon(NmIcons.More, "More options", { menu = true })
                DropdownMenu(menu, { menu = false }, containerColor = c.surfaceHigh, shape = RoundedCornerShape(16.dp)) {
                    MenuItem("Copy number") { menu = false; copyToClipboard(context, address, sensitive = false, label = "Number copied") }
                    if (!business) MenuItem(if (saved) "Open in Contacts" else "Add to contacts") { menu = false; openContact() }
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Avatar(name, size = 156.dp, photoUri = info.photoUri, active = true)
            Spacer(Modifier.height(Spacing.l))
            Text(name, style = t.headline, color = c.textPrimary, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                when {
                    blocked -> "Blocked"
                    business -> "Business sender"
                    name != address -> address
                    else -> "Not in contacts"
                },
                style = t.body,
                color = if (blocked) c.accent else c.textSecondary,
            )

            Spacer(Modifier.height(Spacing.xxl))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val tile = Modifier.weight(1f)
                if (business) {
                    Shortcut(NmIcons.Copy, "Copy", tile) { copyToClipboard(context, address, sensitive = false, label = "Copied") }
                } else {
                    Shortcut(NmIcons.Phone, "Call", tile) { launch(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", address, null))) }
                    Shortcut(if (saved) NmIcons.Person else NmIcons.PersonAdd, if (saved) "Contact" else "Add", tile, onClick = openContact)
                }
                Shortcut(if (muted) NmIcons.BellOff else NmIcons.Bell, if (muted) "Unmute" else "Mute", tile, active = muted) { onMute(!muted) }
                Shortcut(NmIcons.Search, "Search", tile, onClick = onSearch)
            }

            Spacer(Modifier.height(Spacing.xl))
            Card {
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onTheme).padding(horizontal = Spacing.l, vertical = Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(width = 64.dp, height = 44.dp).clip(RoundedCornerShape(12.dp)).background(c.background),
                        contentAlignment = Alignment.Center,
                    ) { Reactor(size = 34.dp, spinning = false) }
                    Spacer(Modifier.width(Spacing.l))
                    Text("Wallpaper & Theme", style = t.title, color = c.textPrimary, modifier = Modifier.weight(1f))
                    Icon(NmIcons.ChevronRight, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(Spacing.m))
            Card { Item(NmIcons.Settings, "Chat Settings", onClick = onChatSettings) }
            Spacer(Modifier.height(Spacing.m))
            Card {
                Item(NmIcons.Link, "Links", links.size.toString()) { panel = Panel.LINKS }
                Item(NmIcons.Copy, "One-time codes", codes.size.toString()) { panel = Panel.CODES }
                Item(NmIcons.Star, "Starred Messages", stars.size.toString()) { panel = Panel.STARRED }
                Item(if (muted) NmIcons.BellOff else NmIcons.Bell, "Notifications", if (muted) "Muted" else "On") { onMute(!muted) }
            }

            Spacer(Modifier.height(Spacing.l))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onBlock(!blocked) }
                    .padding(horizontal = Spacing.l, vertical = 14.dp)
                    .semantics { contentDescription = if (blocked) "Unblock" else "Block" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(NmIcons.Block, null, tint = c.accent, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(Spacing.l))
                Column {
                    Text(if (blocked) "Unblock" else "Block", style = t.title, color = c.accent)
                    Text(
                        if (blocked) "Show this chat and its alerts again" else "Hide this chat and silence its alerts",
                        style = t.bodySmall,
                        color = c.textTertiary,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }
        TechLines(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs))
    }

    panel?.let { p ->
        PanelSheet(
            title = when (p) {
                Panel.LINKS -> "Links"
                Panel.CODES -> "One-time codes"
                Panel.STARRED -> "Starred messages"
            },
            rows = when (p) {
                Panel.LINKS -> links.map { (url, m) -> PanelRow(url, "${dayLabel(m.date)} · ${clockTime(m.date)}") { launch(Intent(Intent.ACTION_VIEW, Uri.parse(if (url.startsWith("www", true)) "https://$url" else url))) } }
                Panel.CODES -> codes.map { m -> PanelRow(m.otp!!, "${dayLabel(m.date)} · ${clockTime(m.date)} · tap to copy") { copyToClipboard(context, m.otp!!, sensitive = true, label = "Code copied") } }
                Panel.STARRED -> stars.map { m -> PanelRow(m.body, "${dayLabel(m.date)} · ${clockTime(m.date)} · tap to copy") { copyToClipboard(context, m.body, sensitive = false, label = "Copied") } }
            },
            empty = when (p) {
                Panel.LINKS -> "No links in this conversation"
                Panel.CODES -> "No codes in this conversation"
                Panel.STARRED -> "Long-press a message and tap Star to keep it here"
            },
            onDismiss = { panel = null },
        )
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    val c = NmTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.divider.copy(alpha = 0.6f), shape).padding(vertical = 4.dp)) {
        content()
    }
}

@Composable
private fun Item(icon: ImageVector, title: String, value: String? = null, onClick: () -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.xl, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.textPrimary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(Spacing.l))
        Text(title, style = NmTheme.type.title, color = c.textPrimary, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(value, style = NmTheme.type.body, color = c.textSecondary)
            Spacer(Modifier.width(Spacing.s))
        }
        Icon(NmIcons.ChevronRight, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
    }
}

/** One of the four square shortcut tiles under the name. */
@Composable
private fun Shortcut(icon: ImageVector, label: String, modifier: Modifier = Modifier, active: Boolean = false, onClick: () -> Unit) {
    val c = NmTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val edge by animateColorAsState(if (active) c.accent else c.divider.copy(alpha = 0.7f), label = "edge")
    val tint by animateColorAsState(if (active) c.accent else c.textPrimary, label = "tint")
    Column(
        modifier
            .aspectRatio(0.92f)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, edge, shape)
            .pressable(label = label, onClick = onClick)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(Spacing.s))
        Text(label, style = NmTheme.type.bodySmall, color = c.textPrimary)
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, style = NmTheme.type.body, color = NmTheme.colors.textPrimary) }, onClick = onClick)
}

private class PanelRow(val text: String, val detail: String, val onClick: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelSheet(title: String, rows: List<PanelRow>, empty: String, onDismiss: () -> Unit) {
    val c = NmTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Text(title, style = NmTheme.type.headline, color = c.textPrimary, modifier = Modifier.padding(horizontal = Spacing.xl))
        LazyColumn(contentPadding = PaddingValues(top = Spacing.m, bottom = Spacing.xxl)) {
            if (rows.isEmpty()) item {
                Text(empty, style = NmTheme.type.body, color = c.textSecondary, modifier = Modifier.padding(horizontal = Spacing.xl, vertical = 40.dp))
            }
            items(rows) { r ->
                Column(Modifier.fillMaxWidth().clickable(onClick = r.onClick).padding(horizontal = Spacing.xl, vertical = 12.dp)) {
                    Text(r.text, style = NmTheme.type.body, color = c.textPrimary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(r.detail, style = NmTheme.type.bodySmall, color = c.textTertiary)
                }
            }
        }
    }
}
