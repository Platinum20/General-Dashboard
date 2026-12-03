package com.platinum20.dashboard

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.AgendaMonthView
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
 * Foto della vista a mese dell'Agenda con turni, treni e nomi lunghi, anche col testo del telefono più grande
 * (Antonio, 1.698: i nomi finivano coi puntini invece di andare a capo). Parte solo con `-Ptour=true`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-night-xxhdpi")
class AgendaMonthTour {
    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val outDir = File(System.getProperty("tour.dir") ?: "build/tour", "agenda-mese").apply { mkdirs() }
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
        add(CalendarEvent(5, "Vacanza in Puglia", at(first.plusDays(5), 0), at(first.plusDays(8), 0), true, "", 0xFFC9A25A.toInt()))
    }

    private fun shot(name: String, scale: Float) {
        RuntimeEnvironment.setFontScale(scale)
        val now = today.atTime(9, 0)
        val evs = events()
        val entries = timelineEntries((pastDays(emptyList(), emptyList(), evs, now = now, zone = zone, withToday = true) +
            dueDays(emptyList(), emptyList(), evs, now = now, zone = zone, withToday = true, endRows = true)).withoutLoose(), today, zone, months = true)
        compose.setContent {
            GeneralDashboardTheme(AppTheme.CANVAS) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AgendaMonthView(entries, today, PaddingValues(top = 24.dp, bottom = 24.dp)) { _, _ -> }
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

    @Test fun testoNormale() = shot("01_normale", 1f)
    @Test fun testoGrande() = shot("02_grande", 1.3f)
}
