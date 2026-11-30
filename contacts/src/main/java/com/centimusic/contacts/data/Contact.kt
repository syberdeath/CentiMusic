package com.centimusic.contacts.data

import androidx.compose.runtime.Immutable

@Immutable
data class Contact(
    val id: Long,
    val lookupKey: String,
    val name: String,
    val photoThumbUri: String?,
    val starred: Boolean,
    /** First (or primary) phone number, shown under the name and used for search. */
    val phone: String?,
) {
    val initials: String get() = initialsOf(name)

    /** A–Z section; everything that doesn't start with a letter goes under "#". */
    val section: String get() = sectionOf(name)
}

@Immutable
data class LabeledValue(val label: String, val value: String)

@Immutable
data class ContactDetail(
    val contact: Contact,
    val photoUri: String?,
    val phones: List<LabeledValue>,
    val emails: List<LabeledValue>,
    val addresses: List<LabeledValue>,
    val organization: String?,
    val title: String?,
    val birthday: String?,
    val note: String?,
)

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val letters = when {
        parts.isEmpty() -> ""
        parts.size == 1 -> parts[0].take(1)
        else -> parts.first().take(1) + parts.last().take(1)
    }
    return letters.uppercase().ifEmpty { "#" }
}

fun sectionOf(name: String): String {
    val c = name.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

/** Name contains the query, or the number contains the query's digits. */
fun Contact.matches(query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    if (name.contains(q, ignoreCase = true)) return true
    // Match initials too: "jc" finds "John Capitulo".
    val words = name.split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (q.length >= 2 && words.joinToString("") { it.take(1) }.startsWith(q, ignoreCase = true)) return true
    val digits = q.filter { it.isDigit() }
    if (digits.length >= 2 && phone != null && phone.filter { it.isDigit() }.contains(digits)) return true
    return false
}
