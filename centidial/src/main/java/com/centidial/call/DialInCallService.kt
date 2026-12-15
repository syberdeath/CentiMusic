package com.centidial.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android binds this while CentiDial is the default phone app and there is at least one call. It
 * feeds [CallManager], keeps the call notification current and opens the call screen.
 */
class DialInCallService : InCallService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val shownCalls = HashSet<Int>()
    private val connected = HashSet<Int>()
    private lateinit var feedback: CallFeedback

    override fun onCreate() {
        super.onCreate()
        CallManager.attach(this)
        CallNotifications.ensureChannels(this)
        feedback = CallFeedback(this)
        scope.launch {
            CallManager.state.collect { state ->
                CallNotifications.update(this@DialInCallService, state)
                feedback.setRinging(state.primary?.phase == CallPhase.Ringing)
                if (state.ended != null && connected.remove(state.ended.id)) feedback.onEnded()
                val primary = state.primary ?: return@collect
                if (primary.phase == CallPhase.Active && connected.add(primary.id)) feedback.onConnected()
                // Outgoing calls open the call screen right away. Incoming ones ring through the
                // notification, which goes full screen when the phone is locked.
                if (primary.id !in shownCalls && primary.phase != CallPhase.Ringing) {
                    shownCalls += primary.id
                    CallActivity.open(this@DialInCallService)
                }
                if (primary.phase == CallPhase.Ringing) shownCalls += primary.id
            }
        }
    }

    override fun onDestroy() {
        feedback.setRinging(false)
        scope.cancel()
        CallNotifications.cancel(this)
        CallManager.detach(this)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.onCallRemoved(call)
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioState(audioState)
    }
}

/** Decline / Hang up buttons in the call notification. */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DECLINE -> CallManager.decline()
            ACTION_HANG_UP -> CallManager.hangUp()
        }
    }

    companion object {
        const val ACTION_DECLINE = "com.centidial.action.DECLINE"
        const val ACTION_HANG_UP = "com.centidial.action.HANG_UP"
    }
}
