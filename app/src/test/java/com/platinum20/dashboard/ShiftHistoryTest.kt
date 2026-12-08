package com.platinum20.dashboard

import com.platinum20.dashboard.shifts.PayMonth
import com.platinum20.dashboard.shifts.Shift
import com.platinum20.dashboard.shifts.ShiftEarning
import com.platinum20.dashboard.shifts.ShiftPay
import org.junit.Assert.assertEquals
import org.junit.Test

/** Dopo un'uscita da Creators Pro il venduto dei mesi scorsi si riprende: quali mesi richiedere. */
class ShiftHistoryTest {
    private val day = 86_400_000L
    private fun month(id: String, start: Long, shifts: Int = 10) =
        PayMonth(id, start, start + 30 * day - 1, 0.0, 0.0, shifts, 0.0, 0.0, 0, "paid")
    private val sep = month("sep", 0)
    private val oct = month("oct", 30 * day)
    private val nov = month("nov", 60 * day, shifts = 0)

    @Test fun monthsWithoutPayAreAskedAgain() {
        val pay = listOf(ShiftEarning("a", 31 * day, 31 * day + 5, 100.0, 12.0, 0.12, 5.0))
        // Ottobre ha già i turni, novembre non ne ha: settembre va richiesto.
        assertEquals(listOf("oct", "nov"), ShiftPay.monthsDone(listOf(sep, oct, nov), pay))
        assertEquals(listOf("nov"), ShiftPay.monthsDone(listOf(sep, oct, nov), emptyList()))
    }

    @Test fun pastMonthsWithoutShiftsGetTheTimeline() {
        val shifts = listOf(Shift("s", 32 * day, 32 * day + 5))
        val missing = ShiftPay.shiftMonthsMissing(listOf(sep, oct, nov), shifts, before = 90 * day)
        assertEquals(listOf(sep.start to sep.end), missing)
        // Il mese in corso no: lo chiede già la lettura normale.
        assertEquals(emptyList<Pair<Long, Long>>(), ShiftPay.shiftMonthsMissing(listOf(sep), emptyList(), before = 10 * day))
    }

    @Test fun atMostTheMostRecentMonths() {
        val many = (0 until 20).map { month("m$it", it * 30 * day) }
        val missing = ShiftPay.shiftMonthsMissing(many, emptyList(), before = 1000 * day, max = 3)
        assertEquals(listOf(19, 18, 17).map { many[it].start to many[it].end }, missing)
    }
}
