package com.platinum20.dashboard.media.spotify

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.platinum20.dashboard.media.FeedCache
import kotlinx.coroutines.sync.withLock
import com.platinum20.dashboard.media.FeedCodec
import com.platinum20.dashboard.media.Loadable
import com.platinum20.dashboard.net.DiskCache
import com.platinum20.dashboard.net.userMessage
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.time.LocalDate

/** Sezioni della pagina "Per te". */
data class SpHome(
    val profile: SpProfile,
    val recent: List<SpItem>,
    val topTracks: List<SpItem>,
    val topArtists: List<SpItem>,
)

data class SpLibrary(val liked: List<SpItem>, val albums: List<SpItem>, val shows: List<SpItem>)

/** Dati Spotify dell'utente e comandi della riproduzione. */
object SpotifyStore {
    private val scope = MainScope()
    /**
     * Quanto vale quello già letto prima di richiederlo (1.526): un'ora per i tuoi ascolti, sei per la libreria.
     * Prima erano dieci minuti e ogni apertura di Media rifaceva le stesse richieste; le modifiche fatte
     * dall'app (playlist, mi piace) ricaricano comunque subito.
     */
    private const val MAX_AGE = 60 * 60_000L
    private const val LIBRARY_MAX_AGE = 6 * 3_600_000L
    /** Le foto che servono davvero: gli ultimi tre artisti ascoltati nella fila Musica. */
    private const val LISTENED_PHOTOS = 3
    private const val RELEASES_MAX_AGE = 24 * 3_600_000L
    // Inizia con "sp-": si cancella insieme agli altri dati quando si scollega Spotify.
    private const val SEEN_FILE = "sp-releases-seen.json"

    private val _home = MutableStateFlow(Loadable<SpHome>())
    val home: StateFlow<Loadable<SpHome>> = _home.asStateFlow()

    private val _playlists = MutableStateFlow(Loadable<List<SpItem>>())
    val playlists: StateFlow<Loadable<List<SpItem>>> = _playlists.asStateFlow()

    private val _library = MutableStateFlow(Loadable<SpLibrary>())
    val library: StateFlow<Loadable<SpLibrary>> = _library.asStateFlow()

    private val _children = MutableStateFlow<Map<String, Loadable<List<SpItem>>>>(emptyMap())
    val children: StateFlow<Map<String, Loadable<List<SpItem>>>> = _children.asStateFlow()

    private val _search = MutableStateFlow(Loadable<List<SpItem>>())
    val search: StateFlow<Loadable<List<SpItem>>> = _search.asStateFlow()

    private val _playback = MutableStateFlow<SpPlayback?>(null)
    val playback: StateFlow<SpPlayback?> = _playback.asStateFlow()

    private val _releases = MutableStateFlow(Loadable<List<SpRelease>>())
    /** Album e singoli usciti nelle ultime 4 settimane dagli artisti che segui. */
    val releases: StateFlow<Loadable<List<SpRelease>>> = _releases.asStateFlow()

    private val _seenReleases = MutableStateFlow<Set<String>>(emptySet())
    /** Le uscite già aperte: le altre hanno il pallino "nuovo". */
    val seenReleases: StateFlow<Set<String>> = _seenReleases.asStateFlow()
    private var seenLoaded = false

    private val _message = MutableStateFlow<String?>(null)
    /** Avviso breve da mostrare (es. serve Premium, nessun dispositivo). */
    val message: StateFlow<String?> = _message.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }

    // Le parti di ogni pagina si scaricano insieme, non una dopo l'altra.
    fun refreshHome(force: Boolean = false) = load(_home, force, FeedCache.spHome) { token ->
        coroutineScope {
            val profile = async { SpotifyApi.profile(token) }
            val recent = async { SpotifyApi.recentlyPlayed(token) }
            val topTracks = async { runCatching { SpotifyApi.topTracks(token) }.getOrDefault(emptyList()) }
            val topArtists = async { runCatching { SpotifyApi.topArtists(token) }.getOrDefault(emptyList()) }
            SpHome(profile.await(), recent.await(), topTracks.await(), topArtists.await())
        }
    }

    private val _artists = MutableStateFlow(Loadable<List<SpArtistLatest>>())
    /** Gli artisti che segui con la loro ultima uscita: le storie in cima a Media (1.481). */
    val artists: StateFlow<Loadable<List<SpArtistLatest>>> = _artists.asStateFlow()

    private val _listened = MutableStateFlow(Loadable<List<SpListened>>())
    /** Gli artisti ascoltati di recente, dal più recente, con la foto: le storie di Media (1.485, Antonio). */
    val listened: StateFlow<Loadable<List<SpListened>>> = _listened.asStateFlow()
    private val photos = HashMap<String, String>()
    private val _played = MutableStateFlow<List<Pair<SpItem, java.time.Instant>>>(emptyList())
    /** Gli ultimi brani ascoltati con l'ora, dalla stessa richiesta delle storie: entrano nella Cronologia di Media. */
    val played: StateFlow<List<Pair<SpItem, java.time.Instant>>> = _played.asStateFlow()

    /**
     * Gli ultimi ascolti e la foto di ogni artista: prima da quelli che segui e dai tuoi preferiti (già scaricati),
     * poi una richiesta per artista che manca, a gruppi di 5. Al massimo [LISTENED_MAX] artisti.
     */
    fun refreshListened(force: Boolean = false) {
        val state = _listened.value
        if (state.loading || (!force && state.data != null && System.currentTimeMillis() - state.loadedAt < MAX_AGE)) return
        _listened.update { it.copy(loading = true) }
        scope.launch {
            val result = call { token ->
                val raw = SpotifyApi.recentlyPlayedRaw(token)
                _played.value = SpotifyArtist.played(raw)
                val list = SpotifyArtist.listened(raw).take(LISTENED_MAX)
                val known = (_artists.value.data.orEmpty().map { it.artist } + _home.value.data?.topArtists.orEmpty())
                known.forEach { if (it.image.isNotBlank()) photos[it.id] = it.image }
                // Una richiesta per foto: solo per i primi, gli altri restano con quella che c'è.
                val missing = list.map { it.artist.id }.distinct().filter { it !in photos }.take(LISTENED_PHOTOS)
                missing.chunked(5).forEach { group ->
                    coroutineScope {
                        group.map { id -> async { id to runCatching { SpotifyApi.artistPhoto(token, id) }.getOrDefault("") } }.awaitAll()
                    }.forEach { (id, url) -> if (url.isNotBlank()) photos[id] = url }
                }
                list.map { l -> l.copy(artist = l.artist.copy(image = photos[l.artist.id] ?: l.artist.image)) }
            }
            _listened.value = if (result.data == null) result.copy(data = state.data) else result
        }
    }

    private const val LISTENED_MAX = 20

    private val _discover = MutableStateFlow(Loadable<List<SpDiscoverRow>>())
    /** "Scopri" della musica (1.488): per ogni tuo genere gli artisti che non ascolti ancora e le sue playlist. */
    val discover: StateFlow<Loadable<List<SpDiscoverRow>>> = _discover.asStateFlow()

    fun refreshDiscover(force: Boolean = false) = load(_discover, force, FeedCache.spDiscover, maxAge = RELEASES_MAX_AGE, emptyIsStale = true) { token ->
        val genres = SpotifyDiscover.genres(SpotifyApi.topGenres(token))
        val known = (SpotifyApi.topArtists(token) + _listened.value.data.orEmpty().map { it.artist })
            .flatMap { listOf(it.id, it.title.lowercase()) }.toSet()
        if (genres.isEmpty()) {
            // Spotify non dice i generi: le playlist che parlano dei tuoi artisti più ascoltati.
            _listened.value.data.orEmpty().map { it.artist }.distinctBy { it.id }.take(SpotifyDiscover.GENRES).mapNotNull { a ->
                runCatching { SpotifyApi.searchKind(token, a.title, "playlist") }.getOrNull()?.takeIf { it.isNotEmpty() }
                    ?.let { SpDiscoverRow("Perché ascolti ${a.title}", "Playlist con i suoi brani", it) }
            }
        } else genres.flatMap { (genre, artist) ->
            val label = SpotifyDiscover.label(genre)
            val artists = runCatching { SpotifyApi.searchKind(token, "genre:\"$genre\"", "artist", 20) }.getOrNull().orEmpty()
            val playlists = runCatching { SpotifyApi.searchKind(token, genre, "playlist") }.getOrNull().orEmpty()
            listOfNotNull(
                SpotifyDiscover.newArtists(artists, known).takeIf { it.isNotEmpty() }?.let { SpDiscoverRow("Artisti simili: $label", "Perché ascolti $artist", it) },
                playlists.takeIf { it.isNotEmpty() }?.let { SpDiscoverRow("Il tuo genere: $label", "Playlist da scoprire", it) },
            )
        }
    }

    private val _artistPages = MutableStateFlow<Map<String, Loadable<SpArtistPage>>>(emptyMap())
    /** Le pagine degli artisti aperte, per id. */
    val artistPages: StateFlow<Map<String, Loadable<SpArtistPage>>> = _artistPages.asStateFlow()

    /**
     * Le nuove uscite si cercano al massimo una volta al giorno: una richiesta per artista seguito. Dalle stesse
     * risposte esce anche l'ultima uscita di ogni artista (le storie), così non si chiede niente due volte.
     */
    fun refreshReleases(force: Boolean = false) {
        loadSeen()
        scope.launch {
            if (_artists.value.data == null) FeedCache.restore(FeedCache.spArtists)?.let { saved -> _artists.update { saved } }
            // Senza storie salvate (la prima volta) si rilegge anche se le uscite sono fresche.
            val missing = _artists.value.data == null
            load(_releases, force || missing, FeedCache.spReleases, maxAge = RELEASES_MAX_AGE) { token ->
                val artists = SpotifyApi.followedArtistItems(token)
                val responses = coroutineScope {
                    // A gruppi di 6, per non farsi rispondere "troppe richieste".
                    artists.chunked(6).flatMap { group ->
                        group.map { a -> async { runCatching { SpotifyApi.artistAlbumsRaw(token, a.id) }.getOrNull() } }.awaitAll()
                    }
                }
                val latest = artists.zip(responses).map { (a, r) -> SpArtistLatest(a, SpotifyArtist.latestRelease(r)) }
                val now = System.currentTimeMillis()
                _artists.value = Loadable(data = latest, loadedAt = now)
                FeedCache.save(FeedCache.spArtists, latest, now)
                NewReleases.pick(responses, LocalDate.now())
            }
        }
    }

    /**
     * La pagina di un artista (1.525): prima quella salvata (riaprire un artista non costa richieste per
     * [ARTIST_MAX_AGE]), altrimenti la versione leggera, [SpotifyArtist.OPEN_CALLS] richieste.
     */
    fun loadArtist(artist: SpItem, force: Boolean = false) {
        val state = _artistPages.value[artist.id]
        if (!force && state != null && (state.loading || state.data != null)) return
        _artistPages.update { it + (artist.id to (state ?: Loadable()).copy(loading = true, error = null)) }
        scope.launch {
            val saved = if (force) null else savedArtist(artist.id)
            if (saved != null) {
                _artistPages.update { it + (artist.id to Loadable(data = saved.second, loadedAt = saved.first)) }
                return@launch
            }
            val result = call { token -> SpotifyApi.artistPage(token, artist) }
            _artistPages.update { it + (artist.id to if (result.data == null) result.copy(data = state?.data) else result) }
            result.data?.let { keepArtist(it) }
        }
    }

    /** Il resto della discografia, solo quando si apre l'elenco intero (e una volta sola: poi resta salvato). */
    fun loadDiscography(artistId: String) {
        val state = _artistPages.value[artistId] ?: return
        val page = state.data ?: return
        if (state.loading || page.complete) return
        _artistPages.update { it + (artistId to state.copy(loading = true, error = null)) }
        scope.launch {
            val result = call { token -> SpotifyApi.fullDiscography(token, page) }
            _artistPages.update { it + (artistId to if (result.data == null) result.copy(data = page) else result) }
            result.data?.let { keepArtist(it) }
        }
    }

    private val artistFile = kotlinx.coroutines.sync.Mutex()

    private suspend fun savedArtist(id: String): Pair<Long, SpArtistPage>? = artistFile.withLock {
        FeedCache.restore(FeedCache.spArtistPages)?.data.orEmpty()
            .firstOrNull { (at, p) -> p.artist.id == id && System.currentTimeMillis() - at < ARTIST_MAX_AGE }
    }

    /** Salvata in cima; si tengono solo le ultime [ARTISTS_KEPT], così il file resta piccolo. */
    private suspend fun keepArtist(page: SpArtistPage) = artistFile.withLock {
        val old = FeedCache.restore(FeedCache.spArtistPages)?.data.orEmpty()
        val now = System.currentTimeMillis()
        val list = SpotifyArtist.kept(old, now to page, ARTISTS_KEPT)
        FeedCache.save(FeedCache.spArtistPages, list, now)
    }

    private const val ARTIST_MAX_AGE = 3 * 24 * 3_600_000L
    private const val ARTISTS_KEPT = 30

    /** Il primo artista di un brano o di un album (null se non ce l'ha), con l'errore da dire se Spotify non risponde. */
    suspend fun firstArtist(kind: String, id: String): Loadable<SpItem?> = call { token -> SpotifyApi.firstArtist(token, kind, id) }

    /** Aperta un'uscita, il pallino "nuovo" sparisce (anche alle prossime aperture dell'app). */
    fun markReleaseSeen(id: String) {
        if (id in _seenReleases.value) return
        _seenReleases.update { it + id }
        val text = JSONArray(_seenReleases.value.toList()).toString()
        scope.launch { DiskCache.write(SEEN_FILE, text) }
    }

    private fun loadSeen() {
        if (seenLoaded) return
        seenLoaded = true
        scope.launch {
            val saved = runCatching {
                DiskCache.read(SEEN_FILE)?.let { raw -> JSONArray(raw).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } }
            }.getOrNull().orEmpty()
            _seenReleases.update { it + saved }
        }
    }

    fun refreshPlaylists(force: Boolean = false) =
        load(_playlists, force, FeedCache.spItems("sp-playlist.json")) { token -> SpotifyApi.playlists(token) }

    private const val TOUCHED_FILE = "sp-playlists-touched.json"
    private var touchedLoaded = false
    private val _touched = MutableStateFlow<Map<String, Long>>(emptyMap())

    /** Playlist create o riempite da Canvas → quando: nella fila Musica valgono come un ascolto (1.501). */
    val touched: StateFlow<Map<String, Long>> = _touched.asStateFlow()

    fun loadTouched() {
        if (touchedLoaded) return
        touchedLoaded = true
        scope.launch {
            val saved = runCatching {
                DiskCache.read(TOUCHED_FILE)?.let { raw -> org.json.JSONObject(raw).let { o -> o.keys().asSequence().associateWith { o.getLong(it) } } }
            }.getOrNull().orEmpty()
            _touched.update { saved + it }
        }
    }

    private fun touch(playlist: SpItem) {
        loadTouched()
        _touched.update { SpotifyPlaylists.touch(it, playlist.uri, System.currentTimeMillis()) }
        val text = org.json.JSONObject(_touched.value as Map<*, *>).toString()
        scope.launch { DiskCache.write(TOUCHED_FILE, text) }
    }

    /** L'ultima playlist dove hai messo un brano: la prima chip la prossima volta. */
    var lastPlaylist: String? = null
        private set

    /** Le playlist dove si può scrivere (le tue e le collaborative), lette ogni volta: sono poche e cambiano. */
    suspend fun editablePlaylists(): Loadable<List<SpItem>> = modifyCall { token -> SpotifyApi.editablePlaylists(token) }

    /**
     * Mette [track] in [playlist]. Risponde col testo da mostrare: "Aggiunto a …", "È già in …" o l'errore.
     * Dopo, la pagina della playlist e l'elenco si rileggono, così il brano si vede subito.
     */
    suspend fun addToPlaylist(playlist: SpItem, track: SpItem): String {
        if (SpotifyPlaylists.alreadyIn(_children.value[playlist.id]?.data, track.uri)) return "È già in ${playlist.title}"
        val result = modifyCall { token ->
            // Senza i brani in memoria si leggono (i primi 100): Spotify altrimenti lo mette due volte.
            val known = runCatching { SpotifyApi.children(token, playlist) }.getOrNull()
            if (SpotifyPlaylists.alreadyIn(known, track.uri)) false
            else true.also { SpotifyApi.addToPlaylist(token, playlist.id, listOf(track.uri)) }
        }
        if (result.error != null) return result.error
        if (result.data == false) return "È già in ${playlist.title}"
        lastPlaylist = playlist.id
        touch(playlist)
        _children.update { it - playlist.id }
        refreshPlaylists(force = true)
        return "Aggiunto a ${playlist.title}"
    }

    /** Una playlist nuova chiamata [name], con [track] dentro se c'è. Risponde la playlist o l'errore. */
    suspend fun createPlaylist(name: String, track: SpItem?): Result<SpItem> {
        val result = modifyCall { token ->
            val made = SpotifyApi.createPlaylist(token, name)
            if (track != null) SpotifyApi.addToPlaylist(token, made.id, listOf(track.uri))
            made
        }
        val made = result.data ?: return Result.failure(IllegalStateException(result.error ?: "Spotify non risponde, riprova"))
        lastPlaylist = made.id
        touch(made)
        refreshPlaylists(force = true)
        return Result.success(made)
    }

    /** I brani trovati su Spotify per ogni riga cercata (1.606, idea 18): il primo risultato, quelle senza niente saltate. */
    suspend fun findTracks(queries: List<String>): Loadable<List<SpItem>> = call { token ->
        queries.mapNotNull { q -> runCatching { SpotifyApi.searchKind(token, q, "track", 1).firstOrNull() }.getOrNull() }
            .distinctBy { it.uri }
    }

    /** Una playlist nuova chiamata [name] con tutti [tracks] dentro, a gruppi di 100 come vuole Spotify. */
    suspend fun createPlaylistWith(name: String, tracks: List<SpItem>): Result<SpItem> {
        val result = modifyCall { token ->
            val made = SpotifyApi.createPlaylist(token, name)
            tracks.map { it.uri }.chunked(100).forEach { SpotifyApi.addToPlaylist(token, made.id, it) }
            made
        }
        val made = result.data ?: return Result.failure(IllegalStateException(result.error ?: "Spotify non risponde, riprova"))
        lastPlaylist = made.id
        touch(made)
        refreshPlaylists(force = true)
        return Result.success(made)
    }

    // --- Gestire una playlist (1.507) ---

    /** Il tuo id di Spotify, letto una volta: decide quali playlist si possono cambiare. */
    private var myId: String? = null

    /** I dettagli già letti, per pagina: dopo una modifica restano quelli nuovi anche se Spotify tarda. */
    private val infos = HashMap<String, SpPlaylistInfo>()

    /** Dettagli della playlist e se è tua (o collaborativa): null se Spotify non li dà (playlist di altri). */
    suspend fun playlistInfo(playlistId: String): Pair<SpPlaylistInfo, Boolean>? {
        val result = modifyCall { token ->
            val me = myId ?: SpotifyApi.myId(token).also { if (it.isNotBlank()) myId = it }
            val info = infos[playlistId] ?: SpotifyApi.playlistInfo(token, playlistId)
            info?.let { it to SpotifyPlaylists.canEdit(it, me) }
        }
        result.data?.first?.let { infos[playlistId] = it }
        return result.data
    }

    /** È nella tua libreria (si può togliere): le tue, quelle che segui. */
    fun inLibrary(playlistId: String): Boolean = _playlists.value.data.orEmpty().any { it.id == playlistId }

    /** Nome, descrizione e privata nuovi; risponde null se è andata, altrimenti l'errore da mostrare. */
    suspend fun updatePlaylist(before: SpPlaylistInfo, name: String, description: String, public: Boolean): String? {
        val body = SpotifyPlaylists.changes(before, name, description, public) ?: return null
        val result = modifyCall { token -> SpotifyApi.updatePlaylist(token, before.id, body) }
        if (result.error != null) return result.error
        val after = before.copy(
            name = body.optString("name", before.name),
            description = if (body.has("description")) body.getString("description") else before.description,
            public = if (body.has("public")) body.getBoolean("public") else before.public,
        )
        infos[before.id] = after
        // Il nome nuovo si vede subito nella fila Musica e nel titolo della pagina.
        _playlists.update { l -> l.copy(data = l.data?.map { if (it.id == before.id) it.copy(title = after.name) else it }) }
        return null
    }

    private val _likes = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    /** Il cuore del player (1.563): id del brano → ha il tuo "Mi piace". Si chiede una volta per brano. */
    val likes: StateFlow<Map<String, Boolean>> = _likes.asStateFlow()

    /** Sa se il brano [trackId] ti piace: prima dalla libreria già letta, se no una domanda sola a Spotify. */
    suspend fun checkLiked(trackId: String) {
        if (trackId.isBlank() || trackId in _likes.value) return
        if (_library.value.data?.liked?.any { it.id == trackId } == true) {
            _likes.update { it + (trackId to true) }
            return
        }
        modifyCall { token -> SpotifyApi.isLiked(token, trackId) }.data?.let { liked -> _likes.update { it + (trackId to liked) } }
    }

    /** Mette o toglie il "Mi piace": il cuore cambia subito e torna com'era se Spotify dice di no. Null = fatto. */
    suspend fun toggleLiked(trackId: String): String? {
        val before = _likes.value[trackId] == true
        _likes.update { it + (trackId to !before) }
        val result = modifyCall { token -> SpotifyApi.setLiked(token, trackId, !before) }
        if (result.error != null) {
            _likes.update { it + (trackId to before) }
            return result.error
        }
        // Tolto: sparisce subito da "Brani che ti piacciono"; messo: arriva al prossimo giro della libreria.
        if (before) _library.update { l -> l.copy(data = l.data?.let { d -> d.copy(liked = d.liked.filterNot { it.id == trackId }) }) }
        return null
    }

    /** Toglie la playlist dalla tua libreria: per Spotify è "eliminare". Null = fatto. */
    suspend fun deletePlaylist(playlist: SpItem): String? {
        val result = modifyCall { token -> SpotifyApi.unfollowPlaylist(token, playlist.id) }
        if (result.error != null) return result.error
        _playlists.update { l -> l.copy(data = l.data?.filterNot { it.id == playlist.id }) }
        if (lastPlaylist == playlist.id) lastPlaylist = null
        return null
    }

    /** "Annulla" dopo [deletePlaylist]: torna com'era, al suo posto nella fila. */
    suspend fun restorePlaylist(playlist: SpItem): String? {
        val result = modifyCall { token -> SpotifyApi.followPlaylist(token, playlist.id) }
        if (result.error != null) return result.error
        _playlists.update { l -> l.copy(data = l.data?.let { d -> if (d.any { it.id == playlist.id }) d else listOf(playlist) + d }) }
        refreshPlaylists(force = true)
        return null
    }

    private fun setTracks(playlistId: String, tracks: List<SpItem>) {
        _children.update { m -> m + (playlistId to (m[playlistId] ?: Loadable()).copy(data = tracks)) }
    }

    /** Toglie [track] da [playlist]; la riga sparisce subito, torna se Spotify dice di no. Null = fatto. */
    suspend fun removeFromPlaylist(playlist: SpItem, track: SpItem): String? {
        val before = _children.value[playlist.id]?.data.orEmpty()
        setTracks(playlist.id, SpotifyPlaylists.without(before, track.uri))
        val result = modifyCall { token -> SpotifyApi.removeFromPlaylist(token, playlist.id, track.uri) }
        if (result.error != null) setTracks(playlist.id, before)
        return result.error
    }

    /** "Annulla" dopo [removeFromPlaylist]: il brano torna alla riga [at]. */
    suspend fun putBack(playlist: SpItem, track: SpItem, at: Int): String? {
        val now = _children.value[playlist.id]?.data.orEmpty()
        setTracks(playlist.id, SpotifyPlaylists.restored(now, track, at))
        val result = modifyCall { token -> SpotifyApi.insertInPlaylist(token, playlist.id, track.uri, at) }
        if (result.error != null) setTracks(playlist.id, now)
        return result.error
    }

    /** La riga [from] va al posto [to]: in pagina subito, su Spotify dopo; se non riesce torna dov'era. */
    suspend fun moveInPlaylist(playlist: SpItem, from: Int, to: Int): String? {
        val before = _children.value[playlist.id]?.data.orEmpty()
        if (from == to || from !in before.indices || to !in before.indices) return null
        setTracks(playlist.id, SpotifyPlaylists.moved(before, from, to))
        val result = modifyCall { token -> SpotifyApi.moveInPlaylist(token, playlist.id, from, SpotifyPlaylists.insertBefore(from, to)) }
        if (result.error != null) setTracks(playlist.id, before)
        return result.error
    }

    /**
     * Come [call], ma un 403 qui vuol dire quasi sempre che l'accesso è vecchio e non ha il permesso di
     * modificare le playlist: lo dice, con dove rientrare.
     */
    private suspend fun <T> modifyCall(block: suspend (String) -> T): Loadable<T> = try {
        val token = SpotifyAuth.token() ?: return Loadable(error = "Ricollega Spotify da Impostazioni › Account")
        val data = try {
            block(token)
        } catch (e: SpotifyApiException) {
            if (e.code != 401) throw e
            block(SpotifyAuth.token(forceRefresh = true) ?: throw e)
        }
        Loadable(data = data, loadedAt = System.currentTimeMillis())
    } catch (e: SpotifyApiException) {
        Loadable(error = if (e.code == 403) "Spotify non dà il permesso: rientra da Impostazioni › Account › Spotify" else e.message.orEmpty())
    } catch (e: Exception) {
        Loadable(error = e.userMessage("Spotify non risponde"))
    }

    fun refreshLibrary(force: Boolean = false) = load(_library, force, FeedCache.spLibrary, maxAge = LIBRARY_MAX_AGE) { token ->
        coroutineScope {
            val liked = async { SpotifyApi.likedTracks(token) }
            val albums = async { runCatching { SpotifyApi.savedAlbums(token) }.getOrDefault(emptyList()) }
            val shows = async { runCatching { SpotifyApi.savedShows(token) }.getOrDefault(emptyList()) }
            SpLibrary(liked.await(), albums.await(), shows.await())
        }
    }

    /** I brani di un album o di una playlist, per metterli in coda dal fumetto senza aprirli (2026-11-24). */
    suspend fun tracksOf(parent: SpItem): Loadable<List<SpItem>> = call { token -> SpotifyApi.children(token, parent).filter { it.kind == SpKind.TRACK } }

    fun loadChildren(parent: SpItem, force: Boolean = false) {
        val state = _children.value[parent.id]
        if (!force && state != null && (state.loading || state.data != null)) return
        _children.update { it + (parent.id to (state ?: Loadable()).copy(loading = true, error = null)) }
        scope.launch {
            // L'avviso "playlist bloccata" vale solo per questa chiamata: niente ricordi di quelle prima.
            var locked: String? = null
            val result = call { token ->
                try {
                    SpotifyApi.children(token, parent)
                } catch (e: PlaylistLockedException) {
                    locked = e.message.orEmpty()
                    emptyList()
                }
            }
            _children.update { it + (parent.id to childrenState(state?.data, result, locked)) }
        }
    }

    /**
     * Stato della lista dopo una chiamata: se la chiamata fallisce si tiene l'elenco di prima (così
     * copertina, titolo e "Riproduci" restano); con la playlist bloccata si mostra l'avviso sopra
     * un elenco vuoto, ma il titolo e "Riproduci" restano perché la playlist suona lo stesso.
     */
    internal fun childrenState(previous: List<SpItem>?, result: Loadable<List<SpItem>>, locked: String?): Loadable<List<SpItem>> = when {
        locked != null && result.error == null -> result.copy(error = locked)
        result.data == null -> result.copy(data = previous)
        else -> result
    }

    fun search(query: String) {
        if (query.isBlank()) return
        _search.update { it.copy(loading = true, error = null) }
        scope.launch { _search.value = call { token -> SpotifyApi.search(token, query.trim()) } }
    }

    fun refreshPlayback() {
        scope.launch {
            val token = SpotifyAuth.token() ?: return@launch
            _playback.value = runCatching { SpotifyApi.playback(token) }.getOrNull()
        }
    }

    /**
     * Mette in pausa Spotify se suona fuori dall'app (app di Spotify, casse, computer): quando
     * parte qualcos'altro nell'app suona una cosa sola. Chiede lo stato fresco, non quello vecchio.
     */
    fun pauseRemote() {
        scope.launch {
            val token = runCatching { SpotifyAuth.token() }.getOrNull() ?: return@launch
            val state = runCatching { SpotifyApi.playback(token) }.getOrNull() ?: return@launch
            if (!state.playing) return@launch
            runCatching { SpotifyApi.pause(token) }
            // Solo se il player dell'app lo mostrava già: altrimenti non deve comparire all'improvviso.
            if (_playback.value != null) _playback.value = state.copy(playing = false)
        }
    }

    /** Chiude dal player dell'app lo Spotify che suona altrove: pausa e il mini player lo dimentica. */
    fun closeRemote() {
        _playback.value = null
        scope.launch {
            val token = runCatching { SpotifyAuth.token() }.getOrNull() ?: return@launch
            runCatching { SpotifyApi.pause(token) }
        }
    }

    fun control(action: suspend (String) -> Unit) {
        scope.launch {
            val token = SpotifyAuth.token() ?: return@launch
            runCatching { action(token) }.onFailure { _message.value = it.message }
            delay(500)
            refreshPlayback()
        }
    }

    fun clear() {
        FeedCache.clear("sp-")
        MadeStore.clear()
        _home.value = Loadable()
        _playlists.value = Loadable()
        _library.value = Loadable()
        _children.value = emptyMap()
        _search.value = Loadable()
        _releases.value = Loadable()
        _artists.value = Loadable()
        _listened.value = Loadable()
        _played.value = emptyList()
        _artistPages.value = emptyMap()
        _seenReleases.value = emptySet()
        _playback.value = null
        _touched.value = emptyMap()
        myId = null
        infos.clear()
    }

    private fun fresh(state: Loadable<*>, maxAge: Long = MAX_AGE) = state.data != null && System.currentTimeMillis() - state.loadedAt < maxAge

    private fun <T> load(
        flow: MutableStateFlow<Loadable<T>>,
        force: Boolean,
        codec: FeedCodec<T>,
        maxAge: Long = MAX_AGE,
        emptyIsStale: Boolean = false,
        block: suspend (String) -> T,
    ) {
        val state = flow.value
        // Una lista vuota salvata non basta (Scopri, 1.763): se le ricerche erano andate male si riprova subito.
        fun usable(data: T?) = !emptyIsStale || (data as? Collection<*>)?.isEmpty() != true
        if (state.loading || (!force && fresh(state, maxAge) && usable(state.data))) return
        flow.update { it.copy(loading = true, error = null) }
        scope.launch {
            var previous = state.data
            // All'avvio si vede subito l'ultima pagina salvata, intanto si scarica quella nuova.
            if (previous == null) {
                FeedCache.restore(codec)?.let { saved ->
                    previous = saved.data
                    flow.update { it.copy(data = saved.data, loadedAt = saved.loadedAt) }
                    if (!force && fresh(saved, maxAge) && usable(saved.data)) {
                        flow.update { it.copy(loading = false) }
                        return@launch
                    }
                }
            }
            val result = call(block)
            flow.value = if (result.data == null) result.copy(data = previous) else result
            result.data?.let { FeedCache.save(codec, it, result.loadedAt) }
        }
    }

    private suspend fun <T> call(block: suspend (String) -> T): Loadable<T> = try {
        val token = SpotifyAuth.token() ?: return Loadable(error = "Ricollega Spotify")
        val data = try {
            block(token)
        } catch (e: SpotifyApiException) {
            if (e.code != 401) throw e
            block(SpotifyAuth.token(forceRefresh = true) ?: throw e)
        }
        Loadable(data = data, loadedAt = System.currentTimeMillis())
    } catch (e: Exception) {
        Loadable(error = e.userMessage("Spotify non risponde"))
    }
}
