package com.platinum20.dashboard

import android.provider.CalendarContract.Events
import com.platinum20.dashboard.calendar.PromemoriaMove
import com.platinum20.dashboard.notes.Alert
import com.platinum20.dashboard.notes.Repeat
import com.platinum20.dashboard.notes.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class PromemoriaEventiTest {
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 7)
    private fun at(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()

    @Test
    fun siSpostanoSoloQuelliCheNonSiSpuntano() {
        val todo = TaskItem(1, "Lampadine")
        val timed = TaskItem(2, "Chiamare", dueAt = at(LocalDateTime.of(2026, 12, 8, 10, 0)))
        val birthday = TaskItem.date(3, "Compleanno di Marta", LocalDate.of(1990, 3, 12), yearly = true, zone = zone)
        val daily = timed.copy(id = 4, repeat = Repeat.DAILY)
        val closed = birthday.copy(id = 5, done = true)
        assertEquals(listOf(3L, 4L), PromemoriaMove.toMove(listOf(todo, timed, birthday, daily, closed)).map { it.id })
        // Le date dei Documenti restano: il documento le sposta e le toglie da sé.
        assertEquals(listOf(4L), PromemoriaMove.toMove(listOf(birthday, daily), keep = setOf(3L)).map { it.id })
    }

    @Test
    fun ilCompleannoParteDallAnnoVeroCosìDiceGliAnni() {
        val b = TaskItem.date(3, "Compleanno di Marta", LocalDate.of(1990, 3, 12), yearly = true, zone = zone)
        val v = PromemoriaMove.values(b, 7, today, zone)!!
        assertEquals(LocalDate.of(1990, 3, 12).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), v[Events.DTSTART])
        assertEquals("FREQ=YEARLY", v[Events.RRULE])
        assertEquals("P1D", v[Events.DURATION])
        assertEquals(1, v[Events.ALL_DAY])
        assertEquals("UTC", v[Events.EVENT_TIMEZONE])
        assertNull(v[Events.DTEND])
        assertEquals(7L, v[Events.CALENDAR_ID])
    }

    @Test
    fun unRicorrentePartedallaProssimaVolta() {
        val t = TaskItem(4, "Pillola", dueAt = at(LocalDateTime.of(2026, 10, 1, 8, 0)), repeat = Repeat.DAILY, place = "Casa", notes = "con acqua")
        val v = PromemoriaMove.values(t, 1, today, zone)!!
        assertEquals(at(LocalDateTime.of(2026, 12, 7, 8, 0)), v[Events.DTSTART])
        assertEquals("FREQ=DAILY", v[Events.RRULE])
        assertEquals("P3600S", v[Events.DURATION])
        assertEquals("Casa", v[Events.EVENT_LOCATION])
        assertEquals("con acqua", v[Events.DESCRIPTION])
        assertEquals(zone.id, v[Events.EVENT_TIMEZONE])
    }

    @Test
    fun unaDataSolaTieneIlSuoGiorno() {
        val t = TaskItem.date(6, "Scade la carta", LocalDate.of(2026, 11, 30), zone = zone)
        val v = PromemoriaMove.values(t, 1, today, zone)!!
        val day = LocalDate.of(2026, 11, 30).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals(day, v[Events.DTSTART])
        assertEquals(day + 24 * 3600_000L, v[Events.DTEND])
        assertNull(v[Events.RRULE])
    }

    @Test
    fun gliAvvisiDiventanoMinutiPrima() {
        val timed = TaskItem(1, "x", dueAt = 0L, repeat = Repeat.WEEKLY)
        assertEquals(0, PromemoriaMove.alarmMinutes(timed))
        assertEquals(10, PromemoriaMove.alarmMinutes(timed.copy(alert = Alert.MIN_10)))
        assertEquals(60, PromemoriaMove.alarmMinutes(timed.copy(alert = Alert.HOUR_1)))
        assertEquals(24 * 60, PromemoriaMove.alarmMinutes(timed.copy(alert = Alert.DAY_BEFORE)))
        assertNull(PromemoriaMove.alarmMinutes(timed.copy(alert = Alert.NONE)))
        // Tutto il giorno: il calendario non sa "alle 9 dello stesso giorno", diventa il giorno prima alle 9.
        assertEquals(15 * 60, PromemoriaMove.alarmMinutes(timed.copy(allDay = true)))
    }
}
