package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.clickable
import com.platinum20.dashboard.Routes

/**
 * In cima alla Home di Spotify e di YouTube (Antonio 2 dic): tre banner uno accanto all'altro, larghi uguali e tutti
 * dentro lo schermo (niente scorrimento): Mi piace (cuore), Salvati (segnalibro) e Cronologia. Sono l'unica strada per
 * la cronologia: la card Media in Home non ha più il suo simbolo né la riga nel fumetto.
 */
internal data class HomeBanner(val icon: ImageVector, val title: String, val line: String, val route: String, val color: Long)

/** I tre banner, puri: nomi e righe corti perché stanno in un terzo di schermo; la riga dice quanti sono. */
internal fun homeBanners(video: Boolean, liked: Int?, saved: Int): List<HomeBanner> = listOf(
    HomeBanner(
        Icons.Filled.Favorite, "Mi piace",
        liked?.let { countWord(it, if (video) "video" else "brano", if (video) "video" else "brani") } ?: "col cuore",
        if (video) Routes.LIKED_VIDEOS else Routes.LIKED_TRACKS, LIKED_COLOR,
    ),
    HomeBanner(
        Icons.Filled.Bookmark, "Salvati",
        if (saved == 0) "nessuno" else countWord(saved, if (video) "video" else "salvato", if (video) "video" else "salvati"),
        Routes.savedMedia(video), if (video) SAVED_VIDEO_COLOR else SAVED_MUSIC_COLOR,
    ),
    HomeBanner(
        Icons.Outlined.History, "Cronologia",
        if (video) "già guardati" else "già ascoltati",
        if (video) Routes.YOUTUBE_FEED else Routes.MUSIC_ALL, HISTORY_COLOR,
    ),
)

private fun countWord(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "$n $many"

@Composable
internal fun HomeBanners(video: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val inApp = LocalInAppNav.current
    val haptic = rememberHaptic()
    val saved = rememberSavedMedia(video)
    val library by com.platinum20.dashboard.media.spotify.SpotifyStore.library.collectAsState()
    remember { com.platinum20.dashboard.media.youtube.YtFavorites.init(context) }
    val mine by com.platinum20.dashboard.media.youtube.YtFavorites.items.collectAsState()
    val ytLiked by com.platinum20.dashboard.media.youtube.YouTubeStore.liked.collectAsState()
    val liked = if (video) (mine + ytLiked.data.orEmpty()).distinctBy { it.id }.size.takeIf { ytLiked.data != null || mine.isNotEmpty() }
    else library.data?.liked?.size
    // Come le copertine dei mix (Antonio: "come i mix di Spotify, uno accanto all'altro"): quadrate, sfumate nel loro
    // colore, il nome grande in basso; sotto, su una riga, quanti sono.
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        homeBanners(video, liked, saved.size).forEach { b ->
            Column(
                Modifier.weight(1f).bouncyPress(0.96f).clickable { haptic(Haptic.TICK); inApp?.openRoute?.invoke(b.route) },
            ) {
                CollectionCover(
                    b.icon, if (video) "VIDEO" else "MUSICA", b.title, b.color, big = false,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium),
                )
                Text(
                    b.line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
