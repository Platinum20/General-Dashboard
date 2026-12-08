package com.platinum20.dashboard

import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.NoteAutoSymbols
import com.platinum20.dashboard.notes.NoteLife
import com.platinum20.dashboard.notes.NoteRemake
import com.platinum20.dashboard.notes.NoteTemplates
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.NotesStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.ZoneId

/** Cestino, Blocca, Rifalla da sola, Info, modelli e simboli da soli (idee Notion, Antonio 2026-12-08). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NoteLifeTest {
    private val zone = ZoneId.of("Europe/Rome")
    private fun at(d: LocalDate, h: Int = 10) = d.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
    private val day = 24L * 60 * 60 * 1000

    // ---- Cestino ----

    @Test fun eliminataVaNelCestinoERitorna() {
        val n = Note(1, "Spesa\n[ ] Latte")
        val d = NoteLife.toTrash(NotesData(notes = listOf(n, Note(2, "Altra"))), 1, 1000)
        assertEquals(listOf(2L), d.notes.map { it.id })
        assertEquals(1000L, d.trash.single().deletedAt)
        val back = NoteLife.fromTrash(d, 1)
        assertTrue(back.trash.isEmpty())
        assertEquals(n, back.notes.first { it.id == 1L })
    }

    @Test fun dopoTrentaGiorniSparisce() {
        val now = 100 * day
        val d = NotesData(trash = listOf(Note(1, "a", deletedAt = now - 31 * day), Note(2, "b", deletedAt = now - 29 * day)))
        assertEquals(listOf(2L), NoteLife.purge(d, now).trash.map { it.id })
    }

    @Test fun rigaDelCestino() {
        val today = LocalDate.of(2026, 12, 8)
        assertEquals("eliminata ieri · resta 29 giorni", NoteLife.trashLine(at(today.minusDays(1)), at(today), zone))
        assertEquals("eliminata oggi · resta 30 giorni", NoteLife.trashLine(at(today), at(today, 18), zone))
        assertEquals("eliminata il 20 nov · resta 12 giorni", NoteLife.trashLine(at(LocalDate.of(2026, 11, 20)), at(today), zone))
    }

    @Test fun annullaTogliDalCestino() {
        val n = Note(1, "Spesa")
        val d = NoteLife.toTrash(NotesData(notes = listOf(n)), 1, 5)
        // Lo stesso conto di NotesStore.restoreNote.
        val back = d.copy(trash = d.trash.filter { it.id != n.id }).let { it.copy(notes = listOf(n) + it.notes) }
        assertTrue(back.trash.isEmpty())
        assertEquals(1, back.notes.size)
    }

    // ---- Rifalla da sola ----

    @Test fun ogniLunedi() {
        val r = NoteRemake(NoteRemake.Every.WEEK, 1, last = LocalDate.of(2026, 12, 7)) // lunedì
        assertEquals(LocalDate.of(2026, 12, 14), r.nextAfter(LocalDate.of(2026, 12, 7)))
        assertFalse(r.due(LocalDate.of(2026, 12, 13)))
        assertTrue(r.due(LocalDate.of(2026, 12, 14)))
        assertTrue(r.due(LocalDate.of(2026, 12, 16)))
        assertEquals("ogni lunedì", r.label)
    }

    @Test fun maiFattaArrivaSoloNelGiornoGiusto() {
        val r = NoteRemake(NoteRemake.Every.WEEK, 1)
        assertTrue(r.due(LocalDate.of(2026, 12, 7)))
        assertFalse(r.due(LocalDate.of(2026, 12, 8)))
        assertTrue(NoteRemake(NoteRemake.Every.DAY).due(LocalDate.of(2026, 12, 8)))
    }

    @Test fun ogniMese() {
        val r = NoteRemake(NoteRemake.Every.MONTH, 8, last = LocalDate.of(2026, 12, 8))
        assertEquals(LocalDate.of(2027, 1, 8), r.nextAfter(LocalDate.of(2026, 12, 8)))
        assertEquals("ogni mese, l'8", r.label)
        assertEquals("ogni mese, il 3", NoteRemake(NoteRemake.Every.MONTH, 3).label)
    }

    @Test fun regolaNelFile() {
        val r = NoteRemake(NoteRemake.Every.WEEK, 3, LocalDate.of(2026, 12, 2))
        assertEquals(r, NoteRemake.decode(r.encode()))
        assertNull(NoteRemake.decode(""))
        assertEquals(NoteRemake(NoteRemake.Every.DAY, 1), NoteRemake.decode("DAY:1"))
    }

    @Test fun copiaNuovaEVecchiaInArchivio() {
        val today = LocalDate.of(2026, 12, 14)
        val model = Note(1, "Spesa del lunedì\n[x] Latte\n[x] Pane", archivedAt = 1, remake = NoteRemake(NoteRemake.Every.WEEK, 1, LocalDate.of(2026, 12, 7)))
        val old = Note(2, "Spesa del lunedì\n[x] Latte\n[ ] Pane", madeFrom = 1)
        var next = 100L
        val d = NoteLife.remakeDue(NotesData(notes = listOf(model, old)), today, 500, { next++ })
        val made = d.notes.first()
        assertEquals(100L, made.id)
        assertEquals("Spesa del lunedì\n[ ] Latte\n[ ] Pane", made.text)
        assertEquals(1L, made.madeFrom)
        assertEquals(500L, d.notes.first { it.id == 2L }.archivedAt)
        assertEquals(today, d.notes.first { it.id == 1L }.remake?.last)
        // Lo stesso giorno non si rifà due volte.
        assertEquals(d, NoteLife.remakeDue(d, today, 600, { next++ }))
    }

    // ---- Info ----

    @Test fun infoDellaNota() {
        val now = at(LocalDate.of(2026, 12, 8), 12)
        assertEquals("ieri alle 22:10", NoteLife.infoWhen(LocalDate.of(2026, 12, 7).atTime(22, 10).atZone(zone).toInstant().toEpochMilli(), now, zone))
        assertEquals("12 novembre", NoteLife.infoWhen(at(LocalDate.of(2026, 11, 12)), now, zone))
        assertEquals("3 parole · 1 minuto da leggere", NoteLife.lengthLine("Ciao **bella** gente"))
        assertEquals("2 foto, 1 tabella, 2 spunte", NoteLife.insideLine("Titolo\n| a | b |\n| c | d |\n[ ] uno\n[x] due", 2))
        assertNull(NoteLife.insideLine("Solo\ntesto", 0))
    }

    // ---- Modelli ----

    @Test fun modelliProntiETuoi() {
        val names = NoteTemplates.ready(LocalDate.of(2026, 12, 8)).map { it.name }
        assertEquals(listOf("Viaggio", "Ricetta", "Riunione", "Diario", "Libro", "Lavori"), names)
        val own = NoteTemplates.own(listOf(Note(1, "Palestra #modello\n[x] Panca"), Note(2, "Normale")))
        assertEquals("Palestra", own.single().name)
        assertEquals("Palestra\n[ ] Panca", own.single().text)
    }

    // ---- Simboli da soli ----

    private fun type(text: String, c: Char): NoteAutoSymbols.Result? = NoteAutoSymbols.fix(text, text + c, text.length + 1)

    @Test fun frecceEFrazioni() {
        assertEquals("Bari →", type("Bari -", '>')?.text)
        assertEquals("torna ←", type("torna <", '-')?.text)
        assertEquals("½ ", type("1/2", ' ')?.text)
        assertEquals("3×2", type("3x", '2')?.text)
        assertEquals("ho ¾,", type("ho 3/4", ',')?.text)
    }

    @Test fun nienteSimboliDoveNonServono() {
        assertNull(type("1/2", '/'))          // una data 1/2/2026
        assertNull(type("11/2", ' '))
        assertNull(type("mp4x", '2'))
        assertNull(type("https://a.it/-", '>'))
        assertNull(NoteAutoSymbols.fix("ab", "abcd", 4))
    }

    @Test fun indietroRimetteComEra() {
        val r = type("a -", '>')!!
        assertEquals("a →", r.text)
        // Cancellato il simbolo: torna "->".
        val back = NoteAutoSymbols.undo(r.done, r.text, "a ", r.cursor - 1)
        assertEquals("a ->" to 4, back)
        // Frazione: cancellato lo spazio dopo, torna "1/2".
        val f = type("1/2", ' ')!!
        assertEquals("1/2" to 3, NoteAutoSymbols.undo(f.done, f.text, "½", f.cursor - 1))
        assertNull(NoteAutoSymbols.undo(f.done, f.text, f.text + "x", f.cursor + 1))
    }

    // ---- File ----

    @Test fun bloccoRegolaECestinoNelFile() {
        val d = NotesData(
            notes = listOf(Note(1, "Codici", locked = true, remake = NoteRemake(NoteRemake.Every.DAY), madeFrom = 7)),
            trash = listOf(Note(2, "Vecchia", deletedAt = 1234)),
        )
        val back = NotesStore.parse(NotesStore.serialize(d))
        val n = back.notes.single()
        assertTrue(n.locked)
        assertEquals(NoteRemake(NoteRemake.Every.DAY), n.remake)
        assertEquals(7L, n.madeFrom)
        assertNotNull(back.trash.singleOrNull())
        assertEquals(1234L, back.trash.single().deletedAt)
    }
}
