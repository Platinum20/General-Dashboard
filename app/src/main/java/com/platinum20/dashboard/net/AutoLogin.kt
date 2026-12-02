package com.platinum20.dashboard.net

import android.content.Context
import com.platinum20.dashboard.security.Vault
import org.json.JSONObject

/**
 * L'accesso che si rifà da solo (Antonio, 2026-11-24: "mantenerlo sempre, sempre"). I siti (WindTre,
 * Creators Pro) chiudono la sessione dopo un po': prima toccava rientrare a mano. Ora, nella schermata
 * d'accesso visibile, Canvas tiene da parte utente e password mentre li scrivi e li salva cifrati col
 * Keystore ([Vault]) solo dopo una lettura riuscita (così una password sbagliata non resta). Nella
 * rilettura nascosta, se il sito mostra il modulo d'accesso, lo compila e lo invia da solo.
 * L'accesso con Google non si può compilare: lì resta "Rientra".
 */
open class AutoLogin(
    private val prefsName: String,
    /**
     * Ogni quanto al massimo la rilettura nascosta può rifare l'accesso da sola (0 = sempre). WindTre manda
     * una mail col codice a ogni accesso: rifarlo a ogni lettura riempiva la posta di notifiche (2026-12-02).
     */
    private val loginEveryMs: Long = 0L,
) {
    @Volatile private var pendingUser: String? = null
    @Volatile private var pendingPass: String? = null
    /** Quante volte la rilettura in corso ha già inviato il modulo: oltre [MAX_TRIES] si smette (password cambiata). */
    @Volatile private var tries = 0
    /** L'ultima volta che una pagina ha mostrato il modulo d'accesso. */
    @Volatile var loginSeenAt = 0L
        private set

    /** Dal modulo visibile, mentre scrivi (qualsiasi thread). Vuoto = quel campo non c'era in questa pagina. */
    fun typed(user: String, pass: String) {
        if (user.isNotBlank()) pendingUser = user.trim()
        if (pass.isNotEmpty()) pendingPass = pass
    }

    /** Lettura riuscita: quello scritto era giusto, si salva. */
    fun confirm(context: Context) {
        val user = pendingUser
        val old = saved(context)
        // Senza password (WindTre: e-mail e codice per mail) basta l'utente.
        val pass = pendingPass ?: old?.second.orEmpty()
        val keepUser = user ?: old?.first ?: return
        if (old == keepUser to pass) return
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        Vault.put(prefs.edit(), KEY, JSONObject().put("u", keepUser).put("p", pass).toString()).apply()
        pendingPass = null
    }

    fun saved(context: Context): Pair<String, String>? {
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val json = runCatching { JSONObject(Vault.read(prefs, KEY) ?: return null) }.getOrNull() ?: return null
        val u = json.optString("u"); val p = json.optString("p")
        return if (usable(u, p)) u to p else null
    }

    fun hasSaved(context: Context) = saved(context) != null

    fun clear(context: Context) {
        pendingUser = null; pendingPass = null
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    /** Con l'accesso scaduto: si può riprovare a rientrare da soli? Solo con i dati salvati e non più di ogni [RETRY_EXPIRED_MS]. */
    fun mayRetryExpired(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        if (!hasSaved(context)) return false
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        if (!retryDue(prefs.getLong(KEY_RETRY, 0L), now)) return false
        // Prima della prossima finestra d'accesso aprire la pagina non serve: non rientrerebbe comunque.
        if (!loginDue(prefs.getLong(KEY_AUTO, 0L), now, loginEveryMs)) return false
        prefs.edit().putLong(KEY_RETRY, now).apply()
        return true
    }

    /** Quando è partita la rilettura in corso. */
    @Volatile var startedAt = 0L
        private set
    /** Se c'erano dati salvati all'inizio della rilettura (per il registro, senza rileggere il Vault). */
    @Volatile var hasSavedCached = false
        private set

    /** All'inizio di ogni rilettura nascosta (o accesso visibile). */
    fun begin(context: Context? = null) {
        startedAt = System.currentTimeMillis()
        context?.let { hasSavedCached = hasSaved(it); prefsCtx = it.applicationContext }
        tries = 0; code = null; codeAskedAt = 0L; heldBack = false
    }

    /** Il modulo d'accesso è sulla pagina. */
    fun seen() { loginSeenAt = System.currentTimeMillis() }

    /** Il codice di conferma trovato nella posta, per la pagina che lo chiede ([codeScript]). */
    @Volatile var code: String? = null
    /** Da quando la pagina chiede il codice (0 = non lo chiede): le mail più vecchie non valgono. */
    @Volatile var codeAskedAt = 0L
        private set

    /** Il modulo d'accesso è stato inviato in questa rilettura (solo allora un codice per mail ha senso). */
    val submitted: Boolean get() = tries > 0

    /**
     * La pagina chiede il codice: true solo la prima volta, per far partire una sola ricerca nella posta.
     * [allowed] = Canvas ha appena inviato il modulo o sei tu nell'accesso: un campo "codice" qualsiasi
     * dell'area clienti non fa partire niente (batteria).
     */
    fun codeSeen(allowed: Boolean = true): Boolean {
        if (!allowed || codeAskedAt != 0L) return false
        codeAskedAt = System.currentTimeMillis()
        return true
    }

    @Volatile private var prefsCtx: Context? = null
    /** In questa rilettura l'accesso da solo è stato tenuto fermo perché fatto da poco ([loginEveryMs]). */
    @Volatile var heldBack = false
        private set

    /**
     * La pagina chiede se può inviare il modulo ancora una volta. Il primo invio di una rilettura conta
     * come un accesso da solo: se l'ultimo è più recente di [loginEveryMs] non si invia niente (niente mail).
     */
    fun mayFill(now: Long = System.currentTimeMillis()): Boolean {
        if (!tryAgain(tries)) return false
        if (tries == 0 && loginEveryMs > 0) {
            val prefs = prefsCtx?.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            if (prefs != null) {
                if (!loginDue(prefs.getLong(KEY_AUTO, 0L), now, loginEveryMs)) { heldBack = true; return false }
                prefs.edit().putLong(KEY_AUTO, now).apply()
            }
        }
        tries++
        return true
    }

    companion object {
        private const val KEY = "login"
        const val MAX_TRIES = 3
        /** Fra un invio del modulo e il prossimo: la pagina ha il tempo di passare al codice. */
        const val SEND_GAP_MS = 12_000L
        /** Con l'accesso scaduto e i dati salvati, ogni quanto si riprova da soli (ogni tentativo = una mail col codice). */
        const val RETRY_EXPIRED_MS = 6 * 60 * 60 * 1000L
        private const val KEY_RETRY = "retryAt"
        private const val KEY_AUTO = "autoLoginAt"

        /** È passato abbastanza dall'ultimo accesso fatto da solo? (0 = nessun limite.) */
        internal fun loginDue(lastLogin: Long, now: Long, every: Long) = every <= 0 || lastLogin <= 0L || now - lastLogin >= every || now < lastLogin

        /** È ora di riprovare da soli un accesso scaduto? */
        internal fun retryDue(lastTry: Long, now: Long, every: Long = RETRY_EXPIRED_MS) = now - lastTry >= every

        /** Basta l'utente: ci sono accessi senza password (WindTre: e-mail, poi il codice per mail). */
        internal fun usable(user: String?, pass: String?) = !user.isNullOrBlank()
        internal fun tryAgain(done: Int) = done < MAX_TRIES

        /** Pezzi JS comuni: campo visibile, campo utente (quello prima della password). */
        private const val FIELDS = """
            // Anche senza misure (la WebView nascosta può non avere dimensioni): basta che la pagina lo disegni.
            function vis(e) {
              if (!e || e.disabled || e.readOnly) return false;
              if (e.offsetWidth > 0 || e.offsetHeight > 0) return true;
              try { var st = getComputedStyle(e); return e.getClientRects().length > 0 && st.visibility !== 'hidden' && st.display !== 'none'; } catch (x) { return false; }
            }
            function all(q) { return [].slice.call(document.querySelectorAll(q)).filter(vis); }
            function hinted(e) { return /user|mail|login|phone|tel|cell|numero|msisdn|account|utente/i.test([e.name, e.id, e.autocomplete, e.type, e.placeholder].join(' ')); }
            function pass() { return all('input[type=password]')[0] || null; }
            function user(p) {
              var ins = all('input').filter(function (e) { return /^(text|email|tel|)$/i.test(e.type || ''); });
              if (p) {
                var before = ins.filter(function (e) { return e.compareDocumentPosition(p) & 4; });
                return before[before.length - 1] || null;
              }
              return ins.filter(hinted)[0] || null;
            }
        """

        /** Scrivere in un campo come se lo facessi tu (anche per React/Angular) e premere il tasto giusto. */
        private const val PUT = """
              function put(e, v) {
                try {
                  e.focus();
                  var d = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value');
                  d.set.call(e, v);
                  e.dispatchEvent(new Event('input', { bubbles: true }));
                  e.dispatchEvent(new Event('change', { bubbles: true }));
                  e.dispatchEvent(new Event('blur', { bubbles: true }));
                } catch (x) { e.value = v; }
              }
              function send(e) {
                var scope = e.form || document;
                var bs = [].slice.call(scope.querySelectorAll('button, input[type=submit], [role=button]')).filter(vis);
                // Il più corto fra quelli giusti: "ACCEDI", non "ACCEDI CON IL TUO NUMERO".
                var b = bs.filter(function (b) { return /accedi|entra|login|log in|continua|avanti|prosegui|sign in|next|conferma|verifica/i.test(b.innerText || b.value || ''); })
                  .sort(function (x, y) { return (x.innerText || x.value || '').trim().length - (y.innerText || y.value || '').trim().length; })[0]
                  || bs.filter(function (b) { return b.type === 'submit' && (b.innerText || b.value || '').trim(); })[0];
                if (b) b.click();
                else if (e.form && e.form.requestSubmit) e.form.requestSubmit();
                else e.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', keyCode: 13, bubbles: true }));
              }
        """

        /** Il campo (o le caselline, una per cifra) del codice di conferma; mai su una pagina con la password. */
        private const val CODE_FIELDS = """
            function codeFields() {
              if (pass()) return [];
              var ins = all('input').filter(function (e) { return !/^(password|hidden|checkbox|radio|submit|button)$/i.test(e.type || ''); });
              var one = ins.filter(function (e) { return e.maxLength === 1; });
              if (one.length >= 4) return one;
              var c = ins.filter(function (e) {
                return e.autocomplete === 'one-time-code' || /otp|codice|code|verific|pin/i.test([e.name, e.id, e.placeholder, e.getAttribute('aria-label')].join(' '));
              });
              return c.length ? [c[0]] : [];
            }
        """

        /**
         * Il codice di conferma mandato per mail: quando la pagina lo chiede, Canvas lo cerca nella posta
         * ([bridge].codeSeen) e appena c'è ([bridge].code) lo scrive e conferma. Solo cifre, quindi niente da quotare.
         */
        fun codeScript(bridge: String): String = """
            (function () {
              if (window.__cvCode) return; window.__cvCode = true;
              $FIELDS
              $CODE_FIELDS
              $PUT
              setInterval(function () {
                try {
                  var f = codeFields();
                  if (!f.length || f.some(function (e) { return e.value; })) return;
                  $bridge.codeSeen();
                  var c = String($bridge.code() || '');
                  if (!/^\d{4,8}$/.test(c)) return;
                  if (f.length > 1) f.forEach(function (e, i) { put(e, c.charAt(i)); }); else put(f[0], c);
                  setTimeout(function () { send(f[f.length - 1]); }, 400);
                } catch (e) {}
              }, 1500);
            })();
        """.trimIndent()

        /** Nella schermata d'accesso visibile: passa a Canvas quello che scrivi (solo lì, mai altrove). */
        fun captureScript(bridge: String): String = """
            (function () {
              if (window.__cvCred) return; window.__cvCred = true;
              $FIELDS
              function grab() {
                try {
                  var p = pass(), u = user(p);
                  var uv = u && (p || hinted(u)) ? u.value : '', pv = p ? p.value : '';
                  // Il codice per mail non è l'utente (campo tel/numero con sole cifre).
                  if (/^\d{4,8}$/.test(uv) && !p) uv = '';
                  if (uv || pv) $bridge.typed(uv, pv);
                } catch (e) {}
              }
              ['input', 'change', 'submit', 'click'].forEach(function (t) { document.addEventListener(t, grab, true); });
              document.addEventListener('keydown', function (e) { if (e.key === 'Enter') grab(); }, true);
            })();
        """.trimIndent()

        /**
         * Nella rilettura nascosta: se compare il modulo lo compila (anche in due passi, prima utente poi
         * password) e lo invia. Senza dati salvati (vuoti) dice solo che il modulo c'è. I valori entrano come stringhe JS quotate ([JSONObject.quote]), mai come codice.
         * Dopo un invio aspetta [SEND_GAP_MS] prima di riprovare (la pagina cambia con calma: prima mandava tre
         * codici di fila). L'e-mail già scritta dal sito ("bentornato") si invia così com'è; una pagina d'accesso
         * con solo "Continua" si preme. Ogni pagina nuova finisce nel registro come forma (tipi di campo e
         * pulsanti, mai i valori), via [bridge].page: dice dove si ferma l'accesso da solo.
         */
        fun fillScript(bridge: String, user: String, pass: String): String = """
            (function (U, P) {
              if (window.__cvFill) return; window.__cvFill = true;
              $FIELDS
              $CODE_FIELDS
              $PUT
              var last = 0, told = {};
              function onLogin() { return /login|accedi|signin|\/auth/i.test(location.pathname + location.hash); }
              function label(b) { return String(b.innerText || b.value || b.getAttribute('aria-label') || '').replace(/\s+/g, ' ').trim(); }
              // L'unico pulsante per andare avanti (mai "con il tuo numero", Google, registrati…).
              function goOn() {
                var bs = all('button, input[type=submit], [role=button]').filter(function (b) {
                  var t = label(b);
                  return /^(continua|accedi|avanti|prosegui|entra|login|log in|sign in)$/i.test(t);
                });
                return bs.length === 1 ? bs[0] : null;
              }
              function tell(kind) {
                try {
                  var key = location.pathname + '|' + kind;
                  if (told[key]) return; told[key] = 1;
                  var ins = [].slice.call(document.querySelectorAll('input')).filter(function (e) { return !/^(hidden)$/i.test(e.type || ''); });
                  var f = ins.map(function (e) {
                    return (e.type || 'text') + (hinted(e) ? '*' : '') + (vis(e) ? '' : '(nascosto)') + (e.value ? '(pieno)' : '');
                  }).slice(0, 6).join(' ');
                  var b = all('button, input[type=submit], [role=button]').map(label).filter(function (t) { return t && t.length < 40 && !/@|\d{4}/.test(t); }).slice(0, 5).join(' / ');
                  $bridge.page(location.origin + location.pathname, kind + ' · campi: ' + (f || 'nessuno') + ' · pulsanti: ' + (b || 'nessuno'));
                } catch (e) {}
              }
              function step() {
                try {
                  // La pagina del codice la compila codeScript, non qui (anche se l'e-mail è ancora lì sopra:
                  // premere di nuovo "Accedi" senza codice farebbe solo un errore o una mail in più).
                  var cf = codeFields();
                  if (cf.length) { tell('codice'); return; }
                  if (Date.now() - last < $SEND_GAP_MS) return;
                  if (!onLogin()) tell('pagina');
                  var p = pass(), u = user(p);
                  var go = !p && !(u && hinted(u)) && onLogin() ? goOn() : null;
                  if (!p && !(u && hinted(u)) && !go) { if (onLogin()) tell('niente da compilare'); return; }
                  $bridge.loginSeen();
                  tell('modulo');
                  if (!U) return;
                  if (p && (p.value || !P)) return;
                  // Senza password (e-mail e codice) solo sulla pagina d'accesso: mai un campo qualsiasi dell'area clienti.
                  if (!p && !onLogin()) return;
                  if (!$bridge.mayFill()) return;
                  last = Date.now();
                  if (go) { go.click(); return; }
                  if (u && !u.value) put(u, U);
                  if (p) put(p, P);
                  setTimeout(function () { send(p || u); }, 400);
                } catch (e) {}
              }
              setInterval(step, 1500);
            })(${JSONObject.quote(user)}, ${JSONObject.quote(pass)});
        """.trimIndent()
    }
}
