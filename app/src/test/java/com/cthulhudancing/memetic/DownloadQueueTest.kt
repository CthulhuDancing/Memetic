package com.cthulhudancing.memetic

import com.cthulhudancing.memetic.DownloadQueue.Media
import com.cthulhudancing.memetic.DownloadQueue.Status
import org.junit.Assert.*
import org.junit.Test

class DownloadQueueTest {
    private val q = DownloadQueue()

    @Test fun onlyCanonicalInstagramPostsGetAnExternalAction() {
        val url = "https://www.instagram.com/reel/sample_123/"
        for (reason in listOf("audience:$url", "lookup", "audience:https://www.instagram.com.evil.org/p/a/",
                "audience:${url}?extra=1")) {
            add("shared text")
            q.fail(q.begin()!!, reason, "fallback")
            val result = q.history.first()
            assertEquals(Status.FAILED, result.status)
            assertEquals(if (reason == "audience:$url") url else null, result.instagramUrl)
        }
    }

    private fun add(link: String) {
        q.edit(link)
        q.submit()
    }

    @Test fun sharesAreImmediatelyRunnableWithoutSubmittingAPastedDraft() {
        q.edit("draft")
        val link = "https://x.com/example/status/123"
        q.share(StringBuilder(" $link "))
        val first = q.begin()!!
        assertEquals(link, first.link)
        assertEquals(first.id, q.latestShareId)
        assertEquals("draft", q.text)
        assertTrue(q.waiting.isEmpty())
        assertNull(q.begin())
    }

    @Test fun emptySharesAreIgnoredAndPastesStillNeedSubmit() {
        q.edit("draft")
        q.share(" ")
        q.share(null)
        assertEquals(0L, q.latestShareId)
        assertNull(q.begin())
        q.submit()
        assertEquals("draft", q.begin()!!.link)
    }

    @Test fun consecutiveSharesWhileBusyAreQueuedExactlyOnce() {
        q.share("first")
        val first = q.begin()!!
        q.share("second")
        q.share("third")
        assertNull(q.begin())
        assertEquals(first, q.active)
        assertEquals(listOf("second", "third"), q.waiting.map { it.link })
        q.finish(first, Status.SAVED, "", Media("content://media/external/video/media/1", "video/mp4"))
        assertEquals("second", q.begin()!!.link)
        assertEquals("third", q.waiting.single().link)
    }

    @Test fun onlyOneRunsInSubmissionOrderAndHistoryIsNewestFirst() {
        add("first")
        val first = q.begin()!!
        q.share("second")
        add("third")
        assertNull(q.begin())
        assertEquals(first, q.active)
        q.finish(first, Status.FAILED, "timeout")
        val second = q.begin()!!
        assertEquals("second", second.link)
        q.finish(second, Status.CANCELLED, "")
        val third = q.begin()!!
        assertEquals("third", third.link)
        q.finish(third, Status.SAVED, "Movies/Memetic", Media("content://media/external/video/media/3", "video/mp4"))
        assertEquals(listOf(third, second, first), q.history.map { it.item })
        assertEquals("timeout", q.history.last().detail)
        assertNull(q.begin())
    }

    @Test fun clearingHistoryLeavesActiveWaitingAndDraftsIntact() {
        add("one")
        val first = q.begin()
        add("two")
        add("three")
        q.edit("four")
        q.cancelWaiting(q.waiting.first())
        assertEquals(Status.CANCELLED, q.history.single().status)
        q.clearHistory()
        assertTrue(q.history.isEmpty())
        assertEquals(first, q.active)
        assertEquals("three", q.waiting.single().link)
        assertEquals("four", q.text)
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
        q.finish(item, Status.SAVED, "", Media("content://media/external/video/media/1", "video/mp4"))
        assertTrue(DownloadQueue().history.isEmpty())
    }

    @Test fun repeatedDownloadsKeepTheirOwnLocalMedia() {
        val first = Media("content://media/external/video/media/27", "video/mp4")
        val next = Media("content://media/external/images/media/38", "image/jpeg")
        for (media in listOf(first, next)) {
            add("https://x.com/example/status/123")
            q.finish(q.begin()!!, Status.SAVED, "", media)
        }
        assertEquals(listOf(next, first), q.history.map { it.media })
        q.clearHistory()
        assertTrue(q.history.isEmpty())
    }

    @Test fun onlySuccessfulLocalMediaCanBeOpened() {
        add("https://x.com/example/status/123")
        val item = q.begin()!!
        assertThrows(IllegalArgumentException::class.java) {
            q.finish(item, Status.SAVED, "", Media(item.link, "video/mp4"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            q.finish(item, Status.FAILED, "", Media("content://media/external/video/media/1", "video/mp4"))
        }
        q.finish(item, Status.CANCELLED, "")
        assertNull(q.history.single().media)
    }
}
