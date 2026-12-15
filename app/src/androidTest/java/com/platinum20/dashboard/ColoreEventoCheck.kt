package com.platinum20.dashboard

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.ActionBubble
import com.platinum20.dashboard.ui.screens.ActionBubbleLayer
import com.platinum20.dashboard.ui.screens.AgendaView
import com.platinum20.dashboard.ui.screens.EventDetailScreen
import com.platinum20.dashboard.ui.screens.NotesScreen
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * Il colore di un evento dal tieni premuto (Agenda) e da Altro nella pagina (Antonio 2026-12-15): con un evento
 * vero nel calendario dell'emulatore, il fumetto deve avere la fila «Colore». Foto e log in agenda-check/<run>.
 */
@RunWith(AndroidJUnit4::class)
class ColoreEventoCheck {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val instr get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instr.targetContext
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now(zone)
    private val account = "colore@example.com"

    private val mode get() = if ((context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES) "scuro" else "chiaro"

    private fun shot(name: String) {
        compose.mainClock.advanceTimeBy(1500)
        Thread.sleep(1500)
        val dir = File(context.getExternalFilesDir(null), "agenda-check").apply { mkdirs() }
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b ->
                File(dir, "$name-$mode.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        Log.i("AgendaCheck", "shot $name")
    }

    private fun asSync(uri: Uri) = uri.buildUpon()
        .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account)
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
        .build()

    private fun seed(): Long {
        val cr = context.contentResolver
        cr.delete(asSync(CalendarContract.Calendars.CONTENT_URI), "${CalendarContract.Calendars.NAME} = ?", arrayOf("Colore"))
        val cal = ContentUris.parseId(cr.insert(asSync(CalendarContract.Calendars.CONTENT_URI), ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, account)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.NAME, "Colore")
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "Colore")
            put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFF7B5CFF.toInt())
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, account)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, zone.id)
        })!!)
        val start = today.plusDays(1).atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
        return ContentUris.parseId(cr.insert(asSync(CalendarContract.Events.CONTENT_URI), ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, cal)
            put(CalendarContract.Events.TITLE, "Cena colorata")
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.DTEND, start + 3_600_000L)
            put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
        })!!)
    }

    private fun logBubble(tag: String) {
        val titles = ActionBubble.actions?.map { it.title + (if (it.chips.isNotEmpty()) "[${it.chips.size}]" else "") }
        Log.i("AgendaCheck", "$tag bubble=$titles")
    }

    @Test
    fun colore() {
        val id = runCatching { seed() }.onFailure { Log.e("AgendaCheck", "seed failed", it) }.getOrDefault(0L)
        instr.runOnMainSync { AppSettings.init(context); AppSettings.setAgendaView(AgendaView.LIST) }
        var page by mutableStateOf(false)
        compose.setContent {
            GeneralDashboardTheme(AppTheme.DYNAMIC) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    if (page) EventDetailScreen(id, 0, 0, onBack = {}) else NotesScreen(PaddingValues(), onBack = {}, onOpenNote = {})
                    ActionBubbleLayer()
                }
            }
        }
        compose.waitForIdle()
        Thread.sleep(5000)
        runCatching {
            compose.onAllNodesWithText("Cena colorata", substring = true)[0].performTouchInput { longClick() }
            compose.waitForIdle()
        }.onFailure { Log.w("AgendaCheck", "long press failed: ${it.message}") }
        logBubble("subito")
        Thread.sleep(3000)
        compose.waitForIdle()
        logBubble("dopo 3s")
        shot("colore-1-tieni-premuto")
        compose.runOnUiThread { ActionBubble.dismiss(); page = true }
        compose.waitForIdle()
        Thread.sleep(4000)
        runCatching {
            compose.onAllNodesWithContentDescription("Altro")[0].performClick()
            compose.waitForIdle()
        }.onFailure { Log.w("AgendaCheck", "Altro failed: ${it.message}") }
        Thread.sleep(1500)
        logBubble("altro")
        shot("colore-2-altro")
    }
}
