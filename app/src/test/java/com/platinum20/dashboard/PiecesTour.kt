package com.platinum20.dashboard

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.PiecesScreen
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * La pagina dei Pezzi fotografata in ogni tema, chiaro e scuro (giro 2, 14): parte da sola a ogni versione
 * (screenshots.yml su main) e le foto vanno in `pezzi/<versione>`, accanto a quelle della versione prima.
 * Solo con `-Ptour=true`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xxhdpi")
class PiecesTour {
    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val outDir = File(System.getProperty("tour.dir") ?: "build/tour", "pezzi").apply { mkdirs() }

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("tour") == "true")
    }

    @Test fun chiaro() = run("chiaro")

    @Test
    @Config(qualifiers = "+night")
    fun scuro() = run("scuro")

    /** Testo grande del telefono (revisione congrua 70): la stessa pagina a 130% e 160%, tema del telefono. */
    @Test
    @Config(qualifiers = "+night")
    fun testoGrande() {
        var scale by mutableStateOf(1.3f)
        compose.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, scale)) {
                GeneralDashboardTheme(AppTheme.DYNAMIC) { PiecesScreen(onBack = {}) }
            }
        }
        for (s in listOf(1.3f, 1.6f)) {
            scale = s
            compose.waitForIdle()
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File(outDir, "pezzi_testo_${(s * 100).toInt()}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun run(mode: String) {
        var theme by mutableStateOf(AppTheme.entries.first())
        compose.setContent { GeneralDashboardTheme(theme) { PiecesScreen(onBack = {}) } }
        for (t in AppTheme.entries) {
            theme = t
            compose.waitForIdle()
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File(outDir, "pezzi_${t.name}_$mode.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
