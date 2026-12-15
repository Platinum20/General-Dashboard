package com.platinum20.dashboard.media.spotify

import android.content.Context
import com.platinum20.dashboard.media.Loadable
import com.platinum20.dashboard.media.deezer.Deezer
import com.platinum20.dashboard.media.deezer.DeezerParse
import com.platinum20.dashboard.media.deezer.DzArtistInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Quello che la pagina di un artista prende da Deezer: [info] (Informazioni) e gli artisti [similar], già su Spotify. */
data class ArtistExtra(val info: DzArtistInfo?, val similar: List<SpItem>, val art: com.platinum20.dashboard.media.audiodb.AdbArtistArt? = null)

/**
 * Informazioni e Artisti simili nella pagina di un artista (Antonio 15 dic): Spotify non li dà più alle app,
 * Deezer sì, gratis e senza chiave (Last.fm ora vuole il Pro). I simili si cercano su Spotify per avere foto e
 * pagina. Una volta per artista finché l'app è aperta.
 */
object ArtistExtras {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _all = MutableStateFlow<Map<String, Loadable<ArtistExtra>>>(emptyMap())
    val all: StateFlow<Map<String, Loadable<ArtistExtra>>> = _all.asStateFlow()

    /** Quanti simili si mostrano (una ricerca Spotify ciascuno). */
    const val SIMILAR_MAX = 10

    fun load(context: Context, artist: SpItem) {
        if (artist.title.isBlank()) return
        val state = _all.value[artist.id]
        if (state != null && (state.loading || state.data != null)) return
        _all.update { it + (artist.id to Loadable(loading = true)) }
        scope.launch {
            // La foto larga della testata da TheAudioDB, intanto che Deezer risponde.
            val art = async { runCatching { com.platinum20.dashboard.media.audiodb.AudioDb.artistArt(artist.title) }.getOrNull() }
            val info = runCatching { Deezer.artistInfo(artist.title) }.getOrNull()
            val names = runCatching { Deezer.similarArtists(artist.title, SIMILAR_MAX + 4) }.getOrDefault(emptyList())
            val similar = runCatching { onSpotify(names, artist.id) }.getOrDefault(emptyList())
            _all.update { it + (artist.id to Loadable(data = ArtistExtra(info, similar, art.await()), loadedAt = System.currentTimeMillis())) }
        }
    }

    /** Ogni nome cercato su Spotify; si tiene solo l'artista col nome uguale (niente omonimi a caso). */
    private suspend fun onSpotify(names: List<String>, skip: String): List<SpItem> {
        val token = SpotifyAuth.token() ?: return emptyList()
        val found = coroutineScope {
            names.chunked(5).flatMap { group ->
                group.map { name ->
                    async { runCatching { SpotifyApi.searchKind(token, name, "artist", limit = 3) }.getOrDefault(emptyList()).let { pickSame(name, it) } }
                }.awaitAll()
            }
        }
        return found.filterNotNull().filter { it.id != skip }.distinctBy { it.id }.take(SIMILAR_MAX)
    }

    /** Fra i risultati, l'artista che si chiama proprio [name] (maiuscole e segni a parte). */
    internal fun pickSame(name: String, results: List<SpItem>): SpItem? {
        val wanted = DeezerParse.norm(name)
        return results.firstOrNull { it.kind == SpKind.ARTIST && DeezerParse.norm(it.title) == wanted }
    }
}
