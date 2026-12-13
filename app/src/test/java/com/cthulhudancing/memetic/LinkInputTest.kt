package com.cthulhudancing.memetic

import org.junit.Assert.*
import org.junit.Test

class LinkInputTest {
    private val input = LinkInput()

    @Test fun repeatedShareReplacesIdleLinkAndClearsResult() {
        input.share("first")
        assertEquals("first", input.begin())
        input.finish("Saved")
        input.share(StringBuilder(" second "))
        assertEquals("second", input.text)
        assertEquals("", input.message)
        assertFalse(input.busy)
    }

    @Test fun latestShareWaitsAndRequiresManualStart() {
        input.edit("active")
        input.begin()
        input.share("second")
        input.share("third")
        input.share(null)
        input.share("  ")
        assertTrue(input.hasPending)
        assertEquals("active", input.text)
        assertNull(input.begin())
        input.finish("Cancelled")
        assertFalse(input.hasPending)
        assertFalse(input.busy)
        assertTrue(input.message.contains("Cancelled"))
        assertEquals("third", input.begin())
    }

    @Test fun emptySharePreservesDraftAndLongInputIsBounded() {
        input.edit("draft")
        input.share(null)
        assertEquals("draft", input.text)
        input.share("x".repeat(9000))
        assertEquals(8192, input.text.length)
    }
}
