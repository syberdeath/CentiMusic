package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingSpeedTest {
    @Test fun wordsPerMinute() {
        val speed = TypingSpeed()
        // 200 characters over 60 seconds = 40 words per minute.
        for (i in 0 until 200) speed.press(i * 300L)
        assertEquals(40, speed.wpm(60_000L), )
    }

    @Test fun intensityRisesWithFastTyping() {
        val speed = TypingSpeed()
        assertEquals(0f, speed.intensity(0L))
        for (i in 0 until 12) speed.press(1_000L + i * 100L)
        assertTrue(speed.intensity(2_100L) > 0.8f)
        assertEquals(0f, speed.intensity(10_000L))
    }
}
