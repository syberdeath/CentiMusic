package com.centimusic.messages.data

/**
 * Plain-text rules for what an SMS is: a one-time code, a bank transaction alert, or a person.
 * No network, no ML: just patterns that hold for how banks and services word their messages.
 */
object SmsClassifier {

    enum class Category { PERSONAL, CODE, BANK, OTHER }

    data class Transaction(val amount: String, val debit: Boolean)

    private val otpWords = Regex(
        "(?i)\\b(otp|one[- ]?time|verification|verify|passcode|pass code|security code|auth(?:entication)? code|login code|code|pin|tac|password)\\b",
    )
    private val codeCandidate = Regex("(?<![\\d.,/:])(\\d{4,8})(?![\\d.,/:]*\\d)")
    private val notACode = Regex("(?i)(rs\\.?|inr|₹|₱|\\$|php|usd|eur|€|£|[x*]+|a/c(?: no\\.?)?|ending(?: in)?|card)\\s?$")
    private val prefixedCode = Regex("\\b[A-Z]{1,3}-(\\d{4,8})\\b") // "G-123456"

    private val currency = Regex(
        "(?i)(?<![a-z])(rs\\.?|inr|₹|php|₱|usd|\\$|eur|€|gbp|£|aed|sgd|myr|rm|idr|rp)\\s?([\\d,]+(?:\\.\\d{1,2})?)",
    )
    private val debitWords = Regex("(?i)\\b(debited|debit|spent|withdrawn|withdrawal|paid|sent|purchase|deducted|charged|dr)\\b")
    private val creditWords = Regex("(?i)\\b(credited|credit|received|deposited|refund(?:ed)?|cr)\\b")
    private val bankWords = Regex("(?i)\\b(a/c|acct|account|bank|upi|imps|neft|rtgs|balance|bal|card|txn|transaction|wallet|gcash|maya)\\b")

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

    /** A debit/credit alert with its amount, e.g. "₹2,500.00" debited, or null. */
    fun transaction(body: String): Transaction? {
        val amount = currency.find(body) ?: return null
        val debit = debitWords.find(body)
        val credit = creditWords.find(body)
        if (debit == null && credit == null) return null
        val isDebit = when {
            debit == null -> false
            credit == null -> true
            else -> debit.range.first < credit.range.first
        }
        val symbol = when (amount.groupValues[1].lowercase().trimEnd('.')) {
            "rs", "inr", "₹" -> "₹"
            "php", "₱" -> "₱"
            "usd", "$" -> "$"
            "eur", "€" -> "€"
            "gbp", "£" -> "£"
            else -> amount.groupValues[1].uppercase() + " "
        }
        return Transaction(symbol + amount.groupValues[2], isDebit)
    }

    fun category(address: String, body: String): Category = when {
        otp(body) != null -> Category.CODE
        transaction(body) != null || (isBusiness(address) && bankWords.containsMatchIn(body)) -> Category.BANK
        isBusiness(address) -> Category.OTHER
        else -> Category.PERSONAL
    }
}
