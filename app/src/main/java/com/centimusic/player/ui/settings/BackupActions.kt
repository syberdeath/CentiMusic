package com.centimusic.player.ui.settings

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.centimusic.player.data.backup.Backup
import com.centimusic.player.data.backup.BackupException
import com.centimusic.player.data.backup.RestoreResult
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.navigation.LocalMessenger
import com.centimusic.player.ui.components.ConfirmDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The two backup rows in Settings. */
class BackupActions(val save: () -> Unit, val restore: () -> Unit)

private fun count(n: Int, one: String, many: String = one + "s") = "$n ${if (n == 1) one else many}"

/** The system file pickers behind "Back up" and "Restore", with a look at the file before restoring. */
@Composable
fun rememberBackupActions(): BackupActions {
    val container = LocalAppContainer.current
    val message = LocalMessenger.current
    // The app's own scope: leaving Settings doesn't cut a backup or a restore short.
    val scope = container.scope
    var opened by remember { mutableStateOf<Backup?>(null) }

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message(
                try {
                    val b = container.backup.save(uri)
                    "Backed up ${count(b.playlists.size, "playlist")} and ${count(b.likes.size, "favorite")}"
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "The backup couldn't be saved there"
                },
            )
        }
    }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                opened = container.backup.open(uri)
            } catch (e: BackupException) {
                message(e.message.orEmpty())
            }
        }
    }
    opened?.let { b ->
        ConfirmDialog(
            title = "Restore this backup?",
            message = "From ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(b.createdAt))}: " +
                "${count(b.playlists.size, "playlist")}, ${count(b.likes.size, "favorite")} and your settings.\n\n" +
                "Playlists and favorites are added to what you have now. Your theme and settings are replaced by the ones in the backup.",
            confirmLabel = "Restore",
            onConfirm = {
                opened = null
                scope.launch {
                    message(
                        try {
                            restored(container.backup.restore(b))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            "Something went wrong while restoring. You can try again safely"
                        },
                    )
                }
            },
            onDismiss = { opened = null },
        )
    }
    return remember(saver, opener, message) {
        BackupActions(
            save = {
                val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                runCatching { saver.launch("CentiMusic backup $day.json") }.onFailure { message("No file picker found") }
            },
            // Some file apps don't know the .json type and call it a plain file.
            restore = {
                runCatching { opener.launch(arrayOf("application/json", "application/octet-stream", "text/*")) }.onFailure { message("No file picker found") }
            },
        )
    }
}

private fun restored(r: RestoreResult): String = buildString {
    append("Restored ${count(r.playlists, "playlist")} and ${count(r.likes, "new favorite")}")
    if (r.missing > 0) append(" · ${count(r.missing, "song")} not on this phone")
}

/** Opens the system folder picker and remembers the folder for lyrics. */
@Composable
fun rememberLyricsFolderPicker(): () -> Unit {
    val container = LocalAppContainer.current
    val message = LocalMessenger.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) container.scope.launch {
            container.lyrics.setFolder(uri)
            message("Lyrics folder set")
        }
    }
    return remember(picker) { { runCatching { picker.launch(null) }.onFailure { message("No file picker found") } } }
}

/** "Lyrics" out of the long address the system gives a folder. */
internal fun lyricsFolderName(uri: String): String? = if (uri.isEmpty()) null else runCatching {
    DocumentsContract.getTreeDocumentId(Uri.parse(uri)).trimEnd('/').substringAfterLast('/').substringAfterLast(':')
}.getOrNull()?.ifEmpty { "Phone storage" } ?: "Chosen folder"
