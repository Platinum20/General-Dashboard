package com.platinum20.dashboard.autofill

import com.platinum20.dashboard.notes.Carrier
import com.platinum20.dashboard.notes.QuickParse
import java.time.LocalDate
import java.time.LocalDateTime

/** Da che tipo di app arriva un messaggio: decide cosa vale la pena cercarci dentro. */
enum class SourceKind { PAYMENT, MAIL, SMS, SHOP, CHAT, OTHER }

/** Un messaggio da leggere: una notifica o un SMS, già ridotto a testo. */
data class Incoming(
    val app: String,
    val kind: SourceKind,
    val title: String,
    val text: String,
    val at: LocalDateTime,
)

/** Qualcosa che Canvas ha trovato da solo e che può diventare un pacco o un promemoria. */
sealed interface Found {
    /** Lo stesso pacco visto due volte ha la stessa chiave. */
    val key: String

    data class NewParcel(
        val title: String,
        val code: String,
        val expected: LocalDate?,
        /** Lasciato in un punto di ritiro: dove, "" se non lo dice. */
        val pickup: String? = null,
        /** "fra le 14 e le 16", se la notifica dice la fascia. */
        val window: String? = null,
        /** Un reso: torna al venditore. */
        val returning: Boolean = false,
    ) : Found {
        override val key get() = "p:" + code.ifEmpty { title.lowercase() }
    }

    data class Delivered(val code: String) : Found {
        override val key get() = "c:$code"
    }

    data class Deadline(val title: String, val due: LocalDateTime) : Found {
        override val key get() = "d:${title.lowercase()}:${due.toLocalDate()}"
    }
}

/**
 * Legge notifiche e SMS e ci trova pacchi in arrivo e scadenze.
 * Funzione pura, niente rete: tutto quello che legge resta sul telefono.
 * I soldi non si leggono più (1.447, Antonio): niente spese dalle notifiche e le app di banche e pagamenti si ignorano.
 */
object Extractor {
    private const val B0 = "(?<![\\p{L}\\d])"
    private const val B1 = "(?![\\p{L}\\d])"
    private fun rx(p: String) = Regex("$B0(?:$p)$B1", RegexOption.IGNORE_CASE)

    // --- Pacchi ---

    private val parcelWords = rx(
        "spedit[oa]|spedizion[ei]|pacc(?:o|hi)|consegn[a-z]*|tracking|tracciament[oi]|corriere|shipped|shipment|delivery|" +
            "out for delivery|in transito|in arrivo|arriver[àa]|locker|punto di ritiro|lettera di vettura"
    )
    // "Sarà consegnato" è ancora in viaggio: conta solo il passato.
    private val deliveredWords = rx("(?<!sar[àa] |verr[àa] |essere |be |will be )(?:consegnat[oa]|delivered|ritirat[oa])|lasciato (?:in|al|presso)")
    private val codeAfterLabel = Regex(
        "(?:tracking(?: number| code| n\\.?)?|codice (?:di )?(?:tracciamento|spedizione|tracking)|numero (?:di )?(?:tracciamento|spedizione)|" +
            "lettera di vettura|ldv|n\\.? ?spedizione|spedizione n\\.?|spedizione numero)\\s*[:#n.°º]*\\s*([A-Z0-9]{8,30})",
        RegexOption.IGNORE_CASE,
    )
    private val expectedWords = rx("consegna (?:prevista|stimata|programmata)|arriver[àa]|in arrivo|arriving|expected|sar[àa] consegnat[oa]|in consegna")
    private val amazonShipped = Regex("(?:spedit[oa]|in consegna(?: oggi)?|in arrivo(?: oggi| domani)?|arriver[àa][^:]{0,20}|shipped|arriving[^:]{0,20})\\s*:\\s*(.+)", RegexOption.IGNORE_CASE)

    // --- Scadenze e appuntamenti ---

    private val billWords = rx("scad(?:e|enza|r[àa]|ono|uta)|entro (?:il|e non oltre)|da pagare|pagamento entro|termine ultimo|due date|due on")
    // Abbonamenti: il rinnovo automatico o la fine della prova gratuita, da sapere prima dell'addebito.
    private val renewalWords = rx(
        "si rinnover[àa]|verr[àa] rinnovat[oa]|rinnovo automatico|rinnovo (?:del|dell'|della)? ?(?:tuo )?(?:abbonamento|piano|iscrizione)|" +
            "prova(?: gratuita)? (?:termina|finisce|scade)|periodo di prova (?:termina|finisce|scade)|trial ends|renews on|will renew|subscription renews"
    )
    private val bookingWords = rx(
        "prenotazion[ei]|prenotat[oa]|appuntament[oi]|visita|volo|partenza|check.?in|biglietto|biglietti|evento|concerto|" +
            "udienza|esame|colloquio|reservation|booking|flight|appointment|ritiro"
    )
    private val dateToken = rx(
        "\\d{1,2}/\\d{1,2}(?:/\\d{2,4})?|\\d{1,2} (?:gennaio|febbraio|marzo|aprile|maggio|giugno|luglio|agosto|settembre|ottobre|novembre|dicembre|" +
            "gen|feb|mar|apr|mag|giu|lug|ago|set|ott|nov|dic)|domani|dopodomani|luned[iì]|marted[iì]|mercoled[iì]|gioved[iì]|venerd[iì]|sabato|domenica"
    )

    fun extract(msg: Incoming): List<Found> {
        // Chat e app di banche o pagamenti non si leggono affatto.
        if (msg.kind == SourceKind.CHAT || msg.kind == SourceKind.PAYMENT) return emptyList()
        // Banche e pagamenti anche quando il nome del pacchetto non lo dice: il nome dell'app (Revolut, Conio)
        // o il mittente della mail (titolo della notifica di Gmail) bastano. Lì ci sono solo offerte.
        if (isPaymentSender(msg.app) || (msg.kind == SourceKind.MAIL && isPaymentSender(msg.title))) return emptyList()
        val full = clean("${msg.title}\n${msg.text}")
        if (full.isBlank()) return emptyList()
        val out = mutableListOf<Found>()

        parcel(msg, full)?.let { out += it }
        if (out.isEmpty()) deadline(msg, full)?.let { out += it }
        return out
    }

    private fun parcel(msg: Incoming, text: String): Found? {
        val code = codeAfterLabel.find(text)?.groupValues?.get(1)?.uppercase()?.takeIf { c -> c.any { it.isDigit() } }
            ?: Carrier.findCode(text)
        val isAmazon = msg.app.contains("amazon", true)
        if (code != null) {
            // Lasciato in un locker o in un punto di ritiro non è consegnato: è da andare a prendere (idea 21).
            val pickup = pickupPlace(text)
            if (pickup == null && deliveredWords.containsMatchIn(text)) return Found.Delivered(code)
            if (!parcelWords.containsMatchIn(text) && msg.kind != SourceKind.SHOP) return null
            val carrier = Carrier.detect(code)
            val who = if (carrier != Carrier.OTHER) carrier.label else msg.app
            return Found.NewParcel("Pacco $who", code, expected(text, msg.at), pickup, window(text), returnWords.containsMatchIn(text))
        }
        // Amazon spesso non mostra il codice: basta il nome dell'articolo.
        if (isAmazon && !deliveredWords.containsMatchIn(text)) {
            val item = amazonShipped.find(text)?.groupValues?.get(1)?.lineSequence()?.firstOrNull()?.let(::itemName)
            if (!item.isNullOrBlank()) return Found.NewParcel(item, "", expected(text, msg.at), window = window(text), returning = returnWords.containsMatchIn(text))
        }
        return null
    }

    /**
     * Il punto di ritiro, se il pacco è lì ad aspettare: "Locker Via Roma", "" se non dice quale; null se non è
     * in un punto di ritiro (o è già stato ritirato).
     */
    fun pickupPlace(text: String): String? {
        if (!pickupWords.containsMatchIn(text) || pickedUp.containsMatchIn(text)) return null
        return pickupName.find(text)?.value?.trim()?.trimEnd('.', ',', ';', ':')?.take(40)?.trim().orEmpty()
    }

    /** "fra le 14 e le 16", "dalle 9 alle 13", "tra le 14:00 e le 16:30": la fascia della consegna. */
    fun window(text: String): String? {
        val m = windowRx.find(text) ?: return null
        fun hour(h: String, mm: String) = if (mm.isEmpty() || mm == "00") h.trimStart('0').ifEmpty { "0" } else "${h.trimStart('0').ifEmpty { "0" }}:$mm"
        val g = m.groupValues
        val (h1, m1, h2, m2) = if (g[1].isNotEmpty()) g.subList(1, 5) else g.subList(5, 9)
        if ((h1.toIntOrNull() ?: 99) > 23 || (h2.toIntOrNull() ?: 99) > 23) return null
        return "fra le ${hour(h1, m1)} e le ${hour(h2, m2)}"
    }

    private val pickupWords = rx(
        "locker|punto di ritiro|punto ritiro|fermopoint|punto poste|in giacenza|pronto per il ritiro|disponibile per il ritiro|" +
            "da ritirare|ritiralo|puoi ritirarlo|ritirarlo entro|pick.?up point|ready for pick.?up"
    )
    private val pickedUp = rx("(?<!pronto per essere |pu[oò] essere |da essere )ritirat[oa]|picked up")
    private val pickupName = Regex(
        "(?:amazon )?(?:locker|punto (?:di )?ritiro|fermopoint|punto poste|ufficio postale|inpost)[^\n.;]{0,30}",
        RegexOption.IGNORE_CASE,
    )
    private val windowRx = Regex(
        "(?:fra|tra) le (\\d{1,2})(?:[:.](\\d{2}))? e le (\\d{1,2})(?:[:.](\\d{2}))?|dalle (\\d{1,2})(?:[:.](\\d{2}))? alle (\\d{1,2})(?:[:.](\\d{2}))?",
        RegexOption.IGNORE_CASE,
    )
    private val returnWords = rx("reso|restituzione|rimborso del reso|return(?:ed)?|etichetta di reso")

    /** "Consegna prevista il 24 ottobre", "arriverà domani": la data attesa, se c'è. */
    private fun expected(text: String, now: LocalDateTime): LocalDate? {
        val m = expectedWords.find(text) ?: return null
        val window = text.substring(m.range.first, minOf(text.length, m.range.last + 40))
        if (Regex("${B0}oggi$B1|today", RegexOption.IGNORE_CASE).containsMatchIn(window) && !dateToken.containsMatchIn(window)) return now.toLocalDate()
        if (!dateToken.containsMatchIn(window)) return null
        return QuickParse.parse(window.replace(Regex("\\d{1,2}[:.]\\d{2}"), ""), now).due?.toLocalDate()
            ?.takeIf { !it.isBefore(now.toLocalDate()) && it.isBefore(now.toLocalDate().plusDays(60)) }
    }

    private fun deadline(msg: Incoming, text: String): Found.Deadline? {
        if (msg.kind == SourceKind.PAYMENT) return null
        // L'oggetto è il titolo (posta) o la prima riga del testo (notifica di Gmail, SMS).
        if (isPromo(msg.title + "\n" + msg.text.lineSequence().firstOrNull().orEmpty())) return null
        val trigger = renewalWords.find(text) ?: billWords.find(text) ?: bookingWords.find(text) ?: return null
        val renewal = renewalWords.containsMatchIn(text)
        // La data va cercata vicino alla parola chiave, non in tutta la mail.
        val window = text.substring(maxOf(0, trigger.range.first - 30), minOf(text.length, trigger.range.last + 60))
        val dateMatch = dateToken.find(window) ?: return null
        val parsed = QuickParse.parse(window.substring(maxOf(0, dateMatch.range.first - 4)), msg.at).due ?: return null
        if (!parsed.isAfter(msg.at) || parsed.isAfter(msg.at.plusDays(400))) return null
        // Senza anno una data passata diventa quella dell'anno prossimo: troppo lontana, è quasi sempre il passato.
        val hasYear = Regex("\\d{1,2}/\\d{1,2}/\\d{2,4}|\\d{4}").containsMatchIn(window)
        if (!hasYear && parsed.isAfter(msg.at.plusDays(200))) return null
        val subject = msg.text.lineSequence().map { clean(it) }.firstOrNull { it.isNotEmpty() } ?: clean(msg.title)
        val from = listOf(msg.app, msg.title).map { tidyName(it) }
            .firstOrNull { it.isNotEmpty() && it.length <= 24 && !it.equals(subject, true) && !genericApps.matches(it) }
        return Found.Deadline(shortTitle(subject, from, renewal).ifEmpty { msg.app }, parsed)
    }

    /** Oggetti da pubblicità: offerte e inviti non sono scadenze vere ("Il Black Friday è quasi arrivato"). */
    private val promoWords = rx(
        "black friday|cyber monday|gratis|omaggio|in regalo|scont[oi]|offert[ae]|promo(?:zion[ei])?|coupon|cashback|" +
            "invit[oa]|invita|guadagna|vantaggi|esclusiv[oa]|\\d+ ?%"
    )

    /** Vero se il titolo o l'oggetto è quello di una pubblicità: non diventa una data. */
    fun isPromo(subject: String): Boolean = promoWords.containsMatchIn(subject)

    private val genericApps = Regex("gmail|outlook|posta|mail|e-?mail|messaggi|sms|yahoo mail|proton ?mail", RegexOption.IGNORE_CASE)
    private val subjectPrefix = Regex(
        "^(?:(?:re|r|fwd?|i|inoltro|scadenza|rinnovo|promemoria|reminder|avviso|importante|attenzione|info)\\s*:\\s*)+",
        RegexOption.IGNORE_CASE,
    )
    /** Un nome di servizio: parole che iniziano con la maiuscola ("Metal", "Claude Pro", "Disney+"). */
    private const val NAME = "([\\p{Lu}\\d][\\p{L}\\d+&.'’-]*(?: [\\p{Lu}\\d][\\p{L}\\d+&.'’-]*){0,2})"
    // Le parole chiave senza maiuscole/minuscole, il nome invece sì: deve restare maiuscolo.
    private val trialOf = Regex("(?i:prova(?: gratuita)?|periodo di prova|trial)(?: (?i:di|a|al|per|del|della|dello|of|on|for))? $NAME")
    private val subscriptionOf = Regex("(?i:abbonamento|iscrizione|piano|subscription)(?: (?i:a|al|all'|di|del|per|to))? $NAME")
    private val endingWords = rx("annullat[oa]|disdett[oa]|cancellat[oa]|cancel+ed|terminat?[oa]?|termina|finisce|scad[a-z]*|sospes[oa]|ends?")
    private val possessive = Regex("^(?:il tuo|la tua|i tuoi|le tue|il vostro|la vostra|your)\\s+", RegexOption.IGNORE_CASE)
    private val dangling = Regex("(?:\\s+(?:il|lo|la|l'|i|gli|le|per|entro|del|della|dal|di|da|alle|a|in|on|by|for|at|e|ed|,|-|:|·))+$", RegexOption.IGNORE_CASE)

    /**
     * L'oggetto di una mail diventa un titolo corto da una riga, senza "Scadenza:" (lo dice già il conto alla rovescia):
     * "La tua prova gratuita di Metal" diventa "Fine prova Metal", "Il tuo abbonamento a Claude Pro è stato annullato"
     * diventa "Claude Pro termina". Vale anche per i titoli già salvati dalle versioni prima.
     */
    fun shortTitle(raw: String, from: String? = null, renewal: Boolean = false): String {
        val s = clean(raw).replace("…", " ").trim().replace(subjectPrefix, "").replace(possessive, "").trim()
        fun name(m: MatchResult) = m.groupValues[1].trim(' ', '.', ',', '-').replaceFirstChar { it.uppercase() }
        trialOf.find(s)?.takeIf { val n = it.groupValues[1]; !n.first().isDigit() && endingWords.find(n)?.range?.first != 0 }
            ?.let { return "Fine prova ${name(it)}" }
        subscriptionOf.find(s)?.let { m ->
            val n = name(m)
            return when {
                renewal || s.contains("rinnov", true) || s.contains("renew", true) -> "Rinnovo $n"
                endingWords.containsMatchIn(s) -> "$n termina"
                else -> "Abbonamento $n"
            }
        }
        Regex("${B0}(bolletta|fattura|bollo|multa|rata|canone)$B1", RegexOption.IGNORE_CASE).find(s)?.let { m ->
            val what = m.value.lowercase().replaceFirstChar { it.uppercase() }
            if (from != null) return "$what $from"
        }
        if (renewal && !s.contains("rinnov", true)) {
            // Un oggetto che è solo il nome del servizio ("Spotify Premium") dice di più del mittente.
            val isName = s.length <= 24 && s.split(' ').all { w -> w.firstOrNull()?.let { it.isUpperCase() || it.isDigit() } == true }
            (if (isName) s else from)?.let { return "Rinnovo $it" }
        }
        // Il resto: via "il tuo", via la data (la dice già la riga sotto) e quello che viene dopo una virgola.
        var t = s
        dateToken.find(t)?.takeIf { it.range.first > 3 }?.let { t = t.substring(0, it.range.first) }
        t = t.split(Regex("\\s*[,;|!?(\\[]\\s*|\\s+[-–—]\\s+|:\\s+")).firstOrNull { it.isNotBlank() }.orEmpty().trim()
        t = t.replace(dangling, "").trim()
        return shorten(t).replaceFirstChar { it.uppercase() }
    }

    /** Al massimo 32 caratteri, tagliati fra due parole e senza puntini: deve stare su una riga. */
    private fun shorten(s: String, max: Int = 32): String {
        if (s.length <= max) return s
        val cut = s.take(max + 1).substringBeforeLast(' ').ifEmpty { s.take(max) }
        return cut.replace(dangling, "").trim()
    }

    /**
     * Il nome di un articolo come lo scrivono i negozi ("STAMPATEK Tazza Regalo Personalizzata…“") diventa
     * corto e pulito ("Tazza regalo"): via virgolette, marca in maiuscolo e tutto quello dopo le prime parole.
     */
    fun itemName(raw: String): String {
        var s = clean(raw).replace(Regex("[\"“”„«»‘’`]|…|\\.{3}"), " ").replace(Regex("\\s+"), " ").trim(' ', '.', '-', ',', ':')
        s = s.split(Regex("\\s*[,;|(\\[/]\\s*|\\s+[-–—]\\s+|\\s+(?:con|per|with|for)\\s+", RegexOption.IGNORE_CASE))
            .firstOrNull { it.isNotBlank() }.orEmpty().trim()
        var words = s.split(' ').filter { it.isNotBlank() }
        // "STAMPATEK Tazza": la marca tutta maiuscola in testa non dice cos'è.
        if (words.size > 1 && words[0].length >= 3 && words[0].all { !it.isLetter() || it.isUpperCase() } && words[1].any { it.isLowerCase() }) {
            words = words.drop(1)
        }
        // I codici dei modelli ("WH-1000XM5") e le misure non servono a riconoscerlo.
        words = words.takeWhile { w -> w.none { it.isDigit() } }.ifEmpty { words.take(1) }
        // Due parole che dicono cos'è bastano ("Tazza regalo", "Lampada da tavolo"): dopo di solito c'è la marca.
        var content = 0
        words = words.takeWhile { w -> (content < 2).also { if (it && w.lowercase() !in linkWords) content++ } }
        return words.mapIndexed { i, w ->
            // "Regalo" è una parola, "Sony" o "Bluetooth" sono nomi: le parole italiane finiscono quasi sempre in vocale.
            val titleCase = w.length > 1 && w[0].isUpperCase() && w.drop(1).all { !it.isLetter() || it.isLowerCase() } &&
                w.last().lowercaseChar() in "aeiouàèéìòù"
            when {
                i == 0 && w.all { !it.isLetter() || it.isUpperCase() } && w.length > 3 -> w.lowercase().replaceFirstChar { it.uppercase() }
                i == 0 -> w.replaceFirstChar { it.uppercase() }
                titleCase -> w.lowercase()
                else -> w
            }
        }.joinToString(" ").replace(dangling, "")
    }

    private val linkWords = setOf("da", "di", "del", "della", "dei", "a", "in", "e", "of", "the")

    private val emoji = Regex("[\\p{So}\\p{Cs}\\uFE0F\\u200D]")

    private fun clean(s: String) = s.replace(emoji, " ").replace(Regex("[ \\t ]+"), " ").trim()

    /** Nome pulito di un mittente: "AMAZON ITALIA S.R.L." diventa "Amazon Italia". */
    fun tidyName(raw: String): String {
        var s = clean(raw).substringBefore('*').trim(' ', '.', '-', ',', ':')
        s = s.replace(Regex("\\s+(?:s\\.?r\\.?l\\.?s?|s\\.?p\\.?a\\.?|s\\.?n\\.?c\\.?|s\\.?a\\.?s\\.?|ltd|gmbh|inc)\\.?$", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("\\s+\\d{4,}.*$"), "").trim()
        if (s.length > 3 && s == s.uppercase() && s.any { it.isLetter() }) {
            s = s.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        }
        return s.take(40).trim()
    }

    // --- Da che app arriva ---

    private val chatApps = listOf(
        "com.whatsapp", "org.telegram", "org.thoughtcrime.securesms", "com.facebook.orca", "com.instagram", "com.discord",
        "com.snapchat", "com.viber", "jp.naver.line", "com.skype", "com.microsoft.teams", "com.slack", "com.google.android.apps.dynamite",
    )
    private val smsApps = listOf("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms", "com.android.messaging", "com.textra")
    private val mailApps = listOf("com.google.android.gm", "com.microsoft.office.outlook", "com.yahoo.mobile.client.android.mail", "ch.protonmail", "com.samsung.android.email", "me.bluemail", "com.libero.mail", "it.italiaonline")
    private val shopApps = listOf(
        "com.amazon", "com.ebay", "com.zalando", "com.alibaba.aliexpresshd", "com.einnovation.temu", "com.zzkko", "com.vinted", "it.subito",
        "it.poste.posteitaliane", "posteitaliane.posteapp.appposteitaliane", "com.brt", "it.brt", "com.gls", "it.gls", "com.dhl", "de.dhl", "com.ups", "com.fedex",
        "it.sda", "com.inpost", "com.packlink", "com.parcelsapp",
    )
    private val paymentHints = listOf(
        "revolut", "satispay", "paypal", "wallet", "bank", "banca", "banco", "n26", "number26", "hype", "fineco", "intesa", "latuabanca",
        "unicredit", "bper", "ingdirect", "postepay", "bancoposta", "nexi", "amex", "americanexpress", "mediolanum", "widiba",
        "credem", "bnl", "isybank", "buddybank", "illimity", "webank", "chebanca", "it.mps.", "bancasella", "bancobpm", "youapp", "bunq", "com.wise",
        "transferwise", "curve", "lydia", "monzo", "vivid", "trade.republic", "traderepublic", "tinaba", "flowe", "paysafe", "klarna", "scalapay",
        "conio",
    )

    /** Banche e pagamenti nel mittente di una mail ("Revolut", "Team Conio", "no-reply@revolut.com"): non si leggono. */
    fun isPaymentSender(vararg names: String): Boolean {
        val words = names.flatMap { it.lowercase().split(Regex("[^a-z0-9]+")) }.filter { it.isNotEmpty() }.toSet()
        return paymentHints.any { it in words }
    }

    /** Il tipo di app dal nome del pacchetto: chat, banche e pagamenti si ignorano, negozi e corrieri si leggono. */
    fun kindOf(packageName: String): SourceKind {
        val p = packageName.lowercase()
        return when {
            chatApps.any { p.startsWith(it) } -> SourceKind.CHAT
            smsApps.any { p.startsWith(it) } -> SourceKind.SMS
            mailApps.any { p.startsWith(it) } -> SourceKind.MAIL
            paymentHints.any { p.contains(it) } -> SourceKind.PAYMENT
            shopApps.any { p.startsWith(it) } -> SourceKind.SHOP
            else -> SourceKind.OTHER
        }
    }
}
