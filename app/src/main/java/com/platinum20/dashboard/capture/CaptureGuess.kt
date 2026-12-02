package com.platinum20.dashboard.capture

import com.platinum20.dashboard.calendar.QuickEvent
import com.platinum20.dashboard.calendar.QuickEventDraft
import com.platinum20.dashboard.notes.Carrier
import com.platinum20.dashboard.notes.QuickParse
import java.time.LocalDateTime

/**
 * Il "+" capisce da solo che cosa si sta scrivendo, così non serve scegliere prima il tipo:
 * un codice di tracciamento è un pacco, "venerdì alle 20 cena da Luca"
 * un evento, un testo lungo una nota, "ogni giorno leggere" un'abitudine, "compleanno di Marta 12 marzo"
 * una data da ricordare. Qualsiasi cosa con un giorno o un'ora (2026-12-02, Antonio: "scrivo con la data e mi finisce
 * negli Appunti") è un evento in Agenda; restano cose da fare solo quelle senza data, quelle che si ripetono
 * ("ogni lunedì alle 9") e i timer ("tra 20 minuti").
 */
internal object CaptureGuess {
    private const val B0 = "(?<![\\p{L}\\d])"
    private const val B1 = "(?![\\p{L}\\d])"


    // Cose che si fanno a un'ora con qualcuno o da qualche parte: vanno in calendario.
    private val eventWords = Regex(
        "$B0(?:cena|pranzo|colazione|aperitivo|riunione|appuntamento|incontro|colloquio|visita|festa|" +
            "partita|calcetto|cinema|teatro|concerto|meeting|call|lezione|esame|matrimonio|compleanno|viaggio|volo|treno)$B1",
        RegexOption.IGNORE_CASE,
    )

    fun guess(text: String, now: LocalDateTime = LocalDateTime.now()): CaptureMode {
        val t = text.trim()
        if (t.isEmpty()) return CaptureMode.TASK
        if (Carrier.findCode(t) != null) return CaptureMode.PARCEL
        if (t.contains('\n') || t.length > 120) return CaptureMode.NOTE
        // Senza un'ora: con l'ora "ogni giorno alle 8 pillola" resta un promemoria, "festa di compleanno alle 20" un evento.
        if (!CaptureSave.clock.containsMatchIn(t)) {
            if (CaptureSave.yearlyWords.containsMatchIn(t) && CaptureSave.dateOf(t, now) != null) return CaptureMode.DATE
            if (CaptureSave.perWeek.containsMatchIn(t) || CaptureSave.everyDay.containsMatchIn(t)) return CaptureMode.HABIT
        }
        if (eventWords.containsMatchIn(t) && QuickEvent.parse(t, now) != null) return CaptureMode.EVENT
        val entry = QuickParse.parse(t, now)
        if (entry.due != null && entry.repeat == null && !entry.relative && QuickEvent.parse(t, now) != null) return CaptureMode.EVENT
        return CaptureMode.TASK
    }

    /**
     * L'evento che il "+" mette in Agenda: senza un'ora scritta ("domani dentista") è di tutto il giorno, non alle 9
     * inventate da [QuickParse].
     */
    fun eventDraft(text: String, now: LocalDateTime = LocalDateTime.now()): QuickEventDraft? {
        val draft = QuickEvent.parse(text, now) ?: return null
        if (draft.allDay || QuickParse.parse(text, now).timed) return draft
        val day = draft.start.toLocalDate().atStartOfDay()
        return draft.copy(start = day, end = day, allDay = true)
    }
}
