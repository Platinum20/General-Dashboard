package com.platinum20.dashboard.ui.screens

/**
 * Le pagine di dettaglio e le bolle (versione 2 delle scelte del 1 dicembre 2026): dove torna la freccia, cosa
 * porta via Elimina, il posto del treno. Logica pura, per i test.
 */
internal object DetailMarks {

    /**
     * Il nome della pagina dove porta la freccia indietro (idea R3-29): "Agenda", "Home", "Cerca"; null dove il
     * nome non aiuta (pagine senza un nome breve).
     */
    fun backLabel(route: String?): String? {
        val r = route ?: return null
        return when {
            r == com.platinum20.dashboard.Routes.HOME -> "Home"
            r == com.platinum20.dashboard.Routes.NOTES -> "Agenda"
            r == com.platinum20.dashboard.Routes.LATER_ARCHIVE -> "Da fare"
            r == com.platinum20.dashboard.Routes.JOTTINGS_ARCHIVE -> "Appunti"
            r.startsWith(com.platinum20.dashboard.Routes.SEARCH) -> "Cerca"
            r == com.platinum20.dashboard.Routes.NEWS -> "News"
            r == com.platinum20.dashboard.Routes.MEDIA -> "Media"
            r == com.platinum20.dashboard.Routes.WEATHER -> "Meteo"
            r == com.platinum20.dashboard.Routes.SIM -> "SIM"
            r == com.platinum20.dashboard.Routes.SETTINGS || r.startsWith("settings/page") -> "Impostazioni"
            r.startsWith("notes/edit") -> "Nota"
            r.startsWith("notes/item") -> "Scheda"
            r.startsWith("notes/tag") -> "Tag"
            r.startsWith("notes/person") -> "Persona"
            r.startsWith("home/calendar/event") -> "Evento"
            r.startsWith("home/mail") -> "Posta"
            r.startsWith("home/document") -> "Documento"
            r.startsWith("news/reader") -> "Articolo"
            else -> null
        }
    }

    /**
     * Cosa sparisce con una nota oltre al testo (idea R3-30): "Elimina anche 3 foto e un vocale"; null se niente.
     */
    fun alsoLine(photos: Int, audios: Int): String? {
        val parts = listOfNotNull(
            photos.takeIf { it > 0 }?.let { if (it == 1) "una foto" else "$it foto" },
            audios.takeIf { it > 0 }?.let { if (it == 1) "un vocale" else "$it vocali" },
        )
        if (parts.isEmpty()) return null
        return "Elimina anche " + parts.joinToString(" e ")
    }

    /** I vocali di una nota: le righe "[…](audio:…)". */
    fun audioCount(text: String): Int = Regex("""\]\(audio:""").findAll(text).count()

    /** Un regionale senza posto assegnato (idea 62): il biglietto non ha carrozza né posto e il treno è un R o RV. */
    fun unreserved(trip: com.platinum20.dashboard.calendar.Trip): Boolean =
        trip.mode == com.platinum20.dashboard.calendar.TripMode.TRAIN && trip.coach == null && trip.seat == null &&
            trip.train?.let { Regex("^(Regionale|RV|R|REG)\\b", RegexOption.IGNORE_CASE).containsMatchIn(it.trim()) } == true

    /**
     * Da dove viene un evento (idea R1-5), per la riga piccola in alto: "Google", "Samsung", "Sul telefono", o il
     * nome del calendario. Null se non si sa.
     */
    fun source(accountType: String, calendarName: String): String? = when {
        accountType == "com.google" -> "Google"
        accountType == "com.osp.app.signin" -> "Samsung"
        accountType.contains("exchange", ignoreCase = true) || accountType.contains("outlook", ignoreCase = true) -> "Outlook"
        accountType == "LOCAL" -> "Sul telefono"
        else -> calendarName.trim().takeIf { it.isNotEmpty() }
    }

    /** La riga piccola in alto di un evento: il tipo e da dove viene, "Treno · Google". */
    fun eventMeta(noun: String, accountType: String, calendarName: String): String =
        listOfNotNull(noun, source(accountType, calendarName)).joinToString(" · ")

    /** Il percorso fino al luogo, in Google Maps (l'unica eccezione al tutto in app, 2026-12-01). */
    fun directionsUrl(place: String): String =
        "https://www.google.com/maps/dir/?api=1&destination=" + java.net.URLEncoder.encode(place.trim(), "UTF-8")

    /** Un luogo che è un indirizzo vero, non un link di una riunione. */
    fun isPlace(place: String): Boolean {
        val p = place.trim()
        return p.isNotEmpty() && !Regex("^(https?://|www\\.)", RegexOption.IGNORE_CASE).containsMatchIn(p)
    }
}
