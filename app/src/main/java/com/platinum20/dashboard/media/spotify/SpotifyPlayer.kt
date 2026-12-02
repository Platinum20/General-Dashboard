package com.platinum20.dashboard.media.spotify

import android.annotation.SuppressLint
import android.content.Context
import android.content.MutableContextWrapper
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.ExternalBackend
import com.platinum20.dashboard.media.ExternalState
import com.platinum20.dashboard.media.MediaService
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.media.createMediaWebView
import com.platinum20.dashboard.net.Online
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Spotify nel player unico. L'audio è protetto (Widevine) ed esce solo dal riproduttore ufficiale di
 * Spotify (Web Playback SDK, serve Premium): gira in una pagina nascosta fatta da noi, mai il sito,
 * e non viene estratto. Tutto il resto è del player unico ([CanvasPlayer]): coda, comandi, notifica.
 * Qui Spotify fa solo da uscita audio per una voce alla volta.
 *
 * Il riproduttore si accende all'avvio dell'app (se Spotify è collegato) e resta pronto, così il
 * play non deve aspettare che si colleghi. Lo stato arriva dalla pagina a ogni cambio e una volta al
 * secondo mentre suona, ogni 15 in pausa (gli eventi dell'SDK a volte non arrivano).
 * Con l'app chiusa e niente che suona, dopo [SLEEP_MS] la pagina si spegne ([setBackground]): prima
 * restava accesa tutta la notte e consumava batteria; il play la riaccende da solo.
 */
object SpotifyPlayer : ExternalBackend {
    private const val BASE_URL = "https://canvas.platinum20.app/spotify/"
    private val scope = MainScope()
    private var webView: WebView? = null
    private var appContext: Context? = null
    private var ready = CompletableDeferred<String>()
    private var playJob: Job? = null
    private var resumeCheck: Job? = null
    private var sleepJob: Job? = null
    private var inBackground = false
    /** Ogni pagina accesa ha il suo numero: quello che dice una pagina già spenta non conta più. */
    private var page = 0
    /** L'ultimo errore detto dalla pagina (accesso, Premium, WebView): il play non lo cancella. */
    private var pageError: String? = null
    /** I rinnovi silenziosi recenti dopo un "accesso non valido" della pagina ([SpotifyRelink]). */
    private var authRetries = emptyList<Long>()
    /** Senza rete si aspetta che torni per riaccendere la pagina (uno solo alla volta). */
    private var onlineWait: Job? = null

    /** La voce che il player unico ci ha chiesto di suonare (uri di Spotify). */
    private var target: String? = null
    /** L'ultima voce suonata, anche dopo che è finita: il play la fa ripartire. */
    private var played: String? = null
    /** Caricata ferma: appena Spotify parte la si mette in pausa (Spotify non sa caricare senza suonare). */
    private var pauseOnStart = false
    private var last: Reading? = null
    /** Quando è partita la richiesta: se Spotify non risponde per troppo, il play la rimanda. */
    private var askedAt = 0L
    /** Dopo un salto nel brano le letture vecchie (arrivate prima del salto) si ignorano. */
    private var seekTarget = 0L
    private var seekUntil = 0L
    /** L'uri con cui Spotify chiama il nostro brano, se diverso (letto dal server). */
    private var alias: String? = null

    /**
     * Una lettura della pagina. [linked] è l'uri chiesto quando Spotify suona un'altra copia dello
     * stesso brano (relinking: stesso brano su un altro album o in un altro paese).
     */
    internal data class Reading(val uri: String, val paused: Boolean, val positionMs: Long, val durationMs: Long, val at: Long, val linked: String = "", val server: Boolean = false) {
        fun isFor(target: String) = uri == target || linked == target

        /** Vale per il nostro brano anche col suo [alias] letto dal server. */
        fun isFor(target: String, alias: String?) = isFor(target) || (alias != null && uri == alias)
    }

    private val _state = MutableStateFlow<ExternalState?>(null)
    override val state: StateFlow<ExternalState?> = _state.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    /** Ultimo problema del riproduttore (Premium mancante, collegamento da rifare...). */
    val error: StateFlow<String?> = _error.asStateFlow()

    fun consumeError() {
        _error.value = null
    }

    // ---------------------------------------------------------------- dalle schermate

    /** Un brano o un episodio entra nella coda e suona; un album o una playlist da [startAt]. */
    fun play(context: Context, item: SpItem, startAt: SpItem? = null) {
        if (item.kind == SpKind.TRACK || item.kind == SpKind.EPISODE) {
            CanvasPlayer.play(context, item.asQueueItem(), true)
            return
        }
        playParent(context, item, startAt?.uri)
    }

    /** Link di Spotify (open.spotify.com/track/..., spotify:album:...) suonato nell'app. */
    fun playLink(context: Context, link: String, title: String = "", subtitle: String = "", artwork: String = ""): Boolean {
        val uri = spotifyUri(link) ?: return false
        val (kind, id) = uri.split(":").let { it[1] to it[2] }
        when (kind) {
            "track", "episode" -> CanvasPlayer.play(
                context,
                ResumeItem(ResumeKind.SPOTIFY, uri, title.ifBlank { "Spotify" }, subtitle, artwork, at = System.currentTimeMillis()),
            )
            else -> playParent(context, SpItem(id, uri, SpKind.valueOf(kind.uppercase()), title, subtitle, artwork), null)
        }
        return true
    }

    fun SpItem.asQueueItem(parent: SpItem? = null) = ResumeItem(
        ResumeKind.SPOTIFY, uri, title, subtitle, image.ifBlank { parent?.image.orEmpty() },
        durationMs = durationMs, at = System.currentTimeMillis(), link = parent?.uri.orEmpty(),
    )

    /** I brani di un album, playlist o podcast entrano nella coda, da [startUri] in poi. */
    private fun playParent(context: Context, parent: SpItem, startUri: String?) {
        val loaded = SpotifyStore.children.value[parent.id]?.data
        scope.launch {
            val children = loaded ?: runCatching {
                withToken { SpotifyApi.children(it, parent) }
            }.getOrElse {
                _error.value = if (it is PlaylistLockedException) it.message else spotifyMessage(it)
                return@launch
            }
            val tracks = children.filter { it.kind == SpKind.TRACK || it.kind == SpKind.EPISODE }
            if (tracks.isEmpty()) {
                _error.value = "Niente da ascoltare qui"
                return@launch
            }
            val start = startUri?.let { s -> tracks.indexOfFirst { it.uri == s } }?.coerceAtLeast(0) ?: 0
            CanvasPlayer.playList(context, tracks.map { it.asQueueItem(parent) }, start)
        }
    }

    // ---------------------------------------------------------------- uscita audio del player unico

    /** Accende il riproduttore nascosto, se Spotify è collegato e non è già acceso. */
    @SuppressLint("JavascriptInterface", "AddJavascriptInterface")
    fun start(context: Context) {
        appContext = context.applicationContext
        SpotifyAuth.init(context)
        if (webView != null) return
        val app = context.applicationContext
        com.platinum20.dashboard.diag.DiagLog.event("web", "Spotify: si apre il player nascosto")
        webView = createMediaWebView(MutableContextWrapper(app), MediaService.SPOTIFY, blockAds = false) { null }.also {
            page++
            pageError = null
            it.addJavascriptInterface(Bridge(page), "CanvasSpotify")
            it.loadDataWithBaseURL(BASE_URL, PAGE, "text/html", "UTF-8", null)
        }
    }

    private fun restart(context: Context) {
        shutDown()
        start(context)
    }

    /**
     * Nuovo accesso a Spotify: la pagina accesa aveva il token vecchio (o era ferma su "accesso non
     * valido") e non si sarebbe ripresa da sola: si riaccende col token nuovo.
     */
    fun relinked() {
        val context = appContext ?: return
        if (webView != null) scope.launch { restart(context) }
    }

    private fun shutDown() {
        webView?.run {
            stopLoading()
            loadUrl("about:blank")
            destroy()
        }
        webView = null
        if (ready.isCompleted) ready = CompletableDeferred()
    }

    /**
     * L'app va in secondo piano (false = torna davanti). Davanti il riproduttore si riaccende; dietro,
     * se non suona per [SLEEP_MS], si spegne. Il brano resta in coda: il play lo rimanda da dov'era.
     */
    fun setBackground(context: Context, background: Boolean) {
        inBackground = background
        sleepJob?.cancel()
        if (!background) {
            if (SpotifyAuth.connected.value) start(context)
            return
        }
        sleepJob = scope.launch {
            while (true) {
                delay(SLEEP_MS)
                if (!inBackground) return@launch
                val s = _state.value
                if (webView != null && s?.playing != true && s?.loading != true) {
                    sleep()
                    return@launch
                }
            }
        }
    }

    private fun sleep() {
        playJob?.cancel()
        resumeCheck?.cancel()
        // Quel che c'era resta (target, posizione): il play vede il riproduttore spento e lo rimanda.
        js("cp.disconnect()")
        shutDown()
    }

    private fun js(script: String) {
        webView?.evaluateJavascript("window.cp && $script", null)
    }

    override fun play(context: Context, item: ResumeItem, startMs: Long, autoplay: Boolean) {
        _error.value = null
        resumeCheck?.cancel()
        target = item.key
        played = item.key
        pauseOnStart = !autoplay
        last = null
        askedAt = System.currentTimeMillis()
        seekUntil = 0
        alias = null
        _state.value = ExternalState(playing = false, loading = true, positionMs = startMs, durationMs = item.durationMs)
        start(context)
        playJob?.cancel()
        playJob = scope.launch {
            var result = runCatching { send(item.key, startMs) }
            // 404: il riproduttore si è scollegato (rete cambiata, standby lungo) e Spotify non conosce
            // più quel dispositivo. Si riavvia la pagina e si riprova una volta.
            if ((result.exceptionOrNull() as? SpotifyApiException)?.code == 404) {
                restart(context)
                result = runCatching { send(item.key, startMs) }
            }
            result.exceptionOrNull()?.let { fail(spotifyMessage(it)); return@launch }
            launch { ensureStarted(context, item.key, startMs) }
            watch(item.key)
        }
    }

    /**
     * Spotify ha detto "ok" ma il brano non parte (pagina addormentata o morta dietro le quinte, il
     * telefono l'ha chiusa): prima restava la rotella finché non si toccava di nuovo. Se dopo pochi
     * secondi né la pagina né Spotify dicono che suona il nostro brano, lo si rimanda; la seconda
     * volta si riaccende anche la pagina.
     */
    private suspend fun ensureStarted(context: Context, uri: String, startMs: Long) {
        for (attempt in 0 until 2) {
            delay(START_CHECK_MS)
            if (target != uri || last != null) return
            val token = runCatching { SpotifyAuth.token() }.getOrNull() ?: return
            val playback = runCatching { SpotifyApi.playback(token) }.getOrNull()
            if (target != uri || last != null) return
            if (playback != null && playback.device == DEVICE_NAME && (playback.playing || pauseOnStart) &&
                (playback.item?.uri == uri || playback.item?.uri == alias)) return
            if (attempt == 1) restart(context)
            val sent = runCatching { send(uri, startMs) }
            if (target != uri) return
            sent.exceptionOrNull()?.let { fail(spotifyMessage(it)); return }
        }
    }

    /**
     * Se la pagina tace (o parla di un brano con un altro uri) si chiede a Spotify cosa suona sul
     * nostro riproduttore: così la barra, il tempo e play/pausa sono giusti anche quando gli eventi
     * dell'SDK non arrivano (prima restava la rotella e il play faceva ripartire il brano da capo).
     */
    private suspend fun watch(uri: String) {
        var asked = 0L
        while (target == uri) {
            delay(WATCH_MS)
            if (target != uri) return
            val paused = last?.paused == true
            val now = System.currentTimeMillis()
            // In pausa la pagina scrive più di rado: si guarda lo stesso intervallo, non si va in rete.
            val window = if (paused) PAUSED_POLL_MS + WATCH_MS else WATCH_MS
            val fresh = last?.let { now - it.at < window } ?: false
            if (fresh) continue
            // Alla pagina che tace si chiede a Spotify, ma di rado: prima ogni 2,5 secondi per ore
            // (schermo spento, pagina addormentata) e Spotify bloccava l'app intera per troppe richieste.
            val every = when {
                paused -> SERVER_POLL_PAUSED_MS
                inBackground -> SERVER_POLL_BACKGROUND_MS
                else -> SERVER_POLL_MS
            }
            if (now - asked < every) continue
            asked = now
            val token = SpotifyAuth.token() ?: continue
            val playback = runCatching { SpotifyApi.playback(token) }.getOrNull() ?: continue
            if (target != uri || playback.device != DEVICE_NAME) continue
            // Sul nostro riproduttore c'è il nostro brano (magari con un altro uri): da qui in poi vale anche quello.
            playback.item?.uri?.takeIf { it != uri }?.let { alias = it }
            onReading(Reading(uri, !playback.playing, playback.progressMs, playback.durationMs, System.currentTimeMillis(), server = true))
        }
    }

    private suspend fun send(uri: String, startMs: Long) {
        val device = device()
        withToken { SpotifyApi.playOn(it, device, null, listOf(uri), null, startMs) }
    }

    /**
     * Chiamata col token; un 401 vuol dire quasi sempre token di un'ora scaduto: si rinnova e si
     * riprova una volta, invece di dire subito "ricollega".
     */
    private suspend fun <T> withToken(block: suspend (String) -> T): T {
        val token = SpotifyAuth.token() ?: throw SpotifyApiException(SpotifyRelink.RELINK, 401)
        return try {
            block(token)
        } catch (e: SpotifyApiException) {
            if (e.code != 401) throw e
            block(SpotifyAuth.token(forceRefresh = true) ?: throw e)
        }
    }

    /**
     * La pagina dice "accesso non valido": di solito ha preso il token senza rete (risveglio dal
     * sonno) o scaduto. Si rinnova e si riaccende da sola; "ricollega" solo se il collegamento è caduto.
     */
    private fun authFailed() {
        val now = System.currentTimeMillis()
        authRetries = SpotifyRelink.recent(authRetries, now)
        val context = appContext
        val step = SpotifyRelink.step(SpotifyAuth.connected.value, Online.online.value, authRetries, playing = target != null)
        when (step) {
            SpotifyRelink.Step.RETRY -> {
                if (context == null) return quietError(SpotifyRelink.LATER)
                val wait = SpotifyRelink.delayFor(authRetries.size)
                authRetries = authRetries + now
                pageError = null
                scope.launch {
                    delay(wait)
                    runCatching { SpotifyAuth.token(forceRefresh = true) }
                    if (SpotifyAuth.connected.value) restart(context) else showPageError(SpotifyRelink.RELINK)
                }
            }
            SpotifyRelink.Step.ASK -> showPageError(SpotifyRelink.RELINK)
            SpotifyRelink.Step.WAIT_NETWORK -> {
                if (target != null) showPageError(SpotifyRelink.OFFLINE) else quietError(SpotifyRelink.OFFLINE)
                if (context != null && onlineWait?.isActive != true) {
                    onlineWait = scope.launch {
                        Online.online.first { it }
                        // Rete tornata: si riparte da capo, coi tentativi azzerati.
                        authRetries = emptyList()
                        runCatching { SpotifyAuth.token(forceRefresh = true) }
                        if (SpotifyAuth.connected.value && webView != null) restart(context)
                    }
                }
            }
            // Non stai ascoltando: niente messaggio. La pagina resta segnata e il prossimo play la riaccende.
            SpotifyRelink.Step.QUIET -> quietError(SpotifyRelink.LATER)
            SpotifyRelink.Step.LATER -> showPageError(SpotifyRelink.LATER)
        }
    }

    /** La pagina è ferma ma non lo si dice: [device] la riaccende al prossimo play. */
    private fun quietError(text: String) {
        pageError = text
    }

    private fun showPageError(text: String) {
        pageError = text
        if (target != null) fail(text) else _error.value = text
    }

    /**
     * L'id del nostro riproduttore. Se la pagina non risponde la si riaccende una volta: prima il play
     * aspettava una pagina bloccata (token vecchio, rete cambiata, "non pronto" mai rientrato) e diceva
     * "non si avvia" a ogni brano finché non si chiudeva l'app.
     */
    private suspend fun device(): String {
        val context = appContext
        // La pagina ha già detto che qualcosa non va: inutile aspettarla, si riparte subito.
        if (!ready.isCompleted && pageError != null && context != null) restart(context)
        withTimeoutOrNull(FIRST_WAIT_MS) { ready.await() }?.let { return it }
        if (context != null) restart(context)
        return withTimeoutOrNull(SECOND_WAIT_MS) { ready.await() }
            ?: throw SpotifyApiException(pageError ?: "Il riproduttore di Spotify non si avvia, riprova", 0)
    }

    private fun fail(message: String) {
        _error.value = message
        _state.value = (_state.value ?: ExternalState(false, false, 0, 0)).copy(playing = false, loading = false, error = message)
    }

    override fun pause() {
        resumeCheck?.cancel()
        // Ancora in arrivo: appena parte si ferma (prima la pausa andava persa e il brano partiva lo stesso).
        if (last == null && target != null) pauseOnStart = true
        _state.value = _state.value?.copy(playing = false)
        js("cp.pause()")
        // La pagina non risponde: il comando passa da Spotify.
        if (last?.server == true) command { SpotifyApi.pause(it) }
    }

    private fun command(block: suspend (String) -> Unit) {
        scope.launch { SpotifyAuth.token()?.let { runCatching { block(it) } } }
    }

    override fun resume() {
        val s = _state.value
        val now = System.currentTimeMillis()
        // Sta ancora partendo: un altro play lo farebbe ricominciare da capo (era il "riparte sempre
        // dall'inizio"), basta togliere la pausa chiesta; se tarda si chiede a Spotify di suonare.
        if (target != null && s?.error == null && last == null) {
            pauseOnStart = false
            if (now - askedAt > LOAD_PATIENCE_MS) command { SpotifyApi.resume(it) }
            return
        }
        val context = appContext ?: return
        // Finito da solo (coda finita): il play lo fa ripartire da capo, prima il tasto non faceva nulla.
        if (target == null) {
            val uri = played ?: return
            play(context, ResumeItem(ResumeKind.SPOTIFY, uri, "", at = 0, durationMs = s?.durationMs ?: 0), 0, true)
            return
        }
        // Spotify ha perso il brano (pausa lunga, errore, riproduttore scollegato): lo si rimanda da dove era.
        val lost = last?.let { now - it.at > STALE_MS } ?: true
        if (s?.error != null || lost || !ready.isCompleted) {
            replay(context)
            return
        }
        js("cp.resume()")
        if (last?.server == true) {
            // Lo stato arriva dal server, non subito: niente controllo che rimanderebbe il brano.
            command { SpotifyApi.resume(it) }
            _state.value = _state.value?.copy(playing = true)
            return
        }
        // Se dopo un po' non suona ancora, il riproduttore non l'ha preso: si rimanda il brano.
        val uri = target
        resumeCheck?.cancel()
        resumeCheck = scope.launch {
            delay(RESUME_CHECK_MS)
            if (target == uri && _state.value?.playing != true && !pauseOnStart) replay(context)
        }
    }

    private fun replay(context: Context) {
        val uri = target ?: return
        val s = _state.value
        play(context, ResumeItem(ResumeKind.SPOTIFY, uri, "", at = 0, durationMs = s?.durationMs ?: 0), s?.positionMs ?: 0, true)
    }

    override fun seekTo(positionMs: Long) {
        val to = positionMs.coerceAtLeast(0)
        js("cp.seek($to)")
        if (last?.server == true) command { SpotifyApi.seek(it, to) }
        seekTarget = to
        seekUntil = System.currentTimeMillis() + 2_000
        _state.value = _state.value?.copy(positionMs = to)
    }

    override fun stop() {
        playJob?.cancel()
        resumeCheck?.cancel()
        target = null
        played = null
        last = null
        js("cp.pause()")
        _state.value = null
    }

    /** Stato letto dalla pagina (thread principale). */
    private fun onReading(reading: Reading) {
        val uri = target ?: return
        val before = last
        if (!reading.isFor(uri, alias)) {
            // A fine brano Spotify può passare da solo a un altro (la sua riproduzione automatica):
            // per noi è finito, si ferma il suo e parte la voce dopo della nostra coda.
            if (movedOn(before, reading)) {
                target = null
                js("cp.pause()")
                CanvasPlayer.externalEnded()
            }
            return
        }
        // La lettura è di prima del salto nel brano: la barra non torna indietro.
        if (reading.at < seekUntil && kotlin.math.abs(reading.positionMs - seekTarget) > 2_500) return
        last = reading
        if (pauseOnStart && !reading.paused) {
            pauseOnStart = false
            js("cp.pause()")
        }
        _state.value = ExternalState(
            playing = !reading.paused,
            loading = false,
            positionMs = reading.positionMs,
            durationMs = reading.durationMs,
        )
        if (ended(before, reading)) {
            target = null
            CanvasPlayer.externalEnded()
        }
    }

    /**
     * Finito da solo: suonava ed era quasi in fondo, ora è fermo all'inizio dello stesso brano (Spotify
     * a fine brano torna all'inizio in pausa). Funzione pura, provata nei test.
     */
    internal fun ended(before: Reading?, now: Reading): Boolean {
        if (before == null || before.paused || !now.paused || before.uri != now.uri || before.durationMs <= 0) return false
        val reached = before.positionMs + (now.at - before.at)
        return now.positionMs < 1_500 && reached > before.durationMs - 4_000
    }

    /** Suonava il nostro, quasi in fondo, e ora Spotify è su un altro brano: è passato oltre da solo. */
    internal fun movedOn(before: Reading?, now: Reading): Boolean {
        if (before == null || before.paused || before.durationMs <= 0 || now.isFor(before.uri)) return false
        return before.positionMs + (now.at - before.at) > before.durationMs - 4_000
    }

    /** Senza letture per così tanto il riproduttore ha perso il brano (standby lungo, Spotify suona altrove). */
    private const val STALE_MS = 60_000L
    /** Quanto si aspetta che Spotify faccia partire il brano prima di richiederlo. */
    private const val LOAD_PATIENCE_MS = 8_000L
    private const val RESUME_CHECK_MS = 3_000L
    /** Ogni quanto, se la pagina tace, si chiede a Spotify lo stato. */
    private const val WATCH_MS = 2_500L
    /** Ogni quanto, al massimo, si chiede lo stato al server di Spotify (che conta le richieste). */
    private const val SERVER_POLL_MS = 15_000L
    private const val SERVER_POLL_BACKGROUND_MS = 60_000L
    private const val SERVER_POLL_PAUSED_MS = 120_000L
    /** In pausa la pagina manda lo stato ogni tanto, non ogni secondo (stesso valore nello script). */
    private const val PAUSED_POLL_MS = 15_000L
    /** Quanto resta acceso il riproduttore con l'app chiusa e niente che suona. */
    private const val SLEEP_MS = 5 * 60_000L
    /** Quanto si aspetta la pagina prima di riaccenderla, e poi quanto la pagina riaccesa. */
    private const val FIRST_WAIT_MS = 6_000L
    /** Quanto la pagina aspetta un token (la chiamata blocca il suo thread: mai all'infinito). */
    private const val TOKEN_WAIT_MS = 20_000L
    /** Dopo il play, quanto si aspetta il primo segno di vita del brano prima di rimandarlo. */
    private const val START_CHECK_MS = 4_000L
    private const val SECOND_WAIT_MS = 20_000L
    /** Il nome del nostro riproduttore tra i dispositivi di Spotify (lo stesso della pagina). */
    private const val DEVICE_NAME = "Canvas"

    internal fun endedForTest(beforePos: Long, beforePaused: Boolean, nowPos: Long, nowPaused: Boolean, duration: Long, gapMs: Long): Boolean =
        ended(Reading("u", beforePaused, beforePos, duration, 0), Reading("u", nowPaused, nowPos, duration, gapMs))

    /** Ponte con la pagina nascosta: le chiamate arrivano su un thread dello script, non su quello principale. */
    private class Bridge(private val gen: Int) {
        /** Sul thread principale e solo se questa pagina è ancora quella accesa. */
        private fun mine(block: () -> Unit) {
            scope.launch { if (gen == page) block() }
        }

        @JavascriptInterface
        fun token(): String = runBlocking {
            // Al risveglio la rete ci mette qualche secondo: un rinnovo fallito dava un token vuoto alla
            // pagina, che rispondeva "accesso non valido". Si riprova un paio di volte prima di arrendersi.
            withTimeoutOrNull(TOKEN_WAIT_MS) {
                var token: String? = null
                for (attempt in 0 until 3) {
                    token = runCatching { SpotifyAuth.token() }.getOrNull()
                    if (token != null || !SpotifyAuth.connected.value) break
                    delay(2_000)
                }
                token
            }
        }.orEmpty()

        @JavascriptInterface
        fun onReady(id: String) = mine {
            pageError = null
            // Riconnessa (anche con un altro id): vale l'ultimo.
            if (ready.isCompleted) ready = CompletableDeferred()
            ready.complete(id)
        }

        @JavascriptInterface
        fun onNotReady() = mine { if (ready.isCompleted) ready = CompletableDeferred() }

        @JavascriptInterface
        fun onState(uri: String, linked: String, paused: Boolean, position: Double, duration: Double) {
            val reading = Reading(uri, paused, position.toLong(), duration.toLong(), System.currentTimeMillis(), linked)
            mine { onReading(reading) }
        }

        @JavascriptInterface
        fun onError(kind: String, message: String) {
            if (kind == "authentication_error") {
                mine { authFailed() }
                return
            }
            val text = when (kind) {
                "initialization_error" -> "Questo telefono non riesce ad avviare il riproduttore di Spotify: aggiorna \"Android System WebView\" dal Play Store e riprova"
                "account_error" -> "Per ascoltare nell'app serve Spotify Premium"
                else -> "Spotify: $message"
            }
            mine {
                // Gli errori del brano non dicono che la pagina è ferma; gli altri sì.
                if (kind != "playback_error") pageError = text
                if (target != null) fail(text) else _error.value = text
            }
        }
    }

    /** Messaggio in italiano per un errore del comando "suona" (mai il testo grezzo dell'API o della rete). */
    fun spotifyMessage(error: Throwable, connected: Boolean = SpotifyAuth.connected.value): String = when {
        error is SpotifyApiException -> when (error.code) {
            401 -> SpotifyRelink.message(connected)
            404 -> "Il riproduttore di Spotify si è scollegato: riprova tra qualche secondo"
            else -> error.message ?: "Spotify non risponde, riprova più tardi"
        }
        error is java.net.UnknownHostException || error is java.net.SocketTimeoutException || error is java.net.ConnectException ->
            "Nessuna connessione: Spotify non è raggiungibile"
        else -> "Spotify non risponde, riprova più tardi"
    }

    /** spotify:track:ID da un link di open.spotify.com (anche con /intl-it/) o da un URI già pronto. */
    fun spotifyUri(link: String): String? {
        val text = link.trim()
        if (Regex("""^spotify:(track|album|playlist|artist|show|episode):[A-Za-z0-9]+$""").matches(text)) return text
        val parsed = Uri.parse(text)
        if (parsed.host?.endsWith("spotify.com") != true) return null
        val segments = parsed.pathSegments.filterNot { it.startsWith("intl-") }
        val kind = segments.getOrNull(0)?.takeIf { it in setOf("track", "album", "playlist", "artist", "show", "episode") } ?: return null
        val id = segments.getOrNull(1) ?: return null
        return "spotify:$kind:$id"
    }

    // La pagina: niente da vedere, solo il riproduttore. Manda lo stato all'app a ogni cambio e una
    // volta al secondo; i comandi arrivano dall'app su window.cp.
    private const val PAGE = """<!doctype html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width"></head>
<body style="background:#000">
<script>
window.onSpotifyWebPlaybackSDKReady = function () {
  var player = new Spotify.Player({
    name: 'Canvas',
    volume: 1.0,
    getOAuthToken: function (cb) { cb(CanvasSpotify.token()); }
  });
  window.cp = player;
  player.addListener('ready', function (e) { CanvasSpotify.onReady(e.device_id); });
  player.addListener('not_ready', function () { CanvasSpotify.onNotReady(); });
  ['initialization_error', 'authentication_error', 'account_error', 'playback_error'].forEach(function (k) {
    player.addListener(k, function (e) { CanvasSpotify.onError(k, (e && e.message) || ''); });
  });
  function send(s) {
    var t = s && s.track_window && s.track_window.current_track;
    if (!t) return;
    var linked = (t.linked_from && t.linked_from.uri) || '';
    CanvasSpotify.onState(t.uri || '', linked, !!s.paused, s.position || 0, s.duration || 0);
  }
  // Mentre suona ogni secondo, in pausa ogni 15: la pagina non sveglia il telefono per niente.
  var paused = true, timer = 0;
  function next() { clearTimeout(timer); timer = setTimeout(poll, paused ? 15000 : 1000); }
  function poll() {
    player.getCurrentState().then(function (s) { paused = !s || !!s.paused; send(s); })
      .catch(function () {})
      .then(next);
  }
  player.addListener('player_state_changed', function (s) {
    var was = paused;
    paused = !s || !!s.paused;
    send(s);
    // Ripartito: le letture al secondo ricominciano subito, non fra 15 secondi.
    if (was && !paused) next();
  });
  next();
  if (player.activateElement) player.activateElement();
  player.connect();
};
</script>
<script src="https://sdk.scdn.co/spotify-player.js"></script>
</body></html>"""
}
