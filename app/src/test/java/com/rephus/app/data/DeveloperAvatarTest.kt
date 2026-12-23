package com.rephus.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperAvatarTest {
    private val day = 24L * 60 * 60 * 1000

    @Test fun neverAskedMeansAsk() = assertTrue(shouldRefreshAvatar(1_000, 0, true))

    @Test fun withAPhotoItWaitsAWeek() {
        assertFalse(shouldRefreshAvatar(3 * day + 5_000, 5_000, true))
        assertTrue(shouldRefreshAvatar(7 * day + 5_000, 5_000, true))
    }

    @Test fun withoutAPhotoItRetriesAfterTenMinutes() {
        assertFalse(shouldRefreshAvatar(5_000 + 9 * 60_000, 5_000, false))
        assertTrue(shouldRefreshAvatar(5_000 + 10 * 60_000, 5_000, false))
    }

    @Test fun aClockSetBackAsksAgain() = assertTrue(shouldRefreshAvatar(1_000, 9_000, true))
}
