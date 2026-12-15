package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.weather.GeoPlace
import com.platinum20.dashboard.weather.WeatherStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Scelta della località del meteo: posizione del telefono o una città cercata a mano. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacePickerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manual = remember { WeatherStore.manualPlace(context) }
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<GeoPlace>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        error = null
        searching = false
        if (query.trim().length < 2) {
            results = emptyList()
            return@LaunchedEffect
        }
        delay(400)
        searching = true
        runCatching { WeatherStore.search(query) }
            .onSuccess { results = it }
            .onFailure { if (it !is CancellationException) error = "Ricerca non riuscita · controlla la connessione" }
        searching = false
    }

    // Righe sul fondo della pagina, senza il riquadro nero di ListItem (Antonio 2026-12-15: "visivamente buggato").
    val clear = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent)

    fun choose(place: GeoPlace?) {
        WeatherStore.setManualPlace(context, place)
        onBack()
    }

    Scaffold(
        modifier = Modifier.pageFloor(), containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopLevelBar(
                title = "Località del meteo",
                onBack = onBack,
            )
        },
    ) { inner ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = inner.calculateTopPadding(),
                bottom = inner.calculateBottomPadding() + 16.dp + miniPlayerRoom(),
            ),
        ) {
            item {
                CanvasSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Cerca una città",
                    // La X per svuotare è già nel campo; qui solo il pallino mentre cerca.
                    trailing = searchingPulse(searching),
                    // Cerca sulla tastiera sceglie il primo risultato, come toccarlo.
                    onSearch = { results.firstOrNull()?.let(::choose) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            item {
                ListItem(
                    colors = clear,
                    modifier = Modifier.bouncyPress(0.98f).clickable { choose(null) },
                    leadingContent = { Icon(Icons.Outlined.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    headlineContent = { Text("La mia posizione") },
                    supportingContent = { Text("Segue il telefono ovunque tu sia") },
                    trailingContent = { if (manual == null) Icon(Icons.Outlined.Check, contentDescription = "Attiva") },
                )
            }
            if (manual != null) {
                item {
                    ListItem(
                    colors = clear,
                        leadingContent = { Icon(Icons.Outlined.LocationCity, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        headlineContent = { Text(manual.name) },
                        supportingContent = { Text("Località scelta") },
                        trailingContent = { Icon(Icons.Outlined.Check, contentDescription = "Attiva") },
                    )
                }
            }
            error?.let { message ->
                item {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
            items(results) { place ->
                ListItem(
                    colors = clear,
                    modifier = Modifier.bouncyPress(0.98f).clickable { choose(place) },
                    leadingContent = { Icon(Icons.Outlined.LocationCity, contentDescription = null) },
                    headlineContent = { Text(place.name) },
                    supportingContent = { if (place.detail.isNotBlank()) Text(place.detail) },
                )
            }
            if (query.trim().length >= 2 && !searching && results.isEmpty() && error == null) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("Niente città con questo nome", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Il pallino "sto cercando" a destra nel campo, solo mentre cerca. */
private fun searchingPulse(searching: Boolean): (@Composable () -> Unit)? =
    if (searching) { { LoadingPulse(Modifier.padding(horizontal = 8.dp)) } } else null
