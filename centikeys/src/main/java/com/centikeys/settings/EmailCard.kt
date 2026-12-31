package com.centikeys.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centikeys.keyboard.EmailStore
import com.centikeys.ui.LocalMessenger
import com.centikeys.ui.SettingsCard
import com.centikeys.ui.SettingsDivider
import com.centikeys.ui.ToggleRow
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing

/** Remembered email addresses: on/off, and the list, so a mistyped one can be taken out. */
@Composable
internal fun EmailCard(remember: Boolean, onRemember: (Boolean) -> Unit) {
    val colors = NmTheme.colors
    val context = LocalContext.current
    LaunchedEffect(Unit) { EmailStore.get(context) }
    val emails by EmailStore.emails.collectAsState()
    val message = LocalMessenger.current
    SettingsCard {
        ToggleRow(
            NmIcons.Person, "Suggest my emails",
            "Remembers addresses you type. Kept on this phone only, never from private tabs", remember, onRemember,
        )
        emails.forEach { email ->
            SettingsDivider(start = Spacing.gutter)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = Spacing.gutter, end = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    email,
                    style = NmTheme.type.body,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            EmailStore.remove(context, email)
                            message("Email removed")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(NmIcons.Close, contentDescription = "Remove $email", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
