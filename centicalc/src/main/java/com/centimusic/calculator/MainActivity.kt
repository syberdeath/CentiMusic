package com.centimusic.calculator

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SuiteApp
import com.centi.kit.look.Look
import com.centi.kit.look.LookStore
import com.centi.kit.look.ThemeMode
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.CentiTheme
import com.centimusic.calculator.ui.CalcApp
import com.centimusic.calculator.ui.CalcViewModel

class MainActivity : ComponentActivity() {
    private val vm: CalcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // CentiCalc has always followed the phone's light or dark mode; keep that until a theme is picked.
        LookStore.get(this).seedIfUnset(Look(theme = ThemeMode.SYSTEM))
        setContent {
            val options by vm.options.collectAsStateWithLifecycle()
            LaunchedEffect(options.keepAwake) {
                if (options.keepAwake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            CentiTheme(rememberSharedLook()) {
                CompositionLocalProvider(LocalSuiteApp provides SuiteApp.CALC) { CalcApp(vm) }
            }
        }
    }
}
