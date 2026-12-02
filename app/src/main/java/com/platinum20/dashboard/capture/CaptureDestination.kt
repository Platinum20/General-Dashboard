package com.platinum20.dashboard.capture

import com.platinum20.dashboard.notes.QuickParse
import java.time.LocalDateTime

/**
 * Dove va quello che si scrive col "+" (1.532, Antonio scelta A): sopra la barra una fila di chip, Canvas accende da
 * solo quella giusta e, se sbaglia, se ne tocca un'altra. Il tipo non si chiede mai: si può solo correggere.
 */
internal enum class CaptureDestination(val label: String) {
    // 2026-12-02 (Antonio: "non so più come mettere un evento"): Agenda per prima e sempre in vista, anche a campo
    // vuoto; le chip dicono cosa diventa (evento, cosa da fare, nota, abitudine), non due volte "Appunti".
    CALENDAR("Evento"),
    TODO("Da fare"),
    JOTTINGS("Nota"),
    HABITS("Abitudine"),
    ;

    companion object {
        /** La chip accesa da sola: dove Canvas metterebbe il testo. */
        fun of(mode: CaptureMode, text: String, now: LocalDateTime = LocalDateTime.now()): CaptureDestination = when (mode) {
            CaptureMode.NOTE -> JOTTINGS
            CaptureMode.HABIT -> HABITS
            // Una cosa da fare con l'ora che non si ripete (il timer "tra 20 minuti") sta in Appunti; quelle che si
            // ripetono in Agenda.
            CaptureMode.TASK -> if (QuickParse.parse(text.trim(), now).repeat == null) TODO else CALENDAR
            CaptureMode.EVENT, CaptureMode.DATE, CaptureMode.PARCEL -> CALENDAR
        }

        /**
         * Il tipo con cui salvare, se la chip scelta a mano è diversa da quella automatica. Nel Calendario resta il tipo
         * indovinato se era già lì (evento, data, pacco, promemoria con l'ora); altrimenti diventa un evento, e se manca
         * il quando si apre la finestra per dirlo.
         */
        fun modeFor(chosen: CaptureDestination, guessed: CaptureMode, text: String, now: LocalDateTime = LocalDateTime.now()): CaptureMode = when (chosen) {
            TODO -> CaptureMode.TASK
            JOTTINGS -> CaptureMode.NOTE
            HABITS -> CaptureMode.HABIT
            CALENDAR -> if (of(guessed, text, now) == CALENDAR) guessed else CaptureMode.EVENT
        }

        /**
         * "Da fare" scelto a mano su un testo con la data: con un'ora scritta resta una cosa da fare con l'avviso (sta in
         * Appunti, "Domani alle 9"); con il solo giorno si salva com'è, senza data, se no finirebbe in Agenda.
         */
        fun plainTodo(chosen: CaptureDestination?, guessed: CaptureMode, text: String, now: LocalDateTime = LocalDateTime.now()): Boolean =
            chosen == TODO && of(guessed, text, now) != TODO && !QuickParse.parse(text.trim(), now).timed
    }
}
