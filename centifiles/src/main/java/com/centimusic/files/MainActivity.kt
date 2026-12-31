package com.centimusic.files

import com.centimusic.files.ui.Tab
import com.centimusic.files.widget.StorageWidget
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SuiteApp
import com.centi.kit.look.Look
import com.centi.kit.look.LookStore
import com.centi.kit.look.ThemeMode
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.CentiTheme
import com.centimusic.files.ui.AppRoot
import com.centimusic.files.ui.AppViewModel

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onStop() {
        super.onStop()
        // Turning the phone isn't leaving; anything else locks the private folder.
        if (!isChangingConfigurations) vm.lockPrivate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Carry over the theme chosen before the look was shared between the Centi apps.
        when (vm.prefs.legacyTheme) {
            "LIGHT" -> ThemeMode.NOTHING_LIGHT
            "DARK" -> ThemeMode.NOTHING_DARK
            "SYSTEM" -> ThemeMode.SYSTEM
            else -> null
        }?.let { LookStore.get(this).seedIfUnset(Look(theme = it)) }
        if (savedInstanceState == null && intent.getBooleanExtra(StorageWidget.EXTRA_STORAGE, false)) vm.selectTab(Tab.STORAGE)
        setContent {
            CentiTheme(rememberSharedLook()) {
                CompositionLocalProvider(LocalSuiteApp provides SuiteApp.FILES) { AppRoot(vm, onExit = { finish() }) }
            }
        }
    }
}
