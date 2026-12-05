package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusTest {
    @Test fun theLastAppThatCameForwardIsOnScreen() =
        assertEquals("b", frontApp(listOf("a" to true, "b" to true, "a" to false)))

    @Test fun watchesBedtimeAndWaking() {
        val quiet = Quiet(0, 7 * 60)
        val woke = Event(1_000, 0, EventType.WOKE)
        assertEquals(Watch.NIGHT, watchNow(23 * 60 + 30, quiet, 100_000_000, listOf(woke)))
        assertEquals(Watch.WAKING, watchNow(6 * 60, quiet, 60_000, listOf(woke)))
        assertEquals(Watch.NONE, watchNow(6 * 60, quiet, 60 * 60_000, listOf(woke)))
        assertEquals(Watch.NONE, watchNow(12 * 60, quiet, 100_000_000, emptyList()))
    }

    @Test fun nothingAfterLeavingIt() = assertNull(frontApp(listOf("a" to true, "a" to false)))
}
