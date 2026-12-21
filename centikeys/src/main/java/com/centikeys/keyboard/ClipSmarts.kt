package com.centikeys.keyboard

/** Something useful spotted in copied text, offered as a one-tap chip. */
sealed interface ClipAction {
    val label: String

    /** A one-time code: paste just the digits. */
    data class Code(val code: String) : ClipAction {
        override val label get() = "Paste code $code"
    }
    data class Link(val url: String) : ClipAction {
        override val label get() = "Open link"
    }
    data class Phone(val number: String) : ClipAction {
        override val label get() = "Call $number"
    }
    data class Email(val address: String) : ClipAction {
        override val label get() = "Email $address"
    }
}

/** Plain-Kotlin detection of codes, links, phone numbers and email addresses in copied text. */
object ClipSmarts {
    private val link = Regex("""\b(?:https?://|www\.)[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val email = Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""")
    private val phone = Regex("""(?<![\w])(\+?\d[\d \-()]{6,}\d)(?![\w])""")
    private val code = Regex("""(?<![\d])(\d{4,8})(?![\d])""")
    private val codeWords = Regex("""\b(code|otp|pin|verification|verify|passcode|one[- ]time)\b""", RegexOption.IGNORE_CASE)

    /** Up to three actions for [text], most useful first. */
    fun detect(text: String): List<ClipAction> {
        if (text.isBlank() || text.length > 2000) return emptyList()
        val actions = mutableListOf<ClipAction>()
        // A short code in a message that talks about codes, or a clip that is only the code.
        val trimmed = text.trim()
        val codeMatch = code.find(trimmed)
        if (codeMatch != null && (codeWords.containsMatchIn(trimmed) || trimmed == codeMatch.value)) {
            actions += ClipAction.Code(codeMatch.groupValues[1])
        }
        link.find(text)?.let { m ->
            val url = m.value.trimEnd('.', ',', ')', '!', '?')
            actions += ClipAction.Link(if (url.startsWith("www.", ignoreCase = true)) "https://$url" else url)
        }
        email.find(text)?.let { actions += ClipAction.Email(it.value) }
        if (actions.none { it is ClipAction.Code }) {
            phone.find(text)?.let { m ->
                val digits = m.groupValues[1].filter { it.isDigit() }
                if (digits.length in 7..15) actions += ClipAction.Phone(m.groupValues[1].trim())
            }
        }
        return actions.distinct().take(3)
    }
}
