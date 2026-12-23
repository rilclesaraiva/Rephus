package com.rephus.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DayNoticesTest {
    private val today = LocalDate.of(2026, 12, 23)
    private val yesterday = today.minusDays(1)

    @Test fun planInTheMorningOnce() {
        assertEquals(Notice.PLAN, noticeDue(9 * 60, true, true, yesterday, null, today))
        assertNull(noticeDue(9 * 60, true, true, today, null, today))
    }

    @Test fun summaryAtNightOnce() {
        assertEquals(Notice.SUMMARY, noticeDue(21 * 60 + 15, true, true, today, yesterday, today))
        assertNull(noticeDue(21 * 60 + 15, true, true, today, today, today))
    }

    @Test fun nothingOffHoursOrSwitchedOff() {
        assertNull(noticeDue(3 * 60, true, true, null, null, today))
        assertNull(noticeDue(13 * 60, true, true, null, null, today))
        assertNull(noticeDue(9 * 60, false, true, null, null, today))
        assertNull(noticeDue(22 * 60, true, false, null, null, today))
        assertNull(noticeDue(23 * 60 + 40, true, true, null, null, today))
    }
}
