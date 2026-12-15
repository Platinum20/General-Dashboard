package com.platinum20.dashboard.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.CaptureMode
import com.platinum20.dashboard.capture.CaptureNotice
import com.platinum20.dashboard.capture.PhotoAttach
import com.platinum20.dashboard.docs.DocKind
import com.platinum20.dashboard.docs.DocReader
import com.platinum20.dashboard.docs.DocScan
import com.platinum20.dashboard.docs.DocSide
import com.platinum20.dashboard.docs.DocWallet
import com.platinum20.dashboard.docs.Document
import com.platinum20.dashboard.docs.DocumentsStore
import com.platinum20.dashboard.notes.ReceiptReader
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

/** Quanto spunta di ogni tessera sotto quella dopo: il nome e la scadenza. */
private val WALLET_PEEK = 64.dp

/**
 * La pagina Documenti (Antonio, 2026-12-07, mockup B "portafoglio"): le tessere impilate, prima quella che scade
 * prima, gli scaduti in fondo. Tocca = il documento, tieni premuto = le sue azioni (con "Avvisami prima"),
 * il + = fotografa un documento nuovo.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun DocumentsPage(onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    DocumentsStore.init(context)
    val docs by DocumentsStore.docs.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val wallet = remember(docs, today) { DocWallet.order(docs, today) }
    var zoom by remember { mutableStateOf<Pair<Document, String>?>(null) }
    var reading by remember { mutableStateOf(false) }

    // Il + della pagina: fotocamera o galleria, e la foto diventa un documento (o il retro di quello appena fatto).
    fun addPhoto(uri: Uri?, cameraFile: Boolean) {
        if (uri == null) return
        reading = true
        scope.launch {
            val rows = PhotoAttach.rows(context, uri)
            val scan = DocReader.read(rows)
            val waiting = DocumentsStore.waitingBack()
            val isBack = waiting != null && scan?.side != DocSide.FRONT
            val kind = if (isBack) waiting!!.kind else scan?.kind ?: DocKind.OTHER
            val kept = DocumentsStore.keep(context, uri, kind)
            if (cameraFile) runCatching { File(context.cacheDir, "receipts/scontrino.jpg").delete() }
            reading = false
            if (kept == null) {
                CaptureFeedback.tell(context, "Non riesco a leggere la foto", Icons.Outlined.Badge)
                return@launch
            }
            val notice = if (isBack) {
                DocumentsStore.addBack(waiting!!.id, kept, scan)
                CaptureNotice(CaptureMode.NOTE, "Retro aggiunto a ${waiting.title}", undo = { DocumentsStore.removeBack(waiting.id) }, icon = Icons.Outlined.Badge)
            } else {
                // Qui è un documento per forza: se la foto non si capisce resta "Documento", da rinominare.
                val doc = DocumentsStore.addFront(kept, scan ?: DocScan(DocKind.OTHER, DocSide.FRONT))
                CaptureNotice(CaptureMode.NOTE, "${doc.title} in Documenti · ora il retro", undo = { DocumentsStore.delete(doc.id) }, icon = Icons.Outlined.Badge)
            }
            CaptureFeedback.show(notice)
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        addPhoto(if (ok) ReceiptReader.photoUri(context) else null, cameraFile = true)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { addPhoto(it, cameraFile = false) }
    ProvidePlusAction {
        haptic(Haptic.TICK)
        val waiting = DocumentsStore.waitingBack()
        ActionBubble.show(
            BubbleHead("Nuovo documento", waiting?.let { "o il retro di ${it.title}" }.orEmpty()),
            BubbleAction(Icons.Outlined.PhotoCamera, "Scatta", slot = BubbleSlot.MAIN) { camera.launch(ReceiptReader.photoUri(context)) },
            BubbleAction(Icons.Outlined.PhotoLibrary, "Galleria", slot = BubbleSlot.SEND) {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }

    fun longPress(doc: Document) {
        haptic(Haptic.LONG_PRESS)
        val remind = doc.expiry?.let {
            if (doc.reminds) act(BubbleGroup.SEGNA, Icons.Outlined.NotificationsOff, "Non avvisarmi prima", "toglie «Rinnovare» dall'Agenda") { DocumentsStore.setRemind(doc.id, false) }
            else act(BubbleGroup.SEGNA, Icons.Outlined.NotificationsActive, "Avvisami prima", "in Agenda un mese prima della scadenza") { DocumentsStore.setRemind(doc.id, true) }
        }
        val show = act(BubbleGroup.VAI, Icons.Outlined.Fullscreen, "Mostra", "a tutto schermo, luminosità al massimo") { zoom = doc to doc.front }
        ActionBubble.show(docHead(doc), *docActions(context, scope, doc, open = { onOpen(doc.id) }, extra = listOfNotNull(show, remind)))
    }

    val bar = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.nestedScroll(bar.nestedScrollConnection).pageFloor(),
        topBar = {
            TopLevelBar(
                title = "Documenti",
                scrollBehavior = bar,
                onBack = onBack,
            )
        },
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottom(120.dp)),
        ) {
            // Mentre legge la foto di un documento: il segno di caricamento (era la riga info in alto, tolta 2026-12-15).
            if (reading) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                LoadingPulse()
                Text("Leggo la foto…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
            }
            if (wallet.isEmpty()) {
                DetailMissing(Icons.Outlined.Badge, "Fotografa un documento col +")
                return@Column
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Le proporzioni di una tessera vera (85,6 × 54 mm).
                val cardH = maxWidth / 1.586f
                Box(Modifier.fillMaxWidth().height(WALLET_PEEK * (wallet.size - 1) + cardH)) {
                    wallet.forEachIndexed { i, doc ->
                        WalletCard(
                            doc, DocWallet.badge(doc, today),
                            Modifier
                                .offset(y = WALLET_PEEK * i)
                                .fillMaxWidth()
                                .height(cardH),
                            onClick = { haptic(Haptic.TICK); onOpen(doc.id) },
                            onLongClick = { longPress(doc) },
                        )
                    }
                }
            }
        }
    }
    zoom?.let { (doc, path) -> DocZoom(doc, path, onChange = { next -> zoom = next?.let { doc to it } }) }
}

/** Una tessera del portafoglio: la foto del fronte, sopra il nome e quanto manca alla scadenza. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WalletCard(doc: Document, badge: DocWallet.Badge?, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .shadow(10.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .bouncyPress(0.98f)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        coil3.compose.AsyncImage(
            model = File(doc.front),
            contentDescription = doc.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Il velo scuro in alto: nome e scadenza si leggono su qualsiasi foto.
        Box(
            Modifier
                .fillMaxWidth()
                .height(WALLET_PEEK)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.35f), Color.Transparent))),
        )
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                doc.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (badge != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    badge.text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (badge.urgent) Color.Black else Color.White,
                    maxLines = 1,
                    modifier = if (badge.urgent) Modifier.clip(RoundedCornerShape(10.dp)).background(Urgent.current).padding(horizontal = 8.dp, vertical = 2.dp)
                    else Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
