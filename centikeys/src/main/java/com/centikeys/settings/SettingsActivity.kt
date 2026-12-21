package com.centikeys.settings

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.centikeys.ui.LocalMessenger
import com.centikeys.ui.dotGrid
import com.centikeys.ui.theme.CentiKeysTheme
import com.centikeys.ui.theme.NmTheme
import kotlinx.coroutines.launch
import com.centikeys.keyboard.SuiteKeys
import androidx.lifecycle.lifecycleScope

/** The CentiKeys app: setup, themes and options for the keyboard. Also opened from the keyboard's logo. */
class SettingsActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { SuiteKeys.refresh(this@SettingsActivity) }
    }

    /** Asked when voice typing is first used from the keyboard. */
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        Toast.makeText(
            this,
            if (granted) "Microphone allowed. Tap the mic on the keyboard to talk." else "Voice typing needs the microphone",
            Toast.LENGTH_LONG,
        ).show()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        askMicIfRequested(intent)
    }

    private fun askMicIfRequested(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_ASK_MIC, false) != true) return
        intent.removeExtra(EXTRA_ASK_MIC)
        micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    companion object {
        const val EXTRA_ASK_MIC = "com.centikeys.ASK_MIC"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) askMicIfRequested(intent)
        // The CentiMusic keyboard theme follows the look shared by the Centi apps.
        lifecycleScope.launch {
            com.centi.kit.look.LookStore.get(this@SettingsActivity).look.collect { look ->
                with(SuiteKeys) { follow(look, this@SettingsActivity.isNight()) }
            }
        }
        setContent {
            CentiKeysTheme {
                val colors = NmTheme.colors
                val snackbar = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val messenger: (String) -> Unit = remember {
                    { text ->
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar(text)
                        }
                    }
                }
                CompositionLocalProvider(LocalMessenger provides messenger) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .dotGrid(colors.textPrimary, alpha = if (colors.isDark) 0.07f else 0.09f),
                    ) {
                        KeyboardSettingsScreen()
                        SnackbarHost(
                            snackbar,
                            Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 80.dp),
                        ) { data ->
                            Snackbar(containerColor = colors.inverse, contentColor = colors.onInverse) {
                                Text(data.visuals.message, style = NmTheme.type.body)
                            }
                        }
                    }
                }
            }
        }
    }
}
