package com.platinum20.dashboard.notes

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Pezzi dell'app dentro la nota (Antonio 2026-12-08, /mnt/project-files/note-richiami/, scelte 2, 6, 9): blocchi vivi
 * che mostrano una cosa di Canvas e si aggiornano da soli, diversi dalla @ che è solo un collegamento.
 * Ognuno è una riga sola del testo, nascosta; l'editor ci disegna sopra. Pure, provate nei test.
 *  - `[Pacco](pacco:12)`: lo stato della spedizione; `pacco:0` = ancora da scegliere.
 *  - `[Abitudine](abitudine:3)`: gli ultimi 30 giorni, la serie e «Fatta oggi»; `abitudine:0` = da scegliere.
 *  - `[Quanto manca](manca:2026-12-20)` o `manca:2026-12-20T09:00`: i giorni che mancano.
 */
object AppBlocks {
    enum class Type { PARCEL, HABIT, COUNT }

    private val rx = Regex("""^\[[^\]\n]*]\((pacco|abitudine|manca):([0-9T:\-]*)\)\s*$""")

    fun isBlock(line: String): Boolean = rx.matches(line)

    fun type(line: String): Type? = when (rx.find(line)?.groupValues?.get(1)) {
        "pacco" -> Type.PARCEL
        "abitudine" -> Type.HABIT
        "manca" -> Type.COUNT
        else -> null
    }

    /** L'id del pacco o dell'abitudine; 0 = il blocco chiede quale. */
    fun id(line: String): Long = rx.find(line)?.groupValues?.get(2)?.toLongOrNull() ?: 0L

    fun parcelLine(id: Long = 0): String = "[Pacco](pacco:$id)"

    fun habitLine(id: Long = 0): String = "[Abitudine](abitudine:$id)"

    /** Il giorno senza ora se l'ora è mezzanotte: «manca» conta i giorni, l'ora è solo scritta sotto. */
    fun countLine(at: LocalDateTime): String =
        "[Quanto manca](manca:" + (if (at.toLocalTime() == LocalTime.MIDNIGHT) at.toLocalDate().toString() else at.withSecond(0).withNano(0).toString()) + ")"

    fun countLine(day: LocalDate): String = countLine(day.atStartOfDay())

    fun target(line: String): LocalDateTime? {
        if (type(line) != Type.COUNT) return null
        val v = rx.find(line)?.groupValues?.get(2).orEmpty()
        return runCatching { if ('T' in v) LocalDateTime.parse(v) else LocalDate.parse(v).atStartOfDay() }.getOrNull()
    }

    // ---- Quanto manca ----

    /** Il numero grande e la parola accanto: «12 giorni», «Domani», «Oggi», «3 giorni fa». [urgent] = arancio. */
    data class Count(val number: String, val word: String, val urgent: Boolean, val past: Boolean)

    /** Gli ultimi giorni prima della data sono in arancio (attenzione). */
    const val URGENT_DAYS = 3L

    fun count(target: LocalDateTime, today: LocalDate): Count {
        val days = ChronoUnit.DAYS.between(today, target.toLocalDate())
        return when {
            days == 0L -> Count("Oggi", "", urgent = true, past = false)
            days == 1L -> Count("1", "giorno", urgent = true, past = false)
            days > 1 -> Count("$days", "giorni", urgent = days <= URGENT_DAYS, past = false)
            days == -1L -> Count("1", "giorno fa", urgent = false, past = true)
            else -> Count("${-days}", "giorni fa", urgent = false, past = true)
        }
    }

    private val whenDay = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
    private val whenDayYear = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)

    /** La riga sotto: «sabato 20 dicembre, 9:00»; l'anno solo se non è questo. */
    fun countDetail(target: LocalDateTime, today: LocalDate): String {
        val day = target.format(if (target.year == today.year) whenDay else whenDayYear)
        return if (target.toLocalTime() == LocalTime.MIDNIGHT) day else "$day, %d:%02d".format(target.hour, target.minute)
    }

    // ---- Il pacco ----

    /** Quanti dei 4 passi (Spedito, In viaggio, In consegna, Arrivato) sono fatti. */
    fun parcelSteps(word: ParcelWord): Int = when (word) {
        ParcelWord.IN_VIAGGIO, ParcelWord.PROBLEMA -> 2
        ParcelWord.IN_CONSEGNA, ParcelWord.DA_RITIRARE -> 3
        ParcelWord.CONSEGNATO -> 4
    }

    const val PARCEL_STEPS = 4

    /** Per quanti giorni dopo la consegna il blocco spunta da solo la riga sopra (poi la si può togliere in pace). */
    const val TICK_DAYS = 2L

    /**
     * Arrivato il pacco, la spunta subito sopra il blocco si mette da sola (proposta 2: «Cuffie per Luca» ☐ › ☑).
     * Null = niente da cambiare (sopra non c'è una spunta, o è già fatta).
     */
    fun tickAbove(text: String, index: Int): String? {
        val above = NoteLines.parse(text).getOrNull(index - 1) ?: return null
        if (above.kind != NoteLines.Kind.CHECK || above.done) return null
        return NoteLines.toggle(text, above.index)
    }

    // ---- L'abitudine ----

    /** Quanti giorni mostra il blocco dell'abitudine. */
    const val HABIT_DAYS = 30

    /** La riga sotto i quadratini: «Serie 4 · 22 su 30 giorni» (settimanale: «3 su 4 questa settimana · 22 su 30 giorni»). */
    fun habitLine(h: Habit, today: LocalDate): String {
        val last = h.lastDays(today, HABIT_DAYS).count { it.second }
        val head = if (h.weekly) "${h.weekCount(today)} su ${h.perWeek} questa settimana" else when (val s = h.streak(today)) {
            0 -> "Nessuna serie"
            1 -> "1 giorno di fila"
            else -> "$s giorni di fila"
        }
        return "$head · $last su $HABIT_DAYS giorni"
    }

    /** Il testo leggibile fuori dall'editor (PDF, Cerca, Condividi, Ascolta). */
    fun readable(line: String, data: NotesData? = runCatching { NotesStore.data.value }.getOrNull(), today: LocalDate = LocalDate.now()): String? = when (type(line)) {
        Type.PARCEL -> data?.parcels?.firstOrNull { it.id == id(line) }?.let { p -> "Pacco: ${p.title}" } ?: "Pacco"
        Type.HABIT -> data?.habits?.firstOrNull { it.id == id(line) }?.let { h -> "Abitudine: ${h.title}" } ?: "Abitudine"
        Type.COUNT -> target(line)?.let { t ->
            val c = count(t, today)
            "Quanto manca: " + listOf(c.number, c.word).filter { it.isNotEmpty() }.joinToString(" ") + " (" + countDetail(t, today) + ")"
        } ?: "Quanto manca"
        null -> null
    }
}
