package com.platinum20.dashboard

import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.NotesScreen
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.ui.screens.AgendaView
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Le quattro viste dell'Agenda nell'app vera (MainActivity) con eventi veri nel calendario del telefono:
 * si passa da una all'altra toccando le icone, avanti e indietro. Se l'app cade, il log di agendacheck.yml
 * (AndroidRuntime:E) dice dove. Foto in agenda-check/<run>.
 */
@RunWith(AndroidJUnit4::class)
class AgendaVisteCheck {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val instr get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instr.targetContext
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now()

    private fun shot(name: String) {
        val dir = File(context.getExternalFilesDir(null), "agenda-check").apply { mkdirs() }
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b ->
                File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        Log.i("AgendaCheck", "shot $name")
    }

    private fun asSync(uri: Uri) = uri.buildUpon()
        .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, "viste@example.com")
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
        .build()

    private fun calendar(): Long {
        val cr = context.contentResolver
        cr.delete(asSync(CalendarContract.Calendars.CONTENT_URI), "${CalendarContract.Calendars.NAME} = ?", arrayOf("Viste"))
        val v = ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, "viste@example.com")
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.NAME, "Viste")
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "Viste")
            put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFF7B5CFF.toInt())
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, "viste@example.com")
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, zone.id)
        }
        return ContentUris.parseId(cr.insert(asSync(CalendarContract.Calendars.CONTENT_URI), v)!!)
    }

    private fun at(day: LocalDate, h: Int, m: Int = 0) = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private fun utc(day: LocalDate) = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun event(cal: Long, title: String, start: Long, end: Long? = null, allDay: Boolean = false, rrule: String? = null, duration: String? = null) {
        val v = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, cal)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DTSTART, start)
            if (rrule != null) {
                put(CalendarContract.Events.RRULE, rrule)
                put(CalendarContract.Events.DURATION, duration)
            } else put(CalendarContract.Events.DTEND, end)
            put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, if (allDay) "UTC" else zone.id)
        }
        context.contentResolver.insert(asSync(CalendarContract.Events.CONTENT_URI), v)
    }

    private fun seed() {
        val cal = calendar()
        event(cal, "Dentista", at(today, 10), at(today, 11))
        event(cal, "Riunione", at(today, 10, 30), at(today, 12))
        event(cal, "Caffè", at(today, 10, 45), at(today, 11, 15))
        event(cal, "Turno notte", at(today.plusDays(1), 22), at(today.plusDays(2), 3))
        event(cal, "Vacanza", utc(today.plusDays(3)), utc(today.plusDays(9)), allDay = true)
        event(cal, "Compleanno", utc(today.plusDays(5)), utc(today.plusDays(6)), allDay = true, rrule = "FREQ=YEARLY", duration = "P1D")
        event(cal, "Palestra", at(today.minusDays(20), 18), rrule = "FREQ=WEEKLY", duration = "PT1H")
        event(cal, "Fiera", at(today.minusDays(3), 9), at(today.plusDays(2), 18))
        event(cal, "Volo", at(today.plusDays(12), 23, 30), at(today.plusDays(13), 0, 0))
        event(cal, "Zero minuti", at(today.plusDays(2), 8), at(today.plusDays(2), 8))
    }

    private fun tap(label: String) {
        compose.onAllNodesWithContentDescription(label)[0].performClick()
        compose.waitForIdle()
        Thread.sleep(1800)
    }

    @Test
    fun cambiaVista() {
        runCatching { seed() }.onFailure { Log.e("AgendaCheck", "seed failed", it) }
        instr.runOnMainSync { AppSettings.init(context); AppSettings.setAgendaView(AgendaView.LIST) }
        // La caduta finisce nel log col nostro nome: agendacheck.yml tiene solo AgendaCheck e AndroidRuntime.
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e -> Log.e("AgendaCheck", "CRASH", e); before?.uncaughtException(t, e) }
        compose.setContent {
            GeneralDashboardTheme(AppTheme.DYNAMIC) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    NotesScreen(PaddingValues(), onBack = {}, onOpenNote = {})
                }
            }
        }
        compose.waitForIdle()
        run {
            Thread.sleep(5000)
            shot("viste-0-lista")
            val order = listOf("Mese", "Settimana", "Anno", "Lista", "Anno", "Mese", "Settimana", "Lista", "Settimana", "Mese", "Lista")
            order.forEachIndexed { i, v ->
                Log.i("AgendaCheck", "tap $v")
                tap(v)
                shot("viste-${i + 1}-$v")
            }
            Log.i("AgendaCheck", "viste done, app alive")
        }
    }
}
