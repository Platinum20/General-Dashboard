package com.platinum20.dashboard.shell

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.rememberNavController
import com.platinum20.dashboard.OpenRequest
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.media.spotify.SpotifyPlayer
import com.platinum20.dashboard.tourNavigate
import com.platinum20.dashboard.ui.screens.InAppLinks
import com.platinum20.dashboard.ui.screens.InAppNav
import com.platinum20.dashboard.ui.screens.LinkTarget
import com.platinum20.dashboard.ui.screens.LocalInAppNav

/*
 * Come ci si muove nell'app: la Home è il fondo, tutto il resto si apre sopra (News e Media comprese), i link restano
 * dentro l'app. Le pagine sono in AppGraph.kt, i collegamenti da widget e notifiche in OpenRequests.kt.
 */

/** La barra in basso entra con questa molla. */
internal val pageSpring = spring(
    dampingRatio = 0.72f,
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

/** Il calendario non è più una scheda della barra: si apre sopra la Home. */
internal fun NavController.openCalendar() {
    switchTab(Routes.HOME)
    navigate(Routes.NOTES) { launchSingleTop = true }
}

internal fun NavController.switchTab(route: String) {
    // La Home è il fondo di tutto: ci si torna togliendo le pagine sopra.
    if (route == Routes.HOME) {
        popBackStack(graph.findStartDestination().id, inclusive = false)
        return
    }
    // News e Media (1.634): pagine sopra la Home, Indietro torna lì.
    navigate(route) {
        popUpTo(graph.findStartDestination().id)
        launchSingleTop = true
    }
}

@Composable
internal fun AppRoot(openRequest: OpenRequest?, onOpenHandled: () -> Unit) {
    val navController = rememberNavController()
    DisposableEffect(navController) {
        tourNavigate = { navController.navigate(it) }
        // Le pagine aperte nel registro per il debug: quale pagina c'era quando il telefono scaldava.
        val diag = androidx.navigation.NavController.OnDestinationChangedListener { _, destination, _ ->
            com.platinum20.dashboard.diag.DiagLog.event("pagina", destination.route.orEmpty())
        }
        navController.addOnDestinationChangedListener(diag)
        onDispose {
            tourNavigate = null
            navController.removeOnDestinationChangedListener(diag)
        }
    }
    val context = LocalContext.current
    // Link, pagine e calendario si aprono sempre dentro l'app.
    val inApp = remember(navController) {
        InAppNav(
            openWeb = { url, title ->
                when (val target = InAppLinks.target(url)) {
                    is LinkTarget.YouTube -> navController.navigate(Routes.youtubeWatch(target.watchUrl))
                    is LinkTarget.Spotify -> {
                        SpotifyPlayer.playLink(context, target.url)
                        navController.navigate(Routes.PLAYER)
                    }
                    is LinkTarget.Web -> navController.navigate(Routes.webPage(target.url, title))
                    LinkTarget.None -> Unit
                }
            },
            // Il calendario unico (con le note) si apre dalla Home: sopra la Home, "indietro" ci torna.
            openCalendar = { navController.openCalendar() },
            openEvent = { navController.navigate(Routes.calendarEvent(it.eventId, it.begin, it.end)) },
            // Un indirizzo che non c'è più (un link @ vecchio in una nota) non deve chiudere l'app.
            openRoute = { runCatching { navController.navigate(it) } },
            openTab = { navController.switchTab(it) },
        )
    }
    CompositionLocalProvider(
        LocalInAppNav provides inApp,
        com.platinum20.dashboard.ui.screens.LocalNavController provides navController,
    ) {
        AppContent(navController, openRequest, onOpenHandled)
    }
}
