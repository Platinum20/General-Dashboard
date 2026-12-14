package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NotePieces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** La nota a pezzi (2026-12-09): testo e blocchi separati, il testo salvato resta uguale. */
class NotePiecesTest {
    private val cols = "‖ a ‖ b ‖"
    private val note = "sopra\n$cols\nsotto"

    @Test
    fun splitsTextAndBlocks() {
        val p = NotePieces.split(note)
        assertEquals(3, p.size)
        assertEquals("sopra", NotePieces.textOf(note, p[0]))
        assertTrue(p[1].block)
        assertEquals(cols, note.substring(p[1].start, p[1].end))
        assertEquals("sotto", NotePieces.textOf(note, p[2]))
    }

    @Test
    fun blockLastGetsAVirtualLine() {
        val t = "sopra\n$cols"
        val p = NotePieces.split(t)
        assertTrue(p.last().virtual)
        assertEquals("sopra\n$cols\nx", NotePieces.replace(t, p.last(), "x"))
        assertEquals(t.length + 2, NotePieces.toGlobal(p.last(), 1))
        // Un blocco in cima: niente pezzo vuoto sopra.
        val top = "$cols\nsotto"
        assertTrue(NotePieces.split(top).first().block)
        // Due blocchi di fila: niente testo in mezzo.
        val two = "$cols\n---\nfine"
        assertEquals(listOf(true, true, false), NotePieces.split(two).map { it.block })
        // Il blocco seguito da un a capo in fondo: un pezzo vuoto vero.
        val end = "$cols\n"
        assertEquals(false, NotePieces.split(end).last().virtual)
        assertEquals("", NotePieces.textOf(end, NotePieces.split(end).last()))
    }

    @Test
    fun editingAPieceRebuildsTheWholeText() {
        val p = NotePieces.split(note)
        assertEquals("sopra\n$cols\nsotto!", NotePieces.replace(note, p[2], "sotto!"))
        assertEquals(note.length + 1, NotePieces.toGlobal(p[2], 6))
        assertEquals(2, NotePieces.textAt(p, note.length))
        assertEquals(0, NotePieces.textAt(p, 3))
        // Un punto dentro il blocco va nel testo dopo.
        assertEquals(2, NotePieces.textAt(p, p[1].start + 2))
        assertNull(NotePieces.toLocal(p[1], p[1].start))
    }

    @Test
    fun aTableIsOnePiece() {
        val t = "a\n| x | y |\n| 1 | 2 |\nb"
        val p = NotePieces.split(t)
        assertEquals(3, p.size)
        assertEquals("| x | y |\n| 1 | 2 |", t.substring(p[1].start, p[1].end))
    }

    @Test
    fun removeAndMoveBlocks() {
        val p = NotePieces.split(note)
        val gone = NotePieces.removeBlock(note, p[1])
        assertEquals("sopra\nsotto", gone.text)
        assertEquals(6, gone.start)
        val last = "sopra\n$cols"
        assertEquals("sopra", NotePieces.removeBlock(last, NotePieces.split(last)[1]).text)
        assertEquals("$cols\nsopra\nsotto", NotePieces.moveBlock(note, p[1], up = true)!!.text)
        assertEquals("sopra\nsotto\n$cols", NotePieces.moveBlock(note, p[1], up = false)!!.text)
        val top = "$cols\nx"
        assertNull(NotePieces.moveBlock(top, NotePieces.split(top)[0], up = true))
        // Sopra un'altra tabella: scambia con tutta la tabella.
        val t = "| a |\n| b |\n$cols"
        val tp = NotePieces.split(t)
        assertEquals("$cols\n| a |\n| b |", NotePieces.moveBlock(t, tp[1], up = true)!!.text)
    }

    @Test
    fun emptyLineBetweenTwoBlocks() {
        val t = "‖ a ‖ b ‖\n---\nfine"
        val ps = NotePieces.split(t)
        val first = ps.first { it.block }
        val below = NotePieces.newLine(t, first, below = true)
        assertEquals("‖ a ‖ b ‖\n\n---\nfine", below.text)
        assertEquals(first.end + 1, below.start)
        val above = NotePieces.newLine(t, first, below = false)
        assertEquals("\n‖ a ‖ b ‖\n---\nfine", above.text)
        assertEquals(0, above.start)
        // La riga nuova è un pezzo di testo vero fra i due blocchi.
        val after = NotePieces.split(below.text)
        assertEquals(listOf(true, false, true, false), after.map { it.block })
    }
}
