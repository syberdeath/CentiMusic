package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipSmartsTest {
    @Test fun findsOneTimeCodes() {
        assertEquals(ClipAction.Code("482913"), ClipSmarts.detect("Your verification code is 482913. Don't share it.").first())
        assertEquals(ClipAction.Code("4829"), ClipSmarts.detect("4829").first())
        // A number with no code words around it isn't treated as a code.
        assertTrue(ClipSmarts.detect("I have 12345 apples").none { it is ClipAction.Code })
    }

    @Test fun findsLinksEmailsAndPhones() {
        assertEquals(ClipAction.Link("https://example.com/a"), ClipSmarts.detect("see https://example.com/a.").first())
        assertEquals(ClipAction.Link("https://www.example.com"), ClipSmarts.detect("www.example.com").first())
        assertEquals(ClipAction.Email("me@mail.com"), ClipSmarts.detect("write to me@mail.com").first())
        assertEquals(ClipAction.Phone("+63 917 123 4567"), ClipSmarts.detect("call +63 917 123 4567 later").first())
    }

    @Test fun nothingForPlainText() {
        assertTrue(ClipSmarts.detect("hello there").isEmpty())
        assertTrue(ClipSmarts.detect("").isEmpty())
    }
}
