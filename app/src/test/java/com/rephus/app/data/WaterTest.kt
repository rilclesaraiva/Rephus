package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WaterTest {
    private val quiet = Quiet(0, 7 * 60) // awake 07:00 to midnight
    private val day = LocalDate.of(2026, 12, 5)

    @Test fun suggestsFromWeight() {
        assertEquals(2450, suggestedWater(70))
        assertEquals(2000, suggestedWater(0))
    }

    @Test fun aHardDayAddsHalfALitre() {
        assertEquals(2500, WaterPlan(true, 0, 2000, day).goalFor(day))
        assertEquals(2000, WaterPlan(true, 0, 2000, day.minusDays(1)).goalFor(day))
    }

    @Test fun reschedulingDoesNotDelayTheCheck() = assertEquals(nextCheck(1, 7_200_000), nextCheck(60 * 60_000L, 7_200_000))

    @Test fun behindOnlyWhileAwake() {
        assertTrue(waterBehind(0, 2000, 12 * 60, quiet))
        assertFalse(waterBehind(1000, 2000, 12 * 60, quiet))
        assertFalse(waterBehind(0, 2000, 3 * 60, quiet))
    }
}
