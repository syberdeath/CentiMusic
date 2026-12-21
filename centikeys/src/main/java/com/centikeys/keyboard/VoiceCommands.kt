package com.centikeys.keyboard

/** What a spoken phrase means: text to type, or a command. */
sealed interface VoiceResult {
    data class Type(val text: String) : VoiceResult
    data object NewLine : VoiceResult
    data object DeleteThat : VoiceResult
    data object Send : VoiceResult
    data object Stop : VoiceResult
}

/** Turns speech into text or commands; spoken punctuation ("comma", "question mark") becomes marks. */
object VoiceCommands {
    private val commands = mapOf(
        "new line" to VoiceResult.NewLine, "next line" to VoiceResult.NewLine, "enter" to VoiceResult.NewLine,
        "delete that" to VoiceResult.DeleteThat, "undo that" to VoiceResult.DeleteThat, "scratch that" to VoiceResult.DeleteThat,
        "send" to VoiceResult.Send, "send it" to VoiceResult.Send, "send message" to VoiceResult.Send,
        "stop" to VoiceResult.Stop, "stop listening" to VoiceResult.Stop, "cancel" to VoiceResult.Stop,
    )

    private val marks = listOf(
        "question mark" to "?", "exclamation mark" to "!", "exclamation point" to "!", "full stop" to ".",
        "period" to ".", "comma" to ",", "colon" to ":", "semicolon" to ";",
    )

    fun interpret(spoken: String): VoiceResult {
        val clean = spoken.trim()
        commands[clean.lowercase().trimEnd('.', '!')]?.let { return it }
        var text = clean
        for ((word, mark) in marks) text = text.replace(Regex("\\s*\\b$word\\b", RegexOption.IGNORE_CASE), mark)
        return VoiceResult.Type(text)
    }
}
