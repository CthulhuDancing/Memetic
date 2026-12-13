package com.cthulhudancing.memetic

import com.cthulhudancing.memetic.DownloadQueue.Status
import org.junit.Assert.*
import org.junit.Test

class DownloadQueueTest {
    private val q = DownloadQueue()

    private fun add(link: String) {
        q.edit(link)
        q.submit()
    }

    @Test fun sharesNeverOverwriteOneAnotherOrAPastedDraft() {
        q.edit("draft")
        q.share("first")
        q.share(StringBuilder(" second "))
        q.share(" ")
        q.share(null)
        assertEquals(listOf("second", "first"), q.ready.map { it.link })
        assertEquals("draft", q.text)
        assertNull(q.begin())
        val item = q.ready.last()
        q.confirm(item)
        q.confirm(item)
        assertEquals(item, q.begin())
        assertTrue(q.waiting.isEmpty())
        q.dismiss(q.ready.single())
        assertTrue(q.ready.isEmpty())
    }

    @Test fun onlyOneRunsInConfirmationOrderAndHistoryIsNewestFirst() {
        add("first")
        val first = q.begin()!!
        q.share("second")
        q.confirm(q.ready.single())
        add("third")
        assertNull(q.begin())
        assertEquals(first, q.active)
        q.finish(first, Status.FAILED, "timeout")
        val second = q.begin()!!
        assertEquals("second", second.link)
        q.finish(second, Status.CANCELLED, "")
        val third = q.begin()!!
        assertEquals("third", third.link)
        q.finish(third, Status.SAVED, "Movies/Memetic")
        assertEquals(listOf(third, second, first), q.history.map { it.item })
        assertEquals("timeout", q.history.last().detail)
        assertNull(q.begin())
    }

    @Test fun clearingHistoryLeavesActiveWaitingAndDraftsIntact() {
        add("one")
        val first = q.begin()
        add("two")
        add("three")
        q.share("four")
        q.cancelWaiting(q.waiting.first())
        assertEquals(Status.CANCELLED, q.history.single().status)
        q.clearHistory()
        assertTrue(q.history.isEmpty())
        assertEquals(first, q.active)
        assertEquals("three", q.waiting.single().link)
        assertEquals("four", q.ready.single().link)
    }

    @Test fun retryAppendsOnceAndRepeatedUrlsHaveIndependentIds() {
        add("same")
        add("same")
        val first = q.begin()!!
        q.finish(first, Status.FAILED, "error")
        val failed = q.history.single()
        q.retry(failed)
        q.retry(failed)
        assertTrue(q.history.isEmpty())
        assertEquals(2, q.waiting.size)
        assertNotEquals(first.id, q.begin()!!.id)
        assertEquals(first, q.waiting.single())
    }

    @Test fun newSessionStartsEmptyAndInputIsBounded() {
        add(" ")
        assertNull(q.begin())
        add("x".repeat(9000))
        val item = q.begin()!!
        assertEquals(8192, item.link.length)
        q.finish(item, Status.SAVED, "")
        assertTrue(DownloadQueue().history.isEmpty())
    }
}
