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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.ActionBubbleLayer
import com.platinum20.dashboard.ui.screens.CaptureFeedbackLayer
import com.platinum20.dashboard.ui.screens.EventDetailScreen
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** L'anno di nascita scritto nella pagina di un compleanno: si salva davvero nel calendario? (2026-12-16) */
@RunWith(AndroidJUnit4::class)
class CompleanniCheck {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val instr get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instr.targetContext
    private val zone = ZoneId.systemDefault()

    private fun shot(name: String) {
        Thread.sleep(1200)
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
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT)
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
        .build()

    private fun calendar(): Long {
        val cr = context.contentResolver
        cr.delete(asSync(CalendarContract.Calendars.CONTENT_URI), "${CalendarContract.Calendars.NAME} = ?", arrayOf("Personale"))
        val v = ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.NAME, "Personale")
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "Personale")
            put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFFD50000.toInt())
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, ME)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, zone.id)
        }
        return ContentUris.parseId(cr.insert(asSync(CalendarContract.Calendars.CONTENT_URI), v)!!)
    }

    private fun utc(day: LocalDate) = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Come lo crea PromemoriaMove: tutto il giorno, UTC, regola + durata, senza fine. Senza sync adapter (come l'app). */
    private fun birthday(cal: Long, title: String, day: LocalDate): Long {
        val v = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, cal)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DTSTART, utc(day))
            put(CalendarContract.Events.RRULE, "FREQ=YEARLY")
            put(CalendarContract.Events.DURATION, "P1D")
            put(CalendarContract.Events.ALL_DAY, 1)
            put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
        }
        return ContentUris.parseId(context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, v)!!)
    }

    private fun log(tag: String, id: Long) {
        runCatching {
            context.contentResolver.query(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id),
                arrayOf(CalendarContract.Events.DTSTART, CalendarContract.Events.RRULE, CalendarContract.Events.DURATION,
                    CalendarContract.Events.DTEND, CalendarContract.Events.LAST_DATE, CalendarContract.Events.DELETED),
                null, null, null,
            )?.use { c ->
                if (!c.moveToFirst()) { Log.i("AgendaCheck", "$tag id=$id MISSING"); return@use }
                Log.i("AgendaCheck", "$tag id=$id canvasYear=${com.platinum20.dashboard.calendar.BirthYears.get(context, id)} start=${Instant.ofEpochMilli(c.getLong(0))} rrule=${c.getString(1)} dur=${c.getString(2)} " +
                    "dtend=${c.getString(3)} last=${c.getString(4)} deleted=${c.getInt(5)}")
            }
            val now = System.currentTimeMillis()
            val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(b, now - 400L * 86_400_000L); ContentUris.appendId(b, now + 400L * 86_400_000L)
            context.contentResolver.query(b.build(), arrayOf(CalendarContract.Instances.BEGIN), "${CalendarContract.Instances.EVENT_ID} = ?", arrayOf(id.toString()), null)?.use { c ->
                val list = buildList { while (c.moveToNext()) add(Instant.ofEpochMilli(c.getLong(0)).toString().take(10)) }
                Log.i("AgendaCheck", "$tag instances=$list")
            }
        }.onFailure { Log.e("AgendaCheck", "$tag log failed", it) }
    }

    @Test
    fun anno() {
        NotesStore.init(context)
        val today = LocalDate.now(zone)
        val cal = calendar()
        val a = birthday(cal, "Compleanno di Marta", today.plusDays(10))
        val b = birthday(cal, "Compleanno di Luca", today.plusDays(20))
        log("A-prima", a)

        var page by mutableStateOf(0L)
        compose.setContent {
            GeneralDashboardTheme(AppTheme.DYNAMIC) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    val p = page
                    if (p != 0L) key(p) { EventDetailScreen(p, 0, 0, onBack = {}) }
                    ActionBubbleLayer()
                    CaptureFeedbackLayer(onNotes = false)
                }
            }
        }
        com.platinum20.dashboard.capture.CaptureFeedback.active = true
        fun open(id: Long) {
            compose.runOnUiThread { page = 0L }
            compose.waitForIdle()
            compose.runOnUiThread { page = id }
            compose.waitForIdle()
            Thread.sleep(2500)
            compose.waitForIdle()
        }
        val field = hasSetTextAction() and (hasText("anno", substring = true) or hasAnyDescendant(hasText("che anno", substring = true)))
        fun type(year: String): Boolean = runCatching {
            val n = compose.onAllNodes(field, useUnmergedTree = true)
            Log.i("AgendaCheck", "year fields=${n.fetchSemanticsNodes().size}")
            // Il primo è il titolo ("Compleanno…"): la riga della torta è l'ultima.
            val last = n.fetchSemanticsNodes().size - 1
            n[last].performClick(); n[last].performTextInput(year); true
        }.getOrElse { Log.e("AgendaCheck", "type failed", it); false }

        open(a); open(a); shot("compleanno-01-prima")
        // 1) Scrive l'anno e aspetta sulla pagina.
        if (type("1990")) {
            compose.mainClock.advanceTimeBy(2000); Thread.sleep(3000); compose.waitForIdle()
            shot("compleanno-02-scritto")
        }
        log("A-dopo", a)
        open(a); shot("compleanno-03-riaperto")
        log("A-riaperto", a)

        // 2) Scrive l'anno ed esce subito dalla pagina.
        open(b)
        if (type("1985")) compose.runOnUiThread { page = 0L }
        compose.waitForIdle(); Thread.sleep(3000)
        log("B-uscito-subito", b)
    }

    private companion object {
        const val ACCOUNT = "Canvas prova"
        const val ME = "antonio@example.com"
    }
}
