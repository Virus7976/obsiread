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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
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

// The reader's smaller parts: the floating buttons, the highlights sheet, the note bar and the find bar.

@Composable
internal fun FloatingPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 6.dp) {
        Row(Modifier.padding(start = 14.dp, end = 18.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

internal fun Color.luminanceApprox(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

// ---------- highlights sheet ----------

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun HighlightsSheet(video: Article, onDismiss: () -> Unit, onJump: (Highlight) -> Unit) {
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
                        // The highlight's menu: the dots button, or a hold on its words.
                        var menu by remember(h.id) { mutableStateOf(false) }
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
                                    Modifier.combinedClickable(
                                        onClickLabel = "Go to this highlight", onClick = { onJump(h) },
                                        onLongClickLabel = "Highlight actions", onLongClick = { menu = true },
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                if (editing == h.id) {
                                    var note by remember(h.id) { mutableStateOf(h.note) }
                                    SaveWhenIdle(note, h.note) { n -> change(h) { it.copy(note = n) } }
                                    // The app's one text box. It takes the keyboard as it opens; the tick closes it
                                    // (the note is saved as you type, and once more as it closes).
                                    val noteFocus = remember(h.id) { androidx.compose.ui.focus.FocusRequester() }
                                    LaunchedEffect(h.id) { runCatching { noteFocus.requestFocus() } }
                                    ObsiField(
                                        value = note, onValueChange = { note = it }, label = "Note",
                                        modifier = Modifier.focusRequester(noteFocus),
                                        placeholder = "Add a note", singleLine = false, minLines = 2,
                                        trailing = { IconButton(onClick = { editing = null }) { Icon(Icons.Rounded.Check, "Done") } },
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
                                    Box {
                                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More for this highlight") }
                                        DrawerMenu(expanded = menu, onDismissRequest = { menu = false }, shape = RoundedCornerShape(20.dp)) {
                                            ColorDots(h.color, Modifier.padding(horizontal = 8.dp)) { i -> change(h) { it.copy(color = i) }; menu = false }
                                            MenuItem(text = { Text("Go to it") }, onClick = { menu = false; onJump(h) })
                                            if (editing != h.id) MenuItem(text = { Text(if (h.note.isBlank()) "Add note" else "Change note") }, onClick = { menu = false; editing = h.id })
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

/**
 * Pictures going in: they wait while you scroll, so this shows they are still coming. Left and total in [state].
 * Quiet, in the page's own colours. A tap or a swipe tucks it into the menu button ([onTuck]); it also tucks
 * itself away after a few seconds. Then [PicturesRing] on the menu button shows the rest.
 */
@Composable
internal fun PicturesPill(state: androidx.compose.runtime.State<Pair<Int, Int>>, tucked: Boolean, onTuck: () -> Unit, modifier: Modifier) {
    val (picLeft, picTotal) = state.value
    val showing = picLeft > 0 && picTotal >= 4
    androidx.compose.runtime.LaunchedEffect(showing, tucked) { if (showing && !tucked) { kotlinx.coroutines.delay(4_000); onTuck() } }
    AnimatedVisibility(
        visible = showing && !tucked,
        modifier = modifier,
        enter = androidx.compose.animation.slideInVertically { it } + fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { -it } + fadeOut(),
    ) {
        val scheme = MaterialTheme.colorScheme
        androidx.compose.material3.Surface(
            onClick = onTuck,
            modifier = Modifier.pointerInput(Unit) { detectVerticalDragGestures { _, d -> if (kotlin.math.abs(d) > 6f) onTuck() } },
            shape = RoundedCornerShape(50),
            color = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            shadowElevation = 6.dp,
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.CircularProgressIndicator(
                    progress = { if (picTotal > 0) 1f - picLeft.toFloat() / picTotal else 0f },
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.5.dp,
                    color = scheme.primary,
                    trackColor = scheme.onSurface.copy(alpha = 0.15f),
                )
                Spacer(Modifier.width(10.dp))
                Text("Pictures ${picTotal - picLeft} of $picTotal", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

}

/** The menu button, with a thin ring round it while pictures still go in after the pill was tucked away. */
@Composable
internal fun PicturesRing(state: androidx.compose.runtime.State<Pair<Int, Int>>, tucked: Boolean, content: @Composable () -> Unit) {
    val (picLeft, picTotal) = state.value
    Box(contentAlignment = Alignment.Center) {
        content()
        AnimatedVisibility(tucked && picLeft > 0 && picTotal >= 4, enter = fadeIn(), exit = fadeOut()) {
            androidx.compose.material3.CircularProgressIndicator(
                progress = { if (picTotal > 0) 1f - picLeft.toFloat() / picTotal else 0f },
                modifier = Modifier.size(34.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
            )
        }
    }
}

/** [text] with each searched word marked, so you can see why it matched. */
internal fun marked(text: String, tokens: List<String>, color: Color): androidx.compose.ui.text.AnnotatedString =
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

/**
 * "3 Dec" for a date this year, "3 Dec 2025" for an older one, in this phone's own order and words
 * ("Dec 3" in the US, "3 déc." in French). Blank when not known.
 */
internal fun shortDate(ms: Long): String {
    if (ms <= 0) return ""
    val then = java.util.Calendar.getInstance().apply { timeInMillis = ms }
    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val locale = java.util.Locale.getDefault()
    val f = android.text.format.DateFormat.getBestDateTimePattern(locale, if (then.get(java.util.Calendar.YEAR) == year) "dMMM" else "dMMMyyyy")
    return java.text.SimpleDateFormat(f, locale).format(java.util.Date(ms))
}

/** The text view lays its words out a frame or two after it gets them. Before that it has no line positions. */
internal suspend fun settleText() = repeat(3) { androidx.compose.runtime.withFrameNanos { } }

/** Saves typed text shortly after typing stops, and once more when the box goes away. */
@Composable
internal fun SaveWhenIdle(text: String, saved: String, onSave: (String) -> Unit) {
    LaunchedEffect(text) { if (text != saved) { delay(450); onSave(text) } }
    val latest by androidx.compose.runtime.rememberUpdatedState(text)
    val stored by androidx.compose.runtime.rememberUpdatedState(saved)
    val save by androidx.compose.runtime.rememberUpdatedState(onSave)
    DisposableEffect(Unit) { onDispose { if (latest != stored) save(latest) } }
}

/** Search box for the transcript in front of you. Shows how many matches and steps between them. */
@Composable
internal fun FindBar(query: String, count: Int, at: Int, onQuery: (String) -> Unit, onStep: (Int) -> Unit, onClose: () -> Unit, noun: String = "article", onList: (() -> Unit)? = null) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        Modifier.fillMaxWidth().padding(end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The one search box of the app. The arrows step between matches.
        SearchField(query, onQuery, "Find in this $noun", Modifier.weight(1f).focusRequester(focus))
        // A tap on the count lists every match, with the words around it.
        Text(
            if (query.trim().length < 2) "" else if (count == 0) "None" else "${at + 1}/$count",
            Modifier.clip(RoundedCornerShape(8.dp))
                .then(if (count > 0 && onList != null) Modifier.clickable(onClickLabel = "Show all matches", onClick = onList) else Modifier)
                .padding(horizontal = 8.dp, vertical = 6.dp),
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
internal fun chapterLeft(heads: List<Heading>, here: Int, word: Int, total: Int, inPart: Boolean = false, wpm: Int = 230): String? {
    if (heads.size < 3 || here < 0 || word < 0) return null
    val top = heads.minOf { it.level }
    if (inPart && heads.any { it.level > top }) {
        val start = (here downTo 0).firstOrNull { heads[it].level == top }
        if (start != null) {
            val end = heads.drop(start + 1).firstOrNull { it.level <= top }?.word ?: total
            val left = ((end - word).coerceAtLeast(0) + wpm - 1) / wpm
            val name = heads[start].text.replace(Regex("\\s+"), " ").take(28)
            return if (left <= 0) null else "${minutesLabel(left)} left in $name"
        }
    }
    val end = heads.getOrNull(here + 1)?.word ?: total
    val left = ((end - word).coerceAtLeast(0) + wpm - 1) / wpm
    return if (left <= 0) null else "${minutesLabel(left)} left in chapter"
}

/** About two screens of words. A move this short is reading on; a longer one is a jump away. */

/** One line for the top of Contents: how far you are, the time left, and what you marked. */
internal fun contentsSummary(spot: Int, words: Int, highlights: Int, bookmarks: Int, wpm: Int = 230): String {
    val parts = ArrayList<String>()
    if (words > 0) {
        val at = spot.coerceIn(0, words)
        parts += "${at * 100 / words}% read"
        val min = (words - at + wpm - 1) / wpm
        if (min > 0) parts += "${minutesLabel(min)} left"
    }
    if (highlights > 0) parts += if (highlights == 1) "1 highlight" else "$highlights highlights"
    if (bookmarks > 0) parts += if (bookmarks == 1) "1 bookmark" else "$bookmarks bookmarks"
    return parts.joinToString(" · ")
}

/**
 * Your own reading speed in words a minute, once there is enough of it to go on (ten minutes read), kept
 * between 120 and 600. Else the usual 230.
 */
internal fun readingWpm(readMs: Long, wordsRead: Int): Int {
    if (readMs < 10 * 60_000L || wordsRead <= 0) return 230
    val wpm = (wordsRead / (readMs / 60_000.0)).toInt()
    // Far outside a reading speed means a jump, not reading (opened in the middle, or left open a day).
    return if (wpm in 120..600) wpm else 230
}

/** A quote to share: the words in quote marks, then where they are from, then the link when there is one. */
internal fun quoteText(text: String, title: String, author: String, url: String): String {
    val from = listOf(title.trim(), author.trim()).filter { it.isNotEmpty() }.joinToString(", ")
    return buildString {
        append('\u201C').append(text.trim()).append('\u201D')
        if (from.isNotEmpty()) append("\n\n").append(from)
        if (url.isNotBlank() && url.startsWith("http")) append("\n").append(url.trim())
    }
}

/** The bookmark on the screen now, the same for the top bar and the Bookmarks sheet: from the top line to the line a third down. */
internal fun bookmarkHere(marks: List<Bookmark>, top: Int, look: Int): Bookmark? =
    if (top < 0) null else marks.firstOrNull { it.word in (top - 3)..(look.coerceAtLeast(top) + 40) }

/** The link in the word from [wordStart] to [wordEnd], the one under [tap] first. Null when there is none. */
internal fun pickLink(styles: List<app.obsi.core.data.Styled>, wordStart: Int, wordEnd: Int, tap: Int): app.obsi.core.data.Styled? {
    var any: app.obsi.core.data.Styled? = null
    for (st in styles) {
        if (st.kind != "link" || st.range.first >= wordEnd || st.range.last < wordStart) continue
        if (tap in st.range || (tap - 1) in st.range) return st
        if (any == null) any = st
    }
    return any
}

internal fun linkAt(b: app.obsi.core.data.ArticleDoc.Built, d: app.obsi.core.data.TranscriptDoc, w: Int, tap: Int): app.obsi.core.data.Styled? {
    val wd = d.words.getOrNull(w) ?: return null
    return pickLink(b.styles, wd.charStart, wd.charEnd, tap)
}

/** A footnote shown over the page: its words, and the word where it sits in the text. */
internal data class Footnote(val text: String, val word: Int)

/**
 * The note a link from word [from] points to at word [target], to show over the page. Null when it is
 * better to go there: it is close by, it is a heading (a chapter, not a note), or it is long.
 */
internal fun footnoteAt(d: app.obsi.core.data.TranscriptDoc, heads: List<Heading>, target: Int, from: Int): Footnote? {
    if (kotlin.math.abs(target - from) < 300) return null
    val pi = d.paras.indexOfLast { it.firstWord in 0..target }
    val p = d.paras.getOrNull(pi) ?: return null
    fun isHead(q: app.obsi.core.data.Para) = heads.any { it.word in q.firstWord..q.lastWord }
    fun textOf(q: app.obsi.core.data.Para) = d.text.substring(q.charStart.coerceIn(0, d.text.length), q.charEnd.coerceIn(0, d.text.length)).trim()
    if (isHead(p)) return null
    var text = textOf(p)
    // Only the note's number on its own line: its words are in the next paragraph.
    if (text.length < 12) d.paras.getOrNull(pi + 1)?.takeIf { !isHead(it) }?.let { text = "$text ${textOf(it)}".trim() }
    if (text.isBlank() || text.length > 1200) return null
    return Footnote(text, target)
}

/** A footnote over the page, so reading it never loses your place. "Go to note" goes to it in the text. */
@Composable
internal fun FootnoteSheet(note: Footnote, onGo: () -> Unit, onDismiss: () -> Unit) {
    SmoothSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(
                note.text,
                Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onGo, modifier = Modifier.align(Alignment.End)) { Text("Go to note") }
        }
    }
}

/** One match of Find, with the words around it and the chapter it is in. */
internal data class FoundLine(val index: Int, val before: String, val match: String, val after: String, val chapter: String?)

/** Up to [max] matches as lines to list: about [room] letters each side of the match. */
internal fun foundLines(text: String, starts: List<Int>, length: Int, heads: List<Heading>, wordAt: (Int) -> Int, max: Int = 500, room: Int = 40): List<FoundLine> =
    starts.take(max).indices.map { i -> foundLine(text, starts, i, length, heads, wordAt, room) }

/** Match number [i] as a line to list: about [room] letters each side of the match. Made only when shown. */
internal fun foundLine(text: String, starts: List<Int>, i: Int, length: Int, heads: List<Heading>, wordAt: (Int) -> Int, room: Int = 40): FoundLine {
    val a = starts[i]
    val b = (a + length).coerceAtMost(text.length)
    // Cut at a space on each side, so no word shows half.
    val from = (a - room).coerceAtLeast(0).let { f -> if (f > 0 && !text[f - 1].isWhitespace()) text.indexOf(' ', f).takeIf { it in f until a }?.plus(1) ?: f else f }
    val to = (b + room).coerceAtMost(text.length).let { t -> if (t < text.length && !text[t].isWhitespace()) text.lastIndexOf(' ', t).takeIf { it > b } ?: t else t }
    fun clean(x: String) = x.replace(Regex("\\s+"), " ")
    val w = wordAt(a)
    return FoundLine(
        i,
        (if (from > 0) "\u2026" else "") + clean(text.substring(from, a)).trimStart(),
        text.substring(a, b),
        clean(text.substring(b, to)).trimEnd() + if (to < text.length) "\u2026" else "",
        heads.lastOrNull { it.word <= w }?.text,
    )
}

/** Every match of Find in a list. A tap goes to that one. */
@Composable
internal fun FoundSheet(total: Int, at: Int, lineAt: (Int) -> FoundLine, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Every match is listed. A line is made only as it scrolls into view, so a book with thousands of matches opens at once.
    val made = remember(lineAt) { HashMap<Int, FoundLine>() }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
        Text(
            if (total == 1) "1 match" else "$total matches",
            Modifier.padding(horizontal = 24.dp).padding(bottom = 8.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        val list = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = at.coerceIn(0, (total - 1).coerceAtLeast(0)))
        androidx.compose.foundation.lazy.LazyColumn(state = list, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            items(total) { i ->
                val l = made.getOrPut(i) { lineAt(i) }
                Column(
                    Modifier.fillMaxWidth().clickable { onPick(l.index) }
                        .background(if (l.index == at) scheme.secondaryContainer.copy(alpha = 0.5f) else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                ) {
                    l.chapter?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = scheme.primary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                    Text(
                        androidx.compose.ui.text.buildAnnotatedString {
                            append(l.before)
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, background = scheme.primary.copy(alpha = 0.16f)))
                            append(l.match)
                            pop()
                            append(l.after)
                        },
                        style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
