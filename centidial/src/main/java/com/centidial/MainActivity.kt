package com.centidial

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.CallLog
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centidial.data.DialSettings
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.home.DialRequest
import com.centidial.ui.home.DialerApp
import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SuiteApp
import com.centi.kit.components.SuiteLinks
import com.centi.kit.components.SuiteTab
import com.centi.kit.look.Look
import com.centi.kit.look.LookStore
import com.centi.kit.look.ThemeMode
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.CentiTheme

class MainActivity : ComponentActivity() {
    private val request = mutableStateOf<DialRequest?>(null)
    private val resumes = mutableIntStateOf(0)
    private var requestSeq = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        // Carry over the theme chosen before the look was shared between the Centi apps.
        DialSettings.legacyTheme(this)?.let { old ->
            ThemeMode.entries.firstOrNull { it.name == old }?.let { LookStore.get(this).seedIfUnset(Look(theme = it)) }
        }
        setContent {
            val prefs by DialSettings.state(this).collectAsStateWithLifecycle()
            CentiTheme(rememberSharedLook()) {
                CompositionLocalProvider(LocalPrefs provides prefs, LocalSuiteApp provides SuiteApp.DIAL) {
                    DialerApp(request = request.value, resumeTick = resumes.intValue)
                }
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
        if (wantsRecents(intent)) {
            request.value = DialRequest("", ++requestSeq, recents = true)
            return
        }
        // Opened from CentiContact or CentiMessage's bottom bar.
        when (SuiteLinks.tabFrom(intent)) {
            SuiteTab.RECENTS -> { request.value = DialRequest("", ++requestSeq, recents = true); return }
            SuiteTab.DIALER -> { request.value = DialRequest("", ++requestSeq, keepTyped = true); return }
            else -> Unit
        }
        val number = intent.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart
        val wantsKeypad = intent.action == Intent.ACTION_DIAL || intent.getBooleanExtra(EXTRA_OPEN_KEYPAD, false) ||
            number != null
        if (wantsKeypad) request.value = DialRequest(number.orEmpty(), ++requestSeq)
    }

    companion object {
        const val EXTRA_OPEN_KEYPAD = "com.centidial.extra.OPEN_KEYPAD"
        private const val EXTRA_OPEN_RECENTS = "com.centidial.extra.OPEN_RECENTS"

        /** What a tap on the missed call notification opens. */
        fun recentsIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_RECENTS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        /** Our own missed call notification, or Android asking for the call history. */
        fun wantsRecents(intent: Intent): Boolean =
            intent.getBooleanExtra(EXTRA_OPEN_RECENTS, false) ||
                (intent.action == Intent.ACTION_VIEW &&
                    (intent.type == CallLog.Calls.CONTENT_TYPE || intent.data?.authority == CallLog.AUTHORITY))
    }
}
