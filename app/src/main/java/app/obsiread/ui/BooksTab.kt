package app.obsiread.ui

import app.obsiread.data.BookPace
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Info
import app.obsi.core.ui.SelectAction
import app.obsi.core.data.Usual
import app.obsi.core.ui.SelectBar
import app.obsi.core.ui.BulkActions
import app.obsi.core.ui.BulkRules
import app.obsi.core.ui.BulkWords
import app.obsi.core.ui.ExportChoice
import app.obsi.core.ui.ExportSheet
import app.obsi.core.ui.PickItem
import app.obsi.core.ui.QuickPick
import app.obsi.core.ui.RowLines
import app.obsi.core.ui.bulkMakePrivate
import app.obsi.core.ui.undoNotice
import app.obsi.core.data.readTimes
import app.obsi.core.data.HttpWords
import app.obsi.core.ui.ListRow
import app.obsi.core.ui.GroupCard
import app.obsi.core.ui.SheetHeader
import app.obsi.core.ui.ChoiceStep
import app.obsi.core.ui.SheetPages
import app.obsi.core.ui.Report
import app.obsi.core.ui.Reports
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import app.obsi.core.ui.DrawerMenu
import app.obsi.core.ui.MenuItem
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
import app.obsi.core.ui.SmoothSheet
import app.obsi.core.ui.awaitOpen
import app.obsi.core.ui.QuickPickPanel
import app.obsi.core.ui.TextStep
import app.obsi.core.ui.RowDivider
import app.obsi.core.ui.readTimeLabel
import app.obsiread.ObsiReadApp
import app.obsiread.data.Article
import app.obsiread.data.BookAuthors
import app.obsiread.data.Shelves
import app.obsi.core.folder.FolderTree
import app.obsi.core.folder.FolderView
import app.obsi.core.ui.FolderHeader
import app.obsi.core.ui.FolderOptionsSheet
import app.obsi.core.ui.FolderPickSheet
import app.obsi.core.ui.FolderRow
import app.obsi.core.ui.NewFolderSheet
import kotlinx.coroutines.launch
import app.obsi.core.ui.bulkMakeNotPrivate
import app.obsi.core.lock.PrivateMarks
import app.obsi.core.lock.PrivateLock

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
    /** The books picked in selection mode. Null when not picking. */
    val picked: MutableState<Set<String>?> = mutableStateOf(null),
    /** The folder whose sheet is open (rename, move, remove). */
    val folderFor: MutableState<String?> = mutableStateOf(null),
    /** Books removed a moment ago: hidden until Undo has passed, then removed for good. */
    val removing: MutableState<Set<String>> = mutableStateOf(emptySet()),
    /** Where a new folder goes, while its name is asked for. */
    val newFolderIn: MutableState<String?> = mutableStateOf(null),
) {
    /** True when something is opened inside the tab, so Back closes it first. */
    val deep: Boolean get() = folder.value.isNotEmpty() || author.value != null || series.value != null

    fun back() {
        when {
            author.value != null -> author.value = null
            series.value != null -> series.value = null
            folder.value.isNotEmpty() -> folder.value = FolderTree.parent(folder.value)
        }
    }

    /** True while picking several books. */
    val picking: Boolean get() = picked.value != null

    /** A tap on a book while picking: in or out. */
    fun toggle(id: String) {
        val now = picked.value ?: return
        picked.value = if (id in now) now - id else now + id
    }

    // What the tab shows is worked out again only when the books or a choice change, not at every redraw.
    private var shelfKey: List<Any?>? = null
    private var shelfValue: Shelf? = null

    internal fun shelf(books: List<Article>, query: String): Shelf {
        val key = listOf(books, query, view.value, status.value, sort.value, down.value, folder.value, author.value, series.value, removing.value)
        shelfValue?.let { if (key == shelfKey) return it }
        return deriveShelf(books.filter { it.meta.id !in removing.value }, this, query).also { shelfKey = key; shelfValue = it }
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
    remember { mutableStateOf<Set<String>?>(null) },
    remember { mutableStateOf<String?>(null) },
    remember { mutableStateOf(emptySet<String>()) },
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

/** A title as it sorts: without "The", "A" or "An" in front. */
private fun titleKey(t: String) = t.lowercase().trim().removePrefix("the ").removePrefix("an ").removePrefix("a ")

/** Titles in reading order: numbers as numbers, so "Book 2" comes before "Book 10". */
private val byTitle: Comparator<Article> = Comparator { a, b -> app.obsi.core.doc.Cbz.Natural.compare(titleKey(a.meta.title), titleKey(b.meta.title)) }

/** A series in its order, then by title for books with the same number. */
private val bySeries: Comparator<Article> = compareBy<Article> { it.meta.seriesIndex }.then(byTitle)

private fun List<Article>.sortedBooks(sort: String): List<Article> = when (sort) {
    "title" -> sortedWith(byTitle)
    "author" -> sortedWith(compareBy<Article>({ BookAuthors.key(it.meta.author) }, { it.meta.series.lowercase() }, { it.meta.seriesIndex }).then(byTitle))
    "progress" -> sortedByDescending { it.bookProgress() }
    "added" -> sortedByDescending { it.addedAt }
    else -> sortedByDescending { maxOf(it.playedAt, it.addedAt) }
}

/** Folder and series names in order, with names that differ only in capitals kept apart. */
private val byName: Comparator<String> = String.CASE_INSENSITIVE_ORDER.thenBy { it }

/** Everything the Books tab shows for one set of choices, worked out once. */
internal class Shelf(
    val reading: List<Article>,
    val searching: Boolean,
    /** The books the filter and search leave. */
    val filtered: List<Article>,
    /** What the tab lists, in order: the books a selection's Select all picks. */
    val shown: List<Article>,
    val groups: List<Group>,
    val grid: List<Article>,
    val counts: IntArray,
)

/** A row that opens a folder, an author or a series. [kind] is "f", "a", "s" or "l" (a long series). */
internal class Group(val kind: String, val key: String, val title: String, val subtitle: String)

private fun deriveShelf(books: List<Article>, st: BooksState, query: String): Shelf {
    val searching = query.isNotBlank()
    val reading = books.filter { it.started() }.sortedByDescending { it.playedAt }
    // A search looks through every book: the status filter is hidden while searching, so it does not apply.
    val filtered = books.filter { b ->
        if (searching) b.matchesQuery(query) || b.meta.series.contains(query, true)
        else when (st.status.value) {
            "unread" -> !b.done && !b.started()
            "reading" -> b.started()
            "done" -> b.done
            else -> true
        }
    }
    val counts = intArrayOf(books.size, books.count { !it.done && !it.started() }, reading.size, books.count { it.done })
    val groups = ArrayList<Group>()
    fun n(k: Int) = countOf(k, "book")
    val grid: List<Article> = when {
        searching -> filtered.sortedBooks(st)
        st.author.value != null -> {
            val a = st.author.value!!
            filtered.filter { if (a.isEmpty()) it.meta.author.isBlank() else a in BookAuthors.split(it.meta.author) }.sortedBooks("author")
        }
        st.series.value != null -> filtered.filter { it.meta.series == st.series.value }.sortedWith(bySeries)
        st.view.value == "folders" -> {
            val here = st.folder.value
            // The folders right inside this one, each with how many books are in it and below it.
            val prefix = if (here.isEmpty()) "" else "$here/"
            filtered.map { it.meta.shelf }.filter { it.startsWith(prefix) && it.length > prefix.length }
                .map { it.removePrefix(prefix).substringBefore('/') }.groupingBy { it }.eachCount().toSortedMap(byName)
                .forEach { (name, k) -> groups += Group("f", prefix + name, name, n(k)) }
            // "Fantasy" and "fantasy" are one folder, as everywhere.
            val inHere = filtered.filter { FolderTree.same(it.meta.shelf, here) }
            // A folder that holds one series keeps the series order.
            val oneSeries = inHere.map { it.meta.series }.distinct().singleOrNull()?.takeIf { it.isNotBlank() }
            if (oneSeries != null) inHere.sortedWith(bySeries) else inHere.sortedBooks(st)
        }
        st.view.value == "authors" -> {
            // A book by two authors is under each of them.
            val by = HashMap<String, Int>()
            for (b in filtered) {
                val names = BookAuthors.split(b.meta.author).ifEmpty { listOf("") }
                for (a in names) by[a] = (by[a] ?: 0) + 1
            }
            by.keys.filter { it.isNotEmpty() }.sortedWith(BookAuthors.order).forEach { a -> groups += Group("a", a, a, n(by.getValue(a))) }
            by[""]?.let { groups += Group("a", "", "Unknown author", n(it)) }
            emptyList()
        }
        st.view.value == "series" -> {
            filtered.filter { it.meta.series.isNotBlank() }.groupBy { it.meta.series }.toSortedMap(byName).forEach { (s, list) ->
                groups += Group("s", s, s, n(list.size) + list.first().meta.author.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty())
            }
            emptyList()
        }
        else -> {
            // A long series shows as one row so it does not fill the page. It opens the series in order.
            val long = filtered.filter { it.meta.series.isNotBlank() }.groupBy { it.meta.series }.filterValues { it.size >= LONG_SERIES }
            long.toSortedMap(byName).forEach { (s, list) -> groups += Group("l", s, s, n(list.size)) }
            filtered.filterNot { it.meta.series in long }.sortedBooks(st)
        }
    }
    val shown = if (grid.isNotEmpty()) grid else filtered
    return Shelf(reading, searching, filtered, shown, groups, grid, counts)
}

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
    /** The folders of books. Private ones, and what is in them, are left out until unlocked in Settings › Private. */
    folders: FolderView,
    /** A hold on a book (not picking): opens [holdMenu] out of its cover. Null opens the book's sheet. */
    onHold: ((list: String, id: String) -> Unit)? = null,
    holdMenu: @Composable (list: String, id: String) -> Unit = { _, _ -> },
) {
    if (work != null) item("bk-work") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.LoadingIndicator(Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
            Text(work, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (books.isEmpty() && folders.paths.isEmpty()) {
        item("bk-empty") { EmptyBooks(st) }
        return
    }
    val shelf = st.shelf(books, query)
    val searching = shelf.searching
    // While picking, a tap picks. A long press opens the book's sheet, like everywhere in the app; its first row,
    // Select, starts picking with that book picked.
    val open: (String) -> Unit = { id -> if (st.picking) st.toggle(id) else onOpen(id) }
    // A book can show twice (Reading now and the shelf): the hold carries which list, so one menu opens.
    fun moreIn(tag: String): (String) -> Unit = { id -> if (st.picking) st.toggle(id) else if (onHold != null) onHold(tag, id) else st.bookFor.value = id }

    // What you are reading now, as covers you can reach with one thumb.
    val reading = shelf.reading
    if (!searching && !st.deep && reading.isNotEmpty()) {
        item("bk-reading-label") { app.obsi.core.ui.SectionLabel("Reading now", trailing = "${reading.size}") }
        item("bk-reading") {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(reading.take(12), key = { "rn" + it.meta.id }) { b -> Box { BookCard(b, Modifier.width(118.dp), open, moreIn("rn"), st.picked.value?.contains(b.meta.id)); holdMenu("rn", b.meta.id) } }
            }
        }
    }

    if (!searching) item("bk-views") { BookViews(st, shelf.counts) }

    val filtered = shelf.filtered
    val picked = st.picked.value
    when {
        searching -> grid(shelf.grid, "s", open, moreIn("s"), picked, holdMenu)
        st.author.value != null -> {
            val a = st.author.value!!
            item("bk-author-head") { BackRow(a.ifBlank { "Unknown author" }, { st.author.value = null }, countOf(shelf.grid.size, "book")) }
            grid(shelf.grid, "a", open, moreIn("a"), picked, holdMenu)
        }
        st.series.value != null -> {
            val s = st.series.value!!
            item("bk-series-head") { BackRow(s, { st.series.value = null }, countOf(shelf.grid.size, "book")) }
            grid(shelf.grid, "r", open, moreIn("r"), picked, holdMenu)
        }
        st.view.value == "folders" -> {
            // A folder that is gone (deleted here, or on another phone): up to the nearest one still there.
            var at = st.folder.value
            while (at.isNotEmpty() && !folders.has(at)) at = FolderTree.parent(at)
            if (at != st.folder.value) st.folder.value = at
            val here = folders.spell(at)
            val byId = books.associateBy { it.meta.id }
            if (here.isNotEmpty()) item("bk-folder-head") {
                FolderHeader(
                    "Books", here, folders.label(here, "book", "books"), onBack = { st.back() }, onGo = { st.folder.value = it },
                    trailing = { androidx.compose.material3.IconButton(onClick = { st.folderFor.value = here }) { Icon(Icons.Rounded.MoreHoriz, "Folder options") } },
                )
            }
            val kids = folders.children(here, if (st.sort.value == "title") "az" else "")
            items(kids, key = { "bk-f-" + it.lowercase() }) { p ->
                FolderRow(
                    FolderTree.name(p), folders.label(p, "book", "books"),
                    shownCovers(folders.coverIds(p).mapNotNull { id -> byId[id]?.meta }),
                    onClick = { st.folder.value = p }, onLongClick = { st.folderFor.value = p },
                    // Books are tall, so their folder pictures are too.
                    thumb = Modifier.width(52.dp).aspectRatio(2f / 3f),
                )
            }
            if (kids.isNotEmpty() && shelf.grid.isNotEmpty()) item("bk-fgap") { Spacer(Modifier.height(8.dp)) }
            grid(shelf.grid, "f", open, moreIn("f"), picked, holdMenu)
            if (kids.isEmpty() && shelf.grid.isEmpty()) item("bk-fnone") {
                if (here.isNotEmpty() && folders.count(here) == 0) app.obsi.core.ui.EmptyState(Icons.Rounded.Folder, "This folder is empty", "Hold a book and tap Move to a folder.")
                else Hint(if (here.isEmpty()) "No book matches this filter." else "Nothing in this folder matches this filter.")
            }
        }
        st.view.value == "authors" -> shelf.groups.forEach { g ->
            item("bk-au-${g.key}") { GroupRow(Icons.Rounded.Person, g.title, g.subtitle) { st.author.value = g.key } }
        }
        st.view.value == "series" -> {
            if (shelf.groups.isEmpty() && filtered.isNotEmpty()) item("bk-se-none") { Hint("No book here says it is part of a series.") }
            shelf.groups.forEach { g -> item("bk-se-${g.key}") { GroupRow(Icons.Rounded.LibraryBooks, g.title, g.subtitle) { st.series.value = g.key } } }
        }
        else -> {
            shelf.groups.forEach { g -> item("bk-ls-${g.key}") { GroupRow(Icons.Rounded.LibraryBooks, g.title, g.subtitle) { st.series.value = g.key } } }
            grid(shelf.grid, "g", open, moreIn("g"), picked, holdMenu)
        }
    }
    if (!searching && filtered.isEmpty() && st.view.value != "folders") item("bk-none") { Hint("No book matches this filter.") }
    if (searching && filtered.isEmpty()) item("bk-none") { Hint("No book matches \"${query.trim()}\".") }
}

/** A series with this many books or more shows as one row in All books. */
private const val LONG_SERIES = 10

/** Books three to a row, as covers. [picked] is set while picking: those books show a check. */
private fun LazyListScope.grid(list: List<Article>, tag: String, open: (String) -> Unit, more: (String) -> Unit, picked: Set<String>?, holdMenu: @Composable (String, String) -> Unit = { _, _ -> }) {
    items(list.chunked(3), key = { row -> "bk$tag" + row.first().meta.id }) { row ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // The hold menu grows out of the cover.
            row.forEach { b -> Box(Modifier.weight(1f)) { BookCard(b, Modifier.fillMaxWidth(), open, more, picked?.contains(b.meta.id)); holdMenu(tag, b.meta.id) } }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
internal fun Hint(text: String) = Text(text, Modifier.padding(horizontal = 24.dp, vertical = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
internal fun GroupRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String,
    onLongClick: (() -> Unit)? = null, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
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

/** One row: the view (all, folders, authors, series), which books (to read, reading, done), and the sort. [counts]: any, to read, reading, done. */
@Composable
private fun BookViews(st: BooksState, counts: IntArray) {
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
                    app.obsi.core.ui.MenuChoice("all", "Any state", counts[0]),
                    app.obsi.core.ui.MenuChoice("unread", "To read", counts[1]),
                    app.obsi.core.ui.MenuChoice("reading", "Reading", counts[2]),
                    app.obsi.core.ui.MenuChoice("done", "Done", counts[3]),
                ),
                st.status.value, { st.status.value = it },
            )
        }
        item("sort") { app.obsi.core.ui.SortChip(BookSorts, st.sort.value, st.down.value, { s, d -> st.sort.value = s; st.down.value = d }) }
    }
}

/**
 * One book: its cover with a thin bar for how far you are, then its name and author. [picked] is null when
 * not picking; else whether this book is picked, shown as a check on the cover.
 */
@Composable
fun BookCard(b: Article, modifier: Modifier, onOpen: (String) -> Unit, onMore: (String) -> Unit, picked: Boolean? = null) {
    val source = remember { MutableInteractionSource() }
    Column(modifier.combinedClickable(source, null, onLongClick = { onMore(b.meta.id) }, onClick = { onOpen(b.meta.id) })) {
        Box {
            BookCover(b, Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)))
            if (b.done) Icon(Icons.Rounded.CheckCircle, "Done", Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape), tint = Color.White)
            if (picked != null) {
                if (picked) Box(Modifier.matchParentSize().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)))
                Box(
                    Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp).clip(CircleShape)
                        .background(if (picked) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.35f))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (picked) Icon(Icons.Rounded.Check, "Picked", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary) }
            }
        }
        val p = b.bookProgress()
        if (p > 0.005f && !b.done) {
            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) {
                Box(Modifier.fillMaxWidth(p).height(3.dp).background(MaterialTheme.colorScheme.primary))
            }
        }
        Text(b.meta.title, Modifier.padding(top = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
        // How far first, since the line is cut at the end. How often it was read is in its sheet.
        val under = RowLines.join(
            if (p > 0.005f && !b.done) "${(p * 100).toInt()}%" else null,
            // When you will likely finish at your own pace, once there is enough reading to say.
            if (p > 0.005f && !b.done) BookPace.of(b)?.let { BookPace.short(it, java.time.LocalDate.now()) } else null,
            b.meta.author.ifBlank { null },
        )
        if (under.isNotBlank()) Text(under, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The book's own cover, or one made from its name and author in a colour of its own. */
@Composable
fun BookCover(b: Article, modifier: Modifier, alwaysShow: Boolean = false) {
    // A cover that cannot be shown (its file is gone, or a type the phone cannot draw) gets the made one.
    var failed by remember(b.meta.image) { mutableStateOf(false) }
    // So does one hidden in Settings › Look › Hide covers. [alwaysShow] is for the form where you pick it.
    val hidden = !alwaysShow && rememberCoverHidden(b.meta)
    if (b.meta.image.isNotBlank() && !failed && !hidden) {
        coil3.compose.AsyncImage(
            model = b.meta.image, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            onState = { if (it is coil3.compose.AsyncImagePainter.State.Error) failed = true },
        )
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
    app.obsi.core.ui.EmptyState(
        Icons.AutoMirrored.Rounded.MenuBook, "No books yet",
        "Add EPUB, PDF, FB2, comics and more from your phone, or a whole folder.",
        action = "Add books", onAction = { st.addOpen.value = true },
    )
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
        line(r.unreadable, Report.Kind.Failed) { "${books(it)} could not be read." }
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

/** Add books: pick book files, or a whole folder (its folders become folders here, and new books in it come in later). */
@Composable
fun AddBooksSheet(onDismiss: () -> Unit, onMessage: (String) -> Unit) {
    val app = LocalApp.current
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        onDismiss()
        app.appScope.launch {
            var ok = 0
            var already = 0
            // Each file that did not come in, with why, in the reader's words.
            val bad = ArrayList<Pair<String, String?>>()
            val skipped = ArrayList<String>()
            // A .zip of books is opened, and each book in it is added. Its copies are deleted after.
            val zipDirs = ArrayList<java.io.File>()
            try {
                val picked = uris.flatMap { u ->
                    val name = runCatching { androidx.documentfile.provider.DocumentFile.fromSingleUri(app, u)?.name }.getOrNull()
                    if (name?.endsWith(".zip", true) == true && !name.endsWith(".fb2.zip", true)) {
                        val dir = app.zipDir().also { zipDirs += it }
                        runCatching { app.unzipBooks(u, dir, skipped) }.getOrElse { bad += name to null; emptyList() }
                    } else listOf(u to name)
                }
                picked.forEachIndexed { i, (u, name) ->
                    app.bookWork.value = "Adding ${i + 1} of ${picked.size} books…"
                    runCatching { app.addDocFrom(u, name, toBooks = true) }
                        .onSuccess { (_, isNew) -> if (isNew) ok++ else already++ }
                        .onFailure { e -> bad += (name ?: "A file") to HttpWords.error(e, "").ifBlank { null } }
                }
            } finally {
                app.bookWork.value = null
                zipDirs.forEach { it.deleteRecursively() }
            }
            Reports.show(Report.build(if (ok > 0) "Books added" else "No books added") {
                line(ok, Report.Kind.Done) { "Added ${Report.count(it, "book")}." }
                line(already, Report.Kind.Same) { "${Report.count(it, "book")} already in your library." }
                bad.take(8).forEach { (n, why) -> failed(if (why.isNullOrBlank()) "$n could not be read." else "$n: $why") }
                if (bad.size > 8) failed("${bad.size - 8} more could not be read.")
                line(skipped.size, Report.Kind.Same) { "Skipped ${Report.count(it, "file")} in the .zip that are not books." }
            })
        }
    }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree: Uri? ->
        tree ?: return@rememberLauncherForActivityResult
        onDismiss()
        app.appScope.launch {
            val r = runCatching { app.addBookFolder(tree) }
            val n = r.getOrNull()
            Reports.show(Report.build("Book folder") {
                when {
                    n == null || n.unreadFolders > 0 -> failed("Could not read that folder.")
                    n.added == 0 && n.already == 0 && n.failed.isEmpty() -> same("No new books in that folder.")
                    else -> {
                        line(n.added, Report.Kind.Done) { "Added ${Report.count(it, "book")}." }
                        line(n.updated, Report.Kind.Done) { "Read ${Report.count(it, "book")} again, since the file changed." }
                        line(n.already, Report.Kind.Same) { "${Report.count(it, "book")} already in your library." }
                        n.failed.take(8).forEach { failed("$it could not be read.") }
                        if (n.failed.size > 8) failed("${n.failed.size - 8} more could not be read.")
                    }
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
    fun pick(keep: Boolean) {
        keepFolders = keep
        askFolders = false
        readest.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
    }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
      SheetPages(if (askFolders) "readest" else null, onBack = { askFolders = false }) { page ->
        if (page == "readest") ChoiceStep(
            "Keep your Readest folders?", "Books in a Readest group go into a folder with the same name.",
            onBack = { askFolders = false },
            "Keep folders" to { pick(true) },
            "No folders" to { pick(false) },
        ) else Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader("Add books")
            GroupCard {
                ListRow(Icons.Rounded.NoteAdd, "Pick files", subtitle = "EPUB, PDF, FB2, comics or text. One or more, or a .zip of books.") {
                    // Every file can be picked: many file apps give books no proper type, which would grey them out.
                    files.launch(arrayOf("*/*"))
                }
                ListRow(Icons.Rounded.CreateNewFolder, "Add a folder", subtitle = "Every book in it, in its own folders. New ones come in by themselves.") { folder.launch(null) }
                ListRow(Icons.Rounded.Restore, "Import from Readest", subtitle = "Pick a Readest backup. Your books come in with your page and highlights.") { askFolders = true }
            }
            if (folders.isNotEmpty()) {
                Text("Folders you added", Modifier.padding(start = 12.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                GroupCard {
                    folders.forEach { f ->
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(Uri.decode(f.lastPathSegment.orEmpty()).substringAfterLast(':').ifBlank { "A folder" }, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { onDismiss(); app.appScope.launch { onMessage(app.rescanBookFolders().said()) } }) { Text("Check now") }
                            TextButton(onClick = { app.forgetBookFolder(f); onDismiss(); onMessage("That folder is no longer checked. Its books stay.") }) { Text("Stop") }
                        }
                    }
                }
            }
        }
      }
    }
}

/** One book's details and what you can do with it: the same sheet as every other item, with the book's cover. */
@Composable
fun BookSheet(id: String, onOpen: (String) -> Unit, onDismiss: () -> Unit, onSelect: (() -> Unit)? = null, startStep: String? = null) {
    VideoActionsSheet(id, onOpen = onOpen, onDismiss = onDismiss, onSelect = onSelect, startStep = startStep)
}

/**
 * What sits over the Books tab: the bar while you pick books, and the sheets it opens (move to a folder),
 * plus a folder's own sheet (rename, move, remove). [books] is every book.
 */
@Composable
fun BooksOverlays(st: BooksState, books: List<Article>, query: String, snackbar: androidx.compose.material3.SnackbarHostState, folders: FolderView) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val picked = st.picked.value
    androidx.activity.compose.BackHandler(enabled = picked != null) { st.picked.value = null }
    // A picked book that is gone (removed, or moved out by sync) is no longer picked.
    if (picked != null) {
        val ids = remember(books) { books.map { it.meta.id }.toHashSet() }
        val live = picked.filterTo(HashSet()) { it in ids }
        if (live.size != picked.size) st.picked.value = live
    }
    var moving by remember { mutableStateOf(false) }
    var settingCategory by remember { mutableStateOf<Set<String>?>(null) }
    var exporting by remember { mutableStateOf<Set<String>?>(null) }

    /** The one-line notice with Undo, the same after every bulk action in every Obsi app. */
    fun notice(said: String, undo: () -> Unit) = scope.undoNotice(snackbar, said, undo)

    /** Runs [change] on each picked book, then offers Undo that puts every book back as it was. */
    fun bulk(said: String, change: (String) -> Unit) {
        val ids = st.picked.value.orEmpty().toList()
        if (ids.isEmpty()) return
        val before = ids.mapNotNull { app.library.get(it) }
        ids.forEach(change)
        st.picked.value = null
        notice(said) {
            before.forEach { old ->
                app.library.edit(old.meta.id) { it.copy(meta = it.meta.copy(shelf = old.meta.shelf), doneAt = old.doneAt, positionSec = old.positionSec, readingSpot = old.readingSpot) }
            }
        }
    }

    /** Changes each picked book with [step]; Undo puts back what each one was. Only books it changes count. */
    fun editPicked(said: (Int) -> String, step: (Article) -> Article) {
        val before = st.picked.value.orEmpty().mapNotNull { app.library.get(it) }.associateBy { it.meta.id }
        val changing = before.values.filter { step(it) != it }.map { it.meta.id }.toSet()
        st.picked.value = null
        if (changing.isEmpty()) return
        app.library.editMany(changing) { step(it) }
        notice(said(changing.size)) { app.library.editMany(changing) { a -> before[a.meta.id] ?: a } }
    }
    fun count(n: Int) = if (n == 1) "1 book" else "$n books"

    val n = picked?.size ?: 0
    Box(Modifier.fillMaxSize()) {
        SelectBar(
            picking = picked != null && st.bookFor.value == null && !moving,
            count = n,
            onCancel = { st.picked.value = null },
            actions = run {
                val pickedBooks = picked.orEmpty().mapNotNull { id -> books.firstOrNull { it.meta.id == id } }
                BulkActions(
                    done = { bulk(BulkWords.done(n)) { app.setDone(it, true) } },
                    move = { moving = true },
                    notDone = if (BulkRules.offerOff(pickedBooks) { it.done }) ({ bulk(BulkWords.notDone(n)) { app.setDone(it, false) } }) else null,
                    pin = if (BulkRules.offerOn(pickedBooks) { it.pinned }) ({ editPicked(BulkWords::pinned) { it.copy(pinned = true) } }) else null,
                    unpin = if (BulkRules.offerOff(pickedBooks) { it.pinned }) ({ editPicked(BulkWords::unpinned) { it.copy(pinned = false) } }) else null,
                    category = { settingCategory = picked },
                    export = if (pickedBooks.any { it.highlights.isNotEmpty() }) ({ exporting = picked }) else null,
                    makePrivate = {
                        bulkMakePrivate("article", picked.orEmpty()) { said, undo -> notice(said, undo) }
                        st.picked.value = null
                    },
                    // Private books show here while Settings › Private is open.
                    makeNotPrivate = if (PrivateLock.revealed.value && picked.orEmpty().any { PrivateMarks.isPrivate("article", it) }) ({
                        bulkMakeNotPrivate("article", picked.orEmpty()) { said, undo -> notice(said, undo) }
                        st.picked.value = null
                    }) else null,
                    extra = listOfNotNull(
                        // Edit details is for one book; with one picked it is here too.
                        if (n == 1) SelectAction(Icons.Rounded.Info, "Book details") {
                            st.bookFor.value = picked?.firstOrNull(); st.picked.value = null
                        } else null,
                        SelectAction(Icons.Rounded.Replay, "Start over") {
                            bulk("Started ${count(n)} over") { app.startOver(it) }
                        },
                    ),
                    selectAll = { st.picked.value = st.shelf(books, query).shown.map { it.meta.id }.toSet() },
                    remove = {
                        val ids = st.picked.value.orEmpty()
                        st.picked.value = null
                        removeWithUndo(st, ids, snackbar, scope, app)
                    },
                ).toSelectActions()
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    if (moving) {
        val ids = picked.orEmpty()
        FolderPickSheet(
            "Move ${count(n)} to a folder", folders.paths,
            now = ids.map { folders.folderOf(it) }.distinct().singleOrNull(),
            onDismiss = { moving = false },
            onPick = { to ->
                moving = false
                // Undo puts every book back where it was.
                bulk("Moved ${count(n)} to ${FolderTree.name(to).ifEmpty { "Books" }}") { }
                app.bookFolders.moveItems(ids, to)
            },
            newIn = st.folder.value,
            usualKey = Usual.FOLDER + ":book",
        )
    }

    settingCategory?.let { ids ->
        val known = remember(books) { books.map { it.category }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() } }
        QuickPick(
            "Set the category of ${count(ids.size)}", known.map { PickItem(it, it) }, null,
            onPick = { p -> val c = p.id.trim(); settingCategory = null; editPicked({ k -> BulkWords.category(k, c) }) { it.copy(category = c) } },
            onDismiss = { settingCategory = null },
            placeholder = "Find or type a category", allowTyped = true, typedTitle = { "New category \"$it\"" },
        )
    }
    exporting?.let { ids ->
        val chosen = books.filter { it.meta.id in ids && it.highlights.isNotEmpty() }
        ExportSheet(
            "Export highlights",
            listOf(ExportChoice("picked", count(chosen.size), "Highlights", count = chosen.sumOf { it.highlights.size }, highlights = { chosen.map { app.exportSource(it) } })),
            onDismiss = { exporting = null; st.picked.value = null },
        )
    }
    st.folderFor.value?.let { path -> FolderSheet(st, path, folders, snackbar, onDismiss = { st.folderFor.value = null }) }
    st.newFolderIn.value?.let { inside ->
        NewFolderSheet(inside, onDismiss = { st.newFolderIn.value = null }) { name ->
            if (app.bookFolders.create(inside, name).isNotEmpty()) { st.view.value = "folders"; st.folder.value = inside }
        }
    }
}

/** Hides [ids] at once, offers Undo, and removes them for good when Undo has passed. */
private fun removeWithUndo(
    st: BooksState, ids: Set<String>, snackbar: androidx.compose.material3.SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope, app: ObsiReadApp,
) {
    if (ids.isEmpty()) return
    // The app's one soft removal: hidden at once, Undo over every screen, gone for good once it has passed.
    // The removal runs in the app's own scope, so leaving the tab does not leave the books half removed.
    app.removeSoon(ids)
}

/**
 * A folder's sheet, the same in every Obsi app: open, rename, move, reorder, make private, delete. Deleting
 * keeps every book: they move up a level.
 */
@Composable
private fun FolderSheet(st: BooksState, path: String, folders: FolderView, snackbar: androidx.compose.material3.SnackbarHostState, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    FolderOptionsSheet(
        space = app.bookFolders, view = folders, path = path, onDismiss = onDismiss,
        onOpen = if (st.view.value == "folders" && FolderTree.same(st.folder.value, path)) null else ({ st.view.value = "folders"; st.author.value = null; st.series.value = null; st.folder.value = path }),
        onNewInside = { st.newFolderIn.value = path },
        onMoved = { from, to -> FolderTree.moved(st.folder.value, from, to)?.let { st.folder.value = it } },
        onDeleted = { name, undo ->
            FolderTree.moved(st.folder.value, path, FolderTree.parent(path))?.let { st.folder.value = it }
            scope.undoNotice(snackbar, "Deleted $name", undo)
        },
        sort = if (st.sort.value == "title") "az" else "",
    )
}

/**
 * "1 book", "0 books", "1,204 books": the number in this phone's own way of writing it, and the word for
 * one only for exactly one.
 */
internal fun countOf(n: Int, one: String, many: String = one + "s"): String =
    String.format(java.util.Locale.getDefault(), "%,d", n) + " " + if (n == 1) one else many
