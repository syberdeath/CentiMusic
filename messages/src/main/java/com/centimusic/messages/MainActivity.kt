package com.centimusic.messages

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.centimusic.messages.sms.Notifier
import com.centimusic.messages.ui.MessagesApp
import com.centimusic.messages.ui.theme.CentiMessagesTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    /** Sender to open, from a tapped notification or a "sms:" link. */
    private val openRequests = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Notifier.createChannels(this)
        if (savedInstanceState == null) handle(intent)
        setContent { CentiMessagesTheme { MessagesApp(openRequests) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        intent ?: return
        val address = intent.getStringExtra(EXTRA_ADDRESS)
            ?: intent.data?.takeIf { it.scheme == "sms" || it.scheme == "smsto" }?.schemeSpecificPart?.substringBefore('?')
        if (!address.isNullOrBlank()) openRequests.value = address
    }

    companion object {
        const val EXTRA_ADDRESS = "address"
    }
}
