package com.centimusic.messages.data

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.PhoneNumberUtils
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.centimusic.messages.sms.SentReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * The phone's real SMS, read from Android's SMS provider and kept live with a content observer.
 *
 * CentiMessages runs alongside the default SMS app: Android lets it read and send texts, but only the
 * default app may change the provider, so "seen" and "pinned" are kept in this app's own preferences.
 */
class SmsRepository(private val context: Context) {
    private val resolver = context.contentResolver
    private val prefs = context.getSharedPreferences("centimessages", Context.MODE_PRIVATE)
    private val prefsVersion = MutableStateFlow(0)
    private val names = ConcurrentHashMap<String, String>()

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    val canReadContacts: Boolean get() = granted(Manifest.permission.READ_CONTACTS)

    @OptIn(FlowPreview::class)
    private fun smsChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(SMS_URI, true, observer)
        trySend(Unit)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate().debounce(120)

    /** Inbox rows, pinned first then newest first. */
    fun threads(): Flow<List<Thread>> =
        combine(smsChanges(), prefsVersion) { _, _ -> loadThreads() }.flowOn(Dispatchers.IO)

    /** Every message in a thread, oldest first. */
    fun messages(threadId: Long): Flow<List<Sms>> =
        smsChanges().map { loadMessages(threadId) }.flowOn(Dispatchers.IO)

    private fun loadThreads(): List<Thread> {
        val pins = pinned()
        val latest = LinkedHashMap<Long, Sms>()
        val unread = HashMap<Long, Int>()
        query(null, null, "${Telephony.Sms.DATE} DESC") { sms ->
            if (sms.threadId !in latest) latest[sms.threadId] = sms
            if (sms.sender == Sender.THEM && !sms.read && sms.date > seen(sms.threadId)) {
                unread[sms.threadId] = (unread[sms.threadId] ?: 0) + 1
            }
        }
        return latest.values.map { last ->
            Thread(
                id = last.threadId,
                address = last.address,
                name = displayName(last.address),
                last = last,
                unread = unread[last.threadId] ?: 0,
                pinned = last.threadId in pins,
                category = SmsClassifier.category(last.address, last.body),
            )
        }.sortedWith(compareByDescending<Thread> { it.pinned }.thenByDescending { it.last.date })
    }

    private fun loadMessages(threadId: Long): List<Sms> = buildList {
        query("${Telephony.Sms.THREAD_ID} = ?", arrayOf(threadId.toString()), "${Telephony.Sms.DATE} ASC") { add(it) }
    }

    private inline fun query(selection: String?, args: Array<String>?, order: String, each: (Sms) -> Unit) {
        val projection = arrayOf(
            Telephony.Sms._ID, Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
            Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ,
        )
        val cursor = try {
            resolver.query(SMS_URI, projection, selection, args, order)
        } catch (_: SecurityException) {
            null
        } ?: return
        cursor.use { c ->
            while (c.moveToNext()) {
                val type = c.getInt(5)
                if (type == Telephony.Sms.MESSAGE_TYPE_DRAFT) continue
                val mine = type != Telephony.Sms.MESSAGE_TYPE_INBOX
                each(
                    Sms(
                        id = c.getLong(0),
                        threadId = c.getLong(1),
                        address = c.getString(2).orEmpty(),
                        body = c.getString(3).orEmpty(),
                        date = c.getLong(4),
                        sender = if (mine) Sender.ME else Sender.THEM,
                        status = when (type) {
                            Telephony.Sms.MESSAGE_TYPE_INBOX -> Status.RECEIVED
                            Telephony.Sms.MESSAGE_TYPE_FAILED -> Status.FAILED
                            Telephony.Sms.MESSAGE_TYPE_OUTBOX, Telephony.Sms.MESSAGE_TYPE_QUEUED -> Status.SENDING
                            else -> Status.SENT
                        },
                        read = c.getInt(6) != 0,
                    ),
                )
            }
        }
    }

    /** Contact name for a number, else the tidied sender ("HDFCBK"), else the number itself. */
    fun displayName(address: String): String {
        if (address.isBlank()) return "Unknown"
        names[address]?.let { return it }
        val name = contactName(address) ?: SmsClassifier.prettySender(address)
        names[address] = name
        return name
    }

    private fun contactName(address: String): String? {
        if (SmsClassifier.isBusiness(address) || !canReadContacts) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
        return try {
            resolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Forget cached names, e.g. after the contacts permission is granted. */
    fun refreshNames() {
        names.clear()
        prefsVersion.update { it + 1 }
    }

    suspend fun contacts(): List<PhoneContact> = withContext(Dispatchers.IO) {
        if (!canReadContacts) return@withContext emptyList()
        val out = LinkedHashMap<String, PhoneContact>()
        try {
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(0) ?: continue
                    val number = c.getString(1) ?: continue
                    val key = name + "|" + number.filter { it.isDigit() || it == '+' }
                    out.putIfAbsent(key, PhoneContact(name, number))
                }
            }
        } catch (_: Exception) {
        }
        out.values.toList()
    }

    /** Sends [text] to [address] with the default SIM. Android records it in the SMS provider itself. */
    fun send(address: String, text: String): Boolean {
        val body = text.trim()
        if (body.isEmpty() || address.isBlank()) return false
        return try {
            val sms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val parts = sms.divideMessage(body)
            val sent = PendingIntent.getBroadcast(
                context, 0, Intent(context, SentReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            if (parts.size > 1) {
                sms.sendMultipartTextMessage(address, null, parts, ArrayList(parts.map { sent }), null)
            } else {
                sms.sendTextMessage(address, null, body, sent, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sameAddress(a: String, b: String): Boolean =
        if (SmsClassifier.isBusiness(a) || SmsClassifier.isBusiness(b)) a.equals(b, ignoreCase = true)
        else PhoneNumberUtils.compare(a, b)

    // Local state: which threads are pinned and when each was last looked at.

    private fun pinned(): Set<Long> = prefs.getStringSet(KEY_PINS, emptySet())!!.mapNotNull { it.toLongOrNull() }.toSet()

    fun togglePin(threadId: Long) {
        val pins = pinned().toMutableSet()
        if (!pins.add(threadId)) pins.remove(threadId)
        prefs.edit().putStringSet(KEY_PINS, pins.map { it.toString() }.toSet()).apply()
        prefsVersion.update { it + 1 }
    }

    private fun seen(threadId: Long): Long = prefs.getLong("seen_$threadId", 0L)

    fun markSeen(threadId: Long) {
        prefs.edit().putLong("seen_$threadId", System.currentTimeMillis()).apply()
        prefsVersion.update { it + 1 }
    }

    fun markAllSeen(threadIds: Collection<Long>) {
        if (threadIds.isEmpty()) return
        val now = System.currentTimeMillis()
        val edit = prefs.edit()
        threadIds.forEach { edit.putLong("seen_$it", now) }
        edit.apply()
        prefsVersion.update { it + 1 }
    }

    companion object {
        val SMS_URI: Uri = Telephony.Sms.CONTENT_URI
        private const val KEY_PINS = "pins"
    }
}
