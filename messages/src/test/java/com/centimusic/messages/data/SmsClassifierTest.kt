package com.centimusic.messages.data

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
    fun findsCodesWithoutASpaceAfterTheColon() {
        assertEquals("482913", SmsClassifier.otp("Your BOTIM verification code is:482913"))
        assertEquals("7731", SmsClassifier.otp("OTP:7731. Do not share it."))
    }

    @Test
    fun findsCodesInAutoFillTexts() {
        // The "<#>" start and the 11-character ending are what let an app fill the code in by itself.
        assertEquals("482913", SmsClassifier.otp("<#> 482913 is your BOTIM verification code.\nFA+9qCX9VSu"))
        assertEquals("482913", SmsClassifier.otp("Your code is 482913.\n\n@example.com #482913"))
    }

    @Test
    fun findsCodesSplitInTwo() {
        assertEquals("482913", SmsClassifier.otp("Your WhatsApp code: 482-913"))
        assertEquals("482913", SmsClassifier.otp("482 913 is your verification code"))
        assertNull(SmsClassifier.otp("For your code call +971 50 123 4567"))
        assertNull(SmsClassifier.otp("For your code call 800-123-456"))
    }

    @Test
    fun findsArabicCodes() {
        assertEquals("482913", SmsClassifier.otp("رمز التحقق الخاص بك هو 482913"))
        assertEquals("4829", SmsClassifier.otp("رمز التحقق: \u0664\u0668\u0662\u0669"))
    }

    @Test
    fun otpIgnoresDirhamAmountsButNotWordsEndingInX() {
        assertEquals("640512", SmsClassifier.otp("AED 1500 at LULU. OTP for this purchase is 640512"))
        assertEquals("4821", SmsClassifier.otp("Login code for Dropbox 4821"))
        assertNull(SmsClassifier.otp("Your code will be sent at 10:3045 to card XX4321"))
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
