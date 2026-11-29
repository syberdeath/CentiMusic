package com.centikeys.settings

import android.os.Bundle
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

/** The CentiKeys app: setup, themes and options for the keyboard. Also opened from the keyboard's logo. */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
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
