package com.platinum20.dashboard

import com.platinum20.dashboard.notes.SearchKind
import com.platinum20.dashboard.search.SearchRecents
import com.platinum20.dashboard.ui.screens.SearchFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 2026-12-07: in Cerca Agenda e Appunti sono separati, la radio sta in Musica, e a campo vuoto vale il filtro aperto. */
class SearchFilterSplitTest {
    @Test fun chipInOrdine() {
        assertEquals(listOf("Tutto", "Agenda", "Appunti", "News", "Musica", "Video"), SearchFilter.entries.map { it.label })
    }

    @Test fun conUnGiornoInAgendaSenzaInAppunti() {
        assertEquals(SearchFilter.AGENDA, SearchFilter.ofKind(SearchKind.TASK, dated = true))
        assertEquals(SearchFilter.NOTES, SearchFilter.ofKind(SearchKind.TASK, dated = false))
        assertEquals(SearchFilter.AGENDA, SearchFilter.ofKind(SearchKind.DATE, dated = false))
        assertEquals(SearchFilter.AGENDA, SearchFilter.ofKind(SearchKind.PARCEL, dated = false))
        assertEquals(SearchFilter.NOTES, SearchFilter.ofKind(SearchKind.NOTE, dated = false))
        assertEquals(SearchFilter.NOTES, SearchFilter.ofKind(SearchKind.HABIT, dated = false))
    }

    @Test fun apertiDiRecenteSecondoIlFiltro() {
        fun o(icon: String) = SearchRecents.Opened(icon, "", "r/$icon", icon)
        val list = listOf(o("event"), o("note"), o("music"), o("mail"), o("video"), o("shift"))
        assertEquals(list.take(SearchRecents.SHOWN), SearchFilter.openedFor(SearchFilter.ALL, list))
        assertEquals(listOf("event", "shift"), SearchFilter.openedFor(SearchFilter.AGENDA, list).map { it.icon })
        assertEquals(listOf("note"), SearchFilter.openedFor(SearchFilter.NOTES, list).map { it.icon })
        assertEquals(listOf("music"), SearchFilter.openedFor(SearchFilter.MUSIC, list).map { it.icon })
        assertNull(SearchFilter.ofOpened("mail"))
    }

    @Test fun ricercheRecentiSecondoIlFiltro() {
        var list = SearchRecents.add(emptyList(), "vasco", SearchFilter.MUSIC.name)
        list = SearchRecents.add(list, "cena luca", SearchFilter.AGENDA.name)
        list = SearchRecents.add(list, "patente")
        assertEquals(listOf("patente", "cena luca", "vasco"), SearchFilter.recentsFor(SearchFilter.ALL, list).map(SearchRecents::queryOf))
        assertEquals(listOf("vasco"), SearchFilter.recentsFor(SearchFilter.MUSIC, list).map(SearchRecents::queryOf))
        assertEquals(emptyList<String>(), SearchFilter.recentsFor(SearchFilter.VIDEO, list))
        // La stessa ricerca rifatta con un altro filtro prende il nuovo.
        list = SearchRecents.add(list, "Vasco", SearchFilter.VIDEO.name)
        assertEquals(listOf("Vasco"), SearchFilter.recentsFor(SearchFilter.VIDEO, list).map(SearchRecents::queryOf))
        assertEquals(emptyList<String>(), SearchFilter.recentsFor(SearchFilter.MUSIC, list))
    }
}
