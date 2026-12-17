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
internal fun PicturesPill(state: androidx.compose.runtime.State<Pair<Int, Int>>, modifier: Modifier) {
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

/** "3 Dec" for a date this year, "3 Dec 2025" for an older one. Blank when not known. */
internal fun shortDate(ms: Long): String {
    if (ms <= 0) return ""
    val then = java.util.Calendar.getInstance().apply { timeInMillis = ms }
    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val f = if (then.get(java.util.Calendar.YEAR) == year) "d MMM" else "d MMM yyyy"
    return java.text.SimpleDateFormat(f, java.util.Locale.getDefault()).format(java.util.Date(ms))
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

/**
 * Note editor for one highlight. It sits on the keyboard and pushes the text up, so the words you marked stay in view.
 * One slim field, then one row of buttons. The colours open only when you ask.
 */
@Composable
internal fun HighlightNoteBar(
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
internal fun FindBar(query: String, count: Int, at: Int, onQuery: (String) -> Unit, onStep: (Int) -> Unit, onClose: () -> Unit) {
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
