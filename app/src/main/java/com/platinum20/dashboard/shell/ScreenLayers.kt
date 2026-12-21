package com.platinum20.dashboard.shell

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.NavHostController
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.ui.screens.ActionBubbleLayer
import com.platinum20.dashboard.ui.screens.Backdrop
import com.platinum20.dashboard.ui.screens.CaptureFeedbackLayer
import com.platinum20.dashboard.ui.screens.DialogHostLayer
import com.platinum20.dashboard.ui.screens.LocalBackdrop
import com.platinum20.dashboard.ui.screens.Motion
import com.platinum20.dashboard.ui.screens.SaveToNotesLayer
import com.platinum20.dashboard.ui.screens.WhatsNewLayer

/*
 * Quello che sta sopra le pagine. Il mini player è dentro lo schermo che fa da fondo al vetro (screenBackdrop), i
 * livelli col vetro (coda, fumetti, finestre, Novità, conferme) stanno FUORI: dentro, il vetro disegnerebbe sé stesso
 * e il RenderNode girerebbe all'infinito (1.609 si chiudeva).
 */

/** Lo schermo unico del video e il mini player sopra tutte le pagine; [scaffoldPadding] = dove finisce la pagina (sopra la barra). */
@Composable
internal fun BoxScope.MiniPlayerLayer(currentRoute: String?, scaffoldPadding: PaddingValues, navController: NavHostController) {
    // Mini player sopra tutte le schermate e sopra la barra: portato giù per chiuderlo le passa davanti (1.517: fuori dallo Scaffold, che disegna la barra sopra il suo contenuto).
    // Fuori dallo Scaffold manca il suo colore del testo: senza, il titolo veniva scuro su scuro (1.521).
    CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
    // Sulle pagine con i tasti in fondo (note, dettagli) il mini player si aggancia sopra di loro: i tasti restano fermi (1.549).
    val miniDensity = androidx.compose.ui.platform.LocalDensity.current
    val miniLift by androidx.compose.animation.core.animateDpAsState(
        with(miniDensity) {
            com.platinum20.dashboard.ui.screens.MiniDock.lift(
                com.platinum20.dashboard.ui.screens.MiniDock.floor(com.platinum20.dashboard.ui.screens.MiniDock.floors.values),
                scaffoldPadding.calculateBottomPadding().toPx(),
            ).toDp()
        },
        com.platinum20.dashboard.ui.screens.Motion.settle(),
        label = "miniLift",
    )
    com.platinum20.dashboard.ui.screens.PlayerLayers(
        currentRoute = currentRoute,
        onExpand = { playing ->
            // Quello che suona al momento del tocco, non quello di quando la barra è comparsa.
            val current = com.platinum20.dashboard.media.Playback.now.value ?: playing
            navController.navigate(if (current.isVideo) Routes.youtubeWatch() else Routes.PLAYER) { launchSingleTop = true }
        },
        modifier = Modifier.padding(scaffoldPadding).padding(bottom = miniLift),
    )
    }
}

/** I livelli col vetro, che sfocano tutto lo schermo ([screenBackdrop]): pagine, barra e mini player. */
@Composable
internal fun BoxScope.GlassLayers(currentRoute: String?, screenBackdrop: Backdrop) {
    CompositionLocalProvider(LocalBackdrop provides screenBackdrop) {
    // La coda per prima: sul player della musica spunta sempre dal bordo, e i fumetti devono starle sopra.
    com.platinum20.dashboard.ui.screens.QueueLayer(
        // Anche la pagina dei video (prima solo la musica: lì in verticale la coda non spuntava, Antonio 16 dic).
        drawer = (currentRoute == Routes.PLAYER || currentRoute == Routes.YOUTUBE_WATCH) && com.platinum20.dashboard.ui.screens.QueueOpen.peek,
    )
    SaveToNotesLayer()
    com.platinum20.dashboard.ui.screens.VideoSettingsLayer()
    ActionBubbleLayer()
    // Le finestre (password, nomi, giorno e ora…): lo stesso fumetto in basso, sopra la barra dei gesti.
    DialogHostLayer()
    com.platinum20.dashboard.ui.screens.PlaylistNameLayer()
    WhatsNewLayer()
    CaptureFeedbackLayer(onNotes = currentRoute == Routes.NOTES)
    }
}
