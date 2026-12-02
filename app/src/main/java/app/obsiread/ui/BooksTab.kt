package app.obsiread.ui

import app.obsi.core.ui.Report
import app.obsi.core.ui.Reports
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.obsi.core.ui.minutesLabel
import app.obsi.core.ui.sortedFor
import app.obsi.core.ui.BackRow
import app.obsi.core.ui.PickItem
import app.obsi.core.ui.QuickPick
import app.obsi.core.ui.SmoothSheet
import app.obsi.core.ui.readTimeLabel
import app.obsiread.data.Article
import kotlinx.coroutines.launch

/** What the Books tab shows: its view, the folder, author or series you opened, and how books are sorted. */
class BooksState(
    val view: MutableState<String>,
    val folder: MutableState<String>,
    val author: MutableState<String?>,
    val series: MutableState<String?>,
    val sort: MutableState<String>,
    /** Which way the sort runs; see [SortChoice.firstDown]. */
    val down: MutableState<Boolean>,
    val status: MutableState<String>,
    val addOpen: MutableState<Boolean>,
    val bookFor: MutableState<String?>,
    /** What the last Readest import did, shown until you close it. */
    val report: MutableState<String?>,
) {
    /** True when something is opened inside the tab, so Back closes it first. */
    val deep: Boolean get() = folder.value.isNotEmpty() || author.value != null || series.value != null

    fun back() {
        when {
            author.value != null -> author.value = null
            series.value != null -> series.value = null
            folder.value.isNotEmpty() -> folder.value = folder.value.substringBeforeLast('/', "")
        }
    }
}

@Composable
fun rememberBooksState() = BooksState(
    rememberSaveable { mutableStateOf("all") },
    rememberSaveable { mutableStateOf("") },
    rememberSaveable { mutableStateOf<String?>(null) },
    rememberSaveable { mutableStateOf<String?>(null) },
    rememberSaveable { mutableStateOf("recent") },
    rememberSaveable { mutableStateOf(true) },
    rememberSaveable { mutableStateOf("all") },
    remember { mutableStateOf(false) },
    remember { mutableStateOf<String?>(null) },
    remember { mutableStateOf<String?>(null) },
)

/** How far through a book is, from 0 to 1. */
fun Article.bookProgress(): Float = if (done) 1f else if (meta.words <= 0) 0f else (positionSec / meta.words).toFloat().coerceIn(0f, 1f)

private fun Article.started() = !done && positionSec > 30

private val BookSorts = listOf(
    app.obsi.core.ui.SortChoice("recent", "Recently read"),
    app.obsi.core.ui.SortChoice("added", "Date added"),
    app.obsi.core.ui.SortChoice("title", "Title", firstDown = false),
    app.obsi.core.ui.SortChoice("author", "Author", firstDown = false),
    app.obsi.core.ui.SortChoice("progress", "How far"),
)

private fun List<Article>.sortedBooks(st: BooksState): List<Article> =
    sortedFor(BookSorts.firstOrNull { it.id == st.sort.value }, st.down.value) { it.sortedBooks(st.sort.value) }

private fun List<Article>.sortedBooks(sort: String): List<Article> = when (sort) {
    "title" -> sortedBy { it.meta.title.lowercase().removePrefix("the ").removePrefix("a ") }
    "author" -> sortedWith(compareBy({ authorKey(it.meta.author) }, { it.meta.series.lowercase() }, { it.meta.seriesIndex }, { it.meta.title.lowercase() }))
    "progress" -> sortedByDescending { it.bookProgress() }
    "added" -> sortedByDescending { it.addedAt }
    else -> sortedByDescending { maxOf(it.playedAt, it.addedAt) }
}

/** Authors sort by their last name: "Ursula K. Le Guin" sorts under L... near enough under "Guin"; good enough. */
private fun authorKey(a: String) = a.split(',').first().trim().substringAfterLast(' ').lowercase()

/**
 * The Books tab: like a book app. What you are reading on top, then every book as a cover, by folder,
 * author or series. Books come from files you pick, or from whole phone folders whose layout is kept.
 */
fun LazyListScope.booksTab(
    books: List<Article>,
    st: BooksState,
    work: String?,
    query: String,
    onOpen: (String) -> Unit,
) {
    if (work != null) item("bk-work") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.LoadingIndicator(Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
            Text(work, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (books.isEmpty()) {
        item("bk-empty") { EmptyBooks(st) }
        return
    }
    val searching = query.isNotBlank()
    val open: (String) -> Unit = onOpen
    val more: (String) -> Unit = { st.bookFor.value = it }

    // What you are reading now, as covers you can reach with one thumb.
    val reading = books.filter { it.started() }.sortedByDescending { it.playedAt }
    if (!searching && !st.deep && reading.isNotEmpty()) {
        item("bk-reading-label") { app.obsi.core.ui.SectionLabel("Reading now", trailing = "${reading.size}") }
        item("bk-reading") {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(reading.take(12), key = { "rn" + it.meta.id }) { b -> BookCard(b, Modifier.width(118.dp), open, more) }
            }
        }
    }

    if (!searching) item("bk-views") { BookViews(st, books) }

    val filtered = books.filter { b ->
        when (st.status.value) {
            "unread" -> !b.done && !b.started()
            "reading" -> b.started()
            "done" -> b.done
            else -> true
        } && (!searching || b.matchesQuery(query) || b.meta.series.contains(query, true))
    }

    when {
        searching -> grid(filtered.sortedBooks(st), "s", open, more)
        st.author.value != null -> {
            val a = st.author.value!!
            item("bk-author-head") { BackRow(a, { st.author.value = null }, "${filtered.count { it.meta.author == a }} books") }
            grid(filtered.filter { it.meta.author == a }.sortedBooks("author"), "a", open, more)
        }
        st.series.value != null -> {
            val s = st.series.value!!
            item("bk-series-head") { BackRow(s, { st.series.value = null }, "${filtered.count { it.meta.series == s }} books") }
            grid(filtered.filter { it.meta.series == s }.sortedBy { it.meta.seriesIndex }, "r", open, more)
        }
        st.view.value == "folders" -> {
            val here = st.folder.value
            if (here.isNotEmpty()) item("bk-folder-head") { BackRow(here.substringAfterLast('/'), { st.back() }, here.substringBeforeLast('/', "").ifEmpty { null }) }
            // The folders right inside this one, each with how many books are in it and below it.
            val prefix = if (here.isEmpty()) "" else "$here/"
            val subs = filtered.map { it.meta.shelf }.filter { it.startsWith(prefix) && it.length > prefix.length }
                .map { it.removePrefix(prefix).substringBefore('/') }.groupingBy { it }.eachCount().toSortedMap(String.CASE_INSENSITIVE_ORDER)
            subs.forEach { (name, n) ->
                item("bk-f-$prefix$name") { GroupRow(Icons.Rounded.Folder, name, "$n book${if (n == 1) "" else "s"}") { st.folder.value = prefix + name } }
            }
            val inHere = filtered.filter { it.meta.shelf == here }
            if (subs.isNotEmpty() && inHere.isNotEmpty()) item("bk-f-gap") { Spacer(Modifier.height(8.dp)) }
            grid(inHere.sortedBooks(st), "f", open, more)
            if (subs.isEmpty() && inHere.isEmpty()) item("bk-f-none") { Hint("Nothing in this folder.") }
        }
        st.view.value == "authors" -> {
            val authors = filtered.groupBy { it.meta.author.ifBlank { "Unknown author" } }.toSortedMap(compareBy { authorKey(it) })
            authors.forEach { (a, list) ->
                item("bk-au-$a") { GroupRow(Icons.Rounded.Person, a, "${list.size} book${if (list.size == 1) "" else "s"}") { st.author.value = list.first().meta.author } }
            }
        }
        st.view.value == "series" -> {
            val series = filtered.filter { it.meta.series.isNotBlank() }.groupBy { it.meta.series }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
            if (series.isEmpty()) item("bk-se-none") { Hint("No book here says it is part of a series.") }
            series.forEach { (s, list) ->
                item("bk-se-$s") { GroupRow(Icons.Rounded.LibraryBooks, s, "${list.size} book${if (list.size == 1) "" else "s"} · ${list.first().meta.author}") { st.series.value = s } }
            }
        }
        else -> grid(filtered.sortedBooks(st), "g", open, more)
    }
    if (!searching && filtered.isEmpty() && st.view.value == "all") item("bk-none") { Hint("No book matches this filter.") }
}

/** Books three to a row, as covers. */
private fun LazyListScope.grid(list: List<Article>, tag: String, open: (String) -> Unit, more: (String) -> Unit) {
    items(list.chunked(3), key = { row -> "bk$tag" + row.first().meta.id }) { row ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { b -> BookCard(b, Modifier.weight(1f), open, more) }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
internal fun Hint(text: String) = Text(text, Modifier.padding(horizontal = 24.dp, vertical = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
internal fun GroupRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One row: the view (all, folders, authors, series), which books (to read, reading, done), and the sort. */
@Composable
private fun BookViews(st: BooksState, books: List<Article>) {
    LazyRow(Modifier.padding(top = 8.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item("view") {
            app.obsi.core.ui.MenuChip(
                listOf(
                    app.obsi.core.ui.MenuChoice("all", "All books"), app.obsi.core.ui.MenuChoice("folders", "Folders"),
                    app.obsi.core.ui.MenuChoice("authors", "Authors"), app.obsi.core.ui.MenuChoice("series", "Series"),
                ),
                st.view.value, { id -> st.view.value = id; st.folder.value = ""; st.author.value = null; st.series.value = null },
            )
        }
        item("status") {
            app.obsi.core.ui.MenuChip(
                listOf(
                    app.obsi.core.ui.MenuChoice("all", "Any state", books.size),
                    app.obsi.core.ui.MenuChoice("unread", "To read", books.count { !it.done && !it.started() }),
                    app.obsi.core.ui.MenuChoice("reading", "Reading", books.count { it.started() }),
                    app.obsi.core.ui.MenuChoice("done", "Done", books.count { it.done }),
                ),
                st.status.value, { st.status.value = it },
            )
        }
        item("sort") { app.obsi.core.ui.SortChip(BookSorts, st.sort.value, st.down.value, { s, d -> st.sort.value = s; st.down.value = d }) }
    }
}

/** One book: its cover with a thin bar for how far you are, then its name and author. */
@Composable
fun BookCard(b: Article, modifier: Modifier, onOpen: (String) -> Unit, onMore: (String) -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Column(modifier.combinedClickable(source, null, onLongClick = {
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onMore(b.meta.id)
    }, onClick = { onOpen(b.meta.id) })) {
        Box {
            BookCover(b, Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)))
            if (b.done) Icon(Icons.Rounded.CheckCircle, "Done", Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape), tint = Color.White)
        }
        val p = b.bookProgress()
        if (p > 0.005f && !b.done) {
            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) {
                Box(Modifier.fillMaxWidth(p).height(3.dp).background(MaterialTheme.colorScheme.primary))
            }
        }
        Text(b.meta.title, Modifier.padding(top = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
        val under = listOfNotNull(b.meta.author.ifBlank { null }, if (p > 0.005f && !b.done) "${(p * 100).toInt()}%" else null).joinToString(" · ")
        if (under.isNotBlank()) Text(under, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The book's own cover, or one made from its name and author in a colour of its own. */
@Composable
fun BookCover(b: Article, modifier: Modifier) {
    if (b.meta.image.isNotBlank()) {
        coil3.compose.AsyncImage(model = b.meta.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh))
        return
    }
    val hue = (b.meta.title.hashCode() and 0x7fffffff) % 360
    val top = Color.hsv(hue.toFloat(), 0.45f, 0.42f)
    val bottom = Color.hsv(((hue + 30) % 360).toFloat(), 0.55f, 0.24f)
    Box(modifier.background(Brush.verticalGradient(listOf(top, bottom))).padding(10.dp)) {
        Text(b.meta.title, Modifier.align(Alignment.Center), color = Color.White, textAlign = TextAlign.Center, fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 19.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
        if (b.meta.author.isNotBlank()) Text(b.meta.author, Modifier.align(Alignment.BottomCenter), color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center, fontSize = 11.sp, maxLines = 2)
    }
}

@Composable
private fun EmptyBooks(st: BooksState) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text("No books yet", style = MaterialTheme.typography.titleMedium)
        Text("Add EPUB books from your phone. Add a whole folder to keep its folders.", Modifier.padding(top = 6.dp),
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(onClick = { st.addOpen.value = true }) { Text("Add books") }
    }
}

/** What a Readest import did, in one or two short sentences. */
internal fun readestReport(r: app.obsiread.ObsiReadApp.ReadestResult): Report {
    fun books(n: Int) = Report.count(n, "book")
    fun hl(n: Int) = Report.count(n, "highlight")
    return Report.build("Readest import") {
        summary = "${books(r.total)} in the backup."
        line(r.added, Report.Kind.Done) { "Added ${books(it)}." }
        line(r.placed, Report.Kind.Done) { "Moved to your Readest page in ${books(it)}." }
        line(r.finished, Report.Kind.Done) { "Marked ${books(it)} as done." }
        val other = r.skipped.values.sum()
        line(other, Report.Kind.Same) { "Skipped ${books(it)} (${r.skipped.keys.joinToString(", ") { k -> k.uppercase() }})." }
        line(r.missing, Report.Kind.Warn) { "${books(it)} had no file in the backup." }
        if (r.found == 0) same("The backup has no highlights for these books.")
        else {
            line(r.highlights, Report.Kind.Done) { "Added ${hl(it)} of ${r.found}." }
            line(r.already, Report.Kind.Same) { "${hl(it)} were already here." }
            line(r.lost, Report.Kind.Warn) { "${hl(it)} not found in the book's text." }
            line(r.failed, Report.Kind.Failed) { "${books(it)} could not be read, so their highlights did not come in." }
        }
        line(r.notes, Report.Kind.Done) { "Added Readest notes to ${hl(it)}." }
        line(r.bookmarks, Report.Kind.Done) { "Added ${it} bookmark${if (it == 1) "" else "s"}." }
    }
}

/** Add books: pick EPUB files, or a whole folder (its folders become folders here, and new books in it come in later). */
@Composable
fun AddBooksSheet(onDismiss: () -> Unit, onMessage: (String) -> Unit) {
    val app = LocalApp.current
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        onDismiss()
        app.appScope.launch {
            var ok = 0
            val bad = ArrayList<String>()
            uris.forEachIndexed { i, u ->
                app.bookWork.value = "Adding ${i + 1} of ${uris.size} books…"
                val name = runCatching { androidx.documentfile.provider.DocumentFile.fromSingleUri(app, u)?.name }.getOrNull()
                if (runCatching { app.addDocFromUri(u, name) }.isSuccess) ok++ else bad += (name ?: "A file")
            }
            app.bookWork.value = null
            Reports.show(Report.build(if (ok > 0) "Books added" else "No books added") {
                line(ok, Report.Kind.Done) { "Added ${Report.count(it, "book")}." }
                bad.take(8).forEach { failed("$it could not be read.") }
                if (bad.size > 8) failed("${bad.size - 8} more could not be read.")
            })
        }
    }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree: Uri? ->
        tree ?: return@rememberLauncherForActivityResult
        onDismiss()
        app.appScope.launch {
            val r = runCatching { app.addBookFolder(tree) }
            val n = r.getOrDefault(0)
            Reports.show(Report.build("Book folder") {
                when {
                    r.isFailure -> failed("Could not read that folder.")
                    n == 0 -> same("No new books in that folder.")
                    else -> done("Added ${Report.count(n, "book")}.")
                }
                done("New books put in this folder come in by themselves.")
            })
        }
    }
    // Asked before the file is picked: keep Readest's groups as folders here, or not.
    var keepFolders by remember { mutableStateOf(true) }
    var askFolders by remember { mutableStateOf(false) }
    val readest = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        onDismiss()
        val keep = keepFolders
        app.appScope.launch {
            val r = runCatching { app.importReadest(uri, keep) }
            Reports.show(r.fold({ readestReport(it) }, {
                Report.build("Readest import") { failed(it.message ?: "That backup could not be read.") }
            }))
        }
    }
    val folders = remember { app.bookFolders() }
    if (askFolders) {
        fun pick(keep: Boolean) {
            keepFolders = keep
            askFolders = false
            readest.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { askFolders = false },
            title = { Text("Keep your Readest folders?") },
            text = { Text("Books in a Readest group go into a folder with the same name.") },
            confirmButton = { TextButton(onClick = { pick(true) }) { Text("Keep folders") } },
            dismissButton = { TextButton(onClick = { pick(false) }) { Text("No folders") } },
        )
    }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 12.dp).padding(bottom = 20.dp)) {
            Text("Add books", Modifier.padding(start = 12.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge)
            GroupRow(Icons.Rounded.NoteAdd, "Pick EPUB files", "One or more books") {
                files.launch(arrayOf("application/epub+zip", "application/octet-stream"))
            }
            GroupRow(Icons.Rounded.CreateNewFolder, "Add a folder", "Every EPUB in it, in its own folders. New ones come in by themselves.") { folder.launch(null) }
            GroupRow(Icons.Rounded.Restore, "Import from Readest", "Pick a Readest backup. Your books come in with your page and highlights.") {
                askFolders = true
            }
            if (folders.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Folders you added", Modifier.padding(start = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                folders.forEach { f ->
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Uri.decode(f.lastPathSegment.orEmpty()).substringAfterLast(':').ifBlank { "A folder" }, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { onDismiss(); app.appScope.launch { val n = app.rescanBookFolders(); onMessage(if (n == 0) "No new books." else "Added $n new book${if (n == 1) "" else "s"}.") } }) { Text("Check now") }
                        TextButton(onClick = { app.forgetBookFolder(f); onDismiss(); onMessage("That folder is no longer checked. Its books stay.") }) { Text("Stop") }
                    }
                }
            }
        }
    }
}

/** One book's details and what you can do with it. */
@Composable
fun BookSheet(id: String, onOpen: (String) -> Unit, onMore: (String) -> Unit, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val all by app.library.articles.collectAsState()
    val b = all.firstOrNull { it.meta.id == id }
    if (b == null) { onDismiss(); return }
    var moving by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    SmoothSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Row {
                BookCover(b, Modifier.width(92.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)))
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(b.meta.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (b.meta.author.isNotBlank()) Text(b.meta.author, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    if (b.meta.series.isNotBlank()) Text(b.meta.series + if (b.meta.seriesIndex > 0) " #" + b.meta.seriesIndex.toString().removeSuffix(".0") else "",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    val p = b.bookProgress()
                    Text(
                        listOfNotNull(
                            if (b.done) "Done" else if (p > 0.005f) "${(p * 100).toInt()}% read" else "Not started",
                            if (b.readMs > 60_000) readTimeLabel(b.readMs) + " spent" else null,
                            "${minutesLabel((b.meta.words + 229) / 230)} to read",
                        ).joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    )
                    if (b.meta.shelf.isNotBlank()) Text("In " + b.meta.shelf, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = { onDismiss(); onOpen(id) }, modifier = Modifier.fillMaxWidth()) { Text(if (b.bookProgress() > 0.005f && !b.done) "Go on reading" else "Read") }
            Spacer(Modifier.height(6.dp))
            GroupRow(Icons.Rounded.CheckCircle, if (b.done) "Mark as not done" else "Mark as done", if (b.done) "It goes back to Reading or To read." else "It moves to Done.") { app.setDone(id, !b.done) }
            GroupRow(Icons.Rounded.DriveFileMove, "Move to a folder", b.meta.shelf.ifBlank { "Not in a folder" }) { moving = true }
            GroupRow(Icons.Rounded.MoreHoriz, "Lists, tags and more", "The same as for an article") { onDismiss(); onMore(id) }
            GroupRow(Icons.Rounded.Delete, "Remove the book", "Its highlights go with it") { removing = true }
        }
    }
    if (moving) {
        val shelves = all.filter { it.meta.isBook }.map { it.meta.shelf }.filter { it.isNotBlank() }
            .flatMap { s -> s.split('/').runningReduce { a, c -> "$a/$c" } }.distinct().sorted()
        QuickPick(
            title = "Move to a folder",
            items = listOf(PickItem("", "No folder", "The top of Books")) + shelves.map { PickItem(it, it.substringAfterLast('/'), it.substringBeforeLast('/', "")) },
            selected = b.meta.shelf,
            onPick = { app.setShelf(id, it.id); moving = false },
            onDismiss = { moving = false },
            placeholder = "Type a folder, like Fantasy/Tolkien",
            allowTyped = true,
        )
    }
    if (removing) AlertDialog(
        onDismissRequest = { removing = false },
        title = { Text("Remove this book?") },
        text = { Text("The book, its highlights and its notes leave this phone. Notes already in Obsidian stay.") },
        confirmButton = { TextButton(onClick = { removing = false; onDismiss(); app.removeVideo(id) }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { removing = false }) { Text("Keep it") } },
    )
}
