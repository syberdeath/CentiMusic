package com.centi.contacts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.contacts.data.SettingsStore
import com.centi.contacts.ui.CentiRoot
import com.centi.contacts.ui.theme.CentiTheme
import com.centi.contacts.ui.theme.LocalHapticsEnabled

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val store = SettingsStore.get(this)
        setContent {
            val settings by store.settings.collectAsStateWithLifecycle()
            CentiTheme(settings.theme) {
                CompositionLocalProvider(LocalHapticsEnabled provides settings.haptics) { CentiRoot() }
            }
        }
    }
}
