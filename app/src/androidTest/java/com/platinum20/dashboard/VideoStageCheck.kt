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

    @Test
    fun videoFliesBetweenPageAndMini() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Thread.sleep(6000)
            instr.runOnMainSync {
                CanvasPlayer.init(instr.targetContext)
                CanvasPlayer.play(
                    instr.targetContext,
                    ResumeItem(
                        ResumeKind.VIDEO,
                        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                        "Video di prova", "", "", at = System.currentTimeMillis(),
                    ),
                    true,
                )
            }
            Thread.sleep(9000)
            shot("01-mini")
            val box = VideoStage.mini
            Log.i("VideoCheck", "mini rect $box frame=${MiniDock.frame}")
            if (box != null) {
                // Tocco: compaiono i tasti; secondo tocco: si apre la pagina del video.
                sh("input tap ${box.center.x.toInt()} ${box.center.y.toInt()}")
                Thread.sleep(600)
                shot("02-mini-tasti")
                sh("input tap ${box.center.x.toInt()} ${(box.top + box.height * 0.3f).toInt()}")
                for (i in 0 until 4) {
                    Thread.sleep(90)
                    shot("03-apre-$i")
                }
                Thread.sleep(2500)
                shot("04-pagina")
            }
            val slot = VideoStage.slot
            Log.i("VideoCheck", "slot rect $slot")
            if (slot != null) {
                // Trascinato giù piano e lasciato a metà strada: torna su.
                sh("input swipe ${slot.center.x.toInt()} ${slot.center.y.toInt()} ${slot.center.x.toInt()} ${(slot.center.y + 150).toInt()} 600")
                Thread.sleep(1500)
                shot("05-tornato-su")
                // Trascinato giù deciso: va nel mini player.
                sh("input swipe ${slot.center.x.toInt()} ${slot.center.y.toInt()} ${slot.center.x.toInt()} ${(slot.center.y + 900).toInt()} 400")
                for (i in 0 until 4) {
                    Thread.sleep(80)
                    shot("06-vola-$i")
                }
                Thread.sleep(2500)
                shot("07-nel-mini")
            }
            // Di nuovo nella pagina e indietro col tasto Indietro.
            VideoStage.mini?.let { b ->
                sh("input tap ${b.center.x.toInt()} ${b.center.y.toInt()}")
                Thread.sleep(500)
                sh("input tap ${b.center.x.toInt()} ${(b.top + b.height * 0.3f).toInt()}")
                Thread.sleep(2500)
                shot("08-pagina-2")
                sh("input keyevent KEYCODE_BACK")
                for (i in 0 until 3) {
                    Thread.sleep(100)
                    shot("09-indietro-$i")
                }
                Thread.sleep(2500)
                shot("10-mini-2")
            }
            Log.i("VideoCheck", "done")
        }
    }
}
