package app.obsiread.ui

import app.obsiread.web.WebReader
import app.obsi.core.data.HttpWords
import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.obsiread.data.Clipper
import app.obsiread.data.SavedImport
import app.obsi.core.data.Playlist
import app.obsiread.data.Article
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Add a page by its link. It is read at once, and opens in the reader when it is ready.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(initial: String?, prefill: String? = null, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // [initial] is added at once (a shared link); [prefill] is only filled in (a link you copied), for you to add.
    var input by remember { mutableStateOf(initial ?: prefill.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var busyText by remember { mutableStateOf("Reading the page…") }
    var error by remember { mutableStateOf<String?>(null) }
    var failedLink by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // The add goes on when the sheet is swiped away. Then it says how it went in a short message.
    val open = remember { java.util.concurrent.atomic.AtomicBoolean(true) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { open.set(false) } }
    fun toast(text: String) = android.widget.Toast.makeText(ctx.applicationContext, text, android.widget.Toast.LENGTH_LONG).show()

    fun go(raw: String) {
        // The keyboard's Go key can come while an add is running: one add at a time.
        if (busy) return
        val link = Clipper.findUrl(raw.trim()) ?: raw.trim().takeIf { it.contains('.') && !it.contains(' ') }?.let { "https://$it" }
        if (link == null) { error = "That is not a web address."; return }
        // A YouTube video, a podcast or a video file: the Obsi app that plays it opens it, when it is on the phone.
        if (Links.passOn(ctx, link)) { onDismiss(); return }
        error = null
        busy = true
        app.appScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            runCatching { app.addFromUrl(link) }
                .onSuccess { id ->
                    if (open.get()) { onDismiss(); nav.openVideo(id) }
                    else toast("Added: " + (app.library.get(id)?.meta?.title ?: "the page"))
                }
                .onFailure {
                    // A "check you are a person" page: open the page so you can do the check. It saves by itself after.
                    if (it is WebReader.Check) {
                        if (open.get()) { onDismiss(); nav.openBrowser(link, CHECK_NOTE) }
                        else toast("Could not add it. The site wants to check that you are a person.")
                    }
                    else if (open.get()) { error = HttpWords.error(it, "Could not read that page."); failedLink = link }
                    else toast(HttpWords.error(it, "Could not read that page."))
                }
            busy = false
        }
    }

    // Follow: new posts from this site show on Home.
    fun follow(raw: String) {
        if (busy) return
        val link = Clipper.findUrl(raw.trim()) ?: raw.trim().takeIf { it.contains('.') && !it.contains(' ') }?.let { "https://$it" }
        if (link == null) { error = "That is not a web address."; return }
        error = null
        busy = true
        scope.launch {
            runCatching { app.feeds.follow(link) }
                .onSuccess { f ->
                    android.widget.Toast.makeText(ctx, "Following ${f.title}", android.widget.Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
                .onFailure { error = HttpWords.error(it, "That page has no feed.") }
            busy = false
        }
    }

    // A PDF on the phone: picked from Files, or wherever it is kept.
    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        busy = true
        val name = fileName(ctx, uri)
        app.appScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            runCatching { app.addDocFromUri(uri, name) }
                .onSuccess { id ->
                    if (open.get()) { onDismiss(); nav.openVideo(id) }
                    else toast("Added: " + (app.library.get(id)?.meta?.title ?: "the file"))
                }
                .onFailure { if (open.get()) error = HttpWords.error(it, "Could not read that file.") else toast(HttpWords.error(it, "Could not read that file.")) }
            busy = false
        }
    }

    // A note from your Obsidian vault: one search over every note, newest first, then one tap.
    val settingsNow by app.settings.state.collectAsState()
    val vault = settingsNow.linkedVault(settingsNow.vault)
    var vaultPick by remember { mutableStateOf(false) }
    fun addVault(path: String) {
        val v = vault ?: return
        error = null
        busyText = "Reading the note…"
        busy = true
        app.appScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            runCatching { app.addVaultNote(v, path) }
                .onSuccess { id -> if (open.get()) { onDismiss(); nav.openVideo(id) } else toast("Added: " + (app.library.get(id)?.meta?.title ?: "the note")) }
                .onFailure { if (open.get()) error = HttpWords.error(it, "Could not read that note.") else toast(HttpWords.error(it, "Could not read that note.")) }
            busy = false
            busyText = "Reading the page…"
        }
    }
    if (vaultPick && vault != null) {
        val indexes by app.vaults.indexes.collectAsState()
        val scanning by app.vaults.busy.collectAsState()
        // Read the vault again when the list is old, so a note made a minute ago is there.
        LaunchedEffect(vault) { app.vaults.refresh(vault) }
        val added = remember(indexes) {
            app.library.articles.value.filter { it.meta.vaultName == vault }.map { it.meta.vaultPath.lowercase() }.toHashSet()
        }
        val items = remember(indexes, added) {
            indexes[vault]?.notes.orEmpty().sortedByDescending { it.mtime }.map { n ->
                PickItem(n.path, n.name, n.folder, if (n.path.lowercase() in added) "Added" else "")
            }
        }
        QuickPick(
            "From your vault", items, null,
            onPick = { vaultPick = false; addVault(it.id) },
            onDismiss = { vaultPick = false },
            placeholder = "Find a note",
            empty = if (scanning.containsKey(vault)) "Reading your vault…" else "No notes in $vault.",
        )
    }

    // A saved list from Pocket, Instapaper, Omnivore, Readwise, Raindrop or a browser's bookmarks.
    val pickList = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        busyText = "Reading the list…"
        busy = true
        val name = fileName(ctx, uri)
        app.appScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            runCatching { SavedImport.bringIn(app, uri, name) }
                .onSuccess { r -> r?.let { toast(SavedImport.said(it)) }; if (open.get()) onDismiss() }
                .onFailure { if (open.get()) error = HttpWords.error(it, "Could not read that list.") else toast(HttpWords.error(it, "Could not read that list.")) }
            busy = false
            busyText = "Reading the page…"
        }
    }

    LaunchedEffect(Unit) {
        if (!initial.isNullOrBlank()) go(initial)
        else { sheet.awaitOpen(); runCatching { focus.requestFocus() } }
    }

    SmoothSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader("Add a page")
            LinkField(input, { input = it; error = null }, Modifier.focusRequester(focus), onGo = { go(input) })
            if (busy) Row(Modifier.padding(horizontal = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                LoadingIndicator(Modifier.size(40.dp))
                Spacer(Modifier.width(8.dp))
                Text(busyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            error?.let { Text(it, Modifier.padding(horizontal = Space.xs), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            GroupCard {
                // Some pages need you: to sign in, or to pass a check. The app's browser lets you, then reads it.
                failedLink?.let { link ->
                    if (error != null) ListRow(Icons.Rounded.Link, "Open it in the browser") { onDismiss(); nav.openBrowser(link, null) }
                }
                if (input.isBlank()) ListRow(Icons.Rounded.ContentPaste, "Paste and add") {
                    if (!busy) {
                        val text = readClip(ctx)
                        if (text.isNullOrBlank()) error = "The clipboard is empty." else { input = text; go(text) }
                    }
                } else ListRow(Icons.Rounded.RssFeed, "Follow this site", subtitle = "New posts show on Home") { if (!busy) follow(input) }
                // A note from the vault: searched by name, no folders to walk through.
                if (input.isBlank() && vault != null) ListRow(Icons.Rounded.Diamond, "From your vault", subtitle = "Find a note in $vault") { if (!busy) vaultPick = true }
                // A PDF, a book or another file: from the phone, or one saved in another app.
                ListRow(Icons.Rounded.Description, "Add a file") { if (!busy) pickPdf.launch(docTypes) }
                // Years of saved pages from another app come along in one go.
                if (input.isBlank()) ListRow(Icons.Rounded.LibraryBooks, "Bring in a saved list", subtitle = "From Pocket, Instapaper, Omnivore or bookmarks") {
                    if (!busy) pickList.launch(arrayOf("*/*"))
                }
            }
            // The sheet's one main action.
            if (input.isNotBlank()) PillButton("Add", { go(input) }, enabled = !busy)
            Caption("In your browser, tap Share and pick ObsiRead.")
        }
    }
}

/** A round picture, or a plain disc when there is none. */
@Composable
fun Avatar(url: String, size: Int) {
    if (url.isBlank()) Box(Modifier.size(size.dp).clip(CircleShape).then(Modifier), contentAlignment = Alignment.Center) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape, modifier = Modifier.size(size.dp)) {}
    } else AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.size(size.dp).clip(CircleShape))
}

/** 1200 becomes 1.2K, 3400000 becomes 3.4M. */
fun compactCount(n: Long): String = when {
    n >= 1_000_000_000 -> "%.1fB".format(n / 1e9).replace(".0", "")
    n >= 1_000_000 -> "%.1fM".format(n / 1e6).replace(".0", "")
    n >= 1_000 -> "%.1fK".format(n / 1e3).replace(".0", "")
    else -> n.toString()
}

private fun readClip(ctx: Context): String? {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim()
}

/** The name a picked file has in the app that owns it, like "Week 3 notes.pdf". */
private fun fileName(ctx: Context, uri: android.net.Uri): String? = runCatching {
    ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()

/** The file types the reader reads itself: documents, books, sheets, slides and plain text. */
private val docTypes = arrayOf(
    "application/pdf",
    "application/epub+zip",
    "application/rtf",
    "text/rtf",
    "text/*",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.ms-powerpoint",
    "application/vnd.ms-excel",
    "application/vnd.oasis.opendocument.text",
    "application/x-fictionbook+xml",
    "application/vnd.comicbook+zip",
    "multipart/related",
    "message/rfc822",
    // Many file apps call .md, .epub and .fb2 files just "octet-stream", which would grey them out.
    "application/octet-stream",
    "*/*",
)
/** The web address box: a round field like the search box, with a link icon and the keyboard's Go key. */
@Composable
private fun LinkField(value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier, onGo: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onValue, singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        modifier = modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(50)).background(scheme.surfaceContainerHigh),
        decorationBox = { field ->
            Row(Modifier.fillMaxSize().padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Link, null, Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
                Box(Modifier.weight(1f).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text("Paste a web address", maxLines = 1, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                    field()
                }
                if (value.isNotEmpty()) IconButton(onClick = { onValue("") }, Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, "Clear", Modifier.size(18.dp)) }
            }
        },
    )
}
