package com.platinum20.dashboard.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.platinum20.dashboard.adblock.AdBlocker

/** Pagina originale del giornale dentro l'app, per quando il lettore non riesce a ricavare il testo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleScreen(
    url: String,
    sourceName: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val inAppNav = LocalInAppNav.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var pageTitle by remember { mutableStateOf<String?>(null) }
    var currentUrl by remember { mutableStateOf(url) }
    var progress by remember { mutableFloatStateOf(0f) }
    var loading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val webView = remember {
        createWebView(
            context = context,
            onTitle = { pageTitle = it },
            onProgress = { progress = it / 100f },
            onStarted = { loading = true; failed = false; currentUrl = it },
            onFinished = { loading = false },
            onHistoryChanged = { canGoBack = it },
            onMainFrameError = { failed = true; loading = false },
            onPlayerLink = { link -> inAppNav?.openWeb?.invoke(link, sourceName) },
        ).also { it.loadUrl(url) }
    }

    // Tema scuro anche per le pagine: i siti con una loro versione scura la usano, gli altri vengono scuriti.
    DisposableEffect(dark) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, dark)
        }
        onDispose {}
    }

    DisposableEffect(Unit) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    // Il tasto indietro torna prima alle pagine precedenti dell'articolo, poi alle notizie.
    BackHandler(enabled = canGoBack) { webView.goBack() }

    Scaffold(
        modifier = Modifier.pageFloor(), containerColor = androidx.compose.ui.graphics.Color.Transparent,
        // Come ogni scheda (revisione congrua 51): ← e la fonte a destra in alto, Condividi e Altro in basso.
        topBar = {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 24.dp, top = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    BackArrow(onBack)
                    Text(
                        sourceName.ifBlank { pageTitle?.takeIf { it.isNotBlank() } ?: Uri.parse(currentUrl).host.orEmpty() }.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                }
                if (loading) ProgressLine(progress = { progress })
            }
        },
        bottomBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().miniPlayerFloor().padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                RoundIconButton(Icons.Outlined.Share, Says.SHARE) { shareLink(context, currentUrl, pageTitle) }
                Text(
                    Says.SHARE,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                RoundIconButton(Icons.Outlined.MoreHoriz, Says.MORE) {
                    ActionBubble.show(
                        BubbleHead("Articolo", pageTitle ?: sourceName),
                        act(BubbleGroup.CAMBIA, Icons.Outlined.Refresh, "Ricarica", "la pagina da capo") { webView.reload() },
                        act(BubbleGroup.CAMBIA, Icons.Outlined.ContentCopy, "Copia il link", Uri.parse(currentUrl).host.orEmpty()) { Clip.copy(context, "Link", currentUrl, "Link copiato") },
                    )
                }
            }
        },
    ) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner)
        ) {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
            if (failed) {
                ArticleError(onRetry = { failed = false; webView.reload() })
            }
        }
    }
}

@Composable
private fun ArticleError(onRetry: () -> Unit) {
    // La riga di stato di tutta l'app, in cima (revisione congrua 19).
    Column(Modifier.fillMaxSize().padding(top = 8.dp)) { StatusRow("L'articolo non si è caricato", warn = true, action = "Riprova", onAction = onRetry) }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createWebView(
    context: Context,
    onTitle: (String?) -> Unit,
    onProgress: (Int) -> Unit,
    onStarted: (String) -> Unit,
    onFinished: () -> Unit,
    onHistoryChanged: (canGoBack: Boolean) -> Unit,
    onMainFrameError: () -> Unit,
    onPlayerLink: (String) -> Unit,
): WebView = WebView(context).apply {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        loadWithOverviewMode = true
        useWideViewPort = true
        mediaPlaybackRequiresUserGesture = true
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
    }
    // Le pagine dei giornali sono piene di pubblicità: stesse liste di uBlock Origin dei player.
    val adBlock = AdBlocker.attach(this)
    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) = onProgress(newProgress)
        override fun onReceivedTitle(view: WebView, title: String?) = onTitle(title)
    }
    webViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
            adBlock.intercept(request)

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val target = request.url
            // Tutto resta nell'app: le pagine web qui, gli inviti ad aprire un'altra app (intent://)
            // con il loro indirizzo web di riserva; mail e telefono vanno al compositore e al tastierino.
            if (target.scheme == "http" || target.scheme == "https") {
                // YouTube e Spotify nei player dell'app invece che nel loro sito dentro la pagina.
                if (!request.isForMainFrame || InAppLinks.staysInPage(target.toString())) return false
                onPlayerLink(target.toString())
                return true
            }
            InAppLinks.intentFallback(target.toString())?.let { view.loadUrl(it) }
            if (target.scheme == "mailto" || target.scheme == "tel") openSystemAction(view.context, target)
            return true
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            adBlock.onPage(view, url)
            onStarted(url)
        }

        override fun onPageFinished(view: WebView, url: String) = onFinished()

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            adBlock.onPage(view, url)
            onHistoryChanged(view.canGoBack())
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) onMainFrameError()
        }
    }
}

/** Scrivere una mail o chiamare un numero: le uniche cose che passano al telefono. */
private fun openSystemAction(context: Context, uri: Uri) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun shareLink(context: Context, url: String, title: String?) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
        title?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
    }
    context.startActivity(Intent.createChooser(send, "Condividi articolo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
