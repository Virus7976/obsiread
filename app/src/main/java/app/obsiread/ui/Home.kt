package app.obsiread.ui

import androidx.lifecycle.repeatOnLifecycle
import app.obsi.core.export.AnalysesHomeRow
import app.obsi.core.ui.notPrivate
import app.obsi.core.data.ReviewCards
import app.obsi.core.ReviewCount
import app.obsi.core.widget.WidgetActions

import app.obsi.core.folder.FolderShelf
import app.obsi.core.folder.FolderTree
import app.obsi.core.lock.PrivateLock
import app.obsi.core.lock.PrivateMarks
import app.obsi.core.phone.Haptics
import androidx.compose.material.icons.rounded.DriveFileMove
import app.obsiread.ObsiReadApp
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
import androidx.compose.runtime.produceState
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
import app.obsiread.data.FreshItem
import app.obsiread.data.FeedSmarts
import app.obsi.core.ui.ListKey
import app.obsi.core.ui.ListShortcutKeys
import app.obsi.core.ui.ListShortcuts
import app.obsiread.data.QueueBack
import app.obsiread.data.SavedImport
import app.obsiread.data.Waiting
import app.obsiread.data.ArticleMeta
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async

@Composable
fun HomeScreen(
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
) {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = androidx.compose.ui.platform.LocalView.current
    val settings by app.settings.state.collectAsState()
    val allVideos by app.library.articles.collectAsState()
    // An article removed a moment ago is hidden while its Undo is offered.
    val removing by app.removing.collectAsState()
    // Private articles and books, and what sits in a private folder, show only in Settings › Private, and
    // here too while it is open, with every action.
    val hiddenMarks by PrivateMarks.inLists.collectAsState()
    val present = remember(allVideos, removing) { if (removing.isEmpty()) allVideos else allVideos.filter { it.meta.id !in removing } }
    val videos = remember(present, hiddenMarks) { present.filterNot { app.inPrivateFolder(it, hiddenMarks) } }
        .notPrivate("article") { it.meta.id }
    // Folders: worked out once per change. Private items count only while the lock is open.
    val folderRecords by FolderShelf.all.collectAsState()
    val unlocked by PrivateLock.unlocked.collectAsState()
    val articleFolders = remember(present, folderRecords, hiddenMarks, unlocked) { app.folderView(false, present, folderRecords, hiddenMarks, unlocked) }
    val bookFolders = remember(present, folderRecords, hiddenMarks, unlocked) { app.folderView(true, present, folderRecords, hiddenMarks, unlocked) }
    val byId = remember(videos) { videos.associateBy { it.meta.id } }
    // Read aloud: what plays now shows above the tabs, and the queue plays one article after another.
    val listen = remember { ReadAloud.get(ctx) }
    val heard by listen.ui.collectAsState()
    val nowId: String? = heard.docId.takeIf { heard.active && !heard.ended && it.isNotBlank() }
    fun playArticle(id: String) = scope.launch { app.listenFrom(id)?.let { (d, para) -> listen.play(d, para, inQueue = true) } }
    val clipping by app.clipping.collectAsState()
    // New posts from the sites you follow.
    val feedState by app.feeds.state.collectAsState()
    // A post saved from a feed but not read yet stands in under its own id: it is not new any more either.
    // After time away (more new posts than anyone reads), the ones you are most likely to read come first: ranked
    // by what you saved, read and hid from each feed before, and by the words of what you read. No AI.
    var showAllNew by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // The library changes every few seconds while listening (its read time); new posts only care which ids are in
    // it and what was read. So they are worked out again only when that changes, and off the main thread.
    val librarySig = remember(allVideos) { feedSig(allVideos) }
    val feedView by produceState(NewPosts(), feedState, librarySig, showAllNew) {
        val vids = allVideos
        val fs = feedState
        val all = showAllNew
        value = withContext(Dispatchers.Default) {
            val fresh = FeedStore.fresh(fs, vids.mapTo(HashSet()) { it.meta.id.removePrefix(Waiting.PREFIX) })
            val catchingUp = fresh.size > FeedSmarts.CATCH_UP_AT && !all
            val shown = if (!catchingUp) fresh else {
                val past = vids.filter { !it.meta.isBook && it.meta.url.isNotBlank() }
                    .map { FeedSmarts.Past(it.meta.url, it.meta.title, it.done || it.readMs > 120_000L) }
                FeedSmarts.catchUp(fresh, FeedSmarts.tastes(fs, past), FeedSmarts.topics(past))
            }
            NewPosts(fresh, shown, catchingUp)
        }
    }
    val fresh = feedView.fresh
    val catchingUp = feedView.catchingUp
    val shownNew = feedView.shown
    // The app's own scope, so leaving Home does not stop a check half way. The store runs one check at a time.
    LaunchedEffect(Unit) {
        app.appScope.launch {
            runCatching { app.feeds.check() }
            // The feeds that save new posts by themselves: their new posts go in the library to read offline.
            runCatching { SavedImport.saveFeedPosts(app) }
        }
    }

    var addOpen by remember { mutableStateOf(false) }
    /** The Add button, so the add sheets grow out of it. */
    val addOrigin = rememberSheetOrigin()
    var searchOpen by remember { mutableStateOf(false) }
    /** Words search opens with: the last search, after a hold on the search button. */
    var searchStart by remember { mutableStateOf("") }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var actionsMeta by remember { mutableStateOf<ArticleMeta?>(null) }
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var addInitial by remember { mutableStateOf<String?>(null) }
    // A web address you just copied in another app: a dot on Add, and tapping Add fills it in.
    var addPrefill by remember { mutableStateOf<String?>(null) }
    var copiedAt by remember { mutableStateOf<Long?>(null) }
    val windowFocused = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused) {
        if (windowFocused) copiedAt = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { CopiedLink.waiting(ctx) }
    }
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
    // Keyed on the highlights only, not the whole library: listening saves the place every few seconds, and each
    // count asks the other Obsi apps too, which costs battery.
    val highlightKey = remember(videos) { videos.sumOf { a -> a.highlights.sumOf { 31L * it.id.hashCode() + it.text.length } } }
    // Only while Home is on screen: the screen stays built behind other apps, and this asks the other apps.
    val homeOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    // Notes read from the vault catch up when you come back to the app, so their saved audio follows your edits too.
    LaunchedEffect(homeOwner) { homeOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) { app.syncVaultNotes() } }
    val dueCount by androidx.compose.runtime.produceState(0, highlightKey, reviewCards, vocabWords, settings.reviewNewPerDay, settings.reviewMaxPerDay, homeOwner) {
        homeOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                value = ReviewCount.today(app)
                val now = System.currentTimeMillis()
                kotlinx.coroutines.delay((ReviewCards.nextDayStart(now) - now).coerceIn(60_000L, 15 * 60_000L))
            }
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

    val visibleTabs = visibleHomeTabs(settings)
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(visibleTabs.first()) }
    if (tab !in visibleTabs || tab == "review") tab = visibleTabs.first { it != "review" }
    tabRequest?.let { if (it in visibleTabs) tab = it; tabRequest = null }
    val showLibrary = tab == "library" || visibleTabs.size == 1
    val showFeed = false
    val showQueue = tab == "queue"
    val showBooks = tab == "books"
    val books = rememberBooksState()
    // A folder or list found by search opens where it lives: a folder of articles or of books, or Read later.
    fun openList(id: String) {
        page = null
        when {
            id.startsWith("folder:") -> { tabRequest = "library"; lib.openFolder(id.removePrefix("folder:")) }
            id.startsWith("bookfolder:") -> {
                tabRequest = "books"
                books.view.value = "folders"
                books.author.value = null
                books.series.value = null
                books.folder.value = id.removePrefix("bookfolder:")
            }
            else -> {
                val p = app.playlists.get(id) ?: return
                tabRequest = "library"
                if (p.id == WATCH_LATER) lib.openLater() else lib.openFolder(p.title)
            }
        }
    }
    val bookWork by app.bookWork.collectAsState()
    // New books in the folders you added come in once each time the app opens the tab.
    var booksChecked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    // A small "Added to Up next" or "Listening next" with Undo, from anywhere on this screen.
    QueueAddedHost(app.queue, snackbar)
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
            page != null -> page = if (page == "feed") "feeds" else null
            else -> lib.back()
        }
    }
    // Feeds: the followed feed open on its own page.
    var feedUrl by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    // The one followed feed's posts, newest first, as its page lists them.
    val feedPosts = remember(feedState, feedUrl, page) {
        if (page != "feed") emptyList()
        else feedState.feeds.firstOrNull { it.url == feedUrl }?.let { f -> f.items.sortedByDescending { it.published }.map { FreshItem(it, f) } }.orEmpty()
    }
    // A hardware keyboard walks the feed lists: J and K move a soft fill, S saves, X hides, Enter reads.
    var keyIdx by remember { mutableStateOf(-1) }
    val keyList: List<FreshItem> = when (page) { "feeds" -> shownNew; "feed" -> feedPosts; else -> emptyList() }
    OnChanged("$page|$feedUrl|$tab") { keyIdx = -1 }
    var keysHelp by remember { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Every tab, page and folder keeps its own place: going to Books and back to Library lands where you were,
    // not at the top. A search always starts at the top and is not remembered.
    val place = homePlaceKey(tab, if (page == "feed") "feed:$feedUrl" else page, lib.view.value, lib.group.value, lib.path.value, books.view.value, books.folder.value, books.author.value, books.series.value)
    val places = androidx.compose.runtime.saveable.rememberSaveable { HashMap<String, Long>() }
    val placeRestored = remember { booleanArrayOf(false) }
    LaunchedEffect(place, query.isBlank()) {
        // The first run after Home comes back (from the reader) keeps the place the list saved for itself.
        if (placeRestored[0]) {
            val at = if (query.isBlank()) places[place] ?: 0L else 0L
            listState.scrollToItem(HomePlaces.index(at), HomePlaces.offset(at))
        }
        placeRestored[0] = true
        if (query.isNotBlank()) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { HomePlaces.pack(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) }
            .collect { places[place] = it }
    }
    // A new search starts at the top, where the search box is, not wherever the list was scrolled to.
    OnChanged(query) { if (query.isNotBlank()) listState.scrollToItem(0) }
    var refreshing by remember { mutableStateOf(false) }
    val still = reduceMotion()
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
    // Feeds: the followed feed open on its own page, and the post or feed whose actions are open.
    var postFor by remember { mutableStateOf<Pair<FreshItem, Boolean>?>(null) }
    var followedFor by remember { mutableStateOf<String?>(null) }
    /** Shows [said] with Undo. [undo] runs only when Undo is tapped. */
    fun offerUndo(said: String, undo: () -> Unit) = scope.undoNotice(snackbar, said, undo)
    // Hiding a new post, by a swipe, its cross or its sheet: Undo shows it again.
    fun hidePost(link: String) {
        app.feeds.hide(link)
        offerUndo("Post hidden") { app.feeds.unhide(link) }
    }
    // Muting from a post's hold sheet: says how many new posts it took away, with Undo.
    var mutesOpen by remember { mutableStateOf(false) }
    fun mutePosts(raw: String) {
        val m = FeedSmarts.cleanMute(raw) ?: return
        val n = FeedSmarts.muteCount(m, fresh)
        if (!app.feeds.mute(m)) { app.say("Already muted."); return }
        val hid = when (n) { 0 -> ""; 1 -> ". 1 post hidden"; else -> ". $n posts hidden" }
        offerUndo("Muted ${FeedSmarts.muteLabel(m)}$hid") { app.feeds.unmute(m) }
    }
    // Taking one out of Up next, by a swipe or its menu: Undo puts back only that one, where it was.
    fun removeQueued(id: String) {
        val at = app.queue.ids.value.indexOf(id)
        if (at < 0) return
        app.queue.remove(id)
        offerUndo("Removed from Up next") {
            val playing = listen.ui.value.let { u -> u.docId.takeIf { u.active && !u.ended && it.isNotBlank() } }
            app.queue.replace(QueueBack.putBack(app.queue.ids.value, listOf(at to id), playing))
        }
    }
    fun unfollow(url: String) {
        app.feeds.unfollow(url)?.let { was -> offerUndo("Stopped following ${was.title}") { app.feeds.restore(was) } }
        if (page == "feed" && feedUrl == url) page = "feeds"
    }
    // Every way of marking a video lands here, so each one can be undone the same way.
    // Finishing can take it off lists like Read later and out of Up next: Undo puts it back there too.
    fun setDoneWithUndo(ids: Set<String>, done: Boolean) {
        val shown = ids.filter { it in byId }
        val undo = app.setDoneWithUndo(shown, done) ?: return
        val n = shown.size
        offerUndo(if (n > 1) (if (done) "Marked $n as done" else "Marked $n as not done") else if (done) "Marked as done" else "Marked as not done", undo)
    }
    fun toggleDone(id: String) {
        val was = byId[id]?.done ?: return
        setDoneWithUndo(setOf(id), !was)
    }
    // A hold on a library row: a menu out of that row (VideoHoldMenu). One row's menu at a time.
    var holdId by remember { mutableStateOf<String?>(null) }
    var holdOpen by remember { mutableStateOf(false) }
    var actionsStep by remember { mutableStateOf<String?>(null) }
    // The same item can be in two lists at once (Pick up and the library), so the key carries the list too.
    // A hold on a book or library item opens its full sheet at once, the same as ⋮: the small menu in front of it
    // only added a step, and its closing could eat the first tap on the sheet. Feed posts keep their menu.
    val holdAt: (String, String) -> Unit = { list, id ->
        val v = byId[id]
        if (v != null) {
            actionsStep = null
            if (v.meta.isBook) books.bookFor.value = id else { actionsInPlaylist = false; actionsFor = id }
        } else { holdId = list + ":" + id; holdOpen = true }
    }
    fun holdIn(list: String): (String) -> Unit = { holdAt(list, it) }
    val holdMenu: @Composable (String, String) -> Unit = { list, id ->
        if (holdId == list + ":" + id) VideoHoldMenu(
            id, holdOpen, onDismiss = { holdOpen = false }, onOpen = onOpen,
            onSheet = { step ->
                actionsStep = step
                if (byId[id]?.meta?.isBook == true) books.bookFor.value = id else { actionsInPlaylist = false; actionsFor = id }
            },
            onSelect = if (byId[id]?.meta?.isBook == true) ({ books.picked.value = setOf(id) }) else if (showLibrary) ({ lib.startPicking(id) }) else null,
            onToggleDone = { toggleDone(it) },
        )
    }
    // A hold on a feed post: the same menu as a library row, out of the row. More… opens the post's sheet.
    val postMenu: @Composable (String, FreshItem, Boolean) -> Unit = { list, f, isNew ->
        if (holdId == list + ":" + f.item.link) FeedPostHoldMenu(
            f, holdOpen, onDismiss = { holdOpen = false }, onOpen = { openFeedItem(f.item.link) },
            onHide = if (isNew) ({ hidePost(f.item.link) }) else null,
            onMore = { postFor = f to isNew },
        )
    }
    fun togglePin(id: String) {
        val was = byId[id]?.pinned ?: return
        app.library.edit(id) { it.copy(pinned = !was) }
        offerUndo(if (was) "Unpinned" else "Pinned to the top") { app.library.edit(id) { it.copy(pinned = was) } }
    }
    // The hold on +: the copied link is saved where it is, without the sheet and without opening it.
    fun saveCopiedLink() {
        val link = CopiedLink.take(ctx)
        copiedAt = null
        if (link == null) { Haptics.no(view); scope.launch { snackbar.showSnackbar("No link copied. Copy one, then hold + again.") }; return }
        // A YouTube video or a podcast goes to the Obsi app that plays it, as it does from the sheet.
        if (Links.passOn(ctx, link)) return
        app.appScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            runCatching { app.addLink(link) }
                .onSuccess { (id, isNew) -> snackbar.showSnackbar(if (isNew) "Saved: " + (app.library.get(id)?.meta?.title ?: "the page") else "Already in your library.") }
                .onFailure { if (it is WebReader.Check) nav.openBrowser(link, CHECK_NOTE) else snackbar.showSnackbar(HttpWords.error(it, "Could not read that page.")) }
        }
    }
    // Removing, deleting a list or a tag, and the like: the app's one Undo line (App.kt) shows here, above the tabs.
    val undoSnackbar = LocalUndoSnackbar.current
    // Picking several articles: what the bar at the top does with them.
    var movePicked by remember { mutableStateOf<Set<String>?>(null) }
    var tagPicked by remember { mutableStateOf<Set<String>?>(null) }
    var categoryPicked by remember { mutableStateOf<Set<String>?>(null) }
    var exportPicked by remember { mutableStateOf<Set<String>?>(null) }
    val pickedIds = lib.picked.value
    // Every bulk action says what it did in the one Undo line above the tabs.
    fun bulkNotice(said: String, undo: () -> Unit) { app.undoable.value = ObsiReadApp.Undoable(said, undo) }
    /** Changes each picked article with [step], and offers Undo that puts back what each one was. */
    fun editPicked(ids: Set<String>, said: (Int) -> String, step: (Article) -> Article) {
        val before = ids.mapNotNull { app.library.get(it) }.associateBy { it.meta.id }
        val changing = before.values.filter { step(it) != it }.map { it.meta.id }.toSet()
        if (changing.isEmpty()) return
        app.library.editMany(changing) { step(it) }
        bulkNotice(said(changing.size)) { app.library.editMany(changing) { a -> before[a.meta.id] ?: a } }
    }

    // Pull down, or R on a keyboard: vault folders, updates, feeds and book folders are checked again.
    fun refreshAll() {
        if (refreshing) return
        refreshing = true
        settings.vaultFolders.keys.forEach { app.vaults.refresh(it, force = true) }
        app.updates.check()
        scope.launch {
            // The spinner stays until the feeds and book folders are checked.
            val failedFeeds = async { runCatching { app.feeds.check(0) }.getOrDefault(0) }
            val books = async { runCatching { app.rescanBookFolders() }.getOrNull() }
            val bad = failedFeeds.await()
            app.appScope.launch { runCatching { SavedImport.saveFeedPosts(app) } }
            val b = books.await()
            refreshing = false
            val said = listOfNotNull(
                b?.takeIf { it.added > 0 || it.failed.isNotEmpty() }?.said(),
                when (bad) { 0 -> null; 1 -> "1 feed could not be read."; else -> "$bad feeds could not be read." },
            )
            if (said.isNotEmpty()) snackbar.showSnackbar(said.joinToString(" "))
        }
    }

    /** Brings the row a key moved to into view, a little below the top so the rows before it show too. */
    fun showKeyRow(pos: Int) {
        val prefix = if (page == "feed") "fi" else "fp"
        val target = keyList.getOrNull(pos) ?: return
        val info = listState.layoutInfo
        val vis = info.visibleItemsInfo
        val hit = vis.firstOrNull { it.key == prefix + target.item.link }
        if (hit != null && hit.offset >= info.viewportStartOffset && hit.offset + hit.size <= info.viewportEndOffset) return
        // The rows of the list are one after another, so any one on screen says where the rest are.
        val anchor = vis.firstOrNull { (it.key as? String)?.startsWith(prefix) == true } ?: return
        val anchorPos = keyList.indexOfFirst { prefix + it.item.link == anchor.key }
        if (anchorPos < 0) return
        val index = (anchor.index - anchorPos + pos - 2).coerceAtLeast(0)
        scope.launch { if (still) listState.scrollToItem(index) else listState.animateScrollToItem(index) }
    }
    /** A key on a hardware keyboard, on Home. True when it did something here. */
    fun homeKey(key: ListKey): Boolean {
        // The last row was hidden or saved away: the fill stays on what is now the last.
        if (keyIdx > keyList.lastIndex) keyIdx = keyList.lastIndex
        val at = keyList.getOrNull(keyIdx)
        when (key) {
            ListKey.Down, ListKey.Up -> {
                if (keyList.isEmpty()) return false
                keyIdx = when {
                    keyIdx !in keyList.indices -> 0
                    key == ListKey.Down -> (keyIdx + 1).coerceAtMost(keyList.lastIndex)
                    else -> (keyIdx - 1).coerceAtLeast(0)
                }
                showKeyRow(keyIdx)
            }
            ListKey.Open -> openFeedItem((at ?: return false).item.link)
            ListKey.Save -> saveFeedPost(app, (at ?: return false).item.link)
            // Only new posts hide. The next one takes the place, so X X X clears a run of them.
            ListKey.Hide -> if (page == "feeds" && at != null) hidePost(at.item.link) else return false
            ListKey.Actions -> postFor = (at ?: return false) to (page == "feeds")
            ListKey.Search -> { searchStart = ""; searchOpen = true }
            ListKey.Add -> if (showBooks) books.addOpen.value = true else { addInitial = null; addOpen = true }
            ListKey.Refresh -> refreshAll()
            ListKey.Help -> keysHelp = true
            ListKey.Tab1, ListKey.Tab2, ListKey.Tab3, ListKey.Tab4, ListKey.Tab5 -> {
                val id = visibleTabs.getOrNull(key.ordinal - ListKey.Tab1.ordinal) ?: return false
                if (visibleTabs.size <= 1) return false
                if (id == "review") nav.openReview() else { tab = id; page = null }
            }
        }
        return true
    }
    // Hidden until needed: no button, the keys just work while a hardware keyboard is used, and ? lists them.
    ListShortcutKeys(enabled = !lib.picking.value) { key -> homeKey(key) }

    Box(Modifier.fillMaxSize()) {
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { refreshAll() },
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
        // Worked out again only when the library changes, not on every redraw of the screen. Books live in their own tab.
        val libraryVideos = remember(videos) { videos.filter { it.playlistId.isEmpty() && !it.meta.isBook } }
        val bookList = remember(videos) { videos.filter { it.meta.isBook } }
        // What is playing now is in the bar at the bottom already.
        val resumeAll = remember(libraryVideos, nowId) {
            libraryVideos.filter { !it.done && it.positionSec > 5 && it.resumeSec > 0.0 && it.meta.id != nowId }.sortedByDescending { maxOf(it.playedAt, it.updatedAt) }
        }
        val pinned = remember(libraryVideos) { libraryVideos.filter { it.pinned } }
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
                        // Double tap the page's name: back to the top of the list.
                        Modifier.weight(1f).doubleTapTo("Scroll to the top") { scope.launch { listState.glideToTop(still) } },
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                        maxLines = 1,
                    )
                    // Small round buttons, like Apple's. Search sits by the tabs when there are tabs.
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(end = 12.dp)) {
                        // Several shared links being saved: the ring on Add fills as each one is in.
                        val batch by LinkBatch.progress.collectAsState()
                        Box(Modifier.sheetOrigin(addOrigin)) {
                            if (showBooks) RoundButton(Icons.Rounded.Add, "Add books", progress = batch?.fraction, ring = batch != null) { books.addOpen.value = true }
                            // Hold +: save the copied link without opening it. It shows in the list while it is read.
                            else RoundButton(
                                Icons.Rounded.Add, if (copiedAt != null) "Add the link you copied" else "Add a page",
                                progress = batch?.fraction, ring = batch != null, badge = copiedAt != null && batch == null,
                                onLongClick = { saveCopiedLink() }, onLongClickLabel = "Save the copied link",
                            ) {
                                addInitial = null
                                addPrefill = if (copiedAt != null) CopiedLink.take(ctx) else null
                                copiedAt = null
                                addOpen = true
                            }
                        }
                        if (visibleTabs.size <= 1) RoundButton(Icons.Rounded.Search, "Search everything", onLongClick = { searchStart = settings.recentSearches.firstOrNull().orEmpty(); searchOpen = true }, onLongClickLabel = "Search again") { searchStart = ""; searchOpen = true }
                        // A ring while an update downloads, a dot when one is out or ready to install. Otherwise a ring
                        // while a long job runs, like linking past items: the update ring wins. The update sheet grows out of it.
                        val mark = rememberUpdateMark()
                        val jobsMark = rememberJobsMark()
                        val jobRing = !mark.ring && jobsMark.ring
                        Box(Modifier.sheetOrigin(UpdateSheetOrigin)) {
                            RoundButton(
                                Icons.Rounded.Settings, if (jobRing) "Settings. ${jobsMark.said}" else "Settings",
                                progress = if (jobRing) jobsMark.progress else mark.progress, ring = mark.ring || jobsMark.ring,
                                badge = mark.badge, onClick = onSettings,
                            )
                        }
                    }
                }
            }

            val searching = query.isNotBlank()
            val browsing = showLibrary && !lib.deep && !searching && page == null
            val onMoreVideo: (String) -> Unit = { actionsInPlaylist = false; actionsFor = it }
            val rowPad = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)

            // First the thing you most likely came back for, like the Books tab: what you are reading, one thumb away.
            if (browsing && resumeAll.isNotEmpty()) {
                item("resume-label") { SectionHeader("Reading now", resumeAll.size, limit = 3) { page = "resume" } }
                // The same row as every list here, with a ring for how far you are.
                // Swipe like the library's rows: right for done, left to pin.
                items(resumeAll.take(3), key = { "r" + it.meta.id }) { v ->
                    Box {
                        SwipeDone(v.done, { toggleDone(v.meta.id) }, v.pinned, { togglePin(v.meta.id) }) {
                            VideoRow(v, onMoreVideo, onLongPress = holdIn("r"), progress = readFraction(v)) { onOpen(v.meta.id) }
                        }
                        holdMenu("r", v.meta.id)
                    }
                }
            }
            // A few old highlights a day from what you finished. Only there on days it has one.
            if (browsing) item("again") {
                AgainCard(
                    onOpen = { id, h -> app.pendingSeek.value = id to h.startSec; onOpen(id) },
                    onAnswered = { said, undo -> offerUndo(said, undo) },
                )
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
                onRemove = { removeQueued(it) },
                onPlayNext = { app.queue.playNext(it) },
                onMore = { actionsInPlaylist = false; actionsFor = it },
                onMove = { id, before ->
                    val q = app.queue.ids.value
                    app.queue.move(id, if (before == null) Int.MAX_VALUE else q.indexOf(before).coerceAtLeast(0))
                },
            )

            if (showBooks) booksTab(bookList, books, bookWork, query, onOpen, bookFolders, onHold = holdAt, holdMenu = holdMenu)

            // The card above already shows this video, so it is not repeated here.
            val pinnedRow = pinned.filter { it.meta.id != resumeAll.firstOrNull()?.meta?.id }
            if (browsing && pinnedRow.isNotEmpty()) {
                item("pinned-label") { SectionHeader("Pinned", pinned.size, limit = 3) { page = "pinned" } }
                items(pinnedRow.take(3), key = { "pn" + it.meta.id }) { v ->
                    Box {
                        SwipeDone(v.done, { toggleDone(v.meta.id) }, v.pinned, { togglePin(v.meta.id) }) { VideoRow(v, onMoreVideo, onLongPress = holdIn("pn")) { onOpen(v.meta.id) } }
                        holdMenu("pn", v.meta.id)
                    }
                }
            }
            if (browsing && fresh.isNotEmpty()) {
                item("feed-label") { SectionHeader("New from your feeds", fresh.size, always = true, limit = 3) { page = "feeds" } }
                items(shownNew.take(3), key = { "fd" + it.item.link }) { f ->
                    Box {
                        FeedRow(f, { openFeedItem(f.item.link) }, { hidePost(f.item.link) }, loading = f.item.link in feedLoading, onHold = { holdAt("fd", f.item.link) })
                        postMenu("fd", f, true)
                    }
                }
            } else if (browsing && feedState.feeds.isNotEmpty()) {
                // Nothing new, but the feeds you follow are still one tap away, to read old posts or stop one.
                item("feed-quiet") {
                    GroupRow(Icons.Rounded.RssFeed, "Feeds", "${feedState.feeds.size} followed · nothing new") { page = "feeds" }
                }
            }
            if (showLibrary && page == "feed") {
                // One followed feed: every post it has, newest first. A tap reads it; a hold saves, shares or opens it.
                val feed = feedState.feeds.firstOrNull { it.url == feedUrl }
                item("page-head") { BackRow(feed?.title?.ifBlank { feed.url } ?: "Feed", { page = "feeds" }, feed?.let { followedLine(it) }?.ifBlank { null }) }
                if (feed == null || feed.items.isEmpty()) item("feed-none") {
                    Text(if (feed == null) "You no longer follow this feed." else "No posts yet. Pull down to check again.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (feed != null) items(feedPosts, key = { "fi" + it.item.link }) { f ->
                    val post = f.item
                    Box {
                        FeedRow(f, { openFeedItem(post.link) }, null, loading = post.link in feedLoading, onHold = { holdAt("fi", post.link) },
                            selected = keyList.getOrNull(keyIdx)?.item?.link == post.link)
                        postMenu("fi", f, false)
                    }
                }
            } else if (showLibrary && page != null) {
                val pageTitle = when (page) { "feeds" -> "Feeds"; "resume" -> "Reading now"; else -> "Pinned" }
                val pageCount = when (page) { "feeds" -> fresh.size; "resume" -> resumeAll.size; else -> pinned.size }
                if (page == "feeds") item("page-head") {
                    val feedsLine = when {
                        pageCount == 0 -> "Nothing new"
                        catchingUp -> "$pageCount new · best ${shownNew.size} first"
                        else -> "$pageCount new"
                    }
                    SheetHeader(pageTitle, feedsLine, onBack = { page = null }, modifier = Modifier.padding(end = 4.dp), trailing = {
                        FeedsMenu(
                            canHide = fresh.isNotEmpty(),
                            onHideAll = {
                                val before = app.feeds.hideAll()
                                offerUndo("Hid every post") { app.feeds.unhideAll(before) }
                            },
                            onImport = { importOpml.launch(arrayOf("text/x-opml", "text/xml", "application/xml", "application/octet-stream", "text/plain")) },
                            muted = feedState.mutes.size,
                            onMutes = { mutesOpen = true },
                        )
                    })
                } else item("page-head") { BackRow(pageTitle, { page = null }, "$pageCount") }
                if (page == "feeds") {
                    item("feeds-hint") {
                        Text("To follow a site, tap + and paste its address, then tap Follow.", Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(feedState.feeds, key = { "fl" + it.url }) { f ->
                        FollowedRow(f, onOpen = { feedUrl = f.url; page = "feed" }, onHold = { followedFor = f.url }, onUnfollow = { unfollow(f.url) })
                    }
                    if (fresh.isNotEmpty()) item("feeds-new") {
                        SectionHeader(if (catchingUp) "Best of what is new" else "New posts", fresh.size, limit = Int.MAX_VALUE) {}
                    }
                    items(shownNew, key = { "fp" + it.item.link }) { f ->
                        Box {
                            FeedRow(f, { openFeedItem(f.item.link) }, { hidePost(f.item.link) }, loading = f.item.link in feedLoading, onHold = { holdAt("fp", f.item.link) },
                                selected = keyList.getOrNull(keyIdx)?.item?.link == f.item.link)
                            postMenu("fp", f, true)
                        }
                    }
                    // After the best few: every post, or the rest put away in one go (with Undo).
                    if (catchingUp) item("feeds-rest") {
                        val rest = fresh.size - shownNew.size
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.TextButton(onClick = { showAllNew = true }) { Text("Show all ${fresh.size}") }
                            androidx.compose.material3.TextButton(onClick = {
                                val before = app.feeds.hideAllBut(shownNew.mapTo(HashSet()) { it.item.link })
                                offerUndo(if (rest == 1) "Hid 1 post" else "Hid $rest posts") { app.feeds.unhideAll(before) }
                            }) { Text(if (rest == 1) "Hide the other 1" else "Hide the other $rest") }
                        }
                    }
                } else {
                    val list = (if (page == "resume") resumeAll else pinned).filter { it.matchesQuery(query) }
                    if (list.isEmpty()) item("page-none") {
                        val why = when {
                            query.isNotBlank() -> "Nothing here matches."
                            page == "resume" -> "Nothing half read. What you start reading shows here."
                            else -> "Nothing is pinned. Swipe an item left to pin it, or tap its ⋮ and More."
                        }
                        Text(why, Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(list, key = { "pg" + it.meta.id }) { v -> Box { VideoRow(v, onMoreVideo, onLongPress = holdIn("pg"), progress = if (page == "resume") readFraction(v) else null) { onOpen(v.meta.id) }; holdMenu("pg", v.meta.id) } }
                }
            }

            // More: what you saved and how your week went. Review has its own tab, so it is not repeated.
            val savedCount = videos.sumOf { v -> v.highlights.count { it.text.isNotBlank() || it.note.isNotBlank() } }
            if (browsing) item("more") {
                Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 16.dp)) {
                    Text("More", Modifier.padding(start = 16.dp, bottom = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (savedCount > 0) ListRow("Highlights", icon = Icons.Rounded.BorderColor, value = glanceCount(savedCount), onClick = nav.openHighlights)
                    // What AI made (deep analyses), next to what you highlighted. Only once there is one.
                    AnalysesHomeRow()
                    StatsRow(nav.openStats)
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
                        articles = libraryVideos, everything = videos, folders = articleFolders,
                        later = playlists.firstOrNull { it.id == WATCH_LATER }?.videoIds.orEmpty().distinct().mapNotNull { byId[it] },
                        query = query, layout = settings.libraryLayout,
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
                    onHold = holdAt,
                    holdMenu = holdMenu,
                )
            }
        }
        }

        lib.newFolderIn.value?.let { inside ->
            NewFolderSheet(inside, onDismiss = { lib.newFolderIn.value = null }) { name ->
                // A name a folder here has already is that folder: two folders never share a name.
                if (app.articleFolders.create(inside, name).isNotEmpty()) lib.openFolder(inside)
            }
        }
        lib.folderFor.value?.let { path -> LibraryFolderSheet(path, lib, articleFolders, onDismiss = { lib.folderFor.value = null }) }
        lib.tagFor.value?.let { tag -> TagOptionsSheet(tag, lib, onDismiss = { lib.tagFor.value = null }) }
        lib.groupFor.value?.let { (view, name) -> GroupOptionsSheet(view, name, lib, onDismiss = { lib.groupFor.value = null }) }
        movePicked?.let { ids ->
            FolderPickSheet(
                if (ids.size == 1) "Move to a folder" else "Move ${ids.size} to a folder",
                articleFolders.paths,
                now = ids.map { articleFolders.folderOf(it) }.distinct().singleOrNull(),
                onDismiss = { movePicked = null },
                onPick = { to ->
                    val before = ids.associateWith { id -> app.library.get(id)?.meta?.shelf.orEmpty() }
                    app.articleFolders.moveItems(ids, to)
                    lib.stopPicking()
                    val where = FolderTree.name(to).ifEmpty { "Library" }
                    app.undoable.value = ObsiReadApp.Undoable(if (ids.size == 1) "Moved to $where" else "Moved ${ids.size} to $where") {
                        app.library.editMany(before.keys) { a -> a.copy(meta = a.meta.copy(shelf = before[a.meta.id] ?: a.meta.shelf)) }
                    }
                },
                newIn = lib.path.value,
                usualKey = Usual.FOLDER,
            )
        }
        // Add one tag to every picked article, or set one category for all: type a new one or pick one you use.
        tagPicked?.let { ids ->
            val known = remember(videos) { videos.flatMap { it.tags }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() } }
            QuickPick(
                if (ids.size == 1) "Add a tag" else "Add a tag to ${ids.size}", known.map { PickItem(it, "#$it") }, null,
                onPick = { p ->
                    val t = p.id.trim().removePrefix("#").replace(' ', '-')
                    tagPicked = null
                    if (t.isNotEmpty()) {
                        editPicked(ids, { n -> BulkWords.tagged(n, t) }) { a -> if (a.tags.any { it.equals(t, true) }) a else a.copy(tags = a.tags + t) }
                        lib.stopPicking()
                    }
                },
                onDismiss = { tagPicked = null },
                placeholder = "Find or type a tag", allowTyped = true, typedTitle = { "New tag #$it" },
            )
        }
        categoryPicked?.let { ids ->
            val known = remember(videos) { videos.map { it.category }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() } }
            QuickPick(
                if (ids.size == 1) "Set the category" else "Set the category of ${ids.size}", known.map { PickItem(it, it) }, null,
                onPick = { p ->
                    val c = p.id.trim()
                    categoryPicked = null
                    editPicked(ids, { n -> BulkWords.category(n, c) }) { it.copy(category = c) }
                    lib.stopPicking()
                },
                onDismiss = { categoryPicked = null },
                placeholder = "Find or type a category", allowTyped = true, typedTitle = { "New category \"$it\"" },
            )
        }
        exportPicked?.let { ids ->
            val chosen = ids.mapNotNull { byId[it] }.filter { it.highlights.isNotEmpty() }
            ExportSheet(
                "Export highlights",
                listOf(ExportChoice("picked", "${chosen.size} picked", "Highlights", count = chosen.sumOf { it.highlights.size }, highlights = { chosen.map { app.exportSource(it) } })),
                onDismiss = { exportPicked = null; lib.stopPicking() },
            )
        }

        if (searchOpen) LibrarySearchSheet(
            startWith = searchStart,
            onDismiss = { searchOpen = false; searchStart = "" },
            onOpenPlaylist = { id -> query = ""; openList(id) },
        )

        androidx.compose.runtime.CompositionLocalProvider(LocalSheetOrigin provides addOrigin) {
            if (addOpen) AddSheet(
                initial = addInitial,
                prefill = addPrefill,
                onDismiss = { addOpen = false; addInitial = null; addPrefill = null },
            )

            if (books.addOpen.value) AddBooksSheet(
                onDismiss = { books.addOpen.value = false },
                onMessage = { m -> scope.launch { snackbar.showSnackbar(m) } },
            )
        }
        books.bookFor.value?.let { id -> BookSheet(id, onOpen = onOpen, onDismiss = { books.bookFor.value = null; actionsStep = null }, onSelect = { books.picked.value = setOf(id) }, startStep = actionsStep) }
        if (showBooks) BooksOverlays(books, remember(videos) { videos.filter { it.meta.isBook } }, query, snackbar, bookFolders)

        // Held in the Library: the sheet's first row starts picking several, with this one picked.
        postFor?.let { (f, isNew) ->
            FeedPostSheet(
                f, onDismiss = { postFor = null }, onOpen = { openFeedItem(f.item.link) },
                onHide = if (isNew) ({ hidePost(f.item.link) }) else null,
                onMute = { m -> mutePosts(m) },
                muteCount = { m -> FeedSmarts.muteCount(m, fresh) },
            )
        }
        if (mutesOpen) {
            // Counted against the new posts as they would be with nothing muted, so each mute says what it keeps away.
            val unmuted = remember(feedState, allVideos) {
                FeedStore.fresh(feedState.copy(mutes = emptyList()), allVideos.mapTo(HashSet()) { it.meta.id.removePrefix(Waiting.PREFIX) })
            }
            MutesSheet(
                feedState.mutes, onDismiss = { mutesOpen = false },
                onUnmute = { m ->
                    app.feeds.unmute(m)
                    offerUndo("Unmuted ${FeedSmarts.muteLabel(m)}") { app.feeds.mute(m) }
                },
                onMute = { m -> mutePosts(m) },
                muteCount = { m -> FeedSmarts.muteCount(m, unmuted) },
            )
        }
        if (keysHelp) StatsSheet("Keyboard shortcuts", ListShortcuts.help, onDismiss = { keysHelp = false })
        followedFor?.let { url ->
            feedState.feeds.firstOrNull { it.url == url }?.let { feed ->
                FollowedSheet(
                    feed, onDismiss = { followedFor = null }, onOpen = { feedUrl = url; page = "feed" }, onUnfollow = { unfollow(url) },
                    onAutoSave = { on ->
                        app.feeds.setAutoSave(url, on)
                        if (on) app.appScope.launch {
                            val saved = runCatching { SavedImport.saveFeedPosts(app) }.getOrDefault(0)
                            app.say(when (saved) { 0 -> "New posts are saved as they come."; 1 -> "Saved 1 new post. New ones are saved as they come."; else -> "Saved $saved new posts. New ones are saved as they come." })
                        }
                    },
                )
            } ?: LaunchedEffect(url) { followedFor = null }
        }
        actionsFor?.let { id ->
            VideoActionsSheet(
                id, inPlaylist = actionsInPlaylist, pending = actionsMeta, onDismiss = { actionsFor = null; actionsStep = null },
                onSelect = if (showLibrary) ({ lib.startPicking(id) }) else null,
                startStep = actionsStep,
            )
        }

        StatusBarScrim()
        // Picking several articles in the Library: the bar slides down over the page's name.
        SelectBar(
            picking = showLibrary && lib.picking.value,
            count = pickedIds.size,
            onCancel = { lib.stopPicking() },
            actions = run {
                val picked = pickedIds.mapNotNull { byId[it] }
                BulkActions(
                    done = { setDoneWithUndo(pickedIds, true); lib.stopPicking() },
                    // The Up next icon unrolls Listen next and Add to Up next, in the order picked; a small notice says so, with Undo.
                    playNext = { app.queue.playNext(BulkRules.inPickedOrder(pickedIds.toList())); lib.stopPicking() },
                    addToQueue = { app.queue.addToEnd(BulkRules.inPickedOrder(pickedIds.toList())); lib.stopPicking() },
                    move = { if (pickedIds.isNotEmpty()) movePicked = pickedIds },
                    later = {
                        val ids = pickedIds.filter { id -> app.playlists.get(WATCH_LATER)?.videoIds?.contains(id) != true }
                        if (ids.isNotEmpty()) {
                            app.playlists.watchLater()
                            ids.forEach { app.playlists.addVideo(WATCH_LATER, it) }
                            bulkNotice(BulkWords.later(ids.size, "Read later")) { ids.forEach { app.playlists.removeVideo(WATCH_LATER, it) } }
                        }
                        lib.stopPicking()
                    },
                    laterLabel = "Read later",
                    notDone = if (BulkRules.offerOff(picked) { it.done }) ({ setDoneWithUndo(pickedIds, false); lib.stopPicking() }) else null,
                    pin = if (BulkRules.offerOn(picked) { it.pinned }) ({ editPicked(pickedIds, BulkWords::pinned) { it.copy(pinned = true) }; lib.stopPicking() }) else null,
                    unpin = if (BulkRules.offerOff(picked) { it.pinned }) ({ editPicked(pickedIds, BulkWords::unpinned) { it.copy(pinned = false) }; lib.stopPicking() }) else null,
                    tag = { if (pickedIds.isNotEmpty()) tagPicked = pickedIds },
                    category = { if (pickedIds.isNotEmpty()) categoryPicked = pickedIds },
                    export = if (picked.any { it.highlights.isNotEmpty() }) ({ exportPicked = pickedIds }) else null,
                    // Audio to listen with no internet, for a voice that needs the internet, like the single menu.
                    download = if (listen.keepVoice("en-US")?.online == true) ({
                        val ids = pickedIds.toList()
                        ids.forEach { id -> scope.launch { app.listenDoc(id)?.let { listen.keep(it) } } }
                        bulkNotice(BulkWords.downloading(ids.size)) { ids.forEach { listen.stopKeep(it) } }
                        lib.stopPicking()
                    }) else null,
                    downloadLabel = "Save audio for offline",
                    makePrivate = {
                        bulkMakePrivate("article", pickedIds) { said, undo -> bulkNotice(said, undo) }
                        lib.stopPicking()
                    },
                    // Private ones show here while Settings › Private is open.
                    makeNotPrivate = if (PrivateLock.revealed.value && pickedIds.any { PrivateMarks.isPrivate("article", it) }) ({
                        bulkMakeNotPrivate("article", pickedIds) { said, undo -> bulkNotice(said, undo) }
                        lib.stopPicking()
                    }) else null,
                    selectAll = { lib.picked.value = lib.shownIds },
                    // Books are not in the Library tab, so everything picked here goes with Undo.
                    remove = { app.removeSoon(pickedIds); lib.stopPicking() },
                    removeLabel = "Remove from ObsiRead",
                ).toSelectActions()
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )
        // The mini player rests on the tab bar, like Apple Music: what plays, then where you can go.
        val tabbed = visibleTabs.size > 1
        HomeDock(
            listen = listen,
            onSearch = { searchStart = ""; searchOpen = true },
            onSearchHold = { searchStart = settings.recentSearches.firstOrNull().orEmpty(); searchOpen = true },
            tabs = if (tabbed) ({
                BottomTabs(
                    visibleTabs, tab.takeIf { it in visibleTabs } ?: visibleTabs.first(), queue.count { it != nowId }, dueCount,
                    // The tab you are on, tapped again: out of an inner page first, then up to the top.
                    onReselect = { id ->
                        if (id == "review") nav.openReview()
                        else if (page != null || (id == "library" && lib.deep)) { page = null; lib.group.value = null; lib.path.value = "" }
                        else scope.launch { listState.glideToTop(still) }
                    },
                ) { id ->
                    if (id == "review") nav.openReview()
                    else if (tab != id) tab = id
                }
            }) else null,
        )
        androidx.compose.material3.SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.systemBars)
                .padding(bottom = (if (nowId != null) 64.dp else 8.dp) + (if (tabbed) 72.dp else 4.dp)),
        ) { ObsiSnackbar(it) }
        androidx.compose.material3.SnackbarHost(
            undoSnackbar,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.systemBars)
                .padding(bottom = (if (nowId != null) 64.dp else 8.dp) + (if (tabbed) 72.dp else 4.dp)),
        ) { ObsiSnackbar(it) }
    }
}

/**
 * One article as a row. A long press runs [onLongPress], which opens its sheet unless the list picks instead.
 * [picked] is null when the list is not picking, else whether this one is picked.
 */
@Composable
internal fun VideoRow(v: Article, onMore: (String) -> Unit, onLongPress: (String) -> Unit = onMore, picked: Boolean? = null, progress: Float? = null, folder: String = "", onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    // Your own reading speed, and how long you usually read of an evening, for the time left.
    val app = LocalApp.current
    val wpm by app.readWpm.collectAsState()
    val evening by app.usualEvening.collectAsState()
    Row(
        Modifier.fillMaxWidth()
            .then(if (picked == true) Modifier.background(selectedFill()) else Modifier)
            .combinedClickable(source, androidx.compose.material3.ripple(), onLongClick = { onLongPress(v.meta.id) }, onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            ArticleThumb(
                model = v.meta,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(104.dp).aspectRatio(16 / 9f).clip(RoundedCornerShape(Radius.thumb)),
                alpha = if (v.done) 0.5f else 1f,
            )
            if (picked != null) PickMark(picked, Modifier.align(Alignment.TopStart).padding(6.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(v.meta.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
            // One quiet line with what matters about it.
            // Most useful first, since a long line is cut at the end: how far and what is left, then highlights,
            // then where it is from. How often it was read and Clipped live in its sheet.
            val facts = RowLines.join(
                // In search and Every article, where it lives, since the folder is not open.
                FolderTree.where(folder).takeIf { it.isNotEmpty() },
                when { Waiting.isWaiting(v) -> Waiting.lineFor(v); v.done -> "Done"; else -> timeLine(v, wpm, evening) },
                RowLines.highlights(v.highlights.size),
                sourceOf(v),
            )
            if (facts.isNotEmpty()) Text(facts, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OfflineBadge(v.meta.id)
        }
        when {
            picked != null -> {}
            progress != null -> ValueRing("", progress, Modifier.padding(end = 12.dp), size = 24.dp, label = "${(progress * 100).toInt()}% read")
            else -> MoreButton { onMore(v.meta.id) }
        }
    }
}

/** How far through an article you are: its place in words out of all of them. */
internal fun readFraction(v: Article): Float {
    val of = if (v.meta.words > 0) v.meta.words.toDouble() else v.meta.durationSec.toDouble()
    return if (of > 0) (v.positionSec / of).toFloat().coerceIn(0f, 1f) else 0f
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
    val source = remember { MutableInteractionSource() }
    Column(
        Modifier.width(168.dp).springPress(source).combinedClickable(source, null, onLongClick = { onMore(v.meta.id) }, onClick = onClick),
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
private fun BottomTabs(ids: List<String>, selected: String, queueCount: Int, reviewCount: Int, onReselect: (String) -> Unit, onSelect: (String) -> Unit) =
    FloatingTabs(
        ids.map { id ->
            val n = if (id == "review") reviewCount else 0
            TabItem(id, HomeTabs.getValue(id), tabIcon(id), n.takeIf { it > 0 }?.toString())
        },
        selected, onSelect, onReselect = onReselect,
    )

private fun tabIcon(id: String) = when (id) {
    "review" -> Icons.Rounded.Style
    "queue" -> Icons.AutoMirrored.Rounded.PlaylistPlay
    "books" -> Icons.AutoMirrored.Rounded.MenuBook
    else -> Icons.Rounded.AutoStories
}

/** A section title with a See all button that opens that section on its own page. */
@Composable
private fun SectionHeader(title: String, count: Int, always: Boolean = false, limit: Int = 2, onSeeAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        // A row already shows two. See all earns its place only when there is more to see.
        if (always || count > limit) TextButton(onClick = onSeeAll) { Text("See all $count", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else Spacer(Modifier.height(48.dp))
    }
}

/**
 * The line under an article's title: how far you are or how long it is, then its site (or who wrote it), since
 * a long line is cut at the end. "40% · 7 min left · nytimes.com". How many times you read it is in its sheet.
 */
internal fun byLine(v: Article): String {
    // A link shared with no internet says so, quietly, until its page is read.
    if (Waiting.isWaiting(v)) return RowLines.join(Waiting.lineFor(v), sourceOf(v))
    return RowLines.join(timeLine(v), sourceOf(v))
}

/** The site or author an article is from; null when neither is known. */
internal fun sourceOf(v: Article): String? = v.meta.siteName.ifBlank { v.meta.author }.ifBlank { null }

/**
 * "8 min" before you start, "34% · 5 min left" on the way; null when done or the length is unknown. Minutes go by
 * [wpm], your own reading speed. With [evening] (how long you usually read of an evening) and what is left fitting
 * in it: "34% · 25 min left · Finish tonight".
 */
internal fun timeLine(v: Article, wpm: Int = ReadHabit.FALLBACK_WPM, evening: Long? = null, now: Long = System.currentTimeMillis()): String? {
    val p = v.progress()
    return when {
        v.done || v.meta.words <= 0 -> null
        v.reading() && p >= 0.01f -> {
            val left = ReadHabit.minutes(((1f - p) * v.meta.words).toInt(), wpm)
            RowLines.join("${(p * 100).toInt()}%", minutesLabel(left.coerceAtLeast(1)) + " left", "Finish tonight".takeIf { ReadHabit.finishTonight(left, evening, now) })
        }
        else -> minutesLabel(ReadHabit.minutes(v.meta.words, wpm))
    }
}

/**
 * Which list Home is showing, so each one keeps its own scroll place: the tab, an inner page like Feeds,
 * and the folder, list, site, author or series opened inside the tab. Only the open tab's own state counts,
 * so a folder left open in Books does not change Library's place.
 */
internal fun homePlaceKey(
    tab: String, page: String?,
    libView: String, libGroup: String?, libPath: String,
    booksView: String, booksFolder: String, booksAuthor: String?, booksSeries: String?,
): String = when (tab) {
    "books" -> "books|$booksView|$booksFolder|${booksAuthor.orEmpty()}|${booksSeries.orEmpty()}"
    "library" -> "library|${page.orEmpty()}|$libView|${libGroup.orEmpty()}|$libPath"
    else -> tab
}

/** A scroll place packed in one number: the first row shown and how far it is scrolled. */
internal object HomePlaces {
    fun pack(index: Int, offset: Int): Long = (index.toLong() shl 32) or (offset.toLong() and 0xFFFFFFFFL)
    fun index(packed: Long): Int = (packed ushr 32).toInt().coerceAtLeast(0)
    fun offset(packed: Long): Int = packed.toInt().coerceAtLeast(0)
}

/** Home's new posts: all of them, the ones shown (the best first after time away), and whether it is catching up. */
private data class NewPosts(val fresh: List<FreshItem> = emptyList(), val shown: List<FreshItem> = emptyList(), val catchingUp: Boolean = false)

/** What of the library decides new posts: which ids are in it and which were read. Read time alone changes nothing. */
private fun feedSig(all: List<Article>): Int {
    var h = all.size
    for (a in all) {
        h = 31 * h + a.meta.id.hashCode()
        h = 31 * h + a.meta.url.hashCode()
        h = 31 * h + if (a.done || a.readMs > 120_000L) 1 else 0
    }
    return h
}
