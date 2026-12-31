package com.centi.contacts

import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SuiteApp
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
import com.centi.contacts.ui.Page
import com.centi.contacts.ui.components.LocalSettings
import com.centi.kit.look.Look
import com.centi.kit.look.LookStore
import com.centi.kit.look.ThemeMode
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.CentiTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val requests = MutableStateFlow<ContactRequest?>(null)
    private var seq = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        val store = SettingsStore.get(this)
        BirthdayReminders.schedule(this)
        // Carry over the theme chosen before the look was shared between the apps.
        store.legacyTheme?.let { old ->
            ThemeMode.entries.firstOrNull { it.name == old }?.let { LookStore.get(this).seedIfUnset(Look(theme = it)) }
        }
        setContent {
            val settings by store.settings.collectAsStateWithLifecycle()
            val request by requests.collectAsStateWithLifecycle()
            CentiTheme(rememberSharedLook()) {
                CompositionLocalProvider(LocalSettings provides settings, LocalSuiteApp provides SuiteApp.CONTACT) {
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
            Intent.ACTION_INSERT, Intent.ACTION_EDIT -> ContactRequest.Edit(
                uri = data.takeIf { intent.action == Intent.ACTION_EDIT },
                fill = Page.Edit(
                    number = intent.getStringExtra(ContactsContract.Intents.Insert.PHONE),
                    email = intent.getStringExtra(ContactsContract.Intents.Insert.EMAIL),
                    name = intent.getStringExtra(ContactsContract.Intents.Insert.NAME),
                    company = intent.getStringExtra(ContactsContract.Intents.Insert.COMPANY),
                    title = intent.getStringExtra(ContactsContract.Intents.Insert.JOB_TITLE),
                    note = intent.getStringExtra(ContactsContract.Intents.Insert.NOTES),
                    address = intent.getStringExtra(ContactsContract.Intents.Insert.POSTAL),
                ),
                seq = ++seq,
            )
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
