package com.platinum20.dashboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import com.platinum20.dashboard.news.NewsStore
import com.platinum20.dashboard.ui.screens.ActionBubble
import com.platinum20.dashboard.ui.screens.BubbleAction
import com.platinum20.dashboard.ui.screens.ItemKind
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.weather.GeoPlace
import com.platinum20.dashboard.weather.WeatherStore
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import com.platinum20.dashboard.shifts.Shift
import com.platinum20.dashboard.shifts.ShiftEarning
import com.platinum20.dashboard.shifts.ShiftParse
import com.platinum20.dashboard.shifts.ShiftPay
import com.platinum20.dashboard.shifts.ShiftStore
import com.platinum20.dashboard.sim.Allowance
import com.platinum20.dashboard.sim.SimStatus
import com.platinum20.dashboard.sim.SimStore
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * Giro dell'app con foto di ogni schermata, per controllare l'aspetto senza un telefono.
 * Parte solo con `-Ptour=true` (workflow "Screenshot"): usa la rete vera per meteo e notizie.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xxhdpi")
class ScreenshotTour {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val outDir = File(System.getProperty("tour.dir") ?: "build/tour").apply { mkdirs() }
    private var scenario: ActivityScenario<MainActivity>? = null
    private var tourShift = 0L
    /** Le schermate che il giro doveva fotografare e non ha trovato: alla fine il giro fallisce e le elenca. */
    private val missing = mutableListOf<String>()

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("tour") == "true")
        // Il disegno hardware di Robolectric per PixelCopy (RenderNode degli elementi condivisi).
        System.setProperty("robolectric.pixelCopyRenderMode", "hardware")
        System.setProperty("robolectric.screenshot.hwrdr.native", "true")
        // Il giro gira in UTC: con il fuso di Antonio saluto, card del giorno e "Domani" sono quelli veri.
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
        runCatching { WorkManagerTestInitHelper.initializeTestWorkManager(context) }
        // Dati di esempio: una città fissa (il GPS non c'è) e qualche promemoria.
        WeatherStore.setManualPlace(context, GeoPlace("Roma", "Lazio, Italia", 41.89, 12.48))
        NotesStore.init(context)
        if (NotesStore.data.value.tasks.isEmpty()) {
            NotesStore.addTask("Comprare il latte")
            NotesStore.addTask("Chiamare il dentista")
            NotesStore.addTask("Pagare la bolletta della luce")
            NotesStore.saveNote(null, "Idee per le vacanze\nLisbona, Porto, oppure Sicilia in macchina.")
            NotesStore.saveNote(null, "Libri da leggere\nIl nome della rosa, Le città invisibili")
            NotesStore.saveDate(null, "Compleanno di Marco", LocalDate.now().plusDays(12), yearly = true)
            NotesStore.addTask("ogni mese il 5 pagare l'affitto")
            NotesStore.addTask("domani alle 9 chiamare il commercialista")
            NotesStore.saveHabit(null, "Bere 2 litri d'acqua")
            NotesStore.saveHabit(null, "Camminare 30 minuti")
            NotesStore.data.value.habits.firstOrNull()?.let { h ->
                (1L..5L).forEach { NotesStore.toggleHabit(h.id, LocalDate.now().minusDays(it)) }
            }
            NotesStore.saveParcel(null, "Cuffie", "TBA123456789012", LocalDate.now())
        }
        seedAccounts()
    }

    /** Turni e SIM finti: così Home e calendario somigliano a quelli veri di Antonio. */
    private fun seedAccounts() {
        val zone = ZoneId.of("Europe/Rome")
        val today = LocalDate.now(zone)
        fun at(day: LocalDate, h: Int) = day.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
        val now = System.currentTimeMillis()
        val done = Shift("s1", at(today.minusDays(1), 17), at(today.minusDays(1), 22),
            "Turno · Chiara Stefane, Debora Martini", "cp:1", listOf("Vincenzo Rossi"))
        val next = Shift("s2", at(today.plusDays(1), 7), at(today.plusDays(1), 12), "Turno · Debora Martini", "cp:1")
        tourShift = next.eventId
        context.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
            .putString("shifts", ShiftParse.toJson(listOf(done, next)))
            .putString("pay", ShiftPay.toJson(listOf(ShiftEarning("s1", done.start, done.end, 736.08, 110.41, 0.15, 5.0))))
            .commit()
        context.getSharedPreferences("sim", Context.MODE_PRIVATE).edit()
            .putBoolean("linked", true).putInt("format", 2)
            .putString("status", SimStatus(Allowance(62.4, 150.0), Allowance(0.0, unlimited = true), Allowance(80.0, 100.0),
                credit = 7.32, renewal = today.plusDays(9), offer = "Wind Tre GO 150", at = now).toJson().toString())
            .commit()
        // I negozi sono già aperti dall'app di prova: si riaprono per leggere questi dati.
        for (store in listOf(ShiftStore, SimStore)) {
            store::class.java.getDeclaredField("appContext").apply { isAccessible = true }.set(null, null)
        }
        ShiftStore.init(context); SimStore.init(context)
    }

    @After
    fun tearDown() {
        scenario?.close()
    }

    @Test
    @Config(qualifiers = "+night")
    fun tourDark() = tour(prefix = "scuro_")

    @Test
    fun tour() = tour(prefix = "")

    /**
     * Testo grande del telefono (giro 3, 13): Home, Agenda e una scheda (il turno) a 130% e 160%, a ogni versione
     * accanto alla pagina dei Pezzi. Si vede subito un nome tagliato o una riga che non ci sta più.
     */
    @Test
    @Config(qualifiers = "+night")
    fun testoGrande() {
        compose.mainClock.autoAdvance = false
        for (scale in listOf(1.3f, 1.6f)) {
            org.robolectric.RuntimeEnvironment.setFontScale(scale)
            val n = "testo_${(scale * 100).toInt()}_"
            scenario = ActivityScenario.launch(MainActivity::class.java)
            settle(10_000) { WeatherStore.state.value.let { it.forecast != null || it.error != null } }
            shot(n + "1_home")
            val open = tourNavigate
            if (open == null) missing += n + "agenda" else {
                for ((name, route) in listOf("2_agenda" to Routes.NOTES, "3_scheda_turno" to Routes.calendarEvent(tourShift))) {
                    scenario?.onActivity { open(route) }
                    settle(1_500); shot(n + name)
                    back()
                }
            }
            scenario?.close()
            scenario = null
        }
        org.robolectric.RuntimeEnvironment.setFontScale(1f)
        assertTrue("Foto mancanti: ${missing.joinToString()}", missing.isEmpty())
    }

    private fun tour(prefix: String) {
        compose.mainClock.autoAdvance = false
        scenario = ActivityScenario.launch(MainActivity::class.java)
        settle(until = { WeatherStore.state.value.let { it.forecast != null || it.error != null } && NewsStore.result.value != null })
        val p = prefix
        shot(p + "01_oggi")
        // Dettagli raggiungibili da Oggi
        // Le scorciatoie sono nascoste: si entra dalle card (il testo del luogo è dentro la card del meteo).
        // "Adesso · Roma": il luogo è dentro la riga in maiuscoletto della card scura.
        visit("Roma", p + "02_meteo", substring = true)
        // Niente pulsanti in alto: la ricerca si apre trascinando giù (qui l'azione del titolo, come TalkBack).
        if (action("Cerca ovunque")) {
            settle(1_500); shot(p + "04_cerca")
            scenario?.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            settle(1_000)
        } else missing += p + "04_cerca"
        scroll(down = true)
        shot(p + "05_oggi_fondo")
        // Il + della barra in basso: la cattura veloce. "Aggiungi" c'è anche nelle card: il + della barra è il più in basso.
        if (tapLowest("Aggiungi")) {
            settle(1_000); shot(p + "06_aggiungi")
            // Il + apre il fumetto per scrivere, con il suo tasto per inserire.
            if (!exists("Inserisci")) missing += p + "06_aggiungi (il fumetto del + non si è aperto)"
            scenario?.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            settle(500)
        } else missing += p + "06_aggiungi"

        if (tap("News")) { settle(3_000); shot(p + "10_news") } else missing += p + "10_news"
        // Il calendario unico (1.314) si apre dalla sua card in Home: niente più scheda Note nella barra.
        if (tap("Home") && tap("Agenda")) {
            settle(1_500); shot(p + "20_calendario")
            scroll(down = true)
            shot(p + "22_calendario_fondo")
            back()
        } else missing += p + "20_calendario"

        if (tap("Media")) {
            settle(2_000); shot(p + "30_media")
            visit("Musica", p + "31_musica")
            visit("Video", p + "32_video")
            visit("Radio", p + "33_radio_podcast", waitMs = 6_000)
        } else missing += p + "30_media"

        deepPages(p)

        // Le Impostazioni si aprono tenendo premuta una sezione della barra (qui l'azione del titolo).
        if (action("Impostazioni")) {
            settle(1_500); shot(p + "40_impostazioni")
            // Il menu: ogni riga apre la sua pagina (Note apre subito "Compila le note").
            if (tap("Home")) {
                settle(1_000); shot(p + "44_imp_home")
                visit("Località del meteo", p + "44_localita")
                visit("Card della Home", p + "45_personalizza")
                back()
            } else missing += p + "44_imp_home"
            visit("Note", p + "43_compila_da_solo")
            visit("News", p + "46_imp_news")
            if (tap("Media")) {
                settle(1_000); shot(p + "47_imp_media")
                scroll(down = true); shot(p + "47_imp_media_fondo")
                // Un CanvasDialog aperto (il token di AudD): il vetro dei dialoghi accanto alle pagine.
                if (!exists("Riconosci canzoni")) reveal("Riconosci canzoni", substring = false)
                if (tap("Riconosci canzoni")) {
                    settle(1_000); shot(p + "73_dialogo")
                    scenario?.onActivity { ShadowDialog.getLatestDialog()?.dismiss() }
                    settle(500)
                } else missing += p + "73_dialogo"
                back()
            } else missing += p + "47_imp_media"
            visit("Notifiche", p + "48_imp_notifiche")
            visit("Account", p + "49_imp_account")
            visit("Rete e backup", p + "50_imp_dati")
            if (tap("Informazioni")) {
                settle(1_000); shot(p + "51_imp_info")
                visit("novità e aggiornamenti", p + "41_aggiornamenti", waitMs = 6_000, substring = true)
                back()
            } else missing += p + "51_imp_info"
        } else missing += p + "40_impostazioni"
        assertTrue("Schermate attese che il giro non ha fotografato: ${missing.joinToString()}", missing.isEmpty())
    }

    /**
     * Le pagine profonde (dettagli, editor, player, coda, nuovo evento), aperte per rotta:
     * così si confrontano fra loro senza dipendere da dove stanno i tocchi. In ognuna anche il fumetto delle azioni.
     */
    private fun deepPages(p: String) {
        val data = NotesStore.data.value
        val pages = listOfNotNull(
            data.tasks.firstOrNull()?.let { "60_dettaglio_promemoria" to Routes.noteItem(ItemKind.TASK, it.id) },
            data.dates.firstOrNull()?.let { "61_dettaglio_data" to Routes.noteItem(ItemKind.TASK, it.id) },
            data.parcels.firstOrNull()?.let { "62_dettaglio_pacco" to Routes.noteItem(ItemKind.PARCEL, it.id) },
            data.habits.firstOrNull()?.let { "64_dettaglio_abitudine" to Routes.noteItem(ItemKind.HABIT, it.id) },
            data.notes.firstOrNull()?.let { "66_editor_nota" to Routes.noteEdit(it.id) },
            "68_news" to Routes.NEWS,
            "69_player" to Routes.PLAYER,
            "71_video_youtube" to Routes.youtubeWatch(),
            "74_sim" to Routes.SIM,
            "75_meteo" to Routes.WEATHER,
            "76_personalizza" to Routes.CUSTOMIZE,
            "77_turno" to Routes.calendarEvent(tourShift),
            "78_cerca" to Routes.SEARCH,
            "79_calendario" to Routes.NOTES,
            "80_musica" to Routes.MUSIC_DISCOVER,
            "81_video" to Routes.YOUTUBE_FEED,
            "82_radio" to Routes.RADIO,
            "83_compila_da_solo" to Routes.AUTOFILL,
        )
        for ((name, route) in pages) {
            val open = tourNavigate
            if (open == null) { missing += p + name; continue }
            scenario?.onActivity { open(route) }
            settle(1_500); shot(p + name)
            if (name == "79_calendario") {
                scroll(down = true); shot(p + name + "_fondo")
            }
            back()
        }
        // Il fumetto delle azioni (tieni premuto su una riga), sopra la pagina Note.
        scenario?.onActivity {
            ActionBubble.show(
                BubbleAction(Icons.Outlined.PushPin, "Fissa in alto") {},
                BubbleAction(Icons.Outlined.Share, "Condividi") {},
                BubbleAction(Icons.Outlined.Delete, "Elimina", danger = true) {},
            )
        }
        settle(1_000); shot(p + "72_fumetto_azioni")
        scenario?.onActivity { ActionBubble.dismiss() }
        settle(500)
    }

    /**
     * Apre una schermata toccando [label], la fotografa e torna indietro. Se la voce non è a schermo
     * aspetta che compaia (il punto del giorno carica) e scorre la lista fino a lei; se non c'è, la foto risulta mancante.
     */
    private fun visit(label: String, name: String, waitMs: Long = 3_000, substring: Boolean = false, appearMs: Long = 6_000) {
        if (!exists(label, substring)) settle(appearMs) { exists(label, substring) }
        if (!exists(label, substring)) reveal(label, substring)
        if (!tap(label, substring)) {
            missing += name
            return
        }
        settle(waitMs)
        shot(name)
        scenario?.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle(1_000)
    }

    private fun back() {
        scenario?.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle(800)
    }

    /** Esegue un'azione di accessibilità (es. "Cerca ovunque" del titolo delle sezioni). */
    private fun action(label: String): Boolean {
        val withAction = SemanticsMatcher("azione $label") { node ->
            node.config.getOrNull(SemanticsActions.CustomActions)?.any { it.label == label } == true
        }
        val nodes = compose.onAllNodes(withAction).fetchSemanticsNodes()
        val custom = nodes.firstOrNull()?.config?.get(SemanticsActions.CustomActions)?.first { it.label == label } ?: return false
        scenario?.onActivity { custom.action() }
        return true
    }

    private fun matcher(label: String, substring: Boolean) =
        (hasText(label, substring = substring, ignoreCase = substring) or hasContentDescription(label)) and hasClickAction()

    private fun exists(label: String, substring: Boolean = false): Boolean =
        compose.onAllNodes(matcher(label, substring)).fetchSemanticsNodes().isNotEmpty()

    /**
     * Porta a schermo una voce fuori dalla parte composta della lista (es. "Aggiornamenti" in fondo alle Impostazioni).
     * Riga per riga con ScrollToIndex, come [scroll]: performScrollToNode col clock fermo aspetta un frame che non arriva.
     */
    private fun reveal(label: String, substring: Boolean) {
        val list = compose.onAllNodes(hasScrollToIndexAction())
        if (list.fetchSemanticsNodes().isEmpty()) return
        for (index in 0..40) {
            if (runCatching { list.onFirst().performScrollToIndex(index) }.isFailure) break
            settle(300)
            if (exists(label, substring)) return
        }
    }

    /** Tocca, fra gli elementi cliccabili con quella descrizione, quello più in basso nello schermo. */
    private fun tapLowest(label: String): Boolean {
        // Il + della barra (dalla 1.111) ha la descrizione sull'icona dentro, non sul cerchio che si tocca.
        val direct = compose.onAllNodes(hasContentDescription(label) and hasClickAction())
        val nodes = if (direct.fetchSemanticsNodes().isNotEmpty()) direct
        else compose.onAllNodes(hasClickAction() and hasAnyChild(hasContentDescription(label)))
        val all = nodes.fetchSemanticsNodes()
        if (all.isEmpty()) return false
        val index = all.indices.maxBy { all[it].boundsInRoot.bottom }
        nodes[index].performClick()
        return true
    }

    /** Tocca il primo elemento cliccabile con quel testo; false se non c'è. */
    private fun tap(label: String, substring: Boolean = false): Boolean {
        val text = hasText(label, substring = substring, ignoreCase = substring)
        val nodes = compose.onAllNodes((text or hasContentDescription(label)) and hasClickAction())
        if (nodes.fetchSemanticsNodes().isEmpty()) return false
        // L'azione di clic, non un tocco: una voce scorsa sotto la barra in alto (titolo e chip
        // delle Impostazioni) col tocco colpirebbe la barra.
        nodes.onFirst().performSemanticsAction(SemanticsActions.OnClick)
        return true
    }

    /** Scorre la lista della schermata verso il fondo (azione semantica: col clock fermo gli swipe non arrivano). */
    private fun scroll(down: Boolean) {
        val list = compose.onAllNodes(hasScrollToIndexAction()).onFirst()
        if (!down) {
            runCatching { list.performScrollToIndex(0) }
        } else {
            for (index in 12 downTo 1) {
                if (runCatching { list.performScrollToIndex(index) }.isSuccess) break
            }
        }
        settle(1_500)
    }

    /** Lascia girare l'app (rete compresa) per un po', o finché [until] è vero. */
    private fun settle(maxMs: Long = 25_000, until: () -> Boolean = { false }) {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < maxMs && !until()) {
            compose.mainClock.advanceTimeBy(100)
            ShadowLooper.idleMainLooper()
            Thread.sleep(50)
        }
        repeat(20) {
            compose.mainClock.advanceTimeBy(100)
            ShadowLooper.idleMainLooper()
        }
    }

    private fun shot(name: String) {
        // Disegniamo la finestra a mano: captureToImage aspetterebbe un frame che col clock fermo non arriva.
        // Prima col disegno hardware di Robolectric (gli elementi condivisi usano RenderNode, che il disegno
        // software rifiuta), poi col disegno software se quello non c'è.
        scenario?.onActivity { activity ->
            val view = activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            var copied = false
            runCatching {
                PixelCopy.request(activity.window, bitmap, { copied = it == PixelCopy.SUCCESS }, Handler(Looper.getMainLooper()))
                ShadowLooper.idleMainLooper()
            }
            val canvas = Canvas(bitmap)
            if (!copied) {
                val ok = runCatching { view.draw(canvas) }.isSuccess
                if (!ok) { missing += "$name (disegno)"; return@onActivity }
            }
            // I dialoghi (il + della barra, "Nuovo pacco"…) sono un'altra finestra: si disegnano sopra, al centro, col velo.
            ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }?.window?.decorView?.let { dialog ->
                if (dialog.width > 0 && dialog.height > 0) {
                    canvas.drawColor(0x99000000.toInt())
                    canvas.save()
                    canvas.translate((view.width - dialog.width) / 2f, (view.height - dialog.height) / 2f)
                    runCatching { dialog.draw(canvas) }
                    canvas.restore()
                }
            }
            File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
