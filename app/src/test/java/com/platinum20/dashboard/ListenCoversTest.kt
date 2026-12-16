package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.ListenCovers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** 2026-12-16: Radio e "I tuoi podcast" hanno ognuna la sua copertina fatta apposta, diversa dall'altra. */
class ListenCoversTest {
    @Test fun dueCopertineDiverse() {
        val (radio, podcast) = ListenCovers.Kind.RADIO to ListenCovers.Kind.PODCAST
        assertEquals("Radio", radio.label)
        assertEquals("Podcast", podcast.label)
        assertNotEquals(radio.top, podcast.top)
        assertNotEquals(radio.badge, podcast.badge)
    }
}
