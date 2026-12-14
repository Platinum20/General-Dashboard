package com.platinum20.dashboard.shell

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.platinum20.dashboard.capture.CaptureComposer
import com.platinum20.dashboard.capture.CaptureDialog
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.CaptureMode
import com.platinum20.dashboard.capture.CaptureNotice
import com.platinum20.dashboard.capture.CaptureTargets
import com.platinum20.dashboard.capture.Dictation
import com.platinum20.dashboard.capture.VoiceCapture
import com.platinum20.dashboard.media.songid.SongId
import com.platinum20.dashboard.ui.screens.PlusAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Il + e la voce insieme: la dettatura tenendo premuto il +, la canzone riconosciuta quando non si parla, il salvataggio
 * nel tipo giusto (o la finestra se manca qualcosa). La barra ([CanvasNavBar]) disegna e legge i gesti; qui c'è cosa
 * succede dopo. Uno solo per tutta l'app, fatto da [rememberPlusVoice].
 */
@Stable
internal class PlusVoice(private val context: Context, private val scope: CoroutineScope) {
    val dictation = Dictation(context.applicationContext)

    /** ■ nel vocale: il testo resta da correggere invece di salvarsi. */
    private var voiceToEdit by mutableStateOf(false)

    /** Il + della barra: la finestra di cattura, col testo dettato che ne riconosce il tipo. */
    var capturing by mutableStateOf(false)
    var dictated by mutableStateOf("")

    /** Il microfono del widget Scrivi: si detta appena la barra c'è. */
    var voiceRequested by mutableStateOf(false)

    /** Il permesso del microfono, chiesto dalla schermata (serve un launcher di Compose). */
    internal var askMic: () -> Unit = {}

    /** La finestra di cattura con questo testo: il salvataggio da solo non bastava. */
    fun openDialog(text: String) {
        dictated = text
        capturing = true
    }

    fun closeDialog() {
        capturing = false
        dictated = ""
    }

    /** Un vocale senza parole ma con suono è musica: Canvas la riconosce, la fa partire su Spotify e la mette in "Sentite da Canvas". */
    fun identifySong() {
        dictation.discard()
        dictation.clearNotice()
        scope.launch {
            when (val outcome = SongId.identify(context)) {
                is SongId.Outcome.Failed -> dictation.show(outcome.message)
                is SongId.Outcome.Found -> {
                    // Come una nota: il fumetto con la canzone, poi il pallino vola alla scheda Media.
                    val song = outcome.song
                    val message = "${song.title} · ${song.artist}" + when {
                        outcome.inPlaylist -> " · in ${SongId.PLAYLIST_NAME}"
                        song.spotifyUri == null -> " · non è su Spotify"
                        else -> ""
                    }
                    CaptureFeedback.show(
                        CaptureNotice(CaptureMode.NOTE, message, undo = null, icon = Icons.Rounded.MusicNote, target = CaptureTargets.MEDIA_TAB),
                    )
                    return@launch
                }
            }
            delay(4_500)
            dictation.clearNotice()
        }
    }

    /** Parte la dettatura (dito sul + o microfono): false se manca il permesso o il telefono non sa dettare. */
    fun start(): Boolean {
        when {
            !dictation.hasPermission() -> {
                askMic()
                return false
            }
            !dictation.available -> {
                CaptureFeedback.tell(context, "Dettatura non disponibile su questo telefono", Icons.Rounded.MicOff)
                return false
            }
        }
        // Si stava già scrivendo nella barra: la voce completa quel testo invece di salvarsi da sola.
        val intoComposer = CaptureComposer.isOpen
        CaptureComposer.dictating = intoComposer
        voiceToEdit = false
        dictation.start { text ->
            // ■ toccato: come se si stesse scrivendo, le parole vanno nel riquadro da correggere.
            if (intoComposer || voiceToEdit) {
                voiceToEdit = false
                CaptureComposer.dictating = false
                // Nessuna parola ma suono per un po': è musica, Canvas la riconosce (si era persa col tasto unico, 1.643).
                if (text.isNullOrBlank() && dictation.soundedLikeMusic() && SongId.ready) identifySong()
                else if (text.isNullOrBlank()) scope.launch {
                    delay(1_600)
                    dictation.clearNotice()
                } else CaptureComposer.append(text)
            }
            // Nessuna parola ma qualcosa si sentiva: forse è musica, Canvas prova a riconoscerla.
            else if (text.isNullOrBlank() && dictation.soundedLikeMusic() && SongId.ready) identifySong()
            // Niente di detto: "Nessun suono rilevato" resta un attimo nel fumetto.
            else if (text.isNullOrBlank()) scope.launch {
                delay(1_600)
                dictation.clearNotice()
            } else scope.launch {
                // Si salva da solo, nel tipo giusto; il dialogo solo se manca qualcosa.
                when (val outcome = VoiceCapture.save(context, text)) {
                    VoiceCapture.Outcome.NeedsDialog -> openDialog(text)
                    is VoiceCapture.Outcome.NeedsWhen -> com.platinum20.dashboard.ui.screens.CaptureWhenAsk.askDay(context, scope, outcome.text)
                    is VoiceCapture.Outcome.Saved ->
                        CaptureFeedback.show(CaptureNotice(outcome.mode, outcome.message, outcome.undo))
                    is VoiceCapture.Outcome.Answered -> com.platinum20.dashboard.capture.CaptureAsk.show(context, outcome.answer)
                }
            }
        }
        return true
    }

    /** Partita e subito bloccata: si detta a mani libere (+ tenuto, freccia col riquadro vuoto). */
    fun startLocked(): Boolean = start().also { if (it) dictation.lock() }

    /** Il vocale finito: le parole vanno nel riquadro per scrivere invece di salvarsi da sole. */
    fun stopIntoText() {
        voiceToEdit = true
        CaptureComposer.dictating = true
        dictation.release()
    }

    /** Buttato solo l'audio: il testo già scritto nel riquadro resta (Antonio, 1.636). */
    fun cancel() {
        voiceToEdit = false
        CaptureComposer.dictating = false
        dictation.discard()
    }
}

/** Il [PlusVoice] dell'app, con il permesso del microfono e la dettatura fermata quando la schermata se ne va. */
@Composable
internal fun rememberPlusVoice(): PlusVoice {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voice = remember { PlusVoice(context, scope) }
    DisposableEffect(Unit) { onDispose { voice.dictation.cancel() } }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) CaptureFeedback.tell(context, "Ora tieni premuto il + e parla", Icons.Rounded.Mic)
    }
    voice.askMic = { micPermission.launch(Manifest.permission.RECORD_AUDIO) }
    SongId.init(context)
    return voice
}

/**
 * Le finestre del + (cattura, giorno e ora da chiedere) e il microfono del widget Scrivi: si ascolta a mani libere
 * (bloccato), si conferma con "Inserisci" come tenendo premuto.
 */
@Composable
internal fun PlusVoiceWindows(voice: PlusVoice) {
    if (voice.capturing) CaptureDialog(initial = voice.dictated, initialMode = CaptureMode.TASK, onClose = { voice.closeDialog() })
    com.platinum20.dashboard.ui.screens.CaptureWhenPickers()
    LaunchedEffect(voice.voiceRequested) {
        if (!voice.voiceRequested) return@LaunchedEffect
        voice.voiceRequested = false
        delay(350)
        if (voice.start()) {
            delay(250)
            voice.dictation.lock()
        }
    }
}

/** La barra in basso collegata alla voce e al riquadro per scrivere. */
@Composable
internal fun PlusBar(voice: PlusVoice, composing: Boolean, onSend: () -> Unit) {
    val plusOverride by PlusAction.override
    val dictation = voice.dictation
    CanvasNavBar(
        onPlus = { plusOverride?.invoke() ?: CaptureComposer.open() },
        listening = dictation.listening || SongId.listening,
        level = if (SongId.listening) SongId.level else dictation.level,
        partial = if (SongId.listening) "Ascolto la musica…" else dictation.partial,
        music = SongId.listening,
        onHoldStart = { voice.startLocked() },
        onVoiceStop = { voice.stopIntoText() },
        onCancelDictation = { voice.cancel() },
        heardSound = dictation.heardSound,
        notice = dictation.notice,
        composing = composing,
        onSend = onSend,
        onMic = { voice.startLocked() },
        composeEmpty = CaptureComposer.text.text.isBlank(),
    )
}
