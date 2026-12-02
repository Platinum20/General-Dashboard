package com.platinum20.dashboard

import android.graphics.Bitmap
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.CaptureMode
import com.platinum20.dashboard.capture.CaptureNotice
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.ActionBubble
import com.platinum20.dashboard.ui.screens.ActionBubbleLayer
import com.platinum20.dashboard.ui.screens.BubbleGroup
import com.platinum20.dashboard.ui.screens.BubbleHead
import com.platinum20.dashboard.ui.screens.CanvasCard
import com.platinum20.dashboard.ui.screens.CaptureFeedbackLayer
import com.platinum20.dashboard.ui.screens.DetailLinkRow
import com.platinum20.dashboard.ui.screens.DetailMarks
import com.platinum20.dashboard.ui.screens.DetailPage
import com.platinum20.dashboard.ui.screens.DetailRow
import com.platinum20.dashboard.ui.screens.DetailTitle
import com.platinum20.dashboard.ui.screens.ItemDetailScreen
import com.platinum20.dashboard.ui.screens.ItemKind
import com.platinum20.dashboard.ui.screens.LocalNavController
import com.platinum20.dashboard.ui.screens.RowDivider
import com.platinum20.dashboard.ui.screens.Slot
import com.platinum20.dashboard.ui.screens.Urgent
import com.platinum20.dashboard.ui.screens.act
import com.platinum20.dashboard.ui.screens.trainPageRows
import com.platinum20.dashboard.ui.screens.tripStops
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * Le pagine di dettaglio e le bolle (versione 2 delle scelte del 1 dicembre) su un emulatore vero, in ogni tema:
 * la freccia col nome, il pacco da ritirare, il treno senza posto e senza biglietto, il pallino nella bolla,
 * Elimina che dice cosa porta via, l'anello di Annulla. Foto in agenda-check/<run> (stesso flusso dell'Agenda).
 */
@RunWith(AndroidJUnit4::class)
class DettagliCheck {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val instr get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instr.targetContext

    private fun shot(name: String, wait: Long = 1500) {
        compose.mainClock.advanceTimeBy(wait)
        Thread.sleep(1200)
        val dir = File(context.getExternalFilesDir(null), "agenda-check").apply { mkdirs() }
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b ->
                File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }.onFailure { Log.e("AgendaCheck", "shot $name failed", it) }
        Log.i("AgendaCheck", "shot $name")
    }

    @Test
    fun dettagliInOgniTema() {
        NotesStore.init(context)
        NotesStore.data.value.parcels.forEach { NotesStore.deleteParcel(it.id) }
        val today = LocalDate.now()
        val shoes = NotesStore.addParcel("Scarpe", "JJD0001234567", null, pickup = "Locker Via Roma 12, Bari", news = today)
        val phones = NotesStore.addParcel("Cuffie", "TBA123456789012", today.plusDays(2), window = "fra le 14 e le 16", news = today)
        lateinit var nav: NavHostController
        var theme by mutableStateOf(AppTheme.DYNAMIC)
        compose.setContent {
            GeneralDashboardTheme(theme) {
                nav = rememberNavController()
                CompositionLocalProvider(LocalNavController provides nav) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        NavHost(nav, startDestination = Routes.NOTES) {
                            composable(Routes.NOTES) { Box(Modifier.fillMaxSize()) }
                            composable(Routes.SEARCH_PATTERN) { Box(Modifier.fillMaxSize()) }
                            composable(Routes.NOTE_ITEM) { e ->
                                val id = e.arguments?.getString("id")?.toLongOrNull() ?: 0L
                                ItemDetailScreen(ItemKind.PARCEL, id) {}
                            }
                            composable(Routes.CALENDAR_EVENT) { TrainSample() }
                        }
                        ActionBubbleLayer()
                        CaptureFeedbackLayer(onNotes = false)
                    }
                }
            }
        }
        compose.waitForIdle()
        CaptureFeedback.active = true
        val night = (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val mode = if (night) "scuro" else "chiaro"
        fun go(route: String) {
            compose.runOnUiThread { nav.navigate(route) }
            compose.waitForIdle()
        }
        fun home() {
            compose.runOnUiThread { ActionBubble.dismiss(); nav.popBackStack(Routes.NOTES, inclusive = false) }
            compose.waitForIdle()
        }
        for (t in listOf(AppTheme.DYNAMIC, AppTheme.CANVAS, AppTheme.AMOLED)) {
            val n = "${t.name.lowercase()}-$mode"
            compose.runOnUiThread { theme = t }
            home()
            go(Routes.noteItem(ItemKind.PARCEL, shoes))
            shot("$n-1-pacco-ritiro")
            home()
            go(Routes.noteItem(ItemKind.PARCEL, phones))
            shot("$n-2-pacco-fascia")
            home()
            go(Routes.search(null))
            go(Routes.calendarEvent(42))
            shot("$n-3-treno")
            compose.runOnUiThread {
                ActionBubble.show(
                    BubbleHead("Evento", "Dentista · 16:00", 0xFF4A90D9.toInt()),
                    act(BubbleGroup.CAMBIA, Icons.Outlined.Edit, "Modifica", "titolo, orario, luogo") {},
                    Slot.delete(also = DetailMarks.alsoLine(3, 1)) {},
                )
            }
            shot("$n-4-bolla", 2500)
            compose.runOnUiThread { ActionBubble.dismiss() }
            CaptureFeedback.show(
                CaptureNotice(CaptureMode.TASK, "In Agenda · dom 6 · Dentista", undo = {}, open = OpenRequest(OpenRequest.EVENT)),
            )
            shot("$n-5-salvato", 1200)
            compose.mainClock.advanceTimeBy(8000)
        }
        Log.i("AgendaCheck", "done")
    }
}

/**
 * La pagina del treno con i pezzi veri (DetailPage, righe, Maps): un regionale senza posto, biglietto non trovato.
 * L'evento vero vuole il calendario del telefono, che sull'emulatore è vuoto.
 */
@androidx.compose.runtime.Composable
private fun TrainSample() {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val from = today.plusDays(1).atTime(8, 10).atZone(zone).toInstant().toEpochMilli()
    val trip = Trip("Bari Centrale", "Foggia", "Regionale 4521")
    val rows = trainPageRows(tripStops(CalendarEvent(42, "Treno per Foggia", from, from + 6_600_000, false, "", 0, trip), today, zone, labels = true)!!, trip)
    DetailPage(onBack = {}, onEdit = {}, onDelete = {}, meta = DetailMarks.eventMeta("Treno", "com.google", "")) {
        DetailTitle("Treno per Foggia", MaterialTheme.colorScheme.primary)
        CanvasCard(Modifier.fillMaxWidth()) {
            rows.forEachIndexed { i, r ->
                if (i > 0) RowDivider()
                DetailRow(Icons.Outlined.Train, r)
            }
            RowDivider()
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = Urgent.current, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Text("Biglietto non trovato nella posta", style = MaterialTheme.typography.bodyMedium, color = Urgent.current)
            }
            RowDivider()
            DetailRow(Icons.Outlined.Notifications, "30 minuti prima")
            RowDivider()
            DetailLinkRow(Icons.Outlined.Place, "Piazza Aldo Moro, Bari") {}
        }
    }
}
