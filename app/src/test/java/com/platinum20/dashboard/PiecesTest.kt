package com.platinum20.dashboard

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.platinum20.dashboard.ui.screens.PiecesScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Il manuale dei pezzi (revisione congrua 68) si disegna senza cadere, con la riga di stato in cima. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xxhdpi")
class PiecesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun ilManualeSiDisegna() {
        compose.setContent { PiecesScreen(onBack = {}) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("WindTre è uscito").fetchSemanticsNodes().isNotEmpty())
    }
}
