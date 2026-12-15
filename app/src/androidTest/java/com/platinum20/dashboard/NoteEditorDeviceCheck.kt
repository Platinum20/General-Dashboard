package com.platinum20.dashboard

import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.CalendarContract
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NoteText
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.ActionBubble
import com.platinum20.dashboard.ui.screens.ActionBubbleLayer
import com.platinum20.dashboard.ui.screens.CaptureFeedbackLayer
import com.platinum20.dashboard.ui.screens.NoteEditorScreen
import com.platinum20.dashboard.ui.screens.rememberHideKeyboardOnDrag
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * L'editor delle note su un emulatore vero, con la tastiera vera: ogni interazione che Antonio usa (scrivere, Invio,
 * liste, spunte, rientri, "/", Aa, Trasforma in, colori, blocchi, "@", annulla, fumetti, emoji, copertina, vocale) e
 * la tastiera che non deve finire sopra la riga né chiudersi da sola. Per ogni passo una foto dello schermo intero
 * (tastiera compresa) e il testo della nota nel log "NoteCheck". Parte solo nel workflow "notecheck.yml".
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class NoteEditorDeviceCheck {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val instr get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instr.targetContext
    private val outDir by lazy { File(context.getExternalFilesDir(null), "note-check").apply { mkdirs() } }
    private var id = 0L
    private var name = "x"
    private var step = 0

    @Before
    fun setUp() {
        NotesStore.init(context)
        NotesStore.data.value.notes.forEach { NotesStore.deleteNote(it.id) }
        ActionBubble.dismiss()
        compose.runOnUiThread {
            // Come MainActivity: da bordo a bordo, la pagina si stringe sopra la tastiera.
            WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false)
            compose.activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
    }

    @After
    fun tearDown() {
        ActionBubble.dismiss()
    }

    // ---------------------------------------------------------------- aiuti

    /** La nota mostrata: più note nello stesso test cambiano solo questa (setContent si chiama una volta sola). */
    private val shownId = androidx.compose.runtime.mutableLongStateOf(0L)
    private var contentSet = false

    private fun open(text: String, test: String) {
        name = test
        step = 0
        id = NotesStore.saveNote(null, text)!!
        ActionBubble.dismiss()
        if (contentSet) {
            compose.runOnUiThread { shownId.longValue = id }
            compose.waitForIdle()
            return
        }
        shownId.longValue = id
        contentSet = true
        compose.setContent {
            GeneralDashboardTheme(AppTheme.CANVAS) {
                CompositionLocalProvider {
                    val hide = rememberHideKeyboardOnDrag()
                    Box(Modifier.fillMaxSize().then(hide.modifier())) {
                        val now = shownId.longValue
                        androidx.compose.runtime.key(now) { NoteEditorScreen(now) {} }
                        ActionBubbleLayer()
                        CaptureFeedbackLayer(onNotes = false)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    /** Il testo salvato: l'editor salva alla prima pausa (2026-11-24), quindi si aspetta quella pausa. */
    private fun body(): String {
        // Il tempo dei test è finto: la pausa va fatta passare all'orologio di Compose.
        compose.mainClock.advanceTimeBy(com.platinum20.dashboard.ui.screens.SAVE_PAUSE_MS + 100)
        compose.waitForIdle()
        return NoteText.split(NotesStore.note(id)?.text.orEmpty()).second
    }
    private fun kinds() = NoteLines.parse(body()).map { it.kind }

    /** Un pezzo di testo della nota a pezzi (2026-12-09): i campi con la chiave "notePieceN", non le caselle dei blocchi. */
    private val inPiece = SemanticsMatcher("pezzo di testo") { n ->
        n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)?.startsWith("notePiece") == true
    }
    private val pieceField = hasSetTextAction() and (inPiece or hasAnyAncestor(inPiece))

    /** La casella in basso (2026-12-15, come Fogli): la riga scelta si scrive lì. */
    private val boxField = hasSetTextAction() and hasAnyAncestor(androidx.compose.ui.test.hasTestTag("noteSheetBox"))

    private fun has(m: SemanticsMatcher) = compose.onAllNodes(m).fetchSemanticsNodes().isNotEmpty()

    /** Il campo che scrive adesso: la casella se c'è, se no il pezzo col fuoco, se no il primo pezzo di testo. */
    private fun field(): SemanticsNodeInteraction = when {
        has(boxField and isFocused()) -> compose.onAllNodes(boxField and isFocused()).onFirst()
        has(pieceField and isFocused()) -> compose.onAllNodes(pieceField and isFocused()).onFirst()
        has(boxField) -> compose.onAllNodes(boxField).onFirst()
        else -> compose.onAllNodes(pieceField).onFirst()
    }

    /** Scrivere come Antonio: un tocco sceglie la riga, un tocco sulla casella apre la tastiera. */
    private fun writeInBox() {
        if (!has(boxField)) return
        compose.onAllNodes(boxField).onFirst().performClick()
        settle(300)
    }

    /** Trasforma la riga dalla barra: il tasto apre il pannello al posto della tastiera, poi il nome. */
    private fun transform(name: String) {
        tap("Trasforma in")
        runCatching { compose.waitUntil(6_000) { compose.onAllNodesWithText(name, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() } }
        tapText(name)
        // Si stava scrivendo: la tastiera torna sulla casella.
        runCatching { compose.waitUntil(8_000) { imeOpen() } }
        settle(300)
    }

    /** Dal + della barra (a destra): il pannello al posto della tastiera, poi il nome del pezzo. */
    private fun plus(name: String) {
        tap("Aggiungi")
        runCatching { compose.waitUntil(6_000) { compose.onAllNodesWithText(name, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() } }
        tapText(name)
    }

    /** Il cursore in fondo alla nota: sceglie l'ultima riga dell'ultimo pezzo e scrive nella casella, in fondo. */
    private fun toEnd() {
        val last = compose.onAllNodes(pieceField).onLast()
        // A metà riga, non a sinistra: lì ci sono le spunte, che un tocco segna.
        last.performTouchInput { click(Offset(width * 0.55f, height - 12f)) }
        settle(300)
        writeInBox()
        if (!imeOpen()) runCatching { compose.waitUntil(8_000) { imeOpen() } }
        val f = field()
        val len = f.fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.EditableText)?.text?.length ?: 0
        f.performTextInputSelection(TextRange(len))
    }

    /** Un comando come da adb: i tasti passano dalla tastiera vera del telefono, come quando scrive Antonio. */
    private fun shell(cmd: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(instr.uiAutomation.executeShellCommand(cmd)).use { it.readBytes() }
    }

    /** Scrive [s] con i tasti (solo ASCII), dove c'è il cursore. */
    private fun type(s: String) {
        // Niente shell in mezzo: il testo arriva così com'è, gli spazi come %s.
        shell("input text " + s.replace(" ", "%s"))
        settle(250)
    }

    private fun key(k: Key) {
        val code = when (k) {
            Key.Enter -> 66
            Key.Backspace -> 67
            else -> error("tasto $k")
        }
        shell("input keyevent $code")
        settle(250)
    }

    private fun tap(description: String) {
        val n = compose.onNodeWithContentDescription(description, useUnmergedTree = true)
        runCatching { n.performScrollTo() }
        n.performClick()
        compose.waitForIdle()
    }

    private fun tapText(text: String, index: Int = 0, substring: Boolean = false) {
        // Le chip con solo l'icona (selettori, colori) hanno il nome nella descrizione.
        val byText = compose.onAllNodesWithText(text, substring = substring, useUnmergedTree = true)
        val n = if (byText.fetchSemanticsNodes().size > index) byText[index]
        else compose.onAllNodesWithContentDescription(text, substring = substring, useUnmergedTree = true)[index]
        runCatching { n.performScrollTo() }
        n.performClick()
        compose.waitForIdle()
    }

    private fun longClickLabel(label: String) = SemanticsMatcher("tieni premuto \"$label\"") { it.config.getOrNull(SemanticsActions.OnLongClick)?.label == label }

    private fun clickLabel(label: String) = SemanticsMatcher("clic \"$label\"") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }

    private fun imeOpen(): Boolean {
        var open = false
        compose.runOnUiThread {
            open = ViewCompat.getRootWindowInsets(compose.activity.window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
        return open
    }

    private fun imeTop(): Float {
        var top = 0f
        compose.runOnUiThread {
            val v = compose.activity.window.decorView
            val ime = ViewCompat.getRootWindowInsets(v)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
            top = (v.height - ime).toFloat()
        }
        return top
    }

    /** [top] = tocco sulla prima riga a sinistra (al centro può esserci un blocco, che prende il tocco per sé). */
    private fun focusBody(top: Boolean = false) {
        val piece = compose.onAllNodes(pieceField).onFirst()
        if (top) piece.performTouchInput { click(Offset(width * 0.55f, 20f)) } else piece.performClick()
        settle(300)
        writeInBox()
        // La prima volta la tastiera dell'emulatore può metterci di più: un secondo tocco e più pazienza.
        runCatching { compose.waitUntil(8_000) { imeOpen() } }.onFailure {
            writeInBox()
            compose.waitUntil(20_000) { imeOpen() }
        }
        compose.waitForIdle()
    }

    private fun settle(ms: Long) {
        Thread.sleep(ms)
        compose.waitForIdle()
    }

    /** Foto dello schermo intero (tastiera e fumetti compresi) e il testo della nota nel log. */
    private fun shot(label: String) {
        compose.waitForIdle()
        Thread.sleep(350)
        step++
        val file = File(outDir, "%s_%02d_%s.png".format(name, step, label))
        runCatching {
            instr.uiAutomation.takeScreenshot()?.let { b -> file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }
        note("[$name/$label] ime=${imeOpen()} body=${body().replace("\n", "⏎")}")
    }

    /** Una riga nel resoconto (logcat può perderla: va anche in un file accanto alle foto). */
    private fun note(line: String) {
        Log.i(TAG, line)
        runCatching { File(outDir, "resoconto.txt").appendText(line + "\n") }
    }

    /** Il fondo della riga del cursore sullo schermo (in pixel della finestra). */
    private fun cursorBottom(): Float {
        val node = field().fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        val l = results.first()
        val sel = node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TextSelectionRange)?.end ?: l.layoutInput.text.length
        // Il campo disegna il testo trasformato: dove cade il cursore lo dice la stessa trasformazione dell'editor.
        val shown = com.platinum20.dashboard.ui.screens.editorShown(body(), emptyList())
        val at = shown.toShown(sel.coerceIn(0, body().length)).coerceIn(0, l.layoutInput.text.length)
        return node.positionInWindow.y + l.getCursorRect(at).bottom
    }

    /** Il bordo alto della barra sopra la tastiera (Annulla e gli altri tasti). */
    private fun barTop(): Float = compose.onNodeWithContentDescription("Annulla", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow.top

    // ---------------------------------------------------------------- scrivere

    @Test
    fun titleEnterMovesToBody() {
        open("Spesa", "titolo")
        compose.onNode(hasSetTextAction() and hasTestTag("noteTitle")).performClick()
        compose.waitUntil(8_000) { imeOpen() }
        compose.onNode(hasSetTextAction() and hasTestTag("noteTitle")).performTextInputSelection(TextRange(5))
        type(" sabato")
        key(Key.Enter)
        type("latte")
        shot("invio_nel_titolo")
        val (t, b) = NoteText.split(NotesStore.note(id)!!.text)
        assertEquals("Spesa sabato", t)
        assertEquals("latte", b.trim())
    }

    @Test
    fun bulletsContinueAndEnterOnEmptyExits() {
        open("Lista\n", "punti")
        focusBody()
        transform("Punti")
        type("uno"); key(Key.Enter); type("due"); key(Key.Enter)
        shot("due_punti_e_vuoto")
        key(Key.Enter)
        type("testo")
        shot("uscito_dalla_lista")
        assertEquals(listOf(NoteLines.Kind.BULLET, NoteLines.Kind.BULLET, NoteLines.Kind.TEXT), kinds().take(3))
        assertTrue(body(), body().endsWith("testo"))
    }

    @Test
    fun markdownShortcutsAtLineStart() {
        open("Scorciatoie\n", "scorciatoie")
        focusBody()
        type("- a"); key(Key.Enter); key(Key.Enter)
        type("[] b"); key(Key.Enter); key(Key.Enter)
        type("1. c"); key(Key.Enter); type("d"); key(Key.Enter); key(Key.Enter)
        type("> e"); key(Key.Enter); key(Key.Enter)
        type("## f"); key(Key.Enter)
        type("---"); key(Key.Enter)
        type("fine")
        shot("scorciatoie")
        val k = kinds()
        Log.i(TAG, "scorciatoie: $k")
        assertTrue(k.toString(), NoteLines.Kind.BULLET in k)
        assertTrue(k.toString(), NoteLines.Kind.CHECK in k)
        assertTrue(k.toString(), k.count { it == NoteLines.Kind.NUMBER } == 2)
        assertTrue(k.toString(), NoteLines.Kind.QUOTE in k)
        assertTrue(k.toString(), NoteLines.Kind.HEADING in k)
        assertTrue(k.toString(), NoteLines.Kind.DIVIDER in k)
        assertTrue(body(), body().contains("2. d"))
    }

    @Test
    fun backspaceOnEmptyItemRemovesMark() {
        open("Lista\n- uno\n- ", "indietro")
        focusBody()
        toEnd()
        key(Key.Backspace)
        shot("indietro_su_voce_vuota")
        assertEquals(NoteLines.Kind.BULLET, kinds()[0])
        assertTrue(body(), body() == "- uno\n" || body() == "- uno")
    }

    // ---------------------------------------------------------------- spunte e rientri

    @Test
    fun tickChecklistAndNestedTicked() {
        open("Valigia\n[ ] maglie\n  [ ] calze\n[ ] scarpe", "spunte")
        shot("prima")
        compose.onAllNodes(clickLabel("Spunta"))[1].performClick()
        compose.waitForIdle()
        shot("sotto_voce_spuntata")
        assertEquals("[ ] maglie\n  [x] calze\n[ ] scarpe", body())
        compose.onAllNodes(clickLabel("Togli la spunta"))[0].performClick()
        compose.waitForIdle()
        assertEquals("[ ] maglie\n  [ ] calze\n[ ] scarpe", body())
        // Rientro di una voce spuntata.
        compose.onAllNodes(clickLabel("Spunta"))[2].performClick()
        // Come col dito: un tocco sceglie l'ultima riga.
        toEnd()
        settle(500)
        note("spunte: prima di Sotto-voce -> ${body()}")
        // Il rientro sta nel fumetto della voce (2026-11-24): tieni premuto il segno dell'ultima.
        compose.onAllNodes(longClickLabel("Scelte della riga")).fetchSemanticsNodes().size.let { n ->
            compose.onAllNodes(longClickLabel("Scelte della riga"))[n - 1].performTouchInput { longClick() }
        }
        compose.waitForIdle()
        tapText("Dentro")
        settle(500)
        shot("spuntata_rientrata")
        val last = NoteLines.parse(body()).last()
        assertEquals(1, last.level)
        assertTrue(body(), last.done)
        // Il fumetto resta aperto sulla stessa riga (2026-11-26): Fuori è già lì.
        tapText("Fuori")
        assertEquals(0, NoteLines.parse(body()).last().level)
    }

    @Test
    fun tickWithKeyboardClosedDoesNotOpenIt() {
        open("Spesa\n[ ] pane\n[ ] latte", "spunta_senza_tastiera")
        compose.onAllNodes(clickLabel("Spunta"))[0].performClick()
        settle(800)
        shot("spuntata")
        assertTrue(body(), body().startsWith("[x] pane"))
        assertFalse("la tastiera si è aperta toccando la spunta", imeOpen())
    }

    @Test
    fun lastTickSaysAllDone() {
        open("Spesa\n[x] pane\n[ ] latte", "tutto_fatto")
        compose.onAllNodes(clickLabel("Spunta"))[0].performClick()
        settle(500)
        shot("tutto_fatto")
        Log.i(TAG, "tutto fatto: ${compose.onAllNodesWithText("Tutto fatto", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size} nodi")
    }

    /** I tasti della barra subito dopo una parola scritta (la tastiera la sta ancora componendo, sottolineata). */
    @Test
    fun barRightAfterTypingAWord() {
        open("Barra\n[ ] uno", "barra_dopo_parola")
        focusBody()
        toEnd()
        key(Key.Enter)
        type("scarpe")
        note("barra: scritto -> ${body()}")
        transform("Numeri")
        note("barra: subito dopo Numeri -> ${body()}")
        settle(1200)
        shot("numeri")
        type("x")
        note("barra: e poi x -> ${body()}")
        val last = NoteLines.parse(body()).last()
        assertEquals(body(), NoteLines.Kind.NUMBER, last.kind)
        assertTrue(body(), body().endsWith("scarpex"))
        key(Key.Enter)
        type("pane")
        transform("Punti")
        settle(800)
        shot("punti")
        note("barra: Punti dopo pane -> ${body()}")
        assertEquals(body(), NoteLines.Kind.BULLET, NoteLines.parse(body()).last().kind)
    }

    /** 2026-11-24 (proposta 4): il segno trascinato di lato rientra la voce, e torna indietro. */
    @Test
    fun dragMarkSidewaysIndents() {
        open("Rientro\n[ ] uno\n[ ] due", "trascina_di_lato")
        val marks = compose.onAllNodes(longClickLabel("Scelte della riga"))
        marks[1].let { mark ->
            // Tieni premuto davvero (il tempo del tieni premuto è quello vero), poi di lato.
            mark.performTouchInput { down(center) }
            compose.mainClock.advanceTimeBy(900)
            Thread.sleep(300)
            mark.performTouchInput { repeat(10) { moveBy(Offset(18f, 0f)); advanceEventTime(16) }; up() }
        }
        settle(500)
        shot("rientrata")
        assertEquals(body(), 1, NoteLines.parse(body())[1].level)
        compose.onAllNodes(longClickLabel("Scelte della riga"))[1].let { mark ->
            // Tieni premuto davvero (il tempo del tieni premuto è quello vero), poi di lato.
            mark.performTouchInput { down(center) }
            compose.mainClock.advanceTimeBy(900)
            Thread.sleep(300)
            mark.performTouchInput { repeat(10) { moveBy(Offset(-18f, 0f)); advanceEventTime(16) }; up() }
        }
        settle(500)
        assertEquals(body(), 0, NoteLines.parse(body())[1].level)
    }

    /** 2026-11-24 (proposta 5): la riga di testo dove sta il cursore ha la maniglia; un tocco apre il suo fumetto. */
    @Test
    fun lineHandleOpensTheLineBubble() {
        open("Maniglia\nuna riga di testo", "maniglia")
        focusBody()
        toEnd()
        settle(400)
        shot("maniglia")
        // Niente maniglia (2026-12-15): tieni premuta la riga e lascia, arriva il fumetto Azioni.
        compose.onAllNodes(pieceField).onFirst().performTouchInput { longClick(Offset(width * 0.3f, 20f)) }
        compose.waitForIdle()
        settle(400)
        shot("fumetto_riga")
        // Le Azioni: Sotto, Duplica, Colore (Sposta in un'altra nota c'è solo se ci sono altre note).
        assertTrue("niente fumetto Azioni", compose.onAllNodesWithText("Duplica", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    /** 2026-11-24 (proposte 1 e 2): il + è nella barra, e l'ultimo tasto chiude la tastiera. */
    @Test
    fun barPlusAndHideKeyboard() {
        open("Barra fissa\nciao", "barra_fissa")
        focusBody()
        shot("barra")
        compose.onNodeWithContentDescription("Aggiungi", useUnmergedTree = true).assertExists()
        tap("Chiudi la tastiera")
        settle(800)
        shot("tastiera_chiusa")
        assertFalse("la tastiera è ancora aperta", imeOpen())
    }

    // ---------------------------------------------------------------- + della barra e Aa

    /** 2026-11-24: il menu "/" non c'è più (doppione del +): la "/" resta un carattere come gli altri. */
    @Test
    fun slashIsJustText() {
        open("Menu\n", "slash")
        focusBody()
        type("/")
        shot("slash")
        assertEquals(0, compose.onAllNodesWithText("Tabella", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertTrue(body(), body().contains("/"))
    }

    /** I blocchi dal + della barra sopra la tastiera (2026-11-24): lo stesso fumetto del + in basso. */
    @Test
    fun blocksFromBarPlus() {
        open("Blocchi\n", "blocchi")
        for (entry in listOf("Colonne", "Bacheca", "Tabella")) {
            // Dopo un blocco il fuoco può stare in una cella: la tastiera non serve, basta un "Aggiungi".
            toEnd()
            compose.onAllNodesWithContentDescription("Aggiungi", useUnmergedTree = true)[0].performClick()
            compose.waitForIdle()
            shot("piu_" + entry)
            tapText(entry)
            compose.waitForIdle()
            shot(entry)
        }
        val k = kinds()
        Log.i(TAG, "blocchi: $k")
        assertTrue(k.toString(), NoteLines.Kind.COLUMNS in k)
        assertTrue(k.toString(), NoteLines.Kind.BOARD in k)
        assertTrue(k.toString(), NoteLines.Kind.TABLE in k)
    }

    @Test
    fun subNoteFromPlus() {
        open("Casa\n", "sottonota")
        focusBody()
        plus("Sotto-nota")
        compose.waitForIdle()
        shot("sottonota")
        assertTrue(body(), NoteLines.Kind.PAGE in kinds())
        assertEquals(2, NotesStore.data.value.notes.size)
    }

    @Test
    fun formatBarBoldColorAndBack() {
        open("Aa\nparola importante", "aa")
        focusBody()
        field().performTextInputSelection(TextRange(0, 6))
        compose.waitForIdle()
        shot("scelta")
        tap("Grassetto")
        shot("grassetto")
        assertTrue(body(), body().startsWith("**parola**"))
        val b = body()
        field().performTextInputSelection(TextRange(b.indexOf("importante"), b.indexOf("importante") + 10))
        compose.waitForIdle()
        tap("Colore")
        shot("colori")
        tapText("Rosso", 0)
        shot("rosso")
        assertTrue(body(), body() != b)
        // Tasto Aa senza testo scelto e X per tornare.
        toEnd()
        compose.waitForIdle()
        tap("Formati")
        shot("aa_aperto")
        // Aa cambia la fila (2026-12-15): i formati, con la freccia ferma a sinistra che torna indietro.
        compose.onNodeWithContentDescription("Grassetto", useUnmergedTree = true).assertExists()
        compose.onAllNodes(clickLabel("Indietro")).onLast().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Grassetto", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Trasforma in", useUnmergedTree = true).assertExists()
    }

    @Test
    fun transformFromBarAndFromLongPress() {
        open("Trasforma\n[ ] una voce", "trasforma")
        // Tieni premuto il quadrato: il fumetto con "Trasforma in".
        compose.onAllNodes(clickLabel("Spunta"))[0].performTouchInput { longClick() }
        compose.waitForIdle()
        shot("fumetto_voce")
        tapText("Numeri")
        shot("numeri")
        assertEquals(NoteLines.Kind.NUMBER, kinds()[0])
        compose.runOnUiThread { ActionBubble.dismiss() }
        compose.waitForIdle()
        // Dalla barra: Trasforma.
        focusBody()
        transform("Citazione")
        shot("citazione")
        assertEquals(NoteLines.Kind.QUOTE, kinds()[0])
        transform("Riquadro")
        shot("riquadro")
        assertEquals(NoteLines.Kind.CALLOUT, kinds()[0])
    }

    @Test
    fun undoRedo() {
        open("Annulla\n", "annulla")
        focusBody()
        type("ciao")
        settle(1200)
        type(" mondo")
        tap("Annulla")
        shot("annullato")
        val after = body()
        assertTrue(after, after != "ciao mondo")
        tap("Ripeti")
        shot("ripetuto")
        assertEquals("ciao mondo", body())
    }

    // ---------------------------------------------------------------- @

    @Test
    fun mentionNoteAndCalendarEvent() {
        val other = NotesStore.saveNote(null, "Spesa settimanale\nlatte")!!
        NotesStore.setNoteEmoji(other, "🛒")
        val event = addCalendarEvent("Dentista Rossi")
        open("Tag\n", "tag")
        focusBody()
        type("vedi @Spe")
        shot("cerca_nota")
        tapText("Spesa settimanale", substring = true)
        shot("tag_nota")
        assertTrue(body(), body().contains("(nota:$other)"))
        type(" e @Dent")
        settle(1500)
        shot("cerca_evento")
        if (event) {
            tapText("Dentista Rossi", substring = true)
            shot("tag_evento")
            assertTrue(body(), body().contains("calendar/event"))
        } else Log.w(TAG, "calendario del telefono non disponibile: evento non provato")
        // Un tasto indietro dopo il tag lo toglie tutto insieme.
        val before = body()
        key(Key.Backspace)
        shot("indietro_sul_tag")
        Log.i(TAG, "indietro sul tag: '$before' -> '${body()}'")
    }

    /** Un calendario locale con un evento domani: per "@" sugli eventi del telefono. */
    private fun addCalendarEvent(title: String): Boolean = runCatching {
        val cr = context.contentResolver
        val calUri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, "prova")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL).build()
        val cal = cr.insert(calUri, ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, "prova")
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.NAME, "prova")
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "Prova")
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, "prova")
        })!!.lastPathSegment!!.toLong()
        val start = System.currentTimeMillis() + 24 * 3600_000L
        cr.insert(CalendarContract.Events.CONTENT_URI, ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, cal)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.DTEND, start + 3600_000L)
            put(CalendarContract.Events.EVENT_TIMEZONE, "Europe/Rome")
        }) != null
    }.onFailure { Log.w(TAG, "evento: $it") }.getOrDefault(false)

    // ---------------------------------------------------------------- link, foto, copertina, emoji, vocale

    @Test
    fun linkAloneBecomesPreview() {
        open("Link\n", "anteprima")
        focusBody()
        type("https://example.com")
        key(Key.Enter)
        settle(4000)
        shot("anteprima")
        assertTrue(body(), NoteLines.Kind.BOOKMARK in kinds())
    }

    @Test
    fun inlinePhotoAndCover() {
        val photo = File(context.filesDir, "prova.png")
        Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF4C8DF6.toInt()) }
            .let { b -> photo.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        open("Foto\nsopra\n" + NoteLines.imageLine(photo.path) + "\nsotto", "foto")
        NotesStore.setNoteCover(id, photo.path)
        settle(1500)
        shot("foto_e_copertina")
        compose.onNodeWithContentDescription("Foto", useUnmergedTree = true).performTouchInput { longClick() }
        compose.waitForIdle()
        shot("fumetto_foto")
        tapText("Togli")
        settle(500)
        assertFalse(body(), NoteLines.Kind.IMAGE in kinds())
        compose.onNodeWithContentDescription("Copertina", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        shot("fumetto_copertina")
        tapText("Togli")
        settle(500)
        assertEquals(null, NotesStore.note(id)?.cover)
    }

    @Test
    fun noteEmojiFromAltro() {
        open("Viaggio\nPorto", "emoji")
        tap("Altro")
        shot("altro")
        tapText("🧳")
        settle(500)
        shot("emoji_nel_titolo")
        assertEquals("🧳", NotesStore.note(id)?.emoji)
        // Tocco sull'emoji: si cambia.
        compose.onNodeWithText("🧳", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        shot("cambia_emoji")
        // Ritoccare l'emoji scelta la toglie (1.615): l'ultima "🧳" è quella del fumetto.
        compose.onAllNodesWithText("🧳", useUnmergedTree = true).fetchSemanticsNodes().size.let { n -> tapText("🧳", n - 1) }
        settle(500)
        assertEquals(null, NotesStore.note(id)?.emoji)
    }

    @Test
    fun voiceNoteRecordAndPill() {
        open("Vocale\nprima", "vocale")
        tap("Aggiungi")
        shot("aggiungi")
        tapText("Vocale")
        settle(2500)
        shot("registro")
        tap("Ferma")
        settle(800)
        shot("vocale_nella_nota")
        assertTrue(body(), body().contains("(audio:"))
        assertTrue(body(), NoteLines.Kind.AUDIO in kinds())
    }

    @Test
    fun lineBubbleMoveAndSendToTodo() {
        open("Bolla\n[ ] prima\n[ ] seconda", "fumetto_riga")
        compose.onAllNodes(clickLabel("Spunta"))[1].performTouchInput { longClick() }
        compose.waitForIdle()
        shot("fumetto")
        tapText("Su")
        assertEquals("[ ] seconda\n[ ] prima", body())
        compose.onAllNodes(clickLabel("Spunta"))[0].performTouchInput { longClick() }
        compose.waitForIdle()
        tapText("Manda in Da fare")
        settle(500)
        shot("mandata_in_da_fare")
        assertEquals("[ ] prima", body().trim())
        assertNotNull(NotesStore.data.value.tasks.firstOrNull { it.text == "seconda" })
    }

    // ---------------------------------------------------------------- tastiera

    @Test
    fun typingKeepsLineAboveKeyboard() {
        open("Lunga\n" + (1..25).joinToString("\n") { "riga $it" }, "tastiera_scrivi")
        focusBody()
        toEnd()
        compose.waitForIdle()
        repeat(12) { key(Key.Enter); type("nuova riga $it") }
        settle(900)
        shot("dopo_12_righe")
        val bottom = cursorBottom()
        val top = barTop()
        Log.i(TAG, "cursore fondo=$bottom barra cima=$top")
        assertTrue("la riga del cursore ($bottom) è sotto la barra ($top)", bottom <= top)
        assertTrue(imeOpen())
    }

    /** Antonio (1.603): toccando una riga che la pagina sposta sopra la tastiera, la tastiera non deve chiudersi. */
    @Test
    fun tapThatScrollsKeepsKeyboard() {
        open("Lunga\n" + (1..40).joinToString("\n") { "riga numero $it" }, "tastiera_tocco")
        focusBody()
        // Un tocco in basso, appena sopra la barra della tastiera: la pagina scorre da sola per portare la riga in vista.
        repeat(3) { n ->
            val nodeTop = field().fetchSemanticsNode().boundsInWindow.top
            val y = imeTop() - 210f - nodeTop
            field().performTouchInput { click(Offset(centerX, y)) }
            settle(1500)
            shot("dopo_il_tocco_$n")
            assertTrue("la tastiera si è chiusa dopo il tocco ${n + 1}", imeOpen())
            val c = cursorBottom()
            val b = barTop()
            Log.i(TAG, "tocco $n: cursore fondo=$c barra cima=$b")
            assertTrue("dopo il tocco ${n + 1} la riga del cursore ($c) resta sotto la barra ($b)", c <= b - 10)
        }
    }

    /**
     * 2026-11-24 (proposta 9): la riga toccata resta dov'è se si vede; se la tastiera che si apre la coprirebbe, sale sopra
     * la barra. Mai in cima "per forza". La tastiera resta aperta.
     */
    @Test
    fun tappedLineStaysInView() {
        open("Lunga\n" + (1..40).joinToString("\n") { "riga numero $it" }, "tocco_in_cima")
        // Come Fogli (2026-12-15): il tocco sceglie la riga, la tastiera non si apre; in basso la casella.
        val nodeTop = field().fetchSemanticsNode().boundsInWindow.top
        field().performTouchInput { click(Offset(centerX, screenHeight() * 0.6f - nodeTop)) }
        settle(800)
        shot("primo_tocco")
        assertTrue("la tastiera si è aperta col tocco", !imeOpen())
        compose.onNode(androidx.compose.ui.test.hasTestTag("noteSheetBox")).assertExists()
        // Tocco sulla casella: la tastiera, e la casella resta sopra la tastiera.
        writeInBox()
        compose.waitUntil(8_000) { imeOpen() }
        settle(1200)
        shot("casella")
        val box = compose.onNode(androidx.compose.ui.test.hasTestTag("noteSheetBox")).fetchSemanticsNode().boundsInWindow
        assertTrue("la casella (${box.bottom}) è sotto la tastiera (${imeTop()})", box.bottom <= imeTop())
        // Scorrere la nota in avanti: la tastiera si chiude, casella e barra scendono via INSIEME (non spariscono una
        // sola); fermi un attimo tornano su.
        compose.onNode(hasTestTag("noteBody")).performTouchInput { swipeUp(startY = centerY + 300f, endY = centerY - 200f) }
        settle(300)
        shot("scorsa")
        assertTrue("la tastiera si è chiusa scorrendo", !imeOpen())
        settle(1600)
        compose.onNode(androidx.compose.ui.test.hasTestTag("noteSheetBox")).assertExists()
        compose.onNodeWithContentDescription("Annulla", useUnmergedTree = true).assertExists()
    }

    private fun screenHeight(): Float {
        var h = 0f
        compose.runOnUiThread { h = compose.activity.window.decorView.height.toFloat() }
        return h
    }

    @Test
    fun dragClosesKeyboard() {
        open("Lunga\n" + (1..40).joinToString("\n") { "riga $it" }, "tastiera_trascina")
        focusBody()
        compose.onNode(hasTestTag("noteBody")).performTouchInput { swipeDown(startY = centerY - 300f, endY = centerY + 200f) }
        settle(1200)
        shot("trascinata")
        assertFalse("trascinando la tastiera resta aperta", imeOpen())
    }

    @Test
    fun tapBelowLastLineContinuesList() {
        open("Sotto\n[ ] uno", "tocco_sotto")
        compose.onNode(hasTestTag("noteBody")).performTouchInput { click(Offset(centerX, bottom + 60f)) }
        settle(1500)
        shot("tocco_sotto")
        Log.i(TAG, "tocco sotto: ${kinds()}")
        assertEquals(2, kinds().size)
        assertEquals(NoteLines.Kind.CHECK, kinds()[1])
    }

    // ---------------------------------------------------------------- blocchi del +: cancellare e andare a capo (2026-12-09)

    /** I pezzi che il + mette nella nota, come righe di testo (quelli che non chiedono niente quando arrivano). */
    private fun rawBlocks(): List<Pair<String, String>> {
        val other = NotesStore.saveNote(null, "Altra nota\nciao")!!
        return listOf(
            "linea" to "---",
            "tabella" to "| a | b |\n| 1 | 2 |",
            "colonne" to "‖ uno ‖ due ‖",
            "bacheca" to "[bacheca]\n[ ] scheda",
            "pulsante" to com.platinum20.dashboard.notes.NoteBlocks.buttonLine(com.platinum20.dashboard.notes.NoteBlocks.NEW_BUTTON),
            "codice" to "```print(1)```",
            "agenda" to com.platinum20.dashboard.notes.NoteBlocks.dayLine(java.time.LocalDate.now()),
            "abitudine" to com.platinum20.dashboard.notes.AppBlocks.habitLine(0),
            "manca" to "[Quanto manca](manca:${java.time.LocalDate.now().plusDays(10)})",
            "sottonota" to "[📄 Altra nota](nota:$other)",
            "raccolta" to "[raccolta:film]",
        )
    }

    /** Dove sta il campo del testo sullo schermo, letto senza aspettare che tutto stia fermo (per vedere se balla). */
    private fun fieldY(): Float {
        var y = Float.NaN
        compose.runOnUiThread {
            fun find(v: android.view.View): androidx.compose.ui.node.RootForTest? {
                if (v is androidx.compose.ui.node.RootForTest) return v
                if (v is android.view.ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i))?.let { return it }
                return null
            }
            val root = find(compose.activity.window.decorView) ?: return@runOnUiThread
            fun walk(n: androidx.compose.ui.semantics.SemanticsNode): androidx.compose.ui.semantics.SemanticsNode? {
                if (androidx.compose.ui.semantics.SemanticsActions.SetText in n.config) return n
                n.children.forEach { c -> walk(c)?.let { return it } }
                return null
            }
            y = walk(root.semanticsOwner.unmergedRootSemanticsNode)?.positionInWindow?.y ?: Float.NaN
        }
        return y
    }

    /** Per [ms] millisecondi guarda dove sta il campo: se va su e giù, quante volte ha cambiato direzione. */
    private fun bounces(ms: Long): Pair<Int, List<Int>> {
        val ys = mutableListOf<Int>()
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            ys += fieldY().toInt()
            Thread.sleep(40)
        }
        var turns = 0
        var dir = 0
        for (i in 1 until ys.size) {
            val d = (ys[i] - ys[i - 1]).let { if (it > 2) 1 else if (it < -2) -1 else 0 }
            if (d != 0 && dir != 0 && d != dir) turns++
            if (d != 0) dir = d
        }
        return turns to ys.distinct()
    }

    /** Indietro due volte dalla riga vuota sotto il pezzo: prima se ne va la riga vuota, poi il pezzo. */
    @Test
    fun blocksBackspaceRemoves() {
        val wrong = mutableListOf<String>()
        rawBlocks().forEach { (label, raw) ->
            open("Blocco\nsopra\n$raw\n", "indietro_$label")
            focusBody(top = true)
            settle(2800)
            toEnd()
            settle(300)
            key(Key.Backspace)
            shot("uno")
            key(Key.Backspace)
            shot("due")
            val b = body()
            note("[indietro_$label] dopo due Indietro: ${b.replace("\n", "⏎")}")
            if (b.trimEnd('\n') != "sopra") wrong += "$label → ${b.replace("\n", "⏎")}"
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** Scrivere sotto un pezzo e andare a capo: la riga resta sua, la pagina non balla. */
    @Test
    fun blocksTypeAndEnterBelow() {
        val wrong = mutableListOf<String>()
        rawBlocks().forEach { (label, raw) ->
            open("Blocco\nsopra\n$raw\n", "sotto_$label")
            focusBody(top = true)
            settle(2800)
            toEnd()
            settle(300)
            shell("input text ciao")
            val (turns, ys) = bounces(2500)
            note("[sotto_$label] scrivendo: $turns cambi di direzione, posizioni $ys")
            if (turns >= 2) wrong += "$label balla ($turns)"
            settle(200)
            key(Key.Enter)
            type("due")
            shot("scritto")
            val (turns2, ys2) = bounces(1500)
            note("[sotto_$label] dopo Invio: $turns2 cambi, posizioni $ys2")
            if (turns2 >= 2) wrong += "$label balla dopo Invio ($turns2)"
            val b = body()
            if (b != "sopra\n$raw\nciao\ndue") wrong += "$label → ${b.replace("\n", "⏎")}"
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** Invio con il cursore in fondo al pezzo (ultima riga della nota): la riga nuova va sotto. */
    @Test
    fun blocksEnterAtBlockEnd() {
        val wrong = mutableListOf<String>()
        rawBlocks().forEach { (label, raw) ->
            open("Blocco\nsopra\n$raw", "fine_$label")
            focusBody(top = true)
            settle(2800)
            toEnd()
            settle(300)
            key(Key.Enter)
            type("ciao")
            shot("invio")
            val b = body()
            note("[fine_$label] ${b.replace("\n", "⏎")}")
            if (b != "sopra\n$raw\n\nciao") wrong += "$label → ${b.replace("\n", "⏎")}"
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** Come Antonio: il + della barra, un pezzo, poi un tocco sotto e si scrive. */
    @Test
    fun blocksFromPlusThenTypeBelow() {
        val wrong = mutableListOf<String>()
        listOf("Colonne", "Bacheca", "Tabella", "Agenda", "Abitudine", "Sotto-nota").forEach { chip ->
            open("Blocco\nsopra", "piu_$chip")
            focusBody(top = true)
            settle(2800)
            toEnd()
            settle(300)
            plus(chip)
            settle(800)
            shot("messo")
            val after = body()
            note("[piu_$chip] messo: ${after.replace("\n", "⏎")}")
            compose.onNode(hasTestTag("noteBody")).performTouchInput { click(Offset(centerX, bottom - 4f)) }
            settle(800)
            shell("input text ciao")
            val (turns, ys) = bounces(2500)
            note("[piu_$chip] scrivendo sotto: $turns cambi, posizioni $ys ime=${imeOpen()}")
            if (turns >= 2) wrong += "$chip balla ($turns)"
            settle(300)
            key(Key.Enter)
            type("due")
            shot("scritto")
            val b = body()
            note("[piu_$chip] alla fine: ${b.replace("\n", "⏎")}")
            if (!b.endsWith("\nciao\ndue")) wrong += "$chip → ${b.replace("\n", "⏎")}"
            // Poi via: due Indietro dalla riga vuota sotto non servono qui; si prova il fumetto in un altro test.
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** La Linea dal + (2026-12-14, Antonio: "la riga divisoria come si fa?"): si mette e sotto si scrive. */
    @Test
    fun lineFromPlus() {
        open("Divisoria\nsopra", "linea")
        focusBody(top = true)
        settle(2800)
        toEnd()
        settle(300)
        plus("Linea")
        settle(800)
        shot("messa")
        compose.onNode(hasTestTag("noteBody")).performTouchInput { click(Offset(centerX, bottom - 4f)) }
        settle(800)
        shell("input text ciao")
        settle(600)
        shot("scritto")
        val b = body()
        note("[linea] ${b.replace("\n", "⏎")}")
        assertTrue(b.replace("\n", "⏎"), b.endsWith("---\nciao"))
    }

    /** Fra due blocchi attaccati (2026-12-14): un tocco nello spazio fa una riga e ci si scrive. */
    @Test
    fun writeBetweenTwoBlocks() {
        open("Fra\nsopra\n‖ a ‖ b ‖\n---\nfine", "fra_blocchi")
        focusBody(top = false)
        settle(1500)
        compose.onAllNodes(hasContentDescription("Scrivi qui"), useUnmergedTree = true).onFirst().performClick()
        settle(800)
        runCatching { compose.waitUntil(8_000) { imeOpen() } }
        shell("input text ciao")
        settle(600)
        shot("scritto")
        val b = body()
        note("[fra_blocchi] ${b.replace("\n", "⏎")}")
        assertEquals("sopra\n‖ a ‖ b ‖\nciao\n---\nfine", b)
    }

    /** Tabella subito sotto una bacheca (e colonne sopra): l'editor non deve ridisegnarsi senza fine. */
    @Test
    fun tableAfterBoardSettles() {
        val log = java.util.Collections.synchronizedList(mutableListOf<String>())
        com.platinum20.dashboard.ui.screens.RichBar.fitLog = { log += "${System.currentTimeMillis() % 100000} $it" }
        try {
            open("Blocchi\n", "tabella_dopo_bacheca")
            for (entry in listOf("Colonne", "Bacheca", "Tabella")) {
                toEnd()
                log += "---- $entry"
                plus(entry)
                // Niente waitForIdle: se non si ferma, qui si vede chi si rimisura.
                Thread.sleep(3000)
                val n = log.size
                Thread.sleep(1500)
                note("[tabella_dopo_bacheca] dopo $entry: ${log.size - n} misure in 1,5 s")
                if (log.size - n > 20) break
            }
        } finally {
            com.platinum20.dashboard.ui.screens.RichBar.fitLog = null
            log.takeLast(80).forEach { note("[fit] $it") }
        }
        shot("fine")
        assertTrue(kinds().toString(), NoteLines.Kind.TABLE in kinds())
    }

    /**
     * La tastiera Samsung/Gboard (2026-12-09, Antonio: «xiao» e Invio ripete la parola): la parola resta in composizione
     * (sottolineata) finché non si conferma. Qui si parla al campo come fa la tastiera vera, con la sua InputConnection.
     */
    private fun ime(block: (android.view.inputmethod.InputConnection) -> Unit) {
        compose.runOnUiThread {
            val v = compose.activity.window.decorView.findFocus() ?: error("niente col fuoco")
            val ic = v.onCreateInputConnection(android.view.inputmethod.EditorInfo()) ?: error("niente InputConnection")
            block(ic)
        }
        settle(300)
    }

    private fun composeWord(ic: android.view.inputmethod.InputConnection, w: String) {
        for (i in 1..w.length) ic.setComposingText(w.substring(0, i), 1)
    }

    @Test
    fun imeCompositionThenEnter() {
        val wrong = mutableListOf<String>()
        val ways = listOf<Pair<String, (android.view.inputmethod.InputConnection) -> Unit>>(
            "commit_poi_a_capo" to { ic -> composeWord(ic, "xiao"); ic.commitText("xiao", 1); ic.commitText("\n", 1) },
            "commit_poi_tasto" to { ic -> composeWord(ic, "xiao"); ic.commitText("xiao", 1); ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, 66)); ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, 66)) },
            "finisci_poi_tasto" to { ic -> composeWord(ic, "xiao"); ic.finishComposingText(); ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, 66)); ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, 66)) },
            "tasto_in_composizione" to { ic -> composeWord(ic, "xiao"); ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, 66)); ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, 66)) },
            "batch_samsung" to { ic -> composeWord(ic, "xiao"); ic.beginBatchEdit(); ic.finishComposingText(); ic.commitText("\n", 1); ic.endBatchEdit() },
        )
        ways.forEach { (label, how) ->
            open("Tastiera\nprima riga\n", "ime_$label")
            focusBody()
            toEnd()
            settle(2800)
            toEnd()
            settle(300)
            ime(how)
            settle(600)
            ime { ic -> composeWord(ic, "dopo"); ic.finishComposingText() }
            settle(600)
            val b = body()
            note("[ime_$label] ${b.replace("\n", "⏎")}")
            if (b != "prima riga\nxiao\ndopo") wrong += "$label → ${b.replace("\n", "⏎")}"
        }
        // Anche dopo una riga-blocco e in una lista.
        open("Tastiera\n[ ] uno\n[ ] ", "ime_lista")
        focusBody()
        settle(2800)
        toEnd()
        settle(300)
        ime { ic -> composeWord(ic, "xiao"); ic.commitText("xiao", 1); ic.commitText("\n", 1) }
        settle(600)
        note("[ime_lista] ${body().replace("\n", "⏎")}")
        if (body() != "[ ] uno\n[ ] xiao\n[ ] ") wrong += "lista → ${body().replace("\n", "⏎")}"
        // Sotto un blocco, nel pezzo di testo suo (2026-12-09).
        open("Tastiera\n‖ a ‖ b ‖\n", "ime_sotto_blocco")
        focusBody(top = true)
        settle(1500)
        toEnd()
        settle(300)
        ime { ic -> composeWord(ic, "xiao"); ic.beginBatchEdit(); ic.finishComposingText(); ic.commitText("\n", 1); ic.endBatchEdit() }
        settle(600)
        ime { ic -> composeWord(ic, "dopo"); ic.finishComposingText() }
        settle(600)
        note("[ime_sotto_blocco] ${body().replace("\n", "⏎")}")
        if (body() != "‖ a ‖ b ‖\nxiao\ndopo") wrong += "sotto blocco → ${body().replace("\n", "⏎")}"
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** Indietro sotto un blocco (2026-12-09): il primo lo accende col bordo, il secondo lo toglie. */
    @Test
    fun blockArmsThenGoes() {
        open("Bordo\nsopra\n‖ a ‖ b ‖\nsotto", "acceso")
        focusBody(top = true)
        settle(1500)
        toEnd()
        settle(400)
        field().performTextInputSelection(TextRange(0))
        settle(300)
        key(Key.Backspace)
        settle(400)
        shot("acceso")
        compose.onNode(hasContentDescription("Blocco scelto: Indietro lo toglie")).assertExists()
        assertEquals("sopra\n‖ a ‖ b ‖\nsotto", body())
        key(Key.Backspace)
        settle(600)
        shot("tolto")
        assertEquals("sopra\nsotto", body())
        assertTrue("la tastiera resta", imeOpen())
    }

    /** Il tasto in fondo alla barra (2026-12-09): chiude la tastiera; con la barra su e la tastiera giù la riapre. */
    @Test
    fun keyboardKeyToggles() {
        open("Tasto\nciao bello", "tasto_tastiera")
        focusBody()
        field().performTextInputSelection(TextRange(0, 4))
        compose.waitForIdle()
        // Indietro chiude la tastiera; con del testo scelto la barra resta.
        shell("input keyevent 4")
        settle(1200)
        shot("tastiera_giu")
        assertFalse(imeOpen())
        tap("Apri la tastiera")
        compose.waitUntil(8_000) { imeOpen() }
        shot("riaperta")
        tap("Chiudi la tastiera")
        settle(800)
        assertFalse(imeOpen())
    }

    /**
     * La casella in basso segue i blocchi (Antonio 2026-12-15): un tocco sulla colonna di destra o su una scheda della
     * bacheca sceglie proprio quella, e quello che scrivi giù va lì, non nella riga scelta prima.
     */
    @Test
    fun boxFollowsBlocks() {
        open("Blocchi\nPrima riga\n‖ Ciao ‖ Destra ‖\n[bacheca]\n[ ] scheda\nfine", "blocchi_casella")
        settle(1500)
        tapText("Prima riga", substring = true)
        settle(600)
        compose.onAllNodesWithText("Destra", useUnmergedTree = true)[0].performTouchInput { click() }
        compose.waitUntil(8_000) { imeOpen() }
        settle(600)
        shot("colonna_scelta")
        type("X")
        settle(600)
        shot("colonna_scritta")
        assertTrue(body(), "‖ Ciao ‖ DestraX ‖" in body())
        compose.onAllNodesWithText("scheda", useUnmergedTree = true)[0].performTouchInput { click() }
        settle(1000)
        shot("scheda_scelta")
        type("Y")
        settle(600)
        shot("scheda_scritta")
        assertTrue(body(), "[ ] schedaY" in body())
        assertTrue(body(), "Prima riga\n" in body())
    }

    /** La guida (2026-11-26): ogni nota da cima a fondo, per vedere tabelle che vanno a capo, colonne e spazi. */
    private fun guideNote(i: Int) {
        val ids = com.platinum20.dashboard.notes.ExampleNotes.GuidePage.entries.associateWith { it.ordinal + 1L }
        val n = com.platinum20.dashboard.notes.ExampleNotes.guide(ids, System.currentTimeMillis(), "", "", "")[i]
        open(n.text, "guida_$i")
        settle(1500)
        shot("cima")
        repeat(3) { k ->
            compose.onRoot().performTouchInput { swipeUp(startY = bottom * 0.8f, endY = bottom * 0.3f) }
            settle(1000)
            shot("giu_$k")
        }
    }

    @Test fun guide0() = guideNote(0)
    @Test fun guide1() = guideNote(1)
    @Test fun guide2() = guideNote(2)
    @Test fun guide3() = guideNote(3)
    @Test fun guide4() = guideNote(4)

    private companion object {
        const val TAG = "NoteCheck"
    }
}
