package com.centi.contacts

import com.centi.contacts.data.Contact
import com.centi.contacts.data.initialsOf
import com.centi.contacts.data.matches
import com.centi.contacts.data.matchesKeypad
import com.centi.contacts.data.sectionOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactTest {
    private fun contact(name: String, phone: String? = null) =
        Contact(id = 1, lookupKey = "k", name = name, photoThumbUri = null, starred = false, phone = phone)

    @Test
    fun initials() {
        assertEquals("JC", initialsOf("John Vincent Capitulo"))
        assertEquals("A", initialsOf("alice"))
        assertEquals("#", initialsOf("   "))
    }

    @Test
    fun sections() {
        assertEquals("B", sectionOf("bob"))
        assertEquals("#", sectionOf("+63 912"))
        assertEquals("#", sectionOf("Émile"))
    }

    @Test
    fun matchesNameNumberAndInitials() {
        val c = contact("John Capitulo", "+63 912 345 6789")
        assertTrue(c.matches("capi"))
        assertTrue(c.matches("jc"))
        assertTrue(c.matches("345 67"))
        assertTrue(c.matches(""))
        assertFalse(c.matches("maria"))
        assertFalse(c.matches("1"))
    }

    @Test
    fun keypadSearch() {
        val c = contact("Maria Lopez", "0917 555 1234")
        assertTrue(c.matchesKeypad("627"))   // M-A-R
        assertTrue(c.matchesKeypad("567"))   // L-O-P, start of the second word
        assertTrue(c.matchesKeypad("5551"))  // part of the number
        assertFalse(c.matchesKeypad("999"))
        assertFalse(c.matchesKeypad(""))
    }
}
