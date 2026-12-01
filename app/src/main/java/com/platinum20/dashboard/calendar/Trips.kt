package com.platinum20.dashboard.calendar

/**
 * I viaggi che Google Calendar crea dalle mail (Antonio): spesso due eventi per lo stesso viaggio
 * ("Train to Pescara Centrale" e "Viaggio Taranto-Pescara Centrale, Treno Intercity 612, …"). Qui diventano
 * uno solo, e sulla linea del tempo due punti: la partenza e l'arrivo. Treni, voli, bus e traghetti (2026-11-30,
 * Antonio: "tutto quello che succede con i treni anche per aerei, bus e il resto"). Logica pura, per i test.
 */

/**
 * Con cosa si viaggia: il nome nelle righe ("Volo per Roma", "Bus da Bari"), da quanto prima compare la notifica
 * viva ([leadMs]: al volo si arriva prima) e se c'è un ritardo dal vivo da leggere ([live]: solo ViaggiaTreno, gratis).
 */
enum class TripMode(val noun: String, val leadMs: Long, val live: Boolean) {
    TRAIN("Treno", 60 * 60_000L, true),
    FLIGHT("Volo", 3 * 60 * 60_000L, false),
    BUS("Bus", 60 * 60_000L, false),
    FERRY("Traghetto", 2 * 60 * 60_000L, false),
}

/**
 * Un viaggio letto dagli eventi: [from] null se non si sa da dove parte. [train] = il mezzo ("Intercity 612",
 * "AZ 1234", "FlixBus 2071"), [coach] e [seat] dal biglietto ("Carr 8, Posti, 11D"; per il traghetto la cabina),
 * [terminal] e [gate] solo dei voli; null se non ci sono.
 */
data class Trip(
    val from: String?,
    val to: String,
    val train: String?,
    val coach: String? = null,
    val seat: String? = null,
    val mode: TripMode = TripMode.TRAIN,
    val terminal: String? = null,
    val gate: String? = null,
    /** Dove si cambia, quando il viaggio intero ha anche le sue tratte nel calendario: "Bari Centrale". */
    val via: List<String> = emptyList(),
)

object Trips {
    /** Le parole di ogni mezzo, in italiano e come le scrive Google in inglese. */
    private val words = listOf(
        TripMode.TRAIN to "Train|Treno",
        TripMode.FLIGHT to "Flight|Volo|Aereo",
        TripMode.BUS to "Bus|Autobus|Pullman|Coach|FlixBus|Itabus",
        TripMode.FERRY to "Ferry|Traghetto|Nave|Aliscafo|Boat",
    )
    private val any = words.joinToString("|") { it.second }
    /** "Train to X", "Volo per X", "Bus a X": il nome di Google o scritto a mano. */
    private val goingTo = Regex("""^\s*($any)\s+(?:to|per|a)\s+(.+?)\s*$""", RegexOption.IGNORE_CASE)
    /** "Volo da Bari a Milano", "Treno da Taranto per Pescara". */
    private val fromTo = Regex("""^\s*($any)\s+(?:da|from)\s+(.+?)\s+(?:a|per|to)\s+(.+?)\s*$""", RegexOption.IGNORE_CASE)
    /** Trenitalia: "Viaggio Taranto-Pescara Centrale, Treno Intercity 612, …"; lo stesso con Bus, Volo, Traghetto. */
    private val viaggio = Regex("""^\s*Viaggio\s+(.+?)\s*-\s*(.+?)\s*,.*?\b($any)\b""", RegexOption.IGNORE_CASE)
    /**
     * Itabus e simili (Antonio, 2026-11-30): "Taranto (Terminal Cimino) → Pescara", senza dire il mezzo. Il mezzo
     * lo dicono le note o il luogo ([hintMode]: "Raggiungi la fermata…" = bus); se tacciono, resta un evento.
     */
    private val bareViaggio = Regex("""^\s*Viaggio\s+([^,]+?)\s*-\s*([^,]+?)\s*$""", RegexOption.IGNORE_CASE)
    /** Le tratte nelle note Trenitalia: "Arrivo a: Bari Centrale, Ore: 19:27". */
    private val legArrival = Regex("""Arrivo a:?\s*([^,\n]+?)\s*,\s*Ore""", RegexOption.IGNORE_CASE)
    private val arrow = Regex("""^\s*(.+?)\s*(?:→|->|➔|⟶)\s*(.+?)\s*$""")
    /** Il codice del volo fra parentesi in coda al nome di Google: "Flight to Rome (AZ 1234)". */
    private val tailCode = Regex("""\s*\(([^()]*)\)\s*$""")

    private fun modeOf(word: String): TripMode =
        words.firstOrNull { (_, w) -> Regex("^(?:$w)$", RegexOption.IGNORE_CASE).matches(word) }?.first ?: TripMode.TRAIN

    /** Mezzo, partenza (se scritta nel titolo) e arrivo; null se il titolo non è un viaggio. */
    /** Il mezzo dalle note o dal luogo di un viaggio "A → B"; null se non si capisce. */
    private fun hintMode(hint: String): TripMode? = when {
        Regex("""\b(fermata|autobus|bus|pullman|flixbus|itabus|autostazione)\b""", RegexOption.IGNORE_CASE).containsMatchIn(hint) -> TripMode.BUS
        Regex("""\b(volo|flight|aeroporto|airport|gate|imbarco)\b""", RegexOption.IGNORE_CASE).containsMatchIn(hint) -> TripMode.FLIGHT
        Regex("""\b(traghetto|porto|nave|ferry)\b""", RegexOption.IGNORE_CASE).containsMatchIn(hint) -> TripMode.FERRY
        Regex("""\b(treno|binario|stazione|carrozza)\b""", RegexOption.IGNORE_CASE).containsMatchIn(hint) -> TripMode.TRAIN
        else -> null
    }

    /** [hint] = note e luogo dell'evento, per capire il mezzo di un "A → B". */
    private fun read(title: String, hint: String = ""): Triple<TripMode, String?, String>? {
        explicit(title)?.let { return it }
        // Solo se note o luogo dicono che è un viaggio: "Casa → Ufficio" scritto a mano resta un evento.
        val guessed = hintMode(hint) ?: return null
        arrow.find(title)?.let { return Triple(guessed, it.groupValues[1].trim(), clean(it.groupValues[2])) }
        // "Viaggio Modena - Taranto" (Samsung Calendar, Antonio 2026-11-30): il mezzo sta nelle note ("Treno: FR 8809").
        bareViaggio.find(title)?.let { return Triple(guessed, it.groupValues[1].trim(), clean(it.groupValues[2])) }
        return null
    }

    /** Un titolo che dice il mezzo ("Bus to X", "Viaggio A-B, Treno …"). */
    private fun explicit(title: String): Triple<TripMode, String?, String>? {
        viaggio.find(title)?.let { return Triple(modeOf(it.groupValues[3]), it.groupValues[1], it.groupValues[2]) }
        fromTo.find(title)?.let { return Triple(modeOf(it.groupValues[1]), clean(it.groupValues[2]), clean(it.groupValues[3])) }
        goingTo.find(title)?.let { return Triple(modeOf(it.groupValues[1]), null, clean(it.groupValues[2])) }
        return null
    }

    private fun clean(place: String): String = place.replace(tailCode, "").trim()

    /** Dove va il viaggio, se il titolo è quello di un viaggio (treno, volo, bus, traghetto); null altrimenti. */
    fun destination(title: String, hint: String = ""): String? = read(title, hint)?.third?.takeIf { it.isNotEmpty() }

    /** Con cosa si viaggia, null se il titolo non è un viaggio. */
    fun mode(title: String, hint: String = ""): TripMode? = read(title, hint)?.first

    /** Il titolo pulito: "Treno per Pescara Centrale", "Volo per Roma". */
    fun title(raw: String, hint: String = ""): String = read(raw, hint)?.let { "${it.first.noun} per ${it.third}" } ?: raw

    /**
     * Un evento per viaggio (si tiene quello con i dettagli, "Viaggio …"), con il titolo pulito e il [Trip]:
     * da dove, per dove, quale mezzo. Sulla linea del tempo diventa una riga sola, partenza e arrivo uniti
     * da una linea (Antonio: prima erano due righe staccate, "Partenza…" e "Arrivo…", e non si capiva il viaggio).
     */
    fun shape(events: List<CalendarEvent>): List<CalendarEvent> {
        val trips = events.filter { !it.allDay && destination(it.title, it.description + "\n" + it.location) != null }
        if (trips.isEmpty()) return events
        val groups = trips.groupBy { it.begin / MINUTE to it.end / MINUTE }
        // Un evento senza mezzo alla stessa ora che nomina il viaggio ("Viaggio Pescara Centrale - Taranto" accanto
        // al treno, Antonio 2026-11-30): è lo stesso viaggio, si unisce alla sua riga.
        val twins = events.filter { e ->
            !e.allDay && e !in trips && groups[e.begin / MINUTE to e.end / MINUTE]?.any { t -> twinOf(e.title, t) } == true
        }
        val kept = groups.mapValues { (key, list) -> list + twins.filter { it.begin / MINUTE to it.end / MINUTE == key } }.values.map { same ->
            // Lo stesso viaggio in due eventi ("Bus to Pescara" e "Taranto → Pescara"): una riga sola, con
            // l'evento che dice di più (partenza nel titolo), il mezzo detto a parole se c'è.
            val hint = same.joinToString("\n") { it.description + "\n" + it.location }
            val main = same.firstOrNull { viaggio.containsMatchIn(it.title) }
                ?: same.firstOrNull { read(it.title, hint)?.second != null } ?: same.first()
            val (guessed, _, to) = read(main.title, hint)!!
            val mode = same.firstNotNullOfOrNull { explicit(it.title)?.first } ?: guessed
            val from = same.firstNotNullOfOrNull { read(it.title, hint)?.second }
                // "Train to X" e "Flight to X" di Google hanno come luogo la partenza.
                ?: same.map { it.location.trim() }.firstOrNull { it.isNotEmpty() && !it.equals(to, ignoreCase = true) }
            val texts = same.flatMap { listOf(it.title, it.description) }
            main.copy(title = "${mode.noun} per $to", trip = build(mode, from, to, texts))
        }
        return (events.filter { it !in trips && it !in twins } + withoutLegs(kept)).sortedBy { it.begin }
    }

    /** [title] nomina il viaggio [trip]: la sua meta o la sua partenza, o è un "Viaggio …" senza mezzo. */
    private fun twinOf(title: String, trip: CalendarEvent): Boolean {
        val to = destination(trip.title, trip.description + "\n" + trip.location) ?: return false
        return title.trim().startsWith("Viaggio ", ignoreCase = true) || title.contains(to, ignoreCase = true)
    }

    /**
     * Il viaggio intero e le sue tratte (Modena → Taranto e, dentro, Modena → Bari e Bari → Taranto): una riga sola,
     * quella intera, con "cambio a Bari Centrale" (Antonio 2026-11-30: tre righe per lo stesso viaggio). Le tratte
     * contano solo se coprono l'intero dall'inizio alla fine.
     */
    fun withoutLegs(trips: List<CalendarEvent>): List<CalendarEvent> {
        val dropped = mutableSetOf<CalendarEvent>()
        val out = trips.map { whole ->
            val legs = trips.filter { it !== whole && it.begin >= whole.begin && it.end <= whole.end && (it.begin != whole.begin || it.end != whole.end) }
                .sortedBy { it.begin }
            val covers = legs.size >= 2 && legs.first().begin / MINUTE == whole.begin / MINUTE && legs.last().end / MINUTE == whole.end / MINUTE &&
                legs.zipWithNext().all { (a, b) -> a.end <= b.begin }
            if (whole in dropped) return@map whole
            // Anche una tratta sola che parte o arriva insieme al viaggio intero (Pescara 12:47 → Taranto e, alla
            // stessa ora, Pescara → Bari): è un pezzo dello stesso viaggio, non un secondo treno.
            val pieces = if (covers) legs else legs.filter { it.begin / MINUTE == whole.begin / MINUTE || it.end / MINUTE == whole.end / MINUTE }
            if (pieces.isEmpty()) return@map whole
            dropped += pieces
            val trip = whole.trip ?: return@map whole
            if (!covers || trip.via.isNotEmpty()) return@map whole
            whole.copy(trip = trip.copy(via = legs.dropLast(1).mapNotNull { it.trip?.to }.distinct()))
        }
        return out.filter { it !in dropped }
    }

    /** I cambi scritti nelle note: tutti gli arrivi delle tratte tranne l'ultimo ("Bari Centrale"). */
    private fun viaOf(texts: List<String>, to: String): List<String> = texts.firstNotNullOfOrNull { t ->
        legArrival.findAll(t).map { it.groupValues[1].trim() }.toList().takeIf { it.size >= 2 }
    }?.dropLast(1)?.filterNot { it.equals(to, ignoreCase = true) }?.distinct().orEmpty()

    private fun build(mode: TripMode, from: String?, to: String, texts: List<String>) = Trip(
        from, to,
        texts.firstNotNullOfOrNull { vehicle(it, mode) },
        texts.firstNotNullOfOrNull { coach(it, mode) },
        texts.firstNotNullOfOrNull(::seat),
        mode,
        terminal = if (mode == TripMode.FLIGHT) texts.firstNotNullOfOrNull { terminalRegex.find(it)?.groupValues?.get(1)?.uppercase() } else null,
        gate = if (mode == TripMode.FLIGHT) texts.firstNotNullOfOrNull { gateRegex.find(it)?.groupValues?.get(1)?.uppercase() } else null,
        via = viaOf(texts, to),
    )

    /**
     * Il viaggio di un solo evento (la sua scheda): la partenza dal titolo "Viaggio A-B", o dalle note del
     * biglietto ("partenza da Taranto"), o dal luogo. Null se non è un viaggio.
     */
    fun tripOf(title: String, location: String = "", description: String = ""): Trip? {
        val (mode, inTitle, to) = read(title, "$description\n$location") ?: return null
        if (to.isEmpty()) return null
        val from = inTitle
            ?: departure.find(description)?.groupValues?.get(1)?.trim()
            ?: location.trim().takeIf { it.isNotEmpty() && !it.equals(to, ignoreCase = true) }
        return build(mode, from, to, listOf(title, description))
    }

    /** La carrozza scritta nel biglietto: "Carr 8", "Carrozza 5" → "8"; per il traghetto la cabina. */
    fun coach(text: String, mode: TripMode = TripMode.TRAIN): String? = when (mode) {
        TripMode.TRAIN -> coachRegex.find(text)?.groupValues?.get(1)
        TripMode.FERRY -> cabinRegex.find(text)?.groupValues?.get(1)?.uppercase()
        else -> null
    }

    /** Il posto (o i posti) scritto nel biglietto: "Posti, 11D", "Posto 42d", "Seat 12A" → "11D", "42D", "12A". */
    fun seat(text: String): String? = seatRegex.find(text)?.groupValues?.get(1)?.uppercase()?.replace(Regex("""\s+"""), "")

    /** Come si chiama la carrozza per il mezzo: "Carrozza" sul treno, "Cabina" sul traghetto. */
    fun coachLabel(mode: TripMode): String = if (mode == TripMode.FERRY) "Cabina" else "Carrozza"

    /**
     * La riga sotto la durata (Antonio): "Binario 14 · Intercity 612 · Carrozza 5 · Posto 42D", con quello che c'è;
     * il binario (letto dal viaggio vivo) a sinistra del treno (Antonio, 2026-11-21). Per un volo terminal e gate
     * al posto del binario: "Terminal 1 · Gate B12 · AZ 1234 · Posto 12A". Null se non si sa niente.
     */
    fun ticketLine(trip: Trip, platform: String? = null): String? = listOfNotNull(
        platform?.let { "Binario $it" },
        trip.terminal?.let { "Terminal $it" },
        trip.gate?.let { "Gate $it" },
        trip.train,
        trip.coach?.let { "${coachLabel(trip.mode)} $it" },
        trip.seat?.let { (if ('-' in it) "Posti " else "Posto ") + it },
    ).joinToString(" · ").takeIf { it.isNotEmpty() }

    /**
     * La sigla al posto del nome del treno, nella riga sotto in Agenda (idea 60): "IC 612", "FR 9542", "R 4321".
     * Le sigle e gli altri mezzi (voli, bus) restano come sono.
     */
    fun sigla(train: String): String {
        val t = train.trim()
        sigle.forEach { (long, short) ->
            if (t.startsWith(long, ignoreCase = true) && t.length > long.length && !t[long.length].isLetter())
                return short + t.substring(long.length)
        }
        return t
    }

    private val sigle = listOf(
        "Frecciarossa" to "FR", "Frecciargento" to "FA", "Frecciabianca" to "FB", "Intercity Notte" to "ICN",
        "Intercity" to "IC", "Regionale Veloce" to "RV", "Regionale" to "R",
    )

    /** Il treno scritto nel titolo o nelle note: "Intercity 612", "Frecciarossa 9542". */
    fun trainName(text: String): String? = trainRegex.find(text)?.groupValues?.get(1)?.replace(Regex("""\s+"""), " ")

    /** Il mezzo scritto nel titolo o nelle note: il treno, il codice del volo ("AZ 1234"), il bus ("FlixBus 2071"). */
    fun vehicle(text: String, mode: TripMode): String? = when (mode) {
        TripMode.TRAIN -> trainName(text)
        TripMode.FLIGHT -> flightRegex.find(text)?.let { "${it.groupValues[1].uppercase()} ${it.groupValues[2]}" }
        TripMode.BUS -> busRegex.find(text)?.let { m -> m.groupValues[1].replaceFirstChar { it.uppercase() }.let { if (it.equals("flixbus", true)) "FlixBus" else it } + " " + m.groupValues[2] }
        TripMode.FERRY -> ferryRegex.find(text)?.groupValues?.get(1)?.replace(Regex("""\s+"""), " ")
    }

    /** Quanto dura il viaggio: "4 h 32 min", "2 h", "45 min". */
    fun duration(begin: Long, end: Long): String {
        val minutes = ((end - begin) / MINUTE).coerceAtLeast(0)
        val h = minutes / 60
        val m = minutes % 60
        // Da un giorno in su in giorni, non "169 h" (Antonio, 2026-12-01): "7 d 1 h", i minuti non contano più.
        if (h >= 24) return "${h / 24} d" + (h % 24).takeIf { it > 0 }?.let { " $it h" }.orEmpty()
        return when {
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h $m min"
        }
    }

    /** Le righe utili di un biglietto, lette dal titolo e dalle note: mezzo, carrozza, posto, codice di prenotazione. */
    fun details(title: String, description: String): List<Pair<String, String>> {
        val text = "$title\n$description"
        val mode = mode(title, description) ?: TripMode.TRAIN
        return listOfNotNull(
            vehicle(text, mode)?.let { mode.noun to it },
            coach(text, mode)?.let { coachLabel(mode) to it },
            seat(text)?.let { "Posto" to it },
            pnr(text)?.let { "PNR" to it },
        )
    }

    /** Il codice della prenotazione: "PNR BG6GF5", "Codice prenotazione: K7Q2LM", "Booking reference ABC123". */
    fun pnr(text: String): String? =
        Regex("""PNR\s*:?\s*([A-Z0-9]{5,8})""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.uppercase()
            ?: bookingRegex.find(text)?.groupValues?.get(1)

    /**
     * Le note senza i testi automatici di Google ("Per visualizzare informazioni dettagliate…", "Questo evento
     * è stato creato a partire da un'email…") e i loro link: restano solo le note vere.
     */
    fun cleanDescription(description: String): String =
        description.split(Regex("""\n\s*\n"""))
            .filterNot { p ->
                val t = p.trim()
                t.startsWith("Per visualizzare informazioni dettagliate", ignoreCase = true) ||
                    t.startsWith("Questo evento è stato creato", ignoreCase = true) ||
                    t.startsWith("To see detailed information", ignoreCase = true) ||
                    t.startsWith("This event was created", ignoreCase = true)
            }
            .joinToString("\n\n")
            .trim()

    private val flightRegex = Regex("""(?:\(|\b(?:Volo|Flight)\s+)([A-Z0-9]{2})\s?(\d{1,4})\b""")
    private val busRegex = Regex("""\b(FlixBus|Itabus|Marino|Baltour|Autobus|Bus|Linea)\s+(?:n\.?\s*)?(\d{1,5})\b""", RegexOption.IGNORE_CASE)
    private val ferryRegex = Regex("""\b((?:Moby|Tirrenia|GNV|Grimaldi|SNAV|Corsica Ferries|Caronte|Liberty Lines|Siremar|Laziomar|Medmar)(?:\s+[A-Z][a-z]+)?)""")
    private val cabinRegex = Regex("""\bCabina\s*(\d+[A-Z]?)""", RegexOption.IGNORE_CASE)
    private val terminalRegex = Regex("""\bTerminal\s*([A-Z]?\d+[A-Z]?|[A-Z])\b""", RegexOption.IGNORE_CASE)
    private val gateRegex = Regex("""\b(?:Gate|Uscita)\s*:?\s*([A-Z]?\d{1,3}[A-Z]?)\b""", RegexOption.IGNORE_CASE)
    private val bookingRegex = Regex("""(?i:codice (?:di )?prenotazione|booking (?:reference|code)|riferimento prenotazione)\s*:?\s*([A-Z0-9]{5,8})\b""")
    private val trainRegex = Regex("""Treno:?\s*((?:Intercity|Frecciarossa|Frecciargento|Frecciabianca|Regionale(?: Veloce)?|Italo|IC|FR|RV|RE|R)\s*\d+)""", RegexOption.IGNORE_CASE)
    private val coachRegex = Regex("""\bCarr(?:ozza|\.)?\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val seatRegex = Regex("""\b(?:Post[oi]|Seats?)\s*,?\s*(\d+[A-Z]?(?:\s*-\s*\d+[A-Z]?)*)""", RegexOption.IGNORE_CASE)
    private val departure = Regex("""partenza da\s+(.+?)\s+Ore\b""", RegexOption.IGNORE_CASE)
    private const val MINUTE = 60_000L
}
