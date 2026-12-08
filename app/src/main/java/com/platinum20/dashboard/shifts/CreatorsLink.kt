package com.platinum20.dashboard.shifts

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.os.Message
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.platinum20.dashboard.media.browserUserAgent
import com.platinum20.dashboard.net.AutoLogin
import com.platinum20.dashboard.net.WebSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Il collegamento con Creators Pro, dove l'agenzia mette i turni. Nessuna API per i turni: Canvas
 * apre il sito (visibile solo per l'accesso, poi nascosto sulla timeline) e legge le risposte che la
 * pagina riceve, come per WindTre. Solo lettura; la password non passa da Canvas.
 */
object CreatorsLink {
    const val HOME = "https://app.creatorspro.com/"
    /** La timeline è un'app web: il tempo per caricare i turni della settimana. */
    private const val READ_MS = 60_000L

    /** Intercetta fetch e XMLHttpRequest della pagina e passa a Canvas le risposte JSON (anche da altri domini: l'API può stare altrove). */
    private val script = """
        (function () {
          if (window.__canvasShift) return; window.__canvasShift = true;
          function send(u, s, t) {
            try { if (t && t.length < 3000000 && /^\s*[\[{]/.test(t)) CanvasShift.capture(String(u), s, t); else if (s == 401) CanvasShift.capture(String(u), s, ''); } catch (e) {}
          }
          // Le intestazioni delle chiamate all'API (il token d'accesso): servono per rileggere i turni di tutte le creator.
          function keep(u, h) {
            try {
              if (!/api\.creatorspro\.com/.test(String(u)) || !h) return;
              var o = {};
              if (typeof h.forEach === 'function' && !Array.isArray(h)) h.forEach(function (v, k) { o[k] = v; });
              else if (Array.isArray(h)) h.forEach(function (p) { o[p[0]] = p[1]; });
              else for (var k in h) o[k] = h[k];
              delete o['content-type']; delete o['Content-Type'];
              if (Object.keys(o).length) window.__cvHeaders = o;
            } catch (e) {}
          }
          var f = window.fetch;
          if (f) window.fetch = function () {
            var a = arguments;
            try { var req = a[0]; keep(req && req.url ? req.url : req, (a[1] && a[1].headers) || (req && req.headers)); } catch (e) {}
            return f.apply(this, a).then(function (r) {
              try { var u = r.url || (a[0] && a[0].url) || a[0]; r.clone().text().then(function (t) { send(u, r.status, t); }); } catch (e) {}
              return r;
            });
          };
          var open = XMLHttpRequest.prototype.open, sendX = XMLHttpRequest.prototype.send, setH = XMLHttpRequest.prototype.setRequestHeader;
          XMLHttpRequest.prototype.open = function (m, u) { this.__u = u; this.__h = {}; return open.apply(this, arguments); };
          XMLHttpRequest.prototype.setRequestHeader = function (k, v) { try { this.__h[k] = v; } catch (e) {} return setH.apply(this, arguments); };
          XMLHttpRequest.prototype.send = function () {
            var x = this;
            keep(x.__u, x.__h);
            x.addEventListener('load', function () {
              try {
                var u = x.responseURL || x.__u;
                if (x.responseType === '' || x.responseType === 'text') send(u, x.status, x.responseText);
                else if (x.responseType === 'json') send(u, x.status, JSON.stringify(x.response));
              } catch (e) {}
            });
            return sendX.apply(this, arguments);
          };
          // Le app che parlano in tempo reale (WebSocket): un turno messo adesso arriva anche da qui.
          var WS = window.WebSocket;
          if (WS) {
            var Hooked = function (u, p) {
              var w = p === undefined ? new WS(u) : new WS(u, p);
              w.addEventListener('message', function (ev) { if (typeof ev.data === 'string') send(u, 200, ev.data.replace(/^\d+/, '')); });
              return w;
            };
            Hooked.prototype = WS.prototype;
            Hooked.CONNECTING = 0; Hooked.OPEN = 1; Hooked.CLOSING = 2; Hooked.CLOSED = 3;
            window.WebSocket = Hooked;
          }
        })();
    """.trimIndent() + "\n" + WebSession.snapshotScript("CanvasShift")

    /**
     * La pagina mostra una creator alla volta, i turni di Antonio sono su tutte: con la sessione della
     * pagina si chiedono gli eventi di ogni creator per questo mese e il prossimo. La fine la dice [Bridge.pulled].
     */
    private fun pullScript(ranges: List<Pair<String, String>>, done: List<String>): String {
        // L'anno della busta paga: da gennaio scorso, così a gennaio c'è ancora dicembre.
        val year = java.time.LocalDate.now().year
        val yearFrom = "${year - 1}-01-01T00:00:00.000Z"
        val yearTo = "$year-12-31T23:59:59.999Z"
        val list = ranges.joinToString(",") { "['${it.first}','${it.second}']" }
        val have = done.filter { id -> id.all { it.isLetterOrDigit() || it == '-' } }.joinToString(",") { "'$it'" }
        return """
        (function () {
          var opt = { method: 'GET', credentials: 'include', headers: window.__cvHeaders || {} };
          var api = 'https://api.creatorspro.com/v1/timeline/', ranges = [$list];
          // Due parti (turni e busta paga): la fine si dice quando sono finite tutte e due.
          var parts = 2, good = false;
          function end(ok) { good = good || ok; if (--parts == 0) try { CanvasShift.pulled(good); } catch (e) {} }
          fetch(api + 'creators', opt).then(function (r) { return r.ok ? r.json() : null; }).then(function (j) {
            var cs = (j && j.data) || [];
            var left = cs.length * ranges.length;
            if (!left) return end(false);
            cs.forEach(function (c) {
              ranges.forEach(function (g) {
                fetch(api + 'events?startedAt=' + encodeURIComponent(g[0]) + '&endedAt=' + encodeURIComponent(g[1]) + '&creatorId=' + c.id, opt)
                  .catch(function () {}).then(function () { if (--left == 0) end(true); });
              });
            });
          }).catch(function () { end(false); });
          // La busta paga: chi è Antonio, i suoi mesi di quest'anno, i turni di ognuno (venduto, guadagno, percentuale).
          var wage = 'https://api.creatorspro.com/v1/sellers-wage/wages', have = [$have];
          fetch('https://api.creatorspro.com/v1/accounts/members', opt).then(function (r) { return r.ok ? r.json() : null; }).then(function (m) {
            var id = m && m.data && m.data.id;
            if (!id) return;
            return fetch(wage + '?startedAt=' + encodeURIComponent('$yearFrom') + '&endedAt=' + encodeURIComponent('$yearTo') + '&memberId=' + id, opt)
              .then(function (r) { return r.ok ? r.json() : null; }).then(function (w) {
                // I mesi finiti da meno di due mesi (cambiano ancora) e quelli che in Canvas mancano: i vecchi già letti no.
                var since = Date.now() - 62 * 86400000;
                var ids = ((w && w.data) || []).filter(function (x) { return x && x.info && x.info.id && (Date.parse(x.info.endedAt) > since || have.indexOf(x.info.id) < 0); })
                  .map(function (x) { return x.info.id; });
                return Promise.all(ids.map(function (i) { return fetch(wage + '/' + i, opt).catch(function () {}); }))
                  .then(function () { if (w) try { CanvasShift.paid(true); } catch (e) {} });
              });
          }).catch(function () {}).then(function () { end(false); });
        })()
        """
    }

    /** Questo mese e il prossimo, coi confini a mezzanotte di qui come li chiede la pagina. */
    internal fun months(today: java.time.LocalDate, zone: java.time.ZoneId): List<Pair<String, String>> =
        (0L..1L).map { i ->
            val first = today.withDayOfMonth(1).plusMonths(i)
            val a = first.atStartOfDay(zone).toInstant()
            val b = first.plusMonths(1).atStartOfDay(zone).toInstant().minusMillis(1)
            a.toString() to b.toString()
        }

    /** Chiede alla pagina (già entrata) i turni di tutte le creator. */
    fun pull(view: WebView) {
        val payMonths = ShiftStore.payMonths.value
        // I mesi passati che in agenda non hanno turni (dopo un'uscita): si chiedono una volta insieme a questi.
        val thisMonth = months(java.time.LocalDate.now(), java.time.ZoneId.systemDefault())
        val back = ShiftPay.shiftMonthsMissing(payMonths, ShiftStore.shifts.value, before = java.time.Instant.parse(thisMonth.first().first).toEpochMilli())
            .map { java.time.Instant.ofEpochMilli(it.first).toString() to java.time.Instant.ofEpochMilli(it.second).toString() }
        val done = ShiftPay.monthsDone(payMonths, ShiftStore.pay.value)
        view.evaluateJavascript(pullScript(thisMonth + back, done), null)
    }

    @Volatile var pullEndedAt = 0L
        private set

    private object Bridge {
        @JavascriptInterface
        fun pulled(ok: Boolean) { pullEndedAt = System.currentTimeMillis() }

        /** La busta paga letta tutta: da qui conta il "letto alle" del venduto. */
        @JavascriptInterface
        fun paid(ok: Boolean) { if (ok) ShiftStore.notePayRead() }

        @JavascriptInterface
        fun capture(url: String, status: Int, body: String) = ShiftStore.capture(url, status, body)

        @JavascriptInterface
        fun text(text: String) = ShiftStore.pageText(text)

        @JavascriptInterface
        fun storage(origin: String, json: String) = CreatorsSession.offer(origin, json)

        @JavascriptInterface
        fun typed(user: String, pass: String) = CreatorsAuto.typed(user, pass)

        @JavascriptInterface
        fun loginSeen() = CreatorsAuto.seen()

        @JavascriptInterface
        fun mayFill(): Boolean = CreatorsAuto.mayFill()
    }

    /**
     * L'accesso con Google apre una finestra a parte (popup) che poi parla con la pagina che l'ha
     * aperta. Una WebView senza finestre multiple la ignora e resta tutta bianca (Antonio, 1.377):
     * qui la finestra diventa una seconda WebView che lo schermo mostra sopra, e si chiude da sola.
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

    /** Chi mostra le finestre aperte dalla pagina (solo la schermata d'accesso: quella nascosta non ne apre). */
    interface PopupHost {
        fun open(view: WebView)
        fun close(view: WebView)
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface", "RequiresFeature")
    fun prepare(view: WebView, context: Context, popups: PopupHost? = null, onPage: (String) -> Unit = {}) {
        if (popups != null) allowPopups(view, context, popups)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.userAgentString = browserUserAgent(WebSettings.getDefaultUserAgent(context))
        CookieManager.getInstance().setAcceptCookie(true)
        // Come WindTre: cookie di sessione e sessionStorage dell'ultima lettura buona tornano al loro posto.
        if (ShiftStore.linked.value) CreatorsSession.restore(context)
        val keep = if (ShiftStore.linked.value && !ShiftStore.expired.value) CreatorsSession.storageScript(context) else null
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)
        view.addJavascriptInterface(Bridge, "CanvasShift")
        // Accesso visibile (quello con le finestre): si tiene da parte email e password. Nascosta: rientra da sola.
        val auto = if (popups != null) AutoLogin.captureScript("CanvasShift")
            else CreatorsAuto.saved(context).let { AutoLogin.fillScript("CanvasShift", it?.first.orEmpty(), it?.second.orEmpty()) }
        val early = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
        val sites = setOf("https://*.creatorspro.com", "https://creatorspro.com")
        if (early) {
            keep?.let { WebViewCompat.addDocumentStartJavaScript(view, it, sites) }
            WebViewCompat.addDocumentStartJavaScript(view, script, sites)
            WebViewCompat.addDocumentStartJavaScript(view, auto, sites)
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest): android.webkit.WebResourceResponse? {
                ShiftStore.seen(request.url.toString())
                return null
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                if (!early) { keep?.let { view.evaluateJavascript(it, null) }; view.evaluateJavascript(script, null) }
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (!early) { view.evaluateJavascript(script, null); view.evaluateJavascript(auto, null) }
                ShiftStore.visited(url)
                onPage(url)
            }

            // App web a pagina unica: la timeline si apre senza ricaricare.
            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                ShiftStore.visited(url)
                onPage(url)
            }
        }
    }

    /** Legge il testo visibile della pagina aperta (per il file dei dati letti), poi [then] sul thread principale. */
    fun readText(view: WebView, then: () -> Unit) =
        view.evaluateJavascript("(function(){try{return document.body?document.body.innerText:''}catch(e){return ''}})()") { raw ->
            // evaluateJavascript restituisce la stringa in JSON: si toglie l'involucro.
            ShiftStore.pageText(runCatching { org.json.JSONArray("[$raw]").optString(0) }.getOrDefault(raw.orEmpty()))
            then()
        }

    fun isLoginPage(url: String?) = url != null && Regex("(?i)/(login|signin|sign-in|auth|register)").containsMatchIn(url)

    /**
     * Scaduto solo se la rilettura non ha portato niente E il sito l'ha detto (pagina d'accesso o un
     * 401 durante questa rilettura). Un 401 da solo non basta: spesso è il token breve che la pagina
     * rinnova da sola un attimo dopo, e prima si dichiarava scaduto un accesso ancora buono.
     */
    internal fun isExpired(gotData: Boolean, onLogin: Boolean, refused: Boolean) = !gotData && (onLogin || refused)

    /** Rilettura nascosta: riapre la timeline con la sessione già fatta. False se non è arrivato niente. */
    /** Le letture vivono qui, non in chi le chiede: uscire da una pagina o un giro sostituito non le tronca più. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile private var running: Deferred<Boolean>? = null

    /**
     * Rilegge turni e busta paga. Chi chiama mentre una lettura è già in corso aspetta quella. La lettura gira in
     * un ambito suo: il 2026-11-21 le letture partite da Home/Calendario si interrompevano quando cambiavi pagina,
     * dopo la timeline e prima della busta paga, e il venduto restava fermo.
     */
    suspend fun refresh(context: Context): Boolean {
        val app = context.applicationContext
        ShiftStore.init(app)
        if (!ShiftStore.linked.value) return false
        val job = synchronized(this) {
            running?.takeIf { it.isActive }?.also { ShiftStore.noteRead("già in corso: aspetto quella") }
                ?: scope.async { read(app) }.also { running = it }
        }
        return job.await()
    }

    private suspend fun read(context: Context): Boolean {
        ShiftStore.noteRead("avvio" + if (ShiftStore.expired.value) " (segnato scaduto)" else "")
        ShiftStore.setRefreshing(true)
        val before = ShiftStore.readAt.value
        val payBefore = ShiftStore.payReadAt.value
        val asked = System.currentTimeMillis()
        // Con email e password salvate, la pagina d'accesso non è la fine: la si compila e si aspetta.
        val canRelogin = CreatorsAuto.hasSaved(context)
        CreatorsAuto.begin()
        var outcome = "interrotta"
        try {
            withContext(Dispatchers.Main) {
                val view = WebView(context)
                com.platinum20.dashboard.sim.WindTreLink.sizeLikeScreen(view, context)
                var lastUrl: String? = null
                prepare(view, context) { lastUrl = it }
                // Nessuno la guarda: niente immagini da scaricare (meno rete e batteria a ogni giro).
                view.settings.blockNetworkImage = true
                view.loadUrl(ShiftStore.timelineUrl ?: HOME)
                withTimeoutOrNull(READ_MS) {
                    while (ShiftStore.readAt.value == before && (canRelogin || !isLoginPage(lastUrl))) delay(400)
                    // La pagina ha letto la sua creator: ora tutte le altre e la busta paga, con la stessa sessione.
                    if (ShiftStore.readAt.value != before) {
                        delay(1_500)
                        val pulledAt = System.currentTimeMillis()
                        pull(view)
                        while (pullEndedAt < pulledAt) delay(400)
                        delay(1_500)
                    }
                }
                val got = ShiftStore.readAt.value != before
                val paid = ShiftStore.payReadAt.value != payBefore
                val relogged = canRelogin && CreatorsAuto.loginSeenAt >= asked
                outcome = (if (relogged) "rientrato da solo, " else "") + if (got) "letto" + if (paid) " con la busta paga" else " (busta paga no)"
                    else if (isLoginPage(lastUrl ?: view.url)) "pagina d'accesso" else "niente in ${READ_MS / 1000} s"
                if (isExpired(got, isLoginPage(lastUrl ?: view.url) || CreatorsAuto.loginSeenAt >= asked, ShiftStore.refusedAt >= asked)) ShiftStore.setExpired(true)
                if (got) CreatorsSession.save(context)
                CookieManager.getInstance().flush()
                view.stopLoading()
                view.destroy()
            }
        } catch (e: Throwable) {
            outcome = "errore: " + (e.javaClass.simpleName.ifEmpty { "?" }) + (e.message?.take(80)?.let { " $it" } ?: "")
            throw e
        } finally {
            ShiftStore.noteRead(outcome)
            ShiftStore.setRefreshing(false)
        }
        return ShiftStore.readAt.value > before
    }

    fun forget(context: Context) {
        val cookies = CookieManager.getInstance()
        listOf("https://creatorspro.com", "https://app.creatorspro.com", "https://www.creatorspro.com").forEach { url ->
            cookies.getCookie(url)?.split(';')?.map { it.substringBefore('=').trim() }?.filter { it.isNotEmpty() }?.forEach { name ->
                cookies.setCookie(url, "$name=; Max-Age=0")
                cookies.setCookie(url, "$name=; Max-Age=0; Domain=.creatorspro.com; Path=/")
            }
        }
        cookies.flush()
        runCatching {
            android.webkit.WebStorage.getInstance().deleteOrigin("https://creatorspro.com")
            android.webkit.WebStorage.getInstance().deleteOrigin("https://app.creatorspro.com")
        }
        CreatorsSession.clear(context)
        CreatorsAuto.clear(context)
        ShiftStore.unlink()
    }
}
