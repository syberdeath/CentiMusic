package com.centidial.call

import android.content.Context
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import com.centidial.data.CallerInfo
import com.centidial.data.ContactsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CallPhase { Connecting, Dialing, Ringing, Active, Holding, SelectAccount, Ended }

data class CallInfo(
    val id: Int,
    val number: String,
    val name: String?,
    val photoUri: String?,
    val phase: CallPhase,
    /** Wall-clock millis when the call connected, or 0. */
    val connectedAt: Long,
    val canHold: Boolean,
    val canMerge: Boolean,
    val isConference: Boolean,
    val endedReason: String?,
) {
    val title: String get() = name ?: number.ifBlank { "Unknown" }
}

data class CallsState(
    /** The call the screen is about: a ringing call first, then the active one. */
    val primary: CallInfo? = null,
    /** A second call, usually on hold. */
    val secondary: CallInfo? = null,
    /** The last call that ended, shown briefly as "Call ended". */
    val ended: CallInfo? = null,
)

data class AudioInfo(
    val muted: Boolean = false,
    val route: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedRoutes: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
) {
    val speakerOn get() = route == CallAudioState.ROUTE_SPEAKER
    val bluetoothOn get() = route == CallAudioState.ROUTE_BLUETOOTH
    val hasBluetooth get() = supportedRoutes and CallAudioState.ROUTE_BLUETOOTH != 0
}

/**
 * The live calls Telecom hands to [DialInCallService], as observable state, plus every command the
 * call screen and notifications send back. Single process-wide instance, main thread only.
 */
object CallManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val calls = mutableListOf<Call>()
    private val ids = HashMap<Call, Int>()
    private var nextId = 1
    private val callers = HashMap<String, CallerInfo>()
    private var ended: CallInfo? = null
    private var service: DialInCallService? = null
    private var contacts: ContactsRepository? = null

    private val _state = MutableStateFlow(CallsState())
    val state: StateFlow<CallsState> = _state.asStateFlow()

    private val _audio = MutableStateFlow(AudioInfo())
    val audio: StateFlow<AudioInfo> = _audio.asStateFlow()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = publish()
        override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
        override fun onChildrenChanged(call: Call, children: MutableList<Call>) = publish()
        override fun onParentChanged(call: Call, parent: Call?) = publish()
        override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) = publish()
    }

    internal fun attach(service: DialInCallService) {
        this.service = service
        contacts = ContactsRepository(service.applicationContext)
    }

    internal fun detach(service: DialInCallService) {
        if (this.service === service) this.service = null
    }

    internal fun onCallAdded(call: Call) {
        if (call in calls) return
        calls += call
        ids[call] = nextId++
        ended = null
        call.registerCallback(callback)
        resolveCaller(call)
        publish()
    }

    internal fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        info(call)?.let { ended = it.copy(phase = CallPhase.Ended) }
        calls -= call
        ids -= call
        publish()
        // Let "Call ended" show for a moment, then clear it.
        val endedNow = ended
        scope.launch {
            delay(2500)
            if (ended === endedNow && calls.isEmpty()) {
                ended = null
                publish()
            }
        }
    }

    internal fun onAudioState(state: CallAudioState?) {
        state ?: return
        _audio.value = AudioInfo(state.isMuted, state.route, state.supportedRouteMask)
    }

    private fun resolveCaller(call: Call) {
        val number = call.number()
        if (number.isBlank() || callers.containsKey(number)) return
        val repo = contacts ?: return
        scope.launch {
            val info = withContext(Dispatchers.IO) { repo.lookup(number) }
            callers[number] = info
            publish()
        }
    }

    // ---- State ----

    @Suppress("DEPRECATION")
    private fun Call.stateCompat(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) details.state else state

    private fun Call.number(): String = details?.handle?.schemeSpecificPart.orEmpty()

    private fun phaseOf(state: Int): CallPhase = when (state) {
        Call.STATE_DIALING -> CallPhase.Dialing
        Call.STATE_RINGING -> CallPhase.Ringing
        Call.STATE_ACTIVE -> CallPhase.Active
        Call.STATE_HOLDING -> CallPhase.Holding
        Call.STATE_SELECT_PHONE_ACCOUNT -> CallPhase.SelectAccount
        Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> CallPhase.Ended
        else -> CallPhase.Connecting
    }

    private fun info(call: Call): CallInfo? {
        val details = call.details ?: return null
        val number = call.number()
        val restricted = details.handlePresentation == TelecomManager.PRESENTATION_RESTRICTED
        val caller = callers[number]
        val name = when {
            restricted -> "Private number"
            caller?.name != null -> caller.name
            !details.callerDisplayName.isNullOrBlank() -> details.callerDisplayName
            else -> null
        }
        val isConference = details.hasProperty(Call.Details.PROPERTY_CONFERENCE)
        val disconnect = details.disconnectCause?.label?.toString()?.takeIf { it.isNotBlank() }
        return CallInfo(
            id = ids[call] ?: 0,
            number = if (restricted) "" else number,
            name = if (isConference) "Conference" else name,
            photoUri = caller?.photoUri,
            phase = phaseOf(call.stateCompat()),
            connectedAt = details.connectTimeMillis,
            canHold = details.can(Call.Details.CAPABILITY_HOLD) || details.can(Call.Details.CAPABILITY_SUPPORT_HOLD),
            canMerge = details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) || call.conferenceableCalls.isNotEmpty(),
            isConference = isConference,
            endedReason = disconnect,
        )
    }

    /** Calls the screen shows: conference members are folded into their conference. */
    private fun topLevel(): List<Call> = calls.filter { it.parent == null }

    private fun primaryCall(): Call? {
        val top = topLevel()
        return top.firstOrNull { it.stateCompat() == Call.STATE_RINGING }
            ?: top.firstOrNull { it.stateCompat() == Call.STATE_SELECT_PHONE_ACCOUNT }
            ?: top.firstOrNull { it.stateCompat() in ACTIVE_LIKE }
            ?: top.firstOrNull { it.stateCompat() == Call.STATE_HOLDING }
            ?: top.firstOrNull()
    }

    private fun secondaryCall(): Call? {
        val primary = primaryCall()
        return topLevel().firstOrNull { it !== primary }
    }

    private val ACTIVE_LIKE = setOf(Call.STATE_ACTIVE, Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_NEW)

    private fun publish() {
        val primary = primaryCall()?.let(::info)
        _state.value = CallsState(
            primary = primary,
            secondary = secondaryCall()?.let(::info),
            ended = if (primary == null) ended else null,
        )
    }

    // ---- Commands ----

    private fun ringing(): Call? = calls.firstOrNull { it.stateCompat() == Call.STATE_RINGING }

    fun answer() {
        ringing()?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun decline() {
        ringing()?.reject(false, null)
    }

    /** Declines and has the phone text [text] to the caller. */
    fun declineWith(text: String) {
        ringing()?.reject(true, text)
    }

    /** Ends the call on screen: declines it if it's ringing. */
    fun hangUp() {
        val call = primaryCall() ?: return
        if (call.stateCompat() == Call.STATE_RINGING) call.reject(false, null) else call.disconnect()
    }

    fun toggleHold() {
        val call = primaryCall() ?: return
        when (call.stateCompat()) {
            Call.STATE_HOLDING -> call.unhold()
            Call.STATE_ACTIVE -> call.hold()
        }
    }

    /** Resumes the held call; Telecom holds the other one. */
    fun swap() {
        val held = topLevel().firstOrNull { it.stateCompat() == Call.STATE_HOLDING } ?: return
        held.unhold()
    }

    fun merge() {
        val primary = primaryCall() ?: return
        val other = primary.conferenceableCalls.firstOrNull()
        if (other != null) primary.conference(other) else primary.mergeConference()
    }

    fun setMuted(muted: Boolean) {
        service?.setMuted(muted)
    }

    /** Earpiece → speaker → Bluetooth (when connected) → back. */
    fun cycleAudioRoute() {
        val audio = _audio.value
        val next = when {
            audio.speakerOn && audio.hasBluetooth -> CallAudioState.ROUTE_BLUETOOTH
            audio.speakerOn || audio.bluetoothOn -> CallAudioState.ROUTE_WIRED_OR_EARPIECE
            else -> CallAudioState.ROUTE_SPEAKER
        }
        service?.setAudioRoute(next)
    }

    fun playDtmf(digit: Char) {
        val call = primaryCall() ?: return
        if (call.stateCompat() != Call.STATE_ACTIVE) return
        call.playDtmfTone(digit)
        scope.launch {
            delay(160)
            call.stopDtmfTone()
        }
    }

    fun selectAccount(handle: PhoneAccountHandle) {
        calls.firstOrNull { it.stateCompat() == Call.STATE_SELECT_PHONE_ACCOUNT }?.phoneAccountSelected(handle, false)
    }

    fun context(): Context? = service
}
