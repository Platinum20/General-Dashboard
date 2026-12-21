package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.QueueSide
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La coda di lato sul video a tutto schermo: c'è solo coi tasti a vista, se ne va con loro. */
class QueueSideTest {
    @Test fun withControlsInFullscreen() {
        assertTrue(QueueSide.shown(fullscreen = true, inPip = false, controls = true, otherPanel = false, error = false))
    }

    @Test fun goesAwayWithControls() {
        assertFalse(QueueSide.shown(fullscreen = true, inPip = false, controls = false, otherPanel = false, error = false))
    }

    @Test fun neverInPortraitPage() {
        assertFalse(QueueSide.shown(fullscreen = false, inPip = false, controls = true, otherPanel = false, error = false))
    }

    @Test fun makesRoomForOtherPanelsPipAndErrors() {
        assertFalse(QueueSide.shown(fullscreen = true, inPip = false, controls = true, otherPanel = true, error = false))
        assertFalse(QueueSide.shown(fullscreen = true, inPip = true, controls = true, otherPanel = false, error = false))
        assertFalse(QueueSide.shown(fullscreen = true, inPip = false, controls = true, otherPanel = false, error = true))
    }
}
