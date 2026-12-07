package com.platinum20.dashboard.capture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Scrivere al volo: toccando il + la barra in basso diventa il campo, nello stesso vetro,
 * e sale con la tastiera. Chiunque può aprirlo con un testo già pronto.
 */
object CaptureComposer {
    /** Il testo con cui aprirlo; null quando è chiuso. */
    var request by mutableStateOf<String?>(null)
        private set

    /** Quello che si sta scrivendo nella barra. */
    var text by mutableStateOf(TextFieldValue(""))

    val isOpen: Boolean get() = request != null

    /** La chip toccata a mano sopra la barra (1.532): vince su quella che sceglie Canvas. Null = automatico. */
    internal var chosen by mutableStateOf<CaptureDestination?>(null)

    /** «Come l'ultima volta» toccato ([LastTime]): l'evento prende luogo, durata e avviso di quella volta. */
    internal var template by mutableStateOf<LastTime.Template?>(null)

    /** Si sta dettando dentro il campo: la tastiera che si chiude non deve annullare la nota. */
    var dictating by mutableStateOf(false)

    /** Si sta scegliendo o leggendo una foto con la graffetta: anche qui la tastiera chiusa non annulla. */
    var attaching by mutableStateOf(false)

    /** Senza testo nuovo riapre la bozza lasciata (1.641, Antonio: chiudendo non si perde quello che si scriveva). */
    fun open(text: String = "") {
        val start = draftOnOpen(this.text.text, text)
        if (text.isNotEmpty()) template = null
        this.text = TextFieldValue(start, TextRange(start.length))
        chosen = null
        request = start
    }

    /** Pura: cosa c'è nel campo riaprendo. Un testo nuovo vince sulla bozza. */
    fun draftOnOpen(draft: String, incoming: String): String = incoming.ifEmpty { draft }

    /** Salvato (o finito altrove): si chiude e la bozza si svuota. */
    fun finish() {
        close()
        text = TextFieldValue("")
        template = null
    }

    /** La X sopra la freccia (Antonio, 1.652): via tutto quello che c'è nel riquadro, il riquadro resta aperto. */
    fun clear() {
        text = TextFieldValue("")
        chosen = null
        template = null
    }

    /** Chiuso senza salvare: il testo resta come bozza per la prossima volta. */
    fun close() {
        request = null
        chosen = null
        dictating = false
        attaching = false
    }

    /** Dettato tenendo premuto il tasto invia: si aggiunge a quello che si stava scrivendo. */
    fun append(dictated: String) {
        val merged = joinDictated(text.text, dictated)
        text = TextFieldValue(merged, TextRange(merged.length))
        if (request == null) request = merged
    }

    /** Toccata una proposta «Come l'ultima volta»: il nome intero nel riquadro e la chip Evento accesa. */
    internal fun useTemplate(t: LastTime.Template) {
        val written = LastTime.written(text.text, t)
        text = TextFieldValue(written, TextRange(written.length))
        template = t
        chosen = CaptureDestination.CALENDAR
    }

    /** Tolta la proposta: resta il testo, il tipo torna automatico. */
    internal fun dropTemplate() {
        template = null
        chosen = null
    }

    /** Pura: campo più voce, con uno spazio solo dove serve. */
    fun joinDictated(current: String, dictated: String): String {
        val before = current.trimEnd()
        val voice = dictated.trim()
        return when {
            voice.isEmpty() -> current
            before.isEmpty() -> voice
            else -> "$before $voice"
        }
    }
}
