package com.centimusic.messages.ui.settings

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** Android's own question "make CentiMessage your SMS app?". */
fun askToBeSmsApp(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= 29) {
        val roles = context.getSystemService(RoleManager::class.java)
        if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_SMS)) return roles.createRequestRoleIntent(RoleManager.ROLE_SMS)
    }
    return Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
}

/** Where the SMS app is chosen, for switching back. */
fun defaultAppsSettings() = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)

/** Says what changes, good and bad, before Android asks. */
@Composable
fun SmsAppDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = NmTheme.colors
    val body = NmTheme.type.body
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Get every code", style = NmTheme.type.title, color = c.textPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text("Android hides some codes for 3 hours from apps that aren't the phone's SMS app. Make CentiMessage your SMS app and they arrive right away.", style = body, color = c.textPrimary)
                Text("Your old texts stay, and you can switch back at any time.", style = body, color = c.textSecondary)
                Text("CentiMessage can't receive picture messages (MMS) or RCS chats. If you use those, switch back after you get your code.", style = body, color = c.textSecondary)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Continue", color = c.accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now", color = c.textSecondary) } },
    )
}
