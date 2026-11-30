package com.centidial

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.centidial.ui.DialRequest
import com.centidial.ui.DialerApp
import com.centidial.ui.theme.DialTheme

class MainActivity : ComponentActivity() {
    private val request = mutableStateOf<DialRequest?>(null)
    private val resumes = mutableIntStateOf(0)
    private var requestSeq = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        setContent {
            DialTheme {
                DialerApp(request = request.value, resumeTick = resumes.intValue)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        // Reload recents and contacts whenever the app comes back (e.g. after a call).
        resumes.intValue++
    }

    /** DIAL / VIEW tel: links open the keypad with the number typed in. */
    private fun handle(intent: Intent?) {
        intent ?: return
        val number = intent.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart
        val wantsKeypad = intent.action == Intent.ACTION_DIAL || intent.getBooleanExtra(EXTRA_OPEN_KEYPAD, false) ||
            number != null
        if (wantsKeypad) request.value = DialRequest(number.orEmpty(), ++requestSeq)
    }

    companion object {
        const val EXTRA_OPEN_KEYPAD = "com.centidial.extra.OPEN_KEYPAD"
    }
}
