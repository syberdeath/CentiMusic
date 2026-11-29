package com.centikeys.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiDataTest {
    @Test fun categoriesAreFilledAndHaveNoDuplicates() {
        assertTrue(EmojiData.categories.size >= 8)
        EmojiData.categories.forEach { c ->
            assertTrue(c.name, c.emojis.size >= 20)
            assertEquals(c.name, c.emojis.size, c.emojis.toSet().size)
            assertTrue(c.name, c.emojis.none { it.isBlank() })
        }
    }

    @Test fun recentsMoveToFrontWithoutDuplicatesAndAreCapped() {
        var recent = emptyList<String>()
        recent = EmojiData.addRecent(recent, "😀")
        recent = EmojiData.addRecent(recent, "👍")
        recent = EmojiData.addRecent(recent, "😀")
        assertEquals(listOf("😀", "👍"), recent)
        repeat(50) { recent = EmojiData.addRecent(recent, "x$it") }
        assertEquals(EmojiData.MAX_RECENT, recent.size)
        assertEquals("x49", recent.first())
    }
}
