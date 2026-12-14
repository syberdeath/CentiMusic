package com.centimusic.messages.ui.permission

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.centimusic.messages.ui.components.NmCard
import com.centimusic.messages.ui.components.RowDivider
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.components.GoldTick
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.pressable
import com.centimusic.messages.ui.theme.Spacing

private val permissions = buildList {
    add(Manifest.permission.READ_SMS)
    add(Manifest.permission.RECEIVE_SMS)
    add(Manifest.permission.SEND_SMS)
    add(Manifest.permission.READ_CONTACTS)
    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

@Composable
fun PermissionScreen(onResult: () -> Unit) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    var blocked by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        onResult()
        val smsOk = result[Manifest.permission.READ_SMS] == true && result[Manifest.permission.RECEIVE_SMS] == true
        // No dialog and no rationale means Android won't ask again (denied twice, or a restricted setting).
        val activity = context as? Activity
        blocked = !smsOk && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_SMS)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.gutter, vertical = Spacing.xxl),
    ) {
        Reactor(size = 88.dp)
        Spacer(Modifier.height(Spacing.xl))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoldTick()
            Spacer(Modifier.width(Spacing.s))
            Text("SETUP", style = t.monoStrong, color = c.textPrimary)
        }
        Spacer(Modifier.height(Spacing.s))
        Text("Your texts,\nclearly.", style = t.display, color = c.textPrimary)
        Spacer(Modifier.height(Spacing.l))
        Text(
            "CentiMessages reads the texts already on your phone and shows new ones as they arrive. " +
                "It has no internet access, so your messages never leave this device.",
            style = t.body,
            color = c.textSecondary,
        )

        Spacer(Modifier.height(Spacing.xxl))
        NmCard {
            Need("SMS", "Read your messages and get new ones — OTPs, bank alerts, people.")
            RowDivider()
            Need("SEND", "Reply from CentiMessages using your SIM.")
            RowDivider()
            Need("CONTACTS", "Show names instead of numbers. Optional.")
            RowDivider()
            Need("ALERTS", "Notify you with a one-tap Copy button for codes.")
        }

        Spacer(Modifier.height(Spacing.xxl))

        if (blocked) {
            Text(
                "Android is blocking the SMS permission. Open App info, tap ⋮ then \"Allow restricted settings\" " +
                    "if you see it, then Permissions → SMS → Allow.",
                style = t.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(Spacing.l))
            Button("OPEN APP INFO") {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }
            Spacer(Modifier.height(Spacing.m))
        }
        Button(if (blocked) "TRY AGAIN" else "ALLOW ACCESS") { launcher.launch(permissions) }
    }
}

@Composable
private fun Need(label: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Text(label, style = NmTheme.type.monoStrong, color = NmTheme.colors.textPrimary, modifier = Modifier.width(80.dp))
        Text(text, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Button(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(CircleShape)
            .background(NmTheme.colors.accent)
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = NmTheme.type.monoStrong, color = NmTheme.colors.onAccent)
    }
}
