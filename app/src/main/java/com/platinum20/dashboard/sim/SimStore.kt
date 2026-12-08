package com.platinum20.dashboard.sim

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import com.platinum20.dashboard.work.KeepAliveWorker
import java.io.File

/**
 * Il contatore WindTre: l'ultimo stato letto, se l'account è collegato, e le risposte catturate
 * dall'area clienti. Le risposte restano solo sul telefono (servono a correggere la lettura se
 * WindTre cambia formato) e quelle di accesso non si salvano mai.
 */
object SimStore {
    private const val PREFS = "sim"
    private const val KEY_STATUS = "status"
    private const val KEY_LINKED = "linked"
    private const val KEY_FORMAT = "format"
    private const val KEY_HISTORY = "history"
    private const val KEY_EXPIRED = "expired"
    private const val KEY_STEPS = "steps"
    private const val KEY_AUTO_READ = "autoReadAt"
    private const val KEY_BLOCKED = "blockedUntil"
    private const val FORMAT = 2
    private const val CAPTURES = "windtre-captures.json"
    private const val MAX_CAPTURES = 40
    /** Più spesso non serve: i contatori di WindTre stessi si aggiornano con qualche ora di ritardo. */
    const val STALE_MS = 60 * 60 * 1000L
    /**
     * Con l'app chiusa si rilegge ogni 3 ore, non più ogni mezz'ora per tenere viva la sessione: ora se
     * scade Canvas rientra da sola, e una pagina nascosta ogni mezz'ora pesava sulla batteria (Antonio, 2026-11-24).
     */
    const val KEEP_MS = 3 * STALE_MS - 5 * 60 * 1000L

    private var appContext: Context? = null
    private val _status = MutableStateFlow<SimStatus?>(null)
    val status: StateFlow<SimStatus?> = _status.asStateFlow()
    private val _linked = MutableStateFlow(false)
    val linked: StateFlow<Boolean> = _linked.asStateFlow()
    /** Il sito ci ha buttati fuori e non si è riusciti a rientrare da soli: serve "Rientra". */
    private val _expired = MutableStateFlow(false)
    val expired: StateFlow<Boolean> = _expired.asStateFlow()
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    /** Una lettura dei giga al giorno per qualche settimana: serve a dire se bastano fino al rinnovo. */
    private val _history = MutableStateFlow<List<SimReading>>(emptyList())
    val history: StateFlow<List<SimReading>> = _history.asStateFlow()

    /** Quello letto nel giro in corso (accesso o aggiornamento), non ancora confermato. */
    @Volatile
    private var session: SimStatus? = null
    private val captures = ArrayDeque<JSONObject>()
    private val requests = LinkedHashSet<String>()
    private var lastText = ""
    /** I passaggi delle ultime riletture e accessi (senza dati personali): dicono dove si ferma l'accesso da solo. */
    private val steps = ArrayDeque<String>()
    private val stepTime = java.time.format.DateTimeFormatter.ofPattern("d/M HH:mm:ss")

    /** Un passaggio nel registro (qualsiasi thread). */
    fun note(step: String) {
        val line = java.time.LocalDateTime.now().format(stepTime) + " " + step
        val all = synchronized(this) {
            steps.addLast(line)
            while (steps.size > 80) steps.removeFirst()
            steps.joinToString("\n")
        }
        // Sul telefono, così resta anche se Android chiude Canvas dopo la rilettura nascosta.
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY_STEPS, all)?.apply()
    }

    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _linked.value = prefs.getBoolean(KEY_LINKED, false)
        _expired.value = prefs.getBoolean(KEY_EXPIRED, false)
        prefs.getString(KEY_STEPS, null)?.split('\n')?.filter { it.isNotBlank() }?.let { synchronized(this) { steps.addAll(it) } }
        // Fino alla 1.288 si leggevano anche i testi di configurazione di WindTre: quei numeri erano sbagliati.
        if (prefs.getInt(KEY_FORMAT, 1) < FORMAT) {
            prefs.edit().remove(KEY_STATUS).putInt(KEY_FORMAT, FORMAT).apply()
            File(app.filesDir, CAPTURES).delete()
        }
        _status.value = prefs.getString(KEY_STATUS, null)?.let { runCatching { SimStatus.fromJson(JSONObject(it)) }.getOrNull() }
        _history.value = SimUsage.fromJson(prefs.getString(KEY_HISTORY, null))
        runCatching {
            val arr = JSONArray(File(app.filesDir, CAPTURES).readText())
            for (i in 0 until arr.length()) captures.addLast(arr.getJSONObject(i))
        }
    }

    fun isStale(now: Long = System.currentTimeMillis(), within: Long = STALE_MS): Boolean = (status.value?.at ?: 0) < now - within

    /** Una risposta JSON dell'area clienti (chiamato dalla pagina, su un thread qualsiasi). */
    fun capture(url: String, body: String) {
        if (WindTreParse.isPrivate(url) || WindTreParse.isConfiguration(url)) return
        // Si tiene ogni risposta, anche quelle che non si capiscono ancora: servono a imparare il formato.
        val parsed = WindTreParse.fromJson(body)
        synchronized(this) {
            if (parsed != null) session = parsed.orElse(session)
            captures.removeAll { it.optString("url") == url.substringBefore('?') }
            captures.addLast(JSONObject().put("url", url.substringBefore('?')).put("at", System.currentTimeMillis()).put("body", body.take(100_000)))
            while (captures.size > MAX_CAPTURES) captures.removeFirst()
        }
        if (parsed != null) commit() else saveCaptures()
    }

    /** Gli indirizzi chiamati dalla pagina (senza parametri): dicono dove stanno i contatori. */
    fun seen(url: String) {
        val clean = url.substringBefore('?')
        if (WindTreParse.isPrivate(clean)) return
        synchronized(this) {
            if (clean in requests) return
            requests += clean
            if (requests.size > 200) requests.remove(requests.first())
        }
    }

    /** Il testo visibile della pagina: riempie solo quello che il JSON non ha detto. */
    fun pageText(text: String) {
        synchronized(this) { lastText = text.take(20_000) }
        saveCaptures()
        val parsed = WindTreParse.fromText(text) ?: return
        synchronized(this) { session = (session ?: SimStatus()).orElse(parsed) }
        commit()
    }

    fun beginSession() {
        session = null
    }

    /** Salva subito quello che si è capito: la card si aggiorna mentre la pagina carica ancora. */
    private fun commit() {
        val found = session?.takeIf { it.hasAny } ?: return
        val merged = found.orElse(_status.value).copy(at = System.currentTimeMillis())
        _status.value = merged
        if (!_linked.value) setLinked(true)
        if (_expired.value) setExpired(false)
        if (blockedUntil() > 0L) setBlockedUntil(0L)
        val app = appContext ?: return
        val edit = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_STATUS, merged.toJson().toString())
        merged.data?.takeIf { !it.unlimited }?.let {
            _history.value = SimUsage.record(_history.value, SimReading(merged.at, it.left))
            edit.putString(KEY_HISTORY, SimUsage.toJson(_history.value))
        }
        edit.apply()
        // Lettura riuscita = sessione buona: se ne tiene la copia per la prossima WebView.
        WindTreSession.save(app)
        // E utente e password scritti nell'accesso: erano giusti.
        WindTreAuto.confirm(app)
        saveCaptures()
        runCatching { com.platinum20.dashboard.widget.Widgets.refresh(app, com.platinum20.dashboard.widget.SimWidget::class.java) }
    }

    private fun saveCaptures() {
        val app = appContext ?: return
        val snapshot = synchronized(this) { JSONArray(captures.toList()).toString() }
        runCatching { File(app.filesDir, CAPTURES).writeText(snapshot) }
    }

    fun setLinked(value: Boolean) {
        _linked.value = value
        appContext?.let { app ->
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_LINKED, value).apply()
            runCatching { KeepAliveWorker.update(app) }
        }
    }

    fun setExpired(value: Boolean) {
        _expired.value = value
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putBoolean(KEY_EXPIRED, value)?.apply()
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    /** Quando è partita l'ultima rilettura da sola. */
    fun lastAutoRead(): Long = prefs()?.getLong(KEY_AUTO_READ, 0L) ?: 0L
    fun setLastAutoRead(at: Long) { prefs()?.edit()?.putLong(KEY_AUTO_READ, at)?.apply() }
    /** Fino a quando niente riletture da sola (controllo anti-robot di WindTre). */
    fun blockedUntil(): Long = prefs()?.getLong(KEY_BLOCKED, 0L) ?: 0L
    fun setBlockedUntil(at: Long) { prefs()?.edit()?.putLong(KEY_BLOCKED, at)?.apply() }

    fun setRefreshing(value: Boolean) {
        _refreshing.value = value
    }

    /** Scollega: via stato e risposte salvate (i cookie di WindTre li toglie [WindTreLink.forget]). */
    fun unlink() {
        setLinked(false)
        _expired.value = false
        _status.value = null
        _history.value = emptyList()
        session = null
        synchronized(this) { captures.clear() }
        val app = appContext ?: return
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        File(app.filesDir, CAPTURES).delete()
    }

    /** Le risposte catturate, da mandare a chi sistema la lettura se qualcosa non torna. */
    fun capturesText(): String = synchronized(this) {
        JSONObject()
            .put("accesso", JSONArray(steps.toList()))
            .put("richieste", JSONArray(requests.toList()))
            .put("testo", lastText)
            .put("risposte", JSONArray(captures.toList()))
            .toString(1)
    }
}
