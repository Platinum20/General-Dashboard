package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.parcelLine
import com.platinum20.dashboard.ui.screens.pastDays
import com.platinum20.dashboard.ui.screens.timelineEntries
import com.platinum20.dashboard.ui.screens.looseItems
import com.platinum20.dashboard.ui.screens.todoWhen
import com.platinum20.dashboard.ui.screens.withoutLoose
import com.platinum20.dashboard.notes.Repeat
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
    init { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Rome")) }
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 1)
    private val now = today.atTime(12, 0)
    private fun ms(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()
    // Le giornate intere arrivano dal calendario in UTC, a mezzanotte.
    private fun utc(d: LocalDate) = d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test fun parcelStatusOnTheLineBelow() {
        assertEquals("Consegnato", parcelLine(Parcel(1, "Decathlon", deliveredOn = today.minusDays(3)), past = true, today = today))
        assertEquals("Problema · in ritardo da ieri", parcelLine(Parcel(2, "Amazon", expected = today.minusDays(1)), past = false, today = today))
        assertEquals("Problema · in ritardo da 3 giorni", parcelLine(Parcel(3, "Amazon", expected = today.minusDays(3)), past = false, today = today))
        assertEquals("In consegna oggi", parcelLine(Parcel(4, "Zalando", expected = today), past = false, today = today))
        assertEquals("In viaggio · senza data di arrivo", parcelLine(Parcel(5, "eBay"), past = false, today = today))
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

    @Test fun datedTodoStaysInDaFare() {
        val call = TaskItem(10, "Chiamare", dueAt = ms(today.atTime(18, 0)))
        val tyre = TaskItem(14, "Tagliando", dueAt = ms(today.plusDays(3).atTime(10, 0)))
        val milk = TaskItem(15, "Latte")
        val birthday = TaskItem(11, "Compleanno", dueAt = ms(today.plusDays(3).atStartOfDay()), allDay = true, repeat = Repeat.YEARLY)
        val days = dueDays(listOf(milk, tyre, call, birthday), emptyList(), emptyList(), now = now, zone = zone, withToday = true, endRows = true)
        // Nell'Agenda solo il compleanno.
        assertEquals(listOf("Compleanno"), days.withoutLoose().flatMap { it.rows }.mapNotNull { it.task?.text })
        // In Da fare prima quelle con la data, dalla più vicina, con il giorno e l'ora sotto.
        val loose = looseItems(days, emptyList(), today)
        assertEquals(listOf("Chiamare", "Tagliando", "Latte"), loose.map { it.title })
        assertEquals(listOf("Oggi alle 18:00", "Ven 4 alle 10:00", null), loose.map { it.line })
    }

    @Test fun lateTodoIsOrange() {
        val bill = TaskItem(12, "Bolletta", dueAt = ms(today.minusDays(1).atTime(9, 0)))
        val days = dueDays(listOf(bill), emptyList(), emptyList(), now = now, zone = zone, withToday = true)
        val item = looseItems(days, emptyList(), today).single()
        assertEquals("Ieri alle 09:00", item.line)
        assertTrue(item.urgent)
        // E nel passato dell'Agenda non c'è più.
        assertTrue(pastDays(listOf(bill), emptyList(), emptyList(), now = now, zone = zone, withToday = true).withoutLoose().isEmpty())
    }

    @Test fun whenLine() = assertEquals("Domani alle 07:05", todoWhen(ms(today.plusDays(1).atTime(7, 5)), today, zone))
}
