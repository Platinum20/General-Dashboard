package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NoteMargins
import com.platinum20.dashboard.notes.NoteOutline
import com.platinum20.dashboard.notes.NotePdf
import com.platinum20.dashboard.notes.SyncBlocks
import com.platinum20.dashboard.share.ShareTexts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sotto-voci che si chiudono, sotto-note, link a un titolo, nota a margine, blocco sincronizzato (2026-12-08). */
class NoteSottoVociTest {
    private val lista = "- Da vedere\n  - Belém\n  - Alfama\n- Da mangiare\n  - Pastéis\n- Dove dormire"

    @Test fun unaVoceConSottoVociSiChiude() {
        val r = NoteLines.foldRanges(lista, setOf("Da vedere"))
        assertEquals(1, r.size)
        assertEquals("- Da vedere\n- Da mangiare\n  - Pastéis\n- Dove dormire", NoteLines.Shown(lista, r).shown)
        assertEquals(2, NoteLines.childCount(lista, 0))
        assertEquals(0, NoteLines.childCount(lista, 5))
        // Senza sotto-voci non si chiude niente.
        assertTrue(NoteLines.foldRanges(lista, setOf("Dove dormire")).isEmpty())
    }

    @Test fun chiudiTuttoPrendeTitoliEVociConSottoVoci() {
        val t = "## Viaggio\n$lista\n## Vuoto"
        assertEquals(setOf("Viaggio", "Da vedere", "Da mangiare"), NoteLines.foldKeys(t))
        // Il titolo chiuso copre già le voci: una parte sola, niente doppioni.
        assertEquals(1, NoteLines.foldRanges(t, NoteLines.foldKeys(t)).size)
    }

    @Test fun unPezzoDiventaUnaSottoNota() {
        val t = "Casa\nBagno\n- Piastrelle\n- Specchio\nCucina"
        val from = t.indexOf("Bagno") + 2
        val to = t.indexOf("Specchio") + 3
        val cut = NoteOutline.cut(t, from, to)!!
        assertEquals("Bagno", cut.title)
        assertEquals("- Piastrelle\n- Specchio", cut.body)
        val e = NoteOutline.replace(t, cut, 42)
        assertEquals("Casa\n[📄 Bagno](nota:42)\nCucina", e.text)
        assertEquals(listOf(42L), NoteOutline.subPages(e.text))
        assertEquals(NoteLines.Kind.PAGE, NoteLines.parse(e.text)[1].kind)
    }

    @Test fun indiceDiceQuanteApertePerSottoNota() {
        assertEquals("2 aperte", NoteOutline.state("T\n[ ] a\n[x] b\n[ ] c"))
        assertEquals("finita", NoteOutline.state("T\n[x] a"))
        assertNull(NoteOutline.state("T\ntesto"))
    }

    @Test fun linkAUnTitolo() {
        val url = NoteFormat.headingUrl(12, "Da mangiare & bere")
        assertFalse(url.contains(' '))
        assertEquals(12L to "Da mangiare & bere", NoteFormat.noteTarget(url))
        assertEquals(12L to null, NoteFormat.noteTarget("nota:12"))
        assertNull(NoteFormat.noteTarget("app:meteo"))
        // "Citato in" lo conta come link alla nota.
        val e = NoteFormat.mentionLink("vedi @", 5, 6, "Viaggio › Da mangiare", url)
        assertEquals(listOf(url), NoteFormat.mentionUrls(e.text))
    }

    @Test fun notaAMargineNonEsceDallaNota() {
        val t = "Discorso\nCi siamo conosciuti a Bari\nFine"
        val m = NoteMargins.set(t, 1, "guardare Marta (qui)")
        assertEquals("guardare Marta (qui)", NoteMargins.of(m.lines()[1]))
        assertEquals("Ci siamo conosciuti a Bari", NoteLines.plainLine(m.lines()[1]))
        assertFalse(ShareTexts.note(m).contains("Marta"))
        assertFalse(NotePdf.rows(m.substringAfter('\n')).any { it.second.contains("Marta") || it.second.contains(NoteMargins.MARK) })
        // Cambiata e tolta.
        assertEquals("altro", NoteMargins.of(NoteMargins.set(m, 1, "altro").lines()[1]))
        assertEquals(t, NoteMargins.set(m, 1, null))
        assertEquals(t, NoteMargins.strip(m))
    }

    @Test fun bloccoSincronizzatoVaUgualeNellAltraNotaConLeSueSpunte() {
        val id = 7L
        val a = "Mare\n- Costume\n${SyncBlocks.startLine(id)}\n[ ] Carta d'identità\n[ ] Caricatore\n[ ] Medicine\n${SyncBlocks.endLine(id)}"
        val b = "Montagna\n- Scarponi\n${SyncBlocks.startLine(id)}\n[x] Carta d'identità\n[ ] Caricatore\n${SyncBlocks.endLine(id)}\nFine"
        val out = SyncBlocks.spread(a, b)
        assertEquals(
            "Montagna\n- Scarponi\n${SyncBlocks.startLine(id)}\n[x] Carta d'identità\n[ ] Caricatore\n[ ] Medicine\n${SyncBlocks.endLine(id)}\nFine",
            out,
        )
        assertEquals(NoteLines.Kind.SYNC, NoteLines.parse(a)[2].kind)
        assertEquals(setOf(id), SyncBlocks.ids(a))
        assertEquals(2, SyncBlocks.count(listOf(a, b, "altro"), id))
        assertEquals("Carta d'identità", SyncBlocks.title(SyncBlocks.contents(a).getValue(id)))
        // Fuori da Canvas i segni non ci sono.
        assertFalse(ShareTexts.note(a).contains("⇄"))
    }

    @Test fun bloccoSiCreaSiMetteESiScollega() {
        val t = "Lista\nuno\ndue\ntre"
        val w = SyncBlocks.wrap(t, t.indexOf("uno"), t.indexOf("due") + 2, 5)
        assertEquals("Lista\n${SyncBlocks.startLine(5)}\nuno\ndue\n${SyncBlocks.endLine(5)}\ntre", w.text)
        val other = SyncBlocks.insert("Altra\n", 6, 5, listOf("uno", "due"))
        assertEquals(listOf("uno", "due"), SyncBlocks.contents(other.text)[5L])
        assertEquals(t, SyncBlocks.unwrap(w.text, 5))
        assertEquals("Lista\ntre", SyncBlocks.remove(w.text, 5))
        // Un segno senza compagno non fa un blocco.
        assertTrue(SyncBlocks.blocks("x\n${SyncBlocks.startLine(9)}\ny").isEmpty())
    }
}
