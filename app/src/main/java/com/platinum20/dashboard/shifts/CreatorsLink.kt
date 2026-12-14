package com.platinum20.dashboard.shifts

import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.platinum20.dashboard.net.SiteLogin
import kotlinx.coroutines.delay

/**
 * Il collegamento con Creators Pro, dove l'agenzia mette i turni. Nessuna API per i turni: Canvas
 * apre il sito (visibile solo per l'accesso, poi nascosto sulla timeline) e legge le risposte che la
 * pagina riceve. Accesso, sessione e riletture sono quelli di tutti ([SiteLogin]): qui solo cosa si legge.
 * Con email e password l'accesso si rifà da solo; con Google no (resta "Rientra").
 */
object CreatorsLink : SiteLogin(
    name = "Creators Pro",
    home = "https://app.creatorspro.com/",
    hosts = listOf("https://app.creatorspro.com", "https://api.creatorspro.com", "https://creatorspro.com", "https://www.creatorspro.com"),
    domain = "creatorspro.com",
    sessionPrefs = "shifts_session",
    loginPrefs = "shifts_login",
) {
    /** La timeline è un'app web: il tempo per caricare i turni della settimana (e per tutte le creator dopo). */
    override val readMs = 60_000L
    override val reloginMs = 60_000L
    /** Il turno in corso rilegge ogni 5 minuti: sotto i 4 è una raffica (Home riaperta, card che torna). */
    override val autoGapMs = 4 * 60 * 1000L

    /** Intercetta fetch e XMLHttpRequest della pagina e passa a Canvas le risposte JSON (anche da altri domini: l'API può stare altrove). */
    override val hookScript = """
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
    """.trimIndent()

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
    }

    override val bridgeName = "CanvasShift"
    override val bridge: Any = Bridge

    @Volatile private var payBefore = 0L

    override fun initStore(context: Context) = ShiftStore.init(context)
    override fun linked() = ShiftStore.linked.value
    override fun expired() = ShiftStore.expired.value
    override fun setExpired(value: Boolean) = ShiftStore.setExpired(value)
    override fun setRefreshing(value: Boolean) = ShiftStore.setRefreshing(value)
    override fun dataAt() = ShiftStore.readAt.value
    override fun log(line: String) = ShiftStore.noteRead(line)
    override fun unlinkStore() = ShiftStore.unlink()
    override fun startUrl() = ShiftStore.timelineUrl ?: home
    override fun beforeRead() { payBefore = ShiftStore.payReadAt.value }
    override fun readNote() = if (ShiftStore.payReadAt.value != payBefore) " con la busta paga" else " (busta paga no)"
    override fun onRequest(url: String) = ShiftStore.seen(url)
    override fun onUrl(url: String) = ShiftStore.visited(url)
    /** Un 401 da solo non basta (token breve rinnovato dalla pagina): conta solo se non è arrivato niente. */
    override fun refusedSince(at: Long) = ShiftStore.refusedAt >= at

    /** La pagina ha letto la sua creator: ora tutte le altre e la busta paga, con la stessa sessione. */
    override suspend fun afterData(view: WebView) {
        delay(1_500)
        val pulledAt = System.currentTimeMillis()
        pull(view)
        while (pullEndedAt < pulledAt) delay(400)
        delay(1_500)
    }

    /** Legge il testo visibile della pagina aperta (per il file dei dati letti), poi [then] sul thread principale. */
    fun readText(view: WebView, then: () -> Unit) =
        view.evaluateJavascript("(function(){try{return document.body?document.body.innerText:''}catch(e){return ''}})()") { raw ->
            // evaluateJavascript restituisce la stringa in JSON: si toglie l'involucro.
            ShiftStore.pageText(runCatching { org.json.JSONArray("[$raw]").optString(0) }.getOrDefault(raw.orEmpty()))
            then()
        }

}
