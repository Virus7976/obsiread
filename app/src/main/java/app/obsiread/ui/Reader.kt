package app.obsiread.ui

import app.obsiread.data.BookPace
import app.obsiread.data.BookLook
import app.obsiread.data.ChapterEnd
import app.obsi.core.export.AnalyzeMenuItem
import app.obsi.core.export.AnalyzeState
import app.obsi.core.export.rememberAnalyzeState
import app.obsi.core.phone.Haptics
import app.obsi.core.ui.TimePeekAnchor
import app.obsi.core.ui.rememberTimePeek
import app.obsi.core.time.TimeClient
import app.obsi.core.lock.PrivateMarks
import app.obsi.core.ui.HighlightNoteBar
import app.obsi.core.ui.SCREEN_IDLE_MS
import app.obsi.core.data.ReadCounter
import app.obsi.core.data.Epub.LINK as BOOK_LINK
import app.obsi.core.ui.ColourGuideMenuItem
import app.obsi.core.ui.ColourPicker
import app.obsi.core.ai.HighlightContext
import androidx.compose.material.icons.rounded.Hub
import app.obsi.core.data.HighlightColors
import app.obsiread.web.WebReader
import app.obsi.core.speech.ListenDoc
import app.obsi.core.speech.ListenSkip
import app.obsi.core.speech.ReadAloud
import app.obsi.core.ui.TagIdeasRow
import app.obsi.core.data.HttpWords
import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.ui.focus.focusRequester
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import app.obsi.core.ui.DrawerMenu
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.displayCutout
import app.obsi.core.ui.MenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.obsiread.R
import app.obsiread.ObsiReadApp
import app.obsi.core.data.Highlight
import app.obsi.core.data.Highlights
import app.obsiread.data.Article
import app.obsi.core.data.TranscriptDoc
import app.obsi.core.data.ArticleDoc
import app.obsiread.data.Markdown
import app.obsiread.obsidian.NoteBuilder
import app.obsiread.data.Waiting
import app.obsiread.data.WaitingLinks
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Refresh
import kotlinx.coroutines.coroutineScope
import coil3.toBitmap
import coil3.request.allowHardware
import app.obsiread.data.Place
import app.obsiread.data.ReadingFlow
import app.obsiread.data.DocStore
import app.obsiread.doc.Docs
import app.obsi.core.obsidian.Template
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun ReaderScreen(videoId: String, onBack: () -> Unit) {
    val app = LocalApp.current
    val item = app.library.articles.collectAsState().value.firstOrNull { it.meta.id == videoId }
    // Each book and file keeps its own text look (font, size, spacing, margins); articles share one. A book never
    // opened starts from the look you used last. Put in before the page is laid out, so it is laid out once.
    val lookKey = BookLook.keyFor(videoId, item?.meta?.let { it.isBook || it.doc } == true)
    remember(videoId, lookKey) {
        val kept = BookLook.saved(app, lookKey)
        // Taken in like a look from another app: the other Obsi apps keep their own reading font.
        if (kept != null && kept != BookLook.of(app.settings.value)) app.settings.syncStyle { kept.applyTo(it) }
        lookKey
    }
    LaunchedEffect(lookKey) {
        app.settings.state.map { BookLook.of(it) }.distinctUntilChanged().collectLatest { look ->
            delay(600)
            BookLook.save(app, lookKey, look)
        }
    }
    val s by app.settings.state.collectAsState()
    // Time spent reading, for the shared stats, by the article's title.
    val title = item?.meta?.title.orEmpty()
    // A private one counts its time without its title.
    CountTime(item = if (PrivateMarks.isPrivate("article", videoId)) "" else title)
    ReaderTheme(s.readerTheme) { ReaderBody(videoId, onBack) }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ReaderBody(videoId: String, onBack: () -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsState()
    val videos by app.library.articles.collectAsState()
    // Removed from inside the reader (or anywhere): it closes at once, and Undo shows over the screen below.
    val removing by app.removing.collectAsState()
    val video = videos.firstOrNull { it.meta.id == videoId }?.takeIf { videoId !in removing }
    if (video == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val snackbar = remember { SnackbarHostState() }
    // A small "Added to Up next" or "Listening next" from the article's menu, with Undo.
    QueueAddedHost(app.queue, snackbar)
    // A page saved before the app knew check pages: it is the site's "Just a moment…", not the article.
    LaunchedEffect(videoId) {
        if (Regex("^(just a moment|attention required|security check|are you a robot)", RegexOption.IGNORE_CASE).containsMatchIn(video.meta.title.trim())) {
            val r = snackbar.showSnackbar("This is the site's check page, not the article.", actionLabel = "Open it", duration = androidx.compose.material3.SnackbarDuration.Long)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) nav.openBrowser(video.meta.url, CHECK_NOTE)
        }
    }

    var showSave by remember { mutableStateOf(false) }
    // Save and share: every way to get this out, grown from the ⋮ button.
    var sharing by remember { mutableStateOf(false) }
    // ⋮ › Analyze…: only with AI set up. Its name and a ring on ⋮ say when an analysis is ready to review.
    var analyzing by remember { mutableStateOf(false) }
    val analyze = rememberAnalyzeState("read:$videoId", video.meta.title)
    val shareOrigin = rememberSheetOrigin()
    var showHighlights by remember { mutableStateOf(false) }
    var showContents by remember { mutableStateOf(false) }
    var peekUrl by remember { mutableStateOf<String?>(null) }
    var showActions by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var headerHidden by remember { mutableStateOf(false) }
    var topRowHeight by remember { mutableStateOf(0) }
    var reloads by remember(videoId) { mutableIntStateOf(0) }
    var showReading by remember { mutableStateOf(false) }
    // A PDF can also be looked at as pages, as it was made.
    var showPages by remember { mutableStateOf(false) }
    // The parts of a real reader: marks, jump, brightness, look up, translate, speed and paragraph modes.
    var showMarks by remember { mutableStateOf(false) }
    var marksOnNotes by remember { mutableStateOf(false) }
    var showJump by remember { mutableStateOf(false) }
    var showBright by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showVocab by remember { mutableStateOf(false) }
    // Keyboard shortcuts, listed by ? on a real keyboard.
    var showKeys by remember { mutableStateOf(false) }
    // Pinch the page for the text size, with a live preview. The + and - keys flash the same label.
    val pinch = rememberPinchText()
    var sizeFlash by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(sizeFlash) { if (sizeFlash != null) { delay(900); sizeFlash = null } }
    // You moved the page yourself since it opened: only then does reaching the end offer "Done, next".
    var movedSinceOpen by remember(videoId) { mutableStateOf(false) }
    var endOffered by remember(videoId) { mutableStateOf(false) }
    // When you last read this, before this open: a long time away offers a recap.
    val awayFrom = remember(videoId) { video.playedAt }
    // Look up, Translate, Search and Which colour? on picked words, the same in every Obsi reader.
    val textTools = rememberTextTools()
    var speedFrom by remember { mutableStateOf<Int?>(null) }
    var paraFrom by remember { mutableStateOf<Int?>(null) }
    var autoOn by remember { mutableStateOf(false) }
    var backTo by remember(videoId) { mutableStateOf<Float?>(null) }
    // The word a link in the book went to, while Back goes back to where the link was; -1 for none.
    var byLink by remember(videoId) { mutableIntStateOf(-1) }
    var lastMove by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    var pageNow by remember(videoId) { mutableIntStateOf(0) }
    var pageCount by remember(videoId) { mutableIntStateOf(0) }
    var measuring by remember(videoId) { mutableStateOf(false) }
    // True once the page has gone to where you were. Before that it reads as the top, which is not real.
    var settled by remember(videoId) { mutableStateOf(false) }
    ReaderBrightness(settings.readerBrightness)
    // Time and place are kept in memory and written now and then, not on every stop (see Library.editSoon).
    ReadTimer({ lastMove }) { ms ->
        app.library.editSoon(videoId) { it.copy(readMs = it.readMs + ms) }
        // Each sitting, for how long you usually read of an evening ("Finish tonight" on Home).
        app.readSittings.add(ms)
    }
    DisposableEffect(videoId) { onDispose { app.library.flush() } }
    LaunchedEffect(videoId) { if (video.startedAt == 0L) app.library.edit(videoId) { it.copy(startedAt = System.currentTimeMillis()) } }
    // Reading it to the end counts one read. While a big book is laid out the place is not real, so it waits.
    val readCount = remember(videoId) { ReadCounter(fromTop = video.placeWord <= 0) }
    val activity = remember(ctx) {
        var c: android.content.Context = ctx
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        c as? android.app.Activity
    }
    val view = LocalView.current
    // Auto scroll keeps the screen on too: you read without touching it. Otherwise the screen stays on while
    // you read, and may turn off 5 minutes after you last moved the page, so an article left open does not
    // keep a phone on the table lit until its battery is gone.
    LaunchedEffect(settings.keepScreenOn, autoOn) {
        if (autoOn || !settings.keepScreenOn) { view.keepScreenOn = autoOn; return@LaunchedEffect }
        androidx.compose.runtime.snapshotFlow { lastMove }.collectLatest { at ->
            view.keepScreenOn = true
            kotlinx.coroutines.delay((at + SCREEN_IDLE_MS - System.currentTimeMillis()).coerceAtLeast(0L))
            view.keepScreenOn = false
        }
    }
    DisposableEffect(Unit) { onDispose { view.keepScreenOn = false } }

    // The line under the title: who wrote it, where, when, and how long it takes.
    val byline = remember(video.meta) { bylineOf(video.meta) }
    // The article, laid out as one piece of text, built off the main thread.
    val built by produceState<ArticleDoc.Built?>(null, videoId, reloads, byline) {
        value = withContext(Dispatchers.Default) {
            val stamp = app.library.bodyVersion(videoId)
            val first = ArticleDoc.cached(videoId, stamp, video.meta.title, byline, video.meta.image) { app.library.loadBody(videoId) }
            // On the first open the word count the page came with is replaced by the reader's own (below), which
            // can change the minutes in the line under the title. Laid out here with the right line at once, so
            // the page is not laid out a second time a moment after it shows (on a big book, a long wait).
            val n = first?.doc?.words?.size ?: 0
            val fixed = if (n > 0 && n != video.meta.words) bylineOf(video.meta.copy(words = n)) else byline
            if (first == null || fixed == byline) first
            else ArticleDoc.cached(videoId, stamp, video.meta.title, fixed, video.meta.image) { app.library.loadBody(videoId) } ?: first
        }
    }
    val doc = built?.doc
    // Search keeps this text's words as the reader numbers them, so a hit opens at the right word.
    LaunchedEffect(built) {
        val b = built ?: return@LaunchedEffect
        // The word count is the reader's own, so progress and "finished" match what you read. The count the
        // page or file came with is close, not the same.
        val n = b.doc.words.size
        if (n > 0 && n != video.meta.words) app.library.edit(videoId) { it.copy(meta = it.meta.copy(words = n)) }
        withContext(Dispatchers.Default) { if (app.indexStale(videoId)) app.indexWords(videoId, b) }
    }
    // Read off the main thread: it ran on every frame while the page was loading.
    val bodyMissing by produceState(false, videoId, reloads) { value = withContext(Dispatchers.IO) { app.library.bodyVersion(videoId) == null && app.library.loadBody(videoId) == null } }
    val colors = remember(doc, video.highlights) { doc?.let { Highlights.colorByWord(it.words, video.highlights) } }
    val noted = remember(doc, video.highlights) { doc?.let { Highlights.notedRuns(it.words, video.highlights) } }
    val runs = remember(doc, video.highlights) { doc?.let { Highlights.runs(it.words, video.highlights) } }

    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val readerTypeface = remember(settings.readerFont, settings.customFontPath, settings.fontWeight) { readerTypeface(ctx, settings) }
    val liveStyle = ReaderStyle(
        textColor = scheme.onSurface.toArgb(),
        mutedColor = scheme.onSurfaceVariant.toArgb(),
        accent = scheme.primary.toArgb(),
        sizeSp = settings.readerFontSize,
        lineMult = settings.lineHeight,
        typeface = readerTypeface,
        highlightAlpha = if (scheme.background.luminanceApprox() < 0.5f) 0.30f else 0.55f,
        holdSelects = settings.holdSelects,
        maxWidthPx = with(density) { (settings.maxWidth * settings.readerFontSize).dp.roundToPx() },
        highlighterOn = settings.highlighterEnabled,
        paragraphMult = settings.paragraphSpacing,
        letterEm = settings.letterSpacing,
        sidePx = with(density) { settings.sideMargin.dp.roundToPx() },
        // The top bar floats over the text. This room keeps it off the first lines.
        topPx = with(density) { 60.dp.roundToPx() },
        justify = settings.justify,
        hyphenate = settings.hyphenate,
    )
    // A size or spacing stepper tapped a few times lays the book out once, not once per tap. The first look
    // is used at once; a change waits a moment for the next one.
    val style by produceState(liveStyle, liveStyle) { delay(180); value = liveStyle }
    // A picture fills the text column, and no more. From the configuration, so turning the phone redraws at once.
    val screenW = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.roundToPx() }
    val imageWidth = minOf(style.maxWidthPx, screenW - with(density) { 36.dp.roundToPx() })

    // Null for a moment while the saved pictures load, so the page is laid out once with them in.
    // Hidden pictures still load, so turning them back on does not lay the page out from scratch.
    val picturesOn = video.picturesOn(settings)
    val pictures = rememberPicturesReady(built, imageWidth)?.let { if (picturesOn) it else emptyMap() }
    // Pictures on or off for this one only. The button changes at once and says what it did; the pictures
    // near your place change first, the rest as you come to them.
    fun togglePictures() {
        val on = !picturesOn
        app.library.edit(videoId) { it.copy(showPictures = on) }
        val thing = if (video.meta.isBook) "book" else if (video.meta.doc) "file" else "page"
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(if (on) "Pictures on in this $thing" else "Pictures off in this $thing") }
    }

    var tview by remember { mutableStateOf<TranscriptView?>(null) }
    // Pictures still going in after they were turned on or arrived: left and total, for the small bar.
    // Read only inside PicturesRing, so a step redraws the ring and not the whole reader.
    val picturesLeft = remember(videoId) { mutableStateOf(0 to 0) }
    // The picture under a held finger, by its place in the text. Its menu opens on it.
    var heldPicture by remember(videoId) { mutableStateOf<Int?>(null) }
    val imageUrls = remember(built) { built?.images?.toMap().orEmpty() }
    // Listen: the page is read out loud, it keeps going with the screen off, and the spoken word is lit.
    val pageListen = rememberPageListen(videoId, video.meta.title, video.meta.siteName, built)
    val listen = pageListen.engine
    // Only whether something is read aloud: the voice's state changes with every word.
    val listenActive by remember(listen) { listen.ui.map { it.active }.distinctUntilChanged() }.collectAsState(listen.ui.value.active)
    val listenDoc = pageListen.hasDoc
    val hearingThis = pageListen.hearing
    fun listenHere() = pageListen.listenHere()
    // Find in this article.
    var searching by remember(videoId) { mutableStateOf(false) }
    var query by remember(videoId) { mutableStateOf("") }
    var matchCount by remember(videoId) { mutableIntStateOf(0) }
    var matchAt by remember(videoId) { mutableIntStateOf(-1) }
    var showFound by remember(videoId) { mutableStateOf(false) }
    // The last thing looked for, kept after Find closes: a hold on the Find button looks for it again.
    var lastFind by remember { mutableStateOf("") }
    // A footnote shown over the page after its mark was tapped. It grows out of the mark.
    var footnote by remember(videoId) { mutableStateOf<Footnote?>(null) }
    val footOrigin = remember { SheetOrigin() }
    // A picture tapped on the page, full screen: its place in the text and where it was drawn.
    var zoomed by remember(videoId) { mutableStateOf<Pair<Int, android.graphics.RectF>?>(null) }
    // Your highlights from the chapter just finished, on a card over the page.
    var chapterCard by remember(videoId) { mutableStateOf<ChapterEnd.Card?>(null) }
    val thing = if (video.meta.isBook) "book" else if (video.meta.doc) "file" else "page"
    LaunchedEffect(searching) {
        tview?.searching = searching
        // Find moves the page from hit to hit. "Back to" brings you to where you were before it opened.
        if (searching) { backTo = tview?.progress() ?: backTo; byLink = -1 }
        if (!searching) {
            if (query.trim().length >= 2) lastFind = query.trim()
            tview?.clearSearch(); query = ""; matchCount = 0; matchAt = -1; showFound = false
        }
    }
    /** Finds [q] in the whole text on another thread, so typing never waits on a big book. Two letters at least. */
    fun find(q: String) {
        query = q
        val tv = tview
        if (tv == null) { matchCount = 0; matchAt = -1; return }
        tv.search(q) { n -> matchCount = n; matchAt = if (n > 0) 0 else -1 }
    }
    // Find opened by a hold with the last search in it: run it once the bar is up.
    LaunchedEffect(searching) { if (searching && query.trim().length >= 2) find(query) }
    // A search typed while the book was still opening is run again once its text is there.
    LaunchedEffect(measuring, built, tview) { if (!measuring && built != null && tview != null && searching && query.trim().length >= 2) find(query) }
    var editingId by remember(videoId) { mutableStateOf<String?>(null) }
    var noteFocused by remember(videoId) { mutableStateOf(false) }
    // The highlight just made, so its note can open with the keyboard up (Settings > Highlights).
    var justMade by remember(videoId) { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = searching) { searching = false }
    androidx.activity.compose.BackHandler(enabled = editingId != null) { editingId = null }
    LaunchedEffect(editingId) { if (editingId == null) { noteFocused = false; tview?.stopResize() } }
    // Read aloud waits while you type a note, then carries on, as in ObsiTube. Settings > Read aloud > While reading.
    var pausedForNote by remember(videoId) { mutableStateOf(false) }
    LaunchedEffect(noteFocused) {
        if (noteFocused) {
            if (settings.pauseWhileNoting && listen.ui.value.playing) { listen.pause(); pausedForNote = true }
        } else if (pausedForNote) {
            pausedForNote = false
            if (!listen.ui.value.playing) listen.toggle()
        }
    }
    DisposableEffect(Unit) { onDispose { if (pausedForNote && !listen.ui.value.playing) listen.toggle() } }
    // The note bar takes room from the text. Keep the marked words in view above it.
    LaunchedEffect(editingId) {
        val id = editingId ?: return@LaunchedEffect
        val w = video.highlights.firstOrNull { it.id == id }?.w0 ?: return@LaunchedEffect
        repeat(3) {
            delay(380)
            val tv = tview ?: return@LaunchedEffect
            if (w >= 0 && !tv.isComfortable(w)) tv.scrollToWord(w)
        }
    }

    // Where you are. It is saved a moment after you stop scrolling, so the next open starts here.
    var progress by remember(videoId) { mutableStateOf(0f) }
    var atWord by remember(videoId) { mutableIntStateOf(-1) }
    var lookWord by remember(videoId) { mutableIntStateOf(-1) }
    LaunchedEffect(videoId) {
        androidx.compose.runtime.snapshotFlow { if (measuring || !settled) -1f else progress }.collect { f ->
            if (f >= 0f && readCount.at(f.toDouble())) app.library.edit(videoId) { it.copy(reads = it.reads + 1) }
        }
    }
    // Opened at a highlight or a search hit: that is not where you are reading. The place is not saved
    // until you move the page yourself.
    var seekHold by remember(videoId) { mutableStateOf(app.pendingSeek.value?.first == videoId) }
    // Watched in an effect, not read here: the top word changes with every line scrolled, and reading it
    // here laid out the whole reader again each time.
    LaunchedEffect(videoId) {
        androidx.compose.runtime.snapshotFlow { if (measuring || seekHold) -1 else atWord }.collectLatest { w ->
            // While a big book is laid out, the screen says it is at the top. That is never saved.
            if (w < 0) return@collectLatest
            delay(700)
            app.library.editSoon(videoId) { it.copy(positionSec = w.toDouble(), playedAt = System.currentTimeMillis()) }
        }
    }
    // The auto bookmark: where you were really reading. It is shown in Bookmarks.
    // ReadingPlace judges each screen by how long you stayed on it, so looking around never moves it.
    var place by remember(videoId) { mutableStateOf(ReadingPlace(spot = video.readingSpot.takeIf { it >= 0 } ?: video.positionSec.toInt())) }
    val readSpot = place.spot
    fun keepPlace(next: ReadingPlace) {
        val moved = next.spot != place.spot
        place = next
        if (moved && settings.autoBookmark) app.library.editSoon(videoId) { it.copy(readingSpot = next.spot) }
    }
    LaunchedEffect(videoId) {
        androidx.compose.runtime.snapshotFlow { if (measuring || !settings.autoBookmark || seekHold) -1 else atWord }.collectLatest { w ->
            if (w < 0) return@collectLatest
            val at = System.currentTimeMillis()
            delay(1_500) // still scrolling: wait until the page comes to rest
            keepPlace(place.settle(w, at))
        }
    }
    // The voice reading aloud moves it too (the app saves that, even with the screen off).
    LaunchedEffect(video.readingSpot) {
        if (video.readingSpot >= 0 && video.readingSpot != place.spot) place = place.mark(video.readingSpot)
    }
    // Time left goes by your own reading speed in this text once the app has seen enough of it; till then by
    // your speed over everything you read, never a fixed guess.
    val learnedWpm by app.readWpm.collectAsState()
    val wpm = readingWpm(video.readMs, (video.placeWord.coerceAtLeast(0)).coerceAtMost(video.meta.words), learnedWpm)
    // The headings, each with the first word under it, for the side panel.
    val heads = remember(built) { headingsOf(built) }
    // Changes only when the chapter does, so scrolling a line never recomposes the whole reader.
    val hereHead by remember(heads) { derivedStateOf { heads.indexOfLast { it.word <= lookWord } } }
    // A bookmark remembers the first word on the screen, with its chapter and first words as its name.
    fun placeName(w: Int): String {
        val d = doc ?: return ""
        val chapter = heads.lastOrNull { it.word <= w }?.text
        val words = d.plainText(w, (w + 12).coerceAtMost(d.words.lastIndex)).trim()
            .let { t -> if (chapter != null && t.startsWith(chapter)) t.removePrefix(chapter).trim() else t }
            .split(' ').take(9).joinToString(" ")
        return listOfNotNull(chapter, "\u201C$words\u2026\u201D").joinToString(" \u00B7 ")
    }
    fun addBookmark() {
        val d = doc ?: return
        val w = atWord.coerceAtLeast(0)
        val chapter = heads.lastOrNull { it.word <= w }?.text
        val words = d.plainText(w, (w + 12).coerceAtMost(d.words.lastIndex)).trim()
            .let { t -> if (chapter != null && t.startsWith(chapter)) t.removePrefix(chapter).trim() else t }
            .split(' ').take(9).joinToString(" ")
        val label = listOfNotNull(chapter, "\u201C$words\u2026\u201D").joinToString(" \u00B7 ")
        app.library.edit(videoId) { it.copy(bookmarks = it.bookmarks + Bookmark(word = w, label = label)) }
    }
    /** Goes to word [w], with "Back to" where you were. [link]: a link in the book went there, so Back returns. */
    fun goWord(w: Int, link: Boolean = false) {
        val tv = tview ?: return
        seekHold = false
        backTo = tv.progress()
        byLink = if (link) w else -1
        tv.scrollToWord(w)
    }
    /**
     * Offers to join the highlight just made ([madeId]) with the one beside it ([nearId]) into one, keeping both
     * notes and tags. Joined, it says so with Undo, which puts the two back as they were.
     */
    fun offerJoin(madeId: String, nearId: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar("Join with the highlight next to it?", actionLabel = "Join", withDismissAction = true)
            if (r != androidx.compose.material3.SnackbarResult.ActionPerformed) return@launch
            val d = doc ?: return@launch
            val was = app.library.get(videoId)?.highlights.orEmpty().filter { it.id == madeId || it.id == nearId }
            if (was.size < 2) return@launch
            var joined = emptyList<Highlight>()
            app.library.edit(videoId) { cur -> joined = HighlightJoin.join(cur.highlights, d.words, d::plainText, madeId, nearId); cur.copy(highlights = joined) }
            val one = joined.firstOrNull { it.id == madeId || it.id == nearId }
            Haptics.stop(view)
            if (one != null && editingId != null) { editingId = one.id; tview?.let { tv -> tv.post { tv.startResize(one.id, one.w0..one.w1) } } }
            scope.undoNotice(snackbar, "Joined") {
                editingId = null
                app.library.edit(videoId) { cur -> cur.copy(highlights = (cur.highlights.filterNot { h -> was.any { it.id == h.id } } + was).sortedBy { it.w0 }) }
            }
        }
    }
    // The chapter-end card: read on into the next chapter of a book and your highlights from the one you finished
    // show on a small card. Never for a jump, a search hit or the first moment after opening.
    val chapterStarts = remember(heads) { ChapterEnd.chapters(heads.map { it.level to it.word }) }
    LaunchedEffect(videoId, chapterStarts) {
        if (!(video.meta.isBook || video.meta.doc) || chapterStarts.size < 2) return@LaunchedEffect
        var last = -1
        androidx.compose.runtime.snapshotFlow { if (measuring || seekHold || !movedSinceOpen) -1 else lookWord }.collect { w ->
            if (w < 0) { last = -1; return@collect }
            chapterCard?.let { c -> if (ChapterEnd.stale(c, w)) chapterCard = null }
            val range = if (last >= 0) ChapterEnd.finished(chapterStarts, last, w) else null
            last = w
            if (range == null || editingId != null || speedFrom != null || paraFrom != null || searching) return@collect
            val hs = ChapterEnd.highlightsIn(app.library.get(videoId)?.highlights.orEmpty(), range)
            if (hs.isNotEmpty()) chapterCard = ChapterEnd.Card(heads.firstOrNull { it.word == range.first }?.text, hs, w, range)
        }
    }
    /** Goes to the next of [words] after this place, round to the first. [none]: said when there is no other. */
    fun goNextMark(words: List<Int>, none: String) {
        val w = ReadMoves.nextMark(words, atWord)
        if (w == null) { Haptics.no(view); scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(none) }; return }
        goWord(w)
    }
    /** Marks it done and leaves, with Undo in the app's one Undo line on Home. */
    // Finishing can take it off lists like Read later and out of Up next: Undo puts it back in both, where it was.
    // The hold already gave its tick, so there is no second buzz here.
    fun doneAndBack() {
        app.setDoneWithUndo(listOf(videoId), true)?.let { undo -> app.undoable.value = ObsiReadApp.Undoable("Marked as done", undo) }
        onBack()
    }
    // After a link in the book, the phone's Back goes back to where the link was, while you are still near
    // where it went. Read on from there and Back leaves the book as usual.
    // Read through a derived state: progress changes with every scrolled line.
    val backShown by remember { derivedStateOf { backTo?.let { kotlin.math.abs(it - progress) > 0.01f } == true } }
    val backAfterLink by remember { derivedStateOf { byLink >= 0 && backTo != null && kotlin.math.abs(atWord - byLink) < 600 } }
    androidx.activity.compose.BackHandler(enabled = backAfterLink && !searching && editingId == null) {
        backTo?.let { tview?.jumpToFraction(it) }
        backTo = null
        byLink = -1
    }
    // The volume keys turn pages, unless a note is open or another mode covers the page.
    VolumePageTurns(
        settings.volumeKeysTurn && editingId == null && speedFrom == null && paraFrom == null && !noteFocused &&
            !showContents && !showMarks && !showJump && !showReading && !pageListen.showSheet && footnote == null && !showFound && zoomed == null,
    ) { movedSinceOpen = true; tview?.page(it) }
    // A real keyboard (tablet, Chromebook): Space and J/K turn pages, ? lists the rest. Off while a box takes the keys.
    ReaderShortcutKeys(
        editingId == null && speedFrom == null && paraFrom == null && !noteFocused && !searching && !showKeys &&
            !showContents && !showMarks && !showJump && !showReading && !pageListen.showSheet && footnote == null && !showFound &&
            !showHighlights && !showSave && !sharing && !showActions && !menu && !showStats && !showBright && !showVocab &&
            !showPages && peekUrl == null && heldPicture == null && zoomed == null && built != null,
    ) { k ->
        if (k != ReaderKey.Help && ReaderShortcuts.firstUse(ctx)) scope.launch { snackbar.showSnackbar("Press ? for all shortcuts") }
        when (k) {
            ReaderKey.NextPage, ReaderKey.PrevPage -> { movedSinceOpen = true; seekHold = false; tview?.page(k == ReaderKey.NextPage) }
            ReaderKey.Start -> goWord(0)
            ReaderKey.End -> { seekHold = false; movedSinceOpen = true; backTo = tview?.progress(); byLink = -1; tview?.jumpToFraction(1f) }
            ReaderKey.Find -> searching = true
            ReaderKey.Bookmark -> {
                val here = bookmarkHere(video.bookmarks, atWord, lookWord)
                if (here != null) app.library.edit(videoId) { v -> v.copy(bookmarks = v.bookmarks.filterNot { it.id == here.id }) } else addBookmark()
                scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(if (here != null) "Bookmark removed" else "Bookmarked") }
            }
            ReaderKey.Marks -> { marksOnNotes = false; showMarks = true }
            ReaderKey.Contents -> if (heads.isNotEmpty()) showContents = true else Haptics.no(view)
            ReaderKey.Listen -> when {
                !listenDoc -> Haptics.no(view)
                hearingThis -> listen.toggle()
                else -> listenHere()
            }
            ReaderKey.Done -> if (video.done) onBack() else { Haptics.stop(view); doneAndBack() }
            ReaderKey.Bigger, ReaderKey.Smaller -> {
                val now = settings.readerFontSize
                val next = PinchSize.step(now, k == ReaderKey.Bigger)
                if (next == now) Haptics.no(view) else { app.settings.update { it.copy(readerFontSize = next) }; sizeFlash = next }
            }
            ReaderKey.NextChapter, ReaderKey.PrevChapter -> {
                val to = ReadingFlow.chapterStep(heads.map { it.word }, atWord.coerceAtLeast(0), k == ReaderKey.NextChapter)
                if (to == null) Haptics.no(view) else { movedSinceOpen = true; goWord(to) }
            }
            ReaderKey.Text -> showReading = true
            ReaderKey.Help -> showKeys = true
        }
    }
    // The end of the text, reached by reading (not opened there): "The end", with Done and the next one to read.
    // Waits a moment, so a fling passing the end does not count, and never while listening or in another mode.
    val atEnd by remember(videoId) { derivedStateOf { ReadingFlow.atEnd(progress) || (pageCount > 1 && pageNow >= pageCount) } }
    LaunchedEffect(atEnd, movedSinceOpen, measuring) {
        if (!atEnd || !movedSinceOpen || measuring || endOffered) return@LaunchedEffect
        delay(700)
        val now = app.library.get(videoId) ?: return@LaunchedEffect
        if (now.done || listen.ui.value.active || autoOn || speedFrom != null || paraFrom != null || editingId != null) return@LaunchedEffect
        endOffered = true
        val next = ReadingFlow.nextUp(app.library.articles.value, app.queue.ids.value, videoId) { PrivateMarks.isPrivate("article", it.meta.id) }
        val nextTitle = next?.let { app.library.get(it)?.meta?.title }?.trim()?.let { t -> if (t.length > 42) t.take(40).trimEnd() + "\u2026" else t }
        val r = snackbar.showSnackbar(
            if (nextTitle.isNullOrBlank()) "The end" else "The end. Next: $nextTitle",
            actionLabel = if (next != null) "Done, next" else "Mark done",
            withDismissAction = true,
            duration = androidx.compose.material3.SnackbarDuration.Long,
        )
        if (r != androidx.compose.material3.SnackbarResult.ActionPerformed) return@LaunchedEffect
        Haptics.stop(view)
        app.setDoneWithUndo(listOf(videoId), true)?.let { undo -> app.undoable.value = ObsiReadApp.Undoable("Marked as done", undo) }
        if (next != null && app.library.get(next) != null) nav.openVideo(next) else onBack()
    }
    // A pinch's preview stays until the page is laid out at the new size, then goes.
    // Watched in a flow, not read here, so a pinch step never recomposes the whole reader.
    LaunchedEffect(pinch, videoId) {
        // 0: nothing to do, 1: laid out at the new size, 2: still waiting (a huge book), cleared after a while anyway.
        androidx.compose.runtime.snapshotFlow {
            val p = pinch.preview
            when {
                p == null || pinch.active -> 0
                p == style.sizeSp && !measuring -> 1
                else -> 2
            }
        }.collectLatest { st ->
            if (st == 0) return@collectLatest
            delay(if (st == 1) 120 else 6_000)
            pinch.preview = null
        }
    }
    LaunchedEffect(autoOn, settings.autoScrollSpeed, tview) {
        val tv = tview ?: return@LaunchedEffect
        if (autoOn) tv.autoScroll(settings.autoScrollSpeed.toFloat()) else tv.stopAutoScroll()
    }

    fun openLink(url: String) {
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    fun share() {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, video.meta.title)
            .putExtra(Intent.EXTRA_TEXT, video.meta.url)
        runCatching { ctx.startActivity(Intent.createChooser(send, null)) }
    }
    // Picked words: Share as a card, Share as text or Copy, the same sheet as every quote.
    val quoteSharer = rememberQuoteShare()
    fun shareQuote(text: String) = quoteSharer.menu(
        QuoteShare(text, video.meta.title, speaker = video.meta.author, link = video.meta.url.takeIf { it.startsWith("http") }.orEmpty()),
    )
    // A book or file whose own file is gone: pick it on the phone, and it is read again from there.
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { app.replaceDocFile(videoId, uri) }
                .onSuccess { reloads++; snackbar.showSnackbar("Read the file again.") }
                .onFailure { snackbar.showSnackbar(HttpWords.error(it, "Could not read that file.")) }
        }
    }
    /** Reads the page or file again. [done] is said when it worked. */
    fun readAgain(done: String?) {
        scope.launch {
            runCatching { app.refresh(videoId) }
                .onSuccess { reloads++; if (done != null) snackbar.showSnackbar(done) }
                .onFailure { e ->
                    when (e) {
                        is WebReader.Check -> nav.openBrowser(video.meta.url, CHECK_NOTE)
                        is app.obsiread.data.MissingFile -> {
                            val r = snackbar.showSnackbar(e.message.orEmpty(), actionLabel = "Pick it", duration = androidx.compose.material3.SnackbarDuration.Long)
                            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) pickFile.launch(arrayOf("*/*"))
                        }
                        else -> snackbar.showSnackbar(HttpWords.error(e, if (video.meta.doc) "Could not read the file." else "Could not read the page."))
                    }
                }
        }
    }

    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val hasKeyboard = config.keyboard == android.content.res.Configuration.KEYBOARD_QWERTY &&
        config.hardKeyboardHidden == android.content.res.Configuration.HARDKEYBOARDHIDDEN_NO
    // The bars hide while you read. The status bar goes with them, so only the text is left.
    val barsHidden = headerHidden && !searching && editingId == null && !showReading
    val immersive = barsHidden && settings.fullScreenReading
    val statusTop = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navEdge = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    // The chapter name on top and the page count below sit in their own strips, never on the text.
    // In full screen they go where the hidden system bars were, if there is room. Else the text
    // keeps a fixed strip free for them. The strips never change while you read, so the text never jumps.
    val labelRoom = 18.dp
    val topInBar = settings.fullScreenReading && statusTop >= labelRoom
    val bottomInBar = settings.fullScreenReading && navEdge >= labelRoom
    val topStrip = if (settings.pageInfo && !topInBar) 30.dp else 0.dp
    val bottomStrip = if ((settings.pageInfo || settings.showProgressHidden) && !bottomInBar) 24.dp else 0.dp
    DisposableEffect(immersive) {
        val window = activity?.window
        val controller = window?.let { androidx.core.view.WindowInsetsControllerCompat(it, it.decorView) }
        if (immersive) {
            controller?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // Fixed room for the status bar, shown or not, so the text never jumps.
            Spacer(Modifier.height(statusTop))
            if (searching) {
                // The top row floats over the page. The search box goes below it, or the top row hides it.
                Spacer(Modifier.height(with(androidx.compose.ui.platform.LocalDensity.current) { topRowHeight.toDp() }))
                FindBar(
                    query = query,
                    count = matchCount,
                    at = matchAt,
                    onQuery = { find(it) },
                    noun = thing,
                    onList = { showFound = true },
                    onStep = { d -> tview?.goToMatch(matchAt + d)?.let { matchAt = it } },
                    onClose = { searching = false },
                )
            }

            // The long article is laid out only after the screen has slid in. Doing both at once made it stutter.
            var settled by remember(videoId) { mutableStateOf(false) }
            LaunchedEffect(videoId) { delay(380); settled = true }
            val fade by androidx.compose.animation.core.animateFloatAsState(if (settled) 1f else 0f, androidx.compose.animation.core.tween(220), label = "pageFade")
            Box(
                Modifier.weight(1f).fillMaxWidth().then(if (editingId != null) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)).padding(top = topStrip, bottom = bottomStrip).clipToBounds().graphicsLayer { alpha = fade }
                    // Two fingers on the page: the text size, with the page scaled as a preview until the fingers lift.
                    .pinchText(
                        pinch,
                        enabled = editingId == null && speedFrom == null && paraFrom == null && built != null && !measuring,
                        currentSize = { settings.readerFontSize },
                        onStep = { Haptics.stop(view) },
                        onCommit = { s -> if (s != settings.readerFontSize) app.settings.update { it.copy(readerFontSize = s) } },
                    ),
            ) {
                val d = doc
                val b = built
                val pics = pictures
                if (d != null && b != null && settled && pics != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize().pinchPreview(pinch, style.sizeSp),
                        factory = { c ->
                            TranscriptView(c).also {
                                tview = it
                                // Opens at your place. The start of the book never shows first.
                                if (app.pendingSeek.value?.first != videoId) video.positionSec.toInt().takeIf { p -> p > 0 }?.let { p -> it.openAt = p }
                            }
                        },
                        update = { tv ->
                            tv.onSeek = { }
                            pageListen.attach(tv, d)
                            // Listen starts at your reading place while the page is still laid out.
                            pageListen.placeWord = { place.spot.takeIf { it > 0 } ?: video.positionSec.toInt() }
                            // Hold a word, then Set reading place.
                            tv.onSetPlace = { w ->
                                place = place.mark(w)
                                app.library.edit(videoId) { it.copy(readingSpot = w, positionSec = w.toDouble()) }
                                scope.launch { snackbar.showSnackbar("Reading place set") }
                            }
                            tv.onUserScroll = { dy, atTop ->
                                seekHold = false
                                movedSinceOpen = true
                                if (atTop) headerHidden = false
                                // Only a tap brings the bars back. Scrolling up never pops them in under your finger.
                                else if (settings.hideBarsOnScroll && dy > 6) headerHidden = true
                            }
                            tv.onReady = { ready -> measuring = !ready; if (ready) tv.post { tv.onMoved() } }
                            tv.tapEdges = settings.tapToTurn
                            tv.paged = settings.pagedReading
                            // A page turn hides the bars, so the whole page shows.
                            tv.onPageTurn = { headerHidden = true; seekHold = false; movedSinceOpen = true }
                            tv.onMoved = {
                                lastMove = System.currentTimeMillis()
                                progress = tv.progress()
                                pageNow = tv.pageNow(); pageCount = tv.pageCount()
                                tv.firstVisibleWord().let { w -> if (w >= 0) atWord = w }
                                tv.wordAtScreen(0.33f).let { w -> if (w >= 0) lookWord = w }
                            }
                            tv.onAutoScrollStop = { autoOn = false }
                            tv.onNote = { a, bb -> tv.onPaint(a, bb, settings.highlightColor) }
                            // Share picked words as a quote, with where they are from.
                            tv.onShareText = { text -> shareQuote(text) }
                            textTools.attach(tv) { q -> searching = true; find(q) }
                            tv.onScrollDelta = {
                                lastMove = System.currentTimeMillis()
                                pageNow = tv.pageNow(); pageCount = tv.pageCount()
                                progress = tv.progress()
                                tv.firstVisibleWord().let { w -> if (w >= 0) atWord = w }
                                tv.wordAtScreen(0.33f).let { w -> if (w >= 0) lookWord = w }
                            }
                            tv.currentColor = settings.highlightColor
                            tv.onTapWord = { w ->
                                val h = Highlights.at(video.highlights, w)
                                // A footnote mark is glued to the word before it ("sulcus.20"): any link in the
                                // tapped word counts, the one under the finger first.
                                val link = linkAt(b, d, w, tv.tapChar)
                                when {
                                    // Tapping a highlight opens it with handles on its ends, ready to drag.
                                    h != null -> { editingId = h.id; tv.startResize(h.id, h.w0..h.w1); true }
                                    // A tap beside it puts it away.
                                    editingId != null -> { editingId = null; true }
                                    // A link inside the book goes to its place. One to a page the text does not hold,
                                    // like a contents page left out of the reading order, opens Contents.
                                    link != null && link.href.startsWith(BOOK_LINK) -> {
                                        val to = link.href.removePrefix(BOOK_LINK)
                                        val target = b.anchorWord(to).takeIf { it >= 0 } ?: b.anchorWord(to.substringBefore('#'))
                                        // A footnote mark (or a link far away) shows its note over the page; the rest go to their place.
                                        val mark = d.text.substring(link.range.first.coerceIn(0, d.text.length), (link.range.last + 1).coerceIn(0, d.text.length))
                                        val note = if (target >= 0 && '#' in to) footnoteAt(d, heads, target, w, mark, to.substringAfter('#')) else null
                                        when {
                                            note != null -> {
                                                // The sheet grows out of the mark under your finger.
                                                footOrigin.bounds = tv.tapInWindow?.let { p -> androidx.compose.ui.geometry.Rect(p.x - 1f, p.y - 1f, p.x + 1f, p.y + 1f) }
                                                footnote = note
                                            }
                                            target >= 0 -> goWord(target, link = true)
                                            else -> showContents = true
                                        }
                                        true
                                    }
                                    link != null -> { if (settings.linksInApp) peekUrl = link.href else openLink(link.href); true }
                                    settings.tapForBars -> { headerHidden = !headerHidden; true }
                                    else -> true
                                }
                            }
                            tv.onPaint = { a, bb, color ->
                                // Made on the library's own copy, so a change from sync or AI a moment ago is kept.
                                val chars = tv.paintChars
                                val style = settings.highlightStyle
                                var next = video.highlights
                                app.library.edit(videoId) { cur ->
                                    next = Highlights.apply(cur.highlights, d.words, d::plainText, a, bb, color, style) { x, y -> if (picturesOn) ArticleDoc.picturesIn(b, x, y, chars) else emptyList() }
                                    cur.copy(highlights = next)
                                }
                                // You highlight what you are reading.
                                keepPlace(place.mark(minOf(a, bb)))
                                app.settings.update { s -> s.copy(highlightColor = color) }
                                // Open the note bar on the highlight that was just made, with handles on it.
                                val made = next.firstOrNull { it.w0 == minOf(a, bb) && it.w1 == maxOf(a, bb) }
                                editingId = made?.id
                                justMade = made?.id
                                if (made != null) tv.post { tv.startResize(made.id, made.w0..made.w1) }
                                // Right beside another of the same colour (touching, or a sentence apart): offer to make them one.
                                if (made != null) HighlightJoin.neighbour(
                                    next, made,
                                    ends = { i -> d.words.getOrNull(i)?.let { x -> Highlights.wordEndsSentence(d.text.subSequence(x.charStart, x.charEnd)) } == true },
                                    para = { i -> d.paras.indexOfLast { it.firstWord in 0..i } },
                                )?.let { near -> offerJoin(made.id, near.id) }
                            }
                            tv.onResize = { id, a, bb ->
                                app.library.edit(videoId) { it.copy(highlights = Highlights.resize(it.highlights, d.words, d::plainText, id, a, bb)) }
                            }
                            tv.onErase = { a, bb ->
                                app.library.edit(videoId) { it.copy(highlights = Highlights.erase(it.highlights, d.words, d::plainText, a, bb)) }
                            }
                            // A picture tapped opens full screen, out of where it sits: pinch, pan, swipe down to close.
                            tv.onImageTap = { at, _, box ->
                                if (editingId != null) { editingId = null; true }
                                else if (pictures?.get(at) != null) { zoomed = at to android.graphics.RectF(box); true }
                                else false
                            }
                            // A picture held down opens its own menu: keep it, share it, copy it.
                            tv.onImageLongPress = { at, _ ->
                                heldPicture = at
                                true
                            }
                            tv.onPicturesLeft = { left, total -> picturesLeft.value = left to total }
                            tv.bind(d, style, b.styles, pics, imageWidth, imageUrls)
                            colors?.let { tv.applyHighlights(it, runs.orEmpty()) }
                            noted?.let { tv.applyNotes(it) }
                        },
                    )
                } else if (settled && built == null && bodyMissing && video.savedFrom.isNotBlank()) {
                    // A page from a saved list that is not read yet: it is read now, when the phone is online.
                    LaunchedEffect(videoId) { if (WaitingLinks.online(app)) readAgain(null) }
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            Icons.Rounded.Refresh,
                            Waiting.NOT_READ,
                            if (WaitingLinks.online(app)) "Reading the page…" else "Saved in ${video.savedFrom}. It is read when your phone is online.",
                            action = "Try again",
                            onAction = { if (WaitingLinks.online(app)) readAgain(null) else app.say("Still no internet.") },
                        )
                    }
                } else if (settled && built == null && bodyMissing && Waiting.isWaiting(video)) {
                    // A link shared with no internet: it is read by itself when the phone is online.
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            Icons.Rounded.Refresh,
                            Waiting.LINE,
                            "This page is read by itself when your phone is online.",
                            action = "Try now",
                            onAction = { if (WaitingLinks.online(app)) app.appScope.launch { WaitingLinks.readAll(app) } else app.say("Still no internet.") },
                        )
                    }
                } else if (settled && built == null && bodyMissing) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            Icons.Rounded.Refresh,
                            if (video.meta.isBook) "This book's text is missing" else if (video.meta.doc) "This file's text is missing" else "This article's text is missing",
                            if (video.meta.doc) "Read the file again to bring it back. Highlights stay." else "Read the page again to bring it back. Highlights stay.",
                            action = if (video.meta.doc) "Read the file again" else "Read the page again",
                            onAction = { readAgain(null) },
                        )
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
                }
            }
            // Note bar for the highlight just made, or the one that was tapped.
            val editing = video.highlights.firstOrNull { it.id == editingId }
            val noteVault = settings.linkedVault(settings.vault) ?: settings.vaultFolders.keys.firstOrNull()
            val tagPool = remember(editingId, noteVault) {
                app.library.articles.value.flatMap { v -> v.highlights.flatMap { it.tags } }
                    .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } +
                    (noteVault?.let { app.vaults.indexes.value[it]?.tags?.keys }.orEmpty())
            }
            AnimatedVisibility(
                visible = editing != null,
                enter = expandVertically(spring(1f, 500f)) + fadeIn(),
                exit = shrinkVertically(spring(1f, 500f)) + fadeOut(),
            ) {
                var last by remember { mutableStateOf(editing) }
                if (editing != null) last = editing
                last?.let { h ->
                    HighlightNoteBar(
                        itemId = videoId,
                        h = h,
                        focusNow = settings.noteAfterHighlight && h.id == justMade && h.note.isBlank(),
                        onNote = { text -> app.library.edit(videoId) { v -> v.copy(highlights = v.highlights.map { if (it.id == h.id) it.copy(note = text) else it }) } },
                        tags = h.tags,
                        onTags = { t -> app.library.edit(videoId) { v -> v.copy(highlights = v.highlights.map { if (it.id == h.id) it.copy(tags = t) else it }) } },
                        vault = noteVault,
                        suggestTags = tagPool,
                        onTyping = { noteFocused = it },
                        onColor = { c ->
                            app.library.edit(videoId) { v -> v.copy(highlights = v.highlights.map { if (it.id == h.id) it.copy(color = c) else it }) }
                            app.settings.update { it.copy(highlightColor = c) }
                        },
                        onStyle = { st ->
                            app.library.edit(videoId) { v -> v.copy(highlights = v.highlights.map { if (it.id == h.id) it.copy(style = st) else it }) }
                            app.settings.update { it.copy(highlightStyle = st) }
                        },
                        onDelete = {
                            editingId = null
                            app.library.edit(videoId) { v -> v.copy(highlights = v.highlights.filterNot { it.id == h.id }) }
                            scope.undoNotice(snackbar, "Highlight deleted") { app.library.edit(videoId) { v -> v.copy(highlights = v.highlights + h) } }
                        },
                        onPlay = { if (h.w0 >= 0) goWord(h.w0) },
                        onClose = { editingId = null },
                        reviews = app.reviews,
                    )
                }
            }
        }

        // Bottom bar: highlights, how much is left, and Clip. It slides away while you read down.
        // The read aloud player sits on top of it. When the bar slides away, the player glides down with it,
        // on the same spring, so the two move as one.
        var barHeight by remember { mutableIntStateOf(0) }
        val back = backTo
        val backBadge = if (back != null && backShown && !showJump && !searching) {
            BackTo("Back to where you were, ${(back * 100).toInt()}%", Icons.Rounded.Replay) { backTo = null; tview?.jumpToFraction(back) }
        } else null
        AnimatedVisibility(
            visible = !barsHidden && editingId == null,
            modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { if (it.height > 0) barHeight = it.height },
            enter = androidx.compose.animation.slideInVertically(spring(1f, 500f)) { it },
            exit = androidx.compose.animation.slideOutVertically(spring(1f, 500f)) { it },
        ) {
            ReadingBar(
                progress = progress,
                timeLeft = chapterLeft(heads, hereHead, lookWord, doc?.words?.size ?: 0, settings.timeLeftInPart, wpm)
                    ?: if (progress < 0.01f) "${minutesLabel(video.meta.minutes)} read" else timeLeftLabel(progress, video.meta.words, wpm),
                onJump = { backTo = progress; showJump = true },
                // After a jump, until you read on from the new place: a back badge on the time left button,
                // and a dot on the progress line where you were. No chip over the page.
                backTo = backBadge,
                backAt = backTo.takeIf { backBadge != null },
                showHighlights = false,
                highlights = video.highlights.size,
                onHighlights = { showHighlights = true },
                hasContents = heads.size >= 2,
                onContents = { showContents = true },
                hearing = hearingThis,
                canListen = listenDoc,
                onListen = { listenHere() },
                // Audio saving for offline: a ring on Listen, not a line in the sheet only.
                listenSaving = listenSaveProgress(pageListen.readyDoc?.id),
                onReading = null,
                clipped = video.clippedAt > 0,
                unsaved = video.highlights.count { it.createdAt > video.clippedAt },
                onClip = { showSave = true },
            )
        }

        val navBottom = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
        val listenLift by androidx.compose.animation.core.animateDpAsState(
            if (!barsHidden && editingId == null) with(density) { barHeight.toDp() } else navBottom,
            spring(1f, 500f), label = "listenLift",
        )
        PageListenPlayer(pageListen, Modifier.align(Alignment.BottomCenter).padding(bottom = listenLift), showBar = editingId == null, noun = thing)

        // The chapter-end card rises from the bottom edge, above the bars and the player, and goes back down.
        val stillCard = reduceMotion()
        AnimatedVisibility(
            visible = chapterCard != null && editingId == null,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = listenLift + (if (listenActive) 76.dp else 12.dp)),
            enter = if (stillCard) fadeIn() else androidx.compose.animation.slideInVertically(spring(0.85f, 500f)) { it } + fadeIn(),
            exit = if (stillCard) fadeOut() else androidx.compose.animation.slideOutVertically(spring(1f, 600f)) { it } + fadeOut(),
        ) {
            var lastCard by remember { mutableStateOf(chapterCard) }
            chapterCard?.let { lastCard = it }
            lastCard?.let { c ->
                ChapterEndCard(
                    c,
                    onJump = { h -> chapterCard = null; if (h.w0 >= 0) goWord(h.w0) },
                    onMore = { chapterCard = null; showHighlights = true },
                    onDismiss = { chapterCard = null },
                )
            }
        }

        // The headings in the phone's own pull-up sheet. The one you are in is marked, and a tap jumps there.
        if (showContents) {
            val spot = video.placeWord
            val placeHead = if (spot > 0) heads.indexOfLast { it.word <= spot } else -1
            val perHead = remember(heads, video.highlights) {
                heads.mapIndexed { i, h ->
                    val end = heads.getOrNull(i + 1)?.word ?: Int.MAX_VALUE
                    video.highlights.count { it.w0 >= h.word && it.w0 < end }
                }
            }
            ContentsSheet(
                heads, hereHead, onDismiss = { showContents = false },
                place = placeHead, summary = contentsSummary(spot, video.meta.words, video.highlights.size, video.bookmarks.size, wpm),
                highlights = perHead,
                onGoPlace = if (spot > 0 && placeHead != hereHead) ({ showContents = false; goWord(spot) }) else null,
                onFindText = { q ->
                    showContents = false
                    searching = true
                    find(q)
                },
            ) { h ->
                showContents = false
                goWord(h.word)
            }
        }


        // ObsiTime: now and then what you track slides out of ⋮, or "Track Reading/<site or book>?" once. Kept out
        // here so the row sliding away and back does not count as a new screen. Waits while the row is hidden.
        // Nothing when ObsiTime is not on the phone.
        val peek = rememberTimePeek(
            TimeClient.suggestion("Reading", if (video.meta.isBook) video.meta.title else video.meta.siteName.ifBlank { video.meta.title }, null),
            busy = menu || searching || barsHidden,
        )
        // The top row: back, where it is from, find, and the menu. It slides away while you read down.
        AnimatedVisibility(
            visible = !barsHidden,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = statusTop),
            enter = androidx.compose.animation.slideInVertically(spring(1f, 600f)) { -it / 2 } + fadeIn(),
            exit = androidx.compose.animation.slideOutVertically(spring(1f, 600f)) { -it / 2 } + fadeOut(),
        ) {
            Row(Modifier.fillMaxWidth().onSizeChanged { if (it.height > 0) topRowHeight = it.height }.background(scheme.background).padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                // Hold Back: mark it done on the way out, with Undo on Home. Only while it is not done yet.
                IconButton(onClick = onBack, modifier = Modifier.onHold("Mark done and go back", enabled = !video.done) { doneAndBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                }
                // Double tap the name: back to the start, with "Back to" where you were.
                Text(
                    if (video.meta.isBook) video.meta.title else video.meta.siteName,
                    Modifier.weight(1f).doubleTapTo("Go to the start", enabled = built != null) { goWord(0) },
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall, color = scheme.onSurfaceVariant,
                )
                // A bookmark for this place: filled when the screen holds one. A tap adds it or takes it off.
                // A hold goes to the next bookmark, round to the first after the last.
                val markHere = bookmarkHere(video.bookmarks, atWord, lookWord)
                IconButton(onClick = {
                    if (markHere != null) app.library.edit(videoId) { v -> v.copy(bookmarks = v.bookmarks.filterNot { it.id == markHere.id }) }
                    else addBookmark()
                }, modifier = Modifier.onHold("Go to the next bookmark", enabled = video.bookmarks.isNotEmpty()) { goNextMark(video.bookmarks.map { it.word }, "No other bookmarks") }) { Icon(if (markHere != null) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (markHere != null) "Remove bookmark" else "Bookmark this place", tint = if (markHere != null) scheme.primary else scheme.onSurfaceVariant) }
                // A hold goes to the next highlight.
                val highlightWords = remember(video.highlights) { video.highlights.map { it.w0 }.filter { it >= 0 } }
                IconButton(onClick = { marksOnNotes = false; showMarks = true }, modifier = Modifier.onHold("Go to the next highlight", enabled = highlightWords.isNotEmpty()) { goNextMark(highlightWords, "No other highlights") }) {
                    Icon(Icons.Rounded.CollectionsBookmark, "Bookmarks and highlights")
                }
                // A hold opens Find with the last search in it.
                IconButton(onClick = { searching = !searching }, modifier = Modifier.onHold("Find \u201C$lastFind\u201D again", enabled = lastFind.isNotBlank() && !searching) { query = lastFind; searching = true }) {
                    Icon(Icons.Rounded.Search, "Find in this article")
                }
                TimePeekAnchor(peek) { Box {
                    // Two rings can show at once: pictures going in (inner), a long job like making context (outer).
                    JobsRing(ready = analyze == AnalyzeState.Ready) { PicturesRing(picturesLeft) { IconButton(onClick = { menu = true }, modifier = Modifier.sheetOrigin(shareOrigin)) { Icon(Icons.Rounded.MoreVert, "More") } } }
                    DrawerMenu(expanded = menu, onDismissRequest = { menu = false }, shape = RoundedCornerShape(24.dp)) {
                        val quick = listOf(
                            QuickAction("find", "Find", Icons.Rounded.Search, on = searching) { menu = false; searching = true },
                            QuickAction("contents", "Contents", Icons.Rounded.FormatListBulleted, enabled = heads.isNotEmpty()) { menu = false; showContents = true },
                            QuickAction("listen", "Listen", Icons.Rounded.Headphones, on = hearingThis, enabled = listenDoc) {
                                menu = false
                                if (hearingThis) pageListen.showSheet = true else { listenHere(); pageListen.showSheet = true }
                            },
                            QuickAction("reading", "Text", Icons.Rounded.TextFields, on = showReading, rowLabel = "Text and layout") { menu = false; showReading = true },
                            QuickAction("done", "Done", Icons.Rounded.TaskAlt, on = video.done) { app.setDone(videoId, !video.done) },
                            QuickAction("pictures", "Pictures", Icons.Rounded.Image, on = picturesOn) { togglePictures() },
                        ) + (if (video.meta.url.isBlank()) emptyList() else listOf(
                            // A book or file from the phone has no address to share or open.
                            QuickAction("share", "Share", Icons.Rounded.Share) { menu = false; share() },
                            QuickAction("web", "Web page", Icons.Rounded.OpenInNew) { menu = false; openLink(video.meta.url) },
                        ))
                        val thing = if (video.meta.isBook) "book" else if (video.meta.doc) "file" else "page"
                        val pages = listOf(
                            MenuPage("ways", "Ways to read") {
                                MenuItem(
                                    text = { Text("Auto scroll") },
                                    leadingIcon = { Icon(Icons.Rounded.KeyboardDoubleArrowDown, null) },
                                    trailingIcon = { if (autoOn) Icon(Icons.Rounded.Check, "On", tint = scheme.primary) },
                                    onClick = { menu = false; autoOn = !autoOn; if (autoOn) headerHidden = true },
                                )
                                MenuItem(
                                    text = { Text("Speed reading") },
                                    leadingIcon = { Icon(Icons.Rounded.Speed, null) },
                                    onClick = { menu = false; speedFrom = atWord.coerceAtLeast(0) },
                                )
                                MenuItem(
                                    text = { Text("Paragraph mode") },
                                    leadingIcon = { Icon(Icons.Rounded.ViewAgenda, null) },
                                    onClick = { menu = false; paraFrom = tview?.paraAtTop() ?: 0 },
                                )
                                MenuItem(
                                    text = { Text("Brightness and volume") },
                                    leadingIcon = { Icon(Icons.Rounded.LightMode, null) },
                                    onClick = { menu = false; showBright = true },
                                )
                                // Only with a real keyboard plugged in or folded out.
                                if (hasKeyboard) MenuItem(
                                    text = { Text("Keyboard shortcuts") },
                                    leadingIcon = { Icon(Icons.Rounded.Keyboard, null) },
                                    onClick = { menu = false; showKeys = true },
                                )
                            },
                            MenuPage("item", "This $thing") {
                                if (video.meta.url.isNotBlank()) MenuItem(
                                    text = { Text("Open the web page") },
                                    leadingIcon = { Icon(Icons.Rounded.OpenInNew, null) },
                                    onClick = { menu = false; openLink(video.meta.url) },
                                )
                                if (video.meta.url.isNotBlank()) MenuItem(
                                    text = { Text("Share the link") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    onClick = { menu = false; share() },
                                )
                                MenuItem(
                                    text = { Text("Tags and more") },
                                    leadingIcon = { Icon(Icons.Rounded.Sell, null) },
                                    onClick = { menu = false; showActions = true },
                                )
                                MenuItem(
                                    text = { Text(if (video.meta.doc) "Read the file again" else "Read the page again") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                    onClick = {
                                        menu = false
                                        readAgain(if (video.meta.doc) "Read the file again." else "Read the page again.")
                                    },
                                )
                            },
                        )
                        ActionMenu(
                            quick, settings.quickButtons ?: listOf("find", "contents", "listen", "reading"),
                            onPicked = { keys -> app.settings.update { it.copy(quickButtons = keys) } },
                            pages = pages,
                            always = listOf("reading"),
                            close = { menu = false },
                        ) { open ->
                        MenuGroupRow("Ways to read", Icons.Rounded.ViewAgenda, if (autoOn) "Auto scroll is on" else "Auto scroll, speed reading, brightness") { open("ways") }
                        if (video.meta.docExt == "pdf" && Docs.hasPages(video.meta.docExt)) MenuItem(
                            text = { Text("Show as PDF") },
                            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null) },
                            onClick = { menu = false; showPages = true },
                        )
                        MenuItem(
                            text = { Text("Vocabulary") },
                            leadingIcon = { Icon(Icons.Rounded.School, null) },
                            onClick = { menu = false; showVocab = true },
                        )
                        ColourGuideMenuItem { menu = false }
                        MenuItem(
                            text = { Text("Reading stats") },
                            leadingIcon = { Icon(Icons.Rounded.BarChart, null) },
                            onClick = { menu = false; showStats = true },
                        )
                        MenuItem(
                            text = { Text("Mark as done") },
                            leadingIcon = { Icon(Icons.Rounded.TaskAlt, null) },
                            trailingIcon = { if (video.done) Icon(Icons.Rounded.Check, "On", tint = scheme.primary) },
                            // A soft tick as an article is finished.
                            onClick = { if (!video.done) Haptics.stop(view); app.setDone(videoId, !video.done) },
                        )
                        ContextMenuItem(video.meta.id, video.highlights.any { it.text.isNotBlank() }) { menu = false }
                        MenuItem(
                            text = { Text("Show pictures") },
                            leadingIcon = { Icon(Icons.Rounded.Image, null) },
                            trailingIcon = { if (picturesOn) Icon(Icons.Rounded.Check, "On", tint = scheme.primary) },
                            onClick = { menu = false; togglePictures() },
                        )
                        MenuItem(
                            text = { Text("Save and share…") },
                            leadingIcon = { Icon(Icons.Rounded.IosShare, null) },
                            onClick = { menu = false; sharing = true },
                        )
                        analyze?.let { st -> AnalyzeMenuItem(st, "read:$videoId") { menu = false; analyzing = true } }
                        MenuGroupRow("This $thing", Icons.Rounded.Sell, if (video.meta.url.isNotBlank()) "Share, tags, read it again" else "Tags, read it again") { open("item") }
                        }
                    }
                } }
            }
        }


        // While the bars are hidden: only how far you are, small and faint.
        AnimatedVisibility(
            visible = barsHidden && settings.showProgressHidden && built != null && !listenActive,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = if (bottomInBar) (navEdge - labelRoom) / 2 else navEdge + (bottomStrip - labelRoom) / 2).height(labelRoom),
            enter = fadeIn(), exit = fadeOut(),
        ) {
            Text(if (settings.pageInfo && pageCount > 2) "$pageNow / $pageCount" else "${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = scheme.onSurface.copy(alpha = 0.4f))
        }

        if (showReading) ReadingSheet(onDismiss = { showReading = false })

        // A picture you held down: what you can do with it.
        val held = heldPicture
        val heldPic = held?.let { pictures?.get(it) }
        if (held != null && heldPic != null) {
            PictureSheet(
                bitmap = heldPic,
                url = imageUrls[held],
                title = video.meta.siteName.ifBlank { video.meta.title },
                onSaid = { message -> scope.launch { snackbar.showSnackbar(message) } },
                onDismiss = { heldPicture = null },
                highlighted = imageUrls[held]?.let { Highlights.ofPicture(video.highlights, it) } != null,
                onHighlight = imageUrls[held]?.let { url -> {
                    val words = doc?.words.orEmpty()
                    val had = Highlights.ofPicture(video.highlights, url)
                    if (had != null) editingId = had.id
                    else if (words.isNotEmpty()) {
                        // The picture's place is the first word after it.
                        val after = words.indexOfFirst { it.charStart > held }.let { if (it < 0) words.lastIndex else it }
                        val color = settings.highlightColor
                        var next = video.highlights
                        app.library.edit(videoId) { cur -> next = Highlights.addPicture(cur.highlights, words, url, after, color); cur.copy(highlights = next) }
                        val made = Highlights.ofPicture(next, url)
                        editingId = made?.id
                        justMade = made?.id
                    }
                } },
            )
        }

        // A PDF looked at as pages.
        if (showPages) {
            val pdf = remember(videoId) { DocStore.file(ctx, videoId) }
            if (pdf != null && pdf.exists()) PdfPagesDialog(
                pdf, video.meta.title, onClose = { showPages = false }, articleId = videoId, built = built,
                // A highlight's note is written in the reader: back to the text, at the highlight, with its note bar open.
                onNote = { h ->
                    showPages = false
                    editingId = h.id
                    if (h.w0 >= 0) goWord(h.w0)
                },
            )
            else LaunchedEffect(Unit) {
                showPages = false
                snackbar.showSnackbar("This file is not on this phone.")
            }
        }

        if (measuring) Box(Modifier.align(Alignment.Center)) { LoadingIndicator() }
        // While you read: the chapter on top, the page at the bottom. Faint, like a printed book.
        val longText = pageCount > 2
        if (settings.pageInfo && barsHidden && longText && built != null && speedFrom == null && paraFrom == null) {
            heads.getOrNull(hereHead)?.let { h ->
                Text(h.text, Modifier.align(Alignment.TopStart).padding(top = if (topInBar) (statusTop - labelRoom) / 2 else statusTop + (topStrip - labelRoom) / 2, start = 22.dp, end = 22.dp).height(labelRoom), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium, color = scheme.onSurface.copy(alpha = 0.45f))
            }
        }
        if (showMarks) MarksSheet(
            itemId = videoId,
            bookmarks = video.bookmarks, highlights = video.highlights,
            hereMarked = bookmarkHere(video.bookmarks, atWord, lookWord) != null,
            onAddHere = { addBookmark() },
            onGoWord = { w -> showMarks = false; goWord(w) },
            onRemoveBookmark = { b -> app.library.edit(videoId) { v -> v.copy(bookmarks = v.bookmarks.filterNot { it.id == b.id }) } },
            onDismiss = { showMarks = false }, startOnNotes = marksOnNotes,
            place = { h -> Place.label(h.startSec, video.meta.words) },
            autoMark = if (settings.autoBookmark && readSpot > 0) Bookmark(word = readSpot, label = placeName(readSpot)) else null,
            earlier = video.earlierPlaces.filter { kotlin.math.abs(it.word - readSpot) > 50 }.map { it.copy(label = placeName(it.word)) },
            onUseEarlier = { e ->
                showMarks = false
                goWord(e.word)
                place = place.mark(e.word)
                app.library.edit(videoId) { it.copy(readingSpot = e.word, positionSec = e.word.toDouble()) }
                scope.launch { snackbar.showSnackbar("Reading place set") }
            },
        )
        if (showJump) {
            val tv = tview
            val top = heads.minOfOrNull { it.level } ?: 1
            val marks = remember(heads, tv, pageCount) { if (tv == null) emptyList() else heads.filter { it.level == top }.map { ChapterMark(it.text, tv.fractionOfWord(it.word).coerceAtLeast(0f)) } }
            JumpSheet(
                at = progress, chapters = marks,
                pageLabel = { f -> tv?.let { "page ${it.pageAt(f)} of ${it.pageCount()}" }.orEmpty() },
                onJump = { f -> tv?.jumpToFraction(f) },
                onDismiss = { showJump = false },
                pages = tv?.pageCount() ?: 0,
                pageFraction = { p -> tv?.fractionOfPage(p) ?: 0f },
            )
        }
        // The text size while a pinch or the + and - keys change it.
        PinchSizeLabel({ pinch.preview?.takeIf { pinch.active } ?: sizeFlash }, Modifier.align(Alignment.Center))
        if (showKeys) StatsSheet("Keyboard shortcuts", ReaderShortcuts.help, onDismiss = { showKeys = false })
        if (showBright) BrightnessSheet(settings.readerBrightness, { v -> app.settings.update { it.copy(readerBrightness = v) } }, onDismiss = { showBright = false })
        if (showStats) {
            val df = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
            val minutes = video.readMs / 60_000.0
            val wordsRead = (progress * video.meta.words).toInt()
            StatsSheet(video.meta.title, listOfNotNull(
                "Read" to "${(progress * 100).toInt()}%",
                if (video.reads > 0) "Times read" to "${video.reads}" else null,
                "Time spent" to readTimeLabel(video.readMs),
                if (minutes >= 2 && wordsRead > 0) "Your speed" to "${(wordsRead / minutes).toInt()} words a minute" else null,
                "Left" to timeLeftLabel(progress, video.meta.words, wpm),
                // At the pace you really read it, days off included.
                if (!video.done) BookPace.finishDay(video.meta.words, wordsRead, video.readMs, video.startedAt, System.currentTimeMillis())
                    ?.let { "Finish" to BookPace.label(it, java.time.LocalDate.now()).removePrefix("done ").replaceFirstChar { c -> c.uppercase() } } else null,
                "Words" to "%,d".format(video.meta.words),
                if (pageCount > 0) "Pages" to "$pageCount" else null,
                "Highlights" to "${video.highlights.size}",
                "Notes" to "${video.highlights.count { it.note.isNotBlank() }}",
                "Bookmarks" to "${video.bookmarks.size}",
                if (video.startedAt > 0) "Started" to df.format(java.util.Date(video.startedAt)) else null,
                if (video.done) "Finished" to df.format(java.util.Date(video.doneAt)) else null,
            ), onDismiss = { showStats = false })
        }
        // A dictionary page opens in the link card when links open in the app. Google Translate always opens in the browser.
        TextToolsSheets(textTools, video.meta.title, videoId, video.meta.lang, onOpenUrl = { url ->
            if (settings.linksInApp && !url.contains("translate.google")) peekUrl = url else openLink(url)
        })

        // The link card goes over everything, the top bar too.
        LinkPeek(peekUrl, style.copy(topPx = -1), imageWidth, onClose = { peekUrl = null })

        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 72.dp),
        ) { ObsiSnackbar(it) }
        // Speed reading and paragraph mode cover the page. Closing one leaves the page where you stopped.
        speedFrom?.let { from ->
            val d = doc
            if (d != null) {
                // Each word is cut from the text only when it shows, not the whole book at once.
                val words = remember(d) { DocWords(d) }
                SpeedReader(words, from, settings.speedReadWpm, onWpm = { w -> app.settings.update { it.copy(speedReadWpm = w) } }) { end ->
                    speedFrom = null
                    tview?.jumpToWord(end)
                }
            }
        }
        paraFrom?.let { from ->
            // Blank paragraphs are not shown. [keep] maps each one shown back to its place in the text.
            val all = remember(built) { tview?.paragraphTexts().orEmpty() }
            val keep = remember(all) { all.indices.filter { all[it].isNotBlank() } }
            val shown = remember(keep) { keep.map { all[it] } }
            if (keep.isNotEmpty()) {
                val start = keep.indexOfFirst { it >= from }.let { if (it < 0) keep.lastIndex else it }
                ParagraphReader(shown, start) { end -> paraFrom = null; tview?.followPara(keep[end.coerceIn(keep.indices)]) }
            } else LaunchedEffect(Unit) { paraFrom = null }
        }
        footnote?.let { n ->
            FootnoteSheet(n, onGo = { footnote = null; goWord(n.word, link = true) }, onDismiss = { footnote = null }, origin = footOrigin.takeIf { it.bounds != null })
        }
        // A tapped picture, full screen, opened out of the page and closed back into it.
        zoomed?.let { (at, box) ->
            val bmp = pictures?.get(at)
            if (bmp == null) LaunchedEffect(at) { zoomed = null }
            else PictureZoom(bmp, imageUrls[at], box) { zoomed = null }
        }
        if (showFound && searching) {
            val tv = tview
            val d = doc
            val starts = remember(matchCount, query, d) { if (tv == null || d == null) emptyList() else tv.matchStarts() }
            val length = query.trim().length
            val lineAt: (Int) -> FoundLine = remember(starts, d, heads) {
                { i -> foundLine(d?.text.orEmpty(), starts, i, length, heads, { c -> d?.wordAtChar(c) ?: 0 }) }
            }
            FoundSheet(starts.size, matchAt, lineAt, onPick = { i -> showFound = false; tview?.goToMatch(i)?.let { matchAt = it } }, onDismiss = { showFound = false })
        }
        // Your words, over the whole screen, from every Obsi app.
        if (showVocab) VocabularyScreen(onBack = { showVocab = false }, onOpenUrl = { url -> if (settings.linksInApp) peekUrl = url else openLink(url) })
    }

    // A highlight picked in search: show the place it came from.
    val pending by app.pendingSeek.collectAsState()
    LaunchedEffect(pending, videoId, doc, tview) {
        val p = pending ?: return@LaunchedEffect
        if (p.first != videoId) return@LaunchedEffect
        val tv = tview ?: return@LaunchedEffect
        if (doc == null) return@LaunchedEffect
        settleText()
        tv.scrollToWord(p.second.toInt())
        app.pendingSeek.value = null
        settled = true
    }
    // Coming back to an article: the page opens where you were, not at the top.
    var placed by remember(videoId) { mutableStateOf(false) }
    LaunchedEffect(videoId, doc, tview) {
        doc ?: return@LaunchedEffect
        val tv = tview ?: return@LaunchedEffect
        if (placed) return@LaunchedEffect
        placed = true
        if (app.pendingSeek.value?.first == videoId) return@LaunchedEffect
        settleText()
        val at = video.positionSec.toInt()
        if (at > 0) tv.jumpToWord(at)
        // You were here: the paragraph you left off in glows softly for a moment, then fades.
        if (at > 0 && !video.done) tv.markPlace(at)
        progress = tv.progress()
        settled = true
        // Back after a day or more, part way in: say so, and offer to read the bit before your place again.
        val away = ReadingFlow.awayLabel(awayFrom, System.currentTimeMillis())
        val d = doc
        if (away != null && at > 150 && !video.done && d != null && at < d.words.size) {
            val chapter = heads.lastOrNull { it.word <= at }?.text?.let { t -> if (t.length > 32) t.take(30).trimEnd() + "\u2026" else t }
            // On the screen's scope: the notice stays even if this effect runs again.
            scope.launch {
                val r = snackbar.showSnackbar(
                    if (chapter != null) "In $chapter, where you left off $away" else "Where you left off, $away",
                    actionLabel = "Recap",
                    withDismissAction = true,
                    duration = androidx.compose.material3.SnackbarDuration.Long,
                )
                if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                    val from = d.wordAtChar(ReadingFlow.recapChar(d.text, d.words[at].charStart)).coerceIn(0, at)
                    // "Back to where you were" shows on the time left button, so the recap is one tap back.
                    goWord(from)
                }
            }
        }
    }

    // The note's text is made off the main thread. A book's or a file's note is its highlights, so its whole
    // text is made only when one of your templates asks for {{article}}.
    val saveLines by produceState<String?>(null, showSave, videoId, reloads) {
        value = null
        if (showSave) value = withContext(Dispatchers.Default) {
            if (video.meta.doc && app.settings.value.templates.none { NoteBuilder.usesArticle(it) }) ""
            else app.library.loadBody(videoId)?.let { Markdown.from(it) }.orEmpty()
        }
    }
    if (showSave && saveLines == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
    }
    val readyLines = saveLines
    if (showSave && readyLines != null) {
        SaveSheet(
            video = video,
            lines = readyLines,
            onDismiss = { showSave = false },
            onDone = { message, ok ->
                showSave = false
                // Only a save to the vault marks it clipped (ArticleSubject.savedTo), not Copy or Share.
                scope.launch { snackbar.showSnackbar(message) }
            },
        )
    }
    if (showHighlights) {
        HighlightsSheet(
            video = video,
            onDismiss = { showHighlights = false },
            onJump = { h ->
                showHighlights = false
                if (h.w0 >= 0) goWord(h.w0)
            },
        )
    }
    if (showActions) VideoActionsSheet(videoId, onDismiss = { showActions = false })
    if (sharing) ReadShareSheet(video, onDismiss = { sharing = false }, origin = shareOrigin)
    if (analyzing) ReadAnalyzeSheet(video, onDismiss = { analyzing = false }, origin = shareOrigin)
}

/** A small button that floats over the text. It casts a shadow, so it never reads as part of the page. */
