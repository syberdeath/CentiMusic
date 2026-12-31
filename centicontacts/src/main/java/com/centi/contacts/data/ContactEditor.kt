package com.centi.contacts.data

import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.AggregationExceptions
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where a contact is kept: an account on the phone, or the phone itself (both null). */
@Immutable
data class ContactAccount(val name: String?, val type: String?) {
    private val onPhone get() = type == null || isLocal(type)
    val label: String get() = if (onPhone) "This phone" else name ?: "This phone"

    /** Messaging apps mirror contacts for themselves, and a SIM can't hold what the editor offers. */
    val isWritable: Boolean get() = type == null || READ_ONLY.none { type.startsWith(it, ignoreCase = true) } && !SIM.containsMatchIn(type)

    internal val isLocalAccount get() = onPhone

    companion object {
        val PHONE = ContactAccount(null, null)
        private fun isLocal(type: String) = type.contains("local", ignoreCase = true) || type.endsWith(".phone", ignoreCase = true)
        private val SIM = Regex("(^|[^a-z])u?sim([^a-z]|$)|simcard", RegexOption.IGNORE_CASE)
        private val READ_ONLY = listOf(
            "com.whatsapp", "org.telegram", "org.thoughtcrime", "com.viber", "com.facebook", "com.skype", "im.thebot",
            "com.botim", "com.imo", "jp.naver.line", "com.tencent", "com.google.android.apps.tachyon", "com.linkedin", "com.truecaller",
        )
    }
}

/** One phone, email or address in the editor. [ids] are its rows on the phone; empty when it is new. */
@Immutable
data class DraftField(val key: Int, val value: String, val type: Int, val label: String? = null, val ids: List<Long> = emptyList())

/** What the editor shows and changes. */
@Immutable
data class ContactDraft(
    val first: String = "",
    val last: String = "",
    val company: String = "",
    val title: String = "",
    val phones: List<DraftField> = emptyList(),
    val emails: List<DraftField> = emptyList(),
    val addresses: List<DraftField> = emptyList(),
    val note: String = "",
    /** As stored: 1990-05-12 or --05-12 (see [Birthday]). */
    val birthday: String = "",
) {
    /** There is something worth saving. */
    val hasContent: Boolean
        get() = listOf(first, last, company, title, note, birthday).any { it.isNotBlank() } || (phones + emails + addresses).any { it.value.isNotBlank() }
}

/** A contact as it was read: [draft], and the rows it came from. */
data class ContactSource(
    val contactId: Long? = null,
    /** All of the contact's entries, the ones this app may not write included. */
    val rawIds: List<Long> = emptyList(),
    /** The entry new rows go to; null makes a new one. */
    val rawId: Long? = null,
    val photoUri: String? = null,
    val draft: ContactDraft = ContactDraft(),
    val nameIds: List<Long> = emptyList(),
    val companyId: Long? = null,
    val noteId: Long? = null,
    val birthdayIds: List<Long> = emptyList(),
)

/** Splits "Maria dela Cruz" into what goes before the last word, and the last word. */
fun splitName(name: String): Pair<String, String> {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return if (words.size < 2) words.joinToString(" ") to "" else words.dropLast(1).joinToString(" ") to words.last()
}

/** Reads and writes contacts through Android's own contacts storage, so every app sees the change. */
class ContactEditor(context: Context) {
    private val resolver: ContentResolver = context.applicationContext.contentResolver

    /** The places a new contact can go, the one with the most contacts first. */
    suspend fun accounts(): List<ContactAccount> = withContext(Dispatchers.IO) {
        val counts = LinkedHashMap<ContactAccount, Int>()
        runCatching {
            resolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts.ACCOUNT_NAME, RawContacts.ACCOUNT_TYPE), "${RawContacts.DELETED} = 0", null, null)?.use { c ->
                while (c.moveToNext()) counts.merge(ContactAccount(c.getString(0), c.getString(1)), 1, Int::plus)
            }
        }
        val used = counts.filterKeys { it.isWritable }.entries.sortedByDescending { it.value }.map { it.key }
        if (used.any { it.isLocalAccount }) used.distinctBy { it.label } else used + ContactAccount.PHONE
    }

    /** The contact ready to edit, or null when it is gone. */
    suspend fun load(contactId: Long): ContactSource? = withContext(Dispatchers.IO) { read(contactId) }

    private fun read(contactId: Long): ContactSource? {
        val raws = LinkedHashMap<Long, ContactAccount>()
        resolver.query(
            RawContacts.CONTENT_URI, arrayOf(RawContacts._ID, RawContacts.ACCOUNT_NAME, RawContacts.ACCOUNT_TYPE),
            "${RawContacts.CONTACT_ID} = ? AND ${RawContacts.DELETED} = 0", arrayOf(contactId.toString()), "${RawContacts._ID} ASC",
        )?.use { c -> while (c.moveToNext()) raws[c.getLong(0)] = ContactAccount(c.getString(1), c.getString(2)) }
        if (raws.isEmpty()) return null
        val writable = raws.filterValues { it.isWritable }.keys

        val names = ArrayList<Triple<Long, Long, Pair<String, String>>>()
        var company: Triple<Long, String, String>? = null
        var note: Pair<Long, String>? = null
        val birthdays = ArrayList<Pair<Long, String>>()
        val phones = ArrayList<DraftField>()
        val emails = ArrayList<DraftField>()
        val addresses = ArrayList<DraftField>()
        var key = 0

        /** The same number in two accounts is one line in the editor, and changes in both. */
        fun MutableList<DraftField>.add(id: Long, value: String, type: Int, label: String?, same: (String, String) -> Boolean) {
            if (value.isBlank()) return
            val at = indexOfFirst { same(it.value, value) }
            if (at >= 0) this[at] = this[at].copy(ids = this[at].ids + id) else add(DraftField(key++, value, type, label, listOf(id)))
        }

        resolver.query(
            Data.CONTENT_URI,
            arrayOf(Data._ID, Data.RAW_CONTACT_ID, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4, Data.DATA5),
            "${Data.CONTACT_ID} = ?", arrayOf(contactId.toString()), "${Data.IS_SUPER_PRIMARY} DESC, ${Data._ID} ASC",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val raw = c.getLong(1)
                if (raw !in writable) continue
                fun text(i: Int) = c.getString(i).orEmpty()
                val type = if (c.isNull(4)) 0 else c.getString(4).toIntOrNull() ?: 0
                when (c.getString(2)) {
                    StructuredName.CONTENT_ITEM_TYPE -> {
                        // Android files the middle of "Maria dela Cruz" apart; it reads as part of the first name.
                        val first = listOf(text(4), text(7)).filter { it.isNotBlank() }.joinToString(" ")
                        names += Triple(id, raw, if (first.isBlank() && text(5).isBlank()) splitName(text(3)) else first to text(5))
                    }
                    Phone.CONTENT_ITEM_TYPE -> phones.add(id, text(3), type, c.getString(5)) { a, b -> digits(a) == digits(b) }
                    Email.CONTENT_ITEM_TYPE -> emails.add(id, text(3), type, c.getString(5)) { a, b -> a.trim().equals(b.trim(), ignoreCase = true) }
                    StructuredPostal.CONTENT_ITEM_TYPE -> addresses.add(id, text(3), type, c.getString(5)) { a, b -> a.trim() == b.trim() }
                    Organization.CONTENT_ITEM_TYPE -> if (company == null) company = Triple(id, text(3), text(6))
                    Event.CONTENT_ITEM_TYPE -> if (type == Event.TYPE_BIRTHDAY && text(3).isNotBlank()) birthdays += id to text(3).trim()
                    Note.CONTENT_ITEM_TYPE -> if (note == null && text(3).isNotBlank()) note = id to text(3)
                }
            }
        }
        val name = names.firstOrNull()
        val photo = resolver.query(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), arrayOf(ContactsContract.Contacts.PHOTO_URI), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        return ContactSource(
            contactId = contactId, rawIds = raws.keys.toList(), rawId = name?.second ?: writable.firstOrNull(), photoUri = photo,
            draft = ContactDraft(
                first = name?.third?.first.orEmpty(), last = name?.third?.second.orEmpty(),
                company = company?.second.orEmpty(), title = company?.third.orEmpty(),
                phones = phones, emails = emails, addresses = addresses, note = note?.second.orEmpty(),
                birthday = birthdays.firstOrNull()?.second.orEmpty(),
            ),
            nameIds = names.filter { it.third == name?.third }.map { it.first },
            companyId = company?.first, noteId = note?.first,
            birthdayIds = birthdays.filter { it.second == birthdays.first().second }.map { it.first },
        )
    }

    /** Saves [draft] over [source] in one step: either all of it is stored or none. Returns the contact's id. */
    suspend fun save(source: ContactSource, draft: ContactDraft, account: ContactAccount): Long = withContext(Dispatchers.IO) {
        val ops = operations(source, draft, account)
        if (ops.isEmpty()) return@withContext requireNotNull(source.contactId)
        val results = resolver.applyBatch(ContactsContract.AUTHORITY, ops)
        // Android may join the change with another entry, which can give the contact a new id.
        val raw = source.rawId ?: ContentUris.parseId(requireNotNull(results.first().uri))
        resolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts.CONTACT_ID), "${RawContacts._ID} = ?", arrayOf(raw.toString()), null)
            ?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
            ?: source.contactId ?: error("The contact wasn't stored")
    }

    /** Only what changed is written; everything the editor doesn't show stays as it is. */
    private fun operations(source: ContactSource, draft: ContactDraft, account: ContactAccount): ArrayList<ContentProviderOperation> {
        val ops = ArrayList<ContentProviderOperation>()
        val was = source.draft

        fun update(id: Long, values: ContentValues) {
            ops += ContentProviderOperation.newUpdate(ContentUris.withAppendedId(Data.CONTENT_URI, id)).withValues(values).build()
        }
        fun delete(id: Long) {
            ops += ContentProviderOperation.newDelete(ContentUris.withAppendedId(Data.CONTENT_URI, id)).build()
        }
        val inserts = ArrayList<Pair<String, ContentValues>>()

        val name = values(StructuredName.GIVEN_NAME to draft.first, StructuredName.MIDDLE_NAME to "", StructuredName.FAMILY_NAME to draft.last)
        if (draft.first.trim() != was.first.trim() || draft.last.trim() != was.last.trim()) when {
            draft.first.isBlank() && draft.last.isBlank() -> source.nameIds.forEach(::delete)
            source.nameIds.isEmpty() -> inserts += StructuredName.CONTENT_ITEM_TYPE to name
            else -> source.nameIds.forEach { update(it, name) }
        }
        if (draft.company.trim() != was.company.trim() || draft.title.trim() != was.title.trim()) {
            val work = values(Organization.COMPANY to draft.company, Organization.TITLE to draft.title)
            if (source.companyId != null) update(source.companyId, work) else inserts += Organization.CONTENT_ITEM_TYPE to work
        }
        if (draft.note.trim() != was.note.trim()) when {
            source.noteId == null -> inserts += Note.CONTENT_ITEM_TYPE to values(Note.NOTE to draft.note)
            draft.note.isBlank() -> delete(source.noteId)
            else -> update(source.noteId, values(Note.NOTE to draft.note))
        }

        if (draft.birthday.trim() != was.birthday.trim()) when {
            draft.birthday.isBlank() -> source.birthdayIds.forEach(::delete)
            source.birthdayIds.isEmpty() -> inserts += Event.CONTENT_ITEM_TYPE to
                values(Event.START_DATE to draft.birthday).apply { put(Event.TYPE, Event.TYPE_BIRTHDAY) }
            else -> source.birthdayIds.forEach { update(it, values(Event.START_DATE to draft.birthday)) }
        }

        fun rows(mime: String, value: String, type: String, label: String, before: List<DraftField>, after: List<DraftField>) {
            val kept = after.filter { it.value.isNotBlank() }
            before.filter { b -> kept.none { it.key == b.key } }.forEach { it.ids.forEach(::delete) }
            for (field in kept) {
                val old = before.firstOrNull { it.key == field.key }
                val row = ContentValues()
                if (old?.value?.trim() != field.value.trim()) row.put(value, field.value.trim())
                if (old?.type != field.type || old.label != field.label) {
                    row.put(type, field.type)
                    row.put(label, field.label)
                }
                if (old == null) inserts += mime to row else if (row.size() > 0) old.ids.forEach { update(it, row) }
            }
        }
        rows(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER, Phone.TYPE, Phone.LABEL, was.phones, draft.phones)
        rows(Email.CONTENT_ITEM_TYPE, Email.ADDRESS, Email.TYPE, Email.LABEL, was.emails, draft.emails)
        rows(StructuredPostal.CONTENT_ITEM_TYPE, StructuredPostal.FORMATTED_ADDRESS, StructuredPostal.TYPE, StructuredPostal.LABEL, was.addresses, draft.addresses)

        val newRaw = source.rawId == null
        if (newRaw && inserts.isNotEmpty()) {
            // First, so the rows below can point back at it.
            ops.add(0, ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                .withValue(RawContacts.ACCOUNT_NAME, account.name).withValue(RawContacts.ACCOUNT_TYPE, account.type).build())
            // The person exists only in an app's own list: keep the new entry together with it.
            source.rawIds.forEach { other ->
                ops += ContentProviderOperation.newUpdate(AggregationExceptions.CONTENT_URI)
                    .withValue(AggregationExceptions.TYPE, AggregationExceptions.TYPE_KEEP_TOGETHER)
                    .withValueBackReference(AggregationExceptions.RAW_CONTACT_ID1, 0)
                    .withValue(AggregationExceptions.RAW_CONTACT_ID2, other).build()
            }
        }
        for ((mime, row) in inserts) {
            val op = ContentProviderOperation.newInsert(Data.CONTENT_URI).withValues(row).withValue(Data.MIMETYPE, mime)
            ops += (if (newRaw) op.withValueBackReference(Data.RAW_CONTACT_ID, 0) else op.withValue(Data.RAW_CONTACT_ID, source.rawId)).build()
        }
        return ops
    }

    /** Deletes the whole contact from the phone, and from its account on the next sync. */
    suspend fun delete(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        val key = resolver.query(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), arrayOf(ContactsContract.Contacts.LOOKUP_KEY), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: return@withContext false
        val uri: Uri = ContactsContract.Contacts.getLookupUri(contactId, key)
        resolver.delete(uri, null, null) > 0
    }

    private fun values(vararg pairs: Pair<String, String>) = ContentValues().apply {
        pairs.forEach { (k, v) -> if (v.isBlank()) putNull(k) else put(k, v.trim()) }
    }

    private fun digits(number: String) = number.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }.ifEmpty { number }
}
