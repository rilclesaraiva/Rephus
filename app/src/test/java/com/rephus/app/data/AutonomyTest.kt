package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutonomyTest {
    private val now = 100 * DAY_MS

    private fun decisions(kind: String, approved: Int, rejected: Int, at: Long = now - DAY_MS) =
        List(approved) { Decision(kind, "approved", at) } + List(rejected) { Decision(kind, "rejected", at) }

    @Test fun tenDecisionsAndNinetyPercentOffers() {
        val t = tally(decisions("move", 9, 1), "move", 0, now)
        assertEquals(10, t.total)
        assertTrue(eligible(t, "move"))
    }

    @Test fun nineDecisionsIsNotEnough() = assertFalse(eligible(tally(decisions("move", 9, 0), "move", 0, now), "move"))

    @Test fun eightyPercentIsNotEnough() = assertFalse(eligible(tally(decisions("step", 8, 2), "step", 0, now), "step"))

    @Test fun createIsNeverEligible() = assertFalse(eligible(tally(decisions("create", 20, 0), "create", 0, now), "create"))

    @Test fun oldDecisionsFallOutOfTheWindow() {
        val old = decisions("move", 10, 0, now - 61 * DAY_MS)
        assertEquals(0, tally(old, "move", 0, now).total)
    }

    @Test fun countingRestartsAfterASuspension() {
        val list = decisions("move", 10, 0, now - 5 * DAY_MS)
        assertEquals(0, tally(list, "move", now - DAY_MS, now).total)
    }

    @Test fun otherKindsDoNotMix() = assertEquals(0, tally(decisions("step", 12, 0), "move", 0, now).total)

    @Test fun twoUndosInFourteenDaysSuspend() {
        assertTrue(shouldSuspend(listOf(now - 10 * DAY_MS, now), now))
        assertFalse(shouldSuspend(listOf(now - 15 * DAY_MS, now), now))
        assertFalse(shouldSuspend(listOf(now), now))
    }
}
