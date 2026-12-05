package com.rephus.app.data

import java.time.LocalDate

data class Week(val starts: Int, val finishes: Int, val good: Int, val postponed: Int, val daysOpened: Int)

/** The 7 days ending on [end]. */
fun week(events: List<Event>, end: LocalDate): Week {
    val days = events.filter { val day = it.local.toLocalDate(); !day.isAfter(end) && day.isAfter(end.minusDays(7)) }
    fun count(type: EventType) = days.count { it.type == type }
    return Week(
        count(EventType.START), count(EventType.FINISH),
        days.count { it.type == EventType.FINISH && it.value == "good" }, count(EventType.POSTPONE),
        days.filter { it.type == EventType.OPEN }.map { it.local.toLocalDate() }.distinct().size,
    )
}

/** Money logged as delivery spending, in cents, from [from] on. */
fun spentSince(events: List<Event>, from: LocalDate): Long =
    events.filter { it.type == EventType.SPEND && !it.local.toLocalDate().isBefore(from) }
        .sumOf { it.value.toLongOrNull() ?: 0 }

/** "12", "12.5" or "12,50" to cents; null when it is not an amount. */
fun parseCents(text: String): Long? =
    text.trim().replace(',', '.').toBigDecimalOrNull()
        ?.takeIf { it.signum() > 0 && it.scale() <= 2 && it < 1_000_000.toBigDecimal() }
        ?.movePointRight(2)?.toLong()
