package com.platinum20.dashboard

import android.graphics.Bitmap
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.capture.CaptureComposer
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Il + della barra su un emulatore vero, con tocchi veri (input motionevent): tocco = riquadro per scrivere,
 * tenuto = vocale, su = bloccato, sinistra = butta. Foto e resoconto in plus-check/. Solo da plusbarcheck.yml.
 */
@RunWith(AndroidJUnit4::class)
class PlusBarCheck {
    private val instr get() = InstrumentationRegistry.getInstrumentation()

    private fun log(msg: String) = Log.i("PlusCheck", msg)

    private fun shot(name: String) {
        val dir = File(instr.targetContext.getExternalFilesDir(null), "plus-check").apply { mkdirs() }
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b ->
                File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        log("shot $name")
    }

    private fun sh(cmd: String) {
        instr.uiAutomation.executeShellCommand(cmd).close()
    }

    private fun touch(action: String, x: Float, y: Float) = sh("input motionevent $action ${x.toInt()} ${y.toInt()}")

    /** Dove sta il + sullo schermo: in basso a destra, 16 dp dal bordo, 10 dp sopra la barra dei gesti. */
    private fun plusCenter(scenario: ActivityScenario<MainActivity>): Pair<Float, Float> {
        var out = 0f to 0f
        scenario.onActivity { a ->
            val d = a.resources.displayMetrics.density
            val root = a.window.decorView
            val nav = root.rootWindowInsets?.getInsets(android.view.WindowInsets.Type.navigationBars())?.bottom ?: 0
            out = (root.width - (16 + 32) * d) to (root.height - nav - (10 + 32) * d)
        }
        return out
    }

    private fun state(label: String) {
        var s = ""
        instr.runOnMainSync { s = "open=${CaptureComposer.isOpen} text='${CaptureComposer.text.text}'" }
        log("$label: $s")
    }

    @Test
    fun plusGestures() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            Thread.sleep(7000)
            sh("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS")
            val (x, y) = plusCenter(scenario)
            log("plus at $x,$y")
            shot("01-home")

            // Tocco: il + diventa la freccia e il riquadro per scrivere cresce dall'angolo.
            touch("DOWN", x, y); Thread.sleep(80); touch("UP", x, y)
            Thread.sleep(250); shot("02-tocco-a")
            Thread.sleep(1500); shot("03-riquadro")
            state("dopo il tocco")
            sh("input text Prova%sdella%sbarra")
            Thread.sleep(1200); shot("04-scritto")
            state("scritto")
            // Indietro: prima la tastiera, poi il riquadro (il testo resta come bozza).
            sh("input keyevent 4"); Thread.sleep(900)
            sh("input keyevent 4"); Thread.sleep(1500)
            shot("05-chiuso")
            state("dopo indietro")
            instr.runOnMainSync { CaptureComposer.clear() }

            // Tenuto: il vocale. Foto col dito ancora giù.
            touch("DOWN", x, y); Thread.sleep(1200)
            shot("06-tenuto")
            state("tenuto")
            // Su: bloccato, il dito si può togliere.
            for (i in 1..8) { touch("MOVE", x, y - i * 30f); Thread.sleep(40) }
            Thread.sleep(400); shot("07-su")
            touch("UP", x, y - 240f)
            Thread.sleep(1500); shot("08-bloccato")
            state("bloccato")
            // La ✕ butta l'audio.
            val d = instr.targetContext.resources.displayMetrics.density
            sh("input tap ${(28 * d + 26 * d).toInt()} ${(y - 6 * d).toInt()}")
            Thread.sleep(1500); shot("09-dopo-x")
            state("dopo la x")

            // Tenuto e a sinistra: la ✕ si fa rossiccia, lasciando si butta.
            touch("DOWN", x, y); Thread.sleep(1000)
            for (i in 1..12) { touch("MOVE", x - i * 35f, y); Thread.sleep(40) }
            Thread.sleep(400); shot("10-sinistra")
            touch("UP", x - 420f, y)
            Thread.sleep(1500); shot("11-buttato")
            state("buttato")

            // Tenuto e lasciato: il vocale finisce e le parole vanno nel riquadro (mai inviate da sole).
            touch("DOWN", x, y); Thread.sleep(1500)
            touch("UP", x, y)
            Thread.sleep(2500); shot("12-lasciato")
            state("lasciato")
            instr.runOnMainSync { CaptureComposer.close(); CaptureComposer.clear() }
            Thread.sleep(1000); shot("13-fine")
            log("done")
        }
    }
}
