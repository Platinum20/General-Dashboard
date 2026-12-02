package com.platinum20.dashboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.media.Loadable
import com.platinum20.dashboard.media.spotify.SpItem
import com.platinum20.dashboard.media.spotify.SpKind
import com.platinum20.dashboard.media.spotify.SpLibrary
import com.platinum20.dashboard.media.spotify.SpotifyStore
import com.platinum20.dashboard.media.youtube.YouTubeStore
import com.platinum20.dashboard.media.youtube.YtVideo
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.ui.screens.HomeBanners
import com.platinum20.dashboard.ui.screens.MediaLikedScreen
import com.platinum20.dashboard.ui.screens.SavedMediaScreen
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * I tre banner in cima alle Home di Spotify e YouTube e le pagine Mi piace e Salvati, con dati finti, in scuro e
 * Material You come li usa Antonio. Solo con `-Ptour=true`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-night-xxhdpi")
class BannersTour {
    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val outDir = File(System.getProperty("tour.dir") ?: "build/tour", "banner").apply { mkdirs() }

    private val tracks = listOf(
        "Blinding Lights" to "The Weeknd", "Un'emozione da poco" to "Anna Oxa", "Levitating" to "Dua Lipa",
        "La canzone del sole" to "Lucio Battisti", "Get Lucky" to "Daft Punk", "Bohemian Rhapsody" to "Queen",
        "Volare" to "Domenico Modugno", "Shape of You" to "Ed Sheeran",
    ).mapIndexed { i, (t, a) -> SpItem("t$i", "spotify:track:t$i", SpKind.TRACK, t, a, "", durationMs = 180_000L + i * 17_000L) }

    private val videos = listOf(
        "Come funziona un motore a reazione" to "Scienza Brutta", "Ricetta della carbonara vera" to "Cucina Italiana",
        "Recensione del nuovo telefono" to "Tech Daily", "Viaggio in Islanda in 4K" to "Wanderlust",
        "Lezione di chitarra per principianti" to "Chitarra Facile",
    ).mapIndexed { i, (t, c) -> YtVideo("v$i", t, c, "c$i", null, durationSec = 300 + i * 211) }

    @Suppress("UNCHECKED_CAST")
    private fun <T> setFlow(owner: Any, name: String, value: T) {
        val f = owner::class.java.getDeclaredField(name).apply { isAccessible = true }
        (f.get(owner) as MutableStateFlow<T>).value = value
    }

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("tour") == "true")
        NotesStore.init(context)
        val now = System.currentTimeMillis()
        setFlow(SpotifyStore, "_library", Loadable(data = SpLibrary(tracks, emptyList(), emptyList()), loadedAt = now))
        setFlow(YouTubeStore, "_liked", Loadable(data = videos, loadedAt = now))
        if (NotesStore.data.value.notes.none { SavedLinks.find(it.text) != null }) {
            tracks.take(3).forEach { t -> SavedLinks.spotify(t)?.let { NotesStore.saveNote(null, SavedLinks.noteText(it)) } }
            videos.take(4).forEach { v -> NotesStore.saveNote(null, SavedLinks.noteText(SavedLinks.youtube(v))) }
        }
    }

    private fun save(name: String) {
        repeat(10) { compose.mainClock.advanceTimeBy(200) }
        Thread.sleep(500)
        compose.mainClock.advanceTimeBy(1_000)
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            GeneralDashboardTheme(AppTheme.DYNAMIC) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        save(name)
    }

    @Test
    fun banner() = show("01_banner") {
        Column(Modifier.statusBarsPadding().padding(vertical = 24.dp)) {
            Text("Spotify", Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            HomeBanners(video = false, Modifier.padding(horizontal = 16.dp))
            Text("YouTube", Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            HomeBanners(video = true, Modifier.padding(horizontal = 16.dp))
        }
    }

    @Test
    fun miPiaceBrani() = show("02_mi_piace_brani") { MediaLikedScreen(videosOnly = false, onBack = {}, onPlayVideo = {}) }

    @Test
    fun miPiaceVideo() = show("03_mi_piace_video") { MediaLikedScreen(videosOnly = true, onBack = {}, onPlayVideo = {}) }

    @Test
    fun salvatiMusica() = show("04_salvati_musica") { SavedMediaScreen(video = false, onBack = {}, onOpenRoute = {}) }

    @Test
    fun salvatiVideo() = show("05_salvati_video") { SavedMediaScreen(video = true, onBack = {}, onOpenRoute = {}) }
}
