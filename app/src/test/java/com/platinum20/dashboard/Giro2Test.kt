package com.platinum20.dashboard

import com.platinum20.dashboard.share.ShareTexts
import com.platinum20.dashboard.ui.screens.compactCount
import org.junit.Assert.assertEquals
import org.junit.Test

/** Giro 2 della revisione congrua (2026-12-07): numeri in italiano e segnalibri condivisi. */
class Giro2Test {
    @Test fun numeriComeSiDicono() {
        assertEquals("950", compactCount(950))
        assertEquals("1.234", compactCount(1234))
        assertEquals("12,3 mila", compactCount(12_340))
        assertEquals("123 mila", compactCount(123_400))
        assertEquals("1,2 mln", compactCount(1_234_000))
        assertEquals("2 mln", compactCount(2_000_000))
        assertEquals("3 mld", compactCount(3_000_000_000))
    }

    @Test fun segnalibroTitoloESitoPoiIlLinkInFondo() {
        val text = ShareTexts.note("Viaggio\n[🔗 Orari treni](https://www.trenitalia.com/orari)\nfine")
        assertEquals("Viaggio\nOrari treni (trenitalia.com)\nfine\n\nhttps://www.trenitalia.com/orari", text)
    }
}

/** Revisione congrua 36 A: Media, Musica e Video sono una card sola, dove era la prima delle tre. */
class MediaUnaCardTest {
    @Test fun unaSolaAlPostoDellaPrima() {
        val c = com.platinum20.dashboard.settings.HomeCard.entries
        val list = listOf(c[0], c.first { it.name == "MUSIC" }, c.first { it.name == "DAY" }, c.first { it.name == "RESUME" }, c.first { it.name == "VIDEO" })
        assertEquals(listOf("WEATHER", "RESUME", "DAY"), com.platinum20.dashboard.ui.screens.mediaMerged(list).map { it.name })
    }
}

/** Revisione congrua 40: la riga del widget porta la stessa riga sotto dell'Agenda. */
class WidgetRigaSottoTest {
    @Test fun ilCampoCe() {
        val item = com.platinum20.dashboard.widget.AgendaRow.Item(com.platinum20.dashboard.widget.AgendaRow.Kind.EVENT, 1, "Dentista", "9:30", detail = "1 h · Via Roma 3")
        assertEquals("1 h · Via Roma 3", item.detail)
    }
}
