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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Android binds this while CentiDial is the default phone app and there is at least one call. It
 * feeds [CallManager], keeps the call notification current and opens the call screen.
 */
class DialInCallService : InCallService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val shownCalls = HashSet<Int>()
    private val connected = HashSet<Int>()
    private val talking = HashSet<Int>()
    private lateinit var feedback: CallFeedback

    /** The ringing call that has been announced. */
    private var ringingId: Int? = null
    private var popUp = false

    /** The call screen was asked for and hasn't had time to appear yet. */
    private var alertPending = false

    override fun onCreate() {
        super.onCreate()
        CallManager.attach(this)
        CallNotifications.ensureChannels(this)
        feedback = CallFeedback(this)
        scope.launch {
            CallManager.state.collect { state ->
                alertIncoming(state.primary)
                CallNotifications.update(this@DialInCallService, state, popUp && !CallActivity.visible.value)
                feedback.setRinging(state.primary?.phase == CallPhase.Ringing)
                if (state.ended != null && connected.remove(state.ended.id)) feedback.onEnded()
                val primary = state.primary ?: return@collect
                if (primary.phase == CallPhase.Active && connected.add(primary.id)) feedback.onConnected()
                // Outgoing calls open the call screen right away; incoming ones go through alertIncoming.
                if (primary.phase == CallPhase.Ringing) {
                    shownCalls += primary.id
                } else if (shownCalls.add(primary.id)) {
                    CallActivity.open(this@DialInCallService)
                }
                if (primary.phase == CallPhase.Dialing || primary.phase == CallPhase.Active) {
                    if (talking.add(primary.id)) MissedCalls.onTalkingTo(this@DialInCallService, primary.number)
                }
            }
        }
        scope.launch {
            CallActivity.visible.collectLatest { visible ->
                if (!visible) {
                    // Left while it rings: bring the pop-up back, unless the screen was switched off.
                    delay(LEFT_MS)
                    if (CallActivity.visible.value || !CallAlerts.isInUse(this@DialInCallService)) return@collectLatest
                    if (ringingId != null && !alertPending) popUp = true
                }
                refreshRinging()
            }
        }
    }

    /** A call has just started ringing: open the call screen, pop up, or both (see [CallAlerts.plan]). */
    private fun alertIncoming(call: CallInfo?) {
        if (call?.phase != CallPhase.Ringing) {
            ringingId = null
            return
        }
        if (call.id == ringingId) return
        ringingId = call.id
        val plan = CallAlerts.plan(this)
        popUp = plan.popUp
        alertPending = plan.openScreen
        if (!plan.openScreen) return
        CallActivity.open(this)
        // Some phones quietly refuse to open a screen from the background; never ring unseen.
        scope.launch {
            delay(OPEN_MS)
            if (ringingId != call.id) return@launch
            alertPending = false
            if (!CallActivity.visible.value) {
                popUp = true
                refreshRinging()
            }
        }
    }

    private fun refreshRinging() {
        val state = CallManager.state.value
        if (state.primary?.phase == CallPhase.Ringing) {
            CallNotifications.update(this, state, popUp && !CallActivity.visible.value)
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

    private companion object {
        const val OPEN_MS = 1500L
        const val LEFT_MS = 600L
    }
}

/** Decline / Hang up in the call notification, and swiping the missed call one away. */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DECLINE -> CallManager.decline()
            ACTION_HANG_UP -> CallManager.hangUp()
            ACTION_CLEAR_MISSED -> MissedCalls.clear(context)
        }
    }

    companion object {
        const val ACTION_DECLINE = "com.centidial.action.DECLINE"
        const val ACTION_HANG_UP = "com.centidial.action.HANG_UP"
        const val ACTION_CLEAR_MISSED = "com.centidial.action.CLEAR_MISSED"
    }
}
