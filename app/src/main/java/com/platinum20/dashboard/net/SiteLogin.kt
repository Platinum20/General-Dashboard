package com.platinum20.dashboard.net

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Message
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.platinum20.dashboard.media.browserUserAgent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * L'accesso a un sito senza API (WindTre, Creators Pro), fatto in un modo solo (2026-12-14, Antonio: "vai fai tutte").
 * Prima ogni sito aveva il suo: WebView, sessione salvata, accesso da solo, codice per mail, quando dirlo scaduto,
 * e ogni correzione finiva in un posto solo (WindTre aveva le pause anti-raffica, Creators no; Creators aspettava la
 * lettura già in corso, WindTre no). Qui sta tutto quello che è uguale; il sito dice solo cosa legge e come.
 *
 * Una lettura nascosta: WebView fuori schermo con la sessione dell'ultima lettura buona ([session]), se il sito chiede
 * di rientrare la compila coi dati salvati ([auto], al massimo ogni [AutoLogin] `loginEveryMs`), il codice per mail lo
 * legge Gmail ([mailCode]). Una lettura alla volta (chi arriva dopo aspetta quella), arriva in fondo anche se chi
 * l'ha chiesta se ne va, quelle partite da sole distano almeno [autoGapMs], al controllo anti-robot si ferma 6 ore.
 * Scaduto solo se non è arrivato niente E il sito l'ha detto (modulo d'accesso, pagina d'accesso o rifiuto).
 */
abstract class SiteLogin(
    /** Il nome nel registro. */
    val name: String,
    /** La pagina da aprire. */
    val home: String,
    /** Gli indirizzi i cui cookie si tengono (e si tolgono uscendo). */
    private val hosts: List<String>,
    /** Il dominio del sito: regole degli script e cookie "Domain=.". */
    private val domain: String,
    /** Le preferenze della sessione (cookie, sessionStorage, ritmo delle letture). */
    private val sessionPrefs: String,
    /** Le preferenze dei dati d'accesso salvati. */
    loginPrefs: String,
    /** Ogni quanto al massimo si rifà l'accesso da soli (WindTre: 12 ore, ogni accesso = una mail col codice). */
    loginEveryMs: Long = 0L,
) {
    /** Cookie e sessionStorage dell'ultima lettura buona, cifrati. */
    val session = WebSession(sessionPrefs, hosts)
    /** I dati d'accesso scritti da te nell'accesso visibile, cifrati, per rientrare da soli. */
    val auto = AutoLogin(loginPrefs, loginEveryMs)

    // --- Quello che cambia da un sito all'altro ---

    /** Il nome del ponte JS del sito (i dati letti) e il ponte stesso. */
    protected abstract val bridgeName: String
    protected abstract val bridge: Any
    /** Lo script che aggancia le risposte della pagina e le passa al ponte del sito. */
    protected abstract val hookScript: String

    abstract fun initStore(context: Context)
    abstract fun linked(): Boolean
    abstract fun expired(): Boolean
    abstract fun setExpired(value: Boolean)
    abstract fun setRefreshing(value: Boolean)
    /** Quando sono arrivati gli ultimi dati: una lettura buona lo sposta avanti. */
    abstract fun dataAt(): Long
    abstract fun log(line: String)
    /** Uscendo: lo stato del sito (i dati restano dove il sito vuole). */
    protected abstract fun unlinkStore()

    /** Il tempo per caricare i dati, e quello in più dopo aver rifatto l'accesso. */
    protected open val readMs = 30_000L
    protected open val reloginMs = 90_000L
    /** Fra due letture partite da sole (Home riaperta, lavoro in background): niente raffiche. */
    open val autoGapMs = 0L
    /** Le pagine aperte finiscono nel registro (WindTre: dice dove si ferma l'accesso). */
    protected open val logPages = false
    open fun startUrl(): String = home
    protected open fun beforeRead() {}
    /** Arrivati i primi dati: il resto (WindTre gli altri contatori, Creators tutte le creator e la busta paga). */
    protected open suspend fun afterData(view: WebView) { delay(4_000) }
    /** Prima di chiudere la WebView, comunque sia andata. */
    protected open suspend fun afterRead(view: WebView) {}
    /** Quello che si aggiunge a "letto" nel registro. */
    protected open fun readNote(): String = ""
    protected open fun onRequest(url: String) {}
    protected open fun onUrl(url: String) {}
    /** Il sito ha rifiutato una chiamata (401) dopo [at]. */
    protected open fun refusedSince(at: Long): Boolean = false
    /** Il codice di conferma che il sito manda per mail, letto da Gmail; null = il sito non lo chiede. */
    protected open val mailCode: (suspend (Context, Long) -> String?)? = null

    // --- Uguale per tutti ---

    @Volatile private var appContext: Context? = null
    /** C'è l'accesso visibile aperto: niente letture nascoste intanto, e il codice si cerca sempre. */
    @Volatile var visibleLogin = false
        private set
    /** L'ultima pagina vista dallo script (anche i cambi interni delle app web, che la WebView non dice). */
    @Volatile private var jsUrl: String? = null
    /** L'ultima volta che una pagina è finita su un controllo anti-robot. */
    @Volatile private var blockedSeenAt = 0L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile private var running: Deferred<Boolean>? = null

    @Volatile private var noMailTold = false

    /** Il codice per mail si può leggere? (Il sito non lo chiede, o c'è Gmail con la password per app che va.) */
    private fun mailReady(): Boolean {
        if (mailCode == null) return true
        val app = appContext ?: return false
        com.platinum20.dashboard.mail.GmailImap.init(app)
        return gmailReady(com.platinum20.dashboard.mail.GmailImap.linked.value, com.platinum20.dashboard.mail.GmailImap.rejected.value)
    }

    /** Il ponte dell'accesso, uguale per tutti i siti: sessione, dati scritti, modulo, codice per mail. */
    private val loginBridge = LoginBridge()

    private inner class LoginBridge {
        @JavascriptInterface
        fun storage(origin: String, json: String) = session.offer(origin, json)

        @JavascriptInterface
        fun typed(user: String, pass: String) = auto.typed(user, pass)

        @JavascriptInterface
        fun loginSeen() {
            if (auto.loginSeenAt < auto.startedAt) log("modulo d'accesso visto" + if (auto.hasSavedCached) "" else ", ma niente accesso salvato")
            auto.seen()
        }

        @JavascriptInterface
        fun mayFill(): Boolean {
            // Senza Gmail il codice non si legge: inviare il modulo farebbe solo arrivare una mail in più.
            if (!visibleLogin && !auto.submitted && !mailReady()) {
                if (!noMailTold) log("Gmail non collegato: il codice non si può leggere, niente accesso da solo (niente mail)")
                noMailTold = true
                return false
            }
            return fillNow()
        }

        private fun fillNow(): Boolean = auto.mayFill().also {
            log(if (it) "compilato e inviato il modulo" else if (auto.heldBack) "accesso da solo già fatto da poco: niente nuovo accesso" else "basta tentativi")
        }

        @JavascriptInterface
        fun codeSeen() {
            val find = mailCode ?: return
            if (!auto.codeSeen(allowed = visibleLogin || auto.submitted)) return
            val app = appContext ?: return
            val since = auto.codeAskedAt
            log("la pagina chiede il codice: lo cerco nella posta")
            scope.launch {
                val code = runCatching { find(app, since) }.getOrNull()
                log(code?.let { "codice trovato nella posta" } ?: "codice non trovato nella posta (Gmail collegato?)")
                code?.let { auto.code = it }
            }
        }

        @JavascriptInterface
        fun code(): String = auto.code.orEmpty()

        /** Com'è fatta la pagina (tipi di campo e pulsanti, mai i valori). */
        @JavascriptInterface
        fun page(url: String, shape: String) {
            jsUrl = url
            log("vista " + url.substringAfter(domain) + " · " + shape.take(200))
        }
    }

    /** Chi mostra le finestre aperte dalla pagina (l'accesso con Google): solo nell'accesso visibile. */
    interface PopupHost {
        fun open(view: WebView)
        fun close(view: WebView)
    }

    /**
     * Prepara una WebView (quella dell'accesso, [visible], o quella nascosta): sessione salvata rimessa, aggancio
     * dei dati, e l'accesso: nel visibile si tiene da parte quello che scrivi, nel nascosto si compila da solo.
     */
    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface", "RequiresFeature")
    fun prepare(view: WebView, context: Context, visible: Boolean = false, popups: PopupHost? = null, onPage: (String) -> Unit = {}) {
        val app = context.applicationContext
        appContext = app
        if (popups != null) allowPopups(view, context, popups)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.userAgentString = browserUserAgent(WebSettings.getDefaultUserAgent(context))
        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(view, true)
        if (linked()) session.restore(app)
        // Con l'accesso scaduto il sessionStorage salvato è vecchio: rimetterlo fa solo entrare e uscire di continuo.
        val keep = if (linked() && !expired()) session.storageScript(app) else null
        view.addJavascriptInterface(bridge, bridgeName)
        view.addJavascriptInterface(loginBridge, LOGIN_BRIDGE)
        val page = hookScript + "\n" + WebSession.snapshotScript(LOGIN_BRIDGE)
        val login = (if (visible) AutoLogin.captureScript(LOGIN_BRIDGE)
            else auto.saved(app).let { AutoLogin.fillScript(LOGIN_BRIDGE, it?.first.orEmpty(), it?.second.orEmpty()) }) +
            if (mailCode != null) "\n" + AutoLogin.codeScript(LOGIN_BRIDGE) else ""
        val early = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
        val rules = setOf("https://*.$domain", "https://$domain")
        if (early) {
            keep?.let { WebViewCompat.addDocumentStartJavaScript(view, it, rules) }
            WebViewCompat.addDocumentStartJavaScript(view, page, rules)
            WebViewCompat.addDocumentStartJavaScript(view, login, rules)
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                // Solo l'indirizzo, mai il contenuto: dice quali chiamate fa la pagina.
                onRequest(request.url.toString())
                return null
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                if (isBotCheck(url)) blockedSeenAt = System.currentTimeMillis()
                // Senza lo script d'inizio pagina si aggancia appena può: perde solo le primissime richieste.
                if (!early) { keep?.let { view.evaluateJavascript(it, null) }; view.evaluateJavascript(page, null) }
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (isBotCheck(url)) blockedSeenAt = System.currentTimeMillis()
                if (!early) { view.evaluateJavascript(page, null); view.evaluateJavascript(login, null) }
                if (logPages) log("pagina " + url.substringBefore('?').substringBefore('#'))
                onUrl(url)
                onPage(url)
            }

            // App web a pagina unica: si cambia pagina senza ricaricare.
            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                onUrl(url)
                onPage(url)
            }
        }
    }

    /**
     * L'accesso con Google apre una finestra a parte (popup) che poi parla con la pagina che l'ha aperta.
     * Una WebView senza finestre multiple la ignora e resta bianca: qui diventa una seconda WebView sopra.
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun allowPopups(view: WebView, context: Context, popups: PopupHost) {
        view.settings.setSupportMultipleWindows(true)
        view.settings.javaScriptCanOpenWindowsAutomatically = true
        view.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(parent: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                val child = WebView(parent.context)
                child.settings.javaScriptEnabled = true
                child.settings.domStorageEnabled = true
                child.settings.userAgentString = browserUserAgent(WebSettings.getDefaultUserAgent(context))
                child.settings.setSupportMultipleWindows(true)
                child.settings.javaScriptCanOpenWindowsAutomatically = true
                CookieManager.getInstance().setAcceptThirdPartyCookies(child, true)
                child.webViewClient = WebViewClient()
                child.webChromeClient = object : WebChromeClient() {
                    override fun onCloseWindow(window: WebView) = popups.close(window)
                }
                popups.open(child)
                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                transport.webView = child
                resultMsg.sendToTarget()
                return true
            }

            override fun onCloseWindow(window: WebView) = popups.close(window)
        }
    }

    /** Si apre l'accesso visibile: lì il codice per mail si cerca sempre, e intanto niente letture nascoste. */
    fun beginVisible(context: Context) {
        appContext = context.applicationContext
        visibleLogin = true
        auto.begin(context)
        log("— accesso a mano")
    }

    fun endVisible() {
        visibleLogin = false
        runCatching { CookieManager.getInstance().flush() }
    }

    /** Dati arrivati (dallo store, qualsiasi pagina): sessione buona e dati d'accesso giusti, si tengono. */
    fun gotData(context: Context) {
        val app = context.applicationContext
        runCatching { session.save(app) }
        runCatching { auto.confirm(app) }
        if (blockedUntil(app) > 0L) prefs(app).edit().putLong(KEY_BLOCKED, 0L).apply()
    }

    /**
     * Una lettura da sola adesso? Dato più vecchio di [within], non durante il blocco anti-robot, non troppo
     * vicina all'ultima; con l'accesso scaduto solo se Canvas sa rientrare (dati salvati), ogni 6 ore al massimo.
     */
    fun shouldRead(context: Context, within: Long): Boolean {
        val app = context.applicationContext
        initStore(app)
        if (!linked() || visibleLogin) return false
        val now = System.currentTimeMillis()
        if (dataAt() >= now - within) return false
        if (!autoAllowed(lastAutoRead(app), blockedUntil(app), now, autoGapMs)) return false
        appContext = app
        // Scaduto e senza Gmail: riaprire la pagina non basterebbe a rientrare (il codice non si legge).
        return !expired() || (mailReady() && auto.mayRetryExpired(app))
    }

    /**
     * Rilegge in silenzio. Chi chiama con una lettura già in corso aspetta quella. [manual] ("Aggiorna") non guarda
     * la pausa fra letture da sole. True se sono arrivati dati nuovi.
     */
    suspend fun refresh(context: Context, manual: Boolean = false): Boolean {
        val app = context.applicationContext
        appContext = app
        initStore(app)
        if (!linked() || visibleLogin) return false
        val job = synchronized(this) {
            running?.takeIf { it.isActive }?.also { log("già in corso: aspetto quella") } ?: run {
                val now = System.currentTimeMillis()
                if (!manual && !autoAllowed(lastAutoRead(app), blockedUntil(app), now, autoGapMs)) return false
                if (!manual) prefs(app).edit().putLong(KEY_AUTO_READ, now).apply()
                scope.async { read(app) }.also { running = it }
            }
        }
        return job.await()
    }

    private suspend fun read(app: Context): Boolean {
        val canRelogin = auto.hasSaved(app)
        log("— rilettura nascosta" + (if (expired()) " (segnata scaduta)" else "") + if (canRelogin) " (accesso salvato)" else " (nessun accesso salvato)")
        setRefreshing(true)
        jsUrl = null
        val before = dataAt()
        val asked = System.currentTimeMillis()
        auto.begin(app)
        noMailTold = false
        beforeRead()
        var lastUrl: String? = null
        try {
            // Una lettura partita arriva in fondo anche se chi l'ha chiesta se ne va: prima si fermava a metà e
            // ripartiva a ogni ritorno, decine di volte in pochi minuti (anti-robot di WindTre, busta paga a metà).
            withContext(Dispatchers.Main + NonCancellable) {
                val view = WebView(app)
                try {
                    sizeLikeScreen(view, app)
                    prepare(view, app) { lastUrl = it }
                    // Nessuno la guarda: niente immagini da scaricare (meno rete e batteria a ogni giro).
                    view.settings.blockNetworkImage = true
                    view.loadUrl(startUrl())
                    var got = withTimeoutOrNull(readMs) { waitData(before, asked, canRelogin) { jsUrl ?: lastUrl } } == true
                    // Ha inviato il modulo d'accesso: si aspetta che entri e carichi.
                    if (!got && auto.submitted && blockedSeenAt < asked) {
                        got = withTimeoutOrNull(reloginMs) { waitData(before, asked, canRelogin) { jsUrl ?: lastUrl } } == true
                    }
                    if (got) withTimeoutOrNull(readMs) { afterData(view) }
                    afterRead(view)
                } finally {
                    runCatching { CookieManager.getInstance().flush() }
                    view.stopLoading()
                    view.destroy()
                }
            }
        } catch (e: Throwable) {
            log("errore: " + e.javaClass.simpleName.ifEmpty { "?" } + (e.message?.take(80)?.let { " $it" } ?: ""))
            setRefreshing(false)
            return false
        }
        setRefreshing(false)
        val got = dataAt() != before
        val result = outcome(
            got = got,
            blocked = blockedSeenAt >= asked,
            loginSeen = auto.loginSeenAt >= asked || auto.codeAskedAt >= asked,
            url = jsUrl ?: lastUrl,
            refused = refusedSince(asked),
        )
        when (result) {
            Outcome.READ -> log((if (auto.submitted) "rientrato da solo, " else "") + "letto" + readNote())
            Outcome.BLOCKED -> {
                // Il controllo anti-robot: Canvas non lo aggira. Si ferma e lo passi tu con "Rientra".
                log("il sito chiede il controllo anti-robot: niente letture da sole per 6 ore, entra a mano")
                prefs(app).edit().putLong(KEY_BLOCKED, System.currentTimeMillis() + BLOCK_PAUSE_MS).apply()
                setExpired(true)
            }
            Outcome.GONE -> {
                log("fuori dal sito: serve rientrare" + if (auto.heldBack) " (accesso da solo già fatto da poco)" else "")
                setExpired(true)
            }
            Outcome.NOTHING -> log("niente letto")
        }
        return got
    }

    private suspend fun waitData(before: Long, asked: Long, canRelogin: Boolean, url: () -> String?): Boolean {
        while (dataAt() == before) {
            // Finita sul controllo anti-robot: inutile aspettare (e restare lì a caricare).
            if (blockedSeenAt >= asked) return false
            // Fuori e senza dati per rientrare: aspettare non serve (batteria). Qualche secondo per i rimbalzi d'accesso.
            if (!canRelogin && System.currentTimeMillis() - asked > SETTLE_MS && (auto.loginSeenAt >= asked || isLoginUrl(url()))) return false
            delay(400)
        }
        return true
    }

    /** Esci: via cookie, memoria del sito, sessione e dati d'accesso salvati. */
    fun forget(context: Context) {
        val app = context.applicationContext
        val cookies = CookieManager.getInstance()
        hosts.forEach { url ->
            cookies.getCookie(url)?.split(';')?.map { it.substringBefore('=').trim() }?.filter { it.isNotEmpty() }?.forEach { name ->
                cookies.setCookie(url, "$name=; Max-Age=0")
                cookies.setCookie(url, "$name=; Max-Age=0; Domain=.$domain; Path=/")
            }
        }
        cookies.flush()
        runCatching { hosts.forEach { WebStorage.getInstance().deleteOrigin(it) } }
        session.clear(app)
        auto.clear(app)
        prefs(app).edit().remove(KEY_AUTO_READ).remove(KEY_BLOCKED).apply()
        unlinkStore()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(sessionPrefs, Context.MODE_PRIVATE)
    fun lastAutoRead(context: Context): Long = prefs(context).getLong(KEY_AUTO_READ, 0L)
    fun blockedUntil(context: Context): Long = prefs(context).getLong(KEY_BLOCKED, 0L)

    /** Com'è finita una lettura nascosta. */
    enum class Outcome { READ, BLOCKED, GONE, NOTHING }

    companion object {
        /** Il ponte JS dell'accesso, lo stesso in ogni sito. */
        const val LOGIN_BRIDGE = "CanvasLogin"
        /** Dopo il controllo anti-robot si lascia in pace il sito per un po'. */
        const val BLOCK_PAUSE_MS = 6 * 60 * 60 * 1000L
        /** Prima di arrendersi su una pagina d'accesso senza dati salvati (i siti rimbalzano un attimo sull'accesso). */
        private const val SETTLE_MS = 8_000L
        // Gli stessi nomi di prima nelle preferenze di WindTre: il ritmo delle letture resta com'era.
        private const val KEY_AUTO_READ = "autoReadAt"
        private const val KEY_BLOCKED = "blockedUntil"

        /**
         * Scaduto solo se non è arrivato niente E il sito l'ha detto. Un 401 con dati non conta (token breve che la
         * pagina rinnova), un 401 su WindTre a sessione buona nemmeno: per questo [refused] lo passa solo Creators.
         */
        fun outcome(got: Boolean, blocked: Boolean, loginSeen: Boolean, url: String?, refused: Boolean): Outcome = when {
            got -> Outcome.READ
            blocked -> Outcome.BLOCKED
            loginSeen || refused || isLoginUrl(url) -> Outcome.GONE
            else -> Outcome.NOTHING
        }

        /** Una pagina d'accesso. */
        fun isLoginUrl(url: String?) = url != null && Regex("(?i)login|/accedi|signin|sign-in|/auth|/register").containsMatchIn(url)

        /** Il controllo anti-robot davanti al sito (Radware, quello di WindTre). */
        fun isBotCheck(url: String?) = url != null && Regex("(?i)^https?://[^/]*perfdrive\\.com").containsMatchIn(url)

        /** Una lettura da sola adesso? Non durante il blocco e non a meno di [gap] dall'ultima. */
        /** Gmail legge il codice solo se collegato con la password per app e non rifiutato. */
        fun gmailReady(linked: Boolean, rejected: Boolean) = linked && !rejected

        fun autoAllowed(lastAuto: Long, blockedUntil: Long, now: Long, gap: Long) =
            now >= blockedUntil && (lastAuto <= 0L || now - lastAuto >= gap || now < lastAuto)

        /**
         * La WebView nascosta non è mai su schermo, quindi non ha misure: la pagina la crede larga zero e i
         * campi d'accesso possono risultare "invisibili". Le si danno quelle del telefono.
         */
        fun sizeLikeScreen(view: WebView, context: Context) {
            val dm = context.resources.displayMetrics
            val w = dm.widthPixels.coerceAtLeast(720); val h = dm.heightPixels.coerceAtLeast(1280)
            runCatching {
                view.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
                view.layout(0, 0, w, h)
            }
        }

        /** L'host di un indirizzo, senza lanciare. */
        fun host(url: String): String = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
    }
}
