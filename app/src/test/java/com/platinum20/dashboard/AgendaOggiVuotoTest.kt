package com.platinum20.dashboard

import com.platinum20.dashboard.agenda.AgendaDay
import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.ui.screens.withoutEmptyToday
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** Card Agenda in Home (Antonio, 2026-11-26): se oggi non ha niente, niente OGGI; si parte dal primo giorno con qualcosa. */
class AgendaOggiVuotoTest {
    private val today = LocalDate.of(2026, 11, 26)
    private val header = AgendaItem("today", AgendaKind.TODAY, today, Long.MIN_VALUE)
    private val tomorrow = AgendaDay(today.plusDays(1), listOf(AgendaItem("x", AgendaKind.EVENT, today.plusDays(1), 0L)))

    @Test fun oggiVuotoSparisce() {
        val groups = listOf(AgendaDay(today, listOf(header)), tomorrow)
        assertEquals(listOf(tomorrow), groups.withoutEmptyToday(today))
    }

    @Test fun oggiConQualcosaResta() {
        val oggi = AgendaDay(today, listOf(header, AgendaItem("y", AgendaKind.EVENT, today, 1L)))
        assertEquals(listOf(oggi, tomorrow), listOf(oggi, tomorrow).withoutEmptyToday(today))
    }
}
