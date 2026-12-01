package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.ui.screens.trainPageRows
import com.platinum20.dashboard.ui.screens.tripStops
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** La pagina del treno senza la linea: da dove a dove e il biglietto, niente perso (Antonio, A, 2026-12-01). */
class TrainPageRowsTest {
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 1)
    private fun at(d: Long, h: Int, m: Int = 0) = today.plusDays(d).atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private fun rows(trip: Trip, from: Long = at(1, 13, 55), to: Long = at(1, 17)): List<String> {
        val ev = CalendarEvent(5, "Treno", from, to, false, "", 0, trip = trip)
        return trainPageRows(tripStops(ev, today, zone, labels = true, live = null)!!, trip)
    }

    @Test
    fun routeAndTicket() = assertEquals(
        listOf("Bari Centrale → Pescara Centrale", "Intercity 614 · Carrozza 7 · Posto 2D"),
        rows(Trip("Bari Centrale", "Pescara Centrale", "Intercity 614", "7", "2D")),
    )

    @Test
    fun changeAndNextDayStayOnTheRoute() {
        val r = rows(Trip("Lecce", "Milano Centrale", "Frecciarossa 9804", via = listOf("Bari Centrale")), at(1, 22), at(2, 7))
        assertEquals("Lecce → Milano Centrale · Gio 3 · cambio a Bari Centrale", r.first())
    }

    @Test
    fun unknownStart() = assertEquals("Per Pescara Centrale", rows(Trip(null, "Pescara Centrale", null)).first())
}
