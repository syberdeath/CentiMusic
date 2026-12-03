package com.centimusic.messages.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatRepositoryTest {
    private fun TestScope.repo() = ChatRepository(
        scope = backgroundScope,
        clock = { 1_000_000_000L + testScheduler.currentTime },
    )

    @Test
    fun pinnedComeFirstThenMostRecent() = runTest {
        val list = repo().conversations.value
        val pinned = list.takeWhile { it.pinned }
        assertTrue(pinned.isNotEmpty())
        assertTrue(list.drop(pinned.size).none { it.pinned })
        val rest = list.drop(pinned.size).map { it.lastActivity }
        assertEquals(rest.sortedDescending(), rest)
    }

    @Test
    fun sendWalksThroughDeliveryAndGetsAReply() = runTest {
        val repo = repo()
        repo.open("c-leo")
        repo.send("c-leo", "  hello  ")
        val sent = repo.conversation("c-leo")!!.last!!
        assertEquals("hello", sent.text)
        assertEquals(Sender.ME, sent.sender)
        assertEquals(Delivery.SENT, sent.delivery)

        testScheduler.advanceTimeBy(500)
        assertEquals(Delivery.DELIVERED, repo.conversation("c-leo")!!.messages.first { it.id == sent.id }.delivery)

        testScheduler.advanceTimeBy(1_300)
        val mid = repo.conversation("c-leo")!!
        assertEquals(Delivery.READ, mid.messages.first { it.id == sent.id }.delivery)
        assertTrue(mid.typing)

        advanceUntilIdle()
        val done = repo.conversation("c-leo")!!
        assertFalse(done.typing)
        assertEquals(Sender.THEM, done.last!!.sender)
        assertEquals(0, done.unread) // the chat is open
        assertEquals("c-leo", repo.conversations.value.first { !it.pinned }.id) // moved to the top
    }

    @Test
    fun replyToAClosedChatCountsAsUnread() = runTest {
        val repo = repo()
        repo.send("c-jun", "ping")
        advanceUntilIdle()
        assertEquals(1, repo.conversation("c-jun")!!.unread)
        repo.open("c-jun")
        assertEquals(0, repo.conversation("c-jun")!!.unread)
    }

    @Test
    fun blankMessagesAreIgnored() = runTest {
        val repo = repo()
        val before = repo.conversation("c-leo")!!.messages.size
        repo.send("c-leo", "   ")
        assertEquals(before, repo.conversation("c-leo")!!.messages.size)
    }

    @Test
    fun conversationWithReusesOrCreates() = runTest {
        val repo = repo()
        assertEquals("c-ava", repo.conversationWith("ava"))
        val created = repo.conversationWith("theo")
        assertNotNull(created)
        assertTrue(repo.conversation(created!!)!!.messages.isEmpty())
        assertEquals(created, repo.conversationWith("theo"))
    }

    @Test
    fun pinAndDelete() = runTest {
        val repo = repo()
        repo.togglePin("c-jun")
        assertTrue(repo.conversation("c-jun")!!.pinned)
        repo.delete("c-jun")
        assertEquals(null, repo.conversation("c-jun"))
    }
}
