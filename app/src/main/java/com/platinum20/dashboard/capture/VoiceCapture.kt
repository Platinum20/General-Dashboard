package com.platinum20.dashboard.capture

import android.content.Context
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.notes.NotesStore

/**
 * Quello che si detta tenendo premuto il + si salva da solo, nel tipo che indovina Canvas:
 * niente finestra da confermare. Se manca qualcosa (l'importo, il giorno, il permesso
 * del calendario) si apre il dialogo del + con il testo, da completare.
 */
internal object VoiceCapture {
    sealed interface Outcome {
        /** Salvato: [undo] lo toglie, se si può. */
        data class Saved(
            val mode: CaptureMode,
            val message: String,
            val undo: (suspend () -> Unit)?,
            /** Dove è finita: il fumetto la apre (idea 81). */
            val open: com.platinum20.dashboard.OpenRequest? = null,
        ) : Outcome
        data object NeedsDialog : Outcome
        /** "Calendario" scelto a mano senza un giorno nel testo (1.536): si chiede solo quando, nel fumetto. */
        data class NeedsWhen(val text: String, val template: LastTime.Template? = null) : Outcome
        /** Era una domanda (Chiedi al "+", 1.473): niente da salvare, c'è la risposta. */
        data class Answered(val answer: Answer) : Outcome
    }

    /** Nel calendario, con luogo e avviso dell'ultima volta se c'è [template]. */
    private suspend fun saveWith(context: Context, draft: com.platinum20.dashboard.calendar.QuickEventDraft, calendarId: Long, template: LastTime.Template?): Long? {
        val event = draft.toDraft(calendarId).let { d -> template?.let { d.copy(location = it.location) } ?: d }
        val id = CalendarRepository.save(context, event) ?: return null
        template?.alert?.let { CalendarRepository.setAlarm(context, id, it) }
        return id
    }

    /** La pagina dell'evento appena messo nel calendario. */
    private fun eventOpen(id: Long, draft: com.platinum20.dashboard.calendar.QuickEventDraft): com.platinum20.dashboard.OpenRequest {
        val zone = java.time.ZoneId.systemDefault()
        return com.platinum20.dashboard.OpenRequest(
            com.platinum20.dashboard.OpenRequest.EVENT,
            "$id/${draft.start.atZone(zone).toInstant().toEpochMilli()}/${draft.end.atZone(zone).toInstant().toEpochMilli()}",
        )
    }

    /** [chosen] = la chip toccata a mano sopra la barra (1.532); null = decide Canvas, come sempre. */
    suspend fun save(context: Context, text: String, chosen: CaptureDestination? = null, template: LastTime.Template? = null): Outcome {
        val guessed = CaptureGuess.guess(text)
        // Scelto a mano non è una domanda: si salva.
        if (chosen == null) CaptureAsk.answer(context, text)?.let { return Outcome.Answered(it) }
        if (CaptureWhen.needed(chosen, text)) return Outcome.NeedsWhen(text, template)
        val mode = chosen?.let { CaptureDestination.modeFor(it, guessed, text) } ?: guessed
        if (CaptureDestination.plainTodo(chosen, guessed, text)) {
            NotesStore.init(context)
            val task = NotesStore.addTodo(text) ?: return Outcome.NeedsDialog
            return Outcome.Saved(CaptureMode.TASK, "In Appunti · da fare: ${task.text}", { NotesStore.deleteTask(task.id) },
                CaptureSave.item(com.platinum20.dashboard.ui.screens.ItemKind.TASK, task.id))
        }
        if (mode == CaptureMode.EVENT) {
            val guessedDraft = CaptureGuess.eventDraft(text) ?: return Outcome.NeedsDialog
            val draft = template?.let { LastTime.shape(guessedDraft, text, it) } ?: guessedDraft
            if (!CalendarRepository.canWrite(context)) return Outcome.NeedsDialog
            val calendar = CalendarRepository.writableCalendars(context).firstOrNull() ?: return Outcome.NeedsDialog
            val id = saveWith(context, draft, calendar.id, template) ?: return Outcome.NeedsDialog
            return Outcome.Saved(mode, "In Agenda · ${eventLine(draft)} · ${draft.title}", { CalendarRepository.delete(context, id) }, eventOpen(id, draft))
        }
        NotesStore.init(context)
        val result = CaptureSave.save(mode, text)
        if (!result.ok) return Outcome.NeedsDialog
        // "Annulla" toglie quello appena salvato, per quando Canvas ha capito male.
        return Outcome.Saved(mode, result.message, result.undo?.let { undo -> suspend { undo() } }, result.open)
    }

    /**
     * Salva [text] nel giorno scelto dal fumetto: un evento nel calendario del telefono; senza permesso o calendario
     * un promemoria con la data (sta nel Calendario lo stesso), così non si apre mai il vecchio dialogo.
     */
    suspend fun saveAt(context: Context, text: String, day: java.time.LocalDate, time: java.time.LocalTime?, template: LastTime.Template? = null): Outcome {
        val plain = CaptureWhen.draft(text, day, time)
        // Con l'ora scelta nel fumetto vale quella; la durata è dell'ultima volta.
        val draft = template?.takeIf { !it.allDay && time != null }?.let { plain.copy(end = plain.start.plusMinutes(it.minutes.coerceAtLeast(15))) } ?: plain
        val calendar = if (CalendarRepository.canWrite(context)) CalendarRepository.writableCalendars(context).firstOrNull() else null
        val id = calendar?.let { saveWith(context, draft, it.id, template) }
        if (id != null) return Outcome.Saved(CaptureMode.EVENT, "In Agenda · ${eventLine(draft)} · ${draft.title}", { CalendarRepository.delete(context, id) }, eventOpen(id, draft))
        NotesStore.init(context)
        return if (time == null) {
            val taskId = NotesStore.saveDate(null, draft.title, day, yearly = false) ?: return Outcome.NeedsDialog
            Outcome.Saved(CaptureMode.DATE, "In Agenda · ${eventLine(draft)} · ${draft.title}", { NotesStore.deleteTask(taskId) },
                CaptureSave.item(com.platinum20.dashboard.ui.screens.ItemKind.TASK, taskId))
        } else {
            val at = draft.start.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val task = NotesStore.addTaskAt(draft.title, at)
            Outcome.Saved(CaptureMode.TASK, "In Agenda · ${eventLine(draft)} · ${draft.title}", { NotesStore.deleteTask(task.id) },
                CaptureSave.item(com.platinum20.dashboard.ui.screens.ItemKind.TASK, task.id))
        }
    }
}
