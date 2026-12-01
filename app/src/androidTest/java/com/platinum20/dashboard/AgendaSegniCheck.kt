package com.platinum20.dashboard

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.AgendaPill
import com.platinum20.dashboard.ui.screens.TimelineRow
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.timelineEntries
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * I segni dell'Agenda (versione 1 delle scelte del 1 dicembre) su un emulatore vero, nei tre temi chiari e
 * scuri: le righe vere della linea del tempo con dati finti. Foto in agenda-check/<run>.
 */
@RunWith(AndroidJUnit4::class)
class AgendaSegniCheck {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val instr get() = InstrumentationRegistry.getInstrumentation()

    private fun shot(name: String) {
        compose.mainClock.advanceTimeBy(1500)
        Thread.sleep(600)
        val dir = File(instr.targetContext.getExternalFilesDir(null), "agenda-check").apply { mkdirs() }
        runCatching {
            val window = compose.activity.window
            val view = window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            val done = CountDownLatch(1)
            PixelCopy.request(window, bitmap, { done.countDown() }, Handler(Looper.getMainLooper()))
            done.await(5, TimeUnit.SECONDS)
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }.onFailure { Log.e("AgendaCheck", "shot $name failed", it) }
        Log.i("AgendaCheck", "shot $name")
    }

    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now()
    private fun at(day: LocalDate, h: Int, m: Int = 0) = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private fun utc(day: LocalDate) = day.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun sample(): List<com.platinum20.dashboard.ui.screens.TimelineEntry> {
        val now = today.atTime(13, 0)
        val d1 = today.plusDays(1)
        val d2 = today.plusDays(2)
        val d3 = today.plusDays(3)
        val d5 = today.plusDays(5)
        val week = today.plusDays(7)
        val events = listOf(
            CalendarEvent(-5, "Turno · Debora", at(today, 7), at(today, 12), false, "", 0, people = 1),
            CalendarEvent(10, "Palestra", at(today, 15), at(today, 16, 30), false, "FitActive", 0xFF4A90D9.toInt()),
            CalendarEvent(11, "Dentista", at(today, 16), at(today, 17), false, "Via Sparano 20", 0xFF4A90D9.toInt(), alertMinutes = listOf(30)),
            CalendarEvent(12, "Riunione progetto", at(today, 18), at(today, 19), false, "Ufficio", 0xFF4A90D9.toInt(),
                tentative = true, rrule = "FREQ=WEEKLY", guests = listOf("Marco", "Sara")),
            CalendarEvent(13, "Colloquio", at(d1, 10), at(d1, 11), false, "https://meet.google.com/abc-defg-hij", 0xFF4A90D9.toInt()),
            CalendarEvent(14, "Cena da Luca", at(d1, 20), at(d1, 22), false, "Via Roma 3", 0xFF4A90D9.toInt(), cancelled = true),
            CalendarEvent(15, "Matrimonio", utc(d2), utc(d2.plusDays(1)), true, "", 0xFFE0A100.toInt(), rrule = "FREQ=YEARLY", firstBegin = utc(d2.minusYears(5))),
            CalendarEvent(16, "Treno per Roma Termini", at(d3, 8, 10), at(d3, 12, 10), false, "", 0,
                Trip("Bari Centrale", "Roma Termini", "Frecciarossa 9542", "7", "16A")),
            CalendarEvent(17, "Treno per Bari Centrale", at(d5, 17), at(d5, 21, 5), false, "", 0,
                Trip("Roma Termini", "Bari Centrale", "Intercity 705", via = listOf("Foggia"))),
            CalendarEvent(-6, "Turno · Chiara", at(week, 9), at(week, 14), false, "", 0, people = 1),
            CalendarEvent(18, "Cinema", at(week.plusDays(1), 21), at(week.plusDays(1), 23), false, "", 0xFF4A90D9.toInt()),
        )
        val parcels = listOf(
            Parcel(1, "Cuffie", "TBA123456789012", expected = today, window = "fra le 14 e le 16"),
            Parcel(2, "Scarpe", "JJD0001234567", pickup = "Locker Via Roma"),
            Parcel(3, "Libro", news = today.minusDays(6)),
            Parcel(4, "Giacca", returning = true, expected = d2),
        )
        val groups = dueDays(emptyList(), parcels, events, now = now, zone = zone, withToday = true, endRows = true)
        return timelineEntries(groups, today, zone, months = true, marks = true, nowMs = now.atZone(zone).toInstant().toEpochMilli()).map { it.first }
    }

    @Test
    fun agendaInOgniTema() {
        val entries = sample()
        entries.forEach { Log.i("AgendaCheck", "${it.text} | ${it.trip?.middle ?: it.detail} | week=${it.week} free=${it.freeBefore} note=${it.dayNote} fin=${it.finished}") }
        lateinit var list: LazyListState
        var theme by mutableStateOf(AppTheme.DYNAMIC)
        var pills by mutableStateOf(false)
        compose.setContent {
            GeneralDashboardTheme(theme) {
                list = remember { LazyListState() }
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    LazyColumn(state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 48.dp, bottom = 200.dp)) {
                        itemsIndexed(entries, key = { i, e -> "${e.key}#$i" }) { i, e ->
                            TimelineRow(e, top = i > 0, bottom = i < entries.lastIndex, onClick = {}, start = 0.dp)
                        }
                    }
                    if (pills) {
                        AgendaPill("↑ 2 nuove", Modifier.align(Alignment.TopCenter).padding(top = 52.dp)) {}
                        AgendaPill("Oggi ↑", Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp)) {}
                    }
                }
            }
        }
        compose.waitForIdle()
        fun scroll(index: Int) {
            compose.runOnUiThread { kotlinx.coroutines.MainScope().launch { list.scrollToItem(index) } }
            compose.mainClock.advanceTimeBy(500); Thread.sleep(500)
        }
        val night = (instr.targetContext.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val mode = if (night) "scuro" else "chiaro"
        for (t in listOf(AppTheme.DYNAMIC, AppTheme.CANVAS, AppTheme.AMOLED)) {
            compose.runOnUiThread { theme = t; pills = false }
            scroll(0)
            shot("${t.name.lowercase()}-$mode-1-oggi")
            scroll(8)
            shot("${t.name.lowercase()}-$mode-2-dopo")
            scroll(16)
            shot("${t.name.lowercase()}-$mode-3-avanti")
            compose.runOnUiThread { pills = true }
            shot("${t.name.lowercase()}-$mode-4-pillole")
        }
        Log.i("AgendaCheck", "done")
    }
}
