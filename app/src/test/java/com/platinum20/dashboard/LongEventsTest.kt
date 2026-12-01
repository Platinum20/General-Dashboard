package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trips
import com.platinum20.dashboard.ui.screens.LongSpan
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.longEventLine
import com.platinum20.dashboard.ui.screens.timelineEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Eventi di più giorni (Antonio, 2026-12-01): durata in giorni, riga «Fine» a parte, «dal …» se è già iniziato. */
class LongEventsTest {
    private val zone = ZoneId.of("Europe/Rome")
    private fun ms(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()
    private val reunion = CalendarEvent(1, "Reunion", ms(LocalDateTime.of(2026, 7, 20, 8, 0)), ms(LocalDateTime.of(2026, 7, 27, 9, 0)), false, "", 0)

    @Test fun durationInDays() {
        assertEquals("7 d 1 h", Trips.duration(reunion.begin, reunion.end))
        assertEquals("2 d", Trips.duration(0, 48 * 3_600_000L))
        assertEquals("23 h", Trips.duration(0, 23 * 3_600_000L))
    }

    @Test fun futureHasStartAndEndRows() {
        val days = dueDays(emptyList(), emptyList(), listOf(reunion), now = LocalDateTime.of(2026, 7, 19, 12, 0), zone = zone, withToday = true, endRows = true)
        val entries = timelineEntries(days, LocalDate.of(2026, 7, 19), zone).map { it.first }
        val start = entries.single { it.text == "Reunion" }
        assertEquals("08:00", start.time)
        assertNull(start.trip)
        assertEquals("7 d 1 h · fino a lun 27 alle 09:00", start.detail)
        val end = entries.single { it.text == "Fine · Reunion" }
        assertEquals("09:00", end.time)
        assertEquals(LongSpan.START, start.span)
        assertEquals(LongSpan.END, end.span)
    }

    @Test fun inProgressSaysSince() {
        val days = dueDays(emptyList(), emptyList(), listOf(reunion), now = LocalDateTime.of(2026, 7, 22, 12, 0), zone = zone, withToday = true, endRows = true)
        val start = timelineEntries(days, LocalDate.of(2026, 7, 22), zone).map { it.first }.single { it.text == "Reunion" }
        assertNull(start.time)
        assertEquals(LongSpan.MIDDLE, start.span)
        assertEquals("dal lun 20 · fino a lun 27 alle 09:00", start.detail)
    }

    @Test fun endedTodayKeepsEndRow() {
        val days = dueDays(emptyList(), emptyList(), listOf(reunion), now = LocalDateTime.of(2026, 7, 27, 12, 0), zone = zone, withToday = true, endRows = true)
        assertEquals(1, days.first().rows.count { it.endOf })
    }

    @Test fun widgetsWithoutEndRows() {
        val days = dueDays(emptyList(), emptyList(), listOf(reunion), now = LocalDateTime.of(2026, 7, 19, 12, 0), zone = zone, withToday = true)
        assertEquals(0, days.sumOf { d -> d.rows.count { it.endOf } })
    }

    @Test fun startLine() {
        assertEquals("7 d 1 h · fino a lun 27 alle 09:00", longEventLine(reunion, LocalDate.of(2026, 7, 20), LocalDate.of(2026, 7, 19), zone))
    }
}
