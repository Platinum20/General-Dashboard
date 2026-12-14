package com.platinum20.dashboard.autofill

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

/** Qualcosa che Canvas ha trovato da solo e che può diventare un promemoria. */
sealed interface Found {
    /** La stessa cosa vista due volte ha la stessa chiave. */
    val key: String

    data class Deadline(val title: String, val due: LocalDateTime) : Found {
        override val key get() = "d:${title.lowercase()}:${due.toLocalDate()}"
    }
}

/**
 * Legge notifiche e SMS e ci trova scadenze, prenotazioni e rinnovi.
 * Funzione pura, niente rete: tutto quello che legge resta sul telefono.
 * I soldi non si leggono più (1.447, Antonio): niente spese dalle notifiche e le app di banche e pagamenti si ignorano.
 */
object Extractor {
    private const val B0 = "(?<![\\p{L}\\d])"
    private const val B1 = "(?![\\p{L}\\d])"
    private fun rx(p: String) = Regex("$B0(?:$p)$B1", RegexOption.IGNORE_CASE)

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

        deadline(msg, full)?.let { out += it }
        return out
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
        "black friday|cyber monday|gratis|omaggio|in regalo|scont[oi]|promo(?:zion[ei])?|coupon|cashback|" +
            "invita|guadagna|vantaggi|\\d+ ?%"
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

    /** Il tipo di app dal nome del pacchetto: chat, banche e pagamenti si ignorano, i negozi si leggono. */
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
