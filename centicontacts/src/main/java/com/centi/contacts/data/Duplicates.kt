package com.centi.contacts.data

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.AggregationExceptions
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.RawContacts
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer

/** A contact with everything that is compared when looking for duplicates. */
@Immutable
data class ContactCard(val contact: Contact, val phones: List<String> = emptyList(), val emails: List<String> = emptyList())

enum class SameThing(val label: String) { NAME("Same name"), NUMBER("Same number"), EMAIL("Same email") }

/** Contacts that look like one person. */
@Immutable
data class DuplicateGroup(val same: SameThing, val people: List<ContactCard>) {
    /** Stays the same while the people in it do, to remember "Not the same person". */
    val key: String get() = people.map { it.contact.lookupKey }.sorted().joinToString("|")
}

object Duplicates {
    private fun nameKey(name: String) =
        Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    /** The last nine digits, so "+971 50 123 4567" and "050 123 4567" are the same. Short codes never count. */
    private fun numberKey(number: String) = number.filter { it.isDigit() }.takeIf { it.length >= 7 }?.takeLast(9)

    /** Same name first; then a shared number or email between the people left. Nobody is in two groups. */
    fun find(cards: List<ContactCard>, dismissed: Set<String> = emptySet()): List<DuplicateGroup> {
        val used = HashSet<Long>()
        val found = ArrayList<DuplicateGroup>()
        fun collect(same: SameThing, keys: (ContactCard) -> List<String>) {
            val by = LinkedHashMap<String, LinkedHashSet<ContactCard>>()
            for (card in cards) for (key in keys(card)) by.getOrPut(key) { LinkedHashSet() } += card
            for (people in by.values) {
                val free = people.filter { it.contact.id !in used }
                if (free.size < 2) continue
                val group = DuplicateGroup(same, free)
                if (group.key in dismissed) continue
                found += group
                free.forEach { used += it.contact.id }
            }
        }
        // A "name" without letters is a number that was saved as one; the number decides there.
        collect(SameThing.NAME) { c -> listOf(nameKey(c.contact.name)).filter { n -> n.any { it.isLetter() } } }
        collect(SameThing.NUMBER) { c -> c.phones.mapNotNull(::numberKey).distinct() }
        collect(SameThing.EMAIL) { c -> c.emails.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct() }
        return found
    }
}

/**
 * Joins contacts the way Android's own contacts app does: the entries stay as they are in their
 * accounts and are shown as one person, so joining loses nothing and can be undone.
 */
class ContactMerger(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    /** The entries of these contacts, now joined, to hand to [split]; null when Android refused. */
    suspend fun merge(contactIds: List<Long>): List<Long>? = withContext(Dispatchers.IO) {
        runCatching {
            val raws = ArrayList<Long>()
            resolver.query(
                RawContacts.CONTENT_URI, arrayOf(RawContacts._ID),
                "${RawContacts.CONTACT_ID} IN (${contactIds.joinToString(",")}) AND ${RawContacts.DELETED} = 0", null, "${RawContacts._ID} ASC",
            )?.use { c -> while (c.moveToNext()) raws += c.getLong(0) }
            if (raws.size < 2) return@runCatching null
            apply(raws, AggregationExceptions.TYPE_KEEP_TOGETHER)
            raws
        }.getOrNull()
    }

    /** Lets Android show the entries the way it did before [merge]. */
    suspend fun split(rawIds: List<Long>): Boolean = withContext(Dispatchers.IO) {
        runCatching { apply(rawIds, AggregationExceptions.TYPE_AUTOMATIC) }.isSuccess
    }

    /** Every pair is written, as Android asks, in batches it accepts. */
    private fun apply(raws: List<Long>, type: Int) {
        val ops = ArrayList<ContentProviderOperation>()
        for (i in raws.indices) for (j in i + 1 until raws.size) {
            ops += ContentProviderOperation.newUpdate(AggregationExceptions.CONTENT_URI)
                .withValue(AggregationExceptions.TYPE, type)
                .withValue(AggregationExceptions.RAW_CONTACT_ID1, raws[i])
                .withValue(AggregationExceptions.RAW_CONTACT_ID2, raws[j]).build()
        }
        ops.chunked(400).forEach { resolver.applyBatch(ContactsContract.AUTHORITY, ArrayList(it)) }
    }

    /** All numbers and emails, by contact. */
    suspend fun cards(contacts: List<Contact>): List<ContactCard> = withContext(Dispatchers.IO) {
        val phones = values(Phone.CONTENT_URI, Phone.CONTACT_ID, Phone.NUMBER)
        val emails = values(Email.CONTENT_URI, Email.CONTACT_ID, Email.ADDRESS)
        contacts.map { ContactCard(it, phones[it.id].orEmpty(), emails[it.id].orEmpty()) }
    }

    private fun values(uri: android.net.Uri, id: String, value: String): Map<Long, List<String>> {
        val map = HashMap<Long, MutableList<String>>()
        runCatching {
            resolver.query(uri, arrayOf(id, value), null, null, null)?.use { c ->
                while (c.moveToNext()) c.getString(1)?.takeIf { it.isNotBlank() }?.let { map.getOrPut(c.getLong(0)) { ArrayList() } += it }
            }
        }
        return map
    }
}
