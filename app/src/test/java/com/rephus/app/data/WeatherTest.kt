package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class WeatherTest {
    private val body = """{"hourly":{"time":["2026-12-05T14:00","2026-12-05T15:00","2026-12-05T16:00","2026-12-05T17:00"],
        "precipitation_probability":[90,20,70,95]},"daily":{"time":["2026-12-05"],"temperature_2m_max":[31.4]}}"""

    @Test fun takesTheDepartureHourAndTheNext() =
        assertEquals(Forecast(70, 31.4), forecastFromJson(body, LocalDateTime.of(2026, 12, 5, 15, 30)))

    @Test fun noHoursNoForecast() = assertNull(forecastFromJson(body, LocalDateTime.of(2026, 12, 9, 15, 0)))

    @Test fun onlyNearDeparturesAreChecked() {
        val task = Task(1, "A", "B", "", 8, 0, emptySet(), nextAt = 3_600_000, area = "commute")
        assertEquals(listOf(task), upcomingDepartures(listOf(task, task.copy(area = "home"), task.copy(early = 1), task.copy(nextAt = 20_000_000)), 0))
    }

    @Test fun readsTheFirstCity() {
        val json = """{"results":[{"name":"Recife","admin1":"Pernambuco","country_code":"BR","latitude":-8.05,"longitude":-34.9}]}"""
        assertEquals(City("Recife, Pernambuco, BR", -8.05, -34.9), cityFromJson(json))
        assertNull(cityFromJson("{}"))
    }
}
