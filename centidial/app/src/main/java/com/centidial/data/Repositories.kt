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
                        byId[id] = Contact(id, name, listOf(PhoneNumber(number, label)), c.getString(5), c.getInt(6) == 1)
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
                    )
                    val last = rows.lastOrNull()
                    if (group && last != null && last.kind == call.kind &&
                        PhoneText.normalize(last.number) == PhoneText.normalize(call.number)
                    ) {
                        rows[rows.lastIndex] = last.copy(count = last.count + 1, ids = last.ids + call.id)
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

    /** Clears the whole call history. */
    suspend fun clearAll(): Int = withContext(Dispatchers.IO) {
        if (!canWrite()) return@withContext 0
        runCatching { context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null) }.getOrDefault(0)
    }
}

/** Opens the phone's contact editor with [number] filled in. */
fun addContactIntent(number: String) =
    android.content.Intent(android.content.Intent.ACTION_INSERT_OR_EDIT).apply {
        type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
        putExtra(ContactsContract.Intents.Insert.PHONE, number)
    }

// ---- Contact details and editing ----

data class PhoneEntry(
    /** Data row id; null for a number that hasn't been saved yet. */
    val dataId: Long?,
    val number: String,
    val type: Int,
    val label: String,
)

data class ContactDetail(
    val id: Long,
    val lookupKey: String?,
    val rawContactId: Long?,
    val name: String,
    val phones: List<PhoneEntry>,
    val photoUri: String?,
    val starred: Boolean,
)

/** The phone types offered when editing a number. */
val EditablePhoneTypes: List<Pair<Int, String>> = listOf(
    Phone.TYPE_MOBILE to "Mobile",
    Phone.TYPE_HOME to "Home",
    Phone.TYPE_WORK to "Work",
    Phone.TYPE_MAIN to "Main",
    Phone.TYPE_OTHER to "Other",
)

fun phoneTypeLabel(type: Int): String = EditablePhoneTypes.firstOrNull { it.first == type }?.second ?: "Other"

class ContactEditor(private val context: Context) {
    private val resolver get() = context.contentResolver

    fun canWrite() = context.hasPermission(Manifest.permission.WRITE_CONTACTS)

    suspend fun load(contactId: Long): ContactDetail? = withContext(Dispatchers.IO) {
        if (!context.hasPermission(Manifest.permission.READ_CONTACTS)) return@withContext null
        runCatching {
            val contactUri = android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
            val head = resolver.query(
                contactUri,
                arrayOf(
                    ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                    ContactsContract.Contacts.LOOKUP_KEY,
                    ContactsContract.Contacts.PHOTO_URI,
                    ContactsContract.Contacts.STARRED,
                ),
                null, null, null,
            )?.use { c -> if (c.moveToFirst()) arrayOf(c.getString(0), c.getString(1), c.getString(2), c.getInt(3).toString()) else null }
                ?: return@runCatching null
            val phones = ArrayList<PhoneEntry>()
            resolver.query(
                Phone.CONTENT_URI,
                arrayOf(Phone._ID, Phone.NUMBER, Phone.TYPE, Phone.LABEL),
                "${Phone.CONTACT_ID} = ?", arrayOf(contactId.toString()), "${Phone.IS_PRIMARY} DESC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val number = c.getString(1)?.takeIf { it.isNotBlank() } ?: continue
                    val type = c.getInt(2)
                    val label = Phone.getTypeLabel(context.resources, type, c.getString(3)).toString()
                    if (phones.none { PhoneText.normalize(it.number) == PhoneText.normalize(number) }) {
                        phones += PhoneEntry(c.getLong(0), number, type, label)
                    }
                }
            }
            ContactDetail(
                id = contactId,
                lookupKey = head[1],
                rawContactId = rawContactIdFor(contactId),
                name = head[0].orEmpty(),
                phones = phones,
                photoUri = head[2],
                starred = head[3] == "1",
            )
        }.getOrNull()
    }

    private fun rawContactIdFor(contactId: Long): Long? =
        resolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts._ID),
            "${ContactsContract.RawContacts.CONTACT_ID} = ? AND ${ContactsContract.RawContacts.DELETED} = 0",
            arrayOf(contactId.toString()), null,
        )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }

    suspend fun setStarred(contactId: Long, starred: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!canWrite()) return@withContext false
        runCatching {
            val values = android.content.ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
            resolver.update(
                android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), values, null, null,
            ) > 0
        }.getOrDefault(false)
    }

    suspend fun delete(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        if (!canWrite()) return@withContext false
        runCatching {
            resolver.delete(android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), null, null) > 0
        }.getOrDefault(false)
    }

    /**
     * Saves [name] and [phones]. With [original] it updates that contact (removing numbers that are
     * gone); without, it creates a new contact on the device. Returns the contact id, or null.
     */
    suspend fun save(original: ContactDetail?, name: String, phones: List<PhoneEntry>): Long? = withContext(Dispatchers.IO) {
        if (!canWrite()) return@withContext null
        val ops = ArrayList<android.content.ContentProviderOperation>()
        val data = ContactsContract.Data.CONTENT_URI
        val nameMime = ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
        val cleanPhones = phones.filter { it.number.isNotBlank() }
        val existing = original
        val existingRaw = original?.rawContactId
        runCatching {
            if (existing == null || existingRaw == null) {
                ops += android.content.ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
                ops += android.content.ContentProviderOperation.newInsert(data)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, nameMime)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                    .build()
                cleanPhones.forEach { p ->
                    ops += android.content.ContentProviderOperation.newInsert(data)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                        .withValue(Phone.NUMBER, p.number)
                        .withValue(Phone.TYPE, p.type)
                        .build()
                }
                val results = resolver.applyBatch(ContactsContract.AUTHORITY, ops)
                val rawId = results.firstOrNull()?.uri?.lastPathSegment?.toLongOrNull() ?: return@runCatching null
                resolver.query(
                    ContactsContract.RawContacts.CONTENT_URI,
                    arrayOf(ContactsContract.RawContacts.CONTACT_ID),
                    "${ContactsContract.RawContacts._ID} = ?", arrayOf(rawId.toString()), null,
                )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
            } else {
                val rawId: Long = existingRaw
                // Name: rewrite the display name and clear the parts so Android re-splits it.
                val nameRow = resolver.query(
                    data, arrayOf(ContactsContract.Data._ID),
                    "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(rawId.toString(), nameMime), null,
                )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
                if (name != existing.name) {
                    if (nameRow != null) {
                        ops += android.content.ContentProviderOperation.newUpdate(data)
                            .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(nameRow.toString()))
                            .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                            .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, null)
                            .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, null)
                            .withValue(ContactsContract.CommonDataKinds.StructuredName.MIDDLE_NAME, null)
                            .withValue(ContactsContract.CommonDataKinds.StructuredName.PREFIX, null)
                            .withValue(ContactsContract.CommonDataKinds.StructuredName.SUFFIX, null)
                            .build()
                    } else {
                        ops += android.content.ContentProviderOperation.newInsert(data)
                            .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                            .withValue(ContactsContract.Data.MIMETYPE, nameMime)
                            .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                            .build()
                    }
                }
                val keptIds = cleanPhones.mapNotNull { it.dataId }.toSet()
                existing.phones.filter { it.dataId != null && it.dataId !in keptIds }.forEach { gone ->
                    ops += android.content.ContentProviderOperation.newDelete(data)
                        .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(gone.dataId.toString()))
                        .build()
                }
                cleanPhones.forEach { p ->
                    val before = existing.phones.firstOrNull { it.dataId != null && it.dataId == p.dataId }
                    when {
                        p.dataId == null -> ops += android.content.ContentProviderOperation.newInsert(data)
                            .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                            .withValue(ContactsContract.Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                            .withValue(Phone.NUMBER, p.number)
                            .withValue(Phone.TYPE, p.type)
                            .build()
                        before == null || before.number != p.number || before.type != p.type ->
                            ops += android.content.ContentProviderOperation.newUpdate(data)
                                .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(p.dataId.toString()))
                                .withValue(Phone.NUMBER, p.number)
                                .withValue(Phone.TYPE, p.type)
                                .withValue(Phone.LABEL, null)
                                .build()
                    }
                }
                if (ops.isNotEmpty()) resolver.applyBatch(ContactsContract.AUTHORITY, ops)
                existing.id
            }
        }.getOrNull()
    }
}

/** Opens the contact in the phone's contacts app (for fields CentiDial doesn't edit). */
fun viewContactIntent(contactId: Long, lookupKey: String?) =
    android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        if (lookupKey != null) ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
        else android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
    )
