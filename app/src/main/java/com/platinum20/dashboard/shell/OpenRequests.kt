package com.platinum20.dashboard.shell

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.size
import androidx.navigation.NavHostController
import com.platinum20.dashboard.OpenRequest
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.capture.CaptureComposer
import com.platinum20.dashboard.media.MediaLauncher
import com.platinum20.dashboard.media.MediaService
import com.platinum20.dashboard.media.PlayerService
import com.platinum20.dashboard.media.spotify.SpotifyPlayer
import com.platinum20.dashboard.media.youtubeWatchUrl
import com.platinum20.dashboard.ui.screens.ItemKind

/**
 * Quello che chiede un widget o una notifica ([OpenRequest]): prima si torna alla Home (o a News), poi si apre la
 * pagina giusta sopra, così Indietro riporta sempre lì. [onVoice] = il microfono del widget Scrivi.
 */
internal fun openFrom(
    request: OpenRequest,
    navController: NavHostController,
    context: Context,
    openNote: (Long?) -> Unit,
    onVoice: () -> Unit,
) {
    runCatching {
        navController.switchTab(
            when (request.target) {
                // Il titolo delle notizie nel widget apre la scheda News (la pagina del punto del giorno non c'è più).
                OpenRequest.RECAP -> Routes.NEWS
                else -> Routes.HOME
            }
        )
        when (request.target) {
            OpenRequest.NOTES -> navController.navigate(Routes.NOTES) { launchSingleTop = true }
            OpenRequest.UPDATES -> {
                // Le Impostazioni non sono più una scheda: Oggi → Impostazioni → Aggiornamenti.
                navController.navigate(Routes.SETTINGS)
                navController.navigate(Routes.UPDATES)
            }
            OpenRequest.WEATHER -> navController.navigate(Routes.WEATHER)
            OpenRequest.ITEM -> request.url.toLongOrNull()?.let { id ->
                val kind = runCatching { ItemKind.valueOf(request.source) }.getOrDefault(ItemKind.TASK)
                navController.navigate(Routes.noteItem(kind, id))
            }
            OpenRequest.EVENT -> request.url.split("/").mapNotNull { it.toLongOrNull() }.takeIf { it.size == 3 }?.let { (id, begin, end) ->
                navController.navigate(Routes.calendarEvent(id, begin, end))
            }
            OpenRequest.SIM -> navController.navigate(Routes.SIM)
            OpenRequest.LATER -> navController.navigate(Routes.LATER_ARCHIVE)
            OpenRequest.NOTE -> request.url.toLongOrNull()?.let { openNote(it) }
            OpenRequest.WRITE -> CaptureComposer.open()
            OpenRequest.VOICE -> onVoice()
            OpenRequest.RECAP -> Unit
            OpenRequest.ARTICLE -> if (request.url.isNotBlank()) {
                navController.navigate(Routes.reader(request.url, request.source, request.title))
            }
            OpenRequest.MEDIA -> if (request.source == PlayerService.SOURCE_PLAYER || request.source == "RADIO") {
                navController.navigate(Routes.PLAYER) { launchSingleTop = true }
            } else {
                MediaService.entries.firstOrNull { it.name == request.source }
                    ?.let { navController.navigate(Routes.mediaPlayer(it)) }
            }
            OpenRequest.PLAY -> if (request.url.isNotBlank()) {
                val youtube = youtubeWatchUrl(request.url)
                when {
                    youtube != null -> navController.navigate(Routes.youtubeWatch(youtube))
                    SpotifyPlayer.spotifyUri(request.url) != null -> {
                        SpotifyPlayer.playLink(context, request.url)
                        navController.navigate(Routes.PLAYER)
                    }
                    else -> navController.navigate(MediaLauncher.playVideo(context, Uri.parse(request.url)))
                }
            }
        }
    }
}
