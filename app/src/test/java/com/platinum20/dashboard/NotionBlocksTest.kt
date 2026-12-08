package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteBlocks
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NoteTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Idee Notion, gruppo B (2026-12-08): pulsante, codice, file, Agenda del giorno, tabelle con tipi, ordine e conti. */
class NotionBlocksTest {
    private val day = LocalDate.of(2026, 12, 8)

    @Test
    fun pulsanteSiScriveESiRilegge() {
        val b = NoteBlocks.Button("Allenamento di oggi", listOf("[ ] Panca 3×10", "[ ] Corsa (20 min)"), withDate = true, atEnd = false)
        val line = NoteBlocks.buttonLine(b)
        assertFalse(line.substringAfter("](").contains(' '))
        assertEquals(b, NoteBlocks.button(line))
        assertEquals(NoteLines.Kind.BUTTON, NoteLines.kindOf(line).first)
        assertEquals("la data di oggi + Panca, Corsa", NoteBlocks.summary(b))
        assertEquals(NoteLines.Kind.CHECK, NoteBlocks.linesKind(b))
        assertEquals(listOf("- a", "- b"), NoteBlocks.withKind(listOf(" a", "", "b "), NoteLines.Kind.BULLET))
    }

    @Test
    fun pulsanteScriveSottoOInFondo() {
        val b = NoteBlocks.Button("Oggi", listOf("[ ] Panca"))
        val text = "Palestra\n" + NoteBlocks.buttonLine(b) + "\n## Lunedì 7 dicembre\n[x] Panca"
        val e = NoteBlocks.press(text, 1, day)
        val lines = e.text.split('\n')
        assertEquals("## Martedì 8 dicembre", lines[2])
        assertEquals("[ ] Panca", lines[3])
        assertEquals("## Lunedì 7 dicembre", lines[4])
        assertEquals(e.text.indexOf("[ ] Panca") + "[ ] Panca".length, e.start)

        val end = "Diario\n" + NoteBlocks.buttonLine(b.copy(atEnd = true, withDate = false)) + "\nieri"
        val e2 = NoteBlocks.press(end, 1, day)
        assertEquals("Diario\n${NoteBlocks.buttonLine(b.copy(atEnd = true, withDate = false))}\nieri\n[ ] Panca", e2.text)
        assertEquals(e2.text.length, e2.start)
    }

    @Test
    fun codiceFileEGiorno() {
        val code = NoteBlocks.codeLine("ssh admin@1.2.3.4\npassword: 7Gh!q2Lm")
        assertEquals(NoteLines.Kind.CODE, NoteLines.kindOf(code).first)
        assertEquals("ssh admin@1.2.3.4\npassword: 7Gh!q2Lm", NoteBlocks.code(code))
        assertEquals(NoteLines.Kind.CODE, NoteLines.kindOf(NoteBlocks.NEW_CODE).first)
        assertEquals(NoteLines.Kind.TEXT, NoteLines.kindOf("```").first)

        val file = NoteBlocks.fileLine("Contratto [2026].pdf", "/data/note-files/1-Contratto_2026_.pdf")
        assertEquals(NoteLines.Kind.FILE, NoteLines.kindOf(file).first)
        assertEquals("Contratto (2026).pdf", NoteBlocks.fileName(file))
        assertEquals("/data/note-files/1-Contratto_2026_.pdf", NoteBlocks.filePath(file))
        assertFalse(NoteBlocks.safeName("Il mio contratto (copia).pdf").contains(' '))
        assertEquals("PDF", NoteBlocks.ext("a.pdf"))
        assertEquals("12 pagine · 1,4 MB", NoteBlocks.fileDetail(12, 1_400_000))
        assertEquals(listOf("/data/note-files/1-Contratto_2026_.pdf"), NoteBlocks.filePaths("x\n$file\ny"))

        val d = NoteBlocks.dayLine(day)
        assertEquals(NoteLines.Kind.DAY, NoteLines.kindOf(d).first)
        assertEquals(day, NoteBlocks.day(d))
        assertEquals("Agenda di oggi", NoteBlocks.dayHead(day, day))
        assertEquals("Agenda di lunedì 30 novembre", NoteBlocks.dayHead(LocalDate.of(2026, 11, 30), day))
        listOf(code, file, d, NoteBlocks.buttonLine(NoteBlocks.NEW_BUTTON)).forEach { assertTrue(NoteLines.parse(it).first().isBlock) }
    }

    private val films = listOf(
        listOf("Titolo", "Anno", "Voto"),
        listOf("Dune 2", "2024", "8"),
        listOf("Interstellar", "2014", "10"),
        listOf("Barbie", "2023", "6"),
        listOf("Wonka", "", "7"),
    )

    @Test
    fun ordinaPerColonna() {
        assertEquals(NoteTable.SortKind.NUMBER, NoteTable.sortKind(films, 2))
        assertEquals(listOf("Interstellar", "Dune 2", "Wonka", "Barbie"), NoteTable.sort(films, 2, desc = true).drop(1).map { it[0] })
        assertEquals(listOf("Barbie", "Dune 2", "Interstellar", "Wonka"), NoteTable.sort(films, 0, desc = false).drop(1).map { it[0] })
        // La casella vuota va in fondo in tutti e due i versi.
        assertEquals("Wonka", NoteTable.sort(films, 1, desc = false).last()[0])
        assertEquals("Wonka", NoteTable.sort(films, 1, desc = true).last()[0])
    }

    @Test
    fun rigaCheContaRestaInFondo() {
        var g = NoteTable.setFooter(films, 2, NoteTable.Fn.AVG)
        g = NoteTable.setFooter(g, 0, NoteTable.Fn.COUNT)
        assertTrue(NoteTable.hasFooter(g))
        assertEquals(listOf("Σ conta", "", "media"), g.last())
        assertEquals("4 righe", NoteTable.footerLabel(g, 0))
        assertEquals("media 7,8", NoteTable.footerLabel(g, 2))
        assertEquals(1..4, NoteTable.bodyRange(g))
        val sorted = NoteTable.sort(g, 2, desc = true)
        assertEquals(g.last(), sorted.last())
        assertEquals("Interstellar", sorted[1][0])
        // Senza più niente da contare la riga se ne va.
        assertEquals(films, NoteTable.setFooter(NoteTable.setFooter(g, 0, null), 2, null))
        // Si scrive e si rilegge dal testo.
        val text = g.joinToString("\n") { NoteTable.row(it) }
        assertEquals(g, NoteTable.grid(text, 0..g.lastIndex))
    }

    @Test
    fun colonneConUnTipo() {
        val g = listOf(listOf("Cosa", "Fatto", "Quando", "Voto"), listOf("Olio", "sì", "12/3/2027", "4"), listOf("Gomme", "", "", "★★"))
        var t = NoteTable.retype(g, 1, NoteTable.ColType.CHECK, day)
        t = NoteTable.retype(t, 2, NoteTable.ColType.DATE, day)
        t = NoteTable.retype(t, 3, NoteTable.ColType.STARS, day)
        assertEquals(listOf("Cosa", "☐ Fatto", "◷ Quando", "★ Voto"), t[0])
        assertEquals(listOf("Olio", "✓", "12/03/2027", "★★★★"), t[1])
        assertEquals(listOf("Gomme", "", "", "★★"), t[2])
        assertEquals(listOf(NoteTable.ColType.TEXT, NoteTable.ColType.CHECK, NoteTable.ColType.DATE, NoteTable.ColType.STARS), NoteTable.types(t))
        assertEquals("Fatto", NoteTable.headerName(t[0][1]))
        assertEquals(LocalDate.of(2027, 3, 12), NoteTable.cellDate(t[1][2]))
        assertEquals(NoteTable.SortKind.CHECK, NoteTable.sortKind(t, 1))
        assertEquals("Gomme", NoteTable.sort(t, 1, desc = false)[1][0])
        assertEquals("Olio", NoteTable.sort(t, 3, desc = true)[1][0])
        // La data legata all'Agenda: il link con l'id, la data si legge lo stesso.
        val linked = NoteTable.dateCell(LocalDate.of(2027, 1, 15), 42)
        assertEquals("[15/01/2027](data:42)", linked)
        assertEquals(42L, NoteTable.cellTask(linked))
        assertEquals(LocalDate.of(2027, 1, 15), NoteTable.cellDate(linked))
        assertEquals(listOf(42L), NoteTable.tasksIn(NoteTable.setCell(t, 2, 2, linked)))
        // Il "|" dentro il link non c'è: la riga si rilegge uguale.
        assertEquals(linked, NoteTable.cells(NoteTable.row(listOf("a", linked))).last())
        // Tornando testo la data perde il link (la data in Agenda la toglie l'editor).
        assertEquals("15/01/2027", NoteTable.retype(NoteTable.setCell(t, 2, 2, linked), 2, NoteTable.ColType.TEXT, day)[2][2])
        val foot = NoteTable.setFooter(t, 1, NoteTable.Fn.COUNT)
        assertEquals("1 di 2 fatte", NoteTable.footerLabel(foot, 1))
        assertNull(NoteTable.footFn(t, 1))
    }
}
