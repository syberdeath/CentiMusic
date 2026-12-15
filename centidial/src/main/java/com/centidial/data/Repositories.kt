package com.centidial.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.PhoneLookup
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class PhoneNumber(val number: String, val label: String)

data class Contact(
    val id: Long,
    val name: String,
    val numbers: List<PhoneNumber>,
    val photoUri: String?,
    val starred: Boolean,
    val lookupKey: String? = null,
)

data class CallerInfo(val name: String?, val photoUri: String?)

enum class CallKind { Incoming, Outgoing, Missed, Rejected, Blocked, Voicemail }

data class RecentCall(
    val id: Long,
    val number: String,
    val name: String?,
    val kind: CallKind,
    val date: Long,
    val durationSeconds: Long,
    val photoUri: String?,
    /** Consecutive calls with the same number and kind folded into this row. */
    val count: Int,
    /** Every call log row folded into this one, for deleting them together. */
    val ids: List<Long> = listOf(id),
    /** Not yet seen in the call log (drives the red LED on Recents). */
    val isNew: Boolean = false,
)

fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Formats numbers the way the phone's country writes them; falls back to the raw text. */
class NumberFormatter(context: Context) {
    private val country: String = run {
        val tm = context.getSystemService(TelephonyManager::class.java)
        listOfNotNull(tm?.networkCountryIso, tm?.simCountryIso, Locale.getDefault().country)
            .firstOrNull { it.isNotBlank() }?.uppercase(Locale.ROOT) ?: "US"
    }

    fun format(number: String): String {
        if (number.isBlank()) return number
        return PhoneNumberUtils.formatNumber(number, country) ?: number
    }
}

class ContactsRepository(private val context: Context) {

    suspend fun loadContacts(): List<Contact> = withContext(Dispatchers.IO) {
        if (!context.hasPermission(Manifest.permission.READ_CONTACTS)) return@withContext emptyList()
        val projection = arrayOf(
            Phone.CONTACT_ID,
            Phone.DISPLAY_NAME_PRIMARY,
            Phone.NUMBER,
            Phone.TYPE,
            Phone.LABEL,
            Phone.PHOTO_THUMBNAIL_URI,
            Phone.STARRED,
            Phone.LOOKUP_KEY,
        )
        val byId = LinkedHashMap<Long, Contact>()
        runCatching {
            context.contentResolver.query(
                Phone.CONTENT_URI, projection, null, null,
                "${Phone.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val name = c.getString(1)?.takeIf { it.isNotBlank() } ?: continue
                    val number = c.getString(2)?.takeIf { it.isNotBlank() } ?: continue
                    val label = Phone.getTypeLabel(context.resources, c.getInt(3), c.getString(4)).toString()
                    val existing = byId[id]
                    if (existing == null) {
                        byId[id] = Contact(id, name, listOf(PhoneNumber(number, label)), c.getString(5), c.getInt(6) == 1, c.getString(7))
                    } else if (existing.numbers.none { PhoneText.normalize(it.number) == PhoneText.normalize(number) }) {
                        byId[id] = existing.copy(numbers = existing.numbers + PhoneNumber(number, label))
                    }
                }
            }
        }
        byId.values.toList()
    }

    /** Name and photo for a number, from the phone's contacts. Blocking: call off the main thread. */
    fun lookup(number: String): CallerInfo {
        if (number.isBlank() || !context.hasPermission(Manifest.permission.READ_CONTACTS)) return CallerInfo(null, null)
        return runCatching {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(
                uri, arrayOf(PhoneLookup.DISPLAY_NAME, PhoneLookup.PHOTO_URI), null, null, null,
            )?.use { c -> if (c.moveToFirst()) CallerInfo(c.getString(0), c.getString(1)) else null }
        }.getOrNull() ?: CallerInfo(null, null)
    }

    fun loadPhoto(uri: String?): Bitmap? {
        if (uri.isNullOrBlank()) return null
        return runCatching {
            context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
}

class CallLogRepository(private val context: Context) {

    suspend fun loadRecents(group: Boolean = true, limit: Int = 400): List<RecentCall> = withContext(Dispatchers.IO) {
        if (!context.hasPermission(Manifest.permission.READ_CALL_LOG)) return@withContext emptyList()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.CACHED_PHOTO_URI,
            CallLog.Calls.NEW,
        )
        val rows = ArrayList<RecentCall>()
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI, projection, null, null, "${CallLog.Calls.DATE} DESC",
            )?.use { c ->
                var read = 0
                while (c.moveToNext() && read < limit) {
                    read++
                    val number = c.getString(1).orEmpty()
                    val kind = when (c.getInt(3)) {
                        CallLog.Calls.OUTGOING_TYPE -> CallKind.Outgoing
                        CallLog.Calls.MISSED_TYPE -> CallKind.Missed
                        CallLog.Calls.REJECTED_TYPE -> CallKind.Rejected
                        CallLog.Calls.BLOCKED_TYPE -> CallKind.Blocked
                        CallLog.Calls.VOICEMAIL_TYPE -> CallKind.Voicemail
                        else -> CallKind.Incoming
                    }
                    val call = RecentCall(
                        id = c.getLong(0),
                        number = number,
                        name = c.getString(2)?.takeIf { it.isNotBlank() },
                        kind = kind,
                        date = c.getLong(4),
                        durationSeconds = c.getLong(5),
                        photoUri = c.getString(6),
                        count = 1,
                        isNew = c.getInt(7) == 1,
                    )
                    val last = rows.lastOrNull()
                    if (group && last != null && last.kind == call.kind &&
                        PhoneText.normalize(last.number) == PhoneText.normalize(call.number)
                    ) {
                        rows[rows.lastIndex] = last.copy(count = last.count + 1, ids = last.ids + call.id, isNew = last.isNew || call.isNew)
                    } else {
                        rows += call
                    }
                }
            }
        }
        rows
    }
}

/** Deleting from the call log. Needs WRITE_CALL_LOG. */
class CallLogEditor(private val context: Context) {
    fun canWrite() = context.hasPermission(Manifest.permission.WRITE_CALL_LOG)

    /** Deletes these call log rows; returns how many went. */
    suspend fun delete(ids: List<Long>): Int = withContext(Dispatchers.IO) {
        if (!canWrite() || ids.isEmpty()) return@withContext 0
        runCatching {
            ids.chunked(200).sumOf { chunk ->
                context.contentResolver.delete(
                    CallLog.Calls.CONTENT_URI,
                    "${CallLog.Calls._ID} IN (${chunk.joinToString(",") { "?" }})",
                    chunk.map { it.toString() }.toTypedArray(),
                )
            }
        }.getOrDefault(0)
    }

    /** Marks missed calls as seen, which clears the red LED on Recents. */
    suspend fun markMissedSeen(): Int = withContext(Dispatchers.IO) {
        if (!canWrite()) return@withContext 0
        runCatching {
            val values = android.content.ContentValues().apply { put(CallLog.Calls.NEW, 0) }
            context.contentResolver.update(
                CallLog.Calls.CONTENT_URI, values,
                "${CallLog.Calls.NEW} = 1 AND ${CallLog.Calls.TYPE} = ${CallLog.Calls.MISSED_TYPE}", null,
            )
        }.getOrDefault(0)
    }

    /** Clears the whole call history. */
    suspend fun clearAll(): Int = withContext(Dispatchers.IO) {
        if (!canWrite()) return@withContext 0
        runCatching { context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null) }.getOrDefault(0)
    }
}
