package com.platinum20.dashboard

import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.notes.snoozed
import com.platinum20.dashboard.sim.Allowance
import com.platinum20.dashboard.sim.SimStatus
import com.platinum20.dashboard.today.Greeting
import com.platinum20.dashboard.ui.screens.calendarCountLabel
import com.platinum20.dashboard.ui.screens.gigaPerDay
import com.platinum20.dashboard.ui.screens.habitTodoLine
import com.platinum20.dashboard.ui.screens.sameTodo
import com.platinum20.dashboard.ui.screens.todoLine
import com.platinum20.dashboard.weather.CurrentWeather
import com.platinum20.dashboard.weather.DailyPoint
import com.platinum20.dashboard.weather.HourlyPoint
import com.platinum20.dashboard.weather.WeatherText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Home e Da fare (versione 3 delle scelte del 1 dicembre 2026). */
class HomeDaFareV3Test {
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 12, 2)
    private fun ms(d: LocalDate, h: Int = 9) = d.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun laRigaDiUnaCosaDaFare() {
        val old = TaskItem(1, "Tagliando", createdAt = ms(today.minusDays(12)), place = "Decathlon")
        assertEquals("⌖ Decathlon · da 12 giorni", todoLine(old, today, zone = zone).text)
        val steps = TaskItem(2, "Trasloco", createdAt = ms(today), notes = "[x] scatole\n[ ] furgone\n[x] chiavi\n[ ] luce")
        assertEquals("2 di 4", todoLine(steps, today, zone = zone).text)
        val notes = TaskItem(3, "Regalo", createdAt = ms(today), notes = "libro di cucina")
        assertEquals("✎ libro di cucina", todoLine(notes, today, zone = zone).text)
    }

    @Test fun rimandataTanteVolteInArancio() {
        var t = TaskItem(4, "Bolletta", createdAt = ms(today), dueAt = ms(today.plusDays(1)))
        t = t.snoozed(ms(today.plusDays(2))).snoozed(ms(today.plusDays(3)))
        assertEquals(2, t.snoozes)
        val line = todoLine(t, today, zone = zone)
        assertTrue(line.text!!.contains("rimandata 2 volte"))
        assertTrue(line.urgent)
    }

    @Test fun doppioni() {
        assertTrue(sameTodo("Comprare il latte", " comprare  il latte."))
        assertFalse(sameTodo("Latte", "Pane"))
        val t = TaskItem(5, "Latte", createdAt = ms(today))
        assertTrue(todoLine(t, today, twin = true, zone = zone).text!!.startsWith("c'è due volte"))
    }

    @Test fun abitudineOraEUltimaVolta() {
        val h = Habit(1, "Leggere", done = setOf(today.minusDays(2)), remindAt = LocalTime.of(21, 0))
        assertEquals("Manca oggi · alle 21 · ultima volta lunedì", habitTodoLine(h, today.atTime(9, 0))?.text)
        val ieri = Habit(2, "Correre", done = setOf(today.minusDays(1)), remindAt = LocalTime.of(7, 30))
        assertEquals("Manca oggi · alle 7:30", habitTodoLine(ieri, today.atTime(9, 0))?.text)
    }

    @Test fun numeriConLaParola() {
        assertEquals("9 a dicembre", calendarCountLabel(9, today))
        assertEquals("3 ad aprile", calendarCountLabel(3, LocalDate.of(2027, 4, 1)))
    }

    @Test fun ilSalutoDiceLaProssimaCosa() {
        val now = ms(today, 15)
        val events = listOf(
            com.platinum20.dashboard.calendar.CalendarEvent(1, "Pranzo", ms(today, 13), ms(today, 14), false, "", 0),
            com.platinum20.dashboard.calendar.CalendarEvent(2, "Dentista", ms(today, 18), ms(today, 19), false, "", 0),
        )
        assertEquals("18:00 Dentista", Greeting.nextToday(events, now, zone))
        assertEquals("Buon pomeriggio · 18:00 Dentista", Greeting.subtitle(15, today, Greeting.nextToday(events, now, zone)))
        assertEquals("Buon pomeriggio · dicembre", Greeting.subtitle(15, today, null))
        // Un nome lungo si taglia a parola intera e la riga resta una.
        val long = Greeting.subtitle(8, today, "12:00 Turno su Debora e Chiara")
        assertEquals("Buongiorno · 12:00 Turno su Debora e…", long)
        assertTrue(long.length <= Greeting.SUBTITLE_MAX)
    }

    @Test fun gigaAlGiorno() {
        val s = SimStatus(data = Allowance(12.0, 50.0), renewal = today.plusDays(8))
        assertEquals("circa 1,5 GB al giorno fino al 10", gigaPerDay(s, today))
        // "all'8", non "al 8"; e con tanti giga la riga non serve.
        val eight = java.time.LocalDate.of(2026, 12, 8)
        assertEquals("circa 1,0 GB al giorno fino all'8", gigaPerDay(SimStatus(data = Allowance(6.0, 50.0), renewal = eight), eight.minusDays(6)))
        assertNull(gigaPerDay(SimStatus(data = Allowance(188.0, 200.0), renewal = eight), eight.minusDays(6)))
        assertNull(gigaPerDay(SimStatus(data = Allowance(0.0, unlimited = true), renewal = today.plusDays(3)), today))
    }

    @Test fun meteoChe() {
        val now = today.atTime(14, 0)
        fun cur(code: Int, wind: Double = 5.0, rain: Double = 0.0) = CurrentWeather(now, 12.0, 11.0, 70, code, true, wind, 0, rain, 1010.0)
        fun hour(h: Int, code: Int, p: Int = 0) = HourlyPoint(today.atTime(h, 0), 12.0, code, p, true)
        val day = DailyPoint(today, 3, 14.0, 8.0, 20, 0.0, today.atTime(7, 10), today.atTime(16, 34), 20.0, 1.0)
        val storm = WeatherText.nowNote(cur(3), listOf(hour(15, 3), hour(17, 95)), day, emptyList(), now)!!
        assertEquals("ϟ temporale alle 17", storm.text)
        assertTrue(storm.urgent)
        assertEquals("vento 45 km/h", WeatherText.nowNote(cur(3, wind = 45.0), listOf(hour(15, 3)), day, emptyList(), now)?.text)
        val rain = WeatherText.nowNote(cur(63, rain = 1.0), listOf(hour(15, 63, 80), hour(16, 63, 70), hour(17, 3, 10)), day, emptyList(), now)
        assertEquals("smette verso le 17:00", rain?.text)
        assertEquals("tramonto 16:34", WeatherText.nowNote(cur(0), emptyList(), day, emptyList(), today.atTime(16, 0))?.text)
        assertEquals("forte", WeatherText.rainAmount(14.0))
        assertNull(WeatherText.rainAmount(0.0))
    }
}
