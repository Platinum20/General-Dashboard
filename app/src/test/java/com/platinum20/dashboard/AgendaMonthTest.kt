package com.platinum20.dashboard

import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.agenda.Agenda
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.ui.screens.MonthSpan
import com.platinum20.dashboard.ui.screens.cellFit
import com.platinum20.dashboard.ui.screens.cellPlan
import com.platinum20.dashboard.ui.screens.isDayOff
import com.platinum20.dashboard.ui.screens.redDay
import com.platinum20.dashboard.ui.screens.MonthItem
import com.platinum20.dashboard.ui.screens.labelLines
import com.platinum20.dashboard.ui.screens.monthShort
import com.platinum20.dashboard.ui.screens.monthCountLabel
import com.platinum20.dashboard.ui.screens.monthPage
import com.platinum20.dashboard.ui.screens.monthRange
import com.platinum20.dashboard.ui.screens.monthTitle
import com.platinum20.dashboard.ui.screens.monthWeeks
import com.platinum20.dashboard.ui.screens.listStartFor
import com.platinum20.dashboard.ui.screens.listMonthAt
import com.platinum20.dashboard.ui.screens.agendaEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

/** L'Agenda a mese (bozza «A2», Antonio 2026-12-03): caselle, barre dei giorni lunghi, conteggio del mese. */
class AgendaMonthTest {
    init { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Rome")) }
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 3)
    private val now = today.atTime(9, 0)
    private fun ms(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()
    private fun ev(id: Long, title: String, from: LocalDateTime, to: LocalDateTime) =
        CalendarEvent(id, title, ms(from), ms(to), false, "", 0xFF336699.toInt())

    private fun entries(vararg events: CalendarEvent) =
        agendaEntries(Agenda.build(events = events.toList(), now = now, zone = zone).ahead(), today, zone = zone, months = true, nowMs = ms(now))

    @Test
    fun cosePerGiornoEBarrePerGliEventiLunghi() {
        val e = entries(
            ev(1, "Cena da Luca", today.atTime(21, 0), today.atTime(23, 0)),
            ev(2, "Reunion", today.atTime(10, 0), today.plusDays(7).atTime(9, 0)),
            ev(3, "Dentista", today.plusDays(2).atTime(15, 0), today.plusDays(2).atTime(16, 0)),
        )
        val page = monthPage(YearMonth.of(2026, 12), e, zone)
        assertEquals(listOf("Cena da Luca"), page.items[today]?.map { it.text })
        assertEquals("21:00–23:00", page.items[today]?.single()?.detail)
        assertEquals("21:00", page.items[today]?.single()?.lead)
        // La Reunion è una barra sola (niente «Fine» nella casella del 10), contata una volta.
        assertEquals(1, page.spans.size)
        assertEquals(today.plusDays(7), page.spans.single().end)
        assertTrue(page.items[today.plusDays(7)].isNullOrEmpty())
        assertEquals(3, page.count)
        // Il 5 dicembre la bolla mostra la barra che lo attraversa e il dentista.
        assertEquals(listOf("Reunion", "Dentista"), page.dayRows(today.plusDays(2)).map { it.second.text })
        // Gennaio non ha niente di dicembre.
        assertEquals(0, monthPage(YearMonth.of(2027, 1), e, zone).count)
    }

    @Test
    fun barreDivisePerSettimanaSuCorsieLibere() {
        val row = AgendaItem("x", AgendaKind.EVENT, java.time.LocalDate.EPOCH, 0L)
        val reunion = MonthSpan("a", "Reunion", 0, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 10), row)
        val vacanza = MonthSpan("b", "Vacanza", 0, LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 8), row)
        val festival = MonthSpan("c", "Festival", 0, LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 15), row)
        val weeks = monthWeeks(YearMonth.of(2026, 12), listOf(reunion, vacanza, festival))
        // Dicembre 2026 comincia di martedì: 5 settimane, la prima con il lunedì vuoto.
        assertEquals(5, weeks.size)
        assertEquals(null, weeks[0].days[0])
        assertEquals(LocalDate.of(2026, 12, 1), weeks[0].days[1])
        // Prima settimana: Reunion da gio (3) a dom (6) sulla corsia 0, la vacanza la domenica sulla 1.
        val first = weeks[0].spans.first { it.span.key == "a" }
        assertEquals(Triple(3, 6, 0), Triple(first.from, first.to, first.lane))
        assertEquals(1, weeks[0].spans.first { it.span.key == "b" }.lane)
        // Seconda settimana: la Reunion continua da lunedì a giovedì 10, il festival comincia domenica 13.
        val second = weeks[1].spans.associate { it.span.key to (it.from to it.to) }
        assertEquals(0 to 3, second["a"])
        assertEquals(0 to 1, second["b"])
        assertEquals(6 to 6, second["c"])
        assertEquals(2, weeks[1].lanes)
    }

    @Test
    fun caselleNomiEMese() {
        assertEquals(3 to 0, cellFit(listOf(1, 1, 1), 3))
        assertEquals(2 to 2, cellFit(listOf(1, 1, 1, 1), 3))
        // Un nome su due righe ne prende due: in 4 righe ci stanno tutte, in 3 una sola e «+2».
        assertEquals(3 to 0, cellFit(listOf(2, 1, 1), 4))
        assertEquals(1 to 2, cellFit(listOf(2, 1, 1), 3))
        assertEquals(0 to 2, cellFit(listOf(1, 1), 0))
        assertEquals(1, labelLines("Natale", 9))
        assertEquals(2, labelLines("Psichiatra", 9))
        assertEquals("Dicembre", monthTitle(YearMonth.of(2026, 12), today))
        assertEquals("Gennaio 2027", monthTitle(YearMonth.of(2027, 1), today))
        assertEquals("1 impegno", monthCountLabel(1))
        val range = monthRange(listOf(LocalDate.of(2026, 10, 2)), today)
        assertEquals(YearMonth.of(2026, 10), range.first())
        assertEquals(YearMonth.of(2027, 12), range.last())
        // Indietro fin dove il calendario è letto, anche senza niente in quei mesi.
        assertEquals(YearMonth.of(2025, 6), monthRange(listOf(LocalDate.of(2026, 10, 2)), today, LocalDate.of(2025, 6, 20)).first())
    }

    @Test
    fun nomiCortiNelleCaselle() {
        val row = AgendaItem("x", AgendaKind.EVENT, java.time.LocalDate.EPOCH, 0L)
        val shift = AgendaItem("s", AgendaKind.SHIFT, java.time.LocalDate.EPOCH, 0L, event = CalendarEvent(-5, "Turno", ms(today.atTime(7, 0)), ms(today.atTime(12, 30)), false, "", 0))
        assertEquals("Turno 7–12:30", monthShort("Turno su Chiara e Debora", shift, zone))
        assertEquals(1, labelLines("Natale", 9))
        assertEquals(2, labelLines("Turno 7–12", 9))
        assertEquals(3, labelLines("Compleanno di Marta", 9))
        assertEquals(3, labelLines("Treno per Pescara Centrale", 9))
        assertEquals("Dentista", monthShort("Dentista", row))
        val train = AgendaItem("t", AgendaKind.TRIP, java.time.LocalDate.EPOCH, 0L, event = CalendarEvent(9, "Treno", 0, 1, false, "", 0,
            trip = com.platinum20.dashboard.calendar.Trip("Bari", "Pescara Centrale", "IC 614")))
        assertEquals("Treno per Pescara Centrale", monthShort("Treno per Pescara Centrale", train))
    }

    @Test
    fun tornandoAllaListaDalMeseGuardato() {
        assertEquals(LocalDate.of(2027, 1, 1), listStartFor(YearMonth.of(2027, 1), today))
        assertEquals(LocalDate.of(2026, 11, 1), listStartFor(YearMonth.of(2026, 11), today))
        assertEquals(null, listStartFor(YearMonth.of(2026, 12), today))
        assertEquals(null, listStartFor(null, today))
        // Il contrario: dalla lista il mese si apre su quello della riga in cima.
        val days = listOf(null, LocalDate.of(2026, 10, 30), LocalDate.of(2027, 1, 2))
        assertEquals(YearMonth.of(2026, 10), listMonthAt(days, 0))
        assertEquals(YearMonth.of(2027, 1), listMonthAt(days, 2))
        assertEquals(null, listMonthAt(days, 5))
    }

    /** Antonio, 2026-12-07: finita «Reunion con Morgan» la sua corsia restava vuota e Natale finiva in «+1». */
    @Test
    fun coseDelGiornoNelleCorsieLibere() {
        val row = AgendaItem("x", AgendaKind.EVENT, java.time.LocalDate.EPOCH, 0L)
        val morgan = MonthSpan("m", "Reunion con Morgan", 0, LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 23), row)
        val sara = MonthSpan("s", "Sara", 0, LocalDate.of(2026, 12, 17), LocalDate.of(2027, 1, 3), row)
        val week = monthWeeks(YearMonth.of(2026, 12), listOf(morgan, sara))[3]
        // Lun 21 – mer 23: tutte e due; da giovedì 24 la corsia 0 è libera, la 1 no.
        assertEquals(listOf(true, true), week.lanesAt(0))
        assertEquals(listOf(false, true), week.lanesAt(4))
        // Natale va nella corsia libera, il resto sotto la barra.
        val plan = cellPlan(week.lanesAt(4), listOf(1, 1), room = 3)
        assertEquals(listOf(0), plan.inLanes)
        assertEquals(2, plan.top)
        assertEquals(1 to 0, plan.below to plan.more)
        // Ultima settimana: niente barre dopo il 31 = si parte dall'alto.
        assertEquals(emptyList<Boolean>(), monthWeeks(YearMonth.of(2026, 12), listOf(morgan))[4].lanesAt(3))
        // Anche i giorni del mese dopo ci sono, per il numero grigio.
        assertEquals(LocalDate.of(2027, 1, 3), monthWeeks(YearMonth.of(2026, 12), emptyList())[4].all[6])
    }

    @Test
    fun domenicheEFesteRosse() {
        val row = AgendaItem("x", AgendaKind.EVENT, java.time.LocalDate.EPOCH, 0L)
        assertTrue(isDayOff("Festività pubblica"))
        assertTrue(!isDayOff("Ricorrenza"))
        assertTrue(redDay(LocalDate.of(2026, 12, 27), emptyList()))
        assertTrue(!redDay(LocalDate.of(2026, 12, 24), emptyList()))
        assertTrue(redDay(LocalDate.of(2026, 12, 25), listOf(MonthItem("n", "Natale", 0, "", row, holiday = true, dayOff = true))))
    }
}
