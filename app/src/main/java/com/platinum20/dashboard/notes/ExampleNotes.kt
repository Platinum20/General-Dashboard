package com.platinum20.dashboard.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import java.io.File

/**
 * Le note di esempio (Antonio, 2026-11-24): con l'aggiornamento arrivano una volta sola quattro note e due cose da fare
 * vere, così le card della Home e l'editor si vedono pieni. Usano un po' tutto quello che l'editor sa fare (liste,
 * spunte, rientri, tabella, riquadro, citazione, colonne, bacheca, colori, link, sotto-nota, #tag, foto, copertina).
 * Se le cancella non tornano: il segno "fatto" sta nelle preferenze. Il testo è puro, si prova senza telefono.
 */
object ExampleNotes {
    private const val PREFS = "notes_examples"
    private const val KEY = "seeded_v1"
    /** La guida (2026-11-26) ha il suo segno: arriva anche a chi ha già avuto (o cancellato) gli esempi di prima. */
    private const val GUIDE_KEY = "guide_v1"
    /** 2026-11-26: l'emoji del "Tasto +" era un + grigio; chi ha già la guida la riceve cambiata, una volta. */
    private const val GUIDE_FIX_KEY = "guide_fix_v1"
    /** La guida ampliata (2026-12-02): quattordici pagine, riscritte anche sul telefono di chi aveva la prima. */
    // Cambiata a ogni versione che cambia quello che la guida spiega: sul telefono le pagine si riscrivono al loro posto.
    private const val GUIDE_V2_KEY = "guide_v85"
    /** 2026-12-02: i simboli nuovi di News e di "SIM, turni e account" anche sulla guida già salvata. */
    private const val GUIDE_V3_KEY = "guide_v3_symbols"
    private const val NO_EMOJI_KEY = "no_emoji_v1"
    /** Le note che hanno ancora un'emoji, col simbolo che la sostituisce. */
    fun symbolSwaps(notes: List<Note>): List<Pair<Long, String>> = notes.mapNotNull { n ->
        val e = n.emoji ?: return@mapNotNull null
        NoteSymbols.of(e)?.takeIf { it != e }?.let { n.id to it }
    }

    /** Gli id delle quattro note: servono per i link tra una nota e l'altra. */
    data class Ids(val gifts: Long, val shopping: Long, val trip: Long, val board: Long)

    /** Le quattro note, dalla più recente; [photo] e [cover] sono i file disegnati (vuoti = senza). */
    fun notes(ids: Ids, now: Long, photo: String, cover: String): List<Note> {
        val minute = 60_000L
        val gifts = """
            Idee regali
            ## Natale
            - Mamma
              - Sciarpa di lana grigia
              - Libro di ricette, ==quello con la copertina rossa==
            - Papà: cuffie per la palestra
            - Giulia
              [x] Chiedere a Marco la sua taglia
              [ ] Felpa con il cappuccio
            ## Le taglie
            | Chi | Maglia | Scarpe |
            | Mamma | M | 38 |
            | Papà | L | 43 |
            | Giulia | S | 37 |
            !!🎄 Ordinare tutto **entro il 15 dicembre**, così arriva in tempo
            Per la cena della vigilia c'è la [Spesa](nota:${ids.shopping})
            #regali #natale
        """.trimIndent()
        val shopping = """
            Spesa
            [ ] Latte
            [ ] Pane integrale
            [x] Uova
            [ ] Pomodori
              [ ] Basilico
            [ ] Caffè
            [x] Detersivo per i piatti
            !!🥛 Il latte {r:senza lattosio}, per Giulia
        """.trimIndent()
        val trip = """
            Weekend a Napoli
            Partenza **sabato alle 8:30** da Roma Termini, ritorno _domenica sera_.
            > Vedi Napoli e poi muori (ma prima una pizza)
            ## Programma
            1. Lungomare e Castel dell'Ovo
            2. Pizza da Sorbillo
            3. ~~Capri~~ troppo poco tempo, la prossima volta
            ---
            ‖ **Sabato**: centro storico e Spaccanapoli ‖ **Domenica**: Vomero e funicolare ‖
            ## Da sistemare
            [bacheca]
            [ ] Prenotare il B&B
            [-] Biglietti del treno
            [x] Chiedere le ferie
            Il B&B costa meno se si prenota {V:entro venerdì}.
            [🔗 Trenitalia](https://www.trenitalia.com)
            #viaggi
        """.trimIndent()
        val board = buildString {
            appendLine("Lavagna della riunione")
            if (photo.isNotEmpty()) appendLine(NoteLines.imageLine(photo).replace("🖼 Foto", "🖼 Lavagna"))
            appendLine("La foto della lavagna di lunedì, con i punti da ricordare.")
            appendLine("- Turno nuovo del {b:venerdì}, dalle 14 alle 22")
            appendLine("- Inventario del magazzino entro fine mese")
            appendLine("- Ferie di Natale da segnare **entro il 1° dicembre**")
            appendLine("Collegata al viaggio:")
            append("[📄 Weekend a Napoli](nota:${ids.trip})")
        }
        fun note(id: Long, text: String, ago: Int, emoji: String?, photos: List<String> = emptyList(), cover: String? = null) =
            Note(id, text, now - ago * minute, createdAt = now - ago * minute, photos = photos, emoji = emoji, cover = cover)
        return listOf(
            note(ids.shopping, shopping, 1, NoteSymbols.LIST),
            note(ids.gifts, gifts, 2, NoteSymbols.GIFT),
            note(ids.trip, trip, 3, NoteSymbols.TRIP, cover = cover.ifEmpty { null }),
            note(ids.board, board, 4, NoteSymbols.PIN, photos = listOfNotNull(photo.ifEmpty { null })),
        )
    }

    /**
     * Le pagine della guida (2026-12-02, Antonio: "voglio che spieghi veramente ogni singola cosa dell'app"): l'indice
     * e una nota per parte dell'app. [old] = il titolo che la pagina aveva nella prima guida (1.655), così chi l'ha già
     * sul telefono la riceve riscritta nella stessa nota invece che doppia.
     */
    enum class GuidePage(val title: String, val symbol: String, val old: String? = null) {
        HUB("Guida di Canvas", NoteSymbols.GUIDE, "Guida di Canvas"),
        PLUS("Il tasto + e la voce", NoteSymbols.PLUS, "Il tasto +"),
        HOME("La Home e le sue card", NoteSymbols.HOME),
        AGENDA("Agenda", NoteSymbols.CALENDAR, "Agenda e Da fare"),
        TODO("Appunti e abitudini", NoteSymbols.TODO, "Da fare e abitudini"),
        // La pagina delle note era troppo lunga e scattava (Antonio, 2026-12-08): ora sono quattro. La prima prende il
        // posto di quella vecchia sul telefono.
        NOTES("Le note: scrivere", NoteSymbols.NOTE, "Le note, tutto quello che sanno fare"),
        NOTE_BLOCKS("Le note: i blocchi", NoteSymbols.WORK),
        NOTE_MORE("Le note: ⋯ e i modelli", NoteSymbols.LIST, old = "Le note: Altro e i modelli"),
        NOTE_LINKS("Le note: raccolte e collegamenti", NoteSymbols.IDEA),
        MEDIA("Musica, video, radio e podcast", NoteSymbols.MUSIC, "Musica, video e Cerca"),
        NEWS("News e lettore", NoteSymbols.NEWS),
        SEARCH("Cerca", NoteSymbols.SEARCH),
        MAIL("Posta, documenti e biglietti", NoteSymbols.MAIL),
        ACCOUNTS("SIM, turni e account", NoteSymbols.SIM),
        WEATHER("Meteo e notifiche", NoteSymbols.WEATHER),
        // I widget sono stati tolti dall'app (2026-12-14): la pagina resta per le scorciatoie, col nome nuovo.
        SHORTCUTS("Scorciatoie", NoteSymbols.SHORTCUT, "Widget e scorciatoie"),
        SETTINGS("Impostazioni", NoteSymbols.SETTINGS),
    }

    /** Le tre voci chiuse da aprire nella pagina delle note (2026-12-08) e le loro sotto-voci. */
    val FOLDED_TRY = listOf("Prova a chiudermi: tocca il triangolino", "Da vedere", "Da mangiare")
    private val FOLDED_INSIDE = listOf(
        listOf("Eccomi, ero nascosta", "Anche io"),
        listOf("Il museo", "Il porto"),
        listOf("La pizza fritta"),
    )

    /** Il blocco sincronizzato della guida: lo stesso nelle pagine delle note e degli Appunti. */
    private const val GUIDE_SYNC_ID = 20261208L
    private fun syncBlock(): String = listOf(
        SyncBlocks.startLine(GUIDE_SYNC_ID),
        "- Cambia questa riga e guarda la pagina dell'altra nota",
        "- La linea a sinistra dice che il blocco sta in più note",
        SyncBlocks.endLine(GUIDE_SYNC_ID),
    ).joinToString("\n")

    /** La riga che apre una pagina della guida (una sotto-nota). */
    private fun pageLink(ids: Map<GuidePage, Long>, p: GuidePage) = NoteLines.pageLine(p.title, ids.getValue(p))

    /** "Poi: …", in fondo a una pagina delle note: porta alla successiva. Un link, non una sotto-nota. */
    private fun nextPage(ids: Map<GuidePage, Long>, p: GuidePage) = "Poi: [${p.title}](nota:${ids.getValue(p)})"

    /**
     * Le pagine della guida tranne l'indice (2026-12-08): stanno sotto la Guida di Canvas e nella pagina #guida, non
     * in Appunti (erano tante e finivano archiviate a mano). Pura.
     */
    fun isGuidePage(n: Note): Boolean {
        if ("#guida" !in n.text) return false
        val t = n.plainTitle
        return GuidePage.entries.any { it != GuidePage.HUB && (t == it.title || t == it.old) } && "guida" in NoteSmart.tags(n.text)
    }

    /** "Torna alla Guida di Canvas", in fondo a ogni pagina. */
    private fun back(ids: Map<GuidePage, Long>) = "Torna alla [Guida di Canvas](nota:${ids.getValue(GuidePage.HUB)})"

    /**
     * Il testo di ogni pagina della guida. Ognuna usa pezzi diversi dell'editor, così insieme li mostrano tutti
     * (titoli, liste, rientri, spunte, bacheca, tabelle, colonne, riquadri, citazioni, colori, link, date e codici
     * che si toccano, #guida, foto, vocale). Solo la bacheca di "Da fare e abitudini" ha voci aperte: le altre non
     * riempiono la card Da fare. Niente emoji (Antonio, 2026-12-02): nei riquadri i simboli di [NoteSymbols.callouts]. [map] il disegno della
     * Home, [chime] il vocale (vuoti = senza).
     */
    fun guideTexts(
        ids: Map<GuidePage, Long>,
        map: String,
        chime: String,
        /** Il PDF di prova della pagina delle note (idea 9); vuoto = senza. */
        pdf: String = "",
        today: java.time.LocalDate = java.time.LocalDate.now(),
    ): Map<GuidePage, String> {
        val hub = buildString {
            appendLine(GuidePage.HUB.title)
            appendLine("Canvas è **una Home sola** con il tasto **+** in basso a destra: niente schede, niente menu. Tutto parte da qui e ci torna.")
            if (map.isNotEmpty()) appendLine(NoteLines.imageLine(map).replace("🖼 Foto", "🖼 La Home"))
            appendLine("!!✦ Queste note sono la guida: una pagina per ogni parte dell'app. Tocca #guida per vederle tutte insieme, e cancellale quando non servono più.")
            appendLine("## Le pagine")
            GuidePage.entries.drop(1).forEach { appendLine(pageLink(ids, it)) }
            appendLine("## I gesti che valgono ovunque")
            appendLine("| Gesto | Dove | Cosa fa |")
            appendLine("| Tocca | una card, una riga | la apre |")
            appendLine("| Tieni premuto | qualsiasi cosa con delle scelte | il fumetto in basso con tutte le scelte |")
            appendLine("| Tocca ⋯ | in alto a destra, accanto alla freccia | lo stesso fumetto, per la pagina aperta |")
            appendLine("| Tira giù | in cima a una pagina | apre Cerca |")
            appendLine("| Tocca la riga in alto | in una lista | torna in cima |")
            appendLine("| Fai scorrere di lato | una riga nella pagina Appunti, la coda, una notizia | la togli, con Annulla |")
            appendLine("| Trascina la pagina | mentre scrivi | chiude la tastiera |")
            appendLine("| Indietro | una pagina aperta | torna nella sua card |")
            appendLine("## Il fumetto")
            appendLine("Ogni menu e ogni conferma è un fumetto di vetro in basso al centro:")
            appendLine("- In cima il nome, poi le righe con le azioni (ognuna dice in una riga cosa fa)")
            appendLine("- Sotto i gettoni per scegliere, e in fondo i tasti grandi")
            appendLine("  - {r:Elimina} è sempre l'ultimo a destra e chiede un secondo tocco: _Tocca ancora_")
            appendLine("  - **Condividi** si trasforma nello stesso fumetto: PDF, Copia, Manda a…")
            appendLine("- Non si chiude da solo: lo chiudi tu, con Indietro o toccando fuori")
            appendLine("- «Annulla» c'è solo dove stai cambiando qualcosa (un giorno, un'ora, un testo); «Indietro» solo nel fumetto che si è trasformato")
            appendLine("## I colori dicono una cosa sola")
            appendLine("| Colore | Vuol dire |")
            appendLine("| {b:blu} | adesso, e le azioni |")
            appendLine("| {a:arancio} | attenzione: in ritardo, scaduto, da sistemare |")
            appendLine("| {r:rosso} | elimina |")
            appendLine("Tutto il resto è inchiostro. Una pagina ha un solo blocco colorato, il più importante.")
            appendLine("---")
            appendLine("‖ **Rotella** in alto nella Home: le impostazioni ‖ **Riga arancione** in cima alla Home: c'è qualcosa da sistemare ‖")
            appendLine("> I dati vecchi lo dicono sempre, con accanto Aggiorna o Rientra.")
            append("#guida")
        }
        val plus = """
            ${GuidePage.PLUS.title}
            Un tasto solo, in basso a destra: scrivi o parli e Canvas capisce da solo **che cosa è**. Non ti chiede mai il tipo.
            ## I gesti
            1. **Tocca**: il + si apre nel riquadro per scrivere e diventa la freccia; tocca la freccia per salvare
            2. **Tieni premuto**: parli, e quello che dici finisce nel riquadro (non parte mai da solo, prima lo rileggi)
            3. Tenendo premuto, scorri **in su** per bloccare la voce e lasciare il dito
            4. Scorri **a sinistra** per annullare: il cestino diventa rosso
            ## Dove finisce
            Sopra il riquadro ci sono sempre quattro gettoni: **Evento**, **Da fare**, **Nota** e **Abitudine**. Mentre scrivi Canvas ne accende uno da solo, tu lo cambi con un tocco se serve.
            ## Mettere un evento
            1. Scrivi il quando insieme alla cosa: «domani alle 10 dentista» va in Agenda come evento
            2. Con il solo giorno («sabato pranzo dalla nonna») è un evento di tutto il giorno
            3. Senza data: tocca **Evento** prima di inviare, e il + ti chiede il giorno e l'ora
            | Scrivi | Diventa |
            | venerdì alle 20 cena da Luca | un evento in Agenda |
            | domani alle 10 dentista | un evento in Agenda |
            | compleanno di Marta 12 marzo | un evento che torna ogni anno |
            | ogni giorno leggere | un'abitudine |
            | palestra 3 volte a settimana | un'abitudine con l'obiettivo della settimana |
            | comprare le lampadine | una cosa Da fare, in Appunti |
            | tra 20 minuti forno | una cosa Da fare con l'avviso |
            | un testo su più righe | una nota, in Appunti |
            | un link di YouTube o Spotify | un video o un brano salvato per dopo |
            !!✦ Mentre scrivi, sopra il riquadro compaiono le cose che hai già: toccane una per aprirla invece di rifarla.
            !!✦ Se hai già fatto un evento con quel nome, in «Già in Canvas» la sua riga ha «Rifai»: toccalo e il nuovo prende luogo, durata e avviso di quella volta. Dici solo il giorno.
            ## Fagli una domanda
            Se scrivi una domanda, il + risponde da solo con quello che c'è sul telefono, e un tasto Apri:
            - quando ho il prossimo turno? quante ore ho lavorato questo mese?
            - quando parte il treno? quanti giga mi restano?
            - piove domani? quando scade la patente?
            - cosa ho sabato?
            ## Anche con una foto
            - Dal + aggiungi una foto: Canvas legge il testo
              - Biglietti, volantini, appunti scritti a mano
              - Una carta d'identità o una patente diventa un documento, con la sua scadenza
              - Se non trova niente da fare, la foto diventa una nota
            ## Riconosce le canzoni
            Tieni premuto il + vicino alla musica senza dire niente: dopo qualche secondo Canvas riconosce il brano e lo mette nella playlist Spotify «Sentite da Canvas». Serve il token AudD in Impostazioni › Media.
            Dopo ogni salvataggio, nel fumetto in basso c'è _Annulla_: ~~la paura di sbagliare~~ si rimedia con un tocco.
            ${back(ids)}
            #guida
        """.trimIndent()
        val home = """
            ${GuidePage.HOME.title}
            La Home risponde a una domanda: **cosa mi serve sapere adesso?** In alto il saluto con il mese, a destra la rotella delle impostazioni.
            ## Le card, dall'alto
            | Card | Cosa mostra |
            | Adesso | il meteo e le cose che contano ora: il prossimo impegno, la pioggia, quello scaduto |
            | Media | quello che suona, o da dove riprendere |
            | Musica | mix, playlist, radio e podcast |
            | Video | i nuovi video dei canali che segui |
            | Agenda | oggi e domani, e quante cose restano fino a fine mese |
            | Appunti | le cose da spuntare, le abitudini, le liste, le note e quello che salvi |
            | SIM | giga, minuti, credito e quando si rinnova |
            | Documenti | carta d'identità, patente e le loro scadenze |
            | Dalla posta | le mail importanti non lette |
            | News | le notizie nuove dall'ultima visita |
            !!✦ Agenda e Appunti restano anche vuote, con una frase; le altre card vuote si nascondono da sole.
            ## Come si usano
            - **Tocca** il titolo o la card: diventa la sua pagina; Indietro la rimette al suo posto
            - In alto nella pagina, a sinistra, c'è la freccia col nome di dove torni («← Home»); a destra, sulla stessa riga, cosa è o i numeri che contano («2 oggi»), nel Meteo la città
            - **Tieni premuta** una card per le sue scorciatoie, per esempio:
              - Meteo: Aggiorna adesso
              - News: Ascolta, Segna come lette
              - Musica: Brani che ti piacciono, Radio, Podcast
              - Video: Da vedere dopo
            - Dalla sera, Adesso guarda già a domani
            ## La riga arancione
            Compare in cima solo quando c'è qualcosa da fare per te, con le parole giuste: «Rientra in Creators Pro», «Consenti l'agenda», «Attiva Compila da solo». Toccala e ti porta lì.
            ## Sceglile tu
            Impostazioni › Home › **Card della Home**: accendi o spegni ogni card e trascinale nell'ordine che vuoi. Ripristina rimette l'ordine iniziale.
            > Dietro le pagine c'è l'alone: cambia con l'ora del giorno e con il cielo, ma tiene sempre i colori del tema.
            ${back(ids)}
            #guida
        """.trimIndent()
        val agenda = """
            ${GuidePage.AGENDA.title}
            Un calendario solo per tutto: eventi, turni, treni e voli.
            > Promemoria, compleanni, date da ricordare e scadenze dei documenti sono eventi come gli altri: stanno nel calendario del telefono, si ripetono, hanno l'avviso, e un compleanno con l'anno dice quanti anni compie: l'anno vero si scrive nella riga con la torta della sua pagina. Quello che si spunta è un Da fare e resta in Appunti, come le note.
            ## Come si legge
            - La linea a sinistra è il tempo, il segno {b:blu} è **adesso**
            - Sotto OGGI c'è tutto quello di oggi, anche quello già finito, in ordine di ora
            - Gli eventi con l'ora si leggono come un treno: partenza, durata, arrivo
            - La riga in mezzo dice, in quest'ordine: stato, durata, luogo, con chi, se si ripete, l'avviso
            - Un evento di più giorni ha due righe, Inizio e Fine, legate da una linea
            - Il mese mostra solo il mese in corso
            ## Lista, settimana, mese, anno
            In alto a destra quattro icone: lista, mese, settimana e anno (i pallini). Quella accesa è la vista che vedi. Cambiando vista resti sul giorno che stavi guardando, e l'Agenda si riapre come l'hai lasciata.
            - Tieni premute le quattro icone: il fumetto **Mostra** sceglie un tipo solo (turni, viaggi, eventi); ritocca quello acceso e torna tutta l'Agenda
            - Nella settimana tieni premuto un blocco o una striscia in alto: il fumetto di quel giorno
            - Le domeniche e le feste hanno il rosso di Elimina, che cambia col tema
            - La settimana ha sette colonne con le ore: turni ed eventi sono blocchi alti quanto durano, la linea colorata è adesso. In alto le feste e le cose senza ora
            - Un turno che passa la mezzanotte continua il giorno dopo, con «segue»
            - L'anno mostra i dodici mesi: più il cerchio di un giorno è pieno, più cose hai quel giorno. Tocca un mese per aprirlo
            - In ogni vista, se ti allontani, la pillola «← Oggi» o «Oggi →» ti riporta a oggi
            - Nel mese ogni casella ha i nomi corti delle cose di quel giorno, «+2» se non ci stanno
            - Un evento di più giorni è una barra col nome che attraversa i giorni; quando finisce, sotto il suo posto si riusa
            - Le feste sono pillole colorate; domeniche e feste hanno il numero rosso; i giorni del mese prima e dopo sono grigi
            - Trascina a sinistra o a destra per cambiare mese (o settimana, o anno); in alto quanti impegni ci sono
            - Tocca un giorno: il fumetto con le sue cose (un tocco le apre), Aggiungi in questo giorno, Apri (la lista su quel giorno)
            ## I segni piccoli
            | Segno | Vuol dire |
            | pallino {r:rosso} | due cose nello stesso momento |
            | libero | nelle settimane di turni, il giorno senza turno |
            | ritorno | il treno di andata sa quando torni |
            | Note | ci sono note attaccate a quell'evento |
            ## Le pillole
            - «Oggi ↑» o «Oggi ↓» compare quando ti allontani: un tocco e torni a oggi
            - Nella vista mese è «← Oggi» o «Oggi →»: la freccia dice da che parte sta il mese di adesso
            - «↑ 2 nuove» quando arriva qualcosa sopra lo schermo
            - «Solo turni ✕» quando c'è un filtro acceso: un tocco e torna tutto
            ## Tieni premuto una riga
            Il fumetto cambia con quello che è:
            - Evento: Apri, Biglietto, Condividi, Elimina
            In ogni fumetto c'è anche **Solo i turni** (o Solo i viaggi, Solo gli eventi): l'Agenda, anche a mese, tiene solo quel tipo finché non tocchi la pillola in basso o esci.
            ## La pagina di un evento
            In cima quando e dove (il posto si tocca e apre le indicazioni), poi i dettagli, il biglietto se c'è, e il blocco **Note**: toccalo e si apre nell'editor di tutte le note; quello che scrivi compare nella riga dell'Agenda e ti torna nella notifica. In fondo «Citato in» elenca le note che ne parlano.
            > Per esempio "portare il caricabatterie" sul treno di domani mattina.
            Un evento tuo si cambia lì, senza un'altra pagina: tocchi il titolo e scrivi, tocchi il blocco colorato per l'orario (inizio, fine, tutto il giorno; se si ripete scegli «Solo questa volta» o «Tutte le volte»), tocchi «Si ripete» o «Avviso» per sceglierli, scrivi il luogo nella sua riga. Dopo ogni cambio in basso c'è «Annulla». Il **pallino colorato** davanti al titolo cambia il colore, per tutto quello che sta in Agenda (eventi, turni, treni): tocchi un colore e la cosa lo prende ovunque; ritocchi quello acceso e torna del colore di prima. Gli stessi colori ci sono tenendo premuto l'evento e in **⋯** in alto a destra nella sua pagina. Le note con foto in Agenda prendono il colore tenendole premute.
            > Turni, viaggi, inviti di altri e calendari di sola lettura si leggono e basta: si scrive solo nelle Note (sugli inviti anche l'avviso).
            ## Treni e viaggi
            Le mail di viaggio diventano un evento solo: «Treno per Roma», con carrozza e posto. Per i treni il ritardo arriva dal vivo, in arancione, con il binario. Prima di partire c'è la notifica che segue il viaggio fermata per fermata.
            ## Compila da solo
            Se lo attivi (Impostazioni › Agenda), Canvas legge le notifiche, gli SMS e la posta e ci trova scadenze, prenotazioni e rinnovi. Quello che trova aspetta in cima alla card **Appunti** della Home: tocca ✓ per aggiungerlo in Agenda o ✕ per ignorarlo (anche dalla notifica). Pubblicità e banche non le legge. In Impostazioni › Compila da solo vedi gli ultimi aggiunti, ognuno con Togli.
            ${back(ids)}
            #guida
        """.trimIndent()
        val todo = """
            ${GuidePage.TODO.title}
            Quello che non ha una data vive nella card **Appunti** della Home, in quest'ordine:
            1. Le abitudini, in cima
            2. Le cose da spuntare (le prime cinque, le altre con «altre N ›»)
            3. Le liste delle note con voci aperte
            4. Sotto una linea sottile: appunti e foto
            5. In fondo i salvati, in due gruppi col loro divisore: **Media** (video, brani, podcast, radio) e **News** (gli articoli)
            ## Le cose da fare
            - Il quadratino si spunta con un tocco
            - Sotto il nome, quando serve: il luogo, i passi fatti («2 di 4»), «rimandata 3 volte» in {a:arancio}, «da 12 giorni»
            - Tieni premuto › **Importante**: sale in cima con un «!» arancione
            - Due cose uguali lo dicono («c'è due volte») e nel fumetto compare **Unisci**
            - Dal + con **Da fare** acceso e un'ora («domani alle 9 chiamare Luca») resta qui con l'avviso; se si ripete va in Agenda
            ## Le abitudini
            | Cosa vedi | Vuol dire |
            | il numero accanto | i giorni di fila |
            | grigia | fatta oggi, torna domani |
            | arancione | non ancora fatta, dopo le 20 |
            Tieni premuta un'abitudine: Fatta oggi, Apri, Elimina. Nella sua pagina ci sono gli ultimi giorni e l'ora del promemoria.
            ## Solo una cosa
            Nella pagina intera tieni premuta una riga: nel fumetto c'è **Solo le note** (o le liste, le abitudini, le foto, i salvati) e, se la cosa ha un #tag, **Solo #viaggi**, che mette insieme note, liste e cose da fare con quel tag. La pillola in basso «Solo note ✕» spegne il filtro.
            ## L'archivio
            Tocca il titolo DA FARE: la pagina intera si apre con ADESSO in cima, come l'Agenda. Trascina giù per vedere sopra quello fatto e archiviato: sul confine senti una piccola resistenza e una vibrazione.
            ## Prova la bacheca
            Le spunte sotto la bacheca diventano schede: tocca una scheda per spostarla in un'altra colonna.
            [bacheca]
            [ ] Scrivi "venerdì alle 20 cena da Luca" nel +
            [-] Tieni premuto un evento dell'Agenda
            [x] Apri la guida
            ## Un blocco in comune
            Le righe qui sotto sono le stesse della pagina «Le note: raccolte e collegamenti»: cambiale qui o là, cambiano tutte e due.
            ${syncBlock().replace("\n", "\n            ")}
            ${back(ids)}
            #guida
        """.trimIndent()
        val notes = buildString {
            appendLine(GuidePage.NOTES.title)
            appendLine("Si scrive come su un foglio: i segni (asterischi, trattini) **non si vedono mai**, resta il testo già formattato. Si salva da sola mentre scrivi.")
            appendLine("## Si scrive nella casella in basso")
            appendLine("Aprendo la nota la tastiera è chiusa e in basso ci sono la **casella** e la barra. **Tocca una riga** e scrivi subito: la casella prende solo quella riga e si apre la tastiera. La nota cambia mentre scrivi, Invio passa alla riga sotto. Si scrive una riga alla volta: quando arrivi in fondo alla casella, continui da solo sulla riga sotto.")
            appendLine("Tocca il vuoto a destra di una riga e scrivi in fondo a lei; tocca il vuoto sotto l'ultima riga e ne nasce una nuova.")
            appendLine("_Prova:_ tocca questa riga e aggiungi una parola.")
            appendLine("## La barra, sempre in basso")
            appendLine("Sta sempre in fondo con la casella sopra: mai una senza l'altra. Scorri in avanti e scendono via insieme, per leggere a tutto schermo; risali un po', fermati un attimo o tocca una riga e tornano. Con + o Trasforma la barra diventa il pannello e la casella resta sopra.")
            appendLine("| Tasto | Cosa fa |")
            appendLine("| Annulla, Ripeti | tornano indietro e avanti |")
            appendLine("| Dentro, Fuori | la riga rientra o esce di un livello |")
            appendLine("| Aa | i formati: grassetto, corsivo, barrato, sottolineato, colore del testo, sfondo |")
            appendLine("| Trasforma | la riga diventa testo, titolo, citazione, riquadro, punti, numeri, spunta; e Sotto-nota, Link |")
            appendLine("| + | il pannello con foto, blocchi, cose dall'app, collegamenti e raccolte |")
            appendLine("| Nota | cerca, condividi, fissa, ascolta, blocca, versioni, elimina e il resto |")
            appendLine("Il **+** sta a destra, accanto al tasto della **tastiera** (sempre fermo in fondo), come il + dell'app. + e Trasforma aprono un **pannello al posto della tastiera**, con i tasti come nelle bolle delle opzioni. Aa cambia la fila: la **freccia a sinistra**, ferma, torna indietro.")
            appendLine("Scegli del testo (tieni premuto) e la barra passa da sola ai formati. Il **Link** sta in Trasforma: scegli il testo, poi Trasforma › Link; l'indirizzo si scrive dentro la barra, che si alza.")
            appendLine("Un formato tocca solo quello che scrivi dopo: premi **G** e scrivi, il testo nasce in grassetto. Per cambiare del testo che c'è già, prima sceglilo. Colore del testo e Sfondo alzano la barra con gli **11 colori**, gli stessi di tutta l'app.")
            appendLine("_Prova:_ tocca questa riga, poi Trasforma › Spunta.")
            appendLine("## I formati")
            appendLine("- **Grassetto**, _corsivo_, ~~barrato~~ e ++sottolineato++")
            appendLine("- Testo colorato: {r:rosso}, {b:blu}, {v:verde}, {p:viola}; oppure lo sfondo: {A:mandarino}, {G:giallo}")
            appendLine("- I titoletti, come \"I formati\" qui sopra")
            appendLine("  - Le righe rientrano fino a quattro livelli")
            appendLine("    - Così")
            appendLine("> La citazione, per una frase da tenere a mente.")
            appendLine("!!✦ Il riquadro: un simbolo davanti e il testo in evidenza.")
            appendLine("---")
            appendLine("Questa è una **Linea**: si mette da **+** › Linea.")
            appendLine("## Le righe si spostano")
            appendLine("**Tieni premuta una riga** (o un blocco) e trascinala: una lineetta blu mostra dove finisce. Di lato diventa una sotto-voce o torna fuori.")
            appendLine("Tieni premuto e comincia subito a muovere: la riga si sposta e il fumetto non si apre. Tieni fermo il dito un attimo in più: il fumetto con Su e Giù, Ricordamelo ed Elimina. Quello che fa la barra (Trasforma, Dentro, Fuori, Colore in Aa) non c'è due volte.")
            appendLine("_Prova:_ porta questa riga sopra il titolo «Le righe si spostano».")
            appendLine("Scegli del testo: nel menu ci sono anche **Link** (scrivi l'indirizzo e il testo diventa un link), **Sotto-nota** (diventa una nota sua) e **In più note**.")
            appendLine("Un sito con la sua anteprima: **+** › **Sito**.")
            appendLine("## Le parti che si toccano")
            appendLine("- Una data a parole, come domani alle 9: un tocco e va in Agenda")
            appendLine("- Un codice come wifi: CanvasCasa24 si copia con un tocco")
            appendLine("- Le #etichette raccolgono le note dello stesso tema in una pagina")
            appendLine("- Con @ si apre una lista: Oggi (la data), Ricordamelo (domani alle 9), le note e gli eventi che corrispondono, e in fondo una sotto-nota nuova. Così la [Guida di Canvas](nota:${ids.getValue(GuidePage.HUB)})")
            appendLine("- Le righe con un brano diventano una playlist su Spotify")
            if (chime.isNotEmpty()) {
                appendLine("## Un vocale")
                appendLine("[🎙 Audio 0:03](${NoteAudio.SCHEME}$chime)")
            }
            appendLine("## Le foto")
            appendLine("Il testo dentro le foto si legge e si cerca. Il fumetto di una foto: Ruota, Metti per prima (diventa la copertina), Copia il testo nella nota.")
            appendLine(nextPage(ids, GuidePage.NOTE_BLOCKS))
            appendLine(back(ids))
            append("#guida")
        }
        val noteBlocks = buildString {
            appendLine(GuidePage.NOTE_BLOCKS.title)
            appendLine("I pezzi che si mettono dal **+** della barra: ognuno con qualcosa da provare qui.")
            appendLine("Per scrivere fra due pezzi attaccati: tocca lo spazio fra loro, oppure tieni premuto un pezzo › **Riga vuota** › Sopra o Sotto.")
            appendLine("!!✦ Ogni pezzo è un blocco vero, fra una riga e l'altra. Per toglierlo, uguale per tutti: tienilo premuto › **Togli** (Cancella sulla riga sotto non lo tocca). Nello stesso fumetto **Su** e **Giù** lo spostano.")
            // Idee Notion, gruppo B (2026-12-08): ogni pezzo nuovo con qualcosa da provare qui.
            appendLine("## Il pulsante")
            appendLine(NoteBlocks.buttonLine(NoteBlocks.Button("Allenamento di oggi", listOf("[ ] Panca 3×10", "[ ] Trazioni 3×8", "[ ] Corsa 20 min"))))
            appendLine("_Prova:_ tocca il tasto qui sopra: sotto arrivano la data di oggi e le righe pronte da spuntare. Tienilo premuto per cambiare cosa scrive, se va sotto il tasto o in fondo, con o senza la data. Si mette da **+** › Pulsante.")
            appendLine("## Le tabelle che sanno fare i conti")
            appendLine("| Film | ☐ Visto | ◷ Quando | ★ Voto |")
            appendLine("| Interstellar | ✓ |  | ★★★★★ |")
            appendLine("| Barbie | ✓ |  | ★★★ |")
            appendLine("| Perfect Days |  |  |  |")
            appendLine("| Σ conta | conta |  | media |")
            appendLine("- **Tieni premuto il titolo di una colonna**: Ordina (A → Z, dal più alto, dal più recente), il Tipo (Testo, Spunta, Data, Stelle) e cosa contare In fondo")
            appendLine("- Le spunte e le stelle si toccano; la stessa stella le toglie")
            appendLine("- Una data scelta in una colonna Data **va in Agenda** col nome della riga")
            appendLine("- La riga in fondo conta da sola: righe, fatte, somma, media, massimo, minimo. Un tocco sceglie cosa")
            appendLine("- Una casella si tocca come su Fogli: in basso compare con il suo nome (B2), un tocco e scrivi lì; Invio va alla casella sotto")
            appendLine("- Le caselle non vanno mai a capo: un testo lungo allarga la tabella, che scorre di lato")
            appendLine("_Prova:_ metti una data a Perfect Days e le stelle che vuoi, poi ordina per Voto.")
            appendLine("## Il codice")
            appendLine(NoteBlocks.codeLine("ping 192.168.1.1\nssh admin@192.168.1.1"))
            appendLine("Lettere tutte larghe uguali e niente correttore. _Prova:_ **Copia** prende tutto il blocco, un tocco su una riga copia solo quella.")
            if (pdf.isNotEmpty()) {
                appendLine("## Un file dentro la nota")
                appendLine(NoteBlocks.fileLine("Prova di Canvas.pdf", pdf))
                appendLine("Un PDF o un altro file, da **+** › File: si apre qui in Canvas e il suo testo si trova con Cerca. _Prova:_ aprilo, poi cerca «girasole».")
            }
            appendLine("## L'Agenda di un giorno")
            appendLine(NoteBlocks.dayLine(today))
            appendLine("Per i diari e i resoconti: le cose di quel giorno, con l'ora. Un tocco apre l'evento, il titolo col › apre l'Agenda su quel giorno; tienila premuta per cambiare giorno. Da **+** › Agenda.")
            appendLine("## Pezzi dell'app dentro la nota")
            appendLine("Dal **+** della barra, nella parte Dall'app: blocchi che si aggiornano da soli. Un tocco apre la cosa, tieni premuto per cambiarla o toglierla.")
            appendLine(AppBlocks.countLine(today.plusDays(7)))
            appendLine("**Quanto manca**: i giorni che mancano, in arancio gli ultimi tre. _Prova:_ toccalo e scegli un altro giorno. Oppure tieni premuta una data scritta in una nota › Conta i giorni.")
            appendLine(AppBlocks.habitLine())
            appendLine("**Abitudine**: gli ultimi 30 giorni, la serie e «Fatta oggi». _Prova:_ scegline una qui sopra e tocca Fatta oggi. La stessa card c'è anche nella pagina dell'abitudine.")
            appendLine(nextPage(ids, GuidePage.NOTE_MORE))
            appendLine(back(ids))
            append("#guida")
        }
        val noteMore = buildString {
            appendLine(GuidePage.NOTE_MORE.title)
            appendLine("Quello che c'è in **⋯**, in alto a destra accanto alla freccia, e come una nota nasce, si ripete e finisce.")
            appendLine("## ⋯, in alto")
            appendLine("| Voce | Cosa fa |")
            appendLine("| Cerca nella nota | le parole trovate si colorano |")
            appendLine("| Ascolta | te la legge la voce delle News |")
            appendLine("| Archivia, Blocca | fuori dalla card, solo da leggere |")
            appendLine("| Info, Copertina | la prima fila di gettoni; le versioni vecchie sono in Info |")
            appendLine("| Duplica, Rifalla | la seconda fila: una copia, o una copia ogni giorno, settimana o mese |")
            appendLine("| Simbolo | l'icona della nota, fra 11 uguali in tutta l'app |")
            appendLine("| Fissa, Condividi, Elimina | i tasti grandi in fondo |")
            appendLine("!!✦ Prova: tocca ⋯ qui in alto.")
            appendLine("## Nota nuova da un modello")
            appendLine("Apri una nota nuova: finché è vuota, sotto il cursore c'è **Parti da un modello**: Viaggio, Ricetta, Riunione, Diario, Libro, Lavori. Un tocco riempie titolo e testo.")
            appendLine("Scrivi #modello in una tua nota e diventa uno dei tuoi modelli: compare per primo in quella fila (la copia arriva senza #modello e con le spunte vuote).")
            appendLine("## Rifalla da sola")
            appendLine("**⋯** › **Rifalla**: scegli il giorno (ogni lunedì, ogni giorno, ogni mese). La nota va nell'archivio e fa da modello; quel giorno in Appunti arriva una copia nuova con le spunte vuote, e quella di prima va in archivio. In **⋯** › **Info** c'è scritto «ogni lunedì».")
            appendLine("> Per la spesa, la valigia del weekend, le pulizie.")
            appendLine("## Blocca")
            appendLine("**⋯** › **Blocca** (o tieni premuta la nota in Appunti): la nota si legge e si spunta, i link e i codici si toccano, ma la tastiera non si apre. In basso al posto della barra c'è il lucchetto: un tocco la sblocca.")
            appendLine("!!✦ Prova: blocca questa pagina e tocca il testo.")
            appendLine("## Info")
            appendLine("**⋯** › **Info**: quando l'hai creata e cambiata, quante parole e minuti di lettura, cosa c'è dentro (foto, tabelle, sotto-note, spunte), se è fissata, quante versioni vecchie ha.")
            appendLine("## Il Cestino")
            appendLine("Una nota eliminata non sparisce: va nel **Cestino** e ci resta 30 giorni. Lo trovi in fondo alla pagina Appunti (la riga c'è solo se dentro c'è qualcosa): un tocco la apre da leggere com'era, **Rimetti** la riporta, tenendo premuto la elimini per sempre. Per svuotarlo tutto tieni premuta la riga in alto › **Svuota**.")
            appendLine("## Simboli da soli")
            appendLine("Mentre scrivi -> diventa →, <- diventa ←, 1/2 diventa ½, 3x2 diventa 3×2. Il tasto indietro subito dopo lo rimette com'era. Si spengono in Impostazioni › Note.")
            appendLine("Prova a scrivere qui: ")
            appendLine("## A che punto sei")
            appendLine("Una nota con delle spunte ha una linea sottile sotto il titolo che si riempie man mano. Questa pagina ha due spunte, tutte fatte: la linea è piena.")
            appendLine("## Note attaccate")
            appendLine("Una nota scritta dentro un evento, un turno, un treno o un'abitudine resta lì, nel blocco Note, e torna nella notifica. Le cose rimaste da fare dopo l'evento te le ricorda.")
            appendLine("[x] Una lista con tutte le spunte fatte non finisce in Appunti")
            appendLine("[x] Una con voci aperte sì, e da lì si spunta senza aprirla")
            appendLine(nextPage(ids, GuidePage.NOTE_LINKS))
            appendLine(back(ids))
            append("#guida")
        }
        val noteLinks = buildString {
            appendLine(GuidePage.NOTE_LINKS.title)
            appendLine("Le note si legano fra loro: etichette, sotto-note, link a un titolo, blocchi in comune.")
            appendLine("## Le Raccolte")
            appendLine("Le note con la stessa etichetta sono una raccolta. Nella pagina dell'etichetta, in alto a destra, quattro viste: **Lista**, **Bacheca**, **Galleria**, **Tabella**.")
            appendLine("- Bacheca: una colonna per stato (Da fare, In corso, Fatto). Tieni premuta una nota per spostarla o darle una data")
            appendLine("- Tieni premuta una nota › **Solo In corso**: restano le note di quello stato, in basso la pillola «Solo In corso ✕» e uscendo torna tutto, come in Agenda")
            appendLine("- Tieni premuto il titolo di una colonna: lo rinomini, mostri solo lui o lo togli")
            appendLine("- Tieni premute le quattro viste: l'ordine e uno stato in più")
            appendLine("- Tabella: tocchi Nome, Stato o Data e si mette in ordine")
            appendLine("- Una nota con la data compare in Agenda quel giorno")
            appendLine("- Dentro una nota della raccolta, sotto il titolo: l'etichetta, lo stato e la data, da toccare")
            appendLine("- Con **+** › Raccolta la metti dentro un'altra nota, sempre aggiornata")
            appendLine("!!✦ Prova: qui sotto c'è la raccolta delle pagine di questa guida. Tocca il suo titolo e scegli la Bacheca in alto.")
            appendLine(Collections.blockLine("guida"))
            // Sotto-voci, sotto-note e collegamenti (idee da Notion, 2026-12-08): ognuna con la sua prova.
            appendLine("## Sotto-voci che si chiudono")
            appendLine("Una voce con delle sotto-voci si chiude e si apre con il triangolino al posto del puntino: ▾ aperta, ▸ chiusa (spunte e numeri lo hanno a sinistra). Restano chiuse anche quando riapri la nota. Queste tre sono chiuse, aprile:")
            FOLDED_TRY.forEachIndexed { i, v ->
                appendLine("- $v")
                FOLDED_INSIDE[i].forEach { appendLine("  - $it") }
            }
            appendLine("## Un pezzo diventa una sotto-nota")
            appendLine("Scegli delle righe: nel menu del testo c'è **Sotto-nota** e quel pezzo diventa una pagina dentro questa nota. La prima riga è il titolo, al suo posto resta la riga che la apre. Prova con le tre righe qui sotto:")
            appendLine("Fammi diventare una sotto-nota")
            appendLine("- Questa riga viene con me")
            appendLine("- E anche questa")
            appendLine("## Un link a un titolo")
            appendLine("Con @ trovi anche i titoli delle altre note (Nota › Titolo): il link apre la nota proprio lì. Prova: [Agenda › Tieni premuto una riga](${NoteFormat.headingUrl(ids.getValue(GuidePage.AGENDA), "Tieni premuto una riga")})")
            appendLine("## La nota a margine")
            appendLine("Il segno ✎ in fondo a una riga è una nota solo per te: un tocco la apre e la cambi. Non va nel PDF, quando condividi né nella voce che legge.")
            appendLine(NoteMargins.set("Questa riga ne ha una: tocca il segno in fondo", 0, "Visto? Nel PDF questa non c'è"))
            appendLine("## Un blocco in più note")
            appendLine("Il blocco qui sotto è uguale nella pagina [Appunti e abitudini](nota:${ids.getValue(GuidePage.TODO)}): cambialo qui e cambia anche là (le spunte restano di ogni nota). Per farne uno scegli delle righe › nel menu del testo **In più note**, poi in un'altra nota scrivi @ e scegli il blocco.")
            appendLine(syncBlock())
            appendLine(back(ids))
            append("#guida")
        }
        val media = """
            ${GuidePage.MEDIA.title}
            ## Il player
            Uno solo per tutto: Spotify, YouTube, radio, podcast e le letture (notizie, note, il punto del giorno) passano dalla **stessa coda**. Suona una cosa alla volta.
            - La card Media, in Home, riparte da dove eri e dice cosa viene dopo
            - La card Riprendi, in Home, mostra l'ultima cosa che hai sentito o visto, qualunque fosse; mentre suona resta uguale e la scritta diventa «In corso» o «In pausa»
            - Ogni lettura ha la sua copertina: la nota col suo titolo, la notizia con la sua foto
            - La coda è un foglio di vetro in basso, nel player della musica e sotto i video in verticale: tiralo su per vederla tutta, trascina i brani per riordinarli
            - Video a tutto schermo: tocca il video e a destra, coi tasti, spunta la linguetta della coda; trascinala verso sinistra (o toccala) per tirare fuori la coda. Un tocco sul video la rimette via; la linguetta se ne va coi tasti. Prova: gira il telefono con un video, toccalo e tira la linguetta
            - Tieni premuto un brano o un video: Subito dopo, In fondo, Radio del brano, Aggiungi a una playlist, Vai all'artista o al canale; in basso i tasti Riproduci, **Mi piace**, Salva, Condividi
            - **Salva** (segnalibro): la cosa finisce in Appunti. **Mi piace** (cuore): resta nella sua sezione, i brani in «Brani che ti piacciono», le radio fra le preferite
            - In fondo a ogni coda c'è **Svuota la coda**: toglie tutto quello che viene dopo, quello che suona resta (con Annulla). Prova: apri la coda e scorri fino in fondo
            - Casuale e Ripeti stanno nel player. Ripeti fa un giro: tutta la coda, un brano, poi **∞ Continua da solo**
            - **∞ Continua da solo** (anche in alto a destra nella coda): finita la coda arrivano altri tuoi brani di Spotify o i video proposti di YouTube, in fondo sotto «Poi, da solo»; quello che aggiungi tu va sempre sopra. Prova: apri la coda e tocca ∞
            - Nelle impostazioni di un video, **Alla fine**: Ripeti (lo stesso video), Coda (solo quello che c'è in coda), Automatico (poi la riempie da solo, è il ∞)
            - Nel player e sotto un video restano fuori solo **Mi piace** (cuore), **Salva** e **Testo**; tutto il resto (Condividi, Playlist, Radio del brano, Iscriviti) sta in **⋯**
            - Tocca un brano o un video di una lista (album, playlist, artista, canale): parte quello e il resto della lista va in coda, in ordine. Quelli che hai messo tu con Subito dopo o In fondo restano e suonano subito dopo; nella coda hanno una manina blu sull'angolo della copertina
            ## Artisti e canali
            La pagina di un artista di Spotify e quella di un canale YouTube sono fatte uguali: in cima una foto larga (il banner del canale, per l'artista una foto da TheAudioDB) con la fotina tonda accanto al nome, poi i Popolari e una fila per ogni cosa: sull'artista Album, Singoli e EP, Raccolte, Mix, Appare in, Artisti simili; sul canale Ultimi video, Playlist, Live, Shorts, Canali consigliati. Niente tasto Riproduci: basta toccare quello che vuoi sentire.
            - **⋯ in alto a destra**, sulla riga di indietro, senza bolla (anche in radio, podcast, playlist): lì dentro ci sono tutte le opzioni, Iscriviti e Segui compresi
            - **Popolari** come su Spotify: numero, copertina, titolo; i primi 5, poi **Mostra altro**. Prova: tieni premuto un brano per le opzioni
            - Sotto il nome, dentro la foto, gli ascoltatori dell'artista o gli iscritti del canale; accanto al nome un segno se il canale è verificato. ← e ⋯ restano in alto mentre scorri
            - Sull'artista, in fondo, la fila **Mix**: la sua radio e lui insieme a un artista simile. Prova: toccane uno, parte e resta in Musica
            - Sul canale la descrizione sta in ⋯ › **Descrizione**
            - **Album, playlist e mix** sono la stessa pagina: copertina al centro, sotto il nome l'artista con la sua fotina (toccala per aprirlo) e «Album · anno»
            - Sul canale: Popolari, e in fondo Canali consigliati (toccane uno per aprirlo)
            ## La Home di Spotify e di YouTube
            Il titolo delle card Musica o Video, in Home, apre la loro **Home**. In cima tre banner uno accanto all'altro (la Cronologia si apre solo da qui):
            | Banner | Cosa c'è |
            | Mi piace | i brani o i video col cuore |
            | Salvati | quello che hai salvato col segnalibro |
            | Cronologia | quello che hai ascoltato o guardato di recente |
            ## Il mini player
            - Si sposta nei quattro angoli, spinto di lato diventa una linguetta sul bordo
            - Trascinato sul + si chiude: non ha un tasto per chiudere
            ## La musica
            - Il testo della canzone con il tasto Testo; a volume zero compare da solo
            - I mix Per te, Discover Weekly, Daily Mix e la radio di un brano, senza chiavi da mettere
            - Le tue playlist: crea, rinomina, riordina e togli brani
            - Le radio, con la sveglia che suona la tua stazione preferita
            - I podcast che segui, con gli episodi salvati da ascoltare anche senza rete
            ## I video di YouTube
            | Cosa | Come |
            | titoli | sempre nella lingua originale |
            | qualità e velocità | Impostazioni del video, nel player |
            | schermo intero | scorri in su sul video |
            | volume | a schermo intero, su e giù col dito |
            | avanti e indietro | doppio tocco a destra o a sinistra, o la barra del tempo |
            | forma | pagina e mini player prendono la forma del video (anche 21:9), senza barre nere |
            | pezzi da saltare | SponsorBlock li salta da solo, con «Non saltare» |
            | il momento migliore | Vai al momento clou |
            | Mi piace | il cuore sotto il video e sotto ogni commento |
            | descrizione | sempre aperta, sotto il titolo |
            | commenti | sotto il video |
            | video correlati | una fila sotto, che scorre di lato |
            Le tue liste restano uguali fra Canvas e YouTube, nei due sensi. Le anteprime aspettano con il conto alla rovescia.
            !!✦ Se esci dall'app mentre un video suona, resta in un riquadro sopra le altre app.
            ## Annota un minuto
            Mentre guardi o ascolti, nel fumetto del player c'è **Annota al minuto**: nasce una nota con il minuto, e toccandolo riparte da lì.
            ## Da altre app
            Un link di YouTube, un video o un audio condiviso con «Guarda in Canvas» si apre nel player di Canvas.
            ${back(ids)}
            #guida
        """.trimIndent()
        val news = """
            ${GuidePage.NEWS.title}
            Le News rispondono a una domanda: **cos'è successo da quando ho guardato l'ultima volta?**
            - In cima le storie nuove, poi la riga ULTIMA VISITA e sotto quelle già viste
            - Una storia raccoglie la stessa notizia da più giornali gratuiti: «ANSA, AGI e altre 2»
            - Le notizie aperte diventano più chiare
            ## Il lettore
            Tocca una notizia: si legge dentro Canvas, senza pubblicità, con i minuti di lettura e «Le altre fonti su questa storia».
            1. **Ascolta**: te la legge una voce italiana, scaricata sul telefono
            2. Tieni premuto il testo › **Salva negli Appunti**: la frase va in una nota «Dalle news»
            3. **⋯** in alto a destra: Aggiungi a una nota, Salva come PDF, Condividi
            ## Tieni premuto
            - una notizia: Ascolta, Segna come letta, Nascondi la fonte
            - la card News in Home: Ascolta, Segna come lette
            > In Impostazioni › News scegli la voce di lettura e le fonti da nascondere.
            ${back(ids)}
            #guida
        """.trimIndent()
        val search = """
            ${GuidePage.SEARCH.title}
            Tira giù qualsiasi pagina e scrivi: Cerca guarda **ovunque**.
            1. Le parole vanno in qualsiasi ordine, anche con un errore di battitura
            2. In cima il risultato migliore, poi i gruppi: prima le tue cose, poi il resto
            3. Capisce anche il tempo: domani, venerdì, marzo
            4. Una riga sola di filtri per restringere: Agenda, Appunti, News, Musica (anche radio e podcast), Video
            | Scrivi | Trovi |
            | luca cena | la cena da Luca, anche se hai scritto il contrario |
            | venerdì | tutto quello che hai venerdì |
            | spesa latte | la nota Spesa, sulla riga del latte |
            | patente | il documento e la sua scadenza |
            | notifiche | la riga giusta delle impostazioni |
            ## Dove cerca
            - Sul telefono: note (anche il testo nelle foto), Agenda, turni, posta, documenti, biglietti, etichette e persone, impostazioni
            - In rete: Spotify, YouTube, radio e podcast; senza rete cerca solo sul telefono
            !!✓ Tornando indietro Cerca ricorda i risultati, e a campo vuoto mostra le ricerche recenti e le cose aperte da poco: con un filtro scelto, solo quelle di quel filtro.
            ${back(ids)}
            #guida
        """.trimIndent()
        val mail = """
            ${GuidePage.MAIL.title}
            ## La posta
            Canvas legge Gmail **solo in lettura**, direttamente, senza server in mezzo (serve la password per app di Google, in Impostazioni › Account).
            - La card **Dalla posta** mostra solo le mail importanti non lette; si leggono dentro Canvas
            - Dalle mail nuove escono da sole le cose da tenere: scadenze, prenotazioni, viaggi, turni
            ## I biglietti
            Il QR di un biglietto arrivato per mail si salva sul telefono: nella pagina dell'evento c'è **Biglietto**, e la seconda volta si apre subito, anche senza rete.
            ## I documenti
            Fotografa un documento dal +: Canvas lo riconosce da solo.
            ‖ **Riconosce**: carta d'identità, patente, tessera sanitaria, passaporto, libretto, assicurazione, permesso di soggiorno ‖ **Nella card**: fronte e retro, il numero, la scadenza ‖
            Tocca il titolo **Documenti ›** della card: si apre il portafoglio, le tessere impilate con prima quella che scade prima e gli scaduti in fondo. Il + di quella pagina fotografa un documento nuovo.
            Tieni premuto un documento: Mostra (a tutto schermo, fronte e retro), Copia il numero, **Avvisami prima** (in Agenda un mese prima della scadenza), PDF, Ruota.
            !!✦ Il + risponde anche a «quando scade la patente?».
            ${back(ids)}
            #guida
        """.trimIndent()
        val accounts = """
            ${GuidePage.ACCOUNTS.title}
            ## La SIM
            La card SIM legge WindTre da sola: giga, minuti, credito, roaming UE e il giorno del rinnovo.
            - Dopo qualche giorno impara quanto usi e ti dice se **ti bastano** fino al rinnovo
            ## I turni
            I turni di Creators Pro entrano in Agenda come «Turno su» e i nomi di chi lavora con te; il loro segno è la **valigetta** (nel mese, in Adesso, in Cerca, nella notifica).
            1. Nella pagina del turno: orari, colleghi, quanto hai venduto e guadagnato, il minimo garantito
            2. Prima di iniziare arriva la notifica dal vivo, con i tasti per una sveglia di 5, 10 o 15 minuti
            3. Durante il turno il guadagno cresce nella notifica
            4. Chiedi al +: «quante ore ho lavorato questo mese?»
            ## Gli account
            Impostazioni › Account ha una riga per ogni collegamento: WindTre, Creators Pro, Gmail, Spotify, YouTube.
            | Stato | Cosa fai |
            | Collegato | niente, si aggiorna da solo |
            | {a:Da sistemare} | Rientra o Ricollega, con un tocco |
            | Da collegare | Collega |
            !!✦ Se l'accesso scade, Canvas prova a rientrare da solo con i dati salvati nel telefono (cifrati). Solo se non ci riesce compare la riga arancione in Home.
            ${back(ids)}
            #guida
        """.trimIndent()
        val weather = """
            ${GuidePage.WEATHER.title}
            ## Il meteo
            Tocca Adesso in Home: si apre la pagina del meteo con le prossime ore, i prossimi giorni, vento, umidità, indice UV, qualità dell'aria, alba e tramonto.
            - In fondo le tessere, due per riga: la freccetta del vento punta dove va l'aria, la barretta dell'aria va da buona (verde) a pessima (viola), l'arco mostra dove sta il sole e quanta luce resta
            - La fonte dei dati (Open-Meteo) sta in Impostazioni › Informazioni › Licenze
            - Tieni premuto: Aggiorna adesso
            - In cima la riga dice quando è stato aggiornato, con Aggiorna accanto (anche nella pagina della SIM); tirare giù apre Cerca come ovunque
            - La località (la tua posizione o una città) si sceglie in Impostazioni › Home
            ## Le notifiche
            | Notifica | Quando |
            | del mattino | all'ora che scegli: meteo, la giornata e le cose da fare |
            | sta per piovere | dalle 7 alle 23, quando la pioggia è vicina |
            | da fare con la data | all'ora dell'avviso, con Fatto e Rimanda |
            | abitudine | all'ora del suo promemoria |
            | viaggio dal vivo | prima e durante un treno o un volo, con ritardo e fermate |
            | turno dal vivo | prima e durante il turno |
            | appunti | dopo un evento, se è rimasto qualcosa da fare |
            | posto | quando arrivi dove una nota ti aspetta |
            | aggiornamento | quando c'è una versione nuova di Canvas |
            > Ognuna si accende e si spegne in Impostazioni › Notifiche, dove c'è anche la sveglia con la radio.
            ${back(ids)}
            #guida
        """.trimIndent()
        val shortcuts = """
            ${GuidePage.SHORTCUTS.title}
            ## Le scorciatoie
            - Tieni premuta l'icona di Canvas: **Da fare** e **Nota**
            - Nella tendina in alto, le impostazioni rapide: «Da fare al volo» e «Nota Canvas»
            - Da qualsiasi app, Condividi › **Salva in Canvas**: un testo, un link o una foto finiscono dove servono
            Dopo il salvataggio compare il fumetto di vetro di Canvas, con Annulla. Prova: condividi un link da un'altra app.
            ${back(ids)}
            #guida
        """.trimIndent()
        val settings = """
            ${GuidePage.SETTINGS.title}
            La rotella in alto nella Home. Qui ci sono solo le cose che si sistemano una volta.
            ## Aspetto
            - Tre temi: **Canvas**, **Material You** (i colori dello sfondo del telefono) e **Puro**; chiaro o scuro segue il telefono
            - Se Material You resta coi colori vecchi: tocca di nuovo **Material You** (o tienilo premuto › Ricarica i colori)
            - L'alone dietro le pagine: Spento, Fisso o Vivo (con il risparmio energetico torna Fisso)
            ## Le sezioni
            | Pagina | Cosa ci trovi |
            | Home | quali card e in che ordine, la località del meteo |
            | Agenda | Compila da solo: notifiche, SMS e posta |
            | News | la voce di lettura e le fonti |
            | Media | Musica simile, Riconosci canzoni, qualità e filtri dei video (Shorts, dirette, per membri), SponsorBlock, Scarica i salvati |
            ## L'app
            | Pagina | Cosa ci trovi |
            | Notifiche | mattino, pioggia, viaggio e turno dal vivo, sveglia con la radio, aggiornamenti |
            | Account | WindTre, Creators Pro, Gmail, Spotify, YouTube |
            | Rete e backup | scarica solo col Wi-Fi, blocco pubblicità, esporta e ripristina il backup |
            | Informazioni | le novità di ogni versione, gli aggiornamenti, le licenze, il registro per il debug |
            !!✱ Qualcosa non va (il telefono scalda, un video si blocca)? In Informazioni accendi il **Registro per il debug** (è spento finché non serve, così non consuma niente), usa l'app come sempre per qualche minuto, poi tocca la riga, **Salva nei Download** e manda il file in chat. Spegnendolo il registro si cancella.
            !!✓ Canvas si aggiorna da sola: quando esce una versione nuova si chiude, si riapre aggiornata e ti dice cosa c'è di nuovo.
            ${back(ids)}
            #guida
        """.trimIndent()
        return mapOf(
            GuidePage.HUB to hub, GuidePage.PLUS to plus, GuidePage.HOME to home, GuidePage.AGENDA to agenda,
            GuidePage.TODO to todo, GuidePage.NOTES to notes, GuidePage.NOTE_BLOCKS to noteBlocks,
            GuidePage.NOTE_MORE to noteMore, GuidePage.NOTE_LINKS to noteLinks, GuidePage.MEDIA to media, GuidePage.NEWS to news,
            GuidePage.SEARCH to search, GuidePage.MAIL to mail, GuidePage.ACCOUNTS to accounts, GuidePage.WEATHER to weather,
            GuidePage.SHORTCUTS to shortcuts, GuidePage.SETTINGS to settings,
        )
    }

    /** La guida come note nuove: l'indice fissato in cima con disegno e copertina, poi le pagine in ordine. */
    fun guide(ids: Map<GuidePage, Long>, now: Long, map: String, cover: String, chime: String, pdf: String = ""): List<Note> {
        val minute = 60_000L
        val texts = guideTexts(ids, map, chime, pdf)
        return GuidePage.entries.mapIndexed { i, p ->
            val hub = p == GuidePage.HUB
            Note(
                ids.getValue(p), texts.getValue(p), now - i * minute, pinned = hub, createdAt = now - i * minute, emoji = p.symbol,
                photos = if (hub) listOfNotNull(map.ifEmpty { null }) else emptyList(),
                cover = if (hub) cover.ifEmpty { null } else null,
            )
        }
    }

    /**
     * Le pagine della guida già sul telefono (2026-12-02): una nota con #guida il cui titolo è quello di adesso o
     * quello della prima guida. Così si riscrivono al loro posto (stesso id, stessi link) invece di doppiarle.
     */
    fun guideOnPhone(notes: List<Note>): Map<GuidePage, Long> = GuidePage.entries.mapNotNull { p ->
        notes.firstOrNull { n -> "#guida" in n.text && (n.plainTitle == p.title || (p.old != null && n.plainTitle == p.old)) }
            ?.let { p to it.id }
    }.toMap()

    /** Le due cose da fare senza data (quelle da spuntare in "Da fare"). */
    fun todos(firstId: Long, now: Long): List<TaskItem> = listOf(
        TaskItem(firstId, "Chiamare il meccanico per il tagliando", createdAt = now),
        TaskItem(firstId + 1, "Restituire il libro a Luca", createdAt = now - 60_000L),
    )

    /** Una volta sola: alla prima apertura dopo l'aggiornamento. */
    fun seedOnce(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        seedGuideOnce(context)
        // Niente emoji nell'app (Antonio, 2026-12-02): ogni emoji delle note diventa il simbolo che dice la stessa cosa.
        if (!prefs.getBoolean(NO_EMOJI_KEY, false)) {
            prefs.edit().putBoolean(NO_EMOJI_KEY, true).apply()
            runCatching {
                NotesStore.init(context)
                symbolSwaps(NotesStore.data.value.notes).forEach { (id, symbol) -> NotesStore.setNoteEmoji(id, symbol) }
            }
        }
        if (prefs.getBoolean(KEY, false)) return
        prefs.edit().putBoolean(KEY, true).apply()
        runCatching {
            NotesStore.init(context)
            val base = System.nanoTime()
            val ids = Ids(base, base + 1, base + 2, base + 3)
            val dir = File(context.filesDir, "note-photos").apply { mkdirs() }
            val photo = runCatching { save(whiteboard(), File(dir, "esempio-lavagna.jpg")) }.getOrDefault("")
            val cover = runCatching { save(sunset(), File(dir, "esempio-napoli.jpg")) }.getOrDefault("")
            val now = System.currentTimeMillis()
            NotesStore.addExamples(notes(ids, now, photo, cover), todos(base + 10, now))
        }
    }

    /**
     * La guida, una volta per versione. La 2 (2026-12-02) riscrive al loro posto le pagine che ha già, mette a ognuna il
     * suo simbolo e aggiunge quelle che mancano: anche a chi l'aveva cancellata, perché la guida nuova l'ha chiesta lui.
     */
    private fun seedGuideOnce(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(GUIDE_V2_KEY, false)) {
            if (prefs.getBoolean(GUIDE_V3_KEY, false)) return
            prefs.edit().putBoolean(GUIDE_V3_KEY, true).apply()
            runCatching {
                NotesStore.init(context)
                guideOnPhone(NotesStore.data.value.notes).forEach { (p, id) -> NotesStore.setNoteEmoji(id, p.symbol) }
            }
            return
        }
        prefs.edit().putBoolean(GUIDE_KEY, true).putBoolean(GUIDE_FIX_KEY, true).putBoolean(GUIDE_V2_KEY, true).putBoolean(GUIDE_V3_KEY, true).apply()
        runCatching {
            NotesStore.init(context)
            val dir = File(context.filesDir, "note-photos").apply { mkdirs() }
            val map = runCatching { save(homeMap(), File(dir, "guida-home.jpg")) }.getOrDefault("")
            val chime = runCatching {
                File(context.filesDir, "note-audio/guida-campanello.wav").apply { parentFile?.mkdirs(); writeBytes(chimeWav()) }.absolutePath
            }.getOrDefault("")
            val found = guideOnPhone(NotesStore.data.value.notes)
            val base = System.nanoTime() + 100
            val ids = GuidePage.entries.associateWith { p -> found[p] ?: (base + p.ordinal) }
            val pdf = runCatching { samplePdf(File(context.filesDir, "note-files/guida-prova.pdf")) }.getOrDefault("")
            val texts = guideTexts(ids, map, chime, pdf)
            val archived = NotesStore.data.value.notes.filter { it.archivedAt != null }.map { it.id }.toSet()
            found.forEach { (p, id) ->
                NotesStore.editNoteText(id) { texts.getValue(p) }
                // Le pagine finite nell'archivio tornano fra le note della guida (non in Appunti: [isGuidePage]).
                if (id in archived) NotesStore.toggleNoteArchive(id)
                NotesStore.setNoteEmoji(id, p.symbol)
            }
            val cover = if (GuidePage.HUB in found) "" else runCatching { save(guideCover(), File(dir, "guida-copertina.jpg")) }.getOrDefault("")
            val fresh = guide(ids, System.currentTimeMillis(), map, cover, chime, pdf).filter { it.id !in found.values }
            if (fresh.isNotEmpty()) NotesStore.addExamples(fresh, emptyList())
            // Le tre voci da aprire (2026-12-08) arrivano chiuse.
            NoteFolds.set(context, ids.getValue(GuidePage.NOTE_LINKS), FOLDED_TRY.toSet())
        }
    }

    /**
     * Il vocale della guida: tre note che salgono (do, mi, sol) e l'accordo, poco più di tre secondi. Un WAV fatto a mano
     * (MediaPlayer lo suona come i vocali veri); puro, così il test ne controlla la durata.
     */
    /** Il PDF di prova della guida (idea 9): una pagina con due righe, la seconda da cercare con Cerca. */
    private fun samplePdf(out: File): String {
        out.parentFile?.mkdirs()
        val doc = android.graphics.pdf.PdfDocument()
        try {
            val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create())
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 28f; isFakeBoldText = true }
            page.canvas.drawText("Prova di Canvas", 60f, 110f, paint)
            paint.apply { textSize = 18f; isFakeBoldText = false }
            listOf(
                "Questo PDF sta dentro una nota e si apre in Canvas.",
                "Il suo testo si legge come quello delle foto:",
                "cerca la parola girasole e Cerca trova la nota.",
            ).forEachIndexed { i, t -> page.canvas.drawText(t, 60f, 170f + i * 32f, paint) }
            doc.finishPage(page)
            out.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return out.absolutePath
    }

    fun chimeWav(rate: Int = 22_050): ByteArray {
        val notes = listOf(523.25, 659.25, 783.99)
        val step = (rate * 0.45).toInt()
        val total = (rate * 3.2).toInt()
        val pcm = ShortArray(total)
        for (i in 0 until total) {
            var v = 0.0
            notes.forEachIndexed { n, f ->
                val start = n * step
                if (i >= start) {
                    val t = (i - start).toDouble() / rate
                    v += kotlin.math.sin(2 * Math.PI * f * t) * kotlin.math.exp(-t * 2.2) * 0.28
                }
            }
            pcm[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        val data = total * 2
        val buf = java.nio.ByteBuffer.allocate(44 + data).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray()).putInt(36 + data).put("WAVE".toByteArray())
        buf.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
        buf.put("data".toByteArray()).putInt(data)
        pcm.forEach { buf.putShort(it) }
        return buf.array()
    }

    /** La Home disegnata in piccolo: le card, la rotella in alto e il + in basso a destra, con le frecce che spiegano. */
    private fun homeMap(): Bitmap {
        val w = 1200
        val h = 1000
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(28, 22, 24))
        val phone = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(48, 38, 40) }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 96, 100); style = Paint.Style.STROKE; strokeWidth = 5f }
        val left = 340f
        val right = 860f
        c.drawRoundRect(left, 60f, right, 940f, 56f, 56f, phone)
        c.drawRoundRect(left, 60f, right, 940f, 56f, 56f, rim)
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 58, 62) }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(240, 228, 230); textSize = 34f; isFakeBoldText = true }
        val soft = Paint(ink).apply { color = Color.rgb(190, 170, 174); textSize = 26f; isFakeBoldText = false }
        c.drawText("Buonasera", left + 40f, 150f, ink)
        // La rotella delle impostazioni.
        val gear = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(190, 170, 174); style = Paint.Style.STROKE; strokeWidth = 7f }
        c.drawCircle(right - 70f, 138f, 20f, gear)
        listOf("ADESSO" to 180f, "AGENDA ›" to 220f, "DA FARE ›" to 200f).foldIndexed(190f) { i, top, (name, tall) ->
            c.drawRoundRect(left + 30f, top, right - 30f, top + tall, 32f, 32f, card)
            c.drawText(name, left + 60f, top + 50f, soft)
            if (i == 1) c.drawCircle(left + 70f, top + 110f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(110, 160, 255) })
            top + tall + 24f
        }
        // Il +, rotondo, in basso a destra.
        val blue = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(110, 160, 255) }
        c.drawCircle(right - 80f, 860f, 46f, blue)
        val plusInk = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 24, 40); strokeWidth = 9f; strokeCap = Paint.Cap.ROUND }
        c.drawLine(right - 100f, 860f, right - 60f, 860f, plusInk)
        c.drawLine(right - 80f, 840f, right - 80f, 880f, plusInk)
        // Le frecce con le spiegazioni, ai lati del telefono.
        val arrow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 170, 90); style = Paint.Style.STROKE; strokeWidth = 6f; strokeCap = Paint.Cap.ROUND }
        val note = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 196, 140); textSize = 36f; isFakeBoldText = true }
        c.drawLine(200f, 90f, 200f, 260f, arrow)
        c.drawLine(200f, 260f, 180f, 230f, arrow)
        c.drawLine(200f, 260f, 220f, 230f, arrow)
        c.drawText("Tira giù", 40f, 320f, note)
        c.drawText("= Cerca", 40f, 364f, note)
        c.drawLine(right - 40f, 138f, 960f, 138f, arrow)
        c.drawText("Impostazioni", 900f, 200f, note)
        c.drawLine(right - 20f, 860f, 960f, 860f, arrow)
        c.drawText("Scrivi", 900f, 800f, note)
        c.drawText("o parla", 900f, 930f, note)
        c.drawText("Tieni premuta", 30f, 560f, note)
        c.drawText("una card", 30f, 604f, note)
        c.drawLine(280f, 580f, left + 60f, 580f, arrow)
        return bmp
    }

    /** La copertina della guida: una bussola su un cielo rosso scuro, i colori del tema che usa. */
    private fun guideCover(): Bitmap {
        val w = 1200
        val h = 600
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.rgb(120, 40, 50), Color.rgb(40, 24, 60), Shader.TileMode.CLAMP)
        })
        val cx = w * 0.5f
        val cy = h * 0.5f
        c.drawCircle(cx, cy, 190f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 255, 255) })
        c.drawCircle(cx, cy, 190f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(160, 255, 255, 255); style = Paint.Style.STROKE; strokeWidth = 6f })
        val north = Path().apply { moveTo(cx, cy - 160f); lineTo(cx + 34f, cy); lineTo(cx - 34f, cy); close() }
        val south = Path().apply { moveTo(cx, cy + 160f); lineTo(cx + 34f, cy); lineTo(cx - 34f, cy); close() }
        c.drawPath(north, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 120, 110) })
        c.drawPath(south, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(235, 225, 230) })
        c.drawCircle(cx, cy, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(40, 24, 40) })
        return bmp
    }

    private fun save(bmp: Bitmap, file: File): String {
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bmp.recycle()
        return file.absolutePath
    }

    /** Una lavagna bianca con tre punti scritti a pennarello. */
    private fun whiteboard(): Bitmap {
        val w = 1200
        val h = 900
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(96, 96, 100))
        val board = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(246, 247, 244) }
        c.drawRect(40f, 40f, w - 40f, h - 40f, board)
        val blue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 76, 168); textSize = 64f; isFakeBoldText = true
        }
        val red = Paint(blue).apply { color = Color.rgb(196, 40, 40) }
        val ink = Paint(blue).apply { color = Color.rgb(40, 40, 44); textSize = 52f; isFakeBoldText = false }
        c.drawText("RIUNIONE LUNEDÌ", 110f, 170f, blue)
        val line = Paint(blue).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
        c.drawLine(110f, 195f, 640f, 205f, line)
        listOf("Turno venerdì 14–22", "Inventario fine mese", "Ferie Natale entro 1/12").forEachIndexed { i, t ->
            val y = 330f + i * 130f
            c.drawCircle(130f, y - 18f, 10f, ink)
            c.drawText(t, 170f, y, ink)
        }
        // Un cerchio rosso intorno all'ultima riga, come fatto a mano.
        val circle = Paint(red).apply { style = Paint.Style.STROKE; strokeWidth = 7f }
        c.drawOval(90f, 520f, 820f, 640f, circle)
        c.drawText("!", 860f, 610f, red)
        val arrow = Path().apply { moveTo(900f, 300f); lineTo(1060f, 420f); moveTo(1060f, 420f); lineTo(1010f, 420f); moveTo(1060f, 420f); lineTo(1050f, 372f) }
        c.drawPath(arrow, line)
        return bmp
    }

    /** La copertina del viaggio: un tramonto sul golfo con il Vesuvio. */
    private fun sunset(): Bitmap {
        val w = 1200
        val h = 600
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val sky = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h * 0.65f, Color.rgb(255, 150, 90), Color.rgb(255, 214, 150), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h * 0.65f, sky)
        c.drawCircle(w * 0.7f, h * 0.55f, 70f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 240, 200) })
        val mountain = Path().apply {
            moveTo(0f, h * 0.65f); lineTo(w * 0.18f, h * 0.38f); lineTo(w * 0.26f, h * 0.36f); lineTo(w * 0.32f, h * 0.42f)
            lineTo(w * 0.55f, h * 0.65f); close()
        }
        c.drawPath(mountain, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 80, 110) })
        val sea = Paint().apply {
            shader = LinearGradient(0f, h * 0.65f, 0f, h.toFloat(), Color.rgb(70, 110, 170), Color.rgb(30, 60, 110), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, h * 0.65f, w.toFloat(), h.toFloat(), sea)
        return bmp
    }
}
