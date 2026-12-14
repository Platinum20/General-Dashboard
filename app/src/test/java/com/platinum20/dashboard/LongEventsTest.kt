package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trips
import com.platinum20.dashboard.ui.screens.LongSpan
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.keepJoinsWhole
import com.platinum20.dashboard.ui.screens.pastDays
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
        val entries = timelineEntries(days, LocalDate.of(2026, 7, 19), zone).map { it.first }.filter { it.text == "Reunion" }
        assertEquals(2, entries.size)
        val (start, end) = entries
        assertEquals("08:00", start.time)
        assertNull(start.trip)
        assertEquals("Inizio · 7 d 1 h", start.detail)
        // Niente in mezzo: la linea le unisce.
        assertEquals(LongSpan.START_JOINED, start.span)
        assertEquals("09:00", end.time)
        assertEquals("Fine", end.detail)
        assertEquals(LongSpan.END_JOINED, end.span)
        // Tagliata dopo l'inizio (card in Home): torna lineetta e tratteggio.
        assertEquals(LongSpan.START, listOf(start).keepJoinsWhole().single().span)
    }

    /** Con qualcosa in mezzo: lineetta e tratteggio, non unite. */
    @Test fun somethingInBetweenNotJoined() {
        val dinner = CalendarEvent(9, "Cena", ms(LocalDateTime.of(2026, 7, 22, 21, 0)), ms(LocalDateTime.of(2026, 7, 22, 23, 0)), false, "", 0)
        val days = dueDays(emptyList(), emptyList(), listOf(reunion, dinner), now = LocalDateTime.of(2026, 7, 19, 12, 0), zone = zone, withToday = true, endRows = true)
        val spans = timelineEntries(days, LocalDate.of(2026, 7, 19), zone).mapNotNull { it.first.span }
        assertEquals(listOf(LongSpan.START, LongSpan.END), spans)
    }

    /** In corso: sotto OGGI non compare, l'inizio resta nel suo giorno (passato), la fine nel suo. */
    @Test fun inProgressNotUnderToday() {
        val now = LocalDateTime.of(2026, 7, 22, 12, 0)
        val days = dueDays(emptyList(), emptyList(), listOf(reunion), now = now, zone = zone, withToday = true, endRows = true)
        assertEquals(0, days.first().rows.count { it.event != null })
        assertEquals(1, days.sumOf { d -> d.rows.count { it.endOf } })
        val past = pastDays(emptyList(), emptyList(), listOf(reunion), now = now, zone = zone, withToday = true)
        assertEquals(LocalDate.of(2026, 7, 20), past.single().day)
    }

    @Test fun endedTodayKeepsEndRow() {
        val days = dueDays(emptyList(), emptyList(), listOf(reunion), now = LocalDateTime.of(2026, 7, 27, 12, 0), zone = zone, withToday = true, endRows = true)
        assertEquals(1, days.first().rows.count { it.endOf })
    }

    @Test fun withoutEndRowsByDefault() {
        val days = dueDays(emptyList(), emptyList(), listOf(reunion), now = LocalDateTime.of(2026, 7, 19, 12, 0), zone = zone, withToday = true)
        assertEquals(0, days.sumOf { d -> d.rows.count { it.endOf } })
    }

    @Test fun startLine() {
        assertEquals("Inizio · 7 d 1 h", longEventLine(reunion))
    }
}
