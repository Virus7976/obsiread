package app.obsiread.ui

import app.obsi.core.ui.notPrivate
import app.obsi.core.ui.Dictionary
import app.obsi.core.ui.lookUpWord
import app.obsi.core.ai.Meaning
import app.obsi.core.ui.findByMeaning
import app.obsi.core.export.AnalyzeSearch
import app.obsi.core.export.analyzeResult
import app.obsi.core.ui.knowledgeResults
import app.obsi.core.ui.knowledgeOffers
import app.obsi.core.ui.rememberOtherHits
import app.obsi.core.ui.rememberOthersDue
import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import app.obsiread.data.Place
import app.obsiread.ObsiReadApp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import app.obsi.core.data.TextIndex
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import app.obsi.core.folder.FolderShelf
import app.obsi.core.folder.FolderTree
import app.obsi.core.lock.PrivateLock
import app.obsi.core.lock.PrivateMarks
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.obsiread.data.Hit
import app.obsi.core.data.HighlightColors
import app.obsiread.data.HitKind
import app.obsiread.data.LibrarySearch
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import app.obsi.core.search.SearchHints
import app.obsi.core.search.SearchHistory
import app.obsi.core.search.SearchOpen
import app.obsi.core.search.Words
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Subject

/**
 * One search box for everything you saved, like Obsidian's Omnisearch. It finds videos, the words you
 * highlighted, your timed notes, playlists and channels. Type `#` to look only at tags.
 * A highlight opens the reader at the place it came from.
 *
 * Filters stay hidden until a colon is typed (`by:`, `tag:`, `is:new`, `in:books`, `after:7d`, `<10m`, see
 * [LibrarySearch]); then a row of hints unfolds under the box. The keyboard's search key opens the top result.
 * With the box empty: your last searches and what you opened from search lately, each one a hold or a swipe
 * from gone (with Undo). A search you only read the results of is kept too, when the sheet closes. Undo for a
 * hold menu's one-tap changes shows on the sheet itself, not under it. [startWith] opens it with words already
 * in, like the last search (hold the search button).
 */
@Composable
fun LibrarySearchSheet(onDismiss: () -> Unit, onOpenPlaylist: (String) -> Unit, startWith: String = "") {
    val app = LocalApp.current
    val nav = LocalNav.current
    val settings by app.settings.state.collectAsState()
    val allVideos by app.library.articles.collectAsState()
    val removing by app.removing.collectAsState()
    // Private things are found here only while Settings › Private is open.
    val hiddenMarks by PrivateMarks.inLists.collectAsState()
    val videos = remember(allVideos, removing, hiddenMarks) { allVideos.filter { it.meta.id !in removing && !app.inPrivateFolder(it, hiddenMarks) } }.notPrivate("article") { it.meta.id }
    val byId = remember(videos) { videos.associateBy { it.meta.id } }
    val allLists by app.playlists.all.collectAsState()
    // Folders are found like lists were: by name, each with what is in it. Read later is the one list left.
    val folderRecords by FolderShelf.all.collectAsState()
    val unlocked by PrivateLock.unlocked.collectAsState()
    val playlists = remember(allLists, allVideos, folderRecords, hiddenMarks, unlocked) {
        val articleFolders = app.folderView(false, allVideos, folderRecords, hiddenMarks, unlocked)
        val bookFolders = app.folderView(true, allVideos, folderRecords, hiddenMarks, unlocked)
        allLists.filter { it.id == WATCH_LATER } +
            articleFolders.paths.map { p -> Playlist("folder:$p", FolderTree.where(p), videoIds = articleFolders.itemsUnder(p)) } +
            bookFolders.paths.map { p -> Playlist("bookfolder:$p", "Books › " + FolderTree.where(p), videoIds = bookFolders.itemsUnder(p)) }
    }
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf(startWith) }
    var filter by remember { mutableStateOf<HitKind?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val savedOpens by SearchHistory.opens.collectAsState()
    val opens = savedOpens ?: SearchHistory.load(ctx)
    val undo = rememberSearchUndo()
    // What the filters can be, from your own library: the authors, sites and tags you have most of come first.
    val hintKeys = remember(videos) {
        SearchHints.standard(
            byLabel = "Author or site",
            byValues = SearchHints.byCount(videos.flatMap { listOf(it.meta.author, it.meta.siteName) }),
            tags = SearchHints.byCount(videos.flatMap { it.tags + it.category }),
            inValues = listOf("articles", "books", "highlights", "text", "folders"),
        )
    }
    val sq = remember(query) { LibrarySearch.query(query) }
    /** The words without the filters, for the searches that know no filters (full text, meaning, other apps). */
    val words = sq.text.trim()
    val focus = remember { FocusRequester() }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LaunchedEffect(Unit) { sheet.awaitOpen(); runCatching { focus.requestFocus() } }
    // Read the text in while the sheet opens, so the first letters you type do not wait for it.
    LaunchedEffect(Unit) { withContext(Dispatchers.Default) { val job = coroutineContext[kotlinx.coroutines.Job]; app.textIndex.warm(videos.map { TextIndex.Item(it.meta.id, true) }, alive = { job?.isActive != false }) } }

    // The library changes every few seconds while you listen; that alone does not start a new search.
    val latestVideos by androidx.compose.runtime.rememberUpdatedState(videos)
    val all by produceState(emptyList<Hit>(), query, playlists) {
        // Wait for a pause in typing, so each letter does not start its own search.
        delay(200)
        val videos = latestVideos
        value = withContext(Dispatchers.Default) {
            val titled = videos.associateBy { it.meta.id }
            // Inside the full text: the phrase as you typed it, in what the filters leave.
            val inText = words.isNotBlank() && !words.startsWith("#") && sq.inOk("text")
            val inside = if (!inText) emptyList<Hit>() else runCatching { val job = coroutineContext[kotlinx.coroutines.Job]; app.textIndex.search(words, LibrarySearch.pool(query, videos).map { TextIndex.Item(it.meta.id, true) }, alive = { job?.isActive != false }) }.getOrDefault(emptyList()).mapNotNull { f ->
                val v = titled[f.id] ?: return@mapNotNull null
                Hit(
                    HitKind.Text, v.meta.title, Place.label(f.at, v.meta.words), snippet = f.snippet,
                    snippetMatch = f.matchStart until (f.matchStart + f.matchLen), score = 30.0, videoId = f.id, sec = f.at,
                )
            }
            LibrarySearch.search(query, videos, playlists) + inside
        }
    }
    // The other Obsi apps answer too, so one search finds everything.
    val others = rememberOtherHits(if (sq.hasFilters) "" else words)
    val counts = all.groupingBy { it.kind }.eachCount()
    val shown = if (filter == null || counts[filter] == null) all else all.filter { it.kind == filter }
    // The words typed when the sheet closes, while they found something: kept as a recent search.
    val closing = remember { arrayOf("") }
    closing[0] = if (shown.isNotEmpty() || others.isNotEmpty()) query else ""
    DisposableEffect(Unit) {
        onDispose { closing[0].takeIf { it.isNotBlank() }?.let { q -> app.settings.update { it.copy(recentSearches = SearchHistory.keepOnClose(it.recentSearches, q, found = true)) } } }
    }

    // A hold on an article or book row: the library's menu, out of the row. A deeper choice opens its sheet.
    var holdKey by remember { mutableStateOf<String?>(null) }
    var holdOpen by remember { mutableStateOf(false) }
    var actionsFor by remember { mutableStateOf<String?>(null) }
    var actionsStep by remember { mutableStateOf<String?>(null) }

    fun open(h: Hit) {
        if (query.isNotBlank()) app.settings.update { it.copy(recentSearches = SearchHistory.addSearch(it.recentSearches, query)) }
        SearchHistory.opened(ctx, SearchOpen(h.kind.name, h.videoId.ifEmpty { h.ref }, h.title, h.snippet?.takeIf { h.kind == HitKind.Highlight || h.kind == HitKind.Text }?.let { Words.clip(it.removePrefix("…"), 80) } ?: h.subtitle, h.sec))
        when (h.kind) {
            HitKind.Video -> nav.openVideo(h.videoId)
            HitKind.Highlight, HitKind.Text -> {
                // Start the reader at the highlight. A video that is already playing is moved there now.
                app.pendingSeek.value = h.videoId to h.sec
                nav.openVideo(h.videoId)
            }
            HitKind.Playlist -> onOpenPlaylist(h.ref)
            HitKind.Channel -> {}
        }
        onDismiss()
    }

    // The app's Undo line ("Moved to Essays · Undo") is drawn under this sheet too; this copy shows it on top.
    val undoLine = LocalUndoSnackbar.current
    SmoothSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
            SearchField(
                query, { query = it; filter = null }, "Search articles, highlights, notes", Modifier.focusRequester(focus),
                filterKeys = LibrarySearch.KEYS,
                onGo = { shown.firstOrNull()?.let { open(it) } },
            )
            SearchHintRow(query, hintKeys, { query = it; filter = null })

            if (query.isNotBlank() && counts.size > 1) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All · ${all.size}") }) }
                    items(HitKind.entries.filter { counts[it] != null }, key = { it.name }) { k ->
                        FilterChip(
                            selected = filter == k, onClick = { filter = if (filter == k) null else k },
                            label = { Text(kindLabel(k) + " · " + counts[k]) },
                        )
                    }
                }
            }

            if (query.isBlank()) {
                EmptyState(
                    recent = settings.recentSearches,
                    onRecent = { query = it },
                    onFill = { query = "$it " },
                    onForget = { r ->
                        val before = app.settings.state.value.recentSearches
                        app.settings.update { s -> s.copy(recentSearches = s.recentSearches.filter { it != r }) }
                        val back: () -> Unit = { app.settings.update { s -> s.copy(recentSearches = before) } }
                        back
                    },
                    onClearRecent = {
                        val before = app.settings.state.value.recentSearches
                        app.settings.update { s -> s.copy(recentSearches = emptyList()) }
                        val back: () -> Unit = { app.settings.update { s -> s.copy(recentSearches = before) } }
                        back
                    },
                    // Something deleted since, or now private, is not offered.
                    opens = opens.filter { o -> o.kind == HitKind.Playlist.name || byId.containsKey(o.ref) },
                    onOpenRecent = { o -> HitKind.entries.firstOrNull { it.name == o.kind }?.let { k -> open(Hit(k, o.title, o.subtitle, videoId = if (k == HitKind.Playlist) "" else o.ref, sec = o.sec, ref = o.ref)) } },
                    onForgetOpen = { o ->
                        val at = opens.indexOfFirst { it.key == o.key }
                        SearchHistory.forget(ctx, o)
                        val back: () -> Unit = { SearchHistory.restore(ctx, o, at) }
                        back
                    },
                    undo = undo,
                    videosWithHighlights = videos,
                    onOpen = ::open,
                )
            } else if (shown.isEmpty() && others.isEmpty() && (sq.hasFilters || (!AnalyzeSearch.matches(words) && !knowledgeOffers(ctx, words))) && (sq.hasFilters || (!Meaning.offered(words) && !Dictionary.isWord(words)))) {
                Text(
                    when {
                        sq.badDates.isNotEmpty() -> "\"${sq.badDates.first().value}\" is not a date this can read. Try 2024-03, 7d or month."
                        sq.hasFilters -> "Nothing matches \"${query.trim()}\". Take a filter off, or try fewer letters."
                        else -> "Nothing matches \"${query.trim()}\". Try fewer letters, or a word from the note."
                    },
                    Modifier.padding(24.dp), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
            } else {
                val list = androidx.compose.foundation.lazy.rememberLazyListState()
                // New words start the list at the top, where the dictionary row and the best matches are. Without this
                // the list holds on to the old first result, and the rows that come in above it stay out of sight.
                LaunchedEffect(query, filter) { list.scrollToItem(0) }
                LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(vertical = 8.dp)) {
                    // One quiet row finds your highlights by meaning, not only by their words. Not for a filtered search.
                    // "analyze", "deep" or "AI": your analyses, or how to set AI up.
                    if (!sq.hasFilters) analyzeResult(words)
                    // Ask, Everything about X, what AI did and what it found in your items.
                    if (!sq.hasFilters) knowledgeResults(words)
                    if (!sq.hasFilters) findByMeaning(words)
                    // One row looks the words up in the dictionary, spelled however.
                    if (!sq.hasFilters) lookUpWord(words)
                    // Keys must never repeat, or the list crashes: the same word twice in one line is two hits.
                    items(shown.distinctBy { hitKey(it) }, key = { hitKey(it) }) { h ->
                        val id = h.videoId.takeIf { it.isNotEmpty() && byId[it] != null }
                        Box {
                            HitRow(h, byId[h.videoId]?.meta, onLongClick = id?.let { { holdKey = hitKey(h); holdOpen = true } }) { open(h) }
                            if (id != null && holdKey == hitKey(h)) VideoHoldMenu(
                                id, holdOpen, onDismiss = { holdOpen = false }, onOpen = { nav.openVideo(it); onDismiss() },
                                onSheet = { step -> actionsStep = step; actionsFor = id },
                                onSelect = null,
                                onToggleDone = { x ->
                                    byId[x]?.let { a ->
                                        app.setDoneWithUndo(listOf(x), !a.done)?.let { back -> app.undoable.value = ObsiReadApp.Undoable(if (a.done) "Marked as not done" else "Marked as done", back) }
                                    }
                                },
                            )
                        }
                    }
                    otherAppsResults(others, words)
                }
            }
        }
        SnackbarHost(undoLine, Modifier.align(Alignment.BottomCenter).imePadding().navigationBarsPadding().padding(bottom = 8.dp)) { ObsiSnackbar(it) }
        }
    }
    actionsFor?.let { id -> VideoActionsSheet(id, startStep = actionsStep, onDismiss = { actionsFor = null; actionsStep = null }) }
}

private fun hitKey(h: Hit) = listOf(h.kind.name, h.videoId, h.sec.toString(), h.ref, h.snippetMatch?.first?.toString().orEmpty(), h.title).joinToString("|")

private fun kindLabel(k: HitKind) = when (k) {
    HitKind.Video -> "Articles"
    HitKind.Highlight -> "Highlights"
    HitKind.Text -> "In articles"
    HitKind.Playlist -> "Folders"
    HitKind.Channel -> "Channels"
}

@Composable
private fun EmptyState(
    recent: List<String>,
    onRecent: (String) -> Unit,
    onFill: (String) -> Unit,
    onForget: (String) -> (() -> Unit),
    onClearRecent: () -> (() -> Unit),
    opens: List<SearchOpen>,
    onOpenRecent: (SearchOpen) -> Unit,
    onForgetOpen: (SearchOpen) -> (() -> Unit),
    undo: SearchUndo,
    videosWithHighlights: List<app.obsiread.data.Article>,
    onOpen: (Hit) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    // The newest highlights, so the box is useful before you type anything.
    val latest = remember(videosWithHighlights) {
        videosWithHighlights.flatMap { v -> v.highlights.filter { it.text.isNotBlank() || it.note.isNotBlank() }.map { h -> v to h } }
            .sortedByDescending { (v, h) -> maxOf(h.createdAt, v.addedAt) }
            .take(6)
            .map { (v, h) ->
                Hit(
                    HitKind.Highlight, v.meta.title, Place.label(h.startSec, v.meta.words),
                    snippet = h.text.ifBlank { h.note }.take(140), videoId = v.meta.id, sec = h.startSec, color = h.color,
                )
            }
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        recentSearches(recent, undo, onSearch = onRecent, onFill = onFill, onForget = onForget, onClear = onClearRecent)
        recentOpens(
            opens, undo, onOpen = onOpenRecent, onForget = onForgetOpen,
            icon = { o ->
                when (o.kind) {
                    HitKind.Highlight.name -> Icons.Rounded.FormatQuote
                    HitKind.Text.name -> Icons.Rounded.Subject
                    HitKind.Playlist.name -> Icons.Rounded.Folder
                    else -> Icons.Rounded.Article
                }
            },
        )
        if (latest.isNotEmpty()) {
            item("lh") {
                Text(
                    "Latest highlights", Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant,
                )
            }
            items(latest.distinctBy { hitKey(it) }, key = { "l" + hitKey(it) }) { h -> HitRow(h) { onOpen(h) } }
        } else if (recent.isEmpty() && opens.isEmpty()) {
            item("none") {
                Text(
                    "Type a few letters of a title, a site, or a phrase you highlighted. Use # to look only at tags, or a colon for filters like by: and in:books.",
                    Modifier.padding(24.dp), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HitRow(h: Hit, meta: app.obsiread.data.ArticleMeta? = null, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().combinedClickable(onLongClickLabel = if (onLongClick != null) "Actions" else null, onLongClick = onLongClick, onClick = onClick).padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        when (h.kind) {
            // The article's own picture, or its site's letter.
            HitKind.Video -> if (meta != null) ArticleThumb(
                meta, null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = 64.dp, height = 38.dp).clip(RoundedCornerShape(10.dp)),
            ) else Box(Modifier.size(width = 64.dp, height = 38.dp).clip(RoundedCornerShape(10.dp)).background(scheme.surfaceContainerHigh))
            HitKind.Highlight -> {
                val c = HighlightColors.getOrNull(h.color)?.ui?.let { Color(it) } ?: scheme.primary
                // The colour you marked it in, the same bar as on the highlights page.
                Box(Modifier.padding(top = 3.dp).size(width = 4.dp, height = 34.dp).clip(RoundedCornerShape(2.dp)).background(c))
            }
            HitKind.Text -> Box(Modifier.padding(top = 3.dp).size(width = 4.dp, height = 34.dp).clip(RoundedCornerShape(2.dp)).background(scheme.outlineVariant))
            HitKind.Playlist -> Box(Modifier.size(38.dp).clip(CircleShape).background(scheme.tertiaryContainer), contentAlignment = Alignment.Center) {
                Icon(if (h.ref == WATCH_LATER) Icons.Rounded.QueueMusic else Icons.Rounded.Folder, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
            }
            HitKind.Channel -> Box(Modifier.size(38.dp).clip(CircleShape).background(scheme.secondaryContainer), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Person, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (h.kind == HitKind.Highlight || h.kind == HitKind.Text) {
                // The words come first, because they are what you were looking for.
                h.snippet?.let { s ->
                    Text(
                        buildAnnotatedString {
                            append(s)
                            h.snippetMatch?.let { r -> addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = scheme.primary), r.first, (r.last + 1).coerceAtMost(s.length)) }
                        },
                        style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    h.title + if (h.subtitle.isNotBlank()) " · " + h.subtitle else "",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            } else {
                Text(marked(h.title, h.matched, scheme.primary), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // An article says which folder it is in.
                val sub = listOfNotNull(
                    meta?.shelf?.takeIf { h.kind == HitKind.Video }?.let { FolderTree.where(it) }?.ifBlank { null },
                    h.subtitle.ifBlank { null },
                ).joinToString(" · ")
                if (sub.isNotBlank()) Text(
                    sub, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
