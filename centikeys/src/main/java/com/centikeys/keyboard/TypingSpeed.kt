package com.centikeys.keyboard

/**
 * Typing speed from recent key presses: words per minute (5 characters = 1 word) over the last
 * minute, and a 0..1 "intensity" from the last couple of seconds for the Glyph light.
 */
class TypingSpeed(private val windowMs: Long = 60_000L) {
    private val presses = ArrayDeque<Long>()

    fun press(nowMs: Long) {
        presses.addLast(nowMs)
        trim(nowMs)
    }

    fun wpm(nowMs: Long): Int {
        trim(nowMs)
        if (presses.size < 2) return 0
        val spanMs = (nowMs - presses.first()).coerceAtLeast(10_000L)
        return ((presses.size / 5f) / (spanMs / 60_000f)).toInt().coerceIn(0, 300)
    }

    /** 0 when idle, 1 at about 8 key presses per second. */
    fun intensity(nowMs: Long): Float {
        val recent = presses.count { nowMs - it <= 1_500L }
        return (recent / 1.5f / 8f).coerceIn(0f, 1f)
    }

    private fun trim(nowMs: Long) {
        while (presses.isNotEmpty() && nowMs - presses.first() > windowMs) presses.removeFirst()
    }
}
