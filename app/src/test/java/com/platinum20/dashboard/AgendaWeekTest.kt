package com.platinum20.dashboard

import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.agenda.Agenda
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.ui.screens.MonthItem
import com.platinum20.dashboard.ui.screens.WeekBlock
import com.platinum20.dashboard.ui.screens.anchorOfMonth
import com.platinum20.dashboard.ui.screens.anchorOfWeek
import com.platinum20.dashboard.ui.screens.heatLevel
import com.platinum20.dashboard.ui.screens.lanesFor
import com.platinum20.dashboard.ui.screens.mondayOf
import com.platinum20.dashboard.ui.screens.agendaEntries
import com.platinum20.dashboard.ui.screens.weekPage
import com.platinum20.dashboard.ui.screens.weekRange
import com.platinum20.dashboard.ui.screens.weekTitle
import com.platinum20.dashboard.ui.screens.yearLoad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

/** L'Agenda a settimana (bozza «A», colonne con le ore) e ad anno (bozza «B», cerchi): Antonio 2026-12-08. */
class AgendaWeekTest {
    init { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Rome")) }
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 8)
    private val monday = LocalDate.of(2026, 12, 7)
    // Lunedì mattina presto: le cose della settimana sono tutte ancora da venire (da oggi in poi).
    private val now = monday.atTime(8, 0)
    private fun ms(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()
    private fun ev(id: Long, title: String, from: LocalDateTime, to: LocalDateTime, allDay: Boolean = false) =
        CalendarEvent(id, title, ms(from), ms(to), allDay, "", 0xFF336699.toInt())

    private fun entries(vararg events: CalendarEvent) =
        agendaEntries(Agenda.build(events = events.toList(), now = now, zone = zone).ahead(), now.toLocalDate(), zone = zone, months = true, nowMs = ms(now))

    @Test
    fun blocchiNelleOreETurnoDopoMezzanotte() {
        val page = weekPage(monday, entries(
            ev(1, "Turno", monday.atTime(12, 0), monday.atTime(17, 0)),
            ev(2, "Turno", monday.plusDays(6).atTime(22, 0), monday.plusDays(7).atTime(3, 0)),
            ev(3, "Turno", monday.plusDays(5).atTime(22, 0), monday.plusDays(6).atTime(3, 0)),
            ev(4, "Immacolata", today.atStartOfDay(), today.plusDays(1).atStartOfDay(), allDay = true),
            ev(5, "Reunion", monday.plusDays(2).atTime(10, 0), monday.plusDays(12).atTime(9, 0)),
        ), zone)
        val mon = page.blocks.single { it.col == 0 }
        assertEquals(12 * 60, mon.from)
        assertEquals(17 * 60, mon.to)
        // Sabato 22–3: fino a mezzanotte sabato, poi domenica dalle 0 alle 3 come seguito.
        assertEquals(listOf(22 * 60 to 24 * 60), page.blocks.filter { it.col == 5 }.map { it.from to it.to })
        val sun = page.blocks.filter { it.col == 6 }.sortedBy { it.from }
        assertEquals(listOf(0 to 180, 1320 to 1440), sun.map { it.from to it.to })
        assertTrue(sun.first().follows)
        // La festa in alto, la Reunion come barra da mercoledì a domenica.
        assertEquals(listOf("Immacolata"), page.allDay[1].map { it.text })
        assertEquals(2 to 6, page.spans.single().let { it.from to it.to })
        // Ogni cosa una volta: 3 turni, la festa, la barra.
        assertEquals(5, page.count)
        assertEquals(11, page.firstHour())
    }

    @Test
    fun accavallatiAffiancati() {
        val item = MonthItem("a", "x", 0, "", AgendaItem("a", AgendaKind.EVENT, today, 0))
        val out = lanesFor(listOf(
            WeekBlock(item, 0, 600, 720), WeekBlock(item.copy(key = "b"), 0, 660, 690), WeekBlock(item.copy(key = "c"), 0, 900, 960),
        ))
        assertEquals(listOf(0 to 2, 1 to 2, 0 to 1), out.sortedBy { it.from }.map { it.lane to it.lanes })
    }

    @Test
    fun titoliESettimane() {
        assertEquals("7 – 13 dic", weekTitle(monday, today))
        assertEquals("28 dic – 3 gen 2027", weekTitle(LocalDate.of(2026, 12, 28), today))
        assertEquals(monday, mondayOf(today.plusDays(5)))
        val weeks = weekRange(listOf(YearMonth.of(2026, 12)))
        assertEquals(LocalDate.of(2026, 11, 30), weeks.first())
        assertEquals(LocalDate.of(2026, 12, 28), weeks.last())
    }

    @Test
    fun ilGiornoGuardatoRestaCambiandoVista() {
        assertEquals(today, anchorOfWeek(monday, today))
        assertEquals(LocalDate.of(2027, 1, 4), anchorOfWeek(LocalDate.of(2027, 1, 4), today))
        assertEquals(today, anchorOfMonth(YearMonth.of(2026, 12), today))
        assertEquals(LocalDate.of(2027, 2, 1), anchorOfMonth(YearMonth.of(2027, 2), today))
    }

    @Test
    fun annoCerchi() {
        val load = yearLoad(2026, entries(
            ev(1, "Cena", today.atTime(20, 0), today.atTime(22, 0)),
            ev(2, "Dentista", today.atTime(9, 0), today.atTime(10, 0)),
            ev(3, "Mare", LocalDate.of(2026, 12, 20).atStartOfDay(), LocalDate.of(2026, 12, 23).atStartOfDay(), allDay = true),
        ), zone)
        assertEquals(2, load[today])
        assertEquals(listOf(1, 1, 1), (20..22).map { load[LocalDate.of(2026, 12, it)] })
        assertEquals(null, load[LocalDate.of(2026, 12, 23)])
        assertEquals(3, heatLevel(7))
        assertEquals(0, heatLevel(0))
    }
}
