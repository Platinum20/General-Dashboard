package com.platinum20.dashboard.media.spotify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * I segni nelle righe di Spotify (versione 4): «E» per i brani espliciti, «tua» sulle tue playlist, «uscito venerdì»
 * per un album nuovo. Pura, per i test.
 */
object SpMarks {
    /** In fondo, dopo gli artisti: chi legge il sottotitolo prende gli artisti fino al primo " · ". */
    fun track(artists: String, explicit: Boolean): String = if (explicit && artists.isNotBlank()) "$artists · E" else artists

    fun owner(name: String, id: String, ownName: String?, ownId: String?): String = when {
        ownId != null && id == ownId -> "tua"
        ownName != null && name == ownName -> "tua"
        else -> name
    }

    /** «uscito oggi», «uscito ieri», «uscito venerdì» nell'ultima settimana, «uscito il 28 nov» entro un mese, se no l'anno. */
    fun released(date: String, today: java.time.LocalDate): String {
        val d = runCatching { java.time.LocalDate.parse(date) }.getOrNull() ?: return date.take(4)
        val days = java.time.temporal.ChronoUnit.DAYS.between(d, today)
        return when {
            days < 0 -> date.take(4)
            days == 0L -> "uscito oggi"
            days == 1L -> "uscito ieri"
            days < 7 -> "uscito " + d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ITALIAN)
            days < 31 -> "uscito il " + d.dayOfMonth + " " + d.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ITALIAN).trimEnd('.')
            else -> date.take(4)
        }
    }
}

enum class SpKind { TRACK, ALBUM, PLAYLIST, ARTIST, SHOW, EPISODE }

/** In cima alla pagina di un album, come Spotify: l'artista (con la sua foto) e «Album · 12 mar 2001». */
data class SpAlbumHead(val artistId: String, val artist: String, val type: String, val date: String, val photo: String = "") {
    /** «Album · 12 mar 2001», «Singolo · 2001»: il tipo e la data per quanto Spotify la sa. Pura. */
    val meta: String get() = listOf(typeLabel(type), dateLabel(date)).filter { it.isNotBlank() }.joinToString(" · ")

    companion object {
        fun typeLabel(type: String): String = when (type) {
            "album" -> "Album"
            "single" -> "Singolo"
            "compilation" -> "Raccolta"
            else -> ""
        }

        /** "2001-03-12" → "12 mar 2001", "2001-03" → "mar 2001", "2001" → "2001". */
        fun dateLabel(date: String): String {
            val parts = date.split("-")
            val month = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 }
                ?.let { java.time.Month.of(it).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ITALIAN).trimEnd('.') }
            val day = parts.getOrNull(2)?.toIntOrNull()
            return listOfNotNull(day?.toString(), month, parts.getOrNull(0)?.takeIf { it.isNotBlank() }).joinToString(" ")
        }

        fun of(album: JSONObject): SpAlbumHead? {
            val first = album.optJSONArray("artists")?.optJSONObject(0) ?: return null
            return SpAlbumHead(first.optString("id"), first.optString("name"), album.optString("album_type"), album.optString("release_date"))
        }
    }
}

/** Un elemento di Spotify da mostrare in lista: brano, album, playlist, artista o podcast. */
data class SpItem(
    val id: String,
    val uri: String,
    val kind: SpKind,
    val title: String,
    val subtitle: String,
    val image: String,
    /** Durata del brano o dell'episodio: la barra del tempo c'è da subito, prima che Spotify risponda. */
    val durationMs: Long = 0,
) {
    val webUrl: String get() = "https://open.spotify.com/${kind.name.lowercase()}/$id"
}

data class SpProfile(val name: String, val premium: Boolean)

data class SpPlayback(
    val item: SpItem?,
    val playing: Boolean,
    val device: String,
    val progressMs: Long,
    val durationMs: Long,
)

/** Un episodio di un podcast salvato su Spotify, con quello che serve per metterlo tra gli altri. */
data class SpEpisode(
    val id: String,
    val uri: String,
    val title: String,
    /** "2026-10-21" (a volte solo l'anno). */
    val releaseDate: String,
    val durationMs: Long,
    val description: String,
    val image: String,
)

class SpotifyApiException(message: String, val code: Int) : IOException(message)

/**
 * Spotify ha risposto 403 all'elenco dei brani: succede con le playlist che non hai creato tu, ma
 * anche quando l'account non è tra gli utenti dell'app (User Management). Si può comunque ascoltare.
 */
class PlaylistLockedException : IOException(
    "Spotify non mostra a Canvas i brani di questa playlist: succede con quelle che non hai creato tu. Puoi comunque ascoltarla: tocca Riproduci."
)

/** Web API di Spotify: libreria, ascolti e, con Premium, comandi della riproduzione. */
object SpotifyApi {
    /** L'artista e la data di ogni album aperto, presi dalla stessa risposta dei brani (nessuna richiesta in più). */
    val albumHeads = java.util.concurrent.ConcurrentHashMap<String, SpAlbumHead>()

    /** Le pagine di ricerca per i Popolari di un artista. */
    private const val POPULAR_PAGES = 4

    private const val BASE = "https://api.spotify.com/v1/"

    /** Chi sei su Spotify, per dire «tua» sulle tue playlist; null finché il profilo non arriva. */
    @Volatile var ownName: String? = null
    @Volatile var ownId: String? = null

    /** L'attesa chiesta da Spotify dopo un 429, comune a tutte le chiamate. */
    val limit = SpotifyLimit()

    /**
     * Al massimo poche chiamate insieme: le liste fatte in casa (Release Radar, Top 50, discografie)
     * ne lanciavano decine in un colpo e Spotify rispondeva "troppe richieste" anche al play.
     */
    private val gate = Semaphore(4)

    /** Il tetto di chiamate per finestra di 30 secondi, per non farsi bloccare per ore. */
    private val budget = CallBudget()

    private suspend fun request(
        token: String,
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
    ): JSONObject? {
        limit.left().let { left ->
            if (left > SpotifyLimit.SHORT_WAIT_MS) throw SpotifyApiException(SpotifyLimit.message(left), 429)
            if (left > 0) delay(left)
        }
        val isBackground = CallBudget.isBackground(path)
        while (true) {
            val wait = budget.reserve(System.currentTimeMillis(), isBackground)
            if (wait <= 0) break
            delay(wait)
        }
        return gate.withPermit { call(token, path, method, body) }
    }

    private suspend fun call(
        token: String,
        path: String,
        method: String,
        body: JSONObject?,
    ): JSONObject? = withContext(Dispatchers.IO) {
        val conn = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept-Language", "it-IT,it;q=0.9")
            if (body != null || method != "GET") {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            if (conn.doOutput) conn.outputStream.use { it.write((body ?: JSONObject()).toString().toByteArray()) }
            val code = conn.responseCode
            if (code == 204) return@withContext null
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code == 429) limit.hit(conn.getHeaderField("Retry-After"))
            if (code !in 200..299) {
                val error = runCatching { JSONObject(text).getJSONObject("error") }.getOrNull()
                val reason = error?.optString("reason").orEmpty()
                throw SpotifyApiException(
                    when {
                        code == 401 -> "Accesso a Spotify scaduto"
                        code == 403 && reason == "PREMIUM_REQUIRED" -> "Per comandare la riproduzione serve Spotify Premium"
                        code == 403 -> "Spotify non permette questa richiesta alle app personali"
                        code == 404 && reason == "NO_ACTIVE_DEVICE" -> "Niente dispositivo Spotify attivo"
                        code == 429 -> SpotifyLimit.message(limit.left())
                        else -> "Spotify non risponde ($code), riprova più tardi"
                    },
                    code,
                )
            }
            // Alcuni comandi (pausa, avanti) rispondono "ok" con un testo che non è JSON: non è un errore.
            // "contains" risponde con un elenco ([true]): lo si tiene sotto "array" (1.563).
            if (text.isBlank()) null else runCatching {
                if (text.trimStart().startsWith("[")) JSONObject().put("array", org.json.JSONArray(text)) else JSONObject(text)
            }.getOrNull()
        } finally {
            conn.disconnect()
        }
    }

    suspend fun profile(token: String): SpProfile {
        val me = request(token, "me") ?: JSONObject()
        ownName = me.optString("display_name").ifBlank { me.optString("id") }.takeIf { it.isNotBlank() }
        ownId = me.optString("id").takeIf { it.isNotBlank() }
        return SpProfile(me.optString("display_name").ifBlank { me.optString("id") }, me.optString("product") == "premium")
    }

    suspend fun recentlyPlayed(token: String): List<SpItem> =
        request(token, "me/player/recently-played?limit=50")?.optJSONArray("items")
            .objects().mapNotNull { it.optJSONObject("track")?.toItem() }
            .distinctBy { it.id }

    /** Gli ultimi 50 ascolti così come arrivano, con l'ora: servono alle storie di Media ([SpotifyArtist.listened]). */
    suspend fun recentlyPlayedRaw(token: String): JSONObject? = request(token, "me/player/recently-played?limit=50")

    /** La foto di un artista (gli artisti dentro un brano non ce l'hanno). */
    suspend fun artistPhoto(token: String, artistId: String): String = SpotifyArtist.photo(request(token, "artists/$artistId"))

    suspend fun topTracks(token: String): List<SpItem> =
        request(token, "me/top/tracks?time_range=short_term&limit=30")?.optJSONArray("items").objects().mapNotNull { it.toItem() }

    suspend fun topArtists(token: String): List<SpItem> =
        request(token, "me/top/artists?time_range=medium_term&limit=20")?.optJSONArray("items").objects().mapNotNull { it.toItem() }

    /** I generi dei tuoi artisti più ascoltati, ognuno col nome dell'artista: (genere, artista). Per "Scopri" (1.488). */
    suspend fun topGenres(token: String): List<Pair<String, String>> =
        request(token, "me/top/artists?time_range=medium_term&limit=20")?.optJSONArray("items").objects().flatMap { a ->
            val g = a.optJSONArray("genres")
            (0 until (g?.length() ?: 0)).map { g!!.optString(it) to a.optString("name") }
        }

    /**
     * Da febbraio 2026 la ricerca dà al massimo [SEARCH_MAX] risultati: chiederne di più fa rispondere errore e le file
     * di "Scopri" (e i Daily Mix) restavano vuote. Il numero chiesto si ferma lì.
     */
    const val SEARCH_MAX = 10

    /** Quanti risultati chiedere davvero alla ricerca: fra 1 e [SEARCH_MAX]. */
    fun searchLimit(wanted: Int): Int = wanted.coerceIn(1, SEARCH_MAX)

    /** Una ricerca di un tipo solo (artist, playlist, album): per le file di "Scopri". */
    suspend fun searchKind(token: String, query: String, type: String, limit: Int = SEARCH_MAX): List<SpItem> {
        val q = URLEncoder.encode(query, "UTF-8")
        return request(token, "search?q=$q&type=$type&limit=${searchLimit(limit)}&market=from_token")
            ?.optJSONObject(type + "s")?.optJSONArray("items").objects().mapNotNull { it.toItem() }
    }

    suspend fun playlists(token: String): List<SpItem> =
        request(token, "me/playlists?limit=50")?.optJSONArray("items").objects().mapNotNull { it.toItem() }

    /**
     * Le playlist dove si possono mettere brani: le tue e quelle collaborative. Spotify non lo dice nell'elemento,
     * quindi serve l'id del profilo per confrontarlo col proprietario.
     */
    suspend fun editablePlaylists(token: String): List<SpItem> {
        val me = request(token, "me")?.optString("id").orEmpty()
        return SpotifyPlaylists.editable(request(token, "me/playlists?limit=50"), me)
    }

    /**
     * Una playlist nuova, privata. Da febbraio 2026 si crea su "me/playlists"; se il server risponde ancora col
     * vecchio indirizzo (404/405) si riprova con "users/<id>/playlists".
     */
    suspend fun createPlaylist(token: String, name: String): SpItem {
        val body = JSONObject().put("name", name).put("public", false)
        val json = try {
            request(token, "me/playlists", "POST", body)
        } catch (e: SpotifyApiException) {
            if (e.code != 404 && e.code != 405) throw e
            val me = request(token, "me")?.optString("id").orEmpty()
            request(token, "users/$me/playlists", "POST", body)
        }
        return json?.toItem() ?: throw SpotifyApiException("Spotify non ha creato la playlist, riprova", 0)
    }

    /** Mette i brani in fondo alla playlist: "items" dal 2026, "tracks" prima (stessa regola della lettura). */
    suspend fun addToPlaylist(token: String, playlistId: String, uris: List<String>) {
        val body = JSONObject().put("uris", JSONArray(uris))
        try {
            request(token, "playlists/$playlistId/items", "POST", body)
        } catch (e: SpotifyApiException) {
            if (e.code != 404 && e.code != 405) throw e
            request(token, "playlists/$playlistId/tracks", "POST", body)
        }
    }

    /** Il tuo id di Spotify: serve per sapere quali playlist sono tue. */
    suspend fun myId(token: String): String = request(token, "me")?.optString("id").orEmpty()

    /** Nome, descrizione, privata e proprietario di una playlist (1.507). */
    suspend fun playlistInfo(token: String, playlistId: String): SpPlaylistInfo? =
        SpotifyPlaylists.info(request(token, "playlists/$playlistId?fields=id,name,description,public,collaborative,owner(id)"))

    /** Cambia nome, descrizione o privata: [body] viene da [SpotifyPlaylists.changes]. */
    suspend fun updatePlaylist(token: String, playlistId: String, body: JSONObject) {
        request(token, "playlists/$playlistId", "PUT", body)
    }

    /**
     * "Elimina": Spotify non cancella mai davvero una playlist, la togli dalla tua libreria (anche se è tua). Prima
     * il vecchio indirizzo "followers", poi quello del 2026 "me/library" se il primo non c'è più.
     */
    suspend fun unfollowPlaylist(token: String, playlistId: String) = withNewPath(
        { request(token, "playlists/$playlistId/followers", "DELETE") },
        { request(token, "me/library?uris=" + URLEncoder.encode("spotify:playlist:$playlistId", "UTF-8"), "DELETE") },
    )

    /** Per "Annulla": la playlist torna nella libreria. */
    suspend fun followPlaylist(token: String, playlistId: String) = withNewPath(
        { request(token, "playlists/$playlistId/followers", "PUT") },
        { request(token, "me/library?uris=" + URLEncoder.encode("spotify:playlist:$playlistId", "UTF-8"), "PUT") },
    )

    /** Toglie il brano dalla playlist (tutte le volte che c'è). */
    suspend fun removeFromPlaylist(token: String, playlistId: String, uri: String) {
        val one = JSONArray().put(JSONObject().put("uri", uri))
        withNewPath(
            { request(token, "playlists/$playlistId/items", "DELETE", JSONObject().put("items", one)) },
            { request(token, "playlists/$playlistId/tracks", "DELETE", JSONObject().put("tracks", one)) },
        )
    }

    /** Rimette il brano al suo posto ([position] da 0), per "Annulla". */
    suspend fun insertInPlaylist(token: String, playlistId: String, uri: String, position: Int) {
        val body = JSONObject().put("uris", JSONArray(listOf(uri))).put("position", position)
        withNewPath(
            { request(token, "playlists/$playlistId/items", "POST", body) },
            { request(token, "playlists/$playlistId/tracks", "POST", body) },
        )
    }

    /** Sposta la riga [from] prima della riga [insertBefore] (vedi [SpotifyPlaylists.insertBefore]). */
    suspend fun moveInPlaylist(token: String, playlistId: String, from: Int, insertBefore: Int) {
        val body = JSONObject().put("range_start", from).put("insert_before", insertBefore).put("range_length", 1)
        withNewPath(
            { request(token, "playlists/$playlistId/items", "PUT", body) },
            { request(token, "playlists/$playlistId/tracks", "PUT", body) },
        )
    }

    /**
     * Spotify ha cambiato indirizzi nel 2026 e non tutti rispondono a tutti: se il primo dice che non esiste
     * (404/405/410) si prova l'altro. Gli altri errori (403 = permesso) passano così come sono.
     */
    private suspend fun withNewPath(first: suspend () -> Unit, second: suspend () -> Unit) {
        try {
            first()
        } catch (e: SpotifyApiException) {
            if (e.code != 404 && e.code != 405 && e.code != 410) throw e
            second()
        }
    }

    /** Il brano ha il tuo "Mi piace"? Prima il vecchio indirizzo, poi quello del 2026 (1.563, cuore del player). */
    suspend fun isLiked(token: String, trackId: String): Boolean {
        val json = try {
            request(token, "me/tracks/contains?ids=$trackId")
        } catch (e: SpotifyApiException) {
            if (e.code != 404 && e.code != 405 && e.code != 410) throw e
            request(token, "me/library/contains?uris=" + URLEncoder.encode("spotify:track:$trackId", "UTF-8"))
        }
        return json?.optJSONArray("array")?.optBoolean(0) == true
    }

    /** Mette o toglie il "Mi piace" (serve il permesso user-library-modify, chiesto dal 1.563). */
    suspend fun setLiked(token: String, trackId: String, liked: Boolean) = withNewPath(
        { request(token, "me/tracks?ids=$trackId", if (liked) "PUT" else "DELETE") },
        { request(token, "me/library?uris=" + URLEncoder.encode("spotify:track:$trackId", "UTF-8"), if (liked) "PUT" else "DELETE") },
    )

    suspend fun likedTracks(token: String): List<SpItem> =
        request(token, "me/tracks?limit=50")?.optJSONArray("items").objects().mapNotNull { it.optJSONObject("track")?.toItem() }

    suspend fun savedAlbums(token: String): List<SpItem> =
        request(token, "me/albums?limit=50")?.optJSONArray("items").objects().mapNotNull { it.optJSONObject("album")?.toItem() }

    suspend fun savedShows(token: String): List<SpItem> =
        request(token, "me/shows?limit=50")?.optJSONArray("items").objects().mapNotNull { it.optJSONObject("show")?.toItem() }

    /** Contenuto di una playlist, di un album, di un artista (brani più ascoltati) o di un podcast. */
    suspend fun children(token: String, parent: SpItem): List<SpItem> = when (parent.kind) {
        // Da febbraio 2026 l'elenco si chiama "items" e Spotify lo dà alle app personali solo per le
        // playlist tue o collaborative: per le altre (es. quelle create da Spotify) risponde 403.
        SpKind.PLAYLIST -> try {
            parsePlaylistItems(request(token, "playlists/${parent.id}/items?limit=100"))
        } catch (e: SpotifyApiException) {
            if (e.code == 403) throw PlaylistLockedException() else throw e
        }
        SpKind.ALBUM -> {
            val album = request(token, "albums/${parent.id}") ?: JSONObject()
            SpAlbumHead.of(album)?.let { albumHeads[parent.id] = it }
            val image = album.image()
            album.optJSONObject("tracks")?.optJSONArray("items").objects()
                .mapNotNull { it.toItem()?.copy(image = image) }
        }
        // I "brani più ascoltati" dell'artista non ci sono più per le app personali: album e singoli.
        SpKind.ARTIST -> parseArtistAlbums(request(token, "artists/${parent.id}/albums?include_groups=album,single&limit=30"))
        SpKind.SHOW -> request(token, "shows/${parent.id}/episodes?limit=50&market=from_token")?.optJSONArray("items")
            .objects().mapNotNull { it.toItem() }
        else -> emptyList()
    }

    /** Gli ultimi episodi di un podcast di Spotify, dal più nuovo. */
    suspend fun showEpisodes(token: String, showId: String): List<SpEpisode> =
        request(token, "shows/$showId/episodes?limit=20&market=from_token")?.optJSONArray("items").objects().mapNotNull { e ->
            val id = e.optString("id").ifBlank { return@mapNotNull null }
            SpEpisode(
                id = id,
                uri = e.optString("uri").ifBlank { "spotify:episode:$id" },
                title = e.optString("name"),
                releaseDate = e.optString("release_date"),
                durationMs = e.optLong("duration_ms"),
                description = e.optString("description"),
                image = e.image(),
            )
        }

    /** Gli ultimi album e singoli di un artista, così come arrivano (servono le date di uscita). */
    suspend fun artistAlbumsRaw(token: String, artistId: String): JSONObject? =
        request(token, "artists/$artistId/albums?include_groups=album,single&limit=10")

    /** Gli artisti che segui con nome e foto (le storie in cima a Media), a pagine da 50. */
    suspend fun followedArtistItems(token: String): List<SpItem> {
        val list = mutableListOf<SpItem>()
        var after: String? = null
        do {
            val path = "me/following?type=artist&limit=50" + (after?.let { "&after=" + URLEncoder.encode(it, "UTF-8") } ?: "")
            val (page, next) = SpotifyArtist.following(request(token, path))
            list += page
            after = next
        } while (after != null && page.isNotEmpty() && list.size < NewReleases.MAX_ARTISTS)
        return list.distinctBy { it.id }.take(NewReleases.MAX_ARTISTS)
    }

    /** La pagina di un artista: scheda, popolari (dalla ricerca), tutta la discografia e dove appare, insieme. */
    /**
     * La pagina di un artista, leggera (1.525): artista, una ricerca per i popolari e la PRIMA pagina di ogni gruppo
     * della discografia, cioè [SpotifyArtist.OPEN_CALLS] richieste. Il resto arriva solo aprendo l'elenco intero.
     */
    suspend fun artistPage(token: String, artist: SpItem): SpArtistPage = coroutineScope {
        // Con l'accesso scaduto si ferma tutto (e si riprova col token nuovo); le altre parti mancanti restano vuote.
        val info = async {
            try {
                request(token, "artists/${artist.id}")
            } catch (e: SpotifyApiException) {
                if (e.code == 401) throw e else null
            }
        }
        val name = URLEncoder.encode("artist:\"${artist.title}\"", "UTF-8")
        // Spotify dà al massimo 10 risultati per ricerca (feb 2026) e molti sono omonimi o doppioni: con una pagina
        // sola i Popolari erano 4. Quattro pagine insieme bastano per 10 brani diversi (Antonio 15 dic).
        val searches = (0 until POPULAR_PAGES).map { page ->
            async { runCatching { request(token, "search?q=$name&type=track&limit=10&offset=${page * 10}&market=from_token") }.getOrNull() }
        }
        val firsts = SpReleaseGroup.entries.associateWith { g -> async { releasePage(token, artist.id, g, 0) } }
        val json = info.await()
        val pages = firsts.mapValues { it.value.await() }
        val lists = pages.mapValues { (_, page) -> SpotifyArtist.releases(listOf(page)) }
        SpArtistPage(
            artist = json?.let { parseItem(it) } ?: artist,
            photo = SpotifyArtist.photo(json).ifBlank { artist.image },
            followers = SpotifyArtist.followers(json),
            genres = SpotifyArtist.genres(json),
            popular = SpotifyArtist.popular(searches.awaitAll(), artist.id),
            albums = lists[SpReleaseGroup.ALBUM].orEmpty().map { it.first },
            singles = lists[SpReleaseGroup.SINGLE].orEmpty().map { it.first },
            compilations = lists[SpReleaseGroup.COMPILATION].orEmpty().map { it.first },
            appearsOn = lists[SpReleaseGroup.APPEARS].orEmpty().map { it.first },
            released = lists.values.flatten().mapNotNull { (item, day) -> day?.let { item.id to it } }.toMap(),
            totals = pages.mapValues { it.value?.optInt("total") ?: 0 },
        )
    }

    /**
     * Il resto della discografia, quando si apre l'elenco intero: solo le pagine che mancano, due alla volta.
     * Una pagina che non arriva manca e basta; col token scaduto si ferma tutto.
     */
    suspend fun fullDiscography(token: String, page: SpArtistPage): SpArtistPage = coroutineScope {
        val gate = Semaphore(SpotifyArtist.PARALLEL)
        val more = SpReleaseGroup.entries.associateWith { g ->
            val max = if (g == SpReleaseGroup.APPEARS) SpotifyArtist.APPEARS_MAX else SpotifyArtist.RELEASES_MAX
            SpotifyArtist.missingOffsets(page.totals[g] ?: 0, g.of(page).size, SpotifyArtist.PAGE, max)
                .map { offset -> async { gate.withPermit { releasePage(token, page.artist.id, g, offset) } } }
        }.mapValues { (_, jobs) -> SpotifyArtist.releases(jobs.awaitAll()) }
        fun merged(g: SpReleaseGroup) = (g.of(page) + more[g].orEmpty().map { it.first }).distinctBy { it.id }
        val days = page.released + more.values.flatten().mapNotNull { (item, day) -> day?.let { item.id to it } }
        fun sorted(list: List<SpItem>) = list.sortedByDescending { days[it.id] ?: java.time.LocalDate.MIN }
        page.copy(
            albums = sorted(merged(SpReleaseGroup.ALBUM)),
            singles = sorted(merged(SpReleaseGroup.SINGLE)),
            compilations = sorted(merged(SpReleaseGroup.COMPILATION)),
            appearsOn = sorted(merged(SpReleaseGroup.APPEARS)),
            released = days,
            complete = true,
        )
    }

    private suspend fun releasePage(token: String, artistId: String, group: SpReleaseGroup, offset: Int): JSONObject? {
        val name = when (group) {
            SpReleaseGroup.ALBUM -> "album"
            SpReleaseGroup.SINGLE -> "single"
            SpReleaseGroup.COMPILATION -> "compilation"
            SpReleaseGroup.APPEARS -> "appears_on"
        }
        return try {
            request(token, "artists/$artistId/albums?include_groups=$name&limit=${SpotifyArtist.PAGE}&offset=$offset&market=from_token")
        } catch (e: SpotifyApiException) {
            if (e.code == 401) throw e else null
        } catch (e: IOException) {
            null
        }
    }

    suspend fun search(token: String, query: String): List<SpItem> {
        val q = URLEncoder.encode(query, "UTF-8")
        val result = request(token, "search?q=$q&type=track,artist,album,playlist,show&limit=10&market=from_token") ?: return emptyList()
        return listOf("artists", "tracks", "albums", "playlists", "shows").flatMap { key ->
            result.optJSONObject(key)?.optJSONArray("items").objects().mapNotNull { it.toItem() }
        }
    }

    suspend fun playback(token: String): SpPlayback? {
        val state = request(token, "me/player?additional_types=episode") ?: return null
        return SpPlayback(
            item = state.optJSONObject("item")?.toItem(),
            playing = state.optBoolean("is_playing"),
            device = state.optJSONObject("device")?.optString("name").orEmpty(),
            progressMs = state.optLong("progress_ms"),
            durationMs = state.optJSONObject("item")?.optLong("duration_ms") ?: 0,
        )
    }

    /** Fa partire un brano o una raccolta sul dispositivo attivo (Premium). */
    suspend fun play(token: String, item: SpItem, context: SpItem? = null) {
        val body = JSONObject()
        when {
            context != null && item.kind in setOf(SpKind.TRACK, SpKind.EPISODE) && context.kind != SpKind.ARTIST ->
                body.put("context_uri", context.uri).put("offset", JSONObject().put("uri", item.uri))
            item.kind in setOf(SpKind.TRACK, SpKind.EPISODE) -> body.put("uris", JSONArray().put(item.uri))
            else -> body.put("context_uri", item.uri)
        }
        request(token, "me/player/play", "PUT", body)
    }

    /**
     * Fa partire la musica sul dispositivo [deviceId] (il riproduttore dentro l'app): un brano,
     * oppure un album/playlist ([contextUri]) a partire da [offsetUri].
     */
    suspend fun playOn(token: String, deviceId: String, contextUri: String?, uris: List<String>, offsetUri: String? = null, positionMs: Long = 0) {
        val body = JSONObject()
        if (contextUri != null) body.put("context_uri", contextUri) else body.put("uris", JSONArray(uris))
        if (contextUri != null && offsetUri != null) body.put("offset", JSONObject().put("uri", offsetUri))
        if (positionMs > 0) body.put("position_ms", positionMs)
        request(token, "me/player/play?device_id=" + URLEncoder.encode(deviceId, "UTF-8"), "PUT", body)
    }

    suspend fun pause(token: String) { request(token, "me/player/pause", "PUT") }
    suspend fun resume(token: String) { request(token, "me/player/play", "PUT") }
    suspend fun next(token: String) { request(token, "me/player/next", "POST") }
    suspend fun previous(token: String) { request(token, "me/player/previous", "POST") }
    suspend fun seek(token: String, positionMs: Long) { request(token, "me/player/seek?position_ms=${positionMs.coerceAtLeast(0)}", "PUT") }

    /** Brani di una playlist: dal 2026 ogni voce ha il brano in "item", prima era in "track". */
    fun parsePlaylistItems(json: JSONObject?): List<SpItem> =
        json?.optJSONArray("items").objects()
            .mapNotNull { (it.optJSONObject("item") ?: it.optJSONObject("track"))?.toItem() }

    /** Album e singoli di un artista. */
    fun parseArtistAlbums(json: JSONObject?): List<SpItem> =
        json?.optJSONArray("items").objects().mapNotNull { it.toItem() }

    /**
     * Il primo artista di un brano o di un album ([kind] "track" o "album"), per "Vai all'artista" del tieni premuto (1.518):
     * le tessere conoscono solo l'uri, l'artista si chiede a Spotify al tocco.
     */
    suspend fun firstArtist(token: String, kind: String, id: String): SpItem? =
        firstArtistOf(request(token, "${kind}s/$id"))

    /** Il primo artista dentro un brano o un album come arriva dalle API. */
    fun firstArtistOf(json: JSONObject?): SpItem? =
        json?.optJSONArray("artists").objects().firstNotNullOfOrNull { it.toItem()?.takeIf { a -> a.kind == SpKind.ARTIST } }

    /** Un elemento singolo come arriva dalle API (brano, album, playlist…), o null se non si riconosce. */
    fun parseItem(json: JSONObject): SpItem? = json.toItem()

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONObject.image(): String {
        val images = optJSONArray("images") ?: optJSONObject("album")?.optJSONArray("images") ?: return ""
        // Le immagini arrivano dalla più grande: la media basta per le liste.
        val list = images.objects()
        return (list.getOrNull(1) ?: list.firstOrNull())?.optString("url").orEmpty()
    }

    private fun JSONObject.toItem(): SpItem? {
        val id = optString("id")
        if (id.isBlank()) return null
        val kind = when (optString("type")) {
            "track" -> SpKind.TRACK
            "album" -> SpKind.ALBUM
            "playlist" -> SpKind.PLAYLIST
            "artist" -> SpKind.ARTIST
            "show" -> SpKind.SHOW
            "episode" -> SpKind.EPISODE
            else -> return null
        }
        val artists = optJSONArray("artists").objects().joinToString(", ") { it.optString("name") }
        val subtitle = when (kind) {
            // «E» dopo gli artisti nei brani espliciti (idea 70).
            SpKind.TRACK -> SpMarks.track(artists, optBoolean("explicit"))
            // Un album uscito da poco lo dice («uscito venerdì», idea 69); se no l'anno.
            SpKind.ALBUM -> listOf(artists, SpMarks.released(optString("release_date"), java.time.LocalDate.now())).filter { it.isNotBlank() }.joinToString(" · ")
            // «tua» al posto del tuo nome sulle playlist che hai fatto tu (idea 34).
            SpKind.PLAYLIST -> SpMarks.owner(optJSONObject("owner")?.optString("display_name").orEmpty(), optJSONObject("owner")?.optString("id").orEmpty(), ownName, ownId).let { owner ->
                // Con la nuova API il conteggio sta in "items", prima in "tracks".
                val total = (optJSONObject("items") ?: optJSONObject("tracks"))?.optInt("total") ?: 0
                listOf(owner, if (total > 0) "$total brani" else "").filter { it.isNotBlank() }.joinToString(" · ")
            }
            SpKind.ARTIST -> "Artista"
            SpKind.SHOW -> optString("publisher")
            SpKind.EPISODE -> optString("release_date")
        }
        return SpItem(id, optString("uri"), kind, optString("name"), subtitle, image(), optLong("duration_ms"))
    }
}
