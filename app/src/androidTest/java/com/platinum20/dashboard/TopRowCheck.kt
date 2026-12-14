package com.platinum20.dashboard

import android.graphics.Bitmap
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.ActionBubbleLayer
import com.platinum20.dashboard.ui.screens.ItemDetailScreen
import com.platinum20.dashboard.ui.screens.ItemKind
import com.platinum20.dashboard.ui.screens.LocalNavController
import com.platinum20.dashboard.ui.screens.NoteEditorScreen
import com.platinum20.dashboard.ui.screens.TopLevelBar
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * La riga della freccia (2 dic): a sinistra «← Home», a destra la riga di cosa è o i numeri («2 oggi · 1 scaduta»),
 * nel Meteo la città. Nota con simbolo e riquadro, promemoria, pagina a lista, Meteo; foto in agenda-check/<run>.
 */
@RunWith(AndroidJUnit4::class)
class TopRowCheck {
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

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun rigaDellaFreccia() {
        NotesStore.init(context)
        val note = NotesStore.saveNote(null, "Viaggio a Roma\n!!✦ Portare i documenti\n- treno alle 8\n- albergo vicino a Termini")!!
        NotesStore.setNoteEmoji(note, "✈︎")
        val reminder = NotesStore.addTaskAt("Ritirare le scarpe", LocalDate.now().plusDays(1).atTime(17, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()).id
        lateinit var nav: NavHostController
        var theme by mutableStateOf(AppTheme.DYNAMIC)
        compose.setContent {
            GeneralDashboardTheme(theme) {
                nav = rememberNavController()
                CompositionLocalProvider(LocalNavController provides nav) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        NavHost(nav, startDestination = Routes.HOME) {
                            composable(Routes.HOME) { Box(Modifier.fillMaxSize()) }
                            composable(Routes.NOTE_EDIT) { NoteEditorScreen(note) {} }
                            composable(Routes.NOTE_ITEM) { ItemDetailScreen(ItemKind.TASK, reminder) {} }
                            composable(Routes.NOTES) {
                                Scaffold(containerColor = Color.Transparent, topBar = { TopLevelBar("Agenda", subtitle = "2 oggi · 1 scaduta", onBack = {}) }) {
                                    Text("Righe dell'Agenda", Modifier.padding(it).padding(20.dp))
                                }
                            }
                            composable(Routes.WEATHER) {
                                Scaffold(containerColor = Color.Transparent, topBar = { TopLevelBar("Bari", subtitle = "Meteo", onBack = {}, onTitleClick = {}) }) {
                                    Text("Meteo di oggi", Modifier.padding(it).padding(20.dp))
                                }
                            }
                        }
                        ActionBubbleLayer()
                    }
                }
            }
        }
        compose.waitForIdle()
        val night = (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val mode = if (night) "scuro" else "chiaro"
        fun go(route: String) {
            compose.runOnUiThread { nav.popBackStack(Routes.HOME, inclusive = false); nav.navigate(route) }
            compose.waitForIdle()
        }
        for (t in listOf(AppTheme.DYNAMIC, AppTheme.CANVAS, AppTheme.AMOLED)) {
            val n = "${t.name.lowercase()}-$mode"
            compose.runOnUiThread { theme = t }
            go(Routes.noteEdit(note)); shot("$n-1-nota", 2500)
            go(Routes.noteItem(ItemKind.TASK, reminder)); shot("$n-2-promemoria")
            go(Routes.NOTES); shot("$n-3-lista")
            go(Routes.WEATHER); shot("$n-4-meteo")
        }
        Log.i("AgendaCheck", "done")
    }
}
