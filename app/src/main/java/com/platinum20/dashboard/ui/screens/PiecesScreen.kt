package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.item
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp

/**
 * Il manuale vivo dei pezzi (revisione congrua 68): ogni pezzo dell'app in una pagina sola, così si vede subito se
 * qualcosa esce dalla regola. Si apre da Impostazioni › Informazioni quando il registro per il debug è acceso;
 * PiecesTest la disegna in ogni tema, chiaro e scuro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PiecesScreen(onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var on by remember { mutableStateOf(true) }
    var done by remember { mutableStateOf(false) }
    var chip by remember { mutableStateOf(0) }
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).pageFloor(),
        topBar = { TopLevelBar(title = "Pezzi", scrollBehavior = scrollBehavior, onBack = onBack) },
    ) { inner ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = inner.calculateTopPadding(), bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader("Riga di stato") }
            item {
                CanvasCard {
                    StatusRow("Aggiornato 3 h fa", warn = false, action = "Aggiorna", onAction = {})
                    RowDivider()
                    StatusRow("WindTre è uscito", warn = true, action = "Rientra", onAction = {})
                }
            }
            item { SectionHeader("Righe: compatta, normale, grande") }
            item {
                CanvasCard {
                    CanvasRow("Riga compatta", subtitle = "brani, coda", size = RowSize.COMPACT, lead = { Text("9:30", style = MaterialTheme.typography.labelLarge) })
                    RowDivider()
                    CanvasRow("Riga normale", subtitle = "quasi tutto", lead = { IconTile(Icons.Outlined.Event, TileAccent.BLUE, size = 36.dp) }, trailing = { Text("3", style = MaterialTheme.typography.labelLarge) })
                    RowDivider()
                    CanvasRow("Riga grande", subtitle = "copertina o due righe", size = RowSize.LARGE, lead = { IconTile(Icons.Outlined.Settings, TileAccent.NEUTRAL, size = 44.dp) })
                }
            }
            item { SectionHeader("Impostazioni: quattro regole") }
            item {
                SettingsGroup {
                    SettingsItem(Icons.Outlined.Settings, "Interruttore", "accendi e spegni", trailing = { CanvasSwitch(on, { on = it }) })
                    RowDivider()
                    SettingsItem(Icons.Outlined.Settings, "Valore", "scegli fra poche cose", value = "Vivo", onClick = {})
                    RowDivider()
                    SettingsItem(Icons.Outlined.Settings, "Pagina", "apre un'altra pagina", showChevron = true, onClick = {})
                    RowDivider()
                    SettingsItem(Icons.Outlined.Settings, "Azione", "fa una cosa", verb = "Esporta", onClick = {})
                }
            }
            item { SectionHeader("Card della Home") }
            item {
                CardSection("Appunti", onClick = {}, trailing = { CardCount(7) }) {
                    CanvasRow("Una cosa da fare", lead = { CanvasCheck(done, onToggle = { done = !done }) })
                    CanvasRow("Un'altra", lead = { CanvasCheck(false) })
                    CardMore(5, {}, start = RowSpec.TEXT_START)
                    Spacer(Modifier.height(8.dp))
                }
            }
            item { SectionHeader("Tasti e chip") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CanvasButton("Pieno", {}, primary = true)
                        CanvasButton("Tenue", {})
                        CanvasButton("Elimina", {}, level = ButtonLevel.DANGER)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Oggi", "Domani", "Sabato").forEachIndexed { i, l -> CanvasChip(chip == i, { chip = i }, l) }
                    }
                }
            }
            item { SectionHeader("Copertine: quadrata e 16:9") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    MediaTile(120.dp, wide = false, image = "", title = "Una playlist", author = "Spotify", date = null, mark = null, click = Modifier)
                    MediaTile(120.dp, wide = true, image = "", title = "Un video", author = "Un canale", date = "ieri", mark = null, click = Modifier)
                }
            }
        }
    }
}
