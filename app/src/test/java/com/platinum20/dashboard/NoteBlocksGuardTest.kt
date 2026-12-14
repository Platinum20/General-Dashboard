package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tabella, linea e vocale sono pezzi unici (1.589); i link "@" e i vocali si cancellano tutti insieme. */
class NoteBlocksGuardTest {
    private val table = "Sopra\n| a | b |\n| 1 | 2 |\nSotto"
    private val tEnd = table.indexOf("\nSotto")

    @Test
    fun cursorNeverStaysInsideABlock() {
        // Mai dentro un blocco (2026-12-09): all'inizio della riga sotto.
        assertEquals(tEnd + 1, NoteLines.outOfPrefix(table, table.indexOf("| 1")))
        assertEquals(tEnd + 1, NoteLines.outOfPrefix(table, table.indexOf("| a") + 3))
        assertEquals(0, NoteLines.outOfPrefix(table, 0))
        assertEquals(listOf(6..tEnd), NoteLines.blocks(table))
    }

    @Test
    fun typingAfterATableGoesBelowIt() {
        val typed = table.substring(0, tEnd) + "x" + table.substring(tEnd)
        val e = NoteLines.guardBlocks(table, typed)!!
        assertEquals("Sopra\n| a | b |\n| 1 | 2 |\nx\nSotto", e.text)
        assertEquals(tEnd + 2, e.start)
        // Invio in fondo alla tabella va bene così.
        val enter = table.substring(0, tEnd) + "\n" + table.substring(tEnd)
        assertEquals(enter, NoteLines.guardBlocks(table, enter)?.text ?: enter)
        // Una bacheca in mezzo alla nota: Invio in fondo non continua le sue schede.
        val mid = "sopra\n[bacheca]\n[ ] scheda\nsotto"
        val end = mid.indexOf("\nsotto")
        assertNull(NoteLines.afterEdit(mid, mid.substring(0, end) + "\n" + mid.substring(end), end + 1))
        // In fondo a una bacheca Invio fa solo una riga nuova, non una scheda nascosta (2026-12-09).
        val board = "sopra\n[bacheca]\n[ ] scheda"
        assertEquals(board + "\n", NoteLines.guardBlocks(board, board + "\n")!!.text)
        // Scrivere dentro una riga della tabella non la rompe.
        val inside = table.indexOf("| 1") + 1
        assertEquals(table.substring(0, tEnd) + "\nz" + table.substring(tEnd), NoteLines.guardBlocks(table, table.substring(0, inside) + "z" + table.substring(inside))!!.text)
    }

    @Test
    fun backspaceRemovesTheWholeTable() {
        // Indietro in fondo alla tabella.
        assertEquals("Sopra\nSotto", NoteLines.guardBlocks(table, table.removeRange(tEnd - 1, tEnd))!!.text)
        // Indietro a inizio della riga sotto (2026-12-09): il primo accende la tabella, il secondo la toglie.
<<<<<<< HEAD
        val e = NoteLines.guardBlocks(table, table.removeRange(tEnd, tEnd + 1), cursor = tEnd + 1)!!
        assertEquals(table, e.text)
        assertEquals(tEnd + 1, e.start)
        assertEquals(6, e.arm)
        assertEquals(6..tEnd, NoteLines.armedBlock(e.text, e.arm))
        val gone = NoteLines.guardBlocks(e.text, e.text.removeRange(e.start - 1, e.start), cursor = e.start, armed = e.arm)!!
        assertEquals("Sopra\nSotto", gone.text)
        assertEquals(6, gone.start)
        assertNull(gone.arm)
        assertNull(NoteLines.armedBlock(gone.text, null))
=======
        val e = NoteLines.guardBlocks(table, table.removeRange(tEnd, tEnd + 1))!!
        assertEquals(table, e.text)
        assertEquals(tEnd, e.start)
        assertEquals(6..tEnd, NoteLines.armedBlock(e.text, e.start))
        val gone = NoteLines.guardBlocks(e.text, e.text.removeRange(e.start - 1, e.start))!!
        assertEquals("Sopra\nSotto", gone.text)
        assertEquals(6, gone.start)
        assertNull(NoteLines.armedBlock(gone.text, gone.start))
>>>>>>> origin/main
        // Tabella in fondo alla nota: se ne va anche il "\n" prima.
        val last = "Sopra\n| a | b |"
        assertEquals("Sopra", NoteLines.guardBlocks(last, last.dropLast(1))!!.text)
        // Indietro all'inizio della tabella non la incolla alla riga sopra.
        val glued = NoteLines.guardBlocks(table, table.removeRange(5, 6))!!
        assertEquals(table, glued.text)
        assertEquals(5, glued.start)
        // Cose lontane dalla tabella non si toccano.
        assertNull(NoteLines.guardBlocks(table, table.dropLast(1)))
    }

    @Test
    fun dividerAndAudioAreBlocksToo() {
        val d = "uno\n---\ndue"
        assertEquals("uno\n---\nx\ndue", NoteLines.guardBlocks(d, "uno\n---x\ndue")!!.text)
        assertEquals("uno\ndue", NoteLines.guardBlocks(d, "uno\n--\ndue")!!.text)
        val a = "nota\n[🎙 Audio 0:12](audio:/x/1.m4a)\nfine"
        assertEquals(NoteLines.Kind.AUDIO, NoteLines.lineAt(a, 6).kind)
        val end = a.indexOf("\nfine")
        assertEquals("nota\nfine", NoteLines.guardBlocks(a, a.removeRange(end - 1, end))!!.text)
        assertEquals(end + 1, NoteLines.outOfPrefix(a, 7))
        // Un vocale in mezzo a una frase è un link: si cancella tutto insieme.
        val mid = "ascolta [🎙 Audio 0:12](audio:/x/1.m4a) dopo"
        assertEquals("ascolta dopo", NoteFormat.deleteMention(mid, mid.removeRange(12, 13), 12)!!.text)
    }

    @Test
    fun mentionGoesAwayInOnePiece() {
        val t = "vedi [Spesa](nota:12) poi"
        val e = NoteFormat.deleteMention(t, t.removeRange(8, 9), 8)!!
        assertEquals("vedi poi", e.text)
        assertEquals(5, e.start)
        assertNull(NoteFormat.deleteMention(t, t.removeRange(1, 2), 1))
        assertEquals(listOf(5..20), NoteFormat.mentions(t))
    }

    /** 2026-12-09: le righe uguali di una tabella nuova hanno ognuna la sua altezza (prima l'editor ballava). */
    @Test
    fun sameRowsKeepTheirOwnHeight() {
        val t = "sopra\n|  |  |\n|  |  |\nsotto"
        val k = NoteLines.sizeKeys(t)
        assertEquals("|  |  |", k[1])
        assertEquals("|  |  |" + NoteLines.KEY_SEP + "1", k[2])
        assertEquals(4, k.values.toSet().size)
    }

    /** La tabella dal + (2026-12-09): il cursore va nella riga vuota sotto, come per gli altri blocchi. */
    @Test
    fun cursorGoesBelowANewTable() {
        val (t0, line) = com.platinum20.dashboard.notes.NoteTable.insert("sopra", 5)
        val e = NoteLines.belowBlock(t0, line)
        assertEquals(t0 + "\n", e.text)
        assertEquals(e.text.length, e.start)
        val mid = NoteLines.belowBlock("sopra\n| a |\n| b |\nsotto", 1)
        assertEquals("sopra\n| a |\n| b |\n\nsotto", mid.text)
        assertEquals("sopra\n| a |\n| b |\n".length, mid.start)
    }
}
