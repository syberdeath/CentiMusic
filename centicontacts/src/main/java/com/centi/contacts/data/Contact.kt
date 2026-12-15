package com.centi.contacts.data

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
    /** "Last, First" form from the system, used when sorting by last name. */
    val altName: String = name,
    /** What the list is sorted and grouped by: [name] or [altName], per the sort setting. */
    val sortKey: String = name,
) {
    val initials: String get() = initialsOf(name)

    /** A–Z section; everything that doesn't start with a letter goes under "#". */
    val section: String get() = sectionOf(sortKey)
}

/** Letters first, then "#", case-insensitive, by [Contact.sortKey]. */
fun List<Contact>.sortedForList(byLastName: Boolean): List<Contact> =
    map { it.copy(sortKey = if (byLastName) it.altName.ifBlank { it.name } else it.name) }
        .sortedWith(compareBy<Contact> { it.section == "#" }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.sortKey })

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

/** Phone-keypad digit for a letter (T9), or the digit itself; anything else becomes a space. */
fun t9Digit(c: Char): Char = when (c.lowercaseChar()) {
    in 'a'..'c' -> '2'
    in 'd'..'f' -> '3'
    in 'g'..'i' -> '4'
    in 'j'..'l' -> '5'
    in 'm'..'o' -> '6'
    in 'p'..'s' -> '7'
    in 't'..'v' -> '8'
    in 'w'..'z' -> '9'
    in '0'..'9' -> c
    else -> ' '
}

/**
 * Keypad search: "526" finds "Jan", and "Maria Lopez" via "567" (the start of any word);
 * digits typed also match anywhere in the number.
 */
fun Contact.matchesKeypad(digits: String): Boolean {
    if (digits.isEmpty()) return false
    val words = name.split(Regex("\\s+")).filter { it.isNotEmpty() }.map { w -> w.map(::t9Digit).joinToString("") }
    if (words.any { it.startsWith(digits) }) return true
    if (words.joinToString("").startsWith(digits)) return true
    val number = phone?.filter { it.isDigit() } ?: return false
    return digits.length >= 2 && number.contains(digits)
}

/** A contact group from the phone's accounts ("Family", "Work"), with the people in it. */
@Immutable
data class ContactGroup(val id: Long, val title: String, val memberIds: Set<Long>)
