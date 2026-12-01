package com.platinum20.dashboard

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.calendar.shiftEvent
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.shifts.Shift
import com.platinum20.dashboard.ui.screens.TimelineCard
import com.platinum20.dashboard.ui.screens.TimelineRow
import com.platinum20.dashboard.ui.screens.calendarCardCut
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.keepJoinsWhole
import com.platinum20.dashboard.ui.screens.pastDays
import com.platinum20.dashboard.ui.screens.timelineEntries
import com.platinum20.dashboard.ui.screens.withoutLoose
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

/**
 * Foto dell'Agenda con un esempio di ogni tipo di voce (2026-12-01, revisione richiesta da Antonio): la pagina
 * intera (passato e futuro) e la card in Home, con le funzioni vere ([dueDays], [timelineEntries], [TimelineRow]).
 * Parte solo con `-Ptour=true` (workflow "Screenshot").
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h2200dp-night-xxhdpi")
class AgendaTour {
    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val outDir = File(System.getProperty("tour.dir") ?: "build/tour", "agenda").apply { mkdirs() }
    private val zone = ZoneId.of("Europe/Rome")
    private val now: LocalDateTime = LocalDate.now(zone).atTime(16, 0)
    private val today = now.toLocalDate()
    private fun at(day: Int, h: Int, m: Int = 0) = today.plusDays(day.toLong()).atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private fun ev(id: Long, title: String, from: Long, to: Long, place: String = "", color: Int = 0xFF2E9E8F.toInt(), allDay: Boolean = false, trip: Trip? = null) =
        CalendarEvent(id, title, from, to, allDay, place, color, trip = trip)

    private val events: List<CalendarEvent> by lazy {
        listOf(
            ev(1, "Treno", at(-3, 11, 30), at(-3, 12, 30), trip = Trip("Taranto", "Bari Centrale", "Regionale 4512")),
            shiftEvent(Shift("s1", at(-1, 17), at(-1, 22), "Turno · Chiara Stefane, Debora Martini", "cp:1", listOf("Chiara Stefane"))),
            ev(2, "Matrimoniooo", at(0, 0), at(1, 0), allDay = true, color = 0xFF4F8FC4.toInt()),
            ev(3, "Cena da Luca", at(0, 21), at(0, 23), "Via Roma 3, Bari"),
            ev(4, "ELEPHANT PARK w/ Derrick May", at(0, 23, 30), at(1, 6), "Elephant Park, Contrada Pizziferro, Monopoli", 0xFF6FA3AC.toInt()),
            ev(5, "Treno", at(1, 13, 55), at(1, 17), trip = Trip("Bari Centrale", "Pescara Centrale", "Intercity 614", "7", "2D")),
            shiftEvent(Shift("s2", at(1, 7), at(1, 12), "Turno · Debora Martini, Chiara Stefane", "cp:1")),
            ev(6, "Reunion con Morgan e Adriano", at(2, 8), at(9, 9), color = 0xFF4F8FC4.toInt()),
            ev(7, "Dentista", at(4, 15), at(4, 16), "Via Sparano 10"),
            ev(8, "Vacanza in Puglia", at(5, 0), at(8, 0), allDay = true, color = 0xFFC9A25A.toInt()),
            ev(9, "Festival a Bologna", at(12, 10), at(14, 22), color = 0xFF7A5AF8.toInt()),
        )
    }
    private val tasks = listOf(
        TaskItem(10, "Chiamare il commercialista", dueAt = at(0, 18)),
        TaskItem(11, "Compleanno di Marta", dueAt = at(3, 0), allDay = true, repeat = com.platinum20.dashboard.notes.Repeat.YEARLY, firstYear = today.year - 34),
        TaskItem(12, "Pagare la bolletta", done = true, dueAt = at(-3, 9), doneAt = at(-3, 10)),
        TaskItem(13, "Scadenza assicurazione", dueAt = at(6, 0), allDay = true),
    )
    private val parcels = listOf(
        Parcel(20, "Zalando", expected = today),
        Parcel(21, "Amazon", expected = today.minusDays(1)),
        Parcel(22, "Decathlon", deliveredOn = today.minusDays(3)),
    )

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("tour") == "true")
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
    }

    private fun save(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun due() = dueDays(tasks, parcels, events, now = now, zone = zone, simRenewal = today.plusDays(1), withToday = true, endRows = true)

    @Test
    fun paginaIntera() {
        val past = pastDays(tasks, parcels, events, now = now, zone = zone, withToday = true)
        val entries = timelineEntries((past + due()).withoutLoose(), today, zone, months = true)
        compose.setContent {
            GeneralDashboardTheme(AppTheme.CANVAS) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(vertical = 24.dp)) {
                        entries.forEachIndexed { i, (e, _) ->
                            TimelineRow(e, top = i > 0, bottom = i < entries.lastIndex, onClick = {}, start = 16.dp)
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        save("01_pagina")
    }

    @Test
    fun cardInHome() {
        val all = timelineEntries(due().withoutLoose(), today, zone)
        val todayCount = all.count { it.second.day == today && !it.first.past }
        val (later, _) = calendarCardCut(all.drop(todayCount).map { it.second.day }, today)
        val shown = all.take(todayCount + later).map { it.first }.keepJoinsWhole()
        compose.setContent {
            GeneralDashboardTheme(AppTheme.CANVAS) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(16.dp)) {
                        TimelineCard("Agenda", shown, onOpen = {}, empty = "Niente in programma.", count = "9 a fine mese")
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        save("02_card")
    }
}
