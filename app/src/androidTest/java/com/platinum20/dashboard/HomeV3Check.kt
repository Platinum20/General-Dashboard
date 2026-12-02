package com.platinum20.dashboard

import android.graphics.Bitmap
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.sim.Allowance
import com.platinum20.dashboard.sim.SimStatus
import com.platinum20.dashboard.today.Invite
import com.platinum20.dashboard.ui.screens.CanvasCard
import com.platinum20.dashboard.ui.screens.InvitesRow
import com.platinum20.dashboard.ui.screens.LaterCard
import com.platinum20.dashboard.ui.screens.SimPanel
import com.platinum20.dashboard.ui.screens.WeatherNowCompact
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.jottings
import com.platinum20.dashboard.ui.screens.looseItems
import com.platinum20.dashboard.ui.screens.pending
import com.platinum20.dashboard.ui.screens.todos
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import com.platinum20.dashboard.weather.CurrentWeather
import com.platinum20.dashboard.weather.DailyPoint
import com.platinum20.dashboard.weather.Forecast
import com.platinum20.dashboard.weather.HourlyPoint
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Home e Da fare (versione 3 delle scelte del 1 dicembre) su un emulatore vero, in ogni tema: la card Da fare con
 * importante, luogo, passi, rimandata, doppioni, da N giorni, abitudini con l'ora e l'ultima volta, la lista con cosa
 * manca; il meteo con il temporale; i giga al giorno; la riga arancione coi verbi. Foto in agenda-check/<run>.
 */
@RunWith(AndroidJUnit4::class)
class HomeV3Check {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val instr get() = InstrumentationRegistry.getInstrumentation()

    private fun shot(name: String) {
        compose.mainClock.advanceTimeBy(1500)
        Thread.sleep(1200)
        val dir = File(instr.targetContext.getExternalFilesDir(null), "agenda-check").apply { mkdirs() }
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b ->
                File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }.onFailure { Log.e("AgendaCheck", "shot $name failed", it) }
        Log.i("AgendaCheck", "shot $name")
    }

    @Test
    fun homeInOgniTema() {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        fun ms(d: LocalDate, h: Int = 9) = d.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
        val tasks = listOf(
            TaskItem(1, "Rinnovare la carta d'identità", createdAt = ms(today), important = true),
            TaskItem(2, "Scarpe da corsa", createdAt = ms(today.minusDays(3)), place = "Decathlon"),
            TaskItem(3, "Trasloco", createdAt = ms(today), notes = "[x] scatole\n[ ] furgone\n[x] chiavi\n[ ] luce"),
            TaskItem(4, "Bolletta luce", createdAt = ms(today), dueAt = ms(today, 20), snoozes = 3),
            TaskItem(5, "Comprare il latte", createdAt = ms(today)),
            TaskItem(6, "comprare il latte", createdAt = ms(today)),
            TaskItem(7, "Sistemare la cantina", createdAt = ms(today.minusDays(26))),
        )
        val habits = listOf(
            Habit(1, "Leggere", done = setOf(today.minusDays(2)), remindAt = LocalTime.of(21, 0)),
            Habit(2, "Palestra", done = setOf(today.minusDays(1), today.minusDays(2)), perWeek = 3),
        )
        val notes = listOf(Note(9, "Spesa\n[ ] pane\n[x] uova\n[ ] mele\n[ ] caffè\n[ ] zucchero", updatedAt = 1))
        val loose = looseItems(dueDays(tasks, emptyList(), emptyList(), withToday = true, endRows = true), emptyList(), today)
        val cur = CurrentWeather(now, 12.0, 10.0, 70, 3, true, 12.0, 0, 0.0, 1010.0)
        val hours = (1..6).map { HourlyPoint(now.plusHours(it.toLong()).withMinute(0), 12.0, if (it == 3) 95 else 3, 30, true) }
        val forecast = Forecast("Bari", 41.1, 16.9, System.currentTimeMillis(), cur, hours,
            listOf(DailyPoint(today, 95, 15.0, 8.0, 80, 14.0, today.atTime(7, 0), today.atTime(16, 34), 30.0, 1.0)))
        val sim = SimStatus(data = Allowance(12.0, 50.0), minutes = Allowance(0.0, unlimited = true), credit = 4.5, renewal = today.plusDays(8), at = System.currentTimeMillis())
        var theme by mutableStateOf(AppTheme.DYNAMIC)
        compose.setContent {
            GeneralDashboardTheme(theme) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InvitesRow(listOf(Invite.SHIFTS, Invite.SIM, Invite.AUTOFILL), {}, {}, {})
                        CanvasCard(Modifier.fillMaxWidth()) { WeatherNowCompact(forecast, loading = false) }
                        LaterCard(loose.pending().todos(), loose.jottings(), onOpen = {}, habits = habits, notes = notes)
                        CanvasCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { SimPanel(sim) } }
                    }
                }
            }
        }
        compose.waitForIdle()
        val night = (instr.targetContext.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val mode = if (night) "scuro" else "chiaro"
        for (t in listOf(AppTheme.DYNAMIC, AppTheme.CANVAS, AppTheme.AMOLED)) {
            compose.runOnUiThread { theme = t }
            shot("v3-${t.name.lowercase()}-$mode")
        }
        Log.i("AgendaCheck", "done")
    }
}
