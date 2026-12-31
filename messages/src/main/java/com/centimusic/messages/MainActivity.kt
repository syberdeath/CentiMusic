package com.centimusic.messages

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.messages.data.AppSettings
import com.centimusic.messages.data.Outbox
import com.centimusic.messages.sms.Notifier
import com.centimusic.messages.ui.MessagesApp
import com.centimusic.messages.ui.theme.LocalBubbleStyle
import com.centi.kit.look.Accent
import com.centi.kit.look.Look
import com.centi.kit.look.LookStore
import com.centi.kit.look.ThemeMode
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.CentiTheme
import kotlinx.coroutines.flow.MutableStateFlow

/** A chat to open, with words to put in its text box. */
data class OpenRequest(val address: String, val draft: String? = null)

class MainActivity : ComponentActivity() {
    /** Sender to open, from a tapped notification or a "sms:" link. */
    private val openRequests = MutableStateFlow<OpenRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Notifier.createChannels(this)
        if (savedInstanceState == null) handle(intent)
        Outbox.resume(this)
        val settings = AppSettings.get(this)
        // Carry over the theme chosen before the look was shared with CentiDial and CentiContact.
        settings.legacyLook?.let { (theme, accent, pureBlack) ->
            LookStore.get(this).seedIfUnset(
                Look(
                    theme = ThemeMode.entries.firstOrNull { it.name == theme } ?: Look().theme,
                    accent = Accent.entries.firstOrNull { it.name == accent } ?: Look().accent,
                    pureBlack = pureBlack,
                ),
            )
        }
        setContent {
            val s by settings.state.collectAsStateWithLifecycle()
            CentiTheme(rememberSharedLook(), textScale = s.textSize.scale) {
                CompositionLocalProvider(LocalBubbleStyle provides s.bubbles, com.centi.kit.components.LocalSuiteApp provides com.centi.kit.components.SuiteApp.MESSAGE) {
                    MessagesApp(openRequests)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        visible = true
    }

    override fun onStop() {
        visible = false
        if (!isChangingConfigurations) Outbox.flushHeld(this)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        intent ?: return
        val address = intent.getStringExtra(EXTRA_ADDRESS)
            ?: intent.data?.takeIf { it.scheme in setOf("sms", "smsto", "mms", "mmsto") }?.schemeSpecificPart?.substringBefore('?')
        if (!address.isNullOrBlank()) openRequests.value = OpenRequest(address, draftOf(intent))
    }

    companion object {
        const val EXTRA_ADDRESS = "address"

        /** The app is on screen. */
        var visible = false
            private set

        /** Words another app wants in the text box, such as a birthday wish from CentiContact. */
        fun draftOf(intent: Intent): String? = (
            intent.getStringExtra("sms_body") ?: intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.data?.encodedSchemeSpecificPart?.substringAfter('?', "")?.split('&')
                    ?.firstOrNull { it.startsWith("body=") }?.removePrefix("body=")?.let(Uri::decode)
            )?.takeIf { it.isNotBlank() }
    }
}
