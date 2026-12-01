package com.platinum20.dashboard

import android.graphics.Bitmap
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.CanvasDialog
import com.platinum20.dashboard.ui.screens.ConfirmButton
import com.platinum20.dashboard.ui.screens.DatePickDialog
import com.platinum20.dashboard.ui.screens.DateTimePickDialog
import com.platinum20.dashboard.ui.screens.DialogHostLayer
import com.platinum20.dashboard.ui.screens.DismissButton
import com.platinum20.dashboard.ui.screens.TimePickDialog
import com.platinum20.dashboard.ui.screens.canvasFieldColors
import com.platinum20.dashboard.ui.screens.pageFloor
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/**
 * Le finestre diventate fumetti (1.671) su un emulatore vero, al buio col tema Material You: si vede se il fumetto
 * sta tutto sopra la barra dei gesti e sopra la tastiera. Solo da dialogcheck.yml (parte da solo quando cambia questo file; giro 3: calendario del mese); foto in dialog-check/.
 */
@RunWith(AndroidJUnit4::class)
class DialogBubbleCheck {
    @get:org.junit.Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val instr get() = InstrumentationRegistry.getInstrumentation()
    private val outDir by lazy { File(instr.targetContext.getExternalFilesDir(null), "dialog-check").apply { mkdirs() } }
    private var which by mutableIntStateOf(0)

    @Before
    fun setUp() {
        compose.runOnUiThread {
            WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false)
            compose.activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        compose.setContent {
            GeneralDashboardTheme(AppTheme.DYNAMIC) {
                Box(Modifier.fillMaxSize().pageFloor()) {
                    Column(Modifier.padding(24.dp)) {
                        Spacer(Modifier.height(60.dp))
                        Text("Ciaoo", style = MaterialTheme.typography.headlineMedium)
                    }
                    when (which) {
                        1 -> DateTimePickDialog(null, onDismiss = {}) {}
                        2 -> DatePickDialog(LocalDate.now().plusDays(80), onDismiss = {}) {}
                        3 -> TimePickDialog(LocalTime.of(7, 30), onDismiss = {}) {}
                        4 -> Password()
                        5 -> LongText()
                    }
                    DialogHostLayer()
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Password() {
        var a by androidx.compose.runtime.remember { mutableStateOf("nome@gmail.com") }
        CanvasDialog(
            onDismissRequest = {},
            title = { Text("Password per app di Google") },
            text = {
                Column {
                    Text("Account Google › Sicurezza › Password per le app (serve la verifica in due passaggi). Sola lettura: Canvas non segna, non sposta e non invia niente.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(a, { a = it }, label = { Text("Indirizzo Gmail") }, singleLine = true, colors = canvasFieldColors(), modifier = Modifier.fillMaxWidth().testTag("f1"))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField("", {}, label = { Text("Password per app (16 lettere)") }, singleLine = true, colors = canvasFieldColors(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { ConfirmButton(onClick = {}) { Text("Collega") } },
            dismissButton = { DismissButton(onClick = {}) { Text("Annulla") } },
        )
    }

    @androidx.compose.runtime.Composable
    private fun LongText() {
        CanvasDialog(
            onDismissRequest = {},
            title = { Text("Licenze") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) { repeat(40) { Text("Libreria $it · Apache 2.0, MIT e altre licenze libere") } }
            },
            confirmButton = { DismissButton(onClick = {}) { Text("OK") } },
        )
    }

    private fun settle(ms: Long) { Thread.sleep(ms); compose.waitForIdle() }

    private fun shot(name: String) {
        settle(3000)
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b -> File(outDir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }
        Log.i("DialogCheck", "foto $name")
    }

    private fun open(n: Int) { compose.runOnUiThread { which = n }; settle(800) }

    @Test
    fun bolle() {
        runCatching { open(1); shot("01-quando") }
        runCatching { open(2); shot("02-giorno-lontano") }
        runCatching { open(3); shot("03-ora") }
        runCatching {
            open(4); shot("04-password")
            compose.onAllNodes(hasSetTextAction()).onFirst().performClick()
            settle(2500)
            shot("05-password-tastiera")
        }
        runCatching { open(5); shot("06-testo-lungo") }
        runCatching { open(1); compose.onAllNodesWithText("15").onFirst().performClick(); settle(800); shot("07-quando-scelto-15") }
    }
}
