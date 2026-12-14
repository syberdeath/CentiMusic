package com.centi.contacts

import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.contacts.data.SettingsStore
import com.centi.contacts.ui.ContactRequest
import com.centi.contacts.ui.ContactsApp
import com.centi.contacts.ui.components.LocalSettings
import com.centi.contacts.ui.theme.CentiTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val requests = MutableStateFlow<ContactRequest?>(null)
    private var seq = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        val store = SettingsStore.get(this)
        setContent {
            val settings by store.settings.collectAsStateWithLifecycle()
            val request by requests.collectAsStateWithLifecycle()
            CentiTheme(settings.theme) {
                CompositionLocalProvider(LocalSettings provides settings) {
                    ContactsApp(request)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Requests from CentiDial and other apps: open a contact, or show / save a number. */
    private fun handle(intent: Intent?) {
        intent ?: return
        val data = intent.data
        val request = when (intent.action) {
            Intent.ACTION_VIEW -> data?.let { ContactRequest.Open(it, ++seq) }
            ContactsContract.Intents.SHOW_OR_CREATE_CONTACT -> when (data?.scheme) {
                "tel" -> ContactRequest.ShowNumber(data.schemeSpecificPart.orEmpty(), ++seq)
                "mailto" -> ContactRequest.ShowEmail(data.schemeSpecificPart.orEmpty(), ++seq)
                else -> null
            }
            Intent.ACTION_INSERT_OR_EDIT -> ContactRequest.Save(
                number = intent.getStringExtra(ContactsContract.Intents.Insert.PHONE),
                email = intent.getStringExtra(ContactsContract.Intents.Insert.EMAIL),
                name = intent.getStringExtra(ContactsContract.Intents.Insert.NAME),
                seq = ++seq,
            )
            else -> null
        }
        if (request != null) requests.value = request
    }
}
