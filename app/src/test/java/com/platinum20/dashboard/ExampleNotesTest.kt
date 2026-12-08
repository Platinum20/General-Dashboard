package com.platinum20.dashboard

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.notes.ExampleNotes
import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NoteLists
import com.platinum20.dashboard.notes.NoteSmart
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.NotesStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Le note di esempio (2026-11-24): usano tutti i blocchi dell'editor e i link portano alle note giuste. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ExampleNotesTest {
    private val ids = ExampleNotes.Ids(100, 101, 102, 103)
    private val notes = ExampleNotes.notes(ids, 1_000_000_000L, "/foto/lavagna.jpg", "/foto/napoli.jpg")

    @Test
    fun usanoTuttiIBlocchi() {
        val kinds = notes.flatMap { n -> NoteLines.parse(n.text).map { it.kind } }.toSet()
        val wanted = setOf(
            NoteLines.Kind.TEXT, NoteLines.Kind.BULLET, NoteLines.Kind.CHECK, NoteLines.Kind.HEADING, NoteLines.Kind.NUMBER,
            NoteLines.Kind.QUOTE, NoteLines.Kind.CALLOUT, NoteLines.Kind.DIVIDER, NoteLines.Kind.TABLE, NoteLines.Kind.COLUMNS,
            NoteLines.Kind.PAGE, NoteLines.Kind.BOOKMARK, NoteLines.Kind.BOARD, NoteLines.Kind.IMAGE,
        )
        assertEquals(emptySet<NoteLines.Kind>(), wanted - kinds)
        assertTrue(notes.any { n -> NoteLines.parse(n.text).any { it.level > 0 } })
        val spans = notes.flatMap { NoteFormat.spans(it.text).map { s -> s.kind } }.toSet()
        listOf(NoteFormat.Kind.BOLD, NoteFormat.Kind.ITALIC, NoteFormat.Kind.STRIKE, NoteFormat.Kind.HIGHLIGHT, NoteFormat.Kind.COLOR, NoteFormat.Kind.LINK)
            .forEach { assertTrue("manca $it", it in spans) }
    }

    @Test
    fun titoliEmojiFotoETag() {
        assertEquals(listOf("☰ Spesa", "♥\uFE0E Idee regali", "✈\uFE0E Weekend a Napoli", "⚑ Lavagna della riunione"), notes.map { it.title })
        assertEquals("/foto/napoli.jpg", notes[2].cover)
        assertEquals(listOf("/foto/lavagna.jpg"), notes[3].photos)
        assertTrue("regali" in NoteSmart.tags(notes[1].text))
    }

    @Test
    fun iLinkPortanoAlleNote() {
        val urls = notes.flatMap { NoteFormat.mentionUrls(it.text) }.toSet()
        assertEquals(setOf("nota:${ids.shopping}", "nota:${ids.trip}"), urls)
    }

    @Test
    fun spesaInDaFareESiSalva() {
        val rows = NoteLists.rows(notes)
        assertTrue(rows.any { it.noteId == ids.shopping })
        val todos = ExampleNotes.todos(10, 1_000L)
        assertTrue(todos.all { it.tickable && !it.done })
        val data = NotesData(tasks = todos, notes = notes)
        assertEquals(data.notes.map { it.text }, NotesStore.parse(NotesStore.serialize(data)).notes.map { it.text })
    }

    // ---- La guida (2026-11-26, ampliata il 2026-12-02) ----
    private val P = ExampleNotes.GuidePage.entries
    private val g = P.associateWith { 200L + it.ordinal }
    private val guide = ExampleNotes.guide(g, 1_000_000_000L, "/foto/home.jpg", "/foto/copertina.jpg", "/audio/campanello.wav", "/file/prova.pdf")
    private fun page(p: ExampleNotes.GuidePage) = guide[p.ordinal]

    @Test
    fun guidaUsaTuttiIBlocchi() {
        val kinds = guide.flatMap { n -> NoteLines.parse(n.text).map { it.kind } }.toSet()
        assertEquals(emptySet<NoteLines.Kind>(), NoteLines.Kind.values().toSet() - NoteLines.Kind.BOOKMARK - kinds)
        assertTrue(guide.any { n -> NoteLines.parse(n.text).any { it.level >= 2 } })
        val spans = guide.flatMap { NoteFormat.spans(it.text).map { s -> s.kind } }.toSet()
        listOf(NoteFormat.Kind.BOLD, NoteFormat.Kind.ITALIC, NoteFormat.Kind.STRIKE, NoteFormat.Kind.HIGHLIGHT, NoteFormat.Kind.COLOR, NoteFormat.Kind.LINK)
            .forEach { assertTrue("manca $it", it in spans) }
    }

    @Test
    fun guidaIndiceFissatoELinkGiusti() {
        assertEquals(P.map { it.symbol + " " + it.title }, guide.map { it.title })
        assertTrue(guide[0].pinned && guide.drop(1).none { it.pinned })
        assertEquals(listOf("/foto/home.jpg"), guide[0].photos)
        val pages = NoteLines.parse(guide[0].text).filter { it.kind == NoteLines.Kind.PAGE }
            .map { NoteLines.pageId(guide[0].text.substring(it.start, it.end)) }
        assertEquals(P.drop(1).map { g.getValue(it) }, pages)
        val hub = g.getValue(ExampleNotes.GuidePage.HUB)
        guide.drop(1).forEach { assertTrue(it.title, "nota:$hub" in NoteFormat.mentionUrls(it.text)) }
        guide.forEach { assertTrue(it.title, "guida" in NoteSmart.tags(it.text)) }
    }

    /** Niente emoji (Antonio, 2026-12-02): ogni pagina col suo simbolo, che la conversione delle emoji lascia stare. */
    @Test
    fun guidaSenzaEmoji() {
        assertEquals(P.size, P.map { it.symbol }.toSet().size)
        guide.forEachIndexed { i, n ->
            assertEquals(P[i].symbol, n.emoji)
            assertEquals(n.emoji, com.platinum20.dashboard.notes.NoteSymbols.of(n.emoji))
            // I segni interni delle righe speciali (sotto-nota, foto, vocale) non si vedono: si tolgono prima di guardare.
            val shown = n.text.replace(Regex("""\[(📄|🖼|🎙)[^\]]*]\([^)]*\)"""), "")
            val emoji = shown.codePoints().toArray().filter { c -> c in 0x1F000..0x1FAFF || c == 0xFE0F }
            assertTrue("${n.plainTitle}: ${emoji.joinToString { Integer.toHexString(it) }}", emoji.isEmpty())
            n.text.lines().filter { it.startsWith("!!") }.forEach { line ->
                assertTrue(line, line.substring(2).substringBefore(' ') in com.platinum20.dashboard.notes.NoteSymbols.callouts)
            }
        }
        assertEquals(emptyList<Pair<Long, String>>(), ExampleNotes.symbolSwaps(guide))
    }

    /** Le pagine della guida stanno sotto l'indice e in #guida, non in Appunti (2026-12-08): nessuna riempie la card. */
    @Test
    fun guidaNonRiempieAppunti() {
        assertEquals(emptyList<Long>(), NoteLists.rows(guide).map { it.noteId })
        assertEquals(P.drop(1).map { g.getValue(it) }, guide.filter(ExampleNotes::isGuidePage).map { it.id })
        // Una nota tua con #guida e un altro titolo resta in Appunti.
        assertTrue(!ExampleNotes.isGuidePage(com.platinum20.dashboard.notes.Note(1L, "La mia guida\n#guida", 1L)))
        // La pagina vecchia, col titolo di prima, è ancora una pagina della guida.
        assertTrue(ExampleNotes.isGuidePage(com.platinum20.dashboard.notes.Note(2L, "Le note, tutto quello che sanno fare\n#guida", 1L)))
    }

    /** La pagina delle note era troppo lunga (2026-12-08): ora quattro, ognuna porta alla successiva. */
    @Test
    fun noteDivisaInPagineCorte() {
        val parts = listOf(ExampleNotes.GuidePage.NOTES, ExampleNotes.GuidePage.NOTE_BLOCKS, ExampleNotes.GuidePage.NOTE_MORE, ExampleNotes.GuidePage.NOTE_LINKS)
        parts.forEach { assertTrue(it.title, page(it).text.lines().size < 50) }
        parts.zipWithNext().forEach { (a, b) -> assertTrue(a.title, "nota:${g.getValue(b)}" in NoteFormat.mentionUrls(page(a).text)) }
        // Le voci da aprire stanno nella pagina dove la guida le chiude.
        assertTrue(ExampleNotes.FOLDED_TRY.all { "- $it" in page(ExampleNotes.GuidePage.NOTE_LINKS).text })
    }

    @Test
    fun guidaDateECodiciSiToccano() {
        val smart = NoteSmart.find(page(ExampleNotes.GuidePage.NOTES).text)
        assertTrue(smart.any { it.kind == NoteSmart.Kind.CODE && it.value == "CanvasCasa24" })
        assertTrue(smart.any { it.kind == NoteSmart.Kind.DATE && it.value.startsWith("domani alle 9") })
    }

    @Test
    fun campanelloDuraTreSecondi() {
        val wav = ExampleNotes.chimeWav()
        assertEquals("RIFF", String(wav, 0, 4))
        val seconds = (wav.size - 44) / 2.0 / 22_050
        assertEquals(3.2, seconds, 0.01)
    }

    /** Le domande d'esempio della pagina del + hanno davvero una risposta. */
    @Test
    fun domandeDellaGuidaCapite() {
        val ask = com.platinum20.dashboard.capture.Ask
        mapOf(
            "quando ho il prossimo turno?" to com.platinum20.dashboard.capture.AskKind.NEXT_SHIFT,
            "quante ore ho lavorato questo mese?" to com.platinum20.dashboard.capture.AskKind.MONTH_SHIFTS,
            "quando parte il treno?" to com.platinum20.dashboard.capture.AskKind.NEXT_TRAIN,
            "quanti giga mi restano?" to com.platinum20.dashboard.capture.AskKind.SIM,
            "piove domani?" to com.platinum20.dashboard.capture.AskKind.WEATHER,
            "quando scade la patente?" to com.platinum20.dashboard.capture.AskKind.DOCUMENT,
            "dov'è il pacco?" to com.platinum20.dashboard.capture.AskKind.PARCEL,
            "cosa ho sabato?" to com.platinum20.dashboard.capture.AskKind.AGENDA,
        ).forEach { (q, kind) -> assertEquals(q, kind, ask.parse(q, java.time.LocalDate.of(2026, 12, 2))?.kind) }
        assertTrue(page(ExampleNotes.GuidePage.PLUS).text.contains("quante ore ho lavorato questo mese?"))
    }

    @Test
    fun guidaVecchiaSiRiscriveAlSuoPosto() {
        // La prima guida (1.655): cinque note con questi titoli, l'emoji davanti.
        val old = listOf("Guida di Canvas", "Il tasto +", "Agenda e Da fare", "Le note, tutto quello che sanno fare", "Musica, video e Cerca")
            .mapIndexed { i, t -> com.platinum20.dashboard.notes.Note(900L + i, "$t\ntesto\n#guida", 1L, emoji = "x") }
        val found = ExampleNotes.guideOnPhone(old + com.platinum20.dashboard.notes.Note(990L, "Il tasto +\nsenza etichetta", 1L))
        assertEquals(
            mapOf(
                ExampleNotes.GuidePage.HUB to 900L, ExampleNotes.GuidePage.PLUS to 901L, ExampleNotes.GuidePage.AGENDA to 902L,
                ExampleNotes.GuidePage.NOTES to 903L, ExampleNotes.GuidePage.MEDIA to 904L,
            ),
            found,
        )
        // Una guida già nuova si ritrova col titolo di adesso.
        assertEquals(g, ExampleNotes.guideOnPhone(guide))
    }

    @Test
    fun leNoteDiEsempioNonHannoEmoji() {
        // Niente emoji nell'app (2026-12-02): ogni emoji diventa il simbolo che dice la stessa cosa.
        val old = listOf(guide[0].copy(emoji = "🧭"), guide[1].copy(emoji = "➕"), guide[2].copy(emoji = "🌟"), guide[3])
        assertEquals(
            listOf(old[0].id to "◎", old[1].id to "+", old[2].id to "✦"),
            ExampleNotes.symbolSwaps(old),
        )
        assertEquals("✓", com.platinum20.dashboard.notes.NoteSymbols.callout("✅"))
        assertEquals("✦", com.platinum20.dashboard.notes.NoteSymbols.callout("💡"))
    }
}
