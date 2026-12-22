package app.obsiread.ui

import app.obsi.core.data.HttpWords
import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import android.graphics.Bitmap
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.viewinterop.AndroidView
import app.obsiread.web.Defuddle
import app.obsiread.data.DocStore
import app.obsiread.web.WebReader
import kotlinx.coroutines.launch

/**
 * A plain browser inside the app. It is for pages the app cannot read by itself: a site that wants
 * you to sign in, or shows a check first. You do that here, like in any browser, then tap
 * Read this page. Sign-ins stay, so next time the page reads by itself.
 */
/** The note that opens the browser for a "check you are a person" page: the page then saves by itself once it passes. */
const val CHECK_NOTE = "obsiread:check"

@Composable
fun BrowserScreen(startUrl: String, note: String?, onBack: () -> Unit, onRead: (String) -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var web by remember { mutableStateOf<WebView?>(null) }
    var url by remember { mutableStateOf(startUrl) }
    var title by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var canBack by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }
    // A tapped file link is being added to the library: shown on the Read this page button.
    var adding by remember { mutableStateOf(false) }

    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Each page load, so the check-page watch below runs only for a while after a page opens.
    var loads by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }

    BackHandler(enabled = canBack) { web?.goBack() }
    LaunchedEffect(note) { if (!note.isNullOrBlank() && note != CHECK_NOTE) snackbar.showSnackbar(note) }
    // Sign-ins stay: cookies are written to disk now, not some seconds later.
    DisposableEffect(Unit) { onDispose { android.webkit.CookieManager.getInstance().flush(); web?.destroy() } }

    /** Hands a link this browser cannot open (mail, a phone number, another app) to the phone. */
    fun openOutside(link: String): Boolean {
        val intent: android.content.Intent = runCatching {
            if (link.startsWith("intent:")) android.content.Intent.parseUri(link, android.content.Intent.URI_INTENT_SCHEME).apply {
                // Only what a browser may open: no named component inside this or another app.
                addCategory(android.content.Intent.CATEGORY_BROWSABLE); component = null; selector = null
            }
            else android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))
        }.getOrNull() ?: return false
        val opened = runCatching { ctx.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (!opened) intent.getStringExtra("browser_fallback_url")?.takeIf { it.startsWith("http") }?.let { web?.loadUrl(it); return true }
        if (!opened) scope.launch { snackbar.showSnackbar("No app on this phone opens that link.") }
        return true
    }

    /** A tapped link to a file: a PDF or a book goes into the library; anything else opens outside. */
    fun download(link: String) {
        if (DocStore.looksLikeDoc(link)) {
            if (adding) return
            adding = true
            scope.launch {
                runCatching { app.addFromUrl(link) }
                    .onSuccess { id -> adding = false; onRead(id) }
                    .onFailure { adding = false; snackbar.showSnackbar(HttpWords.error(it, "Could not download that file.")) }
            }
        } else openOutside(link)
    }

    // A "check you are a person" page: a card says what to do, and once the check is passed the page
    // is saved by itself. The app never does the check for you.
    var checking by remember { mutableStateOf(false) }
    var sawCheck by remember { mutableStateOf(note == CHECK_NOTE) }

    fun read() {
        val v = web ?: return
        reading = true
        scope.launch {
            runCatching {
                if (Defuddle.isCheck(v)) throw java.io.IOException("Do the check on the page first.")
                // The page you see is read as it is: no buttons tapped, no scrolling.
                val found = Defuddle.run(v, expand = false)
                app.addFound(found, v.url ?: url)
            }.onSuccess { id -> onRead(id) }
                .onFailure { snackbar.showSnackbar(HttpWords.error(it, "Could not read this page.")) }
            reading = false
        }
    }

    // Watch for a check page only for 20 seconds after each page opens, or while one is showing:
    // the check runs a script in the page, so it does not run all the time.
    LaunchedEffect(web, loads) {
        val v = web ?: return@LaunchedEffect
        val until = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < until || checking || sawCheck) {
            kotlinx.coroutines.delay(1200)
            if (reading) continue
            val now = runCatching { Defuddle.isCheck(v) }.getOrDefault(false)
            checking = now
            if (now) sawCheck = true
            else if (sawCheck && progress !in 1..99) {
                // Passed. Let the real page finish drawing, then save it.
                kotlinx.coroutines.delay(1500)
                if (!Defuddle.isCheck(v)) { sawCheck = false; read() }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding()))
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.Close, "Close the browser") }
                Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(title.ifBlank { "Loading…" }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                    Text(
                        runCatching { java.net.URI(url).host.orEmpty().removePrefix("www.") }.getOrDefault(url),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canBack) IconButton(onClick = { web?.goBack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back a page") }
                // How far the page has loaded: a ring round Load again, not a strip across the screen.
                val loading = progress in 1..99
                StateRing(
                    visible = loading, progress = progress / 100f,
                ) {
                    IconButton(
                        onClick = { web?.reload() },
                        modifier = Modifier.semantics { if (loading) stateDescription = "Loading, $progress%" },
                    ) { Icon(Icons.Rounded.Refresh, "Load again") }
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More") }
                    DrawerMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        val link = web?.url ?: url
                        MenuItem(text = { Text("Open in browser") }, onClick = { menu = false; openOutside(link) })
                        MenuItem(text = { Text("Copy link") }, onClick = {
                            menu = false
                            ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("link", link))
                            scope.launch { snackbar.showSnackbar("Link copied.") }
                        })
                        MenuItem(text = { Text("Share") }, onClick = { menu = false; shareText(ctx, link, title) })
                    }
                }
            }
            if (checking) Surface(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text("Check you are a person", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        "This site asks first. Do the check below. The article saves by itself when it opens.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { c ->
                    WebView(c).also { v ->
                        WebReader.setUp(v)
                        v.webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, u: String?, favicon: Bitmap?) {
                                u?.let { url = it }
                                canBack = view.canGoBack()
                                loads++
                            }
                            override fun onPageFinished(view: WebView, u: String?) {
                                u?.let { url = it }
                                title = view.title.orEmpty()
                                canBack = view.canGoBack()
                                android.webkit.CookieManager.getInstance().flush()
                            }
                            // Mail, phone, app and store links go to the phone; web links stay here.
                            override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                                val link = request.url.toString()
                                val scheme = request.url.scheme?.lowercase().orEmpty()
                                if (scheme == "http" || scheme == "https" || scheme == "about" || scheme == "data" || scheme == "blob" || scheme == "javascript") return false
                                return openOutside(link)
                            }
                        }
                        v.setDownloadListener { link, _, _, _, _ -> download(link) }
                        v.webChromeClient = object : android.webkit.WebChromeClient() {
                            override fun onProgressChanged(view: WebView, p: Int) { progress = p }
                            override fun onReceivedTitle(view: WebView, t: String?) { title = t.orEmpty() }
                        }
                        v.loadUrl(startUrl)
                        web = v
                    }
                },
            )
        }
        Surface(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
            shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 8.dp,
        ) {
            // Busy reading the page, or adding a tapped file: shown here, and a second tap does nothing.
            val busy = reading || adding
            Button(
                onClick = { read() }, enabled = !busy, shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(6.dp).semantics { if (adding) stateDescription = "Adding the file to your library" },
            ) {
                if (busy) LoadingIndicator(Modifier.size(20.dp)) else Icon(Icons.Rounded.AutoStories, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(when { adding -> "Adding…"; reading -> "Reading…"; else -> "Read this page" })
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 84.dp))
    }
}
