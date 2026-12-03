package com.centimusic.messages.data

/** Fictional people and conversations so the app has something to show on first launch. */
object SampleData {
    val contacts = listOf(
        Contact("ava", "Ava Lindqvist", "Industrial design · Stockholm"),
        Contact("kofi", "Kofi Mensah", "Sound engineer · Accra"),
        Contact("mira", "Mira Okada", "Type designer · Kyoto"),
        Contact("leo", "Leo Marchetti", "Photographer · Milan"),
        Contact("sana", "Sana Qureshi", "Product · London"),
        Contact("jun", "Jun Park", "Motion · Seoul"),
        Contact("noor", "Noor Haddad", "Architect · Amman"),
        Contact("theo", "Theo Brandt", "Hardware · Berlin"),
    )

    val replies = listOf(
        "Love that. Less, but better.",
        "On it — give me ten minutes.",
        "Ha, exactly what I was thinking.",
        "Can you send the file over?",
        "Sounds good. Talk later ●",
        "Hmm, let me check and get back to you.",
        "Perfect. See you there.",
        "That dot grid is so clean.",
    )

    private const val MIN = 60_000L
    private const val HOUR = 60 * MIN
    private const val DAY = 24 * HOUR

    fun conversations(now: Long): List<Conversation> {
        var id = 1L
        fun me(text: String, ago: Long) = Message(id++, Sender.ME, text, now - ago, Delivery.READ)
        fun them(text: String, ago: Long) = Message(id++, Sender.THEM, text, now - ago)
        fun c(contactId: String) = contacts.first { it.id == contactId }

        return listOf(
            Conversation(
                id = "c-ava", contact = c("ava"), pinned = true, unread = 2,
                messages = listOf(
                    me("Did the prototypes arrive?", 2 * HOUR),
                    them("Yes! The transparent back looks unreal.", 2 * HOUR - 4 * MIN),
                    me("Told you. Glyphs next?", 2 * HOUR - 6 * MIN),
                    them("Testing a new light pattern tonight", 9 * MIN),
                    them("Sending a video in a bit", 8 * MIN),
                ),
            ),
            Conversation(
                id = "c-kofi", contact = c("kofi"), pinned = true,
                messages = listOf(
                    them("The mix is done. Lows are warmer now.", 5 * HOUR),
                    me("Listening on the train, sounds great", 4 * HOUR),
                    them("Monochrome cover art?", 3 * HOUR),
                    me("Always.", 3 * HOUR - MIN),
                ),
            ),
            Conversation(
                id = "c-mira", contact = c("mira"), unread = 1,
                messages = listOf(
                    me("How's the dot-matrix face going?", DAY + 3 * HOUR),
                    them("Lowercase is finally done", DAY + 2 * HOUR),
                    them("Kerning pairs tomorrow. Want an early build?", 40 * MIN),
                ),
            ),
            Conversation(
                id = "c-leo", contact = c("leo"),
                messages = listOf(
                    them("Shot the whole series in black and white", DAY + 6 * HOUR),
                    me("Of course you did", DAY + 5 * HOUR),
                ),
            ),
            Conversation(
                id = "c-sana", contact = c("sana"),
                messages = listOf(
                    them("Launch moved to Thursday.", 3 * DAY),
                    me("Noted. I'll update the deck.", 3 * DAY - 20 * MIN),
                    them("Thank you ●", 3 * DAY - 18 * MIN),
                ),
            ),
            Conversation(
                id = "c-jun", contact = c("jun"),
                messages = listOf(
                    me("That transition is buttery", 6 * DAY),
                    them("120 fps or nothing", 6 * DAY - 2 * MIN),
                ),
            ),
        )
    }
}
