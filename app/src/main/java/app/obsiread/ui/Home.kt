package app.obsiread.ui

import app.obsi.core.data.ReviewCards
import app.obsi.core.ReviewCount
import app.obsi.core.widget.WidgetActions

import app.obsi.core.data.ListTree
import app.obsiread.web.WebReader
import app.obsi.core.ui.rememberOtherHits
import app.obsi.core.ui.rememberOthersDue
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import app.obsi.core.speech.ReadAloud
import app.obsi.core.ui.ListenBar
import app.obsi.core.ui.ListenSheet
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.obsi.core.data.Playlist
import app.obsiread.data.Article
import app.obsiread.UNDO_MS
import app.obsiread.data.FeedStore
import app.obsiread.data.ArticleMeta
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.async

@Composable
fun HomeScreen(
    incoming: String?,
    onConsumed: () -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
) {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsState()
    val allVideos by app.library.articles.collectAsState()
    // An article removed a moment ago is hidden while its Undo is offered.
    val removing by app.removing.collectAsState()
    val videos = remember(allVideos, removing) { if (removing.isEmpty()) allVideos else allVideos.filter { it.meta.id !in removing } }
    val byId = remember(videos) { videos.associateBy { it.meta.id } }
    // Read aloud: what plays now shows above the tabs, and the queue plays one article after another.
    val listen = remember { ReadAloud.get(ctx) }
    val heard by listen.ui.collectAsState()
    val nowId: String? = heard.docId.takeIf { heard.active && !heard.ended && it.isNotBlank() }
    fun playArticle(id: String) = scope.launch { app.listenFrom(id)?.let { (d, para) -> listen.play(d, para, inQueue = true) } }
    val clipping by app.clipping.collectAsState()
    // New posts from the sites you follow.
    val feedState by app.feeds.state.collectAsState()
    val fresh = remember(feedState, videos) { FeedStore.fresh(feedState, videos.map { it.meta.id }.toSet()) }
    // The app's own scope, so leaving Home does not stop a check half way. The store runs one check at a time.
    LaunchedEffect(Unit) { app.appScope.launch { runCatching { app.feeds.check() } } }

    var addOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var actionsMeta by remember { mutableStateOf<ArticleMeta?>(null) }
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var addInitial by remember { mutableStateOf<String?>(null) }
    val nav = LocalNav.current

    var tabRequest by remember { mutableStateOf<String?>(null) }
    var actionsFor by remember { mutableStateOf<String?>(null) }
    var actionsInPlaylist by remember { mutableStateOf(false) }
    val lib = rememberLibraryState(settings.libraryStatus, settings.hideDone)
    val playlists by app.playlists.all.collectAsState()
    val queue by app.queue.ids.collectAsState()
    val reviewCards by app.reviews.cards.collectAsState()
    val vocabWords by remember { Vocabulary.get(app) }.words.collectAsState()
    // The one Review count (the reminder and widgets show the same), worked out again as the day turns over.
    val dueCount by androidx.compose.runtime.produceState(0, videos, reviewCards, vocabWords, settings.reviewNewPerDay, settings.reviewMaxPerDay) {
        while (true) {
            value = ReviewCount.today(app)
            val now = System.currentTimeMillis()
            kotlinx.coroutines.delay((ReviewCards.nextDayStart(now) - now).coerceIn(60_000L, 15 * 60_000L))
        }
    }

    // The Continue widget's Add and Search buttons.
    val widgetAsk by WidgetActions.asked.collectAsState()
    LaunchedEffect(widgetAsk) {
        when (widgetAsk) {
            WidgetActions.ADD -> { addInitial = null; addOpen = true }
            WidgetActions.SEARCH -> searchOpen = true
            else -> return@LaunchedEffect
        }
        WidgetActions.asked.value = null
    }

    // A playlist link that came from the YouTube app opens the Add pop-up with it filled in.
    LaunchedEffect(incoming) {
        if (incoming != null) {
            addInitial = incoming
            addOpen = true
            onConsumed()
        }
    }

    val visibleTabs = visibleHomeTabs(settings)
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(visibleTabs.first()) }
    if (tab !in visibleTabs || tab == "review") tab = visibleTabs.first { it != "review" }
    tabRequest?.let { if (it in visibleTabs) tab = it; tabRequest = null }
    val showLibrary = tab == "library" || visibleTabs.size == 1
    val showFeed = false
    val showQueue = tab == "queue"
    val showBooks = tab == "books"
    val books = rememberBooksState()
    // A list opens inside the Library tab, like a folder.
    fun openList(id: String) {
        val p = app.playlists.get(id) ?: return
        page = null
        tabRequest = "library"
        lib.openList(p.title)
    }
    val bookWork by app.bookWork.collectAsState()
    // New books in the folders you added come in once each time the app opens the tab.
    var booksChecked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    LaunchedEffect(showBooks) {
        if (showBooks && !booksChecked) {
            booksChecked = true
            // Said only when something came in or failed. A check that finds nothing stays quiet.
            val r = app.rescanBookFolders()
            if (r.added > 0 || r.failed.isNotEmpty()) snackbar.showSnackbar(r.said())
        }
    }
    OnChanged(tab) { query = ""; page = null }
    // Picking ends when you leave the Library tab.
    OnChanged(tab) { lib.stopPicking() }
    androidx.activity.compose.BackHandler(enabled = lib.picking.value || query.isNotEmpty() || page != null || (showLibrary && lib.deep) || (showBooks && books.deep)) {
        when {
            lib.picking.value -> lib.stopPicking()
            query.isNotEmpty() -> query = ""
            showBooks && books.deep -> books.back()
            page != null -> page = null
            else -> lib.back()
        }
    }
    // A new search starts at the top, where the search box is, not wherever the list was scrolled to.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    OnChanged("$tab|$query") { listState.scrollToItem(0) }
    var refreshing by remember { mutableStateOf(false) }
    val pullState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    // Feed posts being read now. Their rows show a spinner, and a second tap does nothing.
    var feedLoading by remember { mutableStateOf(emptySet<String>()) }
    // A post from a feed: read it into the library, then open it.
    fun openFeedItem(link: String) {
        if (link in feedLoading || link in app.clipping.value) return
        feedLoading = feedLoading + link
        scope.launch {
            try {
                runCatching { app.addFromUrl(link) }
                    .onSuccess { id -> app.feeds.hide(link); onOpen(id) }
                    .onFailure { if (it is WebReader.Check) nav.openBrowser(link, CHECK_NOTE) else snackbar.showSnackbar(HttpWords.error(it, "Could not read that page.")) }
            } finally {
                feedLoading = feedLoading - link
            }
        }
    }
    // Feeds from another reader: an OPML file. Each is followed in the background; a line says how it went.
    val importOpml = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        app.appScope.launch {
            val found = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                }
            }.getOrNull()?.let { Opml.read(it) }.orEmpty()
            if (found.isEmpty()) { app.say("No feeds in that file."); return@launch }
            app.say(if (found.size == 1) "Following 1 feed…" else "Following ${found.size} feeds…")
            val failed = app.feeds.followAll(found.map { it.url })
            app.say(when (failed) { 0 -> "Done. Every feed is followed."; found.size -> "No feed could be read."; else -> "Done. $failed could not be read." })
        }
    }
    /** Shows [said] with Undo. [undo] runs only when Undo is tapped. */
    fun offerUndo(said: String, undo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(said, actionLabel = "Undo", duration = androidx.compose.material3.SnackbarDuration.Short)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) undo()
        }
    }
    // Every way of marking a video lands here, so each one can be undone the same way.
    fun setDoneWithUndo(ids: Set<String>, done: Boolean) {
        val before = ids.mapNotNull { byId[it] }.associate { it.meta.id to it.doneAt }
        if (before.isEmpty()) return
        // Finishing can take it off lists like Read later: Undo puts it back on them too.
        val lists = app.playlists.all.value
        app.setDone(before.keys, done)
        val n = before.size
        offerUndo(if (n > 1) (if (done) "Marked $n as done" else "Marked $n as not done") else if (done) "Marked as done" else "Marked as not done") {
            app.library.editMany(before.keys) { a -> a.copy(doneAt = before[a.meta.id] ?: a.doneAt) }
            lists.forEach { p -> before.keys.filter { it in p.videoIds && app.playlists.get(p.id)?.videoIds?.contains(it) == false }.forEach { app.playlists.addVideo(p.id, it) } }
        }
    }
    fun toggleDone(id: String) {
        val was = byId[id]?.done ?: return
        setDoneWithUndo(setOf(id), !was)
    }
    // Removing, deleting a list or a tag, and the like: what can be undone shows here with Undo.
    // Collected for as long as Home is here, so taking one off the flow does not cancel its own snackbar.
    LaunchedEffect(Unit) {
        app.undoable.collect { u ->
            if (u == null) return@collect
            app.undoable.value = null
            // Undo is offered a little less long than the removal waits, so a late tap never finds the files gone.
            // One made while Home was out of sight, say in the reader, gets only the time that is left.
            val left = UNDO_MS - 1_000 - (System.currentTimeMillis() - u.at)
            if (left < 1_500) return@collect
            launch {
                snackbar.currentSnackbarData?.dismiss()
                val r = kotlinx.coroutines.withTimeoutOrNull(left) {
                    snackbar.showSnackbar(u.said, actionLabel = "Undo", duration = androidx.compose.material3.SnackbarDuration.Indefinite)
                }
                if (r == null) snackbar.currentSnackbarData?.dismiss()
                if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) u.undo()
            }
        }
    }
    // Picking several articles: what the bar at the top does with them.
    var addPickedToList by remember { mutableStateOf<Set<String>?>(null) }
    val pickedIds = lib.picked.value

    Box(Modifier.fillMaxSize()) {
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                settings.vaultFolders.keys.forEach { app.vaults.refresh(it, force = true) }
                app.updates.check()
                scope.launch {
                    // The spinner stays until the feeds and book folders are checked.
                    val failedFeeds = async { runCatching { app.feeds.check(0) }.getOrDefault(0) }
                    val books = async { runCatching { app.rescanBookFolders() }.getOrNull() }
                    val bad = failedFeeds.await()
                    val b = books.await()
                    refreshing = false
                    val said = listOfNotNull(
                        b?.takeIf { it.added > 0 || it.failed.isNotEmpty() }?.said(),
                        when (bad) { 0 -> null; 1 -> "1 feed could not be read."; else -> "$bad feeds could not be read." },
                    )
                    if (said.isNotEmpty()) snackbar.showSnackbar(said.joinToString(" "))
                }
            },
            state = pullState,
            indicator = { PixelIndicator(pullState, refreshing, settings.pixelChar) },
        ) {
        // Changing tab: the new page fades in and slides a little from the side of the tab you came from.
        val tabIndex = visibleTabs.indexOf(tab).coerceAtLeast(0)
        // The new page starts hidden in the very frame the tab changes, so the old value never flashes it in.
        val lastTab = remember { intArrayOf(tabIndex) }
        val tabWay = remember(tabIndex) { if (tabIndex >= lastTab[0]) 1 else -1 }
        val tabIn = remember(tabIndex) { androidx.compose.animation.core.Animatable(if (tabIndex == lastTab[0]) 1f else 0f) }
        LaunchedEffect(tabIndex) {
            lastTab[0] = tabIndex
            tabIn.animateTo(1f, androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.9f, 0.1f, 1f)))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = tabIn.value
                translationX = (1f - tabIn.value) * tabWay * 28.dp.toPx()
            },
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp,
                bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + (if (visibleTabs.size > 1) 160.dp else 100.dp) + (if (nowId != null) 72.dp else 0.dp),
            ),
        ) {
            // The page's name, large, like a title in Apple's apps. The tabs that change it are at the bottom.
            item("head") {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (visibleTabs.size > 1) HomeTabs.getValue(tab.takeIf { it in visibleTabs } ?: visibleTabs.first()) else "ObsiRead",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                        maxLines = 1,
                    )
                    // Small round buttons, like Apple's. Search sits by the tabs when there are tabs.
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(end = 12.dp)) {
                        if (showBooks) RoundButton(Icons.Rounded.Add, "Add books") { books.addOpen.value = true }
                        else RoundButton(Icons.Rounded.Add, "Add a page") { addInitial = null; addOpen = true }
                        if (visibleTabs.size <= 1) RoundButton(Icons.Rounded.Search, "Search everything") { searchOpen = true }
                        RoundButton(Icons.Rounded.Settings, "Settings", onSettings)
                    }
                }
            }

            // Books live in their own tab.
            val libraryVideos = videos.filter { it.playlistId.isEmpty() && !it.meta.isBook }
            val bookList = videos.filter { it.meta.isBook }
            val searching = query.isNotBlank()
            val browsing = showLibrary && !lib.deep && !searching && page == null
            // What is playing now is in the bar at the bottom already.
            val resumeAll = libraryVideos.filter { !it.done && it.positionSec > 5 && it.resumeSec > 0.0 && it.meta.id != nowId }.sortedByDescending { maxOf(it.playedAt, it.updatedAt) }
            val pinned = libraryVideos.filter { it.pinned }
            val onMoreVideo: (String) -> Unit = { actionsInPlaylist = false; actionsFor = it }
            val rowPad = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)

            // First the thing you most likely came back for, like the Books tab: what you are reading, one thumb away.
            if (browsing && resumeAll.isNotEmpty()) {
                item("resume-label") { SectionLabel("Reading now", trailing = "${resumeAll.size}") }
                item("resume-row") {
                    LazyRow(contentPadding = rowPad, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(resumeAll.take(12), key = { "r" + it.meta.id }) { v -> VideoCard(v, onMoreVideo, showProgress = true) { onOpen(v.meta.id) } }
                    }
                }
            }

            // One card for everything about highlights: browse them, or go through the ones that are due.
            val savedCount = videos.sumOf { v -> v.highlights.count { it.text.isNotBlank() || it.note.isNotBlank() } }
            if (browsing && savedCount > 0) item("highlights") {
                androidx.compose.material3.Surface(
                    onClick = nav.openHighlights, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 4.dp),
                ) {
                    Row(Modifier.padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BorderColor, null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Highlights", style = MaterialTheme.typography.titleSmall)
                            Text("$savedCount saved", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (dueCount > 0) androidx.compose.material3.FilledTonalButton(
                            onClick = nav.openReview, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        ) { Text("Review $dueCount") }
                    }
                }
            }

            // The streak and this week, from every Obsi app on the phone.
            if (browsing) item("stats") {
                StatsCard(nav.openStats, Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 4.dp))
            }

            // The search icon covers everything you saved. A box here is only for a long list of this one kind.
            val listSize = when {
                showQueue -> queue.size
                showBooks -> bookList.size
                page == "pinned" -> pinned.size
                else -> 0
            }
            if (listSize >= 8 || query.isNotEmpty()) item("search") {
                SearchField(
                    query, { query = it },
                    when {
                        showQueue -> "Search the queue"
                        showBooks -> "Search your books"
                        else -> "Search this list"
                    },
                )
            }

            if (showQueue) queueTab(
                queue = if (query.isBlank()) queue else queue.filter { id -> byId[id]?.matchesQuery(query) == true },
                videos = byId, nowId = if (query.isBlank()) nowId else null, playing = heard.playing, onOpenVideo = onOpen,
                onPlay = { playArticle(it) }, onToggle = { listen.toggle() },
                onClear = {
                    val was = app.queue.ids.value
                    app.queue.clear()
                    offerUndo("Cleared Up next") { app.queue.replace(was + app.queue.ids.value) }
                },
                onRemove = { app.queue.remove(it) },
                onMore = { actionsInPlaylist = false; actionsFor = it },
                onMove = { id, before ->
                    val q = app.queue.ids.value
                    app.queue.move(id, if (before == null) Int.MAX_VALUE else q.indexOf(before).coerceAtLeast(0))
                },
            )

            if (showBooks) booksTab(bookList, books, bookWork, query, onOpen)

            // The card above already shows this video, so it is not repeated here.
            val pinnedRow = pinned.filter { it.meta.id != resumeAll.firstOrNull()?.meta?.id }
            if (browsing && pinnedRow.isNotEmpty()) {
                item("pinned-label") { SectionHeader("Pinned", pinned.size) { page = "pinned" } }
                // One video in a sideways row leaves half the screen empty, so it gets a whole line.
                if (pinnedRow.size == 1) item("pinned") { VideoRow(pinnedRow.first(), onMoreVideo) { onOpen(pinnedRow.first().meta.id) } }
                else item("pinned") {
                    LazyRow(contentPadding = rowPad, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(pinnedRow.take(12), key = { "pn" + it.meta.id }) { v -> VideoCard(v, onMoreVideo, pinned = true) { onOpen(v.meta.id) } }
                    }
                }
            }
            if (browsing && fresh.isNotEmpty()) {
                item("feed-label") { SectionHeader("New from your feeds", fresh.size, always = true, limit = 3) { page = "feeds" } }
                items(fresh.take(3), key = { "fd" + it.item.link }) { f ->
                    FeedRow(f, { openFeedItem(f.item.link) }, { app.feeds.hide(f.item.link) }, loading = f.item.link in feedLoading)
                }
            } else if (browsing && feedState.feeds.isNotEmpty()) {
                // Nothing new, but the feeds you follow are still one tap away, to read old posts or stop one.
                item("feed-quiet") {
                    GroupRow(Icons.Rounded.RssFeed, "Feeds", "${feedState.feeds.size} followed · nothing new") { page = "feeds" }
                }
            }
            if (showLibrary && page != null) {
                val pageTitle = when (page) { "feeds" -> "Feeds"; else -> "Pinned" }
                val pageCount = when (page) { "feeds" -> fresh.size; else -> pinned.size }
                if (page == "feeds") item("page-head") {
                    SheetHeader(pageTitle, if (pageCount > 0) "$pageCount new" else "Nothing new", onBack = { page = null }, modifier = Modifier.padding(end = 4.dp), trailing = {
                        FeedsMenu(
                            canHide = fresh.isNotEmpty(),
                            onHideAll = {
                                val before = app.feeds.hideAll()
                                offerUndo("Hid every post") { app.feeds.unhideAll(before) }
                            },
                            onImport = { importOpml.launch(arrayOf("text/x-opml", "text/xml", "application/xml", "application/octet-stream", "text/plain")) },
                        )
                    })
                } else item("page-head") { BackRow(pageTitle, { page = null }, "$pageCount") }
                if (page == "feeds") {
                    item("feeds-hint") {
                        Text("To follow a site, tap + and paste its address, then tap Follow.", Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(feedState.feeds, key = { "fl" + it.url }) { f ->
                        FollowedRow(f) { app.feeds.unfollow(f.url)?.let { was -> offerUndo("Stopped following ${was.title}") { app.feeds.restore(was) } } }
                    }
                    if (fresh.isNotEmpty()) item("feeds-new") { SectionHeader("New posts", fresh.size, limit = Int.MAX_VALUE) {} }
                    items(fresh, key = { "fp" + it.item.link }) { f -> FeedRow(f, { openFeedItem(f.item.link) }, { app.feeds.hide(f.item.link) }, loading = f.item.link in feedLoading) }
                } else {
                    val list = pinned.filter { it.matchesQuery(query) }
                    if (list.isEmpty()) item("page-none") {
                        val why = when {
                            query.isNotBlank() -> "Nothing here matches."
                            else -> "Nothing is pinned. Press and hold an item, then tap Pin to the top."
                        }
                        Text(why, Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(list, key = { "pg" + it.meta.id }) { v -> VideoRow(v, onMoreVideo) { onOpen(v.meta.id) } }
                }
            }

            if (showLibrary && page == null) {
                if (!lib.deep && libraryVideos.isNotEmpty()) item("lib-label") {
                    // The count follows the state filter, so it says how many are below.
                    val n = libraryVideos.count { it.inStatus(lib.status.value) }
                    SectionLabel("Articles", trailing = "$n article${if (n == 1) "" else "s"}")
                }
                // Pages still being read show as quiet rows, so a share from the browser is seen at once.
                items(clipping.keys.toList(), key = { "clip$it" }) { url ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.LoadingIndicator(Modifier.size(36.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(clipping[url].orEmpty(), style = MaterialTheme.typography.titleSmall)
                            Text(url, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                val sortChoice = LibrarySortChoices.firstOrNull { it.id == settings.librarySort } ?: LibrarySortChoices.first()
                libraryTab(
                    lib,
                    LibraryInput(
                        articles = libraryVideos, everything = videos, playlists = playlists, query = query, layout = settings.libraryLayout,
                        sort = sortChoice.id, down = sortChoice.firstDown != settings.librarySortReversed, pinnedAbove = pinnedRow.isNotEmpty(),
                    ),
                    onLayout = { l -> app.settings.update { it.copy(libraryLayout = l) } },
                    onSort = { id, down ->
                        val c = LibrarySortChoices.first { it.id == id }
                        app.settings.update { it.copy(librarySort = id, librarySortReversed = down != c.firstDown) }
                    },
                    onStatus = { st -> app.settings.update { it.copy(libraryStatus = st, hideDone = st == "notdone") } },
                    onOpen = onOpen,
                    onMore = onMoreVideo,
                    onMoreInList = { actionsInPlaylist = true; actionsFor = it },
                    onToggleDone = ::toggleDone,
                )
            }
        }
        }

        lib.newListIn.value?.let { inside ->
            NewPlaylistDialog(
                onDismiss = { lib.newListIn.value = null },
                onCreate = { name ->
                    val title = ListTree.clean(if (inside.isEmpty()) name.replace('/', ' ') else "$inside/${name.replace('/', ' ')}")
                    // Two lists never share a name: the one you have is kept.
                    if (ListTree.find(app.playlists.all.value, title) != null) app.say("You have a list called ${ListTree.leaf(title)} already.")
                    else app.playlists.create(title)
                    lib.newListIn.value = null
                },
            )
        }
        lib.listFor.value?.let { path -> ListOptionsSheet(path, lib, onDismiss = { lib.listFor.value = null }) }
        lib.tagFor.value?.let { tag -> TagOptionsSheet(tag, lib, onDismiss = { lib.tagFor.value = null }) }
        addPickedToList?.let { ids ->
            SmoothSheet(onDismissRequest = { addPickedToList = null }, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
                AddToListPanel(ids, onDone = { addPickedToList = null; lib.stopPicking() })
            }
        }

        if (searchOpen) LibrarySearchSheet(
            onDismiss = { searchOpen = false },
            onOpenPlaylist = { id -> query = ""; openList(id) },
        )

        if (addOpen) AddSheet(
            initial = addInitial,
            onDismiss = { addOpen = false; addInitial = null },
            onPlaylist = { openList(it) },
        )

        if (books.addOpen.value) AddBooksSheet(
            onDismiss = { books.addOpen.value = false },
            onMessage = { m -> scope.launch { snackbar.showSnackbar(m) } },
        )
        books.bookFor.value?.let { id -> BookSheet(id, onOpen = onOpen, onDismiss = { books.bookFor.value = null }) }
        if (showBooks) BooksOverlays(books, remember(videos) { videos.filter { it.meta.isBook } }, query, snackbar)

        actionsFor?.let { id -> VideoActionsSheet(id, inPlaylist = actionsInPlaylist, pending = actionsMeta, onDismiss = { actionsFor = null }) }

        StatusBarScrim()
        // Picking several articles in the Library: the bar slides down over the page's name.
        SelectBar(
            picking = showLibrary && lib.picking.value,
            count = pickedIds.size,
            onCancel = { lib.stopPicking() },
            actions = listOf(
                SelectAction(Icons.Rounded.CheckCircle, "Mark as done", main = true) { setDoneWithUndo(pickedIds, true); lib.stopPicking() },
                SelectAction(Icons.Rounded.QueueMusic, "Add to Up next", main = true) {
                    val ids = pickedIds.toList()
                    app.queue.add(*ids.toTypedArray())
                    scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(if (ids.size == 1) "Added to Up next" else "Added ${ids.size} to Up next") }
                    lib.stopPicking()
                },
                SelectAction(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to a list", main = true) { if (pickedIds.isNotEmpty()) addPickedToList = pickedIds },
                SelectAction(Icons.Outlined.CheckCircle, "Mark as not done") { setDoneWithUndo(pickedIds, false); lib.stopPicking() },
                SelectAction(Icons.Rounded.SelectAll, "Select all") { lib.picked.value = lib.shownIds },
                SelectAction(Icons.Rounded.Delete, "Remove from ObsiRead") {
                    // Books are not in the Library tab, so everything picked here goes with Undo.
                    app.removeSoon(pickedIds); lib.stopPicking()
                },
            ),
            modifier = Modifier.align(Alignment.TopCenter),
        )
        // The mini player rests on the tab bar, like Apple Music: what plays, then where you can go.
        val tabbed = visibleTabs.size > 1
        HomeDock(
            listen = listen,
            onSearch = { searchOpen = true },
            tabs = if (tabbed) ({
                BottomTabs(visibleTabs, tab.takeIf { it in visibleTabs } ?: visibleTabs.first(), queue.count { it != nowId }, dueCount) { id ->
                    if (id == "review") nav.openReview()
                    else if (tab != id) tab = id
                    else if (page != null || (id == "library" && lib.deep)) { page = null; lib.group.value = null; lib.path.value = "" }
                    else scope.launch { listState.animateScrollToItem(0) }
                }
            }) else null,
        )
        androidx.compose.material3.SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.systemBars)
                .padding(bottom = (if (nowId != null) 64.dp else 8.dp) + (if (tabbed) 72.dp else 4.dp)),
        )
    }
}

/** A small round button at the top of a page. */
@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.size(40.dp), shape = androidx.compose.foundation.shape.CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, description, Modifier.size(22.dp)) }
    }
}

private fun readClipboard(ctx: Context): String? {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim()
}

@Composable
private fun PreviewCard(
    meta: ArticleMeta,
    pinPlayer: Boolean,
    highlighting: Boolean,
    onPin: (Boolean) -> Unit,
    onHighlighting: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            Box {
                ArticleThumb(
                    model = meta,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(MaterialTheme.shapes.extraLarge),
                )
                if (meta.words > 0) {
                    Text(
                        "${meta.minutes} min",
                        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                            .clip(RoundedCornerShape(8.dp)).background(Color_scrim).padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(meta.title, style = MaterialTheme.typography.titleLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(meta.author, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = pinPlayer,
                        onClick = { onPin(!pinPlayer) },
                        label = { Text("Show video") },
                        leadingIcon = { Icon(Icons.Rounded.Videocam, null, Modifier.size(18.dp)) },
                    )
                    FilterChip(
                        selected = highlighting,
                        onClick = { onHighlighting(!highlighting) },
                        label = { Text("Highlighting") },
                        leadingIcon = { Icon(Icons.Rounded.BorderColor, null, Modifier.size(18.dp)) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onOpen, shapes = ButtonDefaults.shapes()) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open reader")
                    }
                    TextButton(onClick = onDismiss) { Text("Not now") }
                }
            }
        }
    }
}

private val Color_scrim = androidx.compose.ui.graphics.Color(0xB3000000)

/**
 * One article as a row. A long press runs [onLongPress], which opens its sheet unless the list picks instead.
 * [picked] is null when the list is not picking, else whether this one is picked.
 */
@Composable
internal fun VideoRow(v: Article, onMore: (String) -> Unit, onLongPress: (String) -> Unit = onMore, picked: Boolean? = null, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val radius = pressedRadius(source, 22.dp, 8.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .springPress(source, 0.98f)
            .clip(RoundedCornerShape(26.dp))
            .then(if (picked == true) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier)
            .combinedClickable(source, null, onLongClick = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onLongPress(v.meta.id)
            }, onClick = onClick)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            ArticleThumb(
                model = v.meta,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(116.dp).aspectRatio(16 / 9f).clip(RoundedCornerShape(radius)),
                alpha = if (v.done) 0.5f else 1f,
            )
            if (picked != null) PickMark(picked, Modifier.align(Alignment.TopStart).padding(6.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(v.meta.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            Text(byLine(v), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (v.highlights.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.BorderColor, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text("${v.highlights.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                }
                if (v.done) DoneBadge()
                if (v.pinned) Icon(Icons.Rounded.PushPin, "Pinned", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                OfflineBadge(v.meta.id)
                if (v.clippedAt > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Clipped", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (picked == null) MoreButton { onMore(v.meta.id) }
    }
}

/** The round mark on a card while picking: filled with a tick when picked, an empty ring when not. */
@Composable
internal fun PickMark(picked: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier.size(22.dp).clip(CircleShape)
            .background(if (picked) scheme.primary else androidx.compose.ui.graphics.Color(0x66000000))
            .then(if (picked) Modifier else Modifier.border(1.5.dp, androidx.compose.ui.graphics.Color.White, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        if (picked) Icon(Icons.Rounded.Check, "Picked", Modifier.size(16.dp), tint = scheme.onPrimary)
    }
}

@Composable
internal fun EmptyShelf() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Nothing here yet", style = MaterialTheme.typography.titleMedium)
        Text(
            "Tap + to paste a web address or pick a file. Or, in your browser, tap Share and pick ObsiRead.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One video as a card. Every sideways row uses it, so everything is one size. */
@Composable
internal fun VideoCard(v: Article, onMore: (String) -> Unit, pinned: Boolean = false, showProgress: Boolean = false, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Column(
        Modifier.width(168.dp).springPress(source).combinedClickable(source, null, onLongClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onMore(v.meta.id)
        }, onClick = onClick),
    ) {
        Box {
            ArticleThumb(
                model = v.meta, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(RoundedCornerShape(18.dp)),
            )
            if (pinned) Icon(
                Icons.Rounded.PushPin, null, Modifier.align(Alignment.TopStart).padding(8.dp).size(16.dp),
                tint = androidx.compose.ui.graphics.Color.White,
            )
            // An article's place is a word, so how far is that word out of all of them.
            val of = if (v.meta.words > 0) v.meta.words.toDouble() else v.meta.durationSec.toDouble()
            if (showProgress && of > 0) {
                val frac = (v.positionSec / of).toFloat().coerceIn(0f, 1f)
                Box(
                    Modifier.align(Alignment.BottomStart).padding(10.dp).fillMaxWidth().height(4.dp)
                        .clip(CircleShape).background(androidx.compose.ui.graphics.Color(0x66000000)),
                ) { Box(Modifier.fillMaxWidth(frac).height(4.dp).background(MaterialTheme.colorScheme.primary)) }
            }
        }
        Text(v.meta.title, Modifier.padding(top = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
        Text(byLine(v), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


/**
 * The tabs, as a floating bar at the bottom, the way Apple's own apps do it: an icon with a small name under
 * it, and a soft shape behind the chosen one that slides when you change tabs. The thumb reaches it, and the
 * top of the page is left for the page's name.
 */
@Composable
private fun BottomTabs(ids: List<String>, selected: String, queueCount: Int, reviewCount: Int, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val bounds = remember(ids) { androidx.compose.runtime.mutableStateListOf(*Array(ids.size) { 0f to 0f }) }
    val index = ids.indexOf(selected).coerceAtLeast(0)
    val (x0, w0) = bounds.getOrElse(index) { 0f to 0f }
    val x by androidx.compose.animation.core.animateFloatAsState(x0, androidx.compose.animation.core.spring(0.75f, 450f), label = "tabX")
    val w by androidx.compose.animation.core.animateFloatAsState(w0, androidx.compose.animation.core.spring(0.75f, 450f), label = "tabW")
    Surface(
        modifier = Modifier.fillMaxWidth().height(60.dp),
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
    ) {
        Box(Modifier.padding(5.dp)) {
            if (w > 0f) Box(
                Modifier.offset { androidx.compose.ui.unit.IntOffset(x.toInt(), 0) }
                    .width(with(density) { w.toDp() }).fillMaxHeight()
                    .clip(RoundedCornerShape(25.dp)).background(scheme.surfaceContainerHighest),
            )
            Row(Modifier.fillMaxSize()) {
                ids.forEachIndexed { i, id ->
                    val on = id == selected
                    val tone by androidx.compose.animation.animateColorAsState(if (on) scheme.primary else scheme.onSurfaceVariant, label = "tabTone")
                    val label = HomeTabs.getValue(id)
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .onGloballyPositioned { c -> bounds[i] = c.positionInParent().x to c.size.width.toFloat() }
                            .clip(RoundedCornerShape(25.dp))
                            .clickable(role = androidx.compose.ui.semantics.Role.Tab, onClickLabel = label) { onSelect(id) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            Icon(tabIcon(id), null, Modifier.size(24.dp), tint = tone)
                            val badge = if (id == "queue") queueCount else if (id == "review") reviewCount else 0
                            if (badge > 0) Text(
                                if (badge > 99) "99+" else badge.toString(),
                                Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-4).dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape).background(scheme.primary)
                                    .padding(horizontal = 5.dp),
                                style = MaterialTheme.typography.labelSmall, color = scheme.onPrimary,
                            )
                        }
                        Text(label, style = MaterialTheme.typography.labelSmall, color = tone, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun tabIcon(id: String) = when (id) {
    "review" -> Icons.Rounded.Style
    "queue" -> Icons.AutoMirrored.Rounded.PlaylistPlay
    "books" -> Icons.AutoMirrored.Rounded.MenuBook
    else -> Icons.Rounded.AutoStories
}

/** Swipe a row to the right to mark it done, or not done. The row comes back to its place. */
@Composable
internal fun SwipeDone(done: Boolean, onToggle: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit) {
    val state = androidx.compose.material3.rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    androidx.compose.material3.SwipeToDismissBox(
        state = state,
        enableDismissFromEndToStart = false,
        enableDismissFromStartToEnd = enabled,
        gesturesEnabled = enabled,
        onDismiss = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            onToggle()
            scope.launch { state.snapTo(androidx.compose.material3.SwipeToDismissBoxValue.Settled) }
        },
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(26.dp)).background(scheme.surfaceContainerHigh).padding(start = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Check, null, tint = scheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(if (done) "Not done" else "Done", style = MaterialTheme.typography.labelLarge)
            }
        },
    ) { Box(Modifier.background(MaterialTheme.colorScheme.background)) { content() } }
}

/** A section title with a See all button that opens that section on its own page. */
@Composable
private fun SectionHeader(title: String, count: Int, always: Boolean = false, limit: Int = 2, onSeeAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        // A row already shows two. See all earns its place only when there is more to see.
        if (always || count > limit) TextButton(onClick = onSeeAll) { Text("See all $count", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else Spacer(Modifier.height(48.dp))
    }
}

/**
 * The line under an article's title: its site (or who wrote it), then how long it is or how far you are,
 * then how many times you read it. "nytimes.com · 40% · 7 min left".
 */
internal fun byLine(v: Article): String {
    val from = v.meta.siteName.ifBlank { v.meta.author }.ifBlank { null }
    val p = v.progress()
    val time = when {
        v.done || v.meta.words <= 0 -> null
        v.reading() && p >= 0.01f -> "${(p * 100).toInt()}% · ${minutesLabel(((1f - p) * v.meta.words).toInt().let { (it + 229) / 230 })} left"
        else -> minutesLabel(v.meta.minutes)
    }
    return listOfNotNull(from, time, app.obsi.core.data.readTimes(v.reads).ifBlank { null }).joinToString(" · ")
}
