package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.ui.screens.DetailMarks
import com.platinum20.dashboard.ui.screens.ItemKind
import com.platinum20.dashboard.ui.screens.LineKind
import com.platinum20.dashboard.ui.screens.itemDetail
import com.platinum20.dashboard.ui.screens.trainPageRows
import com.platinum20.dashboard.ui.screens.tripStops
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Pagine di dettaglio e bolle (versione 2 delle scelte del 1 dicembre 2026). */
class DettagliV2Test {
    @Test
    fun laFrecciaDiceDoveTorna() {
        assertEquals("Agenda", DetailMarks.backLabel(Routes.NOTES))
        assertEquals("Home", DetailMarks.backLabel(Routes.HOME))
        assertEquals("Cerca", DetailMarks.backLabel(Routes.SEARCH_PATTERN))
        assertEquals("Nota", DetailMarks.backLabel(Routes.NOTE_EDIT))
        assertEquals("Evento", DetailMarks.backLabel(Routes.CALENDAR_EVENT))
        assertNull(DetailMarks.backLabel(null))
        assertEquals("Player", DetailMarks.backLabel(Routes.PLAYER))
        assertEquals("Coda", DetailMarks.backLabel(Routes.QUEUE))
        // Ogni pagina ha un nome: anche le pagine della musica, le impostazioni e la modifica.
        assertEquals("Notifiche", DetailMarks.backLabel(Routes.SETTINGS_PAGE) { if (it == "page") "ALERTS" else null })
        assertEquals("Impostazioni", DetailMarks.backLabel(Routes.SETTINGS_PAGE))
        assertEquals("Lo Zoo di 105", DetailMarks.backLabel(Routes.YOUTUBE_CHANNEL) { if (it == "title") "Lo Zoo di 105" else null })
        assertEquals("Canale", DetailMarks.backLabel(Routes.YOUTUBE_CHANNEL))
        assertEquals("Luogo", DetailMarks.backLabel(Routes.WEATHER_PLACE))
        assertEquals("Meteo", DetailMarks.backLabel(Routes.WEATHER))
        assertEquals("Posta", DetailMarks.backLabel(Routes.MAIL))
        assertEquals("Radio", DetailMarks.backLabel(Routes.RADIO))
        assertEquals("#viaggi", DetailMarks.backLabel(Routes.TAG) { if (it == "name") "viaggi" else null })
        val long = DetailMarks.backLabel(Routes.YOUTUBE_PLAYLIST) { if (it == "title") "Una playlist con un nome molto lungo davvero" else null }!!
        assertEquals(true, long.length <= DetailMarks.BACK_MAX && long.endsWith("…"))
    }

    @Test
    fun eliminaDiceCosaPortaVia() {
        assertEquals("Elimina anche 3 foto e un vocale", DetailMarks.alsoLine(3, 1))
        assertEquals("Elimina anche una foto", DetailMarks.alsoLine(1, 0))
        assertEquals("Elimina anche 2 vocali", DetailMarks.alsoLine(0, 2))
        assertNull(DetailMarks.alsoLine(0, 0))
        assertEquals(2, DetailMarks.audioCount("ciao\n[▶ vocale](audio:a.m4a)\n[▶ vocale](audio:b.m4a)"))
    }

    @Test
    fun daDoveVieneUnEvento() {
        assertEquals("Treno · Google", DetailMarks.eventMeta("Treno", "com.google", "antonio@x"))
        assertEquals("Evento · Sul telefono", DetailMarks.eventMeta("Evento", "LOCAL", "Mio"))
        assertEquals("Evento · Lavoro", DetailMarks.eventMeta("Evento", "org.altro", "Lavoro"))
        assertEquals("Evento", DetailMarks.eventMeta("Evento", "", ""))
    }

    @Test
    fun ilLuogoVaInMaps() {
        assertTrue(DetailMarks.isPlace("Via Sparano 20, Bari"))
        assertFalse(DetailMarks.isPlace("https://meet.google.com/abc"))
        assertFalse(DetailMarks.isPlace("  "))
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=Via+Sparano+20%2C+Bari",
            DetailMarks.directionsUrl(" Via Sparano 20, Bari "),
        )
    }

    @Test
    fun ilRegionaleSenzaPosto() {
        val zone = ZoneId.of("Europe/Rome")
        val today = LocalDate.of(2026, 12, 1)
        val from = today.plusDays(1).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        val trip = Trip("Bari Centrale", "Foggia", "Regionale 4521")
        val ev = CalendarEvent(5, "Treno", from, from + 7_200_000, false, "", 0, trip = trip)
        val rows = trainPageRows(tripStops(ev, today, zone, labels = true, live = null)!!, trip)
        assertTrue(rows.joinToString(), rows.any { it.endsWith("· senza posto") })
        assertFalse(DetailMarks.unreserved(Trip("Bari Centrale", "Roma Termini", "Frecciarossa 9542")))
        assertFalse(DetailMarks.unreserved(Trip("Bari Centrale", "Foggia", "Regionale 4521", "3", "12")))
    }

    @Test
    fun ilPaccoDaRitirareSullaPagina() {
        val now = LocalDateTime.of(2026, 12, 1, 10, 0)
        val data = NotesData(
            parcels = listOf(
                Parcel(1, "Scarpe", "JJD0001234567", pickup = "Locker Via Roma"),
                Parcel(2, "Cuffie", expected = LocalDate.of(2026, 12, 3), window = "fra le 14 e le 16"),
                Parcel(3, "Giacca", expected = LocalDate.of(2026, 12, 4), returning = true),
            ),
        )
        val shoes = itemDetail(data, ItemKind.PARCEL, 1, now)!!
        // Ogni cosa una volta (giro 2, 4): il punto di ritiro al posto della data, "Da ritirare" solo nello stato.
        assertEquals("Locker Via Roma", shoes.lines.first { it.kind == LineKind.WHEN }.text)
        assertFalse(shoes.lines.any { it.kind == LineKind.PLACE })
        assertEquals("Da ritirare · DHL", shoes.lines.first { it.kind == LineKind.STATUS }.text)
        val phones = itemDetail(data, ItemKind.PARCEL, 2, now)!!
        assertTrue(phones.lines.first { it.kind == LineKind.WHEN }.text.endsWith(", fra le 14 e le 16"))
        assertEquals("Arriva giovedì, fra le 14 e le 16", phones.lines.first { it.kind == LineKind.WHEN }.text)
        assertFalse(phones.lines.first { it.kind == LineKind.STATUS }.text.contains("14"))
        val coat = itemDetail(data, ItemKind.PARCEL, 3, now)!!
        assertTrue(coat.lines.first { it.kind == LineKind.WHEN }.text.startsWith("Torna "))
    }
}
