package com.centimusic.messages.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.centimusic.messages.data.AppSettings
import com.centimusic.messages.data.ContactInfo
import com.centimusic.messages.data.Outbox
import com.centimusic.messages.data.PhoneContact
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.Sms
import com.centimusic.messages.data.SmsBox
import com.centimusic.messages.data.SmsRepository
import com.centimusic.messages.data.Thread
import com.centimusic.messages.data.Waiting
import com.centimusic.messages.sms.Notifier
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class MessagesViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = SmsRepository(app)

    private fun granted(p: String) = ContextCompat.checkSelfPermission(app, p) == PackageManager.PERMISSION_GRANTED

    /** Reading and receiving texts is the minimum; sending, contacts and notifications are extras. */
    private fun smsGranted() = granted(Manifest.permission.READ_SMS) && granted(Manifest.permission.RECEIVE_SMS)

    private val _hasSms = MutableStateFlow(smsGranted())
    val hasSms: StateFlow<Boolean> = _hasSms.asStateFlow()

    private val _smsApp = MutableStateFlow(SmsBox.isSmsApp(app))

    /** True while CentiMessage is the phone's chosen SMS app. */
    val smsApp: StateFlow<Boolean> = _smsApp.asStateFlow()

    val canSend: Boolean get() = granted(Manifest.permission.SEND_SMS)

    fun refreshPermissions() {
        val now = smsGranted()
        if (now != _hasSms.value) _hasSms.value = now
        _smsApp.value = SmsBox.isSmsApp(app)
        repo.refreshNames()
    }

    /** null while the first load is running. */
    val threads: StateFlow<List<Thread>?> = _hasSms
        .flatMapLatest { ok -> if (ok) repo.threads() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun threadFor(address: String, list: List<Thread>?): Thread? =
        list?.firstOrNull { repo.sameAddress(it.address, address) }

    /** Messages with [address]; follows the thread once Android creates it for a new conversation. */
    fun messagesFor(address: String): Flow<List<Sms>> = threads
        .map { threadFor(address, it)?.id }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.messages(id) }

    fun displayName(address: String) = repo.displayName(address)

    fun contactInfo(address: String): ContactInfo = repo.contactInfo(address)

    /** Sends at once, or after the few seconds in which it can be undone. */
    fun send(address: String, text: String): Boolean =
        if (settings.value.undoSend && canSend) Outbox.hold(app, address, text) else repo.send(address, text)

    /** Texts still to go out. */
    val waiting: StateFlow<List<Waiting>> = Outbox.state(app)
    fun waitingFor(address: String, all: List<Waiting>): List<Waiting> = all.filter { repo.sameAddress(it.address, address) }
    fun schedule(address: String, text: String, at: Long): Boolean = canSend && Outbox.schedule(app, address, text, at)
    fun takeBack(id: Int): Waiting? = Outbox.take(app, id)
    fun sendNow(id: Int) = Outbox.deliver(app, id)

    fun togglePin(threadId: Long) = repo.togglePin(threadId)

    fun markSeen(thread: Thread) {
        repo.markSeen(thread.id)
        Notifier.cancelFor(app, thread.address)
    }

    fun markAllRead() {
        repo.markAllSeen(threads.value.orEmpty().filter { it.unread > 0 }.map { it.id })
        Notifier.cancelAll(app)
    }

    private val appSettings = AppSettings.get(app)
    val settings: StateFlow<Settings> = appSettings.state
    fun updateSettings(change: (Settings) -> Settings) = appSettings.update(change)

    suspend fun contacts(): List<PhoneContact> = repo.contacts()

    val starred: StateFlow<Set<Long>> = repo.starred
    fun toggleStar(smsId: Long) = repo.toggleStar(smsId)

    fun setMuted(address: String, muted: Boolean) {
        repo.setMuted(address, muted)
        if (muted) Notifier.cancelFor(app, address)
    }

    fun setBlocked(address: String, blocked: Boolean) {
        repo.setBlocked(address, blocked)
        if (blocked) Notifier.cancelFor(app, address)
    }
}
