package com.platinum20.dashboard.news

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.PlayerService
import com.platinum20.dashboard.news.voice.NeuralVoice
import com.platinum20.dashboard.news.voice.ReadingVoice
import com.platinum20.dashboard.news.voice.VoiceFiles
import com.platinum20.dashboard.news.voice.VoiceStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime
import java.util.Locale

/** Il copione del punto del giorno letto ad alta voce: un'apertura e una parte per tema. */
object RecapReader {
    const val MAX_THEMES = 6
    const val TITLE = "Il punto del giorno"
    private val ordinals = listOf("Primo", "Secondo", "Terzo", "Quarto", "Quinto", "Sesto")

    /** Le parti da leggere una dopo l'altra; vuoto se non ci sono temi. */
    fun script(themes: List<RecapTheme>, now: LocalTime): List<String> {
        val chosen = themes.take(MAX_THEMES)
        if (chosen.isEmpty()) return emptyList()
        val time = "%d:%02d".format(now.hour, now.minute)
        val count = if (chosen.size == 1) "un tema" else "${chosen.size} temi"
        val parts = mutableListOf("Il punto delle $time, $count.")
        chosen.forEachIndexed { i, theme ->
            val title = clean(theme.headline.title).trimEnd('.', ' ')
            val sentence = firstSentence(clean(theme.headline.summary))
                .takeIf { it.isNotBlank() && !it.startsWith(title.take(30), ignoreCase = true) }
            val sources = if (theme.sourceCount > 1) " Ne parlano ${theme.sourceCount} testate." else ""
            parts += "${ordinals[i]} tema: $title." + (sentence?.let { " $it" } ?: "") + sources
        }
        return parts
    }

    /** Il nome di ogni parte del copione, per i capitoli del player: "Apertura" e i titoli dei temi. */
    fun labels(themes: List<RecapTheme>): List<String> =
        listOf("Apertura") + themes.take(MAX_THEMES).map { clean(it.headline.title).trimEnd('.', ' ') }

    /** Il nome di una parte nei capitoli: le prime parole, così si vede di cosa parla. */
    fun chapterLabel(text: String): String {
        val words = text.split(' ').filter { it.isNotBlank() }
        return if (words.size <= 8) text else words.take(8).joinToString(" ").trimEnd(',', ';', ':') + "…"
    }

    /** Mettere un articolo del lettore in voce: titolo, poi un paragrafo per parte. */
    fun articleScript(title: String, paragraphs: List<String>): List<String> =
        (listOf(title) + paragraphs).map(::clean).filter { it.isNotBlank() }

    /** Toglie quello che a voce non ha senso: indirizzi, virgolette, simboli, spazi doppi. */
    fun clean(text: String): String = text
        .replace(Regex("https?://\\S+|www\\.\\S+"), "")
        .replace(Regex("[«»“”\"„]"), "")
        .replace(Regex("[‘’]"), "'")
        .replace(Regex("[#*_|~^<>\\[\\]\\{\\}]"), " ")
        .replace(Regex("\\s*[–—]\\s*"), ", ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** La prima frase (fino a 220 caratteri), così ogni tema dura pochi secondi. */
    fun firstSentence(text: String): String {
        if (text.isBlank()) return ""
        val end = Regex("[.!?](\\s|$)").find(text)?.range?.first
        val sentence = if (end != null) text.substring(0, end + 1) else text
        return if (sentence.length > 220) sentence.take(220).substringBeforeLast(' ') + "…" else sentence
    }
}

/**
 * Cosa sta leggendo la voce, con il tempo stimato dal testo: così la lettura sta nel player unico
 * come una canzone, con la barra da trascinare per scegliere da dove leggere.
 */
data class RecapListening(
    val part: Int,
    val total: Int,
    val speaking: Boolean,
    val error: String? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val title: String = RecapReader.TITLE,
    val chapters: List<SpeechChapter> = emptyList(),
) {
    /** Il capitolo in corso, se le parti hanno un nome. */
    val chapter: SpeechChapter? get() = chapters.getOrNull(part)
}

/** Dove comincia a parlare di una cosa: i timestamp del punto del giorno nel player. */
data class SpeechChapter(val label: String, val startMs: Long)

/**
 * La voce che legge il copione: Piper sul telefono (neurale, offline) se la voce scelta è già
 * scaricata, altrimenti la sintesi vocale di Android, che fa da ripiego mentre Piper si scarica.
 */
object RecapSpeaker {
    /** Ritmo medio della voce italiana: serve a trasformare i caratteri in tempo per la barra. */
    private const val MS_PER_CHAR = 62L

    private var appContext: Context? = null
    private var tts: TextToSpeech? = null
    private var ready = false
    /** La sintesi di Android si sta accendendo: non va rifatta finché non risponde. */
    private var systemStarting = false
    /** La voce Piper che non è partita: finché non si sceglie di nuovo, legge la voce di sistema. */
    private var brokenVoice: ReadingVoice? = null
    private var parts: List<String> = emptyList()
    private var starts: List<Long> = emptyList()
    private var totalMs = 0L
    private var title = ""
    private var chapters: List<SpeechChapter> = emptyList()
    /** Chi aspetta la fine della lettura: il player unico, che passa alla voce dopo ([ReadingBackend]). */
    private var onFinished: (() -> Unit)? = null
    /** Deve parlare appena la voce di sistema è pronta (falso se caricata ferma). */
    private var wanted = true
    /** La lettura la comanda il player unico (è una voce della coda): non deve fermarlo lei. */
    private var inQueue = false

    private val _state = MutableStateFlow<RecapListening?>(null)
    val state: StateFlow<RecapListening?> = _state.asStateFlow()

    /**
     * Legge [script] dall'inizio o da [fromMs]. [labels] dà un nome a ogni parte: diventano i
     * capitoli con l'orario nel player.
     */
    fun play(
        context: Context,
        script: List<String>,
        title: String = RecapReader.TITLE,
        labels: List<String> = emptyList(),
        fromMs: Long = 0,
        /** Falso: pronta al punto giusto, parte col play (Riprendi caricato fermo). */
        autoplay: Boolean = true,
        /** Dato dal player unico quando la lettura è una voce della coda; null = lettura da sola (la prova voce). */
        onFinished: (() -> Unit)? = null,
    ) {
        if (script.isEmpty()) return
        appContext = context.applicationContext
        this.onFinished = onFinished
        inQueue = onFinished != null
        // Un solo audio alla volta: musica, radio, podcast e video si mettono in pausa (dalla coda lo fa già il player).
        if (!inQueue) CanvasPlayer.pause()
        VoiceStore.ensureDownloaded(context)
        parts = script
        starts = timeline(script)
        totalMs = starts.last() + script.last().length * MS_PER_CHAR
        this.title = title
        chapters = chaptersOf(script, labels)
        _state.value = listening(locate(script, fromMs).first, speaking = false, positionMs = fromMs)
        // La lettura sta nel player unico: notifica, schermata di blocco e cuffie come le altre fonti.
        runCatching { context.startService(Intent(context, PlayerService::class.java)) }
        wanted = autoplay
        if (!autoplay) return
        if (neuralVoice() != null || ready) seekTo(fromMs) else startSystemVoice()
    }

    /** La voce Piper da usare adesso, se c'è. */
    private fun neuralVoice(): Pair<ReadingVoice, VoiceFiles>? =
        VoiceStore.readyVoice()?.takeIf { it.first != brokenVoice }

    /** Toccando una voce in Impostazioni si riprova Piper anche se prima non era partito. */
    fun retryNeural() {
        brokenVoice = null
        NeuralVoice.clearFailure()
    }

    /** Accende la sintesi di Android (una volta) e riparte da dove era la barra. */
    private fun startSystemVoice() {
        // Un motore che non era partito si riaccende: magari ora la voce italiana c'è.
        if (tts != null && !ready && !systemStarting) {
            tts?.shutdown()
            tts = null
        }
        if (tts != null) return
        val context = appContext ?: return
        systemStarting = true
        tts = TextToSpeech(context) init@{ status ->
            systemStarting = false
            ready = status == TextToSpeech.SUCCESS
            if (!ready) {
                _state.value = _state.value?.copy(speaking = false, error = "Sintesi vocale non disponibile sul telefono")
                return@init
            }
            val language = tts?.setLanguage(Locale.ITALIAN) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (language == TextToSpeech.LANG_MISSING_DATA || language == TextToSpeech.LANG_NOT_SUPPORTED) {
                ready = false
                _state.value = _state.value?.copy(speaking = false, error = "Manca la voce italiana: aggiungila in Impostazioni › Sintesi vocale")
                return@init
            }
            tts?.setOnUtteranceProgressListener(listener)
            if (wanted) _state.value?.let { seekTo(it.positionMs) }
        }
    }

    /** I capitoli: una parte con nome per etichetta, dal punto in cui comincia. Funzione pura. */
    internal fun chaptersOf(script: List<String>, labels: List<String>): List<SpeechChapter> =
        timeline(script).zip(labels) { start, label -> SpeechChapter(label, start) }

    private fun listening(part: Int, speaking: Boolean, positionMs: Long = 0, error: String? = null) =
        RecapListening(part, parts.size, speaking, error, positionMs, totalMs, title, chapters)

    /** Dove comincia ogni parte, in millisecondi stimati: funzione pura, provata nei test. */
    internal fun timeline(script: List<String>): List<Long> =
        script.runningFold(0L) { acc, text -> acc + text.length * MS_PER_CHAR }.dropLast(1)

    /** La parte e il carattere da cui leggere per arrivare a [positionMs], a inizio parola. */
    internal fun locate(script: List<String>, positionMs: Long): Pair<Int, Int> {
        if (script.isEmpty()) return 0 to 0
        val begins = timeline(script)
        val part = begins.indexOfLast { it <= positionMs }.coerceAtLeast(0)
        val text = script[part]
        val raw = ((positionMs - begins[part]) / MS_PER_CHAR).toInt().coerceIn(0, text.length)
        val char = if (raw == 0) 0 else (text.lastIndexOf(' ', raw - 1) + 1).coerceAtLeast(0)
        return part to char
    }

    /** Salta a [positionMs] del testo, come trascinando la barra di una canzone. */
    fun seekTo(positionMs: Long) {
        if (parts.isEmpty()) return
        val (part, char) = locate(parts, positionMs.coerceIn(0, totalMs))
        speakFrom(part, char)
    }

    fun pause() {
        wanted = false
        val now = _state.value ?: return
        if (!now.speaking) return
        tts?.stop()
        NeuralVoice.stop()
        _state.value = now.copy(speaking = false)
    }

    fun resume() {
        val now = _state.value ?: return
        if (!inQueue) CanvasPlayer.pause()
        wanted = true
        seekTo(now.positionMs)
    }

    fun toggle() {
        val now = _state.value ?: return
        if (now.speaking) pause() else resume()
    }

    /** Passa al tema dopo; dall'ultimo si ferma. */
    fun next() {
        val now = _state.value ?: return
        if (now.part + 1 >= parts.size) stop() else speakFrom(now.part + 1, 0)
    }

    /** Il tema da capo; se si era appena all'inizio, quello prima. */
    fun previous() {
        val now = _state.value ?: return
        val inPart = now.positionMs - (starts.getOrNull(now.part) ?: 0)
        speakFrom(if (inPart < 3_000 && now.part > 0) now.part - 1 else now.part, 0)
    }

    fun stop() {
        onFinished = null
        tts?.stop()
        NeuralVoice.stop()
        _state.value = null
    }

    /** Letta fino in fondo: si chiude e chi aspettava (il player unico) passa alla voce dopo. */
    private fun finished() {
        _state.value = null
        onFinished?.invoke()
    }

    private fun speakFrom(index: Int, char: Int) {
        if (index !in parts.indices) return
        val neural = neuralVoice()
        if (neural != null) {
            tts?.stop()
            val (voice, files) = neural
            val script = parts
            NeuralVoice.speak(
                voice, files, script, index, char,
                onProgress = { part, at ->
                    val now = _state.value
                    if (now != null && now.speaking && parts === script) {
                        _state.value = now.copy(part = part, positionMs = position(part, at))
                    }
                },
                onDone = { if (parts === script) Handler(Looper.getMainLooper()).post { if (parts === script) finished() } },
                onError = {
                    brokenVoice = voice
                    // La sintesi di Android si comanda dal thread principale.
                    Handler(Looper.getMainLooper()).post {
                        if (parts === script) { if (ready) speakFrom(index, char) else startSystemVoice() }
                    }
                },
            )
            _state.value = listening(index, speaking = true, positionMs = position(index, char))
            return
        }
        val engine = tts ?: return startSystemVoice()
        if (!ready) return startSystemVoice()
        NeuralVoice.stop()
        engine.stop()
        engine.speak(parts[index].substring(char), TextToSpeech.QUEUE_FLUSH, null, "punto-$index-$char")
        for (i in index + 1 until parts.size) engine.speak(parts[i], TextToSpeech.QUEUE_ADD, null, "punto-$i-0")
        _state.value = listening(index, speaking = true, positionMs = position(index, char))
    }

    private fun position(part: Int, char: Int): Long = (starts.getOrNull(part) ?: 0) + char * MS_PER_CHAR

    /** "punto-3-120" → parte 3, dal carattere 120. */
    private fun parse(id: String?): Pair<Int, Int>? {
        val bits = id?.removePrefix("punto-")?.split('-') ?: return null
        val part = bits.getOrNull(0)?.toIntOrNull() ?: return null
        return part to (bits.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            val (part, char) = parse(utteranceId) ?: return
            _state.value = listening(part, speaking = true, positionMs = position(part, char))
        }

        // Parola per parola: la barra segue la voce.
        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
            val (part, char) = parse(utteranceId) ?: return
            val now = _state.value ?: return
            if (!now.speaking) return
            _state.value = now.copy(part = part, positionMs = position(part, char + start))
        }

        override fun onDone(utteranceId: String?) {
            val (part, _) = parse(utteranceId) ?: return
            if (part >= parts.size - 1) Handler(Looper.getMainLooper()).post { finished() }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            _state.value = _state.value?.copy(speaking = false, error = "La voce si è interrotta")
        }
    }
}
