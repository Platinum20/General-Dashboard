package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.Routes

/**
 * In cima alla Home di Spotify e di YouTube (Antonio 2 dic): tre banner larghi quanto lo schermo, uno sotto l'altro,
 * Mi piace (cuore), Salvati (segnalibro) e Cronologia. Le loro tessere non stanno più nelle file di Media.
 */
internal data class HomeBanner(val icon: ImageVector, val title: String, val line: String, val route: String)

/** I tre banner, puri: la riga sotto dice quanti sono, o cosa c'è dentro quando non si sa ancora. */
internal fun homeBanners(video: Boolean, liked: Int?, saved: Int): List<HomeBanner> = listOf(
    HomeBanner(
        Icons.Filled.Favorite, if (video) "Video che ti piacciono" else "Brani che ti piacciono",
        liked?.let { countWord(it, if (video) "video" else "brano", if (video) "video" else "brani") } ?: "quelli col cuore",
        if (video) Routes.LIKED_VIDEOS else Routes.LIKED_TRACKS,
    ),
    HomeBanner(
        Icons.Filled.Bookmark, "Salvati",
        if (saved == 0) "niente per ora: tieni premuto e Salva" else countWord(saved, if (video) "video" else "salvato", if (video) "video" else "salvati"),
        Routes.savedMedia(video),
    ),
    HomeBanner(
        Icons.Outlined.History, "Cronologia",
        if (video) "i video che hai guardato" else "i brani ascoltati di recente",
        if (video) Routes.YOUTUBE_FEED else Routes.MUSIC_ALL,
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
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        homeBanners(video, liked, saved.size).forEach { b ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.glassCard,
                border = glassRim(),
                modifier = Modifier.fillMaxWidth().bouncyPress(0.98f).clip(MaterialTheme.shapes.large),
                onClick = { haptic(Haptic.TICK); inApp?.openRoute?.invoke(b.route) },
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(b.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(b.line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
