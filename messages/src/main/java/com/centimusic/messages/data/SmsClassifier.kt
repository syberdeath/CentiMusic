package com.centimusic.messages.data

/**
 * Plain-text rules for SMS: finding one-time codes and tidying business sender names.
 * No network, no ML: just patterns that hold for how banks and services word their messages.
 */
object SmsClassifier {

    private val otpWords = Regex(
        "(?i)\\b(otp|one[- ]?time|verification|verify|passcode|pass code|security code|auth(?:entication)? code|login code|code|pin|tac|password)\\b",
    )
    private val codeCandidate = Regex("(?<![\\d.,/:])(\\d{4,8})(?![\\d.,/:]*\\d)")
    private val notACode = Regex("(?i)(rs\\.?|inr|₹|₱|\\$|php|usd|eur|€|£|[x*]+|a/c(?: no\\.?)?|ending(?: in)?|card)\\s?$")
    private val prefixedCode = Regex("\\b[A-Z]{1,3}-(\\d{4,8})\\b") // "G-123456"

    /** Business senders use letters ("VM-HDFCBK-S", "GCash") and can't be replied to. */
    fun isBusiness(address: String): Boolean = address.any { it.isLetter() }

    /** "VM-HDFCBK-S" → "HDFCBK". Phone numbers and other names stay as they are. */
    fun prettySender(address: String): String {
        val m = Regex("^[A-Z]{2}-([A-Z0-9]{3,})(?:-[A-Z])?$", RegexOption.IGNORE_CASE).find(address.trim())
        return m?.groupValues?.get(1)?.uppercase() ?: address.trim()
    }

    /** The one-time code in [body], or null. The code must sit in a message that talks about a code. */
    fun otp(body: String): String? {
        prefixedCode.find(body)?.let { if (otpWords.containsMatchIn(body)) return it.groupValues[1] }
        val keyword = otpWords.find(body) ?: return null
        val candidates = codeCandidate.findAll(body).filter { m ->
            // Skip amounts ("Rs 5000") and masked account or card numbers ("XX1234", "ending 1234").
            !notACode.containsMatchIn(body.substring(maxOf(0, m.range.first - 10), m.range.first))
        }.toList()
        if (candidates.isEmpty()) return null
        val k = keyword.range.first
        return candidates.minBy { kotlin.math.abs(it.range.first - k) }.groupValues[1]
    }
}
