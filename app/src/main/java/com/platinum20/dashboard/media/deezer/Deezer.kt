package com.platinum20.dashboard.media.deezer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Un brano come lo dà Deezer: solo nome e artista, su Spotify si cerca dopo. */
data class DzTrack(val title: String, val artist: String) {
    /** Lo stesso brano scritto in modi diversi ("Feat.", maiuscole) resta uno. */
    val key: String get() = DeezerParse.norm(artist) + "|" + DeezerParse.norm(title)
}

/**
 * Deezer, l'API pubblica: gratis e senza chiave. Dà artisti simili, la radio di un artista (lui + i simili),
 * i generi degli album e le classifiche, che Spotify non dà più alle app personali. Last.fm dal 1 dicembre 2026
 * vuole l'abbonamento Pro per queste cose, per questo non si usa più. Limite di Deezer: 50 richieste ogni 5 s,
 * quindi una richiesta ogni [GAP_MS] al massimo.
 */
object Deezer {
    private const val BASE = "https://api.deezer.com/"
    private const val GAP_MS = 120L
    /** Le playlist ufficiali "Deezer Charts". */
    private const val TOP_ITALY = 1116187241L
    private const val TOP_WORLD = 3155776842L

    private val gate = Mutex()
    private var last = 0L
    private val artistIds = HashMap<String, Long>()

    private suspend fun call(path: String, vararg params: Pair<String, String>): JSONObject = withContext(Dispatchers.IO) {
        repeat(2) { attempt ->
            gate.withLock {
                val wait = last + GAP_MS - System.currentTimeMillis()
                if (wait > 0) delay(wait)
                last = System.currentTimeMillis()
            }
            val query = params.joinToString("&") { (k, v) -> k + "=" + URLEncoder.encode(v, "UTF-8") }
            val conn = (URL(BASE + path + if (query.isEmpty()) "" else "?$query").openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "Canvas/1.0")
            }
            val json = try {
                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                runCatching { JSONObject(text) }.getOrNull() ?: throw IOException("Deezer non risponde ($code)")
            } finally {
                conn.disconnect()
            }
            val error = json.optJSONObject("error") ?: return@withContext json
            // 4 = troppe richieste: si aspetta il giro dei 5 secondi e si riprova una volta.
            if (error.optInt("code") == 4 && attempt == 0) delay(5_000) else throw IOException("Deezer: " + error.optString("message"))
        }
        throw IOException("Deezer non risponde")
    }

    private suspend fun artistId(name: String): Long? {
        val k = DeezerParse.norm(name)
        artistIds[k]?.let { return it }
        val id = DeezerParse.artistId(call("search/artist", "q" to name, "limit" to "5"), name) ?: return null
        artistIds[k] = id
        return id
    }

    /**
     * Brani simili a un brano: la radio Deezer del suo artista (lui e gli artisti vicini). Con [wide] aggiunge i
     * brani più ascoltati degli artisti simili, per una radio più varia. Mai il brano di partenza.
     */
    suspend fun similarTracks(track: DzTrack, limit: Int, wide: Boolean = false): List<DzTrack> {
        val id = artistId(track.artist) ?: return emptyList()
        val radio = DeezerParse.tracks(call("artist/$id/radio", "limit" to "$limit"))
        val more = if (!wide) emptyList() else {
            DeezerParse.artists(call("artist/$id/related", "limit" to "6")).take(6).flatMap { (relId, _) ->
                runCatching { DeezerParse.tracks(call("artist/$relId/top", "limit" to "5")) }.getOrDefault(emptyList())
            }
        }
        return DeezerParse.mix(radio, more).filter { it.key != track.key }.take(limit)
    }

    suspend fun similarArtists(artist: String, limit: Int): List<String> {
        val id = artistId(artist) ?: return emptyList()
        return DeezerParse.artists(call("artist/$id/related", "limit" to "$limit")).map { it.second }
    }

    /** La radio Deezer di un artista: lui e gli artisti vicini, già mescolati (mix "Radio di …" sulla sua pagina). */
    suspend fun artistRadio(artist: String, limit: Int): List<DzTrack> {
        val id = artistId(artist) ?: return emptyList()
        return DeezerParse.tracks(call("artist/$id/radio", "limit" to "$limit"))
    }

    /** I brani più ascoltati di un artista su Deezer (per i mix "lui + un simile"). */
    suspend fun artistTop(artist: String, limit: Int): List<DzTrack> {
        val id = artistId(artist) ?: return emptyList()
        return DeezerParse.tracks(call("artist/$id/top", "limit" to "$limit"))
    }

    /** I generi di un artista (quelli dell'album del suo brano più ascoltato), quando Spotify non li dà. */
    suspend fun artistTags(artist: String): List<String> {
        val id = artistId(artist) ?: return emptyList()
        val album = DeezerParse.firstAlbum(call("artist/$id/top", "limit" to "1")) ?: return emptyList()
        return DeezerParse.genres(call("album/$album"))
    }

    /** Fan su Deezer e numero di album di un artista (Informazioni nella sua pagina). */
    suspend fun artistInfo(artist: String): DzArtistInfo? {
        val id = artistId(artist) ?: return null
        return DeezerParse.info(call("artist/$id"))
    }

    suspend fun topItaly(limit: Int = 50): List<DzTrack> = DeezerParse.tracks(call("playlist/$TOP_ITALY/tracks", "limit" to "$limit"))

    suspend fun topWorld(limit: Int = 50): List<DzTrack> = DeezerParse.tracks(call("playlist/$TOP_WORLD/tracks", "limit" to "$limit"))
}

/** Quello che Deezer sa di un artista: [fans] persone che lo seguono, [albums] uscite. */
data class DzArtistInfo(val fans: Long, val albums: Int)

/** Lettura delle risposte di Deezer, separata per i test. */
object DeezerParse {
    /** Generi troppo larghi per fare un Daily Mix: si saltano. */
    private val NOT_GENRES = setOf("tutti", "all", "pop internazionale", "musica italiana")

    fun tracks(json: JSONObject?): List<DzTrack> =
        json?.optJSONArray("data").objects().mapNotNull { t ->
            val title = t.optString("title_short").ifBlank { t.optString("title") }.trim()
            val artist = t.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
            if (title.isBlank() || artist.isBlank()) null else DzTrack(title, artist)
        }.distinctBy { it.key }

    /** id e nome degli artisti di una lista ("related", "search/artist"). */
    fun artists(json: JSONObject?): List<Pair<Long, String>> =
        json?.optJSONArray("data").objects().mapNotNull { a ->
            val id = a.optLong("id")
            val name = a.optString("name").trim()
            if (id <= 0 || name.isBlank()) null else id to name
        }

    /** L'artista cercato: quello con lo stesso nome, altrimenti il primo risultato. */
    fun artistId(json: JSONObject?, name: String): Long? {
        val found = artists(json)
        return (found.firstOrNull { norm(it.second) == norm(name) } ?: found.firstOrNull())?.first
    }

    fun info(json: JSONObject?): DzArtistInfo? {
        if (json == null || json.has("error") || json.optLong("id") <= 0) return null
        return DzArtistInfo(fans = json.optLong("nb_fan"), albums = json.optInt("nb_album"))
    }

    fun firstAlbum(json: JSONObject?): Long? =
        json?.optJSONArray("data").objects().firstNotNullOfOrNull { it.optJSONObject("album")?.optLong("id")?.takeIf { id -> id > 0 } }

    fun genres(json: JSONObject?): List<String> =
        json?.optJSONObject("genres")?.optJSONArray("data").objects().map { it.optString("name").trim().lowercase() }
            .filter { it.isNotBlank() && it !in NOT_GENRES }
            .take(5)

    /** Alterna i brani della radio con quelli in più (due e uno), senza doppioni. */
    fun mix(radio: List<DzTrack>, more: List<DzTrack>): List<DzTrack> {
        val out = ArrayList<DzTrack>()
        val a = radio.iterator()
        val b = more.iterator()
        while (a.hasNext() || b.hasNext()) {
            repeat(2) { if (a.hasNext()) out += a.next() }
            if (b.hasNext()) out += b.next()
        }
        return out.distinctBy { it.key }
    }

    /** Minuscole, senza "feat." e parentesi: per riconoscere lo stesso brano o artista. */
    fun norm(text: String): String = text.lowercase()
        .replace(Regex("\\s*[(\\[].*?[)\\]]"), "")
        .replace(Regex("\\s+(feat\\.?|ft\\.?|featuring)\\s.*"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
}
