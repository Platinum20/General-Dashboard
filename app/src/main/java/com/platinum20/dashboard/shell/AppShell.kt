@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.platinum20.dashboard.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import com.platinum20.dashboard.OpenRequest
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.capture.CaptureComposer
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.ui.screens.Backdrop
import com.platinum20.dashboard.ui.screens.CaptureComposerVeil
import com.platinum20.dashboard.ui.screens.LocalBackdrop
import com.platinum20.dashboard.ui.screens.LocalHazeState
import com.platinum20.dashboard.ui.screens.LocalOpenSearch
import com.platinum20.dashboard.ui.screens.LocalOpenSettings
import com.platinum20.dashboard.ui.screens.Motion
import com.platinum20.dashboard.ui.screens.PullToSearchIndicator
import com.platinum20.dashboard.ui.screens.SearchFilter
import com.platinum20.dashboard.ui.screens.backdropSource
import com.platinum20.dashboard.ui.screens.card
import com.platinum20.dashboard.ui.screens.glassSource
import com.platinum20.dashboard.ui.screens.pageFloor
import com.platinum20.dashboard.ui.screens.rememberComposerSend
import com.platinum20.dashboard.ui.screens.rememberPullToSearch
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

/*
 * Il guscio dell'app: barra del + in basso, pagine al centro (AppGraph.kt), livelli sopra (ScreenLayers.kt).
 * Qui solo come stanno insieme; ogni pezzo ha il suo file.
 */

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppContent(navController: NavHostController, openRequest: OpenRequest?, onOpenHandled: () -> Unit) {
    val context = LocalContext.current
    // Una nota fatta con "Salva nelle note" riapre la sua cosa (ferma, in attesa del play); le altre si scrivono.
    val openNote: (Long?) -> Unit = { id ->
        val saved = id?.let { NotesStore.data.value.notes.firstOrNull { n -> n.id == it } }?.let { SavedLinks.find(it.text) }
        if (saved != null) SavedLinks.open(context, saved) { navController.navigate(it) }
        else navController.navigate(Routes.noteEdit(id))
    }
    // Il + e la voce (PlusVoice.kt): uno solo, anche per il microfono del widget Scrivi.
    val voice = rememberPlusVoice()
    LaunchedEffect(openRequest) {
        val request = openRequest ?: return@LaunchedEffect
        openFrom(request, navController, context, openNote, onVoice = { voice.voiceRequested = true })
        onOpenHandled()
    }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    // Barra e + dove si sfoglia un elenco, non dentro una cosa sola: vedi Routes.hasBar.
    val showBottomBar = Routes.hasBar(currentRoute) && com.platinum20.dashboard.ui.screens.BarHide.count == 0
    val composing = CaptureComposer.isOpen
    val imeOpen = WindowInsets.isImeVisible
    // Uscendo dalle sezioni della barra (es. da una notifica) quello che si scriveva si chiude.
    LaunchedEffect(showBottomBar) { if (!showBottomBar) CaptureComposer.close() }
    // Pallino sulla scheda Note: promemoria scaduti o in scadenza oggi.
    NotesStore.init(context)
    val notes by NotesStore.data.collectAsState()
    val notesProblem by NotesStore.readProblem.collectAsState()
    LaunchedEffect(notesProblem) {
        if (notesProblem != null) {
            CaptureFeedback.tell(context, "Non sono riuscito a leggere le note: ne ho salvato una copia, puoi ripristinare un backup")
            NotesStore.readProblemShown()
        }
    }
    // Il testo nelle foto delle note (2026-11-23, idea 30): letto con calma, qualche secondo dopo l'ultima modifica.
    LaunchedEffect(notes.notes) {
        kotlinx.coroutines.delay(4_000)
        com.platinum20.dashboard.notes.NotePhotoText.scan(context, notes.notes)
    }

    // Il riquadro del + inviato: si salva da solo, la finestra solo se manca qualcosa.
    val sendComposer = rememberComposerSend { voice.openDialog(it) }
    PlusVoiceWindows(voice)

    // Le pagine sono la sorgente del vetro: barra in basso e mini player le sfocano sotto di sé.
    val hazeState = remember { HazeState() }
    val backdrop = remember { Backdrop() }
    // Tutto lo schermo sotto i fumetti (pagine + barra + mini player): i fumetti, la coda e le impostazioni del video
    // sfocano questo, non solo le pagine. Prima sopra il mini player o la barra il vetro non sfocava niente (1.608).
    val screenBackdrop = remember { Backdrop() }
    CompositionLocalProvider(
        LocalHazeState provides hazeState,
        LocalBackdrop provides backdrop,
        LocalOpenSearch provides { navController.navigate(Routes.SEARCH) { launchSingleTop = true } },
        LocalOpenSettings provides { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
    ) {
    // La conferma dei salvataggi vive sopra tutto, barra compresa: il pallino vola fino alle schede.
    LifecycleResumeEffect(Unit) {
        CaptureFeedback.active = true
        onPauseOrDispose { CaptureFeedback.active = false }
    }
    // Dove finisce la pagina (sopra la barra): lo legge il mini player, disegnato sopra lo Scaffold.
    var scaffoldPadding by remember { mutableStateOf(androidx.compose.foundation.layout.PaddingValues()) }
    Box(Modifier.fillMaxSize()) {
    // Solo pagine, barra e mini player: i livelli col vetro stanno fuori, se no il vetro disegnerebbe sé stesso (1.609 si chiudeva).
    Box(Modifier.fillMaxSize().then(if (android.os.Build.VERSION.SDK_INT >= 33) Modifier.backdropSource(screenBackdrop) else Modifier)) {
    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                // La tastiera aperta per altro (cerca, modifica) nasconde la barra; se si scrive nella barra sale con lei.
                visible = showBottomBar && (composing || !imeOpen),
                enter = slideInVertically(pageSpring) { it } + fadeIn(),
                exit = slideOutVertically(tween(Motion.EXIT_MS, easing = Motion.Accelerate)) { it } + fadeOut(tween(Motion.EXIT_MS)),
            ) {
                PlusBar(voice, composing, onSend = sendComposer)
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        // Nelle sezioni della barra, trascinare giù dalla cima apre Cerca ovunque; dentro Musica,
        // Video e Radio e podcast parte già ristretta a quella fonte (al posto delle loro ricerche).
        val pageFilter = SearchFilter.forRoute(currentRoute)
        // Tirare giù apre Cerca da ogni pagina che è un elenco (2026-11-26, punto 14), non solo dalla Home.
        val pullSearch = rememberPullToSearch(enabled = Routes.hasBar(currentRoute) || pageFilter != null) {
            navController.navigate(Routes.search(pageFilter)) { launchSingleTop = true }
        }
        // Trascinare qualunque pagina chiude la tastiera (KeyboardDismiss.kt): sta fuori, vede ogni scorrimento.
        val hideKeyboard = com.platinum20.dashboard.ui.screens.rememberHideKeyboardOnDrag()
        Box(Modifier.fillMaxSize().then(hideKeyboard.modifier()).nestedScroll(pullSearch.connection)) {
        // Gli elementi condivisi fra le pagine (riga → scheda, card Calendario → pagina): vedi SharedItems.kt.
        androidx.compose.animation.SharedTransitionLayout(Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            com.platinum20.dashboard.ui.screens.LocalSharedScope provides this,
            com.platinum20.dashboard.ui.screens.LocalBarSpace provides if (showBottomBar) padding.calculateBottomPadding() else 0.dp,
        ) {
        NavHost(
            // Sotto le pagine senza fondo loro (playlist, mix) c'è lo stesso alone delle altre (PageFloor.kt).
            modifier = Modifier.glassSource(hazeState, backdrop).pageFloor(),
            navController = navController,
            startDestination = Routes.HOME,
            // Ogni pagina entra da destra e torna indietro con lo stesso movimento al contrario (anche col gesto Indietro).
            enterTransition = { Motion.pushEnter },
            exitTransition = { Motion.pushExit },
            popEnterTransition = { Motion.popEnter },
            popExitTransition = { Motion.popExit },
        ) {
            canvasPages(navController, padding, openNote)
        }
        }
        }
        // Il mini player si disegna fuori dalla pagina (sotto): qui serve solo sapere dove sta la barra.
        androidx.compose.runtime.SideEffect { scaffoldPadding = padding }
        PullToSearchIndicator(pullSearch)
        // Sotto la barra, che intanto è diventata il campo per scrivere.
        CaptureComposerVeil()
        }
    }
    MiniPlayerLayer(currentRoute, scaffoldPadding, navController)
    }
    GlassLayers(currentRoute, screenBackdrop)
    }
    }
}
