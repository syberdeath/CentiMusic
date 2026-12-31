package com.centimusic.files.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.ConfirmDialog
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.files.data.PrivateItem
import com.centimusic.files.data.formatSize
import com.centimusic.files.theme.FIcons

private tailrec fun Context.activity(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.activity()

fun Context.hasScreenLock() = getSystemService(KeyguardManager::class.java).isDeviceSecure

/** Asks for the fingerprint, face or screen lock; the returned function starts it and runs [onUnlocked] on success. */
@Composable
fun rememberUnlock(onProblem: (String) -> Unit, onUnlocked: () -> Unit): () -> Unit {
    val context = LocalContext.current
    // Android 8 and 9 show the screen lock as a page of its own.
    val screenLock = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { if (it.resultCode == Activity.RESULT_OK) onUnlocked() }
    return remember(context, onProblem, onUnlocked) {
        {
            when {
                !context.hasScreenLock() -> onProblem("Set a screen lock or fingerprint in your phone's settings first")
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    val prompt = BiometricPrompt.Builder(context).setTitle("Private folder").setSubtitle("Unlock to see your files").apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                        } else {
                            @Suppress("DEPRECATION") setDeviceCredentialAllowed(true)
                        }
                    }.build()
                    prompt.authenticate(
                        CancellationSignal(), context.mainExecutor,
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onUnlocked()
                            override fun onAuthenticationError(code: Int, message: CharSequence) {
                                if (code != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED && code != BiometricPrompt.BIOMETRIC_ERROR_CANCELED) onProblem(message.toString())
                            }
                        },
                    )
                }
                else -> {
                    @Suppress("DEPRECATION")
                    val ask: Intent? = context.getSystemService(KeyguardManager::class.java).createConfirmDeviceCredentialIntent("Private folder", "Unlock to see your files")
                    if (ask != null) screenLock.launch(ask) else onProblem("Couldn't ask for your screen lock")
                }
            }
        }
    }
}

/** No screenshots, and nothing in the list of recent apps, while private files are on screen. */
@Composable
fun KeepOffScreenshots() {
    val window = LocalContext.current.activity()?.window ?: return
    DisposableEffect(window) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

/** What to know before a file becomes private. */
@Composable
fun MakePrivateDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    "Move ${itemCount(count)} to the private folder?",
    "Your gallery and other apps won't see ${if (count == 1) "it" else "them"} any more. The files live inside CentiFiles, so if you uninstall it they are deleted too. Move them back first.",
    "Move", onConfirm, onDismiss,
)

/** The private files. Only ever opened after unlocking, and closed again when the app leaves the screen. */
@Composable
fun PrivateScreen(vm: AppViewModel) {
    val all by vm.privateItems.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var sheetFor by remember { mutableStateOf<PrivateItem?>(null) }
    var eraseOne by remember { mutableStateOf<PrivateItem?>(null) }
    val files = remember(all) { all.map { it.file } }
    Column(Modifier.fillMaxSize()) {
        PageBar("Private folder", { vm.back() }, if (all.isEmpty()) null else "${itemCount(all.size)}  ·  ${formatSize(files.sumOf { it.size })}") {
            if (all.isNotEmpty()) TextAction("Move all back", { vm.unhide(all) })
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 48.dp)) {
            if (all.isEmpty()) {
                item { Nothing("Nothing private yet", "Open the menu of any file and choose \"Move to private folder\".", FIcons.Lock) }
            } else {
                item {
                    Text(
                        "Uninstalling CentiFiles deletes these files.", style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary,
                        modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                    )
                }
            }
            items(all, key = { it.id }) { p ->
                FileRow(
                    p.file, vm.thumbnails, p.file.subtitle(), selected = false, selecting = false, favourite = false,
                    onClick = { vm.openItem(context, p.file, files) }, onLongClick = { sheetFor = p }, onMore = { sheetFor = p },
                )
            }
        }
    }
    sheetFor?.let { p ->
        ActionSheet(
            p.file.name, "From ${p.from.substringBeforeLast('/').removePrefix(vm.repo.root).trim('/').ifEmpty { "Internal storage" }}", { sheetFor = null },
            listOf(
                SheetAction("Move back", FIcons.Restore) { vm.unhide(listOf(p)) },
                SheetAction("Open with another app", FIcons.File) { if (!context.openFile(p.file)) vm.say("No app on this phone can open this file") },
                SheetAction("Share", FIcons.Share) { context.shareFiles(listOf(p.file)) },
                SheetAction("Delete for good", FIcons.Delete, destructive = true) { eraseOne = p },
            ),
        )
    }
    eraseOne?.let { p ->
        ConfirmDialog("Delete for good?", "\"${p.file.name}\" can't be brought back after this.", "Delete", { vm.erasePrivate(listOf(p)); eraseOne = null }, { eraseOne = null })
    }
}
