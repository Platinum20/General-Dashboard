package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.parcelLine
import com.platinum20.dashboard.ui.screens.pastDays
import com.platinum20.dashboard.ui.screens.timelineEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** La revisione dell'Agenda sugli screenshot veri (Antonio, 2026-12-01): pacchi, vacanze di più giorni, promemoria fatti. */
class AgendaRevisioneTest {
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 1)
    private val now = today.atTime(12, 0)
    private fun ms(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()
    // Le giornate intere arrivano dal calendario in UTC, a mezzanotte.
    private fun utc(d: LocalDate) = d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test fun parcelStatusOnTheLineBelow() {
        assertEquals("Consegnato", parcelLine(Parcel(1, "Decathlon", deliveredOn = today.minusDays(3)), past = true, today = today))
        assertEquals("In ritardo da ieri", parcelLine(Parcel(2, "Amazon", expected = today.minusDays(1)), past = false, today = today))
        assertEquals("In ritardo da 3 giorni", parcelLine(Parcel(3, "Amazon", expected = today.minusDays(3)), past = false, today = today))
        assertNull(parcelLine(Parcel(4, "Zalando", expected = today), past = false, today = today))
        assertEquals("Senza data di arrivo", parcelLine(Parcel(5, "eBay"), past = false, today = today))
    }

    @Test fun lateParcelIsOrange() {
        val days = dueDays(emptyList(), listOf(Parcel(2, "Amazon", expected = today.minusDays(1)), Parcel(3, "Zalando", expected = today)),
            emptyList(), now = now, zone = zone, withToday = true, endRows = true)
        val rows = timelineEntries(days, today, zone).map { it.first }.filter { it.text.startsWith("Pacco") }
        assertEquals(listOf("Pacco Amazon", "Pacco Zalando"), rows.map { it.text })
        assertEquals(listOf(true, false), rows.map { it.detailUrgent })
    }

    @Test fun holidayHasStartAndEnd() {
        // Dom 6 – mar 8: la fine nel calendario è la mezzanotte di mer 9.
        val holiday = CalendarEvent(8, "Vacanza", utc(today.plusDays(5)), utc(today.plusDays(8)), allDay = true, location = "", color = 0)
        val days = dueDays(emptyList(), emptyList(), listOf(holiday), now = now, zone = zone, withToday = true, endRows = true)
        val rows = timelineEntries(days, today, zone).filter { it.first.text == "Vacanza" }
        assertEquals(listOf(today.plusDays(5), today.plusDays(7)), rows.map { it.second.day })
        assertEquals(listOf("Inizio · 3 giorni", "Fine"), rows.map { it.first.detail })
        assertEquals(listOf(null, null), rows.map { it.first.time })
    }

    @Test fun oneDayAllDayStaysOneRow() {
        val wedding = CalendarEvent(2, "Matrimonio", utc(today), utc(today.plusDays(1)), allDay = true, location = "", color = 0)
        val days = dueDays(emptyList(), emptyList(), listOf(wedding), now = now, zone = zone, withToday = true, endRows = true)
        assertEquals(1, timelineEntries(days, today, zone).count { it.first.text == "Matrimonio" })
    }

    @Test fun doneTaskKeepsItsTime() {
        val past = pastDays(
            tasks = listOf(TaskItem(12, "Bolletta", done = true, dueAt = ms(today.minusDays(3).atTime(9, 0)), doneAt = ms(today.minusDays(3).atTime(10, 0)))),
            parcels = emptyList(), events = emptyList(), now = now, zone = zone,
        )
        val row = timelineEntries(past, today, zone).map { it.first }.single { it.text == "Bolletta" }
        assertEquals("09:00", row.time)
        assertTrue(row.done)
    }
}
