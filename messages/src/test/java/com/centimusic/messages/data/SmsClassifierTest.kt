package com.centimusic.messages.data

import com.centimusic.messages.data.SmsClassifier.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsClassifierTest {

    @Test
    fun findsCommonOtpFormats() {
        assertEquals("482913", SmsClassifier.otp("482913 is your OTP for login. Valid for 10 mins. Do not share it with anyone."))
        assertEquals("123456", SmsClassifier.otp("G-123456 is your Google verification code."))
        assertEquals("7731", SmsClassifier.otp("Your verification code is 7731"))
        assertEquals("90210", SmsClassifier.otp("Use code 90210 to sign in to your account."))
        assertEquals("558120", SmsClassifier.otp("Your GCash Authentication code is 558120. Never share this code."))
    }

    @Test
    fun otpIgnoresAmountsAndMaskedNumbers() {
        assertEquals(
            "640512",
            SmsClassifier.otp("OTP for txn of Rs 15000.00 at AMAZON on card XX4321 is 640512. Do not share."),
        )
        assertEquals("830117", SmsClassifier.otp("Rs.2500 payment: your one-time password is 830117"))
    }

    @Test
    fun noOtpInOrdinaryMessages() {
        assertNull(SmsClassifier.otp("See you at 1930 near the station"))
        assertNull(SmsClassifier.otp("Rs 2500.00 debited from A/c XX1234 on 12-03-2026. Avl bal Rs 10500.50"))
        assertNull(SmsClassifier.otp("Call me on 9876543210 about the code review"))
    }

    @Test
    fun readsTransactions() {
        val debit = SmsClassifier.transaction("INR 2,500.00 debited from A/c XX1234 on 03-Dec. Avl Bal INR 10,500.50")!!
        assertEquals("₹2,500.00", debit.amount)
        assertTrue(debit.debit)

        val credit = SmsClassifier.transaction("Your account has been credited with PHP 1,000.00 from JUAN")!!
        assertEquals("₱1,000.00", credit.amount)
        assertFalse(credit.debit)

        assertNull(SmsClassifier.transaction("Meeting moved to 3pm"))
    }

    @Test
    fun categories() {
        assertEquals(Category.CODE, SmsClassifier.category("VM-HDFCBK", "123456 is your OTP. Do not share."))
        assertEquals(Category.BANK, SmsClassifier.category("VM-HDFCBK-S", "Rs 500 debited from a/c XX1234"))
        assertEquals(Category.OTHER, SmsClassifier.category("AD-SWIGGY", "50% off tonight only!"))
        assertEquals(Category.PERSONAL, SmsClassifier.category("+639171234567", "On my way"))
    }

    @Test
    fun prettySenders() {
        assertEquals("HDFCBK", SmsClassifier.prettySender("VM-HDFCBK-S"))
        assertEquals("HDFCBK", SmsClassifier.prettySender("AD-HDFCBK"))
        assertEquals("GCash", SmsClassifier.prettySender("GCash"))
        assertEquals("+639171234567", SmsClassifier.prettySender("+639171234567"))
        assertTrue(SmsClassifier.isBusiness("VM-HDFCBK"))
        assertFalse(SmsClassifier.isBusiness("+639171234567"))
    }
}
