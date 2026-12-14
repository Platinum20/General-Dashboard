package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.today.Upcoming
import com.platinum20.dashboard.ui.screens.noteTitleEnd
import com.platinum20.dashboard.ui.screens.nowRoom
import com.platinum20.dashboard.ui.screens.agendaEntries
import com.platinum20.dashboard.agenda.Agenda
import com.platinum20.dashboard.agenda.AgendaDay
import com.platinum20.dashboard.ui.screens.timelineKeys
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Titolo dell'editor (V16) e i tre tipi della pagina Note: con scadenza, senza scadenza, spese. */
class NotesUiLogicTest {
    @Test fun titoloEPrimaRiga() {
        assertEquals(16, noteTitleEnd("Libri da leggere\nIl nome della rosa"))
        assertEquals(5, noteTitleEnd("Spesa"))
        assertEquals(0, noteTitleEnd("\nsenza titolo"))
        assertEquals(0, noteTitleEnd(""))
    }

    private val oggi = LocalDate.of(2026, 10, 23)
    private val adesso = oggi.atTime(12, 0)
    private val zone = ZoneId.of("Europe/Rome")
    private fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()

    @Test fun promemoriaEDateInUnaListaSolaPerGiorno() {
        val book = Agenda.build(
            tasks = listOf(
                TaskItem(1, "Bollette", dueAt = ms(oggi.minusDays(1).atTime(9, 0))),
                // Ricorrente: resta nell'Agenda (le cose da fare con data e basta stanno in Da fare, 2026-12-01).
                TaskItem(2, "Palestra", dueAt = ms(oggi.atTime(18, 0)), repeat = com.platinum20.dashboard.notes.Repeat.WEEKLY),
                TaskItem(3, "Senza data"),
                TaskItem(4, "Fatto", done = true, dueAt = ms(oggi.atTime(15, 0))),
                // Le date da ricordare sono promemoria di tutto il giorno (1.361): quella passata non è "scaduta".
                TaskItem.date(5, "Viaggio", oggi.plusDays(10), zone = zone),
                TaskItem.date(6, "Compleanno Sara", LocalDate.of(1990, 10, 24), yearly = true, zone = zone),
                TaskItem.date(7, "Passato", oggi.minusDays(3), zone = zone),
            ),
            events = listOf(CalendarEvent(12, "Dentista", ms(oggi.plusDays(3).atTime(9, 0)), ms(oggi.plusDays(3).atTime(10, 0)), false, "", 0)),
            now = adesso,
            zone = zone,
        )
        val ahead = book.ahead()
        assertEquals(listOf(oggi, oggi.plusDays(1), oggi.plusDays(3), oggi.plusDays(10)), ahead.map { it.day })
        assertEquals(
            listOf(listOf("task-2"), listOf("task-6"), listOf("event-12-${ms(oggi.plusDays(3).atTime(9, 0))}"), listOf("task-5")),
            ahead.map { g -> g.rows.filterNot { it.today }.map { it.key } },
        )
        // La data passata resta nel suo giorno, sopra; le cose da spuntare (anche quella fatta oggi) negli Appunti.
        assertEquals(listOf("task-7"), book.before().items().map { it.key })
        assertEquals(setOf("task-1", "task-3", "task-4"), book.loose.map { it.key }.toSet())
    }

    @Test fun rinnovoSimFraIProssimiGiorni() {
        val day = adesso.toLocalDate().plusDays(5)
        val ahead = Agenda.build(simRenewal = day, now = adesso, zone = zone).ahead()
        assertEquals(listOf(adesso.toLocalDate(), day), ahead.map { it.day })
        val entry = agendaEntries(ahead, adesso.toLocalDate(), zone).last().first
        assertEquals(Upcoming.SIM_RENEWAL, entry.text)
        // Già passato: non si mostra, resta solo OGGI.
        assertEquals(emptyList<Any>(), Agenda.build(simRenewal = adesso.toLocalDate().minusDays(1), now = adesso, zone = zone).ahead().items())
    }

    @Test fun prossimiGiorniComeLineaDelTempo() {
        val zone = ZoneId.of("Europe/Rome")
        val today = LocalDate.of(2026, 10, 26)
        fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
        val groups = listOf(
            AgendaDay(today.plusDays(1), listOf(
                taskRow(2, "Dentista", ms(today.plusDays(1).atTime(9, 30)), today.plusDays(1)),
                taskRow(3, "Spesa", ms(today.plusDays(1).atTime(18, 0)), today.plusDays(1)),
            )),
            AgendaDay(today.plusDays(5), listOf(taskRow(4, "Treno", ms(today.plusDays(5).atTime(7, 0)), today.plusDays(5)))),
        )
        val entries = agendaEntries(groups, today, zone).map { it.first }
        assertEquals(listOf("Domani", null, "Sab 31"), entries.map { it.dayLabel })
        assertEquals(listOf("Dentista", "Spesa", "Treno"), entries.map { it.text })
        // L'ora sulla riga sotto il nome.
        assertEquals(listOf("09:30", "18:00", "07:00"), entries.map { it.time })
        // Tutto in ottobre: nessun segno del mese.
        assertEquals(true, entries.all { it.month == null })
    }

    @Test fun segnoDelMeseSullaLinea() {
        val zone = ZoneId.of("Europe/Rome")
        val today = LocalDate.of(2026, 10, 26)
        fun ms(d: LocalDate) = d.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val nov = LocalDate.of(2026, 11, 3)
        val groups = listOf(
            AgendaDay(today.minusDays(40), listOf(taskRow(1, "Settembre", ms(today.minusDays(40)), today.minusDays(40))), past = true),
            AgendaDay(today.minusDays(2), listOf(taskRow(2, "Ottobre", ms(today.minusDays(2)), today.minusDays(2))), past = true),
            AgendaDay(today.plusDays(1), listOf(taskRow(3, "Domani", ms(today.plusDays(1)), today.plusDays(1)))),
            AgendaDay(nov, listOf(
                taskRow(4, "Novembre", ms(nov), nov),
                taskRow(5, "Ancora", ms(nov), nov),
            )),
        )
        val entries = agendaEntries(groups, today, zone).map { it.first }
        assertEquals(listOf(null, "OTTOBRE", null, "NOVEMBRE", null), entries.map { it.month })
        // Il mese è già nel segno: "Mar 3", non "Mar 3 nov"; prima del primo segno il giorno resta intero.
        assertEquals(listOf("Mer 16 set", "Sab 24", "Domani", "Mar 3", null), entries.map { it.dayLabel })
    }

    @Test fun passatoSopraLaLinea() {
        val zone = ZoneId.of("Europe/Rome")
        val now = LocalDateTime.of(2026, 10, 26, 12, 0)
        val today = now.toLocalDate()
        fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
        val book = Agenda.build(
            tasks = listOf(
                TaskItem.date(1, "Data di ieri", today.minusDays(1), zone = zone),
                // Una cosa da fare con data non ancora fatta sta negli Appunti, non nel passato (Antonio, 2026-12-01).
                TaskItem(2, "Ancora da fare", dueAt = ms(today.minusDays(1).atTime(9, 0))),
                TaskItem.date(3, "Data vecchia", today.minusDays(90), zone = zone),
            ),
            events = listOf(
                CalendarEvent(5, "Cena", ms(today.minusDays(3).atTime(20, 0)), ms(today.minusDays(3).atTime(22, 0)), allDay = false, location = "", color = 0),
                CalendarEvent(6, "Riunione", ms(today.atTime(9, 0)), ms(today.atTime(10, 0)), allDay = false, location = "", color = 0),
                CalendarEvent(7, "Più tardi", ms(today.atTime(18, 0)), ms(today.atTime(19, 0)), allDay = false, location = "", color = 0),
            ),
            now = now,
            zone = zone,
        )
        val past = book.before()
        assertEquals(listOf(today.minusDays(90), today.minusDays(3), today.minusDays(1)), past.map { it.day })
        // La riunione di stamattina, finita, resta sotto OGGI (tenue), non nel passato.
        assertEquals(listOf("Riunione", "Più tardi"), book.on(today)!!.rows.filterNot { it.today }.map { it.event!!.title })
        val entries = agendaEntries(past, today, zone).map { it.first }
        assertEquals(listOf("Data vecchia", "Cena", "Data di ieri"), entries.map { it.text })
        // Sotto il segno OTTOBRE il giorno è corto.
        assertEquals(listOf("Mar 28 lug", "Ven 23", "Ieri"), entries.map { it.dayLabel })
        assertEquals(listOf(null, "OTTOBRE", null), entries.map { it.month })
    }

    /** Spese si chiudeva all'apertura: prima della misura il conto andava in overflow (1.231). */
    @Test fun spazioSottoOggiSenzaOverflow() {
        assertEquals(0, nowRoom(viewport = 0, bottomPadding = 300, below = null))
        assertEquals(0, nowRoom(viewport = 2000, bottomPadding = 300, below = null))
        assertEquals(1200, nowRoom(viewport = 2000, bottomPadding = 300, below = 500))
        assertEquals(0, nowRoom(viewport = 2000, bottomPadding = 300, below = 5000))
        assertEquals(0, nowRoom(viewport = 0, bottomPadding = 300, below = 100))
    }

    /** Ogni riga della linea è un item della lista: chiavi sempre diverse anche se una cosa compare due volte. */
    @Test fun chiaviDellaLineaUniche() {
        val keys = timelineKeys(listOf("task-1", "exp-2", "task-1", "task-1"))
        assertEquals(listOf("tl-task-1", "tl-exp-2", "tl-task-1#2", "tl-task-1#3"), keys)
        assertEquals(keys.size, keys.toSet().size)
    }
}
