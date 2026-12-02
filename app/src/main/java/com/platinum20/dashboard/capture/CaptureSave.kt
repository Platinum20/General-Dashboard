package com.platinum20.dashboard.capture

import com.platinum20.dashboard.notes.Carrier
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.QuickParse
import com.platinum20.dashboard.notes.Repeat
import com.platinum20.dashboard.ui.screens.dueLabel
import com.platinum20.dashboard.ui.screens.longDate
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Com'è andato un salvataggio: [ok] falso se manca qualcosa, e [message] dice cosa.
 * [undo] toglie quello che è appena stato creato: serve all'"Annulla" quando Canvas ha capito male il tipo.
 */
internal data class CaptureResult(
    val ok: Boolean,
    val message: String,
    val dueAt: Long? = null,
    val undo: (() -> Unit)? = null,
    /** Dove è finita: toccando il messaggio si apre lì (idea 81). */
    val open: com.platinum20.dashboard.OpenRequest? = null,
)

/** Un'abitudine scritta a parole: "ogni giorno leggere", "palestra 3 volte a settimana alle 19". */
internal data class HabitDraft(val title: String, val perWeek: Int, val remindAt: LocalTime?)

/** Una data da ricordare scritta a parole: "compleanno di Marta 12 marzo". */
internal data class DateDraft(val title: String, val date: LocalDate, val yearly: Boolean)

/**
 * Salva quello che si scrive nel + o in cima alle Note, nel tipo indovinato da [CaptureGuess]:
 * lo stesso codice per la finestrella, per il campo delle Note e per la dettatura.
 * Gli eventi no: vanno nel calendario e chiedono il permesso, li salva [CaptureDialog].
 */
internal object CaptureSave {
    private const val B0 = "(?<![\\p{L}\\d])"
    private const val B1 = "(?![\\p{L}\\d])"

    internal val perWeek = Regex("$B0(\\d) volte (?:a|alla|per|la) settimana$B1", RegexOption.IGNORE_CASE)
    internal val everyDay = Regex("$B0(?:ogni giorno|tutti i giorni|ogni mattina|ogni sera)$B1", RegexOption.IGNORE_CASE)
    internal val yearlyWords = Regex("$B0(?:compleanno|anniversario|onomastico)$B1", RegexOption.IGNORE_CASE)
    internal val clock = Regex("$B0(?:alle|ore|all'|verso le)\\s*\\d", RegexOption.IGNORE_CASE)

    fun habitOf(text: String, now: LocalDateTime = LocalDateTime.now()): HabitDraft? {
        val times = perWeek.find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..6 } ?: 0
        val rest = perWeek.replace(text, " ").replace(everyDay, " ")
        val entry = QuickParse.parse(rest, now)
        val title = entry.text.trim().replaceFirstChar { it.uppercase() }
        if (title.isEmpty()) return null
        // L'ora diventa il "Ricordamelo alle…" dell'abitudine, solo se è scritta davvero.
        val remind = if (clock.containsMatchIn(rest)) entry.due?.toLocalTime() else null
        return HabitDraft(title, times, remind)
    }

    fun dateOf(text: String, now: LocalDateTime = LocalDateTime.now()): DateDraft? {
        val entry = QuickParse.parse(text, now)
        val day = entry.due?.toLocalDate() ?: return null
        val title = entry.text.trim().replaceFirstChar { it.uppercase() }.ifEmpty { return null }
        return DateDraft(title, day, entry.repeat == Repeat.YEARLY || yearlyWords.containsMatchIn(text))
    }

    /** La riga sotto il campo: cosa verrà salvato. Null se non c'è niente da dire. */
    fun preview(mode: CaptureMode, text: String, now: LocalDateTime = LocalDateTime.now()): String? {
        if (text.isBlank()) return null
        return when (mode) {
            CaptureMode.HABIT -> habitOf(text, now)?.let { h ->
                (if (h.perWeek > 0) "${h.perWeek} volte a settimana" else "Ogni giorno") +
                    (h.remindAt?.let { " · avviso alle ${it.hour}:${"%02d".format(it.minute)}" } ?: "") + " · ${h.title}"
            }
            CaptureMode.DATE -> dateOf(text, now)?.let { d ->
                longDate(d.date) + (if (d.yearly) " · ogni anno" else "") + " · ${d.title}"
            } ?: "Scrivi anche il giorno: es. 12 marzo"
            CaptureMode.PARCEL -> Carrier.findCode(text)?.let { "$it · ${Carrier.detect(it).label}" }
            CaptureMode.TASK, CaptureMode.NOTE, CaptureMode.EVENT -> null
        }
    }

    /** La scheda di una cosa appena salvata, per aprirla dal fumetto. */
    internal fun item(kind: com.platinum20.dashboard.ui.screens.ItemKind, id: Long) =
        com.platinum20.dashboard.OpenRequest(com.platinum20.dashboard.OpenRequest.ITEM, id.toString(), kind.name)

    fun save(mode: CaptureMode, text: String, now: LocalDateTime = LocalDateTime.now()): CaptureResult {
        if (text.isBlank()) return CaptureResult(false, "Scrivi qualcosa")
        return when (mode) {
            CaptureMode.NOTE -> {
                val id = NotesStore.saveNote(null, text.trim())
                CaptureResult(true, "In Appunti · nota salvata", undo = id?.let { { NotesStore.deleteNote(it) } },
                    open = id?.let { com.platinum20.dashboard.OpenRequest(com.platinum20.dashboard.OpenRequest.NOTE, it.toString()) })
            }
            CaptureMode.PARCEL -> {
                val code = Carrier.findCode(text).orEmpty()
                // Il titolo è la prima riga senza il codice, accorciata; "arriva venerdì" fa da data attesa.
                val firstLine = text.lineSequence().map { it.replace(code, "", ignoreCase = true).trim() }
                    .firstOrNull { it.isNotEmpty() }.orEmpty()
                val entry = QuickParse.parse(firstLine, now)
                val title = (if (entry.due != null) entry.text else firstLine).take(60)
                val id = NotesStore.addParcel(title.ifEmpty { "Pacco" }, code, entry.due?.toLocalDate())
                CaptureResult(true, "In Agenda · pacco" + if (code.isNotEmpty()) " · ${Carrier.detect(code).label}" else "", undo = { NotesStore.deleteParcel(id) },
                    open = item(com.platinum20.dashboard.ui.screens.ItemKind.PARCEL, id))
            }
            CaptureMode.HABIT -> {
                val h = habitOf(text, now) ?: return CaptureResult(false, "Scrivi cosa vuoi fare")
                val id = NotesStore.saveHabit(null, h.title, h.perWeek, h.remindAt)
                CaptureResult(true, "In Appunti · abitudine: ${h.title}", undo = id?.let { { NotesStore.deleteHabit(it) } },
                    open = id?.let { item(com.platinum20.dashboard.ui.screens.ItemKind.HABIT, it) })
            }
            CaptureMode.DATE -> {
                val d = dateOf(text, now) ?: return CaptureResult(false, "Scrivi anche il giorno: es. 12 marzo")
                val id = NotesStore.saveDate(null, d.title, d.date, d.yearly)
                CaptureResult(true, "In Agenda · ${longDate(d.date)} · ${d.title}", undo = id?.let { { NotesStore.deleteTask(it) } },
                    open = id?.let { item(com.platinum20.dashboard.ui.screens.ItemKind.TASK, it) })
            }
            CaptureMode.TASK -> {
                val task = NotesStore.addTask(text) ?: return CaptureResult(false, "Scrivi qualcosa")
                val due = task.dueAt
                // Dice dove sta davvero: con l'ora e senza ripetersi sta in Appunti (1.668), quelle che si ripetono in Agenda.
                val message = when {
                    due == null -> "In Appunti · da fare: ${task.text}"
                    task.tickable -> "In Appunti · da fare · ${dueLabel(due)}"
                    else -> "In Agenda · ${dueLabel(due)}"
                }
                CaptureResult(true, message, due, undo = { NotesStore.deleteTask(task.id) },
                    open = item(com.platinum20.dashboard.ui.screens.ItemKind.TASK, task.id))
            }
            CaptureMode.EVENT -> CaptureResult(false, "Gli eventi si salvano nel calendario")
        }
    }
}
