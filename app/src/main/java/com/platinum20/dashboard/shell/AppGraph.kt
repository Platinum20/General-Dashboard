@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.platinum20.dashboard.shell

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.media.MediaService
import com.platinum20.dashboard.ui.screens.ArticleScreen
import com.platinum20.dashboard.ui.screens.AutoFillScreen
import com.platinum20.dashboard.ui.screens.CustomizeScreen
import com.platinum20.dashboard.ui.screens.EventDetailScreen
import com.platinum20.dashboard.ui.screens.HomeScreen
import com.platinum20.dashboard.ui.screens.ItemDetailScreen
import com.platinum20.dashboard.ui.screens.ItemKind
import com.platinum20.dashboard.ui.screens.ListenScreen
import com.platinum20.dashboard.ui.screens.LoginScreen
import com.platinum20.dashboard.ui.screens.MailScreen
import com.platinum20.dashboard.ui.screens.Motion
import com.platinum20.dashboard.ui.screens.NewsScreen
import com.platinum20.dashboard.ui.screens.NoteEditorScreen
import com.platinum20.dashboard.ui.screens.NotesScreen
import com.platinum20.dashboard.ui.screens.PlacePickerScreen
import com.platinum20.dashboard.ui.screens.PlayerScreen
import com.platinum20.dashboard.ui.screens.ReaderScreen
import com.platinum20.dashboard.ui.screens.SearchFilter
import com.platinum20.dashboard.ui.screens.SearchScreen
import com.platinum20.dashboard.ui.screens.SettingsPage
import com.platinum20.dashboard.ui.screens.SettingsPageScreen
import com.platinum20.dashboard.ui.screens.SettingsScreen
import com.platinum20.dashboard.ui.screens.SimScreen
import com.platinum20.dashboard.ui.screens.UpdatesScreen
import com.platinum20.dashboard.ui.screens.VideoPlayerScreen
import com.platinum20.dashboard.ui.screens.WeatherScreen
import com.platinum20.dashboard.ui.screens.card

/**
 * Tutte le pagine dell'app, per rotta ([Routes]). [padding] = lo spazio della barra in basso, per le pagine che sono
 * un elenco; [openNote] apre una nota (o la cosa che una nota salvata ricorda).
 */
internal fun NavGraphBuilder.canvasPages(
    navController: NavHostController,
    padding: PaddingValues,
    openNote: (Long?) -> Unit,
) {
    composable(Routes.HOME) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        HomeScreen(
            bottomPadding = padding,
            onOpenNews = { navController.switchTab(Routes.NEWS) },
            onOpenWeather = { navController.navigate(Routes.WEATHER) },
            onOpenArticle = { navController.navigate(Routes.reader(it.link, it.source.name, it.title)) },
            onOpenNotes = { navController.openCalendar() },
            onCustomize = { navController.navigate(Routes.CUSTOMIZE) },
            onSearch = { navController.navigate(Routes.SEARCH) },
            onOpenAutoFill = { navController.navigate(Routes.AUTOFILL) },
            onOpenNote = { openNote(it) },
        )
        }
    }
    // La pagina Media non c'è più (1.634): un vecchio collegamento (note, widget) torna in Home.
    composable(Routes.MEDIA) {
        LaunchedEffect(Unit) { navController.popBackStack(Routes.HOME, inclusive = false) }
    }
    // Dalla 1.437 la radio è una sezione da sola e i podcast stanno in Musica: la vecchia strada dei podcast apre Musica.
    composable(Routes.RADIO) {
        ListenScreen(onBack = { navController.popBackStack() })
    }
    // "I tuoi podcast" (1.481): una riga in fondo a Media.
    composable(Routes.PODCAST) {
        com.platinum20.dashboard.ui.screens.PodcastsScreen(onBack = { navController.popBackStack() })
    }
    composable(
        Routes.SPOTIFY_ITEM,
        arguments = listOf(
            navArgument("kind") { type = NavType.StringType },
            navArgument("id") { type = NavType.StringType },
            navArgument("title") { type = NavType.StringType; defaultValue = "" },
            navArgument("subtitle") { type = NavType.StringType; defaultValue = "" },
            navArgument("image") { type = NavType.StringType; defaultValue = "" },
        ),
    ) { entry ->
        val args = entry.arguments
        val kind = runCatching { com.platinum20.dashboard.media.spotify.SpKind.valueOf(args?.getString("kind").orEmpty()) }
            .getOrDefault(com.platinum20.dashboard.media.spotify.SpKind.ARTIST)
        val id = args?.getString("id").orEmpty()
        com.platinum20.dashboard.ui.screens.SpotifyItemScreen(
            item = com.platinum20.dashboard.media.spotify.SpItem(
                id, "spotify:${kind.name.lowercase()}:$id", kind,
                args?.getString("title").orEmpty(), args?.getString("subtitle").orEmpty(), args?.getString("image").orEmpty(),
            ),
            onBack = { navController.popBackStack() },
            onOpenItem = { navController.navigate(Routes.spotifyItem(it)) },
        )
    }
    composable(
        Routes.PLAYER,
        // Come il video: il player sale dal basso (dal mini player) e chiudendolo ci ridiscende.
        enterTransition = { slideInVertically(Motion.settle()) { it / 3 } + fadeIn(tween(Motion.ENTER_MS - 140)) },
        popExitTransition = {
            if (com.platinum20.dashboard.ui.screens.MiniDock.docking) com.platinum20.dashboard.ui.screens.MiniDock.holdExit
            else slideOutVertically(tween(Motion.ENTER_MS - 120, easing = Motion.Accelerate)) { it / 2 } + fadeOut(tween(Motion.ENTER_MS - 140))
        },
    ) {
        PlayerScreen(
            onBack = { navController.popBackStack() },
            onOpenChannel = { navController.navigate(Routes.youtubeChannel(it)) },
        )
    }
    composable(
        Routes.YOUTUBE_CHANNEL,
        arguments = listOf(
            navArgument("id") { type = NavType.StringType },
            navArgument("title") { type = NavType.StringType; defaultValue = "" },
            navArgument("avatar") { type = NavType.StringType; defaultValue = "" },
        ),
    ) { entry ->
        val args = entry.arguments
        com.platinum20.dashboard.ui.screens.YouTubeChannelScreen(
            channel = com.platinum20.dashboard.media.youtube.YtChannel(
                args?.getString("id").orEmpty(),
                args?.getString("title").orEmpty(),
                args?.getString("avatar").orEmpty(),
            ),
            onBack = { navController.popBackStack() },
            onPlay = { navController.navigate(Routes.youtubeWatch(it)) },
            onOpenPlaylist = { navController.navigate(Routes.youtubePlaylist(it)) },
        )
    }
    composable(
        Routes.YOUTUBE_WATCH,
        arguments = listOf(navArgument("url") { type = NavType.StringType; nullable = true; defaultValue = null }),
        // Il video sale dal basso; chiuso (trascinandolo giù o col tasto) vola nel mini player, col gesto indietro scende.
        enterTransition = { slideInVertically(Motion.settle()) { it / 3 } + fadeIn(tween(Motion.ENTER_MS - 140)) },
        popExitTransition = {
            if (com.platinum20.dashboard.ui.screens.MiniDock.docking) com.platinum20.dashboard.ui.screens.MiniDock.holdExit
            else slideOutVertically(tween(Motion.ENTER_MS - 120, easing = Motion.Accelerate)) { it / 2 } + fadeOut(tween(Motion.ENTER_MS - 140))
        },
    ) { entry ->
        // Lo stesso player unico: con un video mostra la pagina del video.
        PlayerScreen(
            startUrl = entry.arguments?.getString("url"),
            onBack = { navController.popBackStack() },
            onOpenChannel = { navController.navigate(Routes.youtubeChannel(it)) },
        )
    }
    // Cronologia (1.481): una riga in fondo a Media, non più una scheda di Video.
    composable(Routes.YOUTUBE_FEED) {
        com.platinum20.dashboard.ui.screens.YouTubeHistoryScreen(
            onBack = { navController.popBackStack() },
            onPlay = { navController.navigate(Routes.youtubeWatch(it)) },
        )
    }
    composable(
        Routes.YOUTUBE_PLAYLIST,
        arguments = listOf(
            navArgument("id") { type = NavType.StringType },
            navArgument("title") { type = NavType.StringType; defaultValue = "" },
            navArgument("count") { type = NavType.IntType; defaultValue = 0 },
        ),
    ) { entry ->
        val args = entry.arguments
        com.platinum20.dashboard.ui.screens.YouTubePlaylistScreen(
            playlist = com.platinum20.dashboard.media.youtube.YtPlaylist(
                args?.getString("id").orEmpty(),
                args?.getString("title").orEmpty(),
                "",
                args?.getInt("count") ?: 0,
            ),
            onBack = { navController.popBackStack() },
            onPlay = { navController.navigate(Routes.youtubeWatch(it)) },
        )
    }
    composable(Routes.MEDIA_MIX, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
        com.platinum20.dashboard.ui.screens.MixScreen(
            mixId = entry.arguments?.getString("id").orEmpty(),
            onBack = { navController.popBackStack() },
        )
    }
    // Le pagine di Video e Musica crescono dalla loro card in Home (2026-11-25).
    composable(Routes.MEDIA_NEWS) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        com.platinum20.dashboard.ui.screens.MediaNewsScreen(
            onBack = { navController.popBackStack() },
            onPlayVideo = { navController.navigate(Routes.youtubeWatch(it)) },
        )
        }
    }
    composable(Routes.SAVED_MEDIA) { entry ->
        com.platinum20.dashboard.ui.screens.SavedMediaScreen(
            video = entry.arguments?.getString("kind") == "video",
            onBack = { navController.popBackStack() },
            onOpenRoute = { navController.navigate(it) },
        )
    }
    composable(Routes.MUSIC_ALL) {
        com.platinum20.dashboard.ui.screens.MusicAllScreen(
            onBack = { navController.popBackStack() },
            onOpenRoute = { navController.navigate(it) },
        )
    }
    composable(Routes.MUSIC_DISCOVER) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        com.platinum20.dashboard.ui.screens.MusicDiscoverScreen(
            onBack = { navController.popBackStack() },
            onOpen = { navController.navigate(Routes.spotifyItem(it)) },
        )
        }
    }
    composable(Routes.LIKED_VIDEOS) {
        com.platinum20.dashboard.ui.screens.MediaLikedScreen(
            videosOnly = true,
            onBack = { navController.popBackStack() },
            onPlayVideo = { navController.navigate(Routes.youtubeWatch(it)) },
        )
    }
    composable(Routes.LIKED_TRACKS) {
        com.platinum20.dashboard.ui.screens.MediaLikedScreen(
            videosOnly = false,
            onBack = { navController.popBackStack() },
            onPlayVideo = { navController.navigate(Routes.youtubeWatch(it)) },
        )
    }
    composable(
        Routes.VIDEO_PATTERN,
        arguments = listOf(navArgument("uri") { type = NavType.StringType; nullable = true; defaultValue = null }),
    ) { entry ->
        VideoPlayerScreen(
            onBack = { navController.popBackStack() },
            onOpenYouTube = { navController.navigate(Routes.youtubeWatch(it)) },
            onOpenPlayer = { navController.navigate(Routes.PLAYER) },
        )
    }
    composable(
        Routes.LOGIN,
        arguments = listOf(navArgument("service") { type = NavType.StringType }),
    ) { entry ->
        val service = MediaService.entries.firstOrNull { it.name == entry.arguments?.getString("service") }
            ?: MediaService.YOUTUBE
        LoginScreen(service = service, onDone = { navController.popBackStack() })
    }
    composable(
        Routes.SEARCH_PATTERN,
        arguments = listOf(
            navArgument("f") { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument("q") { type = NavType.StringType; nullable = true; defaultValue = null },
        ),
    ) { entry ->
        SearchScreen(
            initialQuery = entry.arguments?.getString("q").orEmpty(),
            initialFilter = entry.arguments?.getString("f")
                ?.let { f -> SearchFilter.entries.firstOrNull { it.name == f } } ?: SearchFilter.ALL,
            onBack = { navController.popBackStack() },
            onOpenNote = { openNote(it) },
            onOpenNotes = { navController.openCalendar() },
            onOpenArticle = { navController.navigate(Routes.reader(it.link, it.source.name, it.title)) },
            onOpenPlayer = { navController.navigate(Routes.PLAYER) { launchSingleTop = true } },
            onWatch = { navController.navigate(Routes.youtubeWatch(it)) },
        )
    }
    composable(Routes.CUSTOMIZE) {
        CustomizeScreen(onBack = { navController.popBackStack() })
    }
    composable(Routes.NOTES) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        NotesScreen(
            bottomPadding = padding,
            onBack = { navController.popBackStack() },
            onOpenNote = { openNote(it) },
            onOpenEvent = { navController.navigate(Routes.calendarEvent(it.eventId, it.begin, it.end)) },
        )
        }
    }
    composable(
        Routes.NOTE_EDIT,
        arguments = listOf(
            navArgument("id") { type = NavType.LongType; defaultValue = -1L },
            navArgument("find") { type = NavType.StringType; defaultValue = "" },
            // Il titolo su cui aprirla (link "@" a un titolo, 2026-12-08).
            navArgument("at") { type = NavType.StringType; defaultValue = "" },
        ),
    ) { entry ->
        // Il titolo della nota vola dalla sua riga (2026-11-24, proposta 5).
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        NoteEditorScreen(
            noteId = entry.arguments?.getLong("id")?.takeIf { it >= 0 },
            find = entry.arguments?.getString("find").orEmpty(),
            at = entry.arguments?.getString("at").orEmpty(),
            onBack = { navController.popBackStack() },
        )
        }
    }
    composable(
        Routes.NOTE_ITEM,
        arguments = listOf(
            navArgument("kind") { type = NavType.StringType },
            navArgument("id") { type = NavType.LongType; defaultValue = -1L },
        ),
    ) { entry ->
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        ItemDetailScreen(
            kind = ItemKind.entries.firstOrNull { it.name == entry.arguments?.getString("kind") } ?: ItemKind.TASK,
            id = entry.arguments?.getLong("id") ?: -1L,
            onBack = { navController.popBackStack() },
        )
        }
    }
    // Le pagine delle card della Home (1.357): la card si allarga fino a diventare la pagina, come Calendario.
    composable(Routes.WEATHER) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        WeatherScreen(
            onBack = { navController.popBackStack() },
            onPickPlace = { navController.navigate(Routes.WEATHER_PLACE) },
        )
        }
    }
    composable(Routes.TAG, arguments = listOf(navArgument("name") { type = NavType.StringType })) { entry ->
        com.platinum20.dashboard.ui.screens.TagScreen(name = entry.arguments?.getString("name").orEmpty(), onBack = { navController.popBackStack() })
    }
    composable(Routes.PERSON, arguments = listOf(navArgument("name") { type = NavType.StringType })) { entry ->
        com.platinum20.dashboard.ui.screens.PersonScreen(name = entry.arguments?.getString("name").orEmpty(), onBack = { navController.popBackStack() })
    }
    composable(Routes.LATER_ARCHIVE) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        com.platinum20.dashboard.ui.screens.LaterArchiveScreen(onBack = { navController.popBackStack() })
        }
    }
    composable(Routes.JOTTINGS_ARCHIVE) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        com.platinum20.dashboard.ui.screens.LaterArchiveScreen(onBack = { navController.popBackStack() })
        }
    }
    composable(Routes.NOTE_TRASH) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        com.platinum20.dashboard.ui.screens.NoteTrashScreen(onBack = { navController.popBackStack() })
        }
    }
    composable(Routes.SIM) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        SimScreen(onBack = { navController.popBackStack() }, bottomPadding = padding)
        }
    }
    composable(Routes.DOCUMENTS) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        com.platinum20.dashboard.ui.screens.DocumentsPage(onBack = { navController.popBackStack() }, onOpen = { navController.navigate(Routes.document(it)) })
        }
    }
    composable(Routes.DOCUMENT, arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })) { entry ->
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
        com.platinum20.dashboard.ui.screens.DocumentScreen(id = entry.arguments?.getLong("id") ?: -1L, onBack = { navController.popBackStack() })
        }
    }
    composable(Routes.SHIFTS) {
        com.platinum20.dashboard.ui.screens.ShiftsLoginScreen(onClose = { navController.popBackStack() })
    }
    composable(Routes.WEATHER_PLACE) {
        PlacePickerScreen(onBack = { navController.popBackStack() })
    }
    composable(Routes.NEWS) {
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
            NewsScreen(
                bottomPadding = padding,
                onOpenArticle = { navController.navigate(Routes.reader(it.link, it.source.name, it.title)) },
                onBack = { navController.popBackStack() },
            )
        }
    }
    composable(Routes.SETTINGS) {
        SettingsScreen(
            onBack = { navController.popBackStack() },
            onOpenPage = { navController.navigate(Routes.settingsPage(it)) },
            onOpenAutoFill = { navController.navigate(Routes.AUTOFILL) },
            onOpenCustomize = { navController.navigate(Routes.CUSTOMIZE) },
            onPickPlace = { navController.navigate(Routes.WEATHER_PLACE) },
        )
    }
    composable(Routes.SETTINGS_PAGE, arguments = listOf(navArgument("page") { type = NavType.StringType })) { entry ->
        val page = SettingsPage.entries.firstOrNull { it.name == entry.arguments?.getString("page") } ?: SettingsPage.HOME
        SettingsPageScreen(
            page = page,
            onBack = { navController.popBackStack() },
            onOpenUpdates = { navController.navigate(Routes.UPDATES) },
            onCustomize = { navController.navigate(Routes.CUSTOMIZE) },
            onLogin = { navController.navigate(Routes.login(it)) },
            onPickPlace = { navController.navigate(Routes.WEATHER_PLACE) },
            onOpenPage = { navController.navigate(Routes.settingsPage(it)) },
        )
    }
    composable(Routes.AUTOFILL) {
        AutoFillScreen(onBack = { navController.popBackStack() })
    }
    composable(Routes.MAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
        MailScreen(id = entry.arguments?.getString("id").orEmpty(), onBack = { navController.popBackStack() })
    }
    composable(
        Routes.READER,
        arguments = listOf(
            navArgument("url") { type = NavType.StringType; defaultValue = "" },
            navArgument("source") { type = NavType.StringType; defaultValue = "" },
            navArgument("title") { type = NavType.StringType; defaultValue = "" },
        ),
    ) { entry ->
        val source = entry.arguments?.getString("source").orEmpty()
        CompositionLocalProvider(com.platinum20.dashboard.ui.screens.LocalRouteScope provides this) {
            ReaderScreen(
                sourceName = source,
                fallbackTitle = entry.arguments?.getString("title").orEmpty(),
                onBack = { navController.popBackStack() },
                onOpenLink = { navController.navigate(Routes.reader(it, source)) },
                onOpenArticle = { navController.navigate(Routes.reader(it.link, it.source.name, it.title)) },
                // "Prossima nuova" prende il posto dell'articolo letto: indietro torna alla lista.
                onOpenNext = {
                    navController.navigate(Routes.reader(it.link, it.source.name, it.title)) {
                        popUpTo(Routes.READER) { inclusive = true }
                    }
                },
            )
        }
    }
    composable(
        Routes.WEB_PAGE,
        arguments = listOf(
            navArgument("url") { type = NavType.StringType; defaultValue = "" },
            navArgument("source") { type = NavType.StringType; defaultValue = "" },
        ),
    ) { entry ->
        ArticleScreen(
            url = entry.arguments?.getString("url").orEmpty(),
            sourceName = entry.arguments?.getString("source").orEmpty(),
            onBack = { navController.popBackStack() },
        )
    }
    composable(
        Routes.CALENDAR_EVENT,
        arguments = listOf(
            navArgument("id") { type = NavType.LongType; defaultValue = -1L },
            navArgument("begin") { type = NavType.LongType; defaultValue = 0L },
            navArgument("end") { type = NavType.LongType; defaultValue = 0L },
        ),
    ) { entry ->
        EventDetailScreen(
            eventId = entry.arguments?.getLong("id") ?: -1L,
            begin = entry.arguments?.getLong("begin") ?: 0L,
            end = entry.arguments?.getLong("end") ?: 0L,
            onBack = { navController.popBackStack() },
        )
    }
    composable(Routes.UPDATES) {
        UpdatesScreen(onBack = { navController.popBackStack() })
    }
    composable(Routes.PIECES) {
        com.platinum20.dashboard.ui.screens.PiecesScreen(onBack = { navController.popBackStack() })
    }
}
