package app.obsiread.ui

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
import app.obsi.core.data.Highlight
import app.obsi.core.data.Highlights
import app.obsiread.data.Article
import app.obsi.core.data.TranscriptDoc
import app.obsi.core.data.ArticleDoc
import app.obsiread.data.Markdown
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Refresh
import kotlinx.coroutines.coroutineScope
import coil3.toBitmap
import coil3.request.allowHardware
import app.obsiread.data.Place
import app.obsiread.data.DocStore
import app.obsiread.doc.Docs
import app.obsi.core.obsidian.Template
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReaderScreen(videoId: String, onBack: () -> Unit) {
    val s by LocalApp.current.settings.state.collectAsState()
    // Time spent reading, for the shared stats, by the article's title.
    val title = LocalApp.current.library.articles.collectAsState().value.firstOrNull { it.meta.id == videoId }?.meta?.title.orEmpty()
    app.obsi.core.ui.CountTime(item = title)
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
    val video = videos.firstOrNull { it.meta.id == videoId }
    if (video == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val snackbar = remember { SnackbarHostState() }
    // A page saved before the app knew check pages: it is the site's "Just a moment…", not the article.
    LaunchedEffect(videoId) {
        if (Regex("^(just a moment|attention required|security check|are you a robot)", RegexOption.IGNORE_CASE).containsMatchIn(video.meta.title.trim())) {
            val r = snackbar.showSnackbar("This is the site's check page, not the article.", actionLabel = "Open it", duration = androidx.compose.material3.SnackbarDuration.Long)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) nav.openBrowser(video.meta.url, CHECK_NOTE)
        }
    }

    var showSave by remember { mutableStateOf(false) }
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
    var lookup by remember { mutableStateOf<Pair<String, String>?>(null) }
    var translate by remember { mutableStateOf<String?>(null) }
    var coach by remember { mutableStateOf<Pair<CoachAsk, (Int, Int, Int) -> Unit>?>(null) }
    var speedFrom by remember { mutableStateOf<Int?>(null) }
    var paraFrom by remember { mutableStateOf<Int?>(null) }
    var autoOn by remember { mutableStateOf(false) }
    var backTo by remember(videoId) { mutableStateOf<Float?>(null) }
    var lastMove by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    var pageNow by remember(videoId) { mutableIntStateOf(0) }
    var pageCount by remember(videoId) { mutableIntStateOf(0) }
    var measuring by remember(videoId) { mutableStateOf(false) }
    // True once the page has gone to where you were. Before that it reads as the top, which is not real.
    var settled by remember(videoId) { mutableStateOf(false) }
    ReaderBrightness(settings.readerBrightness)
    ReadTimer({ lastMove }) { ms -> app.library.edit(videoId) { it.copy(readMs = it.readMs + ms) } }
    LaunchedEffect(videoId) { if (video.startedAt == 0L) app.library.edit(videoId) { it.copy(startedAt = System.currentTimeMillis()) } }
    // Reading it to the end counts one read. While a big book is laid out the place is not real, so it waits.
    val readCount = remember(videoId) { ReadCounter(fromTop = video.placeWord <= 0) }
    val activity = remember(ctx) {
        var c: android.content.Context = ctx
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        c as? android.app.Activity
    }
    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // The line under the title: who wrote it, where, when, and how long it takes.
    val byline = remember(video.meta) { bylineOf(video.meta) }
    // The article, laid out as one piece of text, built off the main thread.
    val built by produceState<ArticleDoc.Built?>(null, videoId, reloads, byline) {
        value = withContext(Dispatchers.Default) {
            ArticleDoc.cached(videoId, app.library.bodyVersion(videoId), video.meta.title, byline, video.meta.image) { app.library.loadBody(videoId) }
        }
    }
    val doc = built?.doc
    // Read off the main thread: it ran on every frame while the page was loading.
    val bodyMissing by produceState(false, videoId, reloads) { value = withContext(Dispatchers.IO) { app.library.bodyVersion(videoId) == null && app.library.loadBody(videoId) == null } }
    val colors = remember(doc, video.highlights) { doc?.let { Highlights.colorByWord(it.words, video.highlights) } }
    val noted = remember(doc, video.highlights) { doc?.let { Highlights.notedRuns(it.words, video.highlights) } }
    val runs = remember(doc, video.highlights) { doc?.let { Highlights.runs(it.words, video.highlights) } }

    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val readerTypeface = remember(settings.readerFont, settings.customFontPath, settings.fontWeight) { readerTypeface(ctx, settings) }
    val style = ReaderStyle(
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
    // A picture fills the text column, and no more.
    val screenW = ctx.resources.displayMetrics.widthPixels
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
    // Read only inside PicturesPill, so a step redraws the pill and not the whole reader.
    val picturesLeft = remember(videoId) { mutableStateOf(0 to 0) }
    // The picture under a held finger, by its place in the text. Its menu opens on it.
    var heldPicture by remember(videoId) { mutableStateOf<Int?>(null) }
    val imageUrls = remember(built) { built?.images?.toMap().orEmpty() }
    // Listen: the page is read out loud, it keeps going with the screen off, and the spoken word is lit.
    val pageListen = rememberPageListen(videoId, video.meta.title, video.meta.siteName, built)
    val listen = pageListen.engine
    val heard by listen.ui.collectAsState()
    val listenDoc = pageListen.hasDoc
    val hearingThis = pageListen.hearing
    fun listenHere() = pageListen.listenHere()
    // Find in this article.
    var searching by remember(videoId) { mutableStateOf(false) }
    var query by remember(videoId) { mutableStateOf("") }
    var matchCount by remember(videoId) { mutableIntStateOf(0) }
    var matchAt by remember(videoId) { mutableIntStateOf(-1) }
    LaunchedEffect(searching) {
        tview?.searching = searching
        if (!searching) { tview?.clearSearch(); query = ""; matchCount = 0; matchAt = -1 }
    }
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
    LaunchedEffect(atWord) {
        // While a big book is laid out, the screen says it is at the top. That is never saved.
        if (atWord < 0 || measuring) return@LaunchedEffect
        delay(700)
        app.library.edit(videoId) { it.copy(positionSec = atWord.toDouble(), playedAt = System.currentTimeMillis()) }
    }
    // The auto bookmark: where you were really reading. It is shown in Bookmarks.
    // ReadingPlace judges each screen by how long you stayed on it, so looking around never moves it.
    var place by remember(videoId) { mutableStateOf(ReadingPlace(spot = video.readingSpot.takeIf { it >= 0 } ?: video.positionSec.toInt())) }
    val readSpot = place.spot
    fun keepPlace(next: ReadingPlace) {
        val moved = next.spot != place.spot
        place = next
        if (moved && settings.autoBookmark) app.library.edit(videoId) { it.copy(readingSpot = next.spot) }
    }
    LaunchedEffect(atWord, settings.autoBookmark) {
        if (atWord < 0 || measuring || !settings.autoBookmark) return@LaunchedEffect
        val at = System.currentTimeMillis()
        delay(1_500) // still scrolling: wait until the page comes to rest
        keepPlace(place.settle(atWord, at))
    }
    // The voice reading aloud moves it too (the app saves that, even with the screen off).
    LaunchedEffect(video.readingSpot) {
        if (video.readingSpot >= 0 && video.readingSpot != place.spot) place = place.mark(video.readingSpot)
    }
    // The headings, each with the first word under it, for the side panel.
    val heads = remember(built) { headingsOf(built) }
    val hereHead = heads.indexOfLast { it.word <= lookWord }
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
    fun goWord(w: Int) {
        val tv = tview ?: return
        backTo = tv.progress()
        tv.scrollToWord(w)
    }
    // The volume keys turn pages, unless a note is open or another mode covers the page.
    VolumePageTurns(settings.volumeKeysTurn && editingId == null && speedFrom == null && paraFrom == null && !noteFocused) { tview?.page(it) }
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
                    onQuery = {
                        query = it
                        matchCount = tview?.search(it) ?: 0
                        matchAt = if (matchCount > 0) 0 else -1
                    },
                    onStep = { d -> tview?.goToMatch(matchAt + d)?.let { matchAt = it } },
                    onClose = { searching = false },
                )
            }

            // The long article is laid out only after the screen has slid in. Doing both at once made it stutter.
            var settled by remember(videoId) { mutableStateOf(false) }
            LaunchedEffect(videoId) { delay(380); settled = true }
            val fade by androidx.compose.animation.core.animateFloatAsState(if (settled) 1f else 0f, androidx.compose.animation.core.tween(220), label = "pageFade")
            Box(Modifier.weight(1f).fillMaxWidth().then(if (editingId != null) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)).padding(top = topStrip, bottom = bottomStrip).clipToBounds().graphicsLayer { alpha = fade }) {
                val d = doc
                val b = built
                val pics = pictures
                if (d != null && b != null && settled && pics != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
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
                                if (atTop) headerHidden = false
                                // Only a tap brings the bars back. Scrolling up never pops them in under your finger.
                                else if (settings.hideBarsOnScroll && dy > 6) headerHidden = true
                            }
                            tv.onReady = { ready -> measuring = !ready; if (ready) tv.post { tv.onMoved() } }
                            tv.tapEdges = settings.tapToTurn
                            tv.paged = settings.pagedReading
                            // A page turn hides the bars, so the whole page shows.
                            tv.onPageTurn = { headerHidden = true }
                            tv.onMoved = {
                                lastMove = System.currentTimeMillis()
                                progress = tv.progress()
                                pageNow = tv.pageNow(); pageCount = tv.pageCount()
                                tv.firstVisibleWord().let { w -> if (w >= 0) atWord = w }
                                tv.wordAtScreen(0.33f).let { w -> if (w >= 0) lookWord = w }
                            }
                            tv.onAutoScrollStop = { autoOn = false }
                            tv.onNote = { a, bb -> tv.onPaint(a, bb, settings.highlightColor) }
                            tv.onLookUp = { text, sentence -> lookup = text to sentence }
                            tv.onFindText = { q -> searching = true; query = q; matchCount = tv.search(q); matchAt = if (matchCount > 0) 0 else -1 }
                            tv.onTranslate = { text -> translate = text }
                            tv.onCoach = { a, bb, text, around -> coach = CoachAsk(a, bb, text, around) to { f, l, c -> tv.onPaint(f, l, c) } }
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
                                val at = d.words.getOrNull(w)?.charStart ?: -1
                                val link = b.styles.firstOrNull { it.kind == "link" && at in it.range }
                                when {
                                    // Tapping a highlight opens it with handles on its ends, ready to drag.
                                    h != null -> { editingId = h.id; tv.startResize(h.id, h.w0..h.w1); true }
                                    // A tap beside it puts it away.
                                    editingId != null -> { editingId = null; true }
                                    // A link inside the book goes to its place. One to a page the text does not hold,
                                    // like a contents page left out of the reading order, opens Contents.
                                    link != null && link.href.startsWith(BOOK_LINK) -> {
                                        val to = link.href.removePrefix(BOOK_LINK)
                                        val w = b.anchorWord(to).takeIf { it >= 0 } ?: b.anchorWord(to.substringBefore('#'))
                                        if (w >= 0) goWord(w) else showContents = true
                                        true
                                    }
                                    link != null -> { if (settings.linksInApp) peekUrl = link.href else openLink(link.href); true }
                                    settings.tapForBars -> { headerHidden = !headerHidden; true }
                                    else -> true
                                }
                            }
                            tv.onPaint = { a, bb, color ->
                                val next = Highlights.apply(video.highlights, d.words, d::plainText, a, bb, color, settings.highlightStyle) { x, y -> if (picturesOn) built?.let { ArticleDoc.picturesIn(it, x, y, tv.paintChars) }.orEmpty() else emptyList() }
                                app.library.edit(videoId) { it.copy(highlights = next) }
                                // You highlight what you are reading.
                                keepPlace(place.mark(minOf(a, bb)))
                                app.settings.update { s -> s.copy(highlightColor = color) }
                                // Open the note bar on the highlight that was just made, with handles on it.
                                val made = next.firstOrNull { it.w0 == minOf(a, bb) && it.w1 == maxOf(a, bb) }
                                editingId = made?.id
                                justMade = made?.id
                                if (made != null) tv.post { tv.startResize(made.id, made.w0..made.w1) }
                            }
                            tv.onResize = { id, a, bb ->
                                app.library.edit(videoId) { it.copy(highlights = Highlights.resize(it.highlights, d.words, d::plainText, id, a, bb)) }
                            }
                            tv.onErase = { a, bb ->
                                app.library.edit(videoId) { it.copy(highlights = Highlights.erase(it.highlights, d.words, d::plainText, a, bb)) }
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
                } else if (settled && built == null && bodyMissing) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("The text of this article is missing.", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            scope.launch {
                                runCatching { app.refresh(videoId) }.onSuccess { reloads++ }.onFailure { if (it is WebReader.Check) nav.openBrowser(video.meta.url, CHECK_NOTE) else snackbar.showSnackbar(HttpWords.error(it, "Could not read the page.")) }
                            }
                        }, shapes = ButtonDefaults.shapes()) { Text("Read the page again") }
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
                            scope.launch {
                                val r = snackbar.showSnackbar("Highlight deleted", actionLabel = "Undo", duration = androidx.compose.material3.SnackbarDuration.Short)
                                if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) app.library.edit(videoId) { v -> v.copy(highlights = v.highlights + h) }
                            }
                        },
                        onPlay = { if (h.w0 >= 0) tview?.scrollToWord(h.w0) },
                        onClose = { editingId = null },
                    )
                }
            }
        }

        // Bottom bar: highlights, how much is left, and Clip. It slides away while you read down.
        // The read aloud player sits on top of it. When the bar slides away, the player glides down with it,
        // on the same spring, so the two move as one.
        var barHeight by remember { mutableIntStateOf(0) }
        AnimatedVisibility(
            visible = !barsHidden && editingId == null,
            modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { if (it.height > 0) barHeight = it.height },
            enter = androidx.compose.animation.slideInVertically(spring(1f, 500f)) { it },
            exit = androidx.compose.animation.slideOutVertically(spring(1f, 500f)) { it },
        ) {
            ReadingBar(
                progress = progress,
                timeLeft = chapterLeft(heads, hereHead, lookWord, doc?.words?.size ?: 0, settings.timeLeftInPart)
                    ?: if (progress < 0.01f) "${video.meta.minutes} min read" else timeLeftLabel(progress, video.meta.words),
                onJump = { backTo = progress; showJump = true },
                showHighlights = false,
                highlights = video.highlights.size,
                onHighlights = { showHighlights = true },
                hasContents = heads.size >= 2,
                onContents = { showContents = true },
                hearing = hearingThis,
                canListen = listenDoc,
                onListen = { listenHere() },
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
        PageListenPlayer(pageListen, Modifier.align(Alignment.BottomCenter).padding(bottom = listenLift), showBar = editingId == null)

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
                place = placeHead, summary = contentsSummary(spot, video.meta.words, video.highlights.size, video.bookmarks.size),
                highlights = perHead,
                onGoPlace = if (spot > 0 && placeHead != hereHead) ({ showContents = false; goWord(spot) }) else null,
                onFindText = { q ->
                    showContents = false
                    searching = true
                    query = q
                    matchCount = tview?.search(q) ?: 0
                    matchAt = if (matchCount > 0) 0 else -1
                },
            ) { h ->
                showContents = false
                tview?.scrollToWord(h.word)
            }
        }


        // The top row: back, where it is from, find, and the menu. It slides away while you read down.
        AnimatedVisibility(
            visible = !barsHidden,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = statusTop),
            enter = androidx.compose.animation.slideInVertically(spring(1f, 600f)) { -it / 2 } + fadeIn(),
            exit = androidx.compose.animation.slideOutVertically(spring(1f, 600f)) { -it / 2 } + fadeOut(),
        ) {
            Row(Modifier.fillMaxWidth().onSizeChanged { if (it.height > 0) topRowHeight = it.height }.background(scheme.background).padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text(
                    if (video.meta.isBook) video.meta.title else video.meta.siteName, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall, color = scheme.onSurfaceVariant,
                )
                // A bookmark for this place: filled when the screen holds one. A tap adds it or takes it off.
                val markHere = video.bookmarks.firstOrNull { b -> atWord >= 0 && b.word in (atWord - 3)..(lookWord.coerceAtLeast(atWord) + 40) }
                IconButton(onClick = {
                    if (markHere != null) app.library.edit(videoId) { v -> v.copy(bookmarks = v.bookmarks.filterNot { it.id == markHere.id }) }
                    else addBookmark()
                }) { Icon(if (markHere != null) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (markHere != null) "Remove bookmark" else "Bookmark this place", tint = if (markHere != null) scheme.primary else scheme.onSurfaceVariant) }
                IconButton(onClick = { marksOnNotes = false; showMarks = true }) { Icon(Icons.Rounded.CollectionsBookmark, "Bookmarks and highlights") }
                IconButton(onClick = { searching = !searching }) { Icon(Icons.Rounded.Search, "Find in this article") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More") }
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
                            QuickAction("share", "Share", Icons.Rounded.Share) { menu = false; share() },
                            QuickAction("web", "Web page", Icons.Rounded.OpenInNew) { menu = false; openLink(video.meta.url) },
                        )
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
                                        scope.launch {
                                            runCatching { app.refresh(videoId) }
                                                .onSuccess { reloads++; snackbar.showSnackbar(if (video.meta.doc) "Read the file again." else "Read the page again.") }
                                                .onFailure { if (it is WebReader.Check) nav.openBrowser(video.meta.url, CHECK_NOTE) else snackbar.showSnackbar(HttpWords.error(it, "Could not read the page.")) }
                                        }
                                    },
                                )
                            },
                        )
                        ActionMenu(
                            quick, settings.quickButtons ?: listOf("find", "contents", "listen", "reading"),
                            onPicked = { keys -> app.settings.update { it.copy(quickButtons = keys) } },
                            pages = pages,
                            always = listOf("reading"),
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
                            onClick = { app.setDone(videoId, !video.done) },
                        )
                        ContextMenuItem(video.meta.id, video.highlights.any { it.text.isNotBlank() }) { menu = false }
                        MenuItem(
                            text = { Text("Show pictures") },
                            leadingIcon = { Icon(Icons.Rounded.Image, null) },
                            trailingIcon = { if (picturesOn) Icon(Icons.Rounded.Check, "On", tint = scheme.primary) },
                            onClick = { menu = false; togglePictures() },
                        )
                        MenuGroupRow("This $thing", Icons.Rounded.Sell, if (video.meta.url.isNotBlank()) "Share, tags, read it again" else "Tags, read it again") { open("item") }
                        }
                    }
                }
            }
        }


        // While the bars are hidden: only how far you are, small and faint.
        AnimatedVisibility(
            visible = barsHidden && settings.showProgressHidden && built != null && !heard.active,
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
                        val next = Highlights.addPicture(video.highlights, words, url, after, settings.highlightColor)
                        app.library.edit(videoId) { it.copy(highlights = next) }
                        val made = Highlights.ofPicture(next, url)
                        editingId = made?.id
                        justMade = made?.id
                    }
                } },
            )
        }

        // A PDF looked at as pages.
        if (showPages) {
            val pdf = DocStore.file(ctx, videoId)
            if (pdf != null && pdf.exists()) PdfPagesDialog(pdf, video.meta.title, onClose = { showPages = false })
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
        // "Back to 34%" after a jump, until you read on from the new place.
        val back = backTo
        if (back != null && kotlin.math.abs(back - progress) > 0.01f && !showJump) {
            BackToChip("Back to ${(back * 100).toInt()}%", onBack = { backTo = null; tview?.jumpToFraction(back) }, onClose = { backTo = null },
                modifier = Modifier.align(Alignment.TopCenter).padding(top = statusTop + 64.dp))
        }
        if (showMarks) MarksSheet(
            itemId = videoId,
            bookmarks = video.bookmarks, highlights = video.highlights,
            hereMarked = video.bookmarks.any { it.word == atWord.coerceAtLeast(0) },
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
            )
        }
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
                "Left" to timeLeftLabel(progress, video.meta.words),
                "Words" to "%,d".format(video.meta.words),
                if (pageCount > 0) "Pages" to "$pageCount" else null,
                "Highlights" to "${video.highlights.size}",
                "Notes" to "${video.highlights.count { it.note.isNotBlank() }}",
                "Bookmarks" to "${video.bookmarks.size}",
                if (video.startedAt > 0) "Started" to df.format(java.util.Date(video.startedAt)) else null,
                if (video.done) "Finished" to df.format(java.util.Date(video.doneAt)) else null,
            ), onDismiss = { showStats = false })
        }
        lookup?.let { (word, sentence) ->
            LookupSheet(word, sentence, video.meta.title, videoId, video.meta.lang.ifBlank { "en" },
                onOpenUrl = { url -> lookup = null; if (settings.linksInApp) peekUrl = url else openLink(url) }, onDismiss = { lookup = null })
        }
        translate?.let { t -> TranslateSheet(t, onOpenUrl = { url -> translate = null; openLink(url) }, onDismiss = { translate = null }) }
        coach?.let { (c, paint) -> ColourCoachSheet(c, onPaint = paint, onDismiss = { coach = null }) }

        // The link card goes over everything, the top bar too.
        LinkPeek(peekUrl, style.copy(topPx = -1), imageWidth, onClose = { peekUrl = null })

        PicturesPill(picturesLeft, Modifier.align(Alignment.BottomCenter).padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp))
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 72.dp),
        )
        // Speed reading and paragraph mode cover the page. Closing one leaves the page where you stopped.
        speedFrom?.let { from ->
            val d = doc
            if (d != null) {
                val words = remember(d) { d.words.map { d.text.substring(it.charStart, it.charEnd) } }
                SpeedReader(words, from, settings.speedReadWpm, onWpm = { w -> app.settings.update { it.copy(speedReadWpm = w) } }) { end ->
                    speedFrom = null
                    tview?.jumpToWord(end)
                }
            }
        }
        paraFrom?.let { from ->
            val paras = remember(built) { tview?.paragraphTexts().orEmpty().filter { it.isNotBlank() } }
            if (paras.isNotEmpty()) ParagraphReader(paras, from) { end -> paraFrom = null; tview?.followPara(end) }
            else paraFrom = null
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
        progress = tv.progress()
        settled = true
    }

    if (showSave) {
        SaveSheet(
            video = video,
            lines = remember(videoId, reloads) { app.library.loadBody(videoId)?.let { Markdown.from(it) }.orEmpty() },
            onDismiss = { showSave = false },
            onDone = { message, ok ->
                showSave = false
                if (ok) app.library.edit(videoId) { it.copy(clippedAt = System.currentTimeMillis()) }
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
                if (h.w0 >= 0) tview?.scrollToWord(h.w0)
            },
        )
    }
    if (showActions) VideoActionsSheet(videoId, onDismiss = { showActions = false })
}

/** A small button that floats over the text. It casts a shadow, so it never reads as part of the page. */
@Composable
private fun FloatingPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 6.dp) {
        Row(Modifier.padding(start = 14.dp, end = 18.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

private fun Color.luminanceApprox(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

// ---------- highlights sheet ----------

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HighlightsSheet(video: Article, onDismiss: () -> Unit, onJump: (Highlight) -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snackbar = remember { SnackbarHostState() }
    val scheme = MaterialTheme.colorScheme
    var find by remember { mutableStateOf("") }
    var colors by remember { mutableStateOf(emptySet<Int>()) }
    var onlyNotes by remember { mutableStateOf(false) }
    var newest by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    val all = video.highlights.filter { it.text.isNotBlank() || it.note.isNotBlank() }
    val used = remember(all) { all.map { it.color }.distinct().sorted() }
    val ordered = remember(all, find, colors, onlyNotes, newest) {
        all.filter { (colors.isEmpty() || it.color in colors) && (!onlyNotes || it.note.isNotBlank()) && matchesQuery(find, it.text, it.note, it.tags.joinToString(" ")) }
            .let { l -> if (newest) l.sortedByDescending { it.createdAt } else l.sortedBy { it.startSec } }
    }
    val tokens = find.trim().split(' ').filter { it.isNotEmpty() }
    fun change(h: Highlight, block: (Highlight) -> Highlight) =
        app.library.edit(video.meta.id) { v -> v.copy(highlights = v.highlights.map { if (it.id == h.id) block(it) else it }) }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Box {
            Column(Modifier.padding(bottom = 24.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (all.isEmpty()) "No highlights yet" else "Highlights", style = MaterialTheme.typography.titleLarge)
                        if (all.isNotEmpty()) Text(
                            listOfNotNull("${all.size} in all", all.count { it.note.isNotBlank() }.takeIf { it > 0 }?.let { "$it with notes" }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                        )
                    }
                    if (all.size > 1) TextButton(onClick = { newest = !newest }) { Text(if (newest) "Newest first" else "In order") }
                }
                if (all.isEmpty()) {
                    Text(
                        "Hold a word in the article. Drag the handles to take more, then pick a colour.",
                        Modifier.padding(horizontal = 24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                } else {
                    SearchField(find, { find = it }, "Search words, notes and tags")
                    // Narrow by colour or to the ones with a note. Only colours in use are shown.
                    androidx.compose.foundation.layout.FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (used.size > 1) used.forEach { i ->
                            val c = HighlightColors.getOrNull(i) ?: return@forEach
                            androidx.compose.material3.FilterChip(
                                selected = i in colors,
                                onClick = { colors = if (i in colors) colors - i else colors + i },
                                label = { Text(c.name) },
                                leadingIcon = { Box(Modifier.size(12.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(c.ui))) },
                            )
                        }
                        if (all.any { it.note.isNotBlank() }) androidx.compose.material3.FilterChip(
                            selected = onlyNotes, onClick = { onlyNotes = !onlyNotes }, label = { Text("With notes") },
                        )
                    }
                }
                if (all.isNotEmpty() && ordered.isEmpty()) Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                    Text("Nothing matches.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    TextButton(onClick = { find = ""; colors = emptySet(); onlyNotes = false }) { Text("Clear search and filters") }
                }
                LazyColumn(Modifier.weight(1f, fill = false), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp)) {
                    itemsIndexed(ordered, key = { _, h -> h.id }) { _, h ->
                        val accent = Color(HighlightColors.getOrNull(h.color)?.ui ?: 0xFFF2C14E)
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(scheme.surfaceContainer)
                                .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                        ) {
                            Box(Modifier.width(4.dp).fillMaxHeight().background(accent))
                            Column(Modifier.weight(1f).padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (h.text.isNotBlank()) Text(
                                    marked(h.text, tokens, scheme.primary),
                                    Modifier.clickable(onClickLabel = "Go to this highlight") { onJump(h) },
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                if (editing == h.id) {
                                    var note by remember(h.id) { mutableStateOf(h.note) }
                                    SaveWhenIdle(note, h.note) { n -> change(h) { it.copy(note = n) } }
                                    OutlinedTextField(
                                        value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text("Add a note") }, textStyle = MaterialTheme.typography.bodyMedium,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                } else if (h.note.isNotBlank()) Text(
                                    marked(h.note, tokens, scheme.primary),
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(scheme.surfaceContainerHighest)
                                        .clickable(onClickLabel = "Change the note") { editing = h.id }.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodyMedium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                )
                                if (h.tags.isNotEmpty()) Text(
                                    h.tags.joinToString(" ") { "#$it" }, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        listOf(Place.label(h.startSec, video.meta.words), shortDate(h.createdAt)).filter { it.isNotBlank() }.joinToString(" · "),
                                        Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1,
                                    )
                                    if (editing != h.id && h.note.isBlank()) TextButton(onClick = { editing = h.id }) { Text("Add note") }
                                    var menu by remember(h.id) { mutableStateOf(false) }
                                    Box {
                                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More for this highlight") }
                                        DrawerMenu(expanded = menu, onDismissRequest = { menu = false }, shape = RoundedCornerShape(20.dp)) {
                                            ColorDots(h.color, Modifier.padding(horizontal = 8.dp)) { i -> change(h) { it.copy(color = i) }; menu = false }
                                            MenuItem(text = { Text("Go to it") }, onClick = { menu = false; onJump(h) })
                                            MenuItem(text = { Text("Delete") }, onClick = {
                                                menu = false
                                                app.library.edit(video.meta.id) { v -> v.copy(highlights = v.highlights.filterNot { it.id == h.id }) }
                                                scope.launch {
                                                    val r = snackbar.showSnackbar("Highlight deleted", actionLabel = "Undo", duration = androidx.compose.material3.SnackbarDuration.Short)
                                                    if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) app.library.edit(video.meta.id) { v -> v.copy(highlights = v.highlights + h) }
                                                }
                                            })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
        }
    }
}

/** Pictures going in: they wait while you scroll, so this shows they are still coming. Left and total in [state]. */
@Composable
private fun PicturesPill(state: androidx.compose.runtime.State<Pair<Int, Int>>, modifier: Modifier) {
    val (picLeft, picTotal) = state.value
    AnimatedVisibility(
        visible = picLeft > 0 && picTotal >= 4,
        modifier = modifier,
        enter = androidx.compose.animation.slideInVertically { it } + fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { it } + fadeOut(),
    ) {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.CircularProgressIndicator(
                    progress = { if (picTotal > 0) 1f - picLeft.toFloat() / picTotal else 0f },
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.inversePrimary,
                    trackColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.25f),
                )
                Spacer(Modifier.width(10.dp))
                Text("Pictures ${picTotal - picLeft} of $picTotal", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

}

/** [text] with each searched word marked, so you can see why it matched. */
private fun marked(text: String, tokens: List<String>, color: Color): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        append(text)
        for (t in tokens) {
            var i = text.indexOf(t, 0, ignoreCase = true)
            while (i >= 0) {
                addStyle(androidx.compose.ui.text.SpanStyle(color = color, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, background = color.copy(alpha = 0.16f)), i, i + t.length)
                i = text.indexOf(t, i + t.length, ignoreCase = true)
            }
        }
    }

/** "3 Dec" for a date this year, "3 Dec 2025" for an older one. Blank when not known. */
private fun shortDate(ms: Long): String {
    if (ms <= 0) return ""
    val then = java.util.Calendar.getInstance().apply { timeInMillis = ms }
    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val f = if (then.get(java.util.Calendar.YEAR) == year) "d MMM" else "d MMM yyyy"
    return java.text.SimpleDateFormat(f, java.util.Locale.getDefault()).format(java.util.Date(ms))
}

/** The text view lays its words out a frame or two after it gets them. Before that it has no line positions. */
private suspend fun settleText() = repeat(3) { androidx.compose.runtime.withFrameNanos { } }

/** Saves typed text shortly after typing stops, and once more when the box goes away. */
@Composable
private fun SaveWhenIdle(text: String, saved: String, onSave: (String) -> Unit) {
    LaunchedEffect(text) { if (text != saved) { delay(450); onSave(text) } }
    val latest by androidx.compose.runtime.rememberUpdatedState(text)
    val stored by androidx.compose.runtime.rememberUpdatedState(saved)
    val save by androidx.compose.runtime.rememberUpdatedState(onSave)
    DisposableEffect(Unit) { onDispose { if (latest != stored) save(latest) } }
}

/**
 * Note editor for one highlight. It sits on the keyboard and pushes the text up, so the words you marked stay in view.
 * One slim field, then one row of buttons. The colours open only when you ask.
 */
@Composable
private fun HighlightNoteBar(
    itemId: String,
    h: Highlight,
    focusNow: Boolean = false,
    onNote: (String) -> Unit,
    tags: List<String>,
    onTags: (List<String>) -> Unit,
    vault: String?,
    suggestTags: List<String>,
    onTyping: (Boolean) -> Unit,
    onColor: (Int) -> Unit,
    onStyle: (Int) -> Unit,
    onDelete: () -> Unit,
    onPlay: () -> Unit,
    onClose: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var text by remember(h.id) { mutableStateOf(h.note) }
    var tagMode by remember(h.id) { mutableStateOf(false) }
    var colorOpen by remember(h.id) { mutableStateOf(false) }
    var newTag by remember(h.id) { mutableStateOf("") }
    var linking by remember(h.id) { mutableStateOf(false) }
    var noteFocus by remember(h.id) { mutableStateOf(false) }
    // Playback stays paused for the whole note: the box, the tag entry and the link picker. Only leaving all of them lets it go on.
    LaunchedEffect(noteFocus, tagMode, linking) { onTyping(noteFocus || tagMode || linking) }
    // True when the picker was opened by typing [[, so the typed brackets are replaced and not doubled.
    var linkTyped by remember(h.id) { mutableStateOf(false) }
    fun addTag(raw: String) {
        val t = raw.trim().removePrefix("#").replace(' ', '-')
        if (t.isNotEmpty() && tags.none { it.equals(t, true) }) onTags(tags + t)
        newTag = ""
    }
    androidx.compose.runtime.key(h.id) { SaveWhenIdle(text, h.note, onNote) }
    val tone = HighlightColors.getOrNull(h.color)?.ui?.let { Color(it) } ?: scheme.primary
    val circle = androidx.compose.foundation.shape.CircleShape
    // Like a notes app: roomy by default. With the keyboard up the box still leaves a few lines of the text above it.
    val screenDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val imeUp = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    val fieldMax = (screenDp * (if (imeUp) 0.2f else 0.36f)).dp

    Column(
        Modifier.fillMaxWidth().background(scheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
    ) {
        androidx.compose.material3.HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
        Column(Modifier.padding(horizontal = 12.dp).padding(top = 2.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.padding(start = 4.dp).width(3.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(tone))
                Text(
                    h.text.ifBlank { "Note" },
                    Modifier.weight(1f).padding(horizontal = 10.dp),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
                IconButton(onClick = { onNote(text); onClose() }) { Icon(Icons.Rounded.Check, "Done", tint = scheme.primary) }
            }
            app.obsi.core.ui.HighlightAbout(itemId, h)
            val noteFocusReq = remember(h.id) { androidx.compose.ui.focus.FocusRequester() }
            val keys = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
            // A new highlight with "Write a note right away" on: the note box takes the keyboard, so the keyboard's mic is one tap away.
            LaunchedEffect(h.id, focusNow) {
                if (focusNow) { kotlinx.coroutines.delay(300); runCatching { noteFocusReq.requestFocus() }; keys?.show() }
            }
            androidx.compose.foundation.text.BasicTextField(
                value = text,
                onValueChange = { v ->
                    // Typing [[ opens the note picker, like in Obsidian.
                    if (vault != null && v.endsWith("[[") && !text.endsWith("[[")) { linkTyped = true; linking = true }
                    text = v
                },
                modifier = Modifier.fillMaxWidth().heightIn(max = fieldMax).focusRequester(noteFocusReq).onFocusChanged { noteFocus = it.isFocused },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
                minLines = 3,
                maxLines = 12,
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().background(scheme.surfaceContainerHighest, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
                        if (text.isEmpty()) Text(
                            if (vault != null) "Add a note. Type [[ to link" else "Add a note",
                            style = MaterialTheme.typography.bodyLarge, color = scheme.outline,
                        )
                        inner()
                    }
                },
            )
            if (tags.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tags.forEach { t ->
                    androidx.compose.material3.InputChip(
                        selected = false, onClick = { onTags(tags - t) },
                        label = { Text("#$t") }, trailingIcon = { Icon(Icons.Rounded.Close, "Remove $t", Modifier.size(16.dp)) },
                    )
                }
            }
            if (tagMode) {
                PillField(
                    newTag, { newTag = it }, "Add a tag", onDone = { addTag(newTag) },
                    trailing = { if (newTag.isNotBlank()) IconButton(onClick = { addTag(newTag) }) { Icon(Icons.Rounded.Check, "Add tag") } },
                )
                val near = suggestTags.filter { s -> tags.none { it.equals(s, true) } && (newTag.isBlank() || s.contains(newTag.removePrefix("#"), true)) }.take(8)
                if (near.isNotEmpty()) androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(near, key = { "nt$it" }) { s -> androidx.compose.material3.FilterChip(selected = false, onClick = { addTag(s) }, label = { Text("#$s") }) }
                }
            }
            TagIdeasRow(h.text, suggestTags, tags, { addTag(it) }, open = tagMode, note = text, writing = (noteFocus && imeUp) || linking)
            if (colorOpen) {
                ColourPicker(h.color, h.text, Modifier.fillMaxWidth()) { onColor(it); colorOpen = false }
                // Fill, underline or a wavy line, like a pen on paper.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    listOf("Fill", "Underline", "Wavy").forEachIndexed { i, label ->
                        androidx.compose.material3.FilterChip(h.style == i, { onStyle(i) }, { Text(label) })
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(circle).clickable(onClickLabel = "Change the colour") { colorOpen = !colorOpen },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(22.dp).clip(circle).background(tone).border(2.dp, scheme.onSurface.copy(alpha = if (colorOpen) 0.9f else 0.35f), circle))
                }
                IconButton(onClick = { tagMode = !tagMode }, Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Sell, "Tags", tint = if (tagMode || tags.isNotEmpty()) scheme.primary else scheme.onSurfaceVariant)
                }
                if (vault != null) IconButton(onClick = { linkTyped = false; linking = true }, Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Link, "Link a note", tint = scheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                // Only highlights you pick come up in Review.
                val reviews = LocalApp.current.reviews
                val picked = reviews.cards.collectAsState().value[h.id]?.let { it.chosen && !it.dropped } == true
                androidx.compose.material3.FilterChip(
                    selected = picked, onClick = { reviews.choose(h.id, !picked) },
                    label = { Text(if (picked) "Memorizing" else "Memorize") },
                    leadingIcon = { Icon(if (picked) Icons.Rounded.Check else androidx.compose.material.icons.Icons.Rounded.Style, null, Modifier.size(18.dp)) },
                )
                IconButton(onClick = onPlay, Modifier.size(40.dp)) { Icon(Icons.Rounded.PlayArrow, "Play from here", tint = scheme.onSurfaceVariant) }
                IconButton(onClick = onDelete, Modifier.size(40.dp)) { Icon(Icons.Rounded.Delete, "Remove highlight", tint = scheme.onSurfaceVariant) }
            }
        }
    }

    if (linking && vault != null) OmniSheet(
        vault = vault, title = "Link a note",
        kinds = setOf(app.obsi.core.data.OmniKind.Note),
        onPick = { item ->
            val name = item.title
            text = (if (linkTyped && text.endsWith("[[")) text.removeSuffix("[[") else text.trimEnd() + (if (text.isBlank()) "" else " ")) + "[[$name]]"
            linking = false
        },
        onDismiss = { linking = false },
    )
}

/** Search box for the transcript in front of you. Shows how many matches and steps between them. */
@Composable
private fun FindBar(query: String, count: Int, at: Int, onQuery: (String) -> Unit, onStep: (Int) -> Unit, onClose: () -> Unit) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
            placeholder = { Text("Find in this article") },
            shape = RoundedCornerShape(50),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onStep(1) }),
        )
        Text(
            if (query.trim().length < 2) "" else if (count == 0) "None" else "${at + 1}/$count",
            Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = { onStep(-1) }, enabled = count > 0) { Icon(Icons.Rounded.KeyboardArrowUp, "Previous match") }
        IconButton(onClick = { onStep(1) }, enabled = count > 0) { Icon(Icons.Rounded.KeyboardArrowDown, "Next match") }
        IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close search") }
    }
}



/**
 * "8 min left in chapter" for a long text with chapters, or null to use the time left in the whole text.
 * With [inPart], a book whose headings have more than one level counts to the end of the part it is in, the
 * top level, and names it: "40 min left in Genesis".
 */
internal fun chapterLeft(heads: List<Heading>, here: Int, word: Int, total: Int, inPart: Boolean = false): String? {
    if (heads.size < 3 || here < 0 || word < 0) return null
    val top = heads.minOf { it.level }
    if (inPart && heads.any { it.level > top }) {
        val start = (here downTo 0).firstOrNull { heads[it].level == top }
        if (start != null) {
            val end = heads.drop(start + 1).firstOrNull { it.level <= top }?.word ?: total
            val left = ((end - word).coerceAtLeast(0) + 229) / 230
            val name = heads[start].text.replace(Regex("\\s+"), " ").take(28)
            return if (left <= 0) null else "$left min left in $name"
        }
    }
    val end = heads.getOrNull(here + 1)?.word ?: total
    val left = ((end - word).coerceAtLeast(0) + 229) / 230
    return if (left <= 0) null else "$left min left in chapter"
}

/** About two screens of words. A move this short is reading on; a longer one is a jump away. */

/** One line for the top of Contents: how far you are, the time left, and what you marked. */
internal fun contentsSummary(spot: Int, words: Int, highlights: Int, bookmarks: Int): String {
    val parts = ArrayList<String>()
    if (words > 0) {
        val at = spot.coerceIn(0, words)
        parts += "${at * 100 / words}% read"
        val min = (words - at + 229) / 230
        if (min > 0) parts += if (min >= 60) "${min / 60} h ${min % 60} min left" else "$min min left"
    }
    if (highlights > 0) parts += if (highlights == 1) "1 highlight" else "$highlights highlights"
    if (bookmarks > 0) parts += if (bookmarks == 1) "1 bookmark" else "$bookmarks bookmarks"
    return parts.joinToString(" · ")
}
