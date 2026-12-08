package com.platinum20.dashboard

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.notes.CollectionSetup
import com.platinum20.dashboard.notes.CollectionSort
import com.platinum20.dashboard.notes.CollectionView
import com.platinum20.dashboard.notes.Collections
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.isLoose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

/** Le Raccolte (idee Notion, 2026-12-08): stati, filtro, ordine, blocco nella nota, data in Agenda. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class RaccolteTest {
    private fun note(id: Long, title: String, status: String? = null, due: LocalDate? = null, updated: Long = id) =
        Note(id, "$title\n#film", updatedAt = updated, status = status, due = due)

    private val notes = listOf(
        note(1, "Dune", "Fatto", updated = 30),
        note(2, "Coco", null, updated = 20),
        note(3, "Alien", "In corso", due = LocalDate.of(2026, 12, 20), updated = 10),
        note(4, "Barbie", "Sparito", updated = 40),
    )

    @Test
    fun senzaStatoOConStatoTolto_vaNelPrimo() {
        val s = CollectionSetup("film")
        assertEquals("Da fare", Collections.statusOf(notes[1], s))
        assertEquals("Da fare", Collections.statusOf(notes[3], s))
        assertEquals("Fatto", Collections.statusOf(notes[0], s))
    }

    @Test
    fun colonneDellaBacheca_unaPerStato() {
        val cols = Collections.columns(notes, CollectionSetup("film"))
        assertEquals(listOf("Da fare", "In corso", "Fatto"), cols.map { it.first })
        assertEquals(listOf("Barbie", "Coco"), cols[0].second.map { it.plainTitle })
        assertEquals(listOf("Alien"), cols[1].second.map { it.plainTitle })
    }

    @Test
    fun filtroEOrdine() {
        val s = CollectionSetup("film", filter = "Da fare", sort = CollectionSort.NOME)
        assertEquals(listOf("Barbie", "Coco"), Collections.shown(notes, s).map { it.plainTitle })
        assertEquals(listOf("Da fare"), Collections.columns(notes, s).map { it.first })
        assertEquals("2 di 4 · solo Da fare · per nome", Collections.subtitle(2, 4, s))
        val byDate = Collections.shown(notes, CollectionSetup("film", sort = CollectionSort.DATA))
        assertEquals("Alien", byDate.first().plainTitle)
    }

    @Test
    fun statiRinominatiEAggiunti() {
        val s = CollectionSetup("film", filter = "Fatto")
        val r = Collections.rename(s, "Fatto", "Visto")!!
        assertEquals(listOf("Da fare", "In corso", "Visto"), r.states)
        assertEquals("Visto", r.filter)
        assertNull(Collections.rename(s, "Fatto", "Da fare"))
        assertNull(Collections.rename(s, "Fatto", " "))
        assertEquals("Stato 4", Collections.newStateName(s))
        assertNull(Collections.removeState(CollectionSetup("x", states = listOf("Solo")), "Solo"))
        assertEquals(listOf("Da fare", "In corso"), Collections.removeState(s, "Fatto")!!.states)
    }

    @Test
    fun bloccoNellaNota() {
        assertEquals("[raccolta:film]", Collections.blockLine("#Film"))
        assertEquals("film" to "Da vedere", Collections.parseBlock("[raccolta:film|Da vedere]"))
        assertNull(Collections.parseBlock("[raccolta:]"))
        assertEquals(NoteLines.Kind.RACCOLTA, NoteLines.kindOf("[raccolta:film]").first)
        // Il blocco non porta l'etichetta alla nota che lo contiene.
        assertTrue(com.platinum20.dashboard.notes.NoteSmart.tags("Serata\n[raccolta:film]").isEmpty())
        val self = Note(9, "Serata\n#film\n[raccolta:film]")
        val inBlock = Collections.blockNotes(notes + self, emptyList(), "film", "Fatto", self = 9)
        assertEquals(listOf("Dune"), inBlock.map { it.plainTitle })
    }

    @Test
    fun raccolteDiUnaNota_soloQuelleNonLista() {
        val setups = listOf(CollectionSetup("film", view = CollectionView.BACHECA), CollectionSetup("libri"))
        assertEquals(listOf("film"), Collections.of(setups, Note(1, "Dune\n#film #libri")).map { it.tag })
    }

    @Test
    fun salvataEriletta() {
        val d = NotesData(
            notes = listOf(note(1, "Dune", "Visto", LocalDate.of(2026, 12, 24))),
            collections = listOf(CollectionSetup("film", CollectionView.GALLERIA, listOf("Da vedere", "Visto"), "Visto", CollectionSort.DATA)),
        )
        val back = NotesStore.parse(NotesStore.serialize(d))
        assertEquals(d.collections, back.collections)
        assertEquals("Visto", back.notes.single().status)
        assertEquals(LocalDate.of(2026, 12, 24), back.notes.single().due)
        // Un file vecchio senza raccolte si legge uguale.
        assertTrue(NotesStore.parse("""{"notes":[{"id":1,"text":"a"}]}""").collections.isEmpty())
    }

    @Test
    fun conLaData_vaInAgendaQuelGiorno() {
        val now = LocalDateTime.of(2026, 12, 8, 9, 0)
        val days = dueDays(emptyList(), emptyList(), emptyList(), now = now, withToday = true, notes = notes)
        val row = days.flatMap { it.rows }.single { it.key == "notedue-3" }
        assertEquals(LocalDate.of(2026, 12, 20), row.day)
        assertFalse(isLoose(row))
        // Una data passata non va in Agenda.
        val old = dueDays(emptyList(), emptyList(), emptyList(), now = now, withToday = true, notes = listOf(note(5, "Vecchio", due = LocalDate.of(2026, 12, 1))))
        assertTrue(old.flatMap { it.rows }.none { it.key == "notedue-5" })
    }
}
