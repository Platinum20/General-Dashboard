package com.platinum20.dashboard

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.calendar.TripMode
import com.platinum20.dashboard.calendar.Trips
import com.platinum20.dashboard.capture.Ask
import com.platinum20.dashboard.capture.AskKind
import com.platinum20.dashboard.share.ShareTexts
import com.platinum20.dashboard.tickets.TicketMail
import com.platinum20.dashboard.trips.LivePhase
import com.platinum20.dashboard.trips.LiveTrip
import com.platinum20.dashboard.trips.SeatText
import com.platinum20.dashboard.ui.screens.RowText
import com.platinum20.dashboard.ui.screens.tripStops
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Voli, bus e traghetti come i treni (Antonio, 2026-11-30): nome, riga del calendario, notifica, biglietto. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class OtherTripsTest {
    private val zone = ZoneId.of("Europe/Rome")
    private fun at(h: Int, m: Int) = LocalDateTime.of(2026, 12, 20, h, m).atZone(zone).toInstant().toEpochMilli()

    @Test fun ilMezzoDalTitolo() {
        assertEquals(TripMode.FLIGHT, Trips.mode("Flight to Rome (AZ 1234)"))
        assertEquals("Rome", Trips.destination("Flight to Rome (AZ 1234)"))
        assertEquals("Volo per Roma", Trips.title("Volo per Roma (AZ 1234)"))
        assertEquals("Bus per Milano", Trips.title("Bus to Milano"))
        assertEquals("Bus per Napoli", Trips.title("Autobus per Napoli"))
        assertEquals("Traghetto per Olbia", Trips.title("Ferry to Olbia"))
        assertEquals("Traghetto per Palermo", Trips.title("Traghetto per Palermo"))
        assertEquals(TripMode.TRAIN, Trips.mode("Train to Pescara Centrale"))
        assertNull(Trips.mode("Cena con Marta"))
        assertEquals(TripMode.BUS, Trips.mode("Viaggio Bari-Roma, Bus FlixBus 2071"))
    }

    @Test fun voloConCodiceGateTerminalEPosto() {
        val trip = Trips.tripOf("Flight to Rome (AZ 1234)", "Milano Linate (LIN)", "Terminal 1, Gate B12, Seat 14C")!!
        assertEquals(
            Trip("Milano Linate (LIN)", "Rome", "AZ 1234", null, "14C", TripMode.FLIGHT, terminal = "1", gate = "B12"),
            trip,
        )
        assertEquals("Terminal 1 · Gate B12 · AZ 1234 · Posto 14C", Trips.ticketLine(trip))
        assertEquals("Term. 1 · gate B12 · AZ 1234 · posto 14C", SeatText.line(trip))
        // Il gate e il terminal sono solo dei voli; nessuna carrozza.
        assertEquals(null, Trips.tripOf("Bus to Milano", "", "Gate 3, Carrozza 4")!!.gate)
        assertEquals(null, Trips.tripOf("Bus to Milano", "", "Carrozza 4")!!.coach)
    }

    @Test fun daAperIlVoloEIlTraghettoConLaCabina() {
        val v = Trips.tripOf("Volo da Bari a Milano Linate", "", "Volo FR1234")!!
        assertEquals("Bari", v.from)
        assertEquals("Milano Linate", v.to)
        assertEquals("FR 1234", v.train)
        val f = Trips.tripOf("Traghetto per Olbia", "Livorno", "Moby Aki, Cabina 8123")!!
        assertEquals("Livorno", f.from)
        assertEquals("Moby Aki", f.train)
        assertEquals("8123", f.coach)
        assertEquals("Moby Aki · Cabina 8123", Trips.ticketLine(f))
    }

    @Test fun nelCalendarioComeITreni() {
        val flight = CalendarEvent(1, "Flight to Rome (AZ 1234)", at(7, 0), at(8, 10), false, "Milano Linate", 0)
        val shaped = Trips.shape(listOf(flight)).single()
        assertEquals("Volo per Rome", shaped.title)
        assertEquals(TripMode.FLIGHT, shaped.trip!!.mode)
        assertEquals("Volo per Rome", RowText.event(shaped))
        val stops = tripStops(shaped, LocalDate.of(2026, 12, 20), zone, live = null)!!
        assertEquals("Volo da Milano Linate", stops.from)
        assertEquals("Arrivo a Rome", stops.to)
        assertEquals("1 h 10 min", stops.middle)
        assertEquals("AZ 1234", stops.below)
    }

    @Test fun laNotificaDelVoloNasceTreOrePrimaSenzaRitardo() {
        val flight = CalendarEvent(1, "Volo per Roma", at(10, 0), at(11, 10), false, "", 0,
            trip = Trip("Milano Linate", "Roma", "AZ 1234", mode = TripMode.FLIGHT, gate = "B12"))
        assertNull(LiveTrip.phase(flight, at(6, 59)))
        assertEquals(LivePhase.SOON, LiveTrip.phase(flight, at(7, 1)))
        val card = LiveTrip.card(flight, at(9, 30), null, checked = true, zone = zone)!!
        // Niente "ritardo non disponibile": per i voli non lo cerchiamo.
        assertFalse(card.text.contains("ritardo"))
        assertTrue(card.text.startsWith("Parte tra 30 min"))
        assertEquals("Volo per Roma", card.title)
        assertEquals("gate B12 · AZ 1234", card.sub)
        // Il bus come il treno: un'ora prima.
        val bus = flight.copy(title = "Bus per Roma", trip = Trip("Bari", "Roma", null, mode = TripMode.BUS))
        assertNull(LiveTrip.phase(bus, at(8, 59)))
        assertEquals(LivePhase.SOON, LiveTrip.phase(bus, at(9, 1)))
    }

    @Test fun ilBigliettoDalMittenteGiusto() {
        val window = "after:2026/04/24 before:2026/12/22"
        assertEquals("{\"AZ 1234\" AZ1234} ${TicketMail.FLIGHT_SENDERS} $window", TicketMail.query("Flight to Rome (AZ 1234)", "", at(9, 30), zone))
        assertEquals("\"Milano\" ${TicketMail.BUS_SENDERS} $window", TicketMail.query("Bus to Milano", "", at(9, 30), zone))
        assertEquals("\"Olbia\" ${TicketMail.FERRY_SENDERS} $window", TicketMail.query("Ferry to Olbia", "", at(9, 30), zone))
        assertEquals("\"K7Q2LM\" $window", TicketMail.query("Flight to Rome", "Codice prenotazione: K7Q2LM", at(9, 30), zone))
    }

    @Test fun condividereEChiedereAlPiu() {
        val text = ShareTexts.train("Bari", "Roma", "AZ 1234", null, "14C", at(7, 0), at(8, 10), zone, LocalDate.of(2026, 12, 20), noun = "Volo", gate = "B12")
        assertTrue(text.startsWith("Volo Bari → Roma"))
        assertTrue(text.contains("AZ 1234 · Gate B12 · Posto 14C"))
        val today = LocalDate.of(2026, 12, 20)
        val q = Ask.parse("quando parte l'aereo?", today)!!
        assertEquals(AskKind.NEXT_TRAIN, q.kind)
        assertEquals("FLIGHT", q.words)
        assertEquals("", Ask.parse("quando parto?", today)!!.words)
    }

    @Test fun ilBusConLaFrecciaEIlDoppione() {
        val note = "Raggiungi la fermata 15 minuti prima della partenza."
        val place = "Via per San Giorgio, park interscambio Cimino, 74121 Taranto, Italia"
        val arrow = CalendarEvent(7, "Taranto (Terminal Cimino) → Pescara", at(9, 55), at(15, 45), false, place, 0, description = note)
        val trip = Trips.tripOf(arrow.title, place, note)!!
        assertEquals(TripMode.BUS, trip.mode)
        assertEquals("Taranto (Terminal Cimino)", trip.from)
        assertEquals("Pescara", trip.to)
        assertEquals("Bus per Pescara", Trips.title(arrow.title, note))
        // Da solo diventa un viaggio.
        assertEquals("Bus per Pescara", Trips.shape(listOf(arrow)).single().title)
        // Con "Bus to Pescara" alla stessa ora: una riga sola, con la partenza.
        val google = CalendarEvent(8, "Bus to Pescara", at(9, 55), at(15, 45), false, "Taranto (Terminal Cimino)", 0)
        val one = Trips.shape(listOf(google, arrow)).single()
        assertEquals("Bus per Pescara", one.title)
        assertEquals("Taranto (Terminal Cimino)", one.trip!!.from)
        // Una freccia scritta a mano, senza fermata né stazione, resta un evento.
        assertNull(Trips.tripOf("Casa → Ufficio"))
        assertEquals("Casa → Ufficio", Trips.shape(listOf(arrow.copy(title = "Casa → Ufficio", description = "", location = ""))).single().title)
    }

    @Test fun ilPrimoMezzoNelViaggioTrenitalia() {
        // Un viaggio col treno e poi un bus: il mezzo è il primo scritto, il treno.
        assertEquals(TripMode.TRAIN, Trips.mode("Viaggio Pescara Centrale-Taranto, Treno Frecciarossa 8811, Bus 123,"))
    }

    @Test fun ilViaggioSenzaMezzoAccantoAlTrenoSiUnisce() {
        val train = CalendarEvent(1, "Train to Taranto", at(14, 1), at(18, 27), false, "Pescara Centrale", 0,
            description = "Treno: Intercity 605, Carrozza 4, Posto 6D")
        val twin = CalendarEvent(2, "Viaggio Pescara Centrale - Taranto", at(14, 1), at(18, 27), false, "Pescara Centrale", 0)
        val other = CalendarEvent(3, "Cena con Marta", at(14, 1), at(18, 27), false, "", 0)
        val out = Trips.shape(listOf(twin, train, other))
        assertEquals(setOf("Treno per Taranto", "Cena con Marta"), out.map { it.title }.toSet())
        assertEquals(2, out.size)
        assertEquals("Intercity 605", out.first { it.trip != null }.trip!!.train)
    }

    @Test fun ilViaggioInteroTieneLeTratte() {
        val whole = CalendarEvent(1, "Train to Taranto", at(11, 26), at(21, 10), false, "Modena", 0, description = "Treno: Intercity 607")
        val leg1 = CalendarEvent(2, "Train to Bari Centrale", at(11, 26), at(18, 58), false, "Modena", 0)
        val leg2 = CalendarEvent(3, "Train to Taranto", at(19, 45), at(21, 10), false, "Bari Centrale", 0)
        val out = Trips.shape(listOf(leg2, whole, leg1))
        assertEquals(1, out.size)
        assertEquals(listOf("Bari Centrale"), out.single().trip!!.via)
        val stops = tripStops(out.single(), LocalDate.of(2026, 12, 20), zone, live = null)!!
        assertEquals("9 h 44 min · 1 cambio a Bari Centrale", stops.middle)
        // Due treni di fila senza il viaggio intero restano due righe.
        assertEquals(2, Trips.shape(listOf(leg1, leg2)).size)
    }

    @Test fun ilViaggioSamsungConLeTratteNelleNote() {
        val note = "Modena - Taranto, Treno: FR 8809, Partenza da: Modena, Ore: 13:16,Arrivo a: Bari Centrale, Ore: 19:27,CP 674301, PNR GDDAGN." +
            "Treno: RE 19855, Partenza da: Bari Centrale, Ore: 19:45,Arrivo a: Taranto, Ore: 21:07,Codice Titolo: 2454889961."
        val e = CalendarEvent(1, "Viaggio Modena - Taranto", at(13, 16), at(21, 7), false, "Modena", 0, description = note)
        val one = Trips.shape(listOf(e)).single()
        assertEquals("Treno per Taranto", one.title)
        val trip = one.trip!!
        assertEquals("Modena", trip.from)
        assertEquals("FR 8809", trip.train)
        assertEquals(listOf("Bari Centrale"), trip.via)
        assertEquals("Treno da Modena", tripStops(one, LocalDate.of(2026, 12, 20), zone, live = null)!!.from)
        // Senza note che parlino di treni resta un evento.
        assertNull(Trips.tripOf("Viaggio Roma - Parigi"))
    }

    @Test fun unaTrattaAllaStessaPartenzaSiUnisce() {
        val whole = CalendarEvent(1, "Train to Taranto", at(12, 47), at(17, 22), false, "Pescara Centrale", 0, description = "Treno: Frecciarossa 8803")
        val piece = CalendarEvent(2, "Train to Bari Centrale", at(12, 47), at(13, 47), false, "Pescara Centrale", 0)
        val out = Trips.shape(listOf(piece, whole))
        assertEquals(1, out.size)
        assertEquals("Taranto", out.single().trip!!.to)
    }
}
