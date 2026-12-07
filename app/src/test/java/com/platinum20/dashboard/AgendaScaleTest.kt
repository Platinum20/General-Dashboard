package com.platinum20.dashboard

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.ui.screens.AgendaScale
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.timelineEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

/** L'Agenda col tempo che si vede (proposta C, 2026-12-07): tutti i giorni e spazi in scala logaritmica. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AgendaScaleTest {
    init { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Rome")) }
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 7)
    private fun at(day: LocalDate, h: Int, m: Int = 0) = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    @Test fun scalaLogaritmica() {
        assertEquals(0f, AgendaScale.dp(0), 0.01f)
        assertEquals(16f, AgendaScale.dp(60), 0.01f)
        assertEquals(32f, AgendaScale.dp(180), 0.01f)
        // Cresce sempre, ma piano: una settimana non è 168 volte un'ora.
        assertTrue(AgendaScale.dp(24 * 60) > AgendaScale.dp(5 * 60))
        assertTrue(AgendaScale.dp(7 * 24 * 60) < 130f)
    }

    @Test fun tuttiIGiorniESpazi() {
        val now = today.atTime(8, 0)
        val dentist = CalendarEvent(1, "Dentista", at(today, 9), at(today, 10), false, "", 0)
        val lunch = CalendarEvent(2, "Pranzo", at(today, 13), at(today, 14), false, "", 0)
        val drinks = CalendarEvent(3, "Aperitivo", at(today.plusDays(3), 18), at(today.plusDays(3), 20), false, "", 0)
        val groups = dueDays(emptyList(), emptyList(), listOf(dentist, lunch, drinks), now = now, zone = zone, withToday = true)
        val entries = timelineEntries(groups, today, zone, months = true, marks = true, nowMs = at(today, 8)).map { it.first }
        // Martedì e mercoledì ci sono, vuoti, con «libero».
        val empty = entries.filter { it.emptyDay }
        assertEquals(listOf(AgendaScale.emptyKey(today.plusDays(1)), AgendaScale.emptyKey(today.plusDays(2))), empty.map { it.key })
        assertTrue(empty.all { it.dayNote == "libero" && it.dayLabel != null })
        val byText = entries.associateBy { it.text }
        // Fra Dentista (finisce alle 10) e Pranzo (alle 13): lo spazio di 3 ore.
        assertEquals(AgendaScale.dp(180), byText.getValue("Pranzo").gapBefore, 0.01f)
        // Mercoledì vuoto sopra il giovedì: tratteggio alto un giorno; poi la mattina fino alle 18.
        val thu = byText.getValue("Aperitivo")
        assertTrue(thu.gapDashed)
        assertEquals(AgendaScale.dp(24 * 60), thu.gapAboveDay, 0.01f)
        assertEquals(AgendaScale.dp(18 * 60), thu.gapBefore, 0.01f)
        // Anche la durata: l'aperitivo (2 h) è più alto del dentista (1 h).
        assertTrue(thu.trip!!.middleMinDp() > byText.getValue("Dentista").trip!!.middleMinDp())
        // Nella card in Home niente di tutto questo.
        val home = timelineEntries(groups, today, zone, nowMs = at(today, 8)).map { it.first }
        assertFalse(home.any { it.emptyDay || it.gapBefore > 0f || it.trip?.scaledMid != null })
    }
}
