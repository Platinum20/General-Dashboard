package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.Routes

/**
 * Le pagine di dettaglio e le bolle (versione 2 delle scelte del 1 dicembre 2026): dove torna la freccia, cosa
 * porta via Elimina, il posto del treno. Logica pura, per i test.
 */
internal object DetailMarks {

    /**
     * Il nome della pagina dove porta la freccia indietro (idea R3-29): "Agenda", "Home", "Cerca", il titolo del
     * canale o la sezione delle impostazioni. Ogni pagina ha un nome; null solo fuori dalla pila. [arg] legge gli
     * argomenti della pagina (title, page, name).
     */
    fun backLabel(route: String?, arg: (String) -> String? = { null }): String? {
        val r = route ?: return null
        val titled = arg("title")?.trim()?.takeIf { it.isNotEmpty() }?.let(::shortName)
        return when {
            r == Routes.HOME -> "Home"
            r == Routes.NOTES -> "Agenda"
            r == Routes.LATER_ARCHIVE -> "Appunti"
            r == Routes.JOTTINGS_ARCHIVE -> "Appunti"
            r.startsWith(Routes.SEARCH) -> "Cerca"
            r == Routes.NEWS -> "News"
            r == Routes.MEDIA -> "Media"
            r == Routes.WEATHER_PLACE -> "Luogo"
            r == Routes.WEATHER -> "Meteo"
            r == Routes.SIM -> "SIM"
            r == Routes.CUSTOMIZE -> "Personalizza"
            r == Routes.SHIFTS -> "Turni"
            r == Routes.UPDATES -> "Aggiornamenti"
            r == Routes.AUTOFILL -> "Compila da solo"
            r.startsWith("settings/login") -> "Accesso"
            r.startsWith("settings/page") ->
                arg("page")?.let { p -> SettingsPage.entries.firstOrNull { it.name == p }?.title } ?: "Impostazioni"
            r == Routes.SETTINGS -> "Impostazioni"
            r.startsWith("notes/edit") -> "Nota"
            r.startsWith("notes/item") -> "Scheda"
            r.startsWith("notes/tag") -> arg("name")?.let { "#" + shortName(it.removePrefix("#")) } ?: "Tag"
            r.startsWith("notes/person") -> arg("name")?.let(::shortName) ?: "Persona"
            r.startsWith("home/calendar/event") -> "Evento"
            r.startsWith("home/calendar/edit") -> "Modifica"
            r.startsWith("home/mail") -> "Posta"
            r.startsWith("home/document") -> "Documento"
            r.startsWith("news/reader") -> titled ?: "Articolo"
            r.startsWith("news/web") -> "Pagina"
            r == Routes.QUEUE -> "Coda"
            r.startsWith(Routes.PLAYER) -> "Player"
            r.startsWith("media/watch") -> "Video"
            r.startsWith("media/video") -> "Video"
            r == Routes.YOUTUBE_FEED -> "YouTube"
            r == Routes.RADIO -> "Radio"
            r == Routes.PODCAST -> "Podcast"
            r.startsWith("media/channel") -> titled ?: "Canale"
            r.startsWith("media/playlist") -> titled ?: "Playlist"
            r.startsWith("media/spotify/item") -> titled ?: "Musica"
            r.startsWith("media/mix") -> "Mix"
            r == Routes.LIKED_TRACKS -> "Brani che ti piacciono"
            r == Routes.LIKED_VIDEOS -> "Video che ti piacciono"
            r == Routes.MEDIA_NEWS -> "Home"
            r.startsWith("media/saved") -> "Salvati"
            r == Routes.MUSIC_DISCOVER -> "Home"
            r == Routes.MUSIC_ALL -> "Musica"
            r.startsWith("media") -> "Media"
            r.startsWith("settings") -> "Impostazioni"
            r.startsWith("notes") -> "Agenda"
            r.startsWith("news") -> "News"
            else -> "Home"
        }
    }

    /** Un nome lungo accanto alla freccia si accorcia: la riga in alto resta in una riga. */
    fun shortName(s: String, max: Int = BACK_MAX): String =
        if (s.length <= max) s else s.take(max - 1).trimEnd() + "…"

    const val BACK_MAX = 22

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
