package com.platinum20.dashboard

import android.graphics.Bitmap
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.Playback
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.ui.screens.MiniDock
import com.platinum20.dashboard.ui.screens.VideoStage
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * La superficie unica del video su un emulatore vero (1.771): il video nel mini player, toccato si apre nella
 * pagina, trascinato giù si stringe, chiuso vola nel mini player. Foto in video-check/. Solo da videocheck.yml.
 */
@RunWith(AndroidJUnit4::class)
class VideoStageCheck {
    private val instr get() = InstrumentationRegistry.getInstrumentation()

    private fun shot(name: String) {
        val dir = File(instr.targetContext.getExternalFilesDir(null), "video-check").apply { mkdirs() }
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b ->
                File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        Log.i("VideoCheck", "shot $name host=${VideoStage.slot} mini=${VideoStage.mini} flying=${VideoStage.flying} now=${Playback.now.value}")
    }

    private fun sh(cmd: String) {
        instr.uiAutomation.executeShellCommand(cmd).close()
    }

    /** Il clip di prova (nelle risorse delle prove) copiato in un file: fotogrammi veri senza rete. */
    private fun clip(name: String = "prova.mp4"): String {
        val file = File(instr.targetContext.cacheDir, name)
        instr.context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        return android.net.Uri.fromFile(file).toString()
    }

    private fun play(kind: ResumeKind, key: String, title: String) {
        instr.runOnMainSync {
            CanvasPlayer.init(instr.targetContext)
            CanvasPlayer.play(instr.targetContext, ResumeItem(kind, key, title, "", "", at = System.currentTimeMillis()), true)
        }
    }

    /** Un video del telefono nel mini player: fotogrammi veri sullo schermo unico, angoli tondi, tasti sopra. */
    @Test
    fun localVideoInMini() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Thread.sleep(6000)
            play(ResumeKind.VIDEO, clip(), "Clip di prova")
            Thread.sleep(5000)
            shot("01-mini-locale")
            VideoStage.mini?.let { b ->
                // Spostato nell'angolo in alto a sinistra: il video segue il riquadro.
                sh("input swipe ${b.center.x.toInt()} ${b.center.y.toInt()} 200 500 500")
                Thread.sleep(1500)
                shot("02-mini-in-alto")
            }
            instr.runOnMainSync { Playback.stop() }
            Thread.sleep(1000)
        }
    }

    /** Il mini player prende la forma del video: 21:9 più basso, verticale più stretto (2026-12-15). */
    @Test
    fun miniTakesVideoShape() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Thread.sleep(6000)
            for ((file, name) in listOf("prova219.mp4" to "21-9", "prova916.mp4" to "9-16", "prova.mp4" to "16-9", "provabarre.mp4" to "barre")) {
                play(ResumeKind.VIDEO, clip(file), "Clip $name")
                // Le barre dentro il file si cercano dopo 1,5 e 4 s di riproduzione.
                Thread.sleep(if (name == "barre") 9000 else 5000)
                Log.i("VideoCheck", "shape $name ratio=${CanvasPlayer.videoRatio.value} file=${CanvasPlayer.fileRatio.value} crop=${CanvasPlayer.videoCrop.value} size=${CanvasPlayer.current()?.videoSize?.let { "${it.width}x${it.height}" }} mini=${VideoStage.mini}")
                shot("30-forma-$name")
            }
            instr.runOnMainSync { Playback.stop() }
            Thread.sleep(1000)
        }
    }

    /** Un video di YouTube: dal mini player alla pagina e ritorno (anche se YouTube sull'emulatore non va, il riquadro sì). */
    @Test
    fun videoFliesBetweenPageAndMini() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Thread.sleep(6000)
            instr.runOnMainSync {
                com.platinum20.dashboard.media.youtube.player.YtPlayer.play(instr.targetContext, "https://www.youtube.com/watch?v=jNQXAC9IVRw")
            }
            Thread.sleep(12000)
            shot("11-mini")
            val box = VideoStage.mini
            Log.i("VideoCheck", "mini rect $box frame=${MiniDock.frame}")
            if (box != null) {
                // Tocco: compaiono i tasti (se il video va); il tocco in alto apre la pagina del video.
                sh("input tap ${box.center.x.toInt()} ${(box.top + box.height * 0.3f).toInt()}")
                Thread.sleep(400)
                if (VideoStage.slot == null) sh("input tap ${box.center.x.toInt()} ${(box.top + box.height * 0.3f).toInt()}")
                for (i in 0 until 4) {
                    Thread.sleep(80)
                    shot("13-apre-$i")
                }
                Thread.sleep(2500)
                shot("14-pagina")
            }
            val slot = VideoStage.slot
            Log.i("VideoCheck", "slot rect $slot")
            if (slot != null) {
                // Trascinato giù poco e lasciato: torna su.
                sh("input swipe ${slot.center.x.toInt()} ${slot.center.y.toInt()} ${slot.center.x.toInt()} ${(slot.center.y + 150).toInt()} 600")
                Thread.sleep(1500)
                shot("15-tornato-su")
                // Trascinato giù deciso: va nel mini player.
                sh("input swipe ${slot.center.x.toInt()} ${slot.center.y.toInt()} ${slot.center.x.toInt()} ${(slot.center.y + 900).toInt()} 400")
                for (i in 0 until 4) {
                    Thread.sleep(80)
                    shot("16-vola-$i")
                }
                Thread.sleep(2500)
                shot("17-nel-mini")
            }
            // Di nuovo nella pagina e indietro col tasto Indietro.
            VideoStage.mini?.let { b ->
                sh("input tap ${b.center.x.toInt()} ${(b.top + b.height * 0.3f).toInt()}")
                Thread.sleep(400)
                if (VideoStage.slot == null) sh("input tap ${b.center.x.toInt()} ${(b.top + b.height * 0.3f).toInt()}")
                Thread.sleep(2500)
                shot("18-pagina-2")
                sh("input keyevent KEYCODE_BACK")
                for (i in 0 until 3) {
                    Thread.sleep(100)
                    shot("19-indietro-$i")
                }
                Thread.sleep(2500)
                shot("20-mini-2")
            }
            Log.i("VideoCheck", "done")
        }
    }
}
