package com.centi.contacts.data

import com.centi.contacts.BirthdayReminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DuplicatesAndBirthdaysTest {
    private fun card(id: Long, name: String, phones: List<String> = emptyList(), emails: List<String> = emptyList()) =
        ContactCard(Contact(id, "k$id", name, null, false, phones.firstOrNull()), phones, emails)

    private fun found(vararg cards: ContactCard, dismissed: Set<String> = emptySet()) =
        Duplicates.find(cards.toList(), dismissed).map { g -> g.same to g.people.map { it.contact.id } }

    @Test fun sameNameIgnoresCaseAccentsAndSpaces() =
        assertEquals(listOf(SameThing.NAME to listOf(1L, 2L)), found(card(1, "Zoë  Martin"), card(2, "zoe martin"), card(3, "Zoe")))

    @Test fun sameNumberInAnyFormat() = assertEquals(
        listOf(SameThing.NUMBER to listOf(1L, 2L)),
        found(card(1, "Ana", listOf("+971 50 123 4567")), card(2, "Ana Work", listOf("050-1234567")), card(3, "Bo", listOf("+971 50 123 4568"))),
    )

    @Test fun shortCodesAndNumbersAsNamesDoNotCount() =
        assertEquals(emptyList<Any>(), found(card(1, "Bank", listOf("1234")), card(2, "Taxi", listOf("1234")), card(3, "123"), card(4, "123")))

    @Test fun nobodyIsInTwoGroups() = assertEquals(
        listOf(SameThing.NAME to listOf(1L, 2L)),
        found(card(1, "Ana", listOf("0501234567")), card(2, "Ana"), card(3, "Bo", listOf("0501234567"))),
    )

    @Test fun differentPeopleStayDismissed() {
        val cards = arrayOf(card(1, "Ana", emails = listOf("home@example.com")), card(2, "Bo", emails = listOf("HOME@example.com")))
        assertEquals(1, found(*cards).size)
        assertTrue(found(*cards, dismissed = setOf("k1|k2")).isEmpty())
    }

    // ---- Birthdays ----

    @Test fun readsWhatAndroidStores() {
        assertEquals(Birthday(5, 12, 1990), Birthday.parse("1990-05-12"))
        assertEquals(Birthday(5, 12, 1990), Birthday.parse("19900512"))
        assertEquals(Birthday(5, 12, 1990), Birthday.parse("1990-05-12T00:00:00Z"))
        assertEquals(Birthday(2, 29), Birthday.parse("--02-29"))
        listOf(null, "", "soon", "1990-13-01", "2023-02-29").forEach { assertNull(it, Birthday.parse(it)) }
        for (b in listOf(Birthday(5, 12, 1990), Birthday(2, 29))) assertEquals(b, Birthday.parse(b.stored))
    }

    @Test fun countsDaysAndAge() {
        val today = LocalDate.of(2026, 12, 31)
        assertEquals(0, Birthday(12, 31).daysLeft(today))
        assertEquals(1, Birthday(1, 1, 2000).daysLeft(today))
        assertEquals(27, Birthday(1, 1, 2000).turning(today))
        assertEquals(LocalDate.of(2027, 2, 28), Birthday(2, 29, 2000).next(today))
        assertEquals(LocalDate.of(2028, 2, 29), Birthday(2, 29).next(LocalDate.of(2028, 2, 1)))
    }

    @Test fun remindsOnTheDayAndTheDayBeforeIfAsked() {
        val today = LocalDate.of(2026, 5, 12)
        val people = listOf(12, 13, 14).map { BirthdayPerson(Contact(it.toLong(), "k$it", "P$it", null, false, null), Birthday(5, it)) }
        assertEquals(listOf(12L), BirthdayReminders.due(people, today, false).map { it.contact.id })
        assertEquals(listOf(12L, 13L), BirthdayReminders.due(people, today, true).map { it.contact.id })
    }

    @Test fun checksTodayOrTomorrow() {
        val morning = LocalDateTime.of(2026, 5, 12, 8, 30)
        assertEquals(LocalDateTime.of(2026, 5, 12, 9, 0), BirthdayReminders.nextCheck(morning, 9))
        assertEquals(LocalDateTime.of(2026, 5, 13, 9, 0), BirthdayReminders.nextCheck(morning.withHour(9).withMinute(0), 9))
    }
}
