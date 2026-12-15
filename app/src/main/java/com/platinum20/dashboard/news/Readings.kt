package com.platinum20.dashboard.news

import android.content.Context
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.ExternalBackend
import com.platinum20.dashboard.media.ExternalState
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Che cosa si legge: decide la copertina e la riga sotto il titolo. */
enum class ReadingKind(val label: String) {
    /** Il punto del giorno o le storie nuove delle News. */
    RECAP("Il punto del giorno"),
    ARTICLE("Notizia"),
    NOTE("Nota"),
}

/**
 * Le letture (notizie, note, il punto del giorno) come voci della coda unica (Antonio 2026-12-15: «la coda deve
 * essere unica, per tutto quello che si può riprodurre»). Il testo da leggere sta in un file per voce, così la
 * coda e Riprendi tengono solo la chiave e la lettura si può riprendere anche dopo giorni.
 */
object Readings {
    /** Testi tenuti: i più vecchi se ne vanno (Riprendi ne usa al massimo una dozzina). */
    private const val KEEP = 40
    /** Il ritmo della voce, come [RecapSpeaker]: serve a dare una durata alla voce prima che parta. */
    private const val MS_PER_CHAR = 62L

    /** La chiave di un testo: uguale per lo stesso testo, così riascoltarlo non fa doppioni. Pura. */
    internal fun keyOf(title: String, script: List<String>): String =
        "lettura-" + Integer.toHexString((title + "\u0000" + script.joinToString("\n")).hashCode())

    /** La voce della coda per un testo da leggere. Pura, provata nei test. */
    internal fun item(kind: ReadingKind, title: String, script: List<String>, detail: String, image: String, at: Long) = ResumeItem(
        kind = ResumeKind.READING,
        key = keyOf(title, script),
        title = title.ifBlank { kind.label },
        // La riga sotto: "Nota", "Notizia · Il Post", "Il punto del giorno".
        subtitle = listOf(kind.label, detail).filter { it.isNotBlank() }.distinct().joinToString(" · "),
        image = image,
        durationMs = script.sumOf { it.length } * MS_PER_CHAR,
        at = at,
        link = kind.name,
    )

    /** Che cosa è una voce di lettura (nella coda c'è scritto in [ResumeItem.link]). */
    fun kindOf(item: ResumeItem): ReadingKind =
        runCatching { ReadingKind.valueOf(item.link) }.getOrDefault(ReadingKind.ARTICLE)

    /** Che cosa si legge, dalla riga della voce ("Nota", "Notizia · Il Post"); senza riga è il punto del giorno. Pura. */
    fun kindOfLabel(label: String): ReadingKind =
        ReadingKind.entries.firstOrNull { label.startsWith(it.label) } ?: ReadingKind.RECAP

    /** Fa leggere [script] nel player unico: entra nella coda come un brano, e la voce dopo parte quando finisce. */
    fun listen(
        context: Context,
        kind: ReadingKind,
        script: List<String>,
        title: String = kind.label,
        labels: List<String> = emptyList(),
        detail: String = "",
        image: String = "",
    ) {
        if (script.isEmpty()) return
        val item = item(kind, title, script, detail, image, System.currentTimeMillis())
        save(context, item.key, script, labels)
        CanvasPlayer.play(context, item)
    }

    private fun dir(context: Context) = File(context.applicationContext.filesDir, "letture").apply { mkdirs() }

    private fun save(context: Context, key: String, script: List<String>, labels: List<String>) {
        runCatching {
            val dir = dir(context)
            File(dir, "$key.json").writeText(
                JSONObject().put("script", JSONArray(script)).put("labels", JSONArray(labels)).toString(),
            )
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(KEEP)?.forEach { it.delete() }
        }
    }

    /** Il testo e i capitoli di una voce, se il file c'è ancora. */
    internal fun load(context: Context, key: String): Pair<List<String>, List<String>>? = runCatching {
        val o = JSONObject(File(dir(context), "$key.json").readText())
        fun JSONArray.strings() = List(length()) { getString(it) }
        o.getJSONArray("script").strings() to (o.optJSONArray("labels")?.strings() ?: emptyList())
    }.getOrNull()
}

/**
 * La voce di lettura vista dal player unico: come Spotify, è un riproduttore fuori da ExoPlayer che il
 * player comanda. Quando la lettura finisce da sola il player passa alla voce dopo.
 */
object ReadingBackend : ExternalBackend {
    private val scope = MainScope()
    private var watch: Job? = null
    private val _state = MutableStateFlow<ExternalState?>(null)
    override val state: StateFlow<ExternalState?> = _state.asStateFlow()

    override fun play(context: Context, item: ResumeItem, startMs: Long, autoplay: Boolean) {
        val (script, labels) = Readings.load(context, item.key)
            ?: return run { _state.value = ExternalState(false, false, 0, item.durationMs, "Questo testo non c'è più") }
        _state.value = ExternalState(playing = false, loading = autoplay, positionMs = startMs, durationMs = item.durationMs)
        watch?.cancel()
        RecapSpeaker.play(
            context, script, title = item.title, labels = labels, fromMs = startMs,
            autoplay = autoplay, onFinished = { CanvasPlayer.externalEnded() },
        )
        watch = scope.launch {
            RecapSpeaker.state.collect { s ->
                val last = _state.value
                _state.value = if (s == null) {
                    // Finita o fermata: la barra resta dov'era, il player decide cosa viene dopo.
                    last?.copy(playing = false, loading = false)
                } else {
                    ExternalState(
                        playing = s.speaking,
                        loading = false,
                        positionMs = s.positionMs,
                        durationMs = s.durationMs.takeIf { it > 0 } ?: last?.durationMs ?: 0,
                        error = s.error,
                    )
                }
            }
        }
    }

    override fun pause() = RecapSpeaker.pause()

    override fun resume() = RecapSpeaker.resume()

    override fun seekTo(positionMs: Long) = RecapSpeaker.seekTo(positionMs)

    override fun stop() {
        watch?.cancel()
        RecapSpeaker.stop()
        _state.value = null
    }
}
