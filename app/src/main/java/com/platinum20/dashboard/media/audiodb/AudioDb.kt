package com.platinum20.dashboard.media.audiodb

import com.platinum20.dashboard.media.deezer.DeezerParse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Le immagini di un artista da TheAudioDB: [fanart] larga (1280×720) per la testata, [thumb] la sua foto. */
data class AdbArtistArt(val fanart: String, val thumb: String)

/**
 * TheAudioDB, l'API gratuita (chiave pubblica di prova, 30 richieste al minuto): dà le foto larghe degli artisti
 * che Spotify non dà (Antonio 15 dic: una testata come il banner dei canali, diversa dalla foto). Una richiesta per
 * pagina d'artista; se non risponde o non ha l'artista resta la foto di Spotify.
 */
object AudioDb {
    private const val BASE = "https://www.theaudiodb.com/api/v1/json/123/"

    suspend fun artistArt(name: String): AdbArtistArt? = withContext(Dispatchers.IO) {
        val conn = (URL(BASE + "search.php?s=" + URLEncoder.encode(name, "UTF-8")).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "Canvas/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext null
            AudioDbParse.art(conn.inputStream.bufferedReader().use { it.readText() }, name)
        } finally {
            conn.disconnect()
        }
    }
}

/** La lettura della risposta, separata per i test. */
object AudioDbParse {
    /** L'artista che si chiama proprio [name] (maiuscole e segni a parte); null se non c'è o non ha la foto larga. */
    fun art(text: String, name: String): AdbArtistArt? {
        val list = runCatching { JSONObject(text).optJSONArray("artists") }.getOrNull() ?: return null
        val wanted = DeezerParse.norm(name)
        for (i in 0 until list.length()) {
            val a = list.optJSONObject(i) ?: continue
            if (DeezerParse.norm(a.optString("strArtist")) != wanted) continue
            val fanart = clean(a.optString("strArtistFanart")).ifBlank { clean(a.optString("strArtistFanart2")) }
            if (fanart.isBlank()) return null
            return AdbArtistArt(fanart, clean(a.optString("strArtistThumb")))
        }
        return null
    }

    private fun clean(url: String): String = url.takeIf { it.startsWith("http") }.orEmpty()
}
