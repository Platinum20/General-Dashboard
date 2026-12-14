package com.platinum20.dashboard.sim

import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.platinum20.dashboard.net.SiteLogin
import kotlinx.coroutines.delay

/**
 * Il collegamento con l'area clienti WindTre. Non c'è un'API pubblica: Canvas apre l'area clienti
 * (visibile solo per l'accesso, poi nascosta) e legge le risposte che la pagina stessa riceve dal
 * server di WindTre, più il testo della pagina. Accesso, sessione e riletture sono quelli di tutti ([SiteLogin]):
 * qui solo cosa si legge. L'accesso è e-mail + codice per mail: rifarlo da soli al massimo ogni 12 ore,
 * perché ogni accesso manda una mail ad Antonio (2026-12-02). Fra un accesso e l'altro si riusa la sessione
 * salvata; se è già finita resta il dato vecchio con "Rientra".
 */
object WindTreLink : SiteLogin(
    name = "WindTre",
    home = "https://ac.windtre.it/",
    hosts = listOf("https://ac.windtre.it", "https://www.windtre.it", "https://apigw.windtre.it", "https://login.windtre.it"),
    domain = "windtre.it",
    sessionPrefs = "sim",
    loginPrefs = "sim_login",
    loginEveryMs = 12 * 60 * 60 * 1000L,
) {
    /** Il tempo lasciato all'area clienti per caricare i contatori (è un'app web pesante). */
    override val readMs = 25_000L
    /** Se nel frattempo ha dovuto rifare l'accesso: altro tempo per entrare, aspettare il codice e caricare. */
    override val reloginMs = 90_000L
    /** Fra due riletture partite da sole: decine al minuto facevano scattare l'anti-robot di WindTre (2026-12-07). */
    override val autoGapMs = 20 * 60 * 1000L
    override val logPages = true

    /** Intercetta fetch e XMLHttpRequest della pagina e passa a Canvas le risposte JSON di WindTre. */
    override val hookScript = """
        (function () {
          if (window.__canvasSim) return; window.__canvasSim = true;
          function mine(u) { u = String(u || ''); return u.indexOf('://') < 0 || /windtre\.it/.test(u); }
          function send(u, t) {
            try { if (t && t.length < 2000000 && /^\s*[\[{]/.test(t)) CanvasSim.capture(String(u), t); } catch (e) {}
          }
          var f = window.fetch;
          if (f) window.fetch = function () {
            var a = arguments;
            return f.apply(this, a).then(function (r) {
              try { var u = r.url || (a[0] && a[0].url) || a[0]; if (mine(u)) r.clone().text().then(function (t) { send(u, t); }); } catch (e) {}
              return r;
            });
          };
          var open = XMLHttpRequest.prototype.open, sendX = XMLHttpRequest.prototype.send;
          XMLHttpRequest.prototype.open = function (m, u) { this.__u = u; return open.apply(this, arguments); };
          XMLHttpRequest.prototype.send = function () {
            var x = this;
            x.addEventListener('load', function () {
              try {
                var u = x.responseURL || x.__u;
                if (!mine(u)) return;
                if (x.responseType === '' || x.responseType === 'text') send(u, x.responseText);
                else if (x.responseType === 'json') send(u, JSON.stringify(x.response));
              } catch (e) {}
            });
            return sendX.apply(this, arguments);
          };
        })();
    """.trimIndent()

    private const val READ_TEXT = "(function(){try{CanvasSim.text(document.body?document.body.innerText:'')}catch(e){}})()"

    private object Bridge {
        @JavascriptInterface
        fun capture(url: String, body: String) = SimStore.capture(url, body)

        @JavascriptInterface
        fun text(text: String) = SimStore.pageText(text)
    }

    override val bridgeName = "CanvasSim"
    override val bridge: Any = Bridge
    override val mailCode: (suspend (Context, Long) -> String?) = { context, since -> WindTreCode.await(context, since) }

    override fun initStore(context: Context) = SimStore.init(context)
    override fun linked() = SimStore.linked.value
    override fun expired() = SimStore.expired.value
    override fun setExpired(value: Boolean) = SimStore.setExpired(value)
    override fun setRefreshing(value: Boolean) = SimStore.setRefreshing(value)
    override fun dataAt() = SimStore.status.value?.at ?: 0L
    override fun log(line: String) = SimStore.note(line)
    override fun unlinkStore() = SimStore.unlink()
    override fun beforeRead() = SimStore.beginSession()
    // Solo l'indirizzo delle chiamate WindTre, per il file dei dati letti.
    override fun onRequest(url: String) { if (host(url).endsWith("windtre.it")) SimStore.seen(url) }

    override suspend fun afterRead(view: WebView) {
        readText(view)
        delay(800)
    }

    /** Legge il testo visibile della pagina (dopo che i contatori sono apparsi). */
    fun readText(view: WebView) = view.evaluateJavascript(READ_TEXT, null)
}
