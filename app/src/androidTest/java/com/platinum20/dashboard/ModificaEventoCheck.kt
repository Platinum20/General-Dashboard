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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.shifts.Shift
import com.platinum20.dashboard.shifts.ShiftEarning
import com.platinum20.dashboard.shifts.ShiftParse
import com.platinum20.dashboard.shifts.ShiftPay
import com.platinum20.dashboard.shifts.ShiftStore
import com.platinum20.dashboard.ui.screens.ActionBubble
import com.platinum20.dashboard.ui.screens.ActionBubbleLayer
import com.platinum20.dashboard.ui.screens.CaptureFeedbackLayer
import com.platinum20.dashboard.ui.screens.EventDetailScreen
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Le pagine vere degli eventi, un tipo per volta, con eventi veri nel calendario dell'emulatore
 * (Modifica evento, 2026-12-03: prima e dopo reali). Foto in agenda-check/<run>.
 */
@RunWith(AndroidJUnit4::class)
class ModificaEventoCheck {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val instr get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instr.targetContext
    private val zone = ZoneId.systemDefault()

    private val mode get() = if ((context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES) "scuro" else "chiaro"

    private fun shot(name: String, wait: Long = 1500) {
        compose.mainClock.advanceTimeBy(wait)
        Thread.sleep(1500)
        val dir = File(context.getExternalFilesDir(null), "agenda-check").apply { mkdirs() }
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b ->
                File(dir, "$name-$mode.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }.onFailure { Log.e("AgendaCheck", "shot $name failed", it) }
        Log.i("AgendaCheck", "shot $name")
    }

    private fun asSync(uri: Uri) = uri.buildUpon()
        .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT)
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
        .build()

    private fun calendar(name: String, access: Int, color: Int): Long {
        val cr = context.contentResolver
        cr.delete(asSync(CalendarContract.Calendars.CONTENT_URI), "${CalendarContract.Calendars.NAME} = ?", arrayOf(name))
        val v = ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.NAME, name)
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, name)
            put(CalendarContract.Calendars.CALENDAR_COLOR, color)
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, access)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, ME)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, zone.id)
        }
        return ContentUris.parseId(cr.insert(asSync(CalendarContract.Calendars.CONTENT_URI), v)!!)
    }

    private fun at(day: LocalDate, h: Int, m: Int = 0) = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private fun utc(day: LocalDate) = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun event(
        cal: Long, title: String, start: Long, end: Long? = null, allDay: Boolean = false, place: String = "",
        notes: String = "", rrule: String? = null, duration: String? = null, organizer: String? = null, alarm: Int? = null,
    ): Long {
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
            put(CalendarContract.Events.EVENT_LOCATION, place)
            put(CalendarContract.Events.DESCRIPTION, notes)
            if (organizer != null) {
                put(CalendarContract.Events.ORGANIZER, organizer)
                put(CalendarContract.Events.HAS_ATTENDEE_DATA, 1)
                put(CalendarContract.Events.GUESTS_CAN_MODIFY, 0)
            }
            if (alarm != null) put(CalendarContract.Events.HAS_ALARM, 1)
        }
        val id = ContentUris.parseId(context.contentResolver.insert(asSync(CalendarContract.Events.CONTENT_URI), v)!!)
        if (alarm != null) context.contentResolver.insert(asSync(CalendarContract.Reminders.CONTENT_URI), ContentValues().apply {
            put(CalendarContract.Reminders.EVENT_ID, id)
            put(CalendarContract.Reminders.MINUTES, alarm)
            put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
        })
        if (organizer != null) listOf(
            Triple("Paola Rinaldi", organizer, CalendarContract.Attendees.RELATIONSHIP_ORGANIZER),
            Triple("Antonio", ME, CalendarContract.Attendees.RELATIONSHIP_ATTENDEE),
            Triple("Marco Leone", "marco@example.com", CalendarContract.Attendees.RELATIONSHIP_ATTENDEE),
            Triple("Giulia Sarti", "giulia@example.com", CalendarContract.Attendees.RELATIONSHIP_ATTENDEE),
        ).forEach { (name, mail, rel) ->
            context.contentResolver.insert(asSync(CalendarContract.Attendees.CONTENT_URI), ContentValues().apply {
                put(CalendarContract.Attendees.EVENT_ID, id)
                put(CalendarContract.Attendees.ATTENDEE_NAME, name)
                put(CalendarContract.Attendees.ATTENDEE_EMAIL, mail)
                put(CalendarContract.Attendees.ATTENDEE_RELATIONSHIP, rel)
                put(CalendarContract.Attendees.ATTENDEE_TYPE, CalendarContract.Attendees.TYPE_REQUIRED)
                put(CalendarContract.Attendees.ATTENDEE_STATUS,
                    if (mail == ME) CalendarContract.Attendees.ATTENDEE_STATUS_ACCEPTED else CalendarContract.Attendees.ATTENDEE_STATUS_ACCEPTED)
            })
        }
        return id
    }

    private fun shift(today: LocalDate): Long {
        val s = Shift("mod1", at(today, 14), at(today, 20), "Turno · Debora Martini, Chiara Stefane", "cp:1", listOf("Vincenzo Rossi"))
        context.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
            .putString("shifts", ShiftParse.toJson(listOf(s)))
            .putString("pay", ShiftPay.toJson(listOf(ShiftEarning("mod1", s.start, s.end, sold = 0.0, earned = 0.0, percent = 0.10, hours = 0.0))))
            .commit()
        ShiftStore::class.java.getDeclaredField("appContext").apply { isAccessible = true }.set(null, null)
        ShiftStore.init(context)
        return s.eventId
    }

    private sealed interface Screen {
        data class Page(val id: Long, val begin: Long = 0, val end: Long = 0) : Screen
        data class Edit(val id: Long) : Screen
        data object None : Screen
    }

    private fun tap(text: String): Boolean = runCatching {
        compose.onAllNodesWithText(text, substring = false)[0].performClick()
        compose.waitForIdle()
        true
    }.getOrElse { Log.w("AgendaCheck", "tap $text failed: ${it.message}"); false }

    /** Il blocco colorato (si tocca e apre il Quando): l'unico che si tocca e dice "giorni"/"ore". */
    private fun tapHero(): Boolean = runCatching {
        compose.onAllNodes(hasClickAction() and hasText("TRA ", substring = true))[0].performClick()
        compose.waitForIdle()
        true
    }.getOrElse { Log.w("AgendaCheck", "hero failed: ${it.message}"); false }

    private fun tapStarting(text: String): Boolean = runCatching {
        compose.onAllNodesWithText(text, substring = true)[0].performClick()
        compose.waitForIdle()
        true
    }.getOrElse { Log.w("AgendaCheck", "tap $text failed: ${it.message}"); false }

    private fun hideKeyboard() {
        compose.runOnUiThread {
            val view = compose.activity.window.decorView
            (context.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
                .hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
        Thread.sleep(600)
    }

    private fun tapButton(label: String): Boolean = runCatching {
        compose.onAllNodesWithContentDescription(label)[0].performClick()
        compose.waitForIdle()
        true
    }.getOrElse { Log.w("AgendaCheck", "button $label failed: ${it.message}"); false }

    @Test
    fun dopo() {
        NotesStore.init(context)
        val today = LocalDate.now(zone)
        val mine = calendar("Personale", CalendarContract.Calendars.CAL_ACCESS_OWNER, 0xFFD50000.toInt())
        val birthdays = calendar("Compleanni", CalendarContract.Calendars.CAL_ACCESS_READ, 0xFF0B8043.toInt())
        val ev = event(mine, "Andare a prendere Sara", at(today.plusDays(2), 18, 30), at(today.plusDays(2), 19, 30),
            place = "Stazione ferroviaria di Taranto", alarm = 30)
        val multi = event(mine, "Vacanza in Puglia", utc(today.plusDays(3)), utc(today.plusDays(6)), allDay = true, place = "Ostuni")
        val monday = today.minusDays(((today.dayOfWeek.value + 6) % 7).toLong() + 7)
        val gym = event(mine, "Palestra", at(monday, 19), rrule = "FREQ=WEEKLY;BYDAY=MO,TH", duration = "PT1H30M",
            place = "Palestra Fit Center", alarm = 60)
        val invite = event(mine, "Riunione condominio", at(today.plusDays(4), 21), at(today.plusDays(4), 22, 30),
            place = "Via Dante 12", organizer = "paola@example.com", alarm = 30)
        val train = event(mine, "Treno per Roma Termini", at(today.plusDays(2), 7, 12), at(today.plusDays(2), 11, 5),
            place = "Taranto", notes = "Frecciarossa 9352\nCarrozza 4, Posto 11B\nPNR ABC123")
        val bday = event(birthdays, "Compleanno di Luca", utc(today.plusDays(5)), utc(today.plusDays(6)), allDay = true,
            rrule = "FREQ=YEARLY", duration = "P1D")
        val turno = shift(today)

        var screen by mutableStateOf<Screen>(Screen.None)
        compose.setContent {
            GeneralDashboardTheme(AppTheme.DYNAMIC) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    when (val s = screen) {
                        is Screen.Page -> key(s) { EventDetailScreen(s.id, s.begin, s.end, onBack = {}) }
                        is Screen.Edit -> Box(Modifier.fillMaxSize())
                        Screen.None -> Box(Modifier.fillMaxSize())
                    }
                    ActionBubbleLayer()
                    CaptureFeedbackLayer(onNotes = false)
                }
            }
        }
        compose.waitForIdle()
        com.platinum20.dashboard.capture.CaptureFeedback.active = true
        fun open(id: Long, begin: Long = 0, end: Long = 0) {
            compose.runOnUiThread { ActionBubble.dismiss(); screen = Screen.None }
            compose.waitForIdle()
            compose.runOnUiThread { screen = Screen.Page(id, begin, end) }
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1500)
            Thread.sleep(2500)
            compose.waitForIdle()
        }
        // Il primo giro scalda il calendario: la prima pagina altrimenti arriva vuota.
        open(ev); open(ev); shot("01-evento-pagina")
        if (tapStarting("Andare a prendere")) shot("02-evento-titolo", 2000)
        hideKeyboard()
        open(ev)
        if (tapHero()) shot("03-evento-ora", 2500)
        open(ev)
        if (tapStarting("Avviso 30")) {
            shot("04-evento-avviso", 2500)
            Thread.sleep(1500)
            // Il chip si preme con l'azione di accessibilità: il tocco simulato cadeva fuori dal fumetto che entra.
            if (runCatching {
                    compose.onAllNodesWithText("1 ora")[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                    compose.waitForIdle()
                }.onFailure { Log.w("AgendaCheck", "chip failed: ${it.message}") }.isSuccess) {
                Thread.sleep(2500)
                runCatching {
                    CalendarContract.Reminders.query(context.contentResolver, ev, arrayOf(CalendarContract.Reminders.MINUTES))?.use { c ->
                        val list = buildList { while (c.moveToNext()) add(c.getInt(0)) }
                        Log.i("AgendaCheck", "reminders after tap=$list")
                    }
                }
                shot("04b-evento-annulla", 800)
            }
        }
        open(ev)
        if (tapStarting("Non si ripete")) shot("04c-evento-ripete", 2500)
        open(ev)
        if (tapButton("Altro")) shot("04d-evento-altro", 2500)
        open(multi); shot("05-piu-giorni-pagina")
        if (tapHero()) shot("06-piu-giorni-ora", 2500)
        open(gym); shot("07-ripete-pagina")
        // Una volta della serie fra due settimane: «Solo questa volta» crea l'eccezione, «Tutte le volte» sposta la serie.
        fun gymAt(weeks: Long) = at(monday.plusWeeks(weeks), 19).let { it to it + 90 * 60_000L }
        fun logSeries(tag: String) = runCatching {
            context.contentResolver.query(CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events._ID, CalendarContract.Events.ORIGINAL_ID, CalendarContract.Events.ORIGINAL_INSTANCE_TIME,
                    CalendarContract.Events.DTSTART, CalendarContract.Events.DURATION, CalendarContract.Events.ALL_DAY),
                "${CalendarContract.Events._ID} = ? OR ${CalendarContract.Events.ORIGINAL_ID} = ?", arrayOf(gym.toString(), gym.toString()), null)?.use { c ->
                while (c.moveToNext()) Log.i("AgendaCheck", "$tag id=${c.getLong(0)} orig=${c.getString(1)} inst=${c.getString(2)} start=${c.getLong(3)} dur=${c.getString(4)} allDay=${c.getInt(5)}")
            }
        }.onFailure { Log.w("AgendaCheck", "series query failed: ${it.message}") }
        // Prove dirette sull'eccezione: quale forma accetta il provider (il messaggio d'errore finisce nel registro).
        run {
            val probe = event(mine, "Prova serie", at(monday, 8), rrule = "FREQ=DAILY", duration = "PT1H")
            val inst = at(monday.plusDays(2), 8)
            val w = com.platinum20.dashboard.calendar.EventEdits.When(monday.plusDays(2).atTime(9, 0), monday.plusDays(2).atTime(10, 0), false)
            val base = com.platinum20.dashboard.calendar.EventEdits.exceptionValues(inst, false, w, zone)
            val variants = linkedMapOf(
                "app" to base,
                "senzaDurata" to base + (CalendarContract.Events.DURATION to null),
                "senzaOriginalAllDay" to base - CalendarContract.Events.ORIGINAL_ALL_DAY,
                "soloInizioFine" to mapOf(CalendarContract.Events.ORIGINAL_INSTANCE_TIME to inst, CalendarContract.Events.DTSTART to base[CalendarContract.Events.DTSTART], CalendarContract.Events.DTEND to base[CalendarContract.Events.DTEND]),
            )
            var day = 2L
            variants.forEach { (name, v0) ->
                val i2 = at(monday.plusDays(day), 8)
                val v = v0 + (CalendarContract.Events.ORIGINAL_INSTANCE_TIME to i2)
                val cv = android.content.ContentValues()
                v.forEach { (k, x) -> when (x) { null -> cv.putNull(k); is Long -> cv.put(k, x); is Int -> cv.put(k, x); else -> cv.put(k, x.toString()) } }
                val r = runCatching { context.contentResolver.insert(android.content.ContentUris.withAppendedId(CalendarContract.Events.CONTENT_EXCEPTION_URI, probe), cv) }
                Log.i("AgendaCheck", "probe $name -> ${r.getOrNull()} ${r.exceptionOrNull()?.let { it.javaClass.simpleName + ": " + it.message }}")
                day++
            }
        }
        Log.i("AgendaCheck", "gym instance two weeks=${gymAt(2).first} three weeks=${gymAt(3).first}")
        gymAt(2).let { (b, e) -> open(gym, b, e) }
        if (tapHero()) {
            shot("07b-ripete-ora", 2500)
            tap("Tutto il giorno"); tap("Fatto")
            Thread.sleep(2500); compose.waitForIdle()
            logSeries("solo questa volta:")
            shot("07c-ripete-solo-questa", 800)
        }
        gymAt(3).let { (b, e) -> open(gym, b, e) }
        if (tapHero()) {
            tap("Tutte le volte"); shot("07d-ripete-tutte-scelta", 1200)
            tap("Tutto il giorno"); tap("Fatto")
            Thread.sleep(2500); compose.waitForIdle()
            logSeries("tutte le volte:")
            shot("07e-ripete-tutte", 800)
        }
        open(invite); shot("09-invito-pagina")
        if (tapStarting("Avviso 30")) shot("10-invito-avviso", 2500)
        open(turno); shot("11-turno-pagina")
        open(train); shot("12-treno-pagina")
        open(bday); shot("13-compleanno-pagina")
        Log.i("AgendaCheck", "done")
    }

    private companion object {
        const val ACCOUNT = "Canvas prova"
        const val ME = "antonio@example.com"
    }
}
