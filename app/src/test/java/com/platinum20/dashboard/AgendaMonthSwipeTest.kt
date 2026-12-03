package com.platinum20.dashboard

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.ui.screens.AgendaMonthView
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.timelineEntries
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Sfogliare il mese avanti e indietro per più di un anno non deve far cadere l'app (Antonio, 1.695: crashava). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xxhdpi")
class AgendaMonthSwipeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun sfogliaIMesiSenzaCadere() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val now = LocalDateTime.now()
        fun ms(d: LocalDateTime) = d.atZone(zone).toInstant().toEpochMilli()
        var id = 1L
        val events = buildList {
            // Ogni settimana per 14 mesi: turni, cene, un evento lungo a cavallo dei mesi, giornate intere di più giorni.
            for (w in 0 until 62) {
                val d = today.plusWeeks(w.toLong())
                add(CalendarEvent(id++, "Turno su Chiara e Debora", ms(d.atTime(7, 0)), ms(d.atTime(12, 0)), false, "", 0xFF7A5AF8.toInt()))
                add(CalendarEvent(id++, "Cena da Luca", ms(d.plusDays(1).atTime(21, 0)), ms(d.plusDays(1).atTime(23, 0)), false, "", 0))
                add(CalendarEvent(id++, "Reunion lunghissima", ms(d.plusDays(3).atTime(8, 0)), ms(d.plusDays(12).atTime(9, 0)), false, "", 0xFF4F8FC4.toInt()))
                val utc = java.time.ZoneOffset.UTC
                add(CalendarEvent(id++, "Vacanza", d.plusDays(5).atStartOfDay(utc).toInstant().toEpochMilli(),
                    d.plusDays(9).atStartOfDay(utc).toInstant().toEpochMilli(), true, "", 0xFFC9A25A.toInt()))
                add(CalendarEvent(id++, "Notte", ms(d.plusDays(2).atTime(23, 30)), ms(d.plusDays(3).atTime(6, 0)), false, "", 0))
            }
        }
        val entries = timelineEntries(dueDays(emptyList(), emptyList(), events, now = now, zone = zone, withToday = true, endRows = true), today, months = true)
        compose.setContent { AgendaMonthView(entries, today, PaddingValues()) { _, _ -> } }
        compose.waitForIdle()
        repeat(15) {
            compose.onRoot().performTouchInput { swipeLeft() }
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
        repeat(18) {
            compose.onRoot().performTouchInput { swipeRight() }
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
        // Le pagine accanto sono già composte: basta che ce ne sia almeno una.
        org.junit.Assert.assertTrue(compose.onAllNodesWithText("impegn", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
