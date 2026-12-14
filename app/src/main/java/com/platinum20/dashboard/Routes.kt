package com.platinum20.dashboard

import android.net.Uri
import com.platinum20.dashboard.media.MediaService
import com.platinum20.dashboard.ui.screens.ItemKind
import com.platinum20.dashboard.ui.screens.SearchFilter
import com.platinum20.dashboard.ui.screens.SettingsPage
import com.platinum20.dashboard.ui.screens.card

object Routes {
    const val HOME = "home"
    const val NEWS = "news"
    const val SETTINGS = "settings"
    const val SETTINGS_PAGE = "settings/page/{page}"
    /** Le Impostazioni aperte alla parte di una sezione della barra ([HOME], [NEWS], [NOTES], [MEDIA]). */
    fun settingsPage(page: SettingsPage) = "settings/page/${page.name}"
    const val UPDATES = "settings/updates"
    /** Il manuale vivo dei pezzi (revisione congrua 68). */
    const val PIECES = "settings/pieces"
    const val AUTOFILL = "settings/autofill"
    const val MAIL = "home/mail/{id}"
    fun mail(id: String) = "home/mail/${Uri.encode(id)}"
    const val WEATHER = "home/weather"
    const val WEATHER_PLACE = "home/weather/place"
    const val CUSTOMIZE = "home/customize"
    const val SIM = "home/sim"
    /** L'archivio di Per dopo (1.493): le cose fatte, si apre toccando la card. */
    const val LATER_ARCHIVE = "home/later/archive"
    const val JOTTINGS_ARCHIVE = "home/jottings/archive"
    /** Il Cestino delle note (idea Notion 1): dalla riga in fondo alla pagina Appunti. */
    const val NOTE_TRASH = "home/jottings/trash"
    /** Un documento fotografato con la graffetta (dalla card Documenti della Home). */
    const val DOCUMENT = "home/document/{id}"
    /** Il portafoglio dei documenti (2026-12-07): dal titolo della card Documenti. */
    const val DOCUMENTS = "home/documents"
    fun document(id: Long) = "home/document/$id"
    /** L'accesso a Creators Pro per i turni di lavoro (una volta, poi la lettura è nascosta). */
    const val SHIFTS = "settings/shifts"
    /** La scheda della barra da accendere: una pagina aperta dalla Home tiene accesa la Home. */
    fun barTab(route: String?): String? = when {
        route == null -> null
        // Il calendario e le pagine aperte dalla Home (Da fare, Meteo, #etichette…) tengono accesa la Home.
        route.startsWith("home") || route.startsWith("notes") -> HOME
        route.startsWith("media") -> MEDIA
        route.startsWith("news") -> NEWS
        else -> route
    }

    /**
     * La regola della barra e del + (1.624, Antonio): ci sono dove si sfoglia un elenco, mancano dentro una cosa
     * sola (pagine con i loro tasti in fondo, player, lettore), nelle impostazioni e in Cerca.
     */
    fun hasBar(route: String?): Boolean = route in BAR_PAGES

    private val BAR_PAGES = setOf(
        HOME, NEWS, MEDIA, NOTES,
        LATER_ARCHIVE, JOTTINGS_ARCHIVE, NOTE_TRASH, WEATHER, SIM, TAG, PERSON, DOCUMENTS,
        RADIO, PODCAST, SPOTIFY_ITEM, YOUTUBE_CHANNEL, YOUTUBE_PLAYLIST, YOUTUBE_FEED,
        MEDIA_MIX, MEDIA_NEWS, SAVED_MEDIA, MUSIC_ALL, MUSIC_DISCOVER, LIKED_TRACKS,
    )
    const val SEARCH = "home/search"
    const val SEARCH_PATTERN = "home/search?f={f}&q={q}"
    /** Cerca, ristretta a una fonte ([filter]) e con la parola già scritta ([query], dal + con "Tutti i risultati"). */
    fun search(filter: SearchFilter?, query: String = ""): String {
        val args = listOfNotNull(filter?.let { "f=${it.name}" }, query.takeIf { it.isNotBlank() }?.let { "q=${Uri.encode(it)}" })
        return if (args.isEmpty()) SEARCH else SEARCH + "?" + args.joinToString("&")
    }
    const val NOTES = "notes"
    const val NOTE_EDIT = "notes/edit?id={id}&find={find}&at={at}"
    const val MEDIA = "media"
    const val VIDEO = "media/video"
    const val VIDEO_PATTERN = "media/video?uri={uri}"

    const val YOUTUBE_FEED = "media/youtube"
    const val RADIO = "media/radio"
    const val PODCAST = "media/podcast"
    /** Il player grande unico (musica, radio, podcast). */
    const val PLAYER = "media/player"
    /** Sotto il player: qui il mini player si vede (si sistema la coda e si vede cosa suona). */
    const val QUEUE = "media/player/queue"
    const val YOUTUBE_WATCH = "media/watch?url={url}"
    /** Tutti i video di un canale YouTube (dal tocco sul canale nella pagina del video). */
    const val YOUTUBE_CHANNEL = "media/channel/{id}?title={title}&avatar={avatar}"
    fun youtubeChannel(c: com.platinum20.dashboard.media.youtube.YtChannel) =
        "media/channel/${c.id}?title=${Uri.encode(c.title)}&avatar=${Uri.encode(c.thumbnail)}"
    // Playlist e Mi piace di YouTube come pagine vere (1.357).
    const val YOUTUBE_PLAYLIST = "media/playlist/{id}?title={title}&count={count}"
    fun youtubePlaylist(p: com.platinum20.dashboard.media.youtube.YtPlaylist) =
        "media/playlist/${Uri.encode(p.id)}?title=${Uri.encode(p.title)}&count=${p.count}"
    /** I brani che ti piacciono (1.488): Mi piace diviso in brani e video. */
    const val LIKED_TRACKS = "media/liked/tracks"
    /** I video che ti piacciono (2 dic): dal banner in cima alla Home di YouTube. */
    const val LIKED_VIDEOS = "media/liked/videos"
    /** Un mix di Per te come pagina sua, con Riproduci (1.486). */
    const val MEDIA_MIX = "media/mix/{id}"
    fun mix(id: String) = "media/mix/${Uri.encode(id)}"
    /** Tutte le novità in verticale, dall'ultima tessera della fila (1.486). */
    const val MEDIA_NEWS = "media/news"
    /** Le cose salvate per dopo di una fila di Media (1.490): video o musica. */
    const val SAVED_MEDIA = "media/saved/{kind}"
    fun savedMedia(video: Boolean) = "media/saved/" + if (video) "video" else "musica"
    /** Scopri della musica (1.488): il tastino a destra del titolo Musica. */
    const val MUSIC_DISCOVER = "media/discover"
    /** Tutta la fila Musica in verticale, dal titolo (1.492). */
    const val MUSIC_ALL = "media/music"
    /** Un artista, un album o una playlist di Spotify come pagina sua (1.481: Musica non è più una pagina a parte). */
    const val SPOTIFY_ITEM = "media/spotify/item/{kind}/{id}?title={title}&subtitle={subtitle}&image={image}"
    fun spotifyItem(i: com.platinum20.dashboard.media.spotify.SpItem) =
        "media/spotify/item/${i.kind.name}/${Uri.encode(i.id)}?title=${Uri.encode(i.title)}&subtitle=${Uri.encode(i.subtitle)}&image=${Uri.encode(i.image)}"
    const val LOGIN = "settings/login/{service}"

    /** Il player YouTube dell'app (senza la pagina del sito); senza [url] mostra il video in corso. */
    fun youtubeWatch(url: String? = null) = "media/watch" + (url?.let { "?url=${Uri.encode(it)}" } ?: "")

    /** I video di YouTube nel loro player (con il video), tutto il resto nel player unico. */
    fun mediaPlayer(service: MediaService, url: String? = null) =
        when {
            service == MediaService.YOUTUBE && (url != null || com.platinum20.dashboard.media.youtube.player.YtPlayer.now.value?.audioOnly != true) -> youtubeWatch(url)
            else -> PLAYER
        }

    fun login(service: MediaService) = "settings/login/${service.name}"

    /** [find] = la parola cercata in Cerca ovunque: la nota si apre su quella riga, con la parola colorata. */
    fun noteEdit(id: Long?, find: String = "", at: String = "") =
        "notes/edit?id=${id ?: -1L}" + (if (find.isEmpty()) "" else "&find=${android.net.Uri.encode(find)}") +
            (if (at.isEmpty()) "" else "&at=${android.net.Uri.encode(at)}")

    /** La pagina a schermo intero di un promemoria, una data, un pacco, o un'abitudine. */
    const val NOTE_ITEM = "notes/item/{kind}/{id}"

    fun noteItem(kind: ItemKind, id: Long) = "notes/item/${kind.name}/$id"

    /** La pagina di un'etichetta delle note (#casa) e di una persona dei turni (@Marco), 2026-11-23. */
    const val TAG = "notes/tag/{name}"
    fun tag(name: String) = "notes/tag/${Uri.encode(name)}"
    const val PERSON = "notes/person/{name}"
    fun person(name: String) = "notes/person/${Uri.encode(name)}"
    const val READER = "news/reader?url={url}&source={source}&title={title}"
    const val WEB_PAGE = "news/web?url={url}&source={source}"

    fun reader(url: String, source: String, title: String = "") =
        "news/reader?url=${Uri.encode(url)}&source=${Uri.encode(source)}&title=${Uri.encode(title)}"

    fun webPage(url: String, source: String) = "news/web?url=${Uri.encode(url)}&source=${Uri.encode(source)}"

    const val CALENDAR_EVENT = "home/calendar/event?id={id}&begin={begin}&end={end}"

    fun calendarEvent(id: Long, begin: Long = 0, end: Long = 0) = "home/calendar/event?id=$id&begin=$begin&end=$end"

}
