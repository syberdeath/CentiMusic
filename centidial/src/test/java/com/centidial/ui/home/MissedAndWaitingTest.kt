package com.centidial.ui.home

import com.centidial.data.CallKind
import com.centidial.data.RecentCall
import org.junit.Assert.assertEquals
import org.junit.Test

class MissedAndWaitingTest {
    private val now = 1_800_000_000_000L
    private val hour = 3_600_000L
    private fun call(id: Long, number: String, kind: CallKind, hoursAgo: Int) =
        RecentCall(id, number, null, kind, now - hoursAgo * hour, 0, null, 1)

    @Test fun onlyMissedCallsNobodyReturned() {
        val calls = listOf(
            call(1, "+1 555 000 0001", CallKind.Missed, 1),
            call(2, "+1 555 000 0002", CallKind.Outgoing, 2), // Called back.
            call(3, "+15550000002", CallKind.Missed, 3),
            call(4, "+1 555 000 0003", CallKind.Missed, 60), // Too long ago.
            call(5, "", CallKind.Missed, 1), // Private number: nobody to call.
        )
        assertEquals(listOf(1L), missedAndWaiting(calls, now).map { it.id })
    }
}
