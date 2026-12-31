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
import kotlin.concurrent.thread

/**
 * The phone's real SMS, read from Android's SMS provider and kept live with a content observer.
 *
 * CentiMessage can run beside the phone's SMS app, and then only that app may change the provider, so
 * "seen" and "pinned" are kept in this app's own preferences. As the SMS app itself it writes through [SmsBox].
 */
class SmsRepository(private val context: Context) {
    private val resolver = context.contentResolver
    private val prefs = context.getSharedPreferences("centimessages", Context.MODE_PRIVATE)
    private val prefsVersion = MutableStateFlow(0)
    private val contactsCache = ConcurrentHashMap<String, ContactInfo>()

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
            val info = contactInfo(last.address)
            Thread(
                id = last.threadId,
                address = last.address,
                name = info.name ?: displayName(last.address),
                photoUri = info.photoUri,
                last = last,
                unread = unread[last.threadId] ?: 0,
                pinned = last.threadId in pins,
                muted = isMuted(last.address),
                blocked = isBlocked(last.address),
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
        return contactInfo(address).name ?: SmsClassifier.prettySender(address)
    }

    /** Name, photo and contact link for [address], looked up once and cached. */
    fun contactInfo(address: String): ContactInfo {
        contactsCache[address]?.let { return it }
        val info = lookup(address)
        contactsCache[address] = info
        return info
    }

    private fun lookup(address: String): ContactInfo {
        if (address.isBlank() || SmsClassifier.isBusiness(address) || !canReadContacts) return ContactInfo()
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
        val projection = arrayOf(
            ContactsContract.PhoneLookup.DISPLAY_NAME,
            ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
            ContactsContract.PhoneLookup._ID,
            ContactsContract.PhoneLookup.LOOKUP_KEY,
        )
        return try {
            resolver.query(uri, projection, null, null, null)?.use { c ->
                if (!c.moveToFirst()) return@use ContactInfo()
                val lookupKey = c.getString(3)
                ContactInfo(
                    name = c.getString(0),
                    photoUri = c.getString(1),
                    lookupUri = lookupKey?.let { ContactsContract.Contacts.getLookupUri(c.getLong(2), it)?.toString() },
                )
            } ?: ContactInfo()
        } catch (_: Exception) {
            ContactInfo()
        }
    }

    /** Forget cached contacts, e.g. after the contacts permission is granted. */
    fun refreshNames() {
        contactsCache.clear()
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

    /** Sends [text] to [address] with the default SIM. Android records it, unless this is the phone's SMS app. */
    fun send(address: String, text: String): Boolean {
        val body = text.trim()
        if (body.isEmpty() || address.isBlank()) return false
        val row = if (SmsBox.isSmsApp(context)) SmsBox.startOutgoing(context, address, body) else null
        return try {
            val sms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val parts = sms.divideMessage(body)
            val sent = PendingIntent.getBroadcast(
                context, address.hashCode(), Intent(context, SentReceiver::class.java).setData(row).putExtra(SentReceiver.EXTRA_TO, address),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            if (parts.size > 1) {
                sms.sendMultipartTextMessage(address, null, parts, ArrayList(parts.map { sent }), null)
            } else {
                sms.sendTextMessage(address, null, body, sent, null)
            }
            true
        } catch (_: Exception) {
            // The words are still in the text box, so don't leave a second copy behind.
            row?.let { SmsBox.discard(context, it) }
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
        thread { SmsBox.markRead(context, listOf(threadId)) }
        prefsVersion.update { it + 1 }
    }

    fun markAllSeen(threadIds: Collection<Long>) {
        if (threadIds.isEmpty()) return
        val now = System.currentTimeMillis()
        val edit = prefs.edit()
        threadIds.forEach { edit.putLong("seen_$it", now) }
        edit.apply()
        thread { SmsBox.markRead(context, threadIds) }
        prefsVersion.update { it + 1 }
    }

    // Mute and block are local to this app: only the default SMS app may use Android's block list.

    private fun keys(name: String): Set<String> = prefs.getStringSet(name, emptySet())!!

    private fun toggleKey(name: String, address: String, on: Boolean) {
        val set = keys(name).toMutableSet()
        if (on) set.add(senderKey(address)) else set.remove(senderKey(address))
        prefs.edit().putStringSet(name, set).apply()
        prefsVersion.update { it + 1 }
    }

    fun isMuted(address: String) = senderKey(address) in keys(KEY_MUTED)
    fun isBlocked(address: String) = senderKey(address) in keys(KEY_BLOCKED)
    fun setMuted(address: String, muted: Boolean) = toggleKey(KEY_MUTED, address, muted)
    fun setBlocked(address: String, blocked: Boolean) = toggleKey(KEY_BLOCKED, address, blocked)

    /** Starred message ids. */
    private val _starred = MutableStateFlow(keys(KEY_STARRED).mapNotNull { it.toLongOrNull() }.toSet())
    val starred: kotlinx.coroutines.flow.StateFlow<Set<Long>> = _starred

    fun toggleStar(smsId: Long) {
        val set = _starred.value.toMutableSet()
        if (!set.add(smsId)) set.remove(smsId)
        prefs.edit().putStringSet(KEY_STARRED, set.map { it.toString() }.toSet()).apply()
        _starred.value = set
    }

    companion object {
        val SMS_URI: Uri = Telephony.Sms.CONTENT_URI
        private const val KEY_PINS = "pins"
        private const val KEY_MUTED = "muted"
        private const val KEY_BLOCKED = "blocked"
        private const val KEY_STARRED = "starred"

        /** One key per sender however the number is written: "+91 98765 43210" and "09876543210" match. */
        fun senderKey(address: String): String =
            if (SmsClassifier.isBusiness(address)) address.lowercase().substringAfter('-')
            else address.filter { it.isDigit() }.takeLast(10)

        /** For the receiver, which has no repository instance at hand. */
        fun silenced(context: Context, address: String): Boolean {
            val p = context.getSharedPreferences("centimessages", Context.MODE_PRIVATE)
            val key = senderKey(address)
            return key in p.getStringSet(KEY_MUTED, emptySet())!! || key in p.getStringSet(KEY_BLOCKED, emptySet())!!
        }
    }
}
