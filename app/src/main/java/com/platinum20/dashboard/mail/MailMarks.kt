package com.platinum20.dashboard.mail

import java.time.LocalDate

/**
 * I segni nelle righe della posta (versione 5 delle scelte del 1 dicembre): più mail dello stesso argomento in una
 * riga («3 mail»), «scade il 15» in arancio, la prima riga del testo, «pacco in Agenda». Pura, per i test.
 */
object MailMarks {
    private val prefixRx = Regex("""^\s*((re|r|fwd|fw|i|inoltra)\s*:\s*)+""", RegexOption.IGNORE_CASE)
    private val dueRx = Regex(
        """\b(?:entro(?:\s+(?:il|e\s+non\s+oltre\s+il))?|scade(?:nza)?(?:\s+(?:il|al))?|da\s+pagare\s+entro\s+il)\s+(\d{1,2})(?:\s*[/.-]\s*(\d{1,2})|\s+(gennaio|febbraio|marzo|aprile|maggio|giugno|luglio|agosto|settembre|ottobre|novembre|dicembre))?""",
        RegexOption.IGNORE_CASE,
    )
    private val months = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")

    /** L'argomento senza «Re:» e «Fwd:», per mettere insieme le mail di una conversazione. */
    fun topic(subject: String): String = subject.replace(prefixRx, "").trim().lowercase()

    /** Le mail in conversazioni, dalla più recente; ognuna con quante sono. */
    fun threads(mail: List<MailMessage>): List<Pair<MailMessage, Int>> =
        mail.groupBy { topic(it.subject) }.values.map { g -> g.maxBy { it.at } to g.size }.sortedByDescending { it.first.at }

    /** Il giorno entro cui pagare o rispondere, se il testo lo dice ed è ancora da venire: «scade il 15». */
    fun due(text: String, today: LocalDate): String? {
        val m = dueRx.find(text) ?: return null
        val day = m.groupValues[1].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
        val month = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 }
            ?: months.indexOf(m.groupValues[3].lowercase()).takeIf { it >= 0 }?.plus(1)
            ?: today.monthValue
        val date = runCatching { LocalDate.of(today.year, month, day) }.getOrNull()
            ?.let { if (it.isBefore(today.minusMonths(6))) it.plusYears(1) else it } ?: return null
        if (date.isBefore(today)) return null
        return if (date == today) "scade oggi" else "scade il $day" + if (month != today.monthValue) " " + months[month - 1].take(3) else ""
    }

    /** La prima riga vera del testo, sotto l'oggetto (idea 66); null se ripete l'oggetto. */
    fun firstLine(m: MailMessage): String? {
        val line = m.snippet.ifBlank { m.body }.lineSequence().map { it.trim() }.firstOrNull { it.length > 3 } ?: return null
        return line.takeIf { !it.equals(m.subject, ignoreCase = true) }
    }

    /** La mail parla di un pacco già in Agenda (lo stesso codice). */
    fun parcel(m: MailMessage, codes: List<String>): Boolean {
        val text = m.subject + "\n" + m.snippet + "\n" + m.body
        return codes.any { it.length >= 6 && it in text }
    }
}
