package com.platinum20.dashboard

import com.platinum20.dashboard.today.BriefKind
import com.platinum20.dashboard.ui.screens.RowDot
import com.platinum20.dashboard.ui.screens.TimelineEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import com.platinum20.dashboard.notes.TaskItem
import java.time.LocalDate
import java.time.ZoneId

/** Il pallino colorato per tipo al posto dell'icona nelle righe del calendario (Antonio, 2026-11-11). */
class RowDotTest {
    @Test fun eventKeepsItsCalendarColor() {
        val e = TimelineEntry("e", BriefKind.EVENT, "Cena", null, color = 0xFF112233.toInt())
        assertEquals(0xFF112233.toInt(), e.dotColor())
    }

    @Test fun eventWithoutColorUsesTheEventDot() {
        assertEquals(RowDot.EVENT.argb(0), TimelineEntry("e", BriefKind.EVENT, "Cena", null).dotColor())
    }

    @Test fun otherKindsIgnoreTheCalendarColor() {
        val train = TimelineEntry("t", BriefKind.EVENT, "Treno", null, color = 0xFF112233.toInt(), dot = RowDot.TRAIN)
        assertEquals(RowDot.TRAIN.argb(0), train.dotColor())
    }

    @Test fun kindsMapToTheirDot() {
        assertEquals(RowDot.TASK, RowDot.of(BriefKind.TASK))
        assertEquals(RowDot.DATE, RowDot.of(BriefKind.DATE))
        assertEquals(RowDot.HABIT, RowDot.of(BriefKind.HABIT))
        assertEquals(RowDot.NOTE, RowDot.of(BriefKind.FREE))
    }

    @Test fun everyTypeHasItsOwnColor() {
        val colors = RowDot.entries.map { it.argb(0) }
        assertEquals(colors.size, colors.toSet().size)
        assertNotEquals(RowDot.TASK.argb(0), RowDot.NOTE.argb(0))
    }

    /** Il giorno ha il suo numero nel cerchio sulla linea, solo sulla prima riga di quel giorno. */
    @Test fun dayHeaderCarriesItsNumber() {
        val zone = ZoneId.of("Europe/Rome")
        val today = LocalDate.of(2026, 11, 11)
        fun at(d: LocalDate, h: Int) = d.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
        val day = today.minusDays(3)
        val rows = listOf(taskRow(1, "A", at(day, 9), day), taskRow(2, "B", at(day, 10), day))
        val entries = com.platinum20.dashboard.ui.screens.agendaEntries(listOf(com.platinum20.dashboard.agenda.AgendaDay(day, rows, past = true)), today, zone).map { it.first }
        assertEquals(listOf(8, null), entries.map { it.dayNumber })
    }
}
