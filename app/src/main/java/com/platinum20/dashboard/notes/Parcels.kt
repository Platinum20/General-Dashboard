package com.platinum20.dashboard.notes

import android.net.Uri
import java.time.LocalDate

/** Un pacco in arrivo: cosa è, il codice di tracciamento e quando dovrebbe arrivare. */
data class Parcel(
    val id: Long,
    val title: String,
    val code: String = "",
    val expected: LocalDate? = null,
    val deliveredOn: LocalDate? = null,
    /** Fissato in cima a "Per dopo" (2026-11-13). */
    val pinned: Boolean = false,
    /** Lasciato in un punto di ritiro: dove ("Locker Via Roma"), "" se non lo dice (idea 21). Null = in viaggio. */
    val pickup: String? = null,
    /** La fascia oraria della consegna scritta nella notifica: "fra le 14 e le 16" (idea 23). */
    val window: String? = null,
    /** Un reso che torna al venditore, non un pacco in arrivo (idea 63). */
    val returning: Boolean = false,
    /** L'ultimo giorno con una notifica del corriere: da qui si capisce se è fermo (idea 94). Null = mai saputo. */
    val news: LocalDate? = null,
) {
    val carrier: Carrier get() = Carrier.detect(code)
    val delivered: Boolean get() = deliveredOn != null

    /** La notizia nuova del corriere sopra quello che si sapeva: quello che dice adesso vince, il resto resta. */
    fun withNews(expected: LocalDate?, pickup: String?, window: String?, returning: Boolean, on: LocalDate): Parcel =
        // Una notifica più vecchia di quello che si sa già (SMS letti dopo) non cambia niente.
        if (news != null && on.isBefore(news)) this else copy(
        expected = expected ?: this.expected,
        pickup = pickup ?: this.pickup,
        // La fascia vale solo per il giorno che diceva: con una data nuova senza fascia si toglie.
        window = window ?: this.window.takeIf { expected == null || expected == this.expected },
        returning = returning || this.returning,
        news = on,
    )

    /** Pagina di tracciamento del corriere; se il corriere non si riconosce, un tracker universale. */
    fun trackingUrl(): String? {
        if (code.isBlank()) return null
        return carrier.url.replace("{code}", Uri.encode(code))
    }
}

enum class Carrier(val label: String, val url: String) {
    AMAZON("Amazon", "https://www.amazon.it/gp/css/order-history"),
    UPS("UPS", "https://www.ups.com/track?loc=it_IT&tracknum={code}"),
    DHL("DHL", "https://www.dhl.com/it-it/home/tracking.html?tracking-id={code}&submit=1"),
    POSTE("Poste", "https://www.poste.it/cerca/index.html#/risultati-spedizioni/{code}"),
    GLS("GLS", "https://gls-group.com/IT/it/servizi-online/ricerca-spedizioni/?match={code}"),
    BRT("BRT", "https://vas.brt.it/vas/sped_det_show.hsm?Nspediz={code}"),
    OTHER("Corriere", "https://parcelsapp.com/it/tracking/{code}");

    companion object {
        /** Riconosce il corriere dalla forma del codice, quando è inconfondibile. */
        fun detect(code: String): Carrier {
            val c = code.trim().uppercase()
            return when {
                c.isEmpty() -> OTHER
                c.startsWith("TBA") || c.startsWith("AMZ") -> AMAZON
                c.startsWith("1Z") && c.length == 18 -> UPS
                Regex("[A-Z]{2}\\d{9}IT").matches(c) -> POSTE
                Regex("JJD\\d+|JVGL\\d+").matches(c) -> DHL
                else -> OTHER
            }
        }

        /** Il primo codice di tracciamento in un testo (es. una mail condivisa), se c'è. */
        fun findCode(text: String): String? {
            val patterns = listOf(
                "TBA\\d{9,12}", "1Z[0-9A-Z]{16}", "[A-Z]{2}\\d{9}IT", "JJD\\d{10,}", "JVGL\\d{8,}",
            )
            val upper = text.uppercase()
            return patterns.firstNotNullOfOrNull { Regex("(?<![0-9A-Z])$it(?![0-9A-Z])").find(upper)?.value }
        }
    }
}
