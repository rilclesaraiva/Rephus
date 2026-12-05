package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class QuietTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private fun ms(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()
    private val quiet = quietHours(23 * 60, 7 * 60)
    private val task = Task(1, "A", "B", "", 20, 0, emptySet(), pending = true)

    @Test fun startsOneHourAfterBedtime() = assertEquals(Quiet(0, 420), quiet)

    @Test fun repeatsInTheNightWaitForMorning() =
        assertEquals(ms(5, 7), task.copy(nextAt = ms(5, 0, 3)).quieted(quiet, zone).nextAt)

    @Test fun repeatsBeforeQuietHoursStay() =
        assertEquals(ms(4, 23, 58), task.copy(nextAt = ms(4, 23, 58)).quieted(quiet, zone).nextAt)

    @Test fun aTaskSetForTheNightKeepsInsisting() =
        assertEquals(ms(5, 4, 5), task.copy(hour = 4, nextAt = ms(5, 4, 5)).quieted(quiet, zone).nextAt)

    @Test fun quietHoursMayCrossMidnight() =
        assertEquals(ms(5, 7), task.copy(nextAt = ms(4, 23, 30)).quieted(quietHours(22 * 60, 420), zone).nextAt)
}
