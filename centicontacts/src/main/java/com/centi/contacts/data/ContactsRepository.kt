package com.centi.contacts.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

class ContactsRepository(context: Context) {
    private val resolver: ContentResolver = context.applicationContext.contentResolver

    /** Emits once now and again whenever the system contacts database changes. */
    private fun changes(uri: Uri): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(uri, true, observer)
        trySend(Unit)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun contacts(): Flow<List<Contact>> =
        changes(ContactsContract.Contacts.CONTENT_URI).mapLatest { loadContacts() }.flowOn(Dispatchers.IO)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun detail(id: Long): Flow<ContactDetail?> =
        changes(ContactsContract.Contacts.CONTENT_URI).mapLatest { loadDetail(id) }.flowOn(Dispatchers.IO)

    /** Groups with at least one person, read-only. Same-named groups from several accounts merge. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun groups(): Flow<List<ContactGroup>> =
        changes(ContactsContract.Contacts.CONTENT_URI).mapLatest { runCatching { loadGroups() }.getOrDefault(emptyList()) }.flowOn(Dispatchers.IO)

    private fun loadGroups(): List<ContactGroup> {
        val titles = LinkedHashMap<Long, String>()
        resolver.query(
            ContactsContract.Groups.CONTENT_URI,
            arrayOf(ContactsContract.Groups._ID, ContactsContract.Groups.TITLE),
            // Leave out the automatic "My Contacts" and "Starred in Android" groups.
            "${ContactsContract.Groups.DELETED} = 0 AND ${ContactsContract.Groups.AUTO_ADD} = 0 AND ${ContactsContract.Groups.FAVORITES} = 0",
            null,
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val title = c.getString(1)?.trim().orEmpty()
                if (title.isNotEmpty()) titles[c.getLong(0)] = title
            }
        }
        if (titles.isEmpty()) return emptyList()
        val members = HashMap<Long, MutableSet<Long>>()
        resolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.CONTACT_ID, CommonDataKinds.GroupMembership.GROUP_ROW_ID),
            "${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE),
            null,
        )?.use { c ->
            while (c.moveToNext()) members.getOrPut(c.getLong(1)) { HashSet() }.add(c.getLong(0))
        }
        return titles.entries
            .groupBy { it.value }
            .map { (title, rows) -> ContactGroup(rows.first().key, title, rows.flatMap { members[it.key].orEmpty() }.toSet()) }
            .filter { it.memberIds.isNotEmpty() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    /** The starred people now, in name order, for the home screen widget. */
    fun favourites(): List<Contact> = runCatching { loadContacts().filter { it.starred } }.getOrDefault(emptyList())

    /** Everyone with a birthday, whenever contacts change. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun birthdays(): Flow<List<BirthdayPerson>> =
        changes(ContactsContract.Contacts.CONTENT_URI).mapLatest { loadBirthdays() }.flowOn(Dispatchers.IO)

    /** Blocking: call off the main thread. */
    fun loadBirthdays(): List<BirthdayPerson> = runCatching {
        val dates = HashMap<Long, Birthday>()
        resolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.CONTACT_ID, CommonDataKinds.Event.START_DATE),
            "${ContactsContract.Data.MIMETYPE} = ? AND ${CommonDataKinds.Event.TYPE} = ${CommonDataKinds.Event.TYPE_BIRTHDAY}",
            arrayOf(CommonDataKinds.Event.CONTENT_ITEM_TYPE),
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val date = Birthday.parse(c.getString(1)) ?: continue
                // Of two entries, the one that knows the year.
                dates.merge(c.getLong(0), date) { a, b -> if (a.year != null) a else b }
            }
        }
        if (dates.isEmpty()) emptyList() else loadContacts().mapNotNull { c -> dates[c.id]?.let { BirthdayPerson(c, it) } }
    }.getOrDefault(emptyList())

    private fun loadContacts(): List<Contact> {
        val phones = firstPhones()
        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
            ContactsContract.Contacts.STARRED,
            ContactsContract.Contacts.DISPLAY_NAME_ALTERNATIVE,
        )
        val out = ArrayList<Contact>()
        resolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} IS NOT NULL",
            null,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val name = c.getString(2)?.trim().orEmpty()
                if (name.isEmpty()) continue
                out += Contact(
                    id = id,
                    lookupKey = c.getString(1).orEmpty(),
                    name = name,
                    photoThumbUri = c.getString(3),
                    starred = c.getInt(4) != 0,
                    phone = phones[id],
                    altName = c.getString(5)?.trim().orEmpty().ifEmpty { name },
                )
            }
        }
        // Letters A–Z first, then everything else under "#", like the system dialer.
        return out.sortedForList(byLastName = false)
    }

    /** contact id → its primary phone number (or the first one listed). */
    private fun firstPhones(): Map<Long, String> {
        val map = HashMap<Long, String>()
        resolver.query(
            CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(CommonDataKinds.Phone.CONTACT_ID, CommonDataKinds.Phone.NUMBER, CommonDataKinds.Phone.IS_SUPER_PRIMARY),
            null,
            null,
            "${CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val number = c.getString(1) ?: continue
                map.putIfAbsent(id, number)
            }
        }
        return map
    }

    private fun loadDetail(id: Long): ContactDetail? {
        val contact = resolver.query(
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id),
            arrayOf(
                ContactsContract.Contacts.LOOKUP_KEY,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
                ContactsContract.Contacts.STARRED,
                ContactsContract.Contacts.PHOTO_URI,
            ),
            null, null, null,
        )?.use { c ->
            if (!c.moveToFirst()) return null
            Contact(
                id = id,
                lookupKey = c.getString(0).orEmpty(),
                name = c.getString(1)?.trim().orEmpty().ifEmpty { "Unknown" },
                photoThumbUri = c.getString(2),
                starred = c.getInt(3) != 0,
                phone = null,
            ) to c.getString(4)
        } ?: return null

        val phones = mutableListOf<LabeledValue>()
        val emails = mutableListOf<LabeledValue>()
        val addresses = mutableListOf<LabeledValue>()
        var org: String? = null
        var jobTitle: String? = null
        var birthday: String? = null
        var note: String? = null

        resolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(
                ContactsContract.Data.MIMETYPE,
                ContactsContract.Data.DATA1,
                ContactsContract.Data.DATA2,
                ContactsContract.Data.DATA3,
                ContactsContract.Data.DATA4,
            ),
            "${ContactsContract.Data.CONTACT_ID} = ?",
            arrayOf(id.toString()),
            "${ContactsContract.Data.IS_SUPER_PRIMARY} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                val value = c.getString(1)?.trim()
                if (value.isNullOrEmpty()) continue
                when (c.getString(0)) {
                    CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                        val label = CommonDataKinds.Phone.getTypeLabel(Resources, c.intOrZero(2), c.getString(3)).toString()
                        if (phones.none { sameNumber(it.value, value) }) phones += LabeledValue(label, value)
                    }
                    CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                        val label = CommonDataKinds.Email.getTypeLabel(Resources, c.intOrZero(2), c.getString(3)).toString()
                        if (emails.none { it.value.equals(value, ignoreCase = true) }) emails += LabeledValue(label, value)
                    }
                    CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE -> {
                        val label = CommonDataKinds.StructuredPostal.getTypeLabel(Resources, c.intOrZero(2), c.getString(3)).toString()
                        addresses += LabeledValue(label, value)
                    }
                    CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                        if (org == null) org = value
                        if (jobTitle == null) jobTitle = c.getString(4)?.trim()?.ifEmpty { null }
                    }
                    CommonDataKinds.Event.CONTENT_ITEM_TYPE -> {
                        if (c.intOrZero(2) == CommonDataKinds.Event.TYPE_BIRTHDAY && birthday == null) birthday = value
                    }
                    CommonDataKinds.Note.CONTENT_ITEM_TYPE -> if (note == null) note = value
                }
            }
        }

        return ContactDetail(
            contact = contact.first,
            photoUri = contact.second,
            phones = phones,
            emails = emails,
            addresses = addresses,
            organization = org,
            title = jobTitle,
            birthday = birthday,
            note = note,
        )
    }

    suspend fun setStarred(id: Long, starred: Boolean) = withContext(Dispatchers.IO) {
        runCatching {
            val values = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
            resolver.update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), values, null, null)
        }.isSuccess
    }

    /** Decodes a contact photo, downsampled to roughly [sizePx]. Null when there's none. */
    suspend fun loadPhoto(uri: String, sizePx: Int): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = Uri.parse(uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= sizePx && bounds.outHeight / (sample * 2) >= sizePx) sample *= 2
            resolver.openInputStream(parsed)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }.getOrNull()
    }

    /** The contact a lookup / contact URI points at (as sent by CentiDial or another app). */
    suspend fun contactIdFor(uri: Uri): Long? = withContext(Dispatchers.IO) {
        runCatching {
            ContactsContract.Contacts.lookupContact(resolver, uri)?.let { ContentUris.parseId(it) }
        }.getOrNull()
            ?: runCatching {
                resolver.query(uri, arrayOf(ContactsContract.Data.CONTACT_ID), null, null, null)?.use { c ->
                    if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
                }
            }.getOrNull()
            ?: uri.lastPathSegment?.toLongOrNull()
    }

    /** The contact who has this phone number, if any. */
    suspend fun contactIdForNumber(number: String): Long? = withContext(Dispatchers.IO) {
        if (number.isBlank()) return@withContext null
        runCatching {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            resolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else null
            }
        }.getOrNull()
    }

    /** The contact who has this email address, if any. */
    suspend fun contactIdForEmail(email: String): Long? = withContext(Dispatchers.IO) {
        if (email.isBlank()) return@withContext null
        runCatching {
            val uri = Uri.withAppendedPath(CommonDataKinds.Email.CONTENT_LOOKUP_URI, Uri.encode(email))
            resolver.query(uri, arrayOf(CommonDataKinds.Email.CONTACT_ID), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else null
            }
        }.getOrNull()
    }

    private fun Cursor.intOrZero(index: Int): Int = if (isNull(index)) 0 else getInt(index)

    private fun sameNumber(a: String, b: String): Boolean =
        a.filter { it.isDigit() }.takeLast(9) == b.filter { it.isDigit() }.takeLast(9)

    private companion object {
        val Resources: android.content.res.Resources = android.content.res.Resources.getSystem()
    }
}
