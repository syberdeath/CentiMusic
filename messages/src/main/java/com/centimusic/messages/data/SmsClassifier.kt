package com.centimusic.messages.data

/**
 * Plain-text rules for SMS: finding one-time codes and tidying business sender names.
 * No network, no ML: just patterns that hold for how banks and services word their messages.
 */
object SmsClassifier {

    private val otpWords = Regex(
        "(?i)\\b(otp|one[- ]?time|verification|verify|passcode|pass code|security code|auth(?:entication)? code|login code|code|pin|tac|password)\\b|رمز|كود|کوڈ|कोड|ओटीपी",
    )
    // "is:482913" counts, but not digits that go on from others, as in 10:3045 or 1,500.
    private val codeCandidate = Regex("(?<![\\d/])(?<!\\d[.,:])(\\d{4,8})(?![\\d.,/:]*\\d)")

    /** "482-913" or "482 913", when it isn't a piece of a phone number. */
    private val splitCode = Regex("(?<![\\d/])(?<!\\d[ .,:-])(\\d{3})[ -](\\d{3})(?![ .,/:-]?\\d)")
    private val notACode = Regex(
        "(?i)(?:(?<![a-z])(?:rs\\.?|inr|php|usd|eur|gbp|aed|dhs?\\.?|sar|qar|omr|kwd|bhd|pkr|bdt|lkr|npr|x+|a/c(?: no\\.?)?|ending(?: in)?|card)|[₹₱$€£*])\\s?$",
    )

    /** What comes before the last four digits of a phone number: "123 " or "800-". */
    private val phoneStart = Regex("\\d{3}[ -]$")
    private val prefixedCode = Regex("\\b[A-Z]{1,3}-(\\d{4,8})\\b") // "G-123456"

    /** Business senders use letters ("VM-HDFCBK-S", "GCash") and can't be replied to. */
    fun isBusiness(address: String): Boolean = address.any { it.isLetter() }

    /** "VM-HDFCBK-S" → "HDFCBK". Phone numbers and other names stay as they are. */
    fun prettySender(address: String): String {
        val m = Regex("^[A-Z]{2}-([A-Z0-9]{3,})(?:-[A-Z])?$", RegexOption.IGNORE_CASE).find(address.trim())
        return m?.groupValues?.get(1)?.uppercase() ?: address.trim()
    }

    /** The one-time code in [text], or null. The code must sit in a message that talks about a code. */
    fun otp(text: String): String? {
        val body = plainDigits(text)
        val keyword = otpWords.find(body) ?: return null
        prefixedCode.find(body)?.let { return it.groupValues[1] }
        // Skip amounts ("Rs 5000") and masked account or card numbers ("XX1234", "ending 1234").
        val candidates = (codeCandidate.findAll(body) + splitCode.findAll(body)).filter { m ->
            val before = body.substring(maxOf(0, m.range.first - 10), m.range.first)
            !notACode.containsMatchIn(before) && !(m.value.length == 4 && phoneStart.containsMatchIn(before))
        }
        val k = keyword.range.first
        return candidates.minByOrNull { kotlin.math.abs(it.range.first - k) }?.groupValues?.drop(1)?.joinToString("")
    }

    /** Arabic and Hindi digits as 0-9, one for one, so a code reads the same however it was typed. */
    private fun plainDigits(text: String): String =
        if (text.none { it > '\u007f' && it.isDigit() }) text
        else buildString(text.length) { text.forEach { ch -> append(if (ch.isDigit()) '0' + Character.digit(ch, 10) else ch) } }
}
