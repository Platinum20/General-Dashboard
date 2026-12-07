package com.platinum20.dashboard

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.PaddingValues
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
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.AgendaView
import com.platinum20.dashboard.ui.screens.AgendaViewSwitch
import com.platinum20.dashboard.ui.screens.AgendaWeekView
import com.platinum20.dashboard.ui.screens.AgendaYearView
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.pastDays
import com.platinum20.dashboard.ui.screens.timelineEntries
import com.platinum20.dashboard.ui.screens.withoutLoose
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

/**
 * Foto delle viste Settimana e Anno dell'Agenda (Antonio, 2026-12-08) e delle quattro icone in alto, con turni,
 * treni, una vacanza e un turno che passa la mezzanotte. Parte solo con `-Ptour=true`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-night-xxhdpi")
class AgendaWeekYearTour {
    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val outDir = File(System.getProperty("tour.dir") ?: "build/tour", "agenda-settimana-anno").apply { mkdirs() }
    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.now(zone)
    private val first = today.withDayOfMonth(1)
    private fun at(d: LocalDate, h: Int, m: Int = 0) = d.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("tour") == "true")
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
    }

    private fun events(): List<CalendarEvent> = buildList {
        var id = -10L
        (0 until first.lengthOfMonth()).forEach { i ->
            val d = first.plusDays(i.toLong())
            if (d.dayOfWeek.value != 1) add(CalendarEvent(id--, "Turno su Debora e Chiara", at(d, if (i % 3 == 0) 17 else 7), at(d, if (i % 3 == 0) 22 else 12, if (i % 4 == 0) 30 else 0), false, "", 0xFF7A5AF8.toInt()))
        }
        add(CalendarEvent(1, "Psichiatra dottor Rossi", at(first.plusDays(11), 10), at(first.plusDays(11), 11), false, "", 0xFF4FB3D9.toInt()))
        add(CalendarEvent(2, "Compleanno di Claude Pirelli", at(first.plusDays(12), 0), at(first.plusDays(13), 0), true, "", 0xFFE0A100.toInt()))
        add(CalendarEvent(3, "Treno per Pescara", at(first.plusDays(13), 13, 55), at(first.plusDays(13), 17), false, "", 0xFF2E9E5B.toInt(), trip = Trip("Bari Centrale", "Pescara Centrale", "IC 614")))
        add(CalendarEvent(4, "Treno per Taranto", at(first.plusDays(19), 9), at(first.plusDays(19), 10), false, "", 0xFF2E9E5B.toInt(), trip = Trip("Bari Centrale", "Taranto", "R 4512")))
        add(CalendarEvent(6, "Turno su Marco", at(today.plusDays(1), 22), at(today.plusDays(2), 3), false, "", 0xFF7A5AF8.toInt()))
        add(CalendarEvent(7, "Barbiere da Pino", at(today, 10), at(today, 10, 30), false, "", 0xFF4FB3D9.toInt()))
        add(CalendarEvent(8, "Dentista", at(today, 10, 15), at(today, 11), false, "", 0xFFE0A100.toInt()))
        add(CalendarEvent(5, "Vacanza in Puglia", at(first.plusDays(5), 0), at(first.plusDays(8), 0), true, "", 0xFFC9A25A.toInt()))
    }

    private fun shot(name: String, scale: Float, view: AgendaView) {
        RuntimeEnvironment.setFontScale(scale)
        val now = today.atTime(9, 0)
        val evs = events()
        val entries = timelineEntries((pastDays(emptyList(), emptyList(), evs, now = now, zone = zone, withToday = true) +
            dueDays(emptyList(), emptyList(), evs, now = now, zone = zone, withToday = true, endRows = true)).withoutLoose(), today, zone, months = true)
        compose.setContent {
            GeneralDashboardTheme(AppTheme.CANVAS) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.foundation.layout.Box(Modifier.padding(8.dp)) { AgendaViewSwitch(view) {} }
                        if (view == AgendaView.WEEK) AgendaWeekView(entries, today, PaddingValues(top = 8.dp, bottom = 24.dp), null, null, {}, {}, {}, {}) { _, _ -> }
                        else AgendaYearView(entries, today, PaddingValues(top = 8.dp, bottom = 24.dp), null, null, {}) {}
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun settimana() = shot("01_settimana", 1f, AgendaView.WEEK)
    @Test fun settimanaGrande() = shot("02_settimana_grande", 1.3f, AgendaView.WEEK)
    @Test fun anno() = shot("03_anno", 1f, AgendaView.YEAR)
}
