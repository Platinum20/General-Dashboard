package com.platinum20.dashboard

import com.platinum20.dashboard.autofill.Extractor
import com.platinum20.dashboard.autofill.Found
import com.platinum20.dashboard.autofill.Incoming
import com.platinum20.dashboard.autofill.SourceKind
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.EventFacts
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.calendar.TripMode
import com.platinum20.dashboard.calendar.Trips
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.ui.screens.AgendaMarks
import com.platinum20.dashboard.ui.screens.AgendaPills
import com.platinum20.dashboard.ui.screens.allDayLine
import com.platinum20.dashboard.ui.screens.changesLine
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.parcelStatus
import com.platinum20.dashboard.ui.screens.placeLine
import com.platinum20.dashboard.ui.screens.timelineEntries
import com.platinum20.dashboard.ui.screens.tripStops
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** I segni dell'Agenda scelti il 1 dicembre 2026 (versione 1 di 5). Robolectric per org.json dei pacchi. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AgendaSegniTest {
    init { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Rome")) }
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 1) // martedì
    private fun ms(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()
    private fun at(day: LocalDate, h: Int, m: Int = 0) = ms(day.atTime(h, m))

    // --- Con chi, avviso, si ripete, anniversario, online ---

    @Test fun conChiSenzaDiMeNeSale() {
        val names = EventFacts.guestNames("io@gmail.com", listOf(
            EventFacts.Guest("Io Stesso", "io@gmail.com"),
            EventFacts.Guest("Marco Rossi", "marco@x.it"),
            EventFacts.Guest("", "sara.bianchi@x.it"),
            EventFacts.Guest("Sala Riunioni", "sala@resource.calendar.google.com", resource = true),
            EventFacts.Guest("Luca", "luca@x.it", declined = true),
        ))
        assertEquals(listOf("Marco", "Sara"), names)
        assertEquals("con Marco e Sara", EventFacts.withLine(names))
        assertEquals("con Marco", EventFacts.withLine(listOf("Marco")))
        assertEquals("con A, B e altri 2", EventFacts.withLine(listOf("A", "B", "C", "D")))
        assertNull(EventFacts.withLine(emptyList()))
    }

    @Test fun avviso() {
        assertEquals("avviso 30 min prima", EventFacts.alertLine(listOf(10, 30)))
        assertEquals("avviso all'inizio", EventFacts.alertLine(listOf(0)))
        assertEquals("avviso 1 h prima", EventFacts.alertLine(listOf(60)))
        assertEquals("avviso 1 giorno prima", EventFacts.alertLine(listOf(1440)))
        assertNull(EventFacts.alertLine(emptyList()))
    }

    @Test fun siRipete() {
        val monday = at(LocalDate.of(2026, 11, 30), 18)
        assertEquals("↻ ogni lunedì", EventFacts.repeatLine("FREQ=WEEKLY", monday, false, zone))
        assertEquals("↻ ogni lunedì", EventFacts.repeatLine("FREQ=WEEKLY;BYDAY=MO", monday, false, zone))
        assertEquals("↻ dal lunedì al venerdì", EventFacts.repeatLine("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR", monday, false, zone))
        assertEquals("↻ ogni 2 settimane", EventFacts.repeatLine("FREQ=WEEKLY;INTERVAL=2", monday, false, zone))
        assertEquals("↻ ogni giorno", EventFacts.repeatLine("FREQ=DAILY", monday, false, zone))
        assertEquals("↻ ogni mese", EventFacts.repeatLine("FREQ=MONTHLY", monday, false, zone))
        // Ogni anno lo dice l'anniversario.
        assertNull(EventFacts.repeatLine("FREQ=YEARLY", monday, false, zone))
        assertNull(EventFacts.repeatLine("", monday, false, zone))
    }

    @Test fun anniversario() {
        val first = LocalDate.of(2021, 6, 12).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val now = LocalDate.of(2026, 6, 12).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        assertEquals("5° anniversario", EventFacts.anniversary("Matrimonio", "FREQ=YEARLY", first, now, true, zone))
        assertEquals("compie 5 anni", EventFacts.anniversary("Compleanno di Leo", "FREQ=YEARLY", first, now, true, zone))
        // Il primo anno, o una serie che non è annuale: niente.
        assertNull(EventFacts.anniversary("Matrimonio", "FREQ=YEARLY", now, now, true, zone))
        assertNull(EventFacts.anniversary("Riunione", "FREQ=WEEKLY", first, now, true, zone))
        assertNull(EventFacts.anniversary("Matrimonio", "FREQ=YEARLY", 0L, now, true, zone))
    }

    @Test fun online() {
        val call = CalendarEvent(1, "Colloquio", 0, 1, false, "https://meet.google.com/abc-defg-hij", 0)
        assertEquals("online", placeLine(call))
        assertEquals("online", placeLine(call.copy(location = "", description = "Entra: https://zoom.us/j/123")))
        // Un luogo vero resta, anche se nelle note c'è un link.
        assertEquals("Via Sparano 20", placeLine(call.copy(location = "Via Sparano 20", description = "https://zoom.us/j/1")))
        assertNull(placeLine(call.copy(location = "")))
    }

    // --- La riga di mezzo, in ordine ---

    @Test fun rigaDiMezzoInOrdine() {
        val e = CalendarEvent(5, "Riunione", at(today.plusDays(2), 10), at(today.plusDays(2), 11), false, "Ufficio", 0,
            tentative = true, rrule = "FREQ=WEEKLY", guests = listOf("Marco", "Sara"), alertMinutes = listOf(30))
        val s = tripStops(e, today, zone, live = null)!!
        assertEquals("da confermare · 1 h · ↻ ogni giovedì · avviso 30 min prima", s.middle)
        assertEquals("Ufficio · con Marco e Sara", s.below)
        assertNull(s.late)
        assertFalse(s.struck)
        // Annullato: barrato, «Annullato» in arancio, niente avviso.
        val off = tripStops(e.copy(cancelled = true), today, zone, live = null)!!
        assertTrue(off.middle.startsWith("Annullato · 1 h"))
        assertFalse(off.middle.contains("avviso"))
        assertEquals("Annullato", off.late)
        assertTrue(off.struck)
        // Sulla pagina dell'evento solo la durata, come prima.
        assertEquals("1 h", tripStops(e, today, zone, labels = true, live = null)!!.middle)
        // Tutto il giorno: la riga sotto.
        val all = CalendarEvent(6, "Anniversario", 0, 1, true, "", 0, cancelled = true)
        assertEquals("Annullato", allDayLine(all, zone))
        assertNull(allDayLine(all.copy(cancelled = false), zone))
    }

    // --- Treni ---

    @Test fun treni() {
        assertEquals("IC 612", Trips.sigla("Intercity 612"))
        assertEquals("FR 9542", Trips.sigla("Frecciarossa 9542"))
        assertEquals("RV 2345", Trips.sigla("Regionale Veloce 2345"))
        assertEquals("R 4321", Trips.sigla("Regionale 4321"))
        assertEquals("ICN 795", Trips.sigla("Intercity Notte 795"))
        assertEquals("Italo 8901", Trips.sigla("Italo 8901"))
        assertEquals("diretto", changesLine(Trip("Bari", "Roma", "Frecciarossa 1")))
        assertEquals("1 cambio a Foggia", changesLine(Trip("Bari", "Roma", "Frecciarossa 1", via = listOf("Foggia"))))
        assertEquals("2 cambi a Foggia e Napoli", changesLine(Trip("Bari", "Roma", null, via = listOf("Foggia", "Napoli"))))
        // Senza il treno non si sa: niente.
        assertNull(changesLine(Trip("Bari", "Roma", null)))
        assertNull(changesLine(Trip("Bari", "Roma", "AZ 1", mode = TripMode.FLIGHT)))
    }

    @Test fun inOrarioSoloPrimaDiArrivare() {
        val go = CalendarEvent(9, "Treno per Roma", at(today, 8), at(today, 12), false, "", 0, Trip("Bari Centrale", "Roma Termini", "Frecciarossa 1"))
        val live = com.platinum20.dashboard.trips.TrainStatus(0, readAt = at(today, 9))
        assertEquals("4 h · in orario · diretto", tripStops(go, today, zone, live = live, now = at(today, 9, 1))!!.middle)
        assertEquals("4 h · letto 3 h fa · diretto", tripStops(go, today, zone, live = live, now = at(today, 12, 30))!!.middle)
    }

    @Test fun andataERitorno() {
        val go = CalendarEvent(1, "Treno per Roma", at(LocalDate.of(2026, 12, 4), 8, 10), at(LocalDate.of(2026, 12, 4), 12, 10), false, "", 0,
            Trip("Bari Centrale", "Roma Termini", "Frecciarossa 1"))
        val back = CalendarEvent(2, "Treno per Bari", at(LocalDate.of(2026, 12, 6), 17), at(LocalDate.of(2026, 12, 6), 21), false, "", 0,
            Trip("Roma T.", "Bari Centrale", "Frecciarossa 2"))
        val other = CalendarEvent(3, "Treno per Lecce", at(LocalDate.of(2026, 12, 5), 9), at(LocalDate.of(2026, 12, 5), 11), false, "", 0,
            Trip("Roma Termini", "Lecce", "Intercity 3"))
        val map = AgendaMarks.returnTrips(listOf(other, back, go), today, zone)
        assertEquals("↩︎ ritorno dom 6", map[1L to go.begin])
        assertNull(map[2L to back.begin])
        assertNull(map[3L to other.begin])
    }

    // --- Settimana, ore libere, accavallo, libero ---

    @Test fun settimana() {
        val mon = LocalDate.of(2026, 12, 7)
        assertEquals("SETTIMANA 50", AgendaMarks.weekLabel(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 5)))
        assertNull(AgendaMarks.weekLabel(LocalDate.of(2026, 12, 9), mon))
        assertNull(AgendaMarks.weekLabel(mon, null))
        assertEquals("SETTIMANA 49", AgendaMarks.weekLabel(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 11, 27)))
    }

    @Test fun oreLibere() {
        assertEquals("1 h libera", AgendaMarks.freeLabel(60))
        assertEquals("2 h libere", AgendaMarks.freeLabel(120))
        assertEquals("1 h 30 min libere", AgendaMarks.freeLabel(97))
        assertEquals("2 h libere", AgendaMarks.freeLabel(125))
    }

    @Test fun accavallo() {
        val rows = listOf(Triple("turno", 7L, 12L), Triple("dentista", 11L, 12L), Triple("treno", 14L, 17L))
        assertEquals(setOf("turno", "dentista"), AgendaMarks.overlaps(rows, 0L))
        // Già finiti: niente pallino.
        assertEquals(emptySet<String>(), AgendaMarks.overlaps(rows, 13L))
        // Uno attaccato all'altro non si accavalla.
        assertEquals(emptySet<String>(), AgendaMarks.overlaps(listOf(Triple("a", 1L, 2L), Triple("b", 2L, 3L)), 0L))
    }

    @Test fun libero() {
        val days = mapOf(
            LocalDate.of(2026, 12, 2) to true, LocalDate.of(2026, 12, 3) to false,
            LocalDate.of(2026, 12, 10) to false, today to false,
        )
        // Solo nelle settimane con un turno, mai oggi.
        assertEquals(setOf(LocalDate.of(2026, 12, 3)), AgendaMarks.freeDays(days, today))
    }

    @Test fun lineaDelTempoConISegni() {
        val now = today.atTime(13, 0)
        val nowMs = ms(now)
        val shift = CalendarEvent(-5, "Turno · Debora", at(today, 7), at(today, 12), false, "", 0, people = 1)
        val gym = CalendarEvent(10, "Palestra", at(today, 15), at(today, 16, 30), false, "", 0)
        val dentist = CalendarEvent(11, "Dentista", at(today, 16), at(today, 17), false, "", 0)
        val nextWeek = CalendarEvent(12, "Cena", at(LocalDate.of(2026, 12, 8), 20), at(LocalDate.of(2026, 12, 8), 22), false, "", 0)
        val groups = dueDays(emptyList(), emptyList(), listOf(shift, gym, dentist, nextWeek), now = now, zone = zone, withToday = true)
        val entries = timelineEntries(groups, today, zone, months = true, marks = true, nowMs = nowMs).map { it.first }
        val byText = entries.associateBy { it.text }
        // Il turno di stamattina è finito: tenue, ma sotto OGGI.
        assertTrue(byText.getValue("Turno su Debora").finished)
        assertFalse(byText.getValue("Turno su Debora").past)
        assertFalse(byText.getValue("Palestra").finished)
        // Palestra e dentista si accavallano.
        assertTrue(byText.getValue("Palestra").trip!!.clash)
        assertTrue(byText.getValue("Dentista").trip!!.clash)
        // Ore libere solo davanti, e non fra due cose che si accavallano.
        assertNull(byText.getValue("Dentista").freeBefore)
        // Niente «SETTIMANA» in Agenda (Antonio, 2026-12-07).
        assertNull(byText.getValue("Cena").week)
        // Nella card in Home niente segni.
        val home = timelineEntries(groups, today, zone, nowMs = nowMs).map { it.first }
        assertNull(home.first { it.text == "Cena" }.week)
    }

    @Test fun oreLibereFraDueImpegni() {
        val now = today.atTime(6, 0)
        val day = today.plusDays(1)
        val shift = CalendarEvent(-5, "Turno · Debora", at(day, 7), at(day, 12), false, "", 0, people = 1)
        val gym = CalendarEvent(10, "Palestra", at(day, 14), at(day, 15, 30), false, "", 0)
        val groups = dueDays(emptyList(), emptyList(), listOf(shift, gym), now = now, zone = zone, withToday = true)
        val entries = timelineEntries(groups, today, zone, months = true, marks = true, nowMs = ms(now)).map { it.first }
        // Tolte dall'Agenda (Antonio, 2026-12-07).
        assertNull(entries.first { it.text == "Palestra" }.freeBefore)
        assertNull(entries.first { it.text == "Turno su Debora" }.freeBefore)
    }

    @Test fun festivitaConLaSuaRiga() {
        assertEquals("Festività pubblica", com.platinum20.dashboard.calendar.EventFacts.holiday("\nFestività pubblica\nPer nascondere…"))
        assertEquals("Ricorrenza", com.platinum20.dashboard.calendar.EventFacts.holiday("Ricorrenza"))
        assertNull(com.platinum20.dashboard.calendar.EventFacts.holiday("Portare il badge"))
        val day = today.plusDays(1)
        val feast = CalendarEvent(20, "Immacolata", at(day, 0), at(day.plusDays(1), 0), true, "", 0, description = "\nFestività pubblica")
        val groups = dueDays(emptyList(), emptyList(), listOf(feast), now = today.atTime(9, 0), zone = zone, withToday = true)
        val row = timelineEntries(groups, today, zone, months = true, marks = true, nowMs = ms(today.atTime(9, 0))).map { it.first }.first { it.text == "Immacolata" }
        assertEquals("Festività pubblica", row.detail)
        assertTrue(row.holiday)
    }

    // --- Pacchi ---

    @Test fun pacchi() {
        assertEquals("In consegna oggi · Amazon", parcelStatus(Parcel(1, "Cuffie", "TBA123456789012", expected = today), false, today).line)
        assertEquals("In consegna oggi · Amazon · fra le 14 e le 16",
            parcelStatus(Parcel(1, "Cuffie", "TBA123456789012", expected = today, window = "fra le 14 e le 16"), false, today).line)
        assertEquals("In viaggio · codice …4821", parcelStatus(Parcel(2, "Zalando", "BRT000004821", expected = today.plusDays(2)), false, today).line)
        // Il corriere già nel nome non si ripete.
        assertEquals("Problema · in ritardo da ieri", parcelStatus(Parcel(3, "Pacco Amazon", "TBA123456789012", expected = today.minusDays(1)), false, today).line)
        val pick = parcelStatus(Parcel(4, "Scarpe", pickup = "Locker Via Roma"), false, today)
        assertEquals("Da ritirare · Locker Via Roma", pick.line)
        assertTrue(pick.urgent)
        assertEquals("Da ritirare", parcelStatus(Parcel(4, "Scarpe", pickup = ""), false, today).line)
        val still = parcelStatus(Parcel(5, "Libro", news = today.minusDays(6)), false, today)
        assertEquals("Problema · fermo da 6 giorni", still.line)
        assertTrue(still.urgent)
        // Senza notizie mai (aggiunto a mano) non è fermo.
        assertEquals("In viaggio · senza data di arrivo", parcelStatus(Parcel(6, "Libro"), false, today).line)
        assertEquals("In viaggio · torna al venditore", parcelStatus(Parcel(7, "Giacca", returning = true, expected = today.plusDays(3)), false, today).line)
        assertEquals("Consegnato", parcelStatus(Parcel(8, "Libro", deliveredOn = today.minusDays(1)), true, today).line)
    }

    @Test fun pacchiNellaRiga() {
        val now = today.atTime(10, 0)
        val parcels = listOf(Parcel(1, "Pacco Amazon", "TBA123456789012", expected = today.plusDays(1)), Parcel(2, "Giacca", returning = true, expected = today.plusDays(1)))
        val groups = dueDays(emptyList(), parcels, emptyList(), now = now, zone = zone, withToday = true)
        val texts = timelineEntries(groups, today, zone).map { it.first.text }
        assertTrue(texts.toString(), "Pacco Amazon" in texts)
        assertTrue(texts.toString(), "↩︎ Reso Giacca" in texts)
    }

    @Test fun notizieDelCorriere() {
        val p = Parcel(1, "Pacco", "TBA1", expected = today, window = "fra le 9 e le 13", news = today.minusDays(2))
        val n = p.withNews(null, "Locker Via Roma", null, false, today)
        assertEquals("Locker Via Roma", n.pickup)
        assertEquals("fra le 9 e le 13", n.window)
        assertEquals(today, n.news)
        // Una data nuova senza fascia toglie la fascia vecchia.
        assertNull(p.withNews(today.plusDays(1), null, null, false, today).window)
        // Una notifica più vecchia non cambia niente.
        assertEquals(p, p.withNews(null, "X", null, true, today.minusDays(5)))
    }

    @Test fun ilPaccoSiSalvaETorna() {
        val p = Parcel(1, "Scarpe", "TBA1", expected = today, pickup = "Locker", window = "fra le 9 e le 13", returning = true, news = today)
        val back = NotesStore.parse(NotesStore.serialize(NotesData(parcels = listOf(p)))).parcels.single()
        assertEquals(p, back)
        // Un backup vecchio senza i campi nuovi si legge uguale.
        val old = NotesStore.parse(NotesStore.serialize(NotesData(parcels = listOf(Parcel(2, "Libro"))))).parcels.single()
        assertNull(old.pickup)
        assertFalse(old.returning)
    }

    // --- Dalle notifiche ---

    private val msgAt = LocalDateTime.of(2026, 12, 1, 10, 0)
    private fun find(text: String) = Extractor.extract(Incoming("Gmail", SourceKind.MAIL, "Spedizione", text, msgAt))

    @Test fun daRitirareNonEConsegnato() {
        val f = find("Il tuo pacco TBA123456789012 è stato lasciato presso Amazon Locker Via Roma. Ritiralo entro 3 giorni.").single()
        assertTrue(f.toString(), f is Found.NewParcel)
        assertEquals("Amazon Locker Via Roma", (f as Found.NewParcel).pickup)
        // Ritirato davvero: consegnato.
        assertEquals(Found.Delivered("TBA123456789012"), find("Il pacco TBA123456789012 è stato ritirato dal punto di ritiro").single())
    }

    @Test fun fasciaEReso() {
        val f = find("Il pacco TBA123456789012 è in consegna oggi tra le 14 e le 16").single() as Found.NewParcel
        assertEquals("fra le 14 e le 16", f.window)
        assertFalse(f.returning)
        assertEquals("fra le 9 e le 13:30", Extractor.window("arriva dalle 9 alle 13:30"))
        val r = find("Il tuo reso TBA123456789012 è stato spedito").single() as Found.NewParcel
        assertTrue(r.returning)
    }

    // --- Pillole ---

    @Test fun pillole() {
        assertNull(AgendaPills.today(10, 10))
        assertEquals("Oggi ↑", AgendaPills.today(10 + AgendaPills.FAR_ROWS + 1, 10))
        assertEquals("Oggi ↓", AgendaPills.today(0, 40))
        assertNull(AgendaPills.today(50, null))
        assertEquals(listOf(3, 5), AgendaPills.newAbove(listOf(5, 3, 12), 10))
        assertEquals("↑ 2 nuove", AgendaPills.newLabel(2))
        assertEquals("↑ 1 nuova", AgendaPills.newLabel(1))
        val dic = java.time.YearMonth.of(2026, 12)
        assertNull(AgendaPills.todayMonth(dic, dic))
        assertEquals("← Oggi", AgendaPills.todayMonth(dic.plusMonths(2), dic))
        assertEquals("Oggi →", AgendaPills.todayMonth(dic.minusMonths(1), dic))
    }
}
