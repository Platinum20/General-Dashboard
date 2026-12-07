package com.platinum20.dashboard.docs

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pura: la pagina Documenti come un portafoglio (Antonio, 2026-12-07, mockup B): le tessere impilate, ognuna col
 * nome e quanto manca alla scadenza sul bordo che spunta.
 */
object DocWallet {
    /** Entro questi giorni la scadenza è in arancione. */
    const val SOON_DAYS = 90L

    /** Quello che sta sul bordo della tessera, a destra del nome. */
    data class Badge(val text: String, val urgent: Boolean)

    /** Prima quello che scade prima, poi quelli senza scadenza, gli scaduti in fondo. */
    fun order(docs: List<Document>, today: LocalDate): List<Document> = docs.sortedWith(
        compareBy<Document>({ rank(it, today) }, { it.expiry ?: LocalDate.MAX }, { it.title }),
    )

    private fun rank(doc: Document, today: LocalDate) = when {
        doc.expiry == null -> 1
        doc.expiry < today -> 2
        else -> 0
    }

    /** Null senza scadenza; vicino o scaduto = arancione, lontano = solo l'anno. */
    fun badge(doc: Document, today: LocalDate): Badge? {
        val expiry = doc.expiry ?: return null
        val days = ChronoUnit.DAYS.between(today, expiry)
        return when {
            days < 0 -> Badge("scaduto", true)
            days == 0L -> Badge("scade oggi", true)
            days == 1L -> Badge("scade domani", true)
            days <= 60 -> Badge("tra $days giorni", true)
            days <= SOON_DAYS -> Badge("tra ${ChronoUnit.MONTHS.between(today, expiry).coerceAtLeast(2)} mesi", true)
            else -> Badge("${expiry.year}", false)
        }
    }

    /** La riga in alto a destra: "6 documenti · 2 in scadenza · 1 scaduto". */
    fun line(docs: List<Document>, today: LocalDate): String {
        val badges = docs.mapNotNull { badge(it, today) }
        val expired = docs.count { it.expiry != null && it.expiry < today }
        val soon = badges.count { it.urgent } - expired
        return listOfNotNull(
            if (docs.size == 1) "1 documento" else "${docs.size} documenti",
            soon.takeIf { it > 0 }?.let { "$it in scadenza" },
            expired.takeIf { it > 0 }?.let { if (it == 1) "1 scaduto" else "$it scaduti" },
        ).joinToString(" · ")
    }
}
