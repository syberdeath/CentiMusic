package com.centimusic.messages.sms

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast

/**
 * Copies a one-time code. It is flagged sensitive so Android 13+ hides it in the clipboard preview,
 * and Android 13+ shows its own "Copied" confirmation, so the toast is only for older versions.
 */
fun copyToClipboard(context: Context, text: String, sensitive: Boolean, label: String = "Copied") {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText(label, text)
    if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    clipboard.setPrimaryClip(clip)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
    }
}
