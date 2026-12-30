package com.centidial.call

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centidial.data.DialSettings
import com.centidial.ui.call.CallScreen
import com.centidial.ui.components.LocalPrefs
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.CentiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** The full-screen call UI: over the lock screen, turning the screen off near your ear. */
class CallActivity : ComponentActivity() {
    private var proximity: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        handle(intent)
        setContent {
            val prefs by DialSettings.state(this).collectAsStateWithLifecycle()
            CentiTheme(rememberSharedLook()) {
                CompositionLocalProvider(LocalPrefs provides prefs) {
                    // A new call may have come in while the last one was closing.
                    CallScreen(onFinished = { if (CallManager.state.value.primary == null) finishAndRemoveTask() })
                }
            }
        }
        val power = getSystemService(PowerManager::class.java)
        if (power != null && power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            proximity = power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "centidial:proximity")
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(CallManager.state, CallManager.audio, DialSettings.state(this@CallActivity)) { s, a, prefs ->
                    val phase = s.primary?.phase
                    val nearEar = phase == CallPhase.Active || phase == CallPhase.Dialing ||
                        phase == CallPhase.Connecting || phase == CallPhase.Holding
                    nearEar && !a.speakerOn && !a.bluetoothOn && prefs.proximity
                }.collect { setProximity(it) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onStart() {
        super.onStart()
        _visible.value = true
    }

    override fun onStop() {
        _visible.value = false
        setProximity(false)
        super.onStop()
    }

    private fun handle(intent: Intent?) {
        if (intent?.action == ACTION_ANSWER) CallManager.answer()
    }

    private fun setProximity(on: Boolean) {
        val lock = proximity ?: return
        if (on && !lock.isHeld) lock.acquire(4 * 60 * 60 * 1000L)
        if (!on && lock.isHeld) lock.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
    }

    @Suppress("DEPRECATION")
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.centidial.action.ANSWER"

        private val _visible = MutableStateFlow(false)

        /** Whether the call screen is on show; the pop-up steps aside while it is. */
        val visible: StateFlow<Boolean> = _visible.asStateFlow()

        fun intent(context: Context): Intent =
            Intent(context, CallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        fun open(context: Context) {
            runCatching { context.startActivity(intent(context)) }
        }
    }
}
