package app.obsiread.ui

import app.obsi.core.data.Export
import app.obsi.core.ui.ExportChoice
import app.obsi.core.ui.ExportSheet
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.obsi.core.folder.FolderTree
import app.obsi.core.folder.FolderView
import app.obsi.core.ui.EmptyState
import app.obsi.core.ui.FolderHeader
import app.obsi.core.ui.FolderOptionsSheet
import app.obsi.core.ui.FolderRow
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.IconButton
import app.obsi.core.ui.BackRow
import app.obsi.core.ui.SheetPages
import app.obsi.core.ui.SheetHeader
import app.obsi.core.ui.GroupCard
import app.obsi.core.ui.ListRow
import app.obsi.core.ui.ExportPanel
import app.obsi.core.ui.TextStep
import app.obsi.core.ui.QuickPickPanel
import app.obsi.core.ui.ConfirmStep
import app.obsi.core.ui.MenuChip
import app.obsi.core.ui.MenuChoice
import app.obsi.core.ui.PickItem
import app.obsi.core.ui.QuickPick
import app.obsi.core.ui.SmoothSheet
import app.obsi.core.ui.SortChip
import app.obsi.core.ui.SortChoice
import app.obsi.core.ui.sortedFor
import app.obsi.core.ui.SwipeDone
import app.obsiread.data.Article
import app.obsiread.ObsiReadApp
import app.obsi.core.data.ListFinish
import app.obsi.core.ui.FinishRow

/**
 * What the Library tab shows, like the Books tab: its view (folders, every article, sites, tags, categories),
 * the folder or the site, tag or category you opened, and which articles by how far you are.
 */
class LibraryState(
    val view: MutableState<String>,
    /** The folder you are in, as a path like "Work/Research". "" is the top. */
    val path: MutableState<String>,
    /** The site, tag or category you opened, in the matching view. */
    val group: MutableState<String?>,
    val status: MutableState<String>,
    /** The folder whose options are open. */
    val folderFor: MutableState<String?>,
    /** Where a new folder goes, while its name is asked for. */
    val newFolderIn: MutableState<String?>,
    /** True while you pick several articles to act on them at once. */
    val picking: MutableState<Boolean> = mutableStateOf(false),
    /** The articles picked, by id. */
    val picked: MutableState<Set<String>> = mutableStateOf(emptySet()),
    /** The tag whose options are open. */
    val tagFor: MutableState<String?> = mutableStateOf(null),
    /** The site or category whose options are open: the view ("sites" or "categories") and its name. */
    val groupFor: MutableState<Pair<String, String>?> = mutableStateOf(null),
) {
    /** True when something is opened inside the tab, so Back closes it first. */
    val deep: Boolean get() = group.value != null || view.value == LATER || (isFolders && path.value.isNotEmpty())

    /** True in the Folders view: folders first, then the articles in no folder. */
    val isFolders: Boolean get() = view.value == FOLDERS || view.value == "lists"

    /** Every article the tab shows now, for Select all. Set while the list is laid out. */
    var shownIds: Set<String> = emptySet()

    /** Starts picking, with [id] picked. */
    fun startPicking(id: String) {
        picking.value = true
        picked.value = picked.value + id
    }

    /** Starts picking, with every one of [ids] picked. */
    fun startPicking(ids: Set<String>) {
        if (ids.isEmpty()) return
        picking.value = true
        picked.value = picked.value + ids
    }

    /** Picks or unpicks [id]. Unpicking the last one ends picking. */
    fun toggle(id: String) {
        picked.value = if (id in picked.value) picked.value - id else picked.value + id
        if (picked.value.isEmpty()) picking.value = false
    }

    fun stopPicking() {
        picking.value = false
        picked.value = emptySet()
    }

    fun back() {
        when {
            group.value != null -> group.value = null
            view.value == LATER -> view.value = FOLDERS
            path.value.isNotEmpty() -> path.value = FolderTree.parent(path.value)
        }
    }

    /** Opens a folder by its path, from anywhere. */
    fun openFolder(folder: String) {
        view.value = FOLDERS
        group.value = null
        path.value = FolderTree.clean(folder)
    }

    /** Opens Read later, the one list kept apart from folders. */
    fun openLater() {
        group.value = null
        view.value = LATER
    }

    companion object {
        const val FOLDERS = "all"
        const val LATER = "later"
    }
}

/** [status] is the state filter you used last; blank follows the older "hide done" setting. */
@Composable
fun rememberLibraryState(status: String, hideDone: Boolean) = LibraryState(
    rememberSaveable { mutableStateOf(LibraryState.FOLDERS) },
    rememberSaveable { mutableStateOf("") },
    rememberSaveable { mutableStateOf<String?>(null) },
    rememberSaveable { mutableStateOf(status.ifBlank { if (hideDone) "notdone" else "all" }) },
    remember { mutableStateOf<String?>(null) },
    remember { mutableStateOf<String?>(null) },
    remember { mutableStateOf(false) },
    remember { mutableStateOf(emptySet<String>()) },
    remember { mutableStateOf<String?>(null) },
)

/** Started and not finished. */
fun Article.reading() = !done && positionSec > 5

internal fun Article.inStatus(status: String) = when (status) {
    "notdone" -> !done
    "unread" -> !done && !reading()
    "reading" -> reading()
    "done" -> done
    // The smart lists: offered only once there are enough to fill one (see LibraryViews).
    "quick" -> app.obsiread.data.ReadingFlow.isQuick(this)
    "long" -> app.obsiread.data.ReadingFlow.isLong(this)
    "forgotten" -> app.obsiread.data.ReadingFlow.isForgotten(this, System.currentTimeMillis())
    else -> true
}

val LibrarySortChoices = listOf(
    SortChoice("recent", "Last opened"),
    SortChoice("added", "Date added"),
    SortChoice("title", "Title", firstDown = false),
    SortChoice("author", "Author", firstDown = false),
    SortChoice("length", "Length"),
    SortChoice("progress", "Progress"),
    SortChoice("highlights", "Most highlights"),
)

/** How folders are listed for an article sort: A to Z with Title, else your own order (Move up, Move down). */
internal fun folderSortFor(sort: String) = if (sort == "title") "az" else ""

/** Where an article is from, for the Sites view. A file is grouped by its type, like "PDF", not by its page count. */
internal fun Article.site(): String =
    if (meta.doc) meta.docExt.uppercase().ifBlank { "Files" }
    else meta.siteName.ifBlank { android.net.Uri.parse(meta.url).host?.removePrefix("www.").orEmpty() }.ifBlank { "Other" }

/** Everything the Library tab needs from the screen around it. */
class LibraryInput(
    val articles: List<Article>,
    /** Every item, so a folder's pictures can be found. */
    val everything: List<Article>,
    /** The folders of articles, as they are now. */
    val folders: FolderView,
    /** Read later: the one list kept apart from folders. */
    val later: List<Article>,
    val query: String,
    val layout: String,
    val sort: String,
    val down: Boolean,
    /** True when the pinned row above already shows pinned items, so the main list leaves them out. */
    val pinnedAbove: Boolean,
)

/**
 * The library, like the Books tab: one row of chips, then the articles as you picked to see them. In the
 * Folders view it is a file manager: the folders where you are, then the articles in no folder.
 */
fun LazyListScope.libraryTab(
    st: LibraryState,
    input: LibraryInput,
    onLayout: (String) -> Unit,
    onSort: (String, Boolean) -> Unit,
    onStatus: (String) -> Unit,
    onOpen: (String) -> Unit,
    onMore: (String) -> Unit,
    onMoreInList: (String) -> Unit,
    onToggleDone: (String) -> Unit,
    /** A hold on a row (not picking): opens [holdMenu] out of that row. Null opens the sheet, as ⋮ does. */
    onHold: ((list: String, id: String) -> Unit)? = null,
    holdMenu: @Composable (list: String, id: String) -> Unit = { _, _ -> },
) {
    val articles = input.articles
    val searching = input.query.isNotBlank()
    if (articles.isEmpty() && input.folders.paths.isEmpty() && input.later.isEmpty()) {
        item("lib-empty") { EmptyShelf() }
        return
    }
    if (!searching && st.view.value != LibraryState.LATER) item("lib-views") { LibraryViews(st, input, onLayout, onSort, onStatus) }

    fun sorted(list: List<Article>) = list.sortedFor(LibrarySortChoices.firstOrNull { it.id == input.sort }, input.down) { it.sortedBy(input.sort) }
    // While picking, a tap picks. A long press opens the article's actions, like everywhere in the app; picking
    // several starts from the "Select" row at the top of that sheet.
    val picking = st.picking.value
    val picked = st.picked.value
    val tap: (String) -> Unit = { id -> if (st.picking.value) st.toggle(id) else onOpen(id) }
    st.shownIds = emptySet()
    /** [where]: each row also says which folder it is in, for search, where the folder is not open. */
    fun shown(all: List<Article>, tag: String, more: (String) -> Unit = onMore, where: Boolean = false) {
        val hold: (String) -> Unit = { id -> if (st.picking.value) st.toggle(id) else if (onHold != null) onHold(tag, id) else more(id) }
        // An article can be in a list twice after a sync merge; each shows once, so no two rows share a key.
        val list = all.distinctBy { it.meta.id }
        st.shownIds = st.shownIds + list.map { it.meta.id }
        if (list.isEmpty()) return
        if (where) {
            items(list, key = { "lw$tag" + it.meta.id }) { v ->
                Box {
                    VideoRow(v, more, onLongPress = hold, picked = if (picking) v.meta.id in picked else null, folder = input.folders.folderOf(v.meta.id)) { tap(v.meta.id) }
                    holdMenu(tag, v.meta.id)
                }
            }
            return
        }
        when (input.layout) {
            "grid" -> items(list.chunked(2), key = { "lg$tag" + it.first().meta.id }) { pair -> VideoGridRow(pair, tap, more, onLongPress = hold, picked = picked, holdMenu = { id -> holdMenu(tag, id) }) }
            "compact" -> items(list, key = { "lc$tag" + it.meta.id }) { v -> Box { VideoCompactRow(v, tap, more, onLongPress = hold, picked = v.meta.id in picked); holdMenu(tag, v.meta.id) } }
            else -> items(list, key = { "lv$tag" + it.meta.id }) { v ->
                Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
                    val app = LocalApp.current
                    SwipeDone(v.done, { onToggleDone(v.meta.id) }, v.pinned, { app.library.edit(v.meta.id) { it.copy(pinned = !it.pinned) } }, enabled = !picking) {
                        VideoRow(v, more, onLongPress = hold, picked = if (picking) v.meta.id in picked else null) { tap(v.meta.id) }
                    }
                    holdMenu(tag, v.meta.id)
                }
            }
        }
    }
    val status = st.status.value
    val inStatus = articles.filter { it.inStatus(status) }
    // A state filter that hides everything says so, with the one way out right there (as in ObsiTube).
    val clear: (() -> Unit)? = if (status != "all") ({ st.status.value = "all"; onStatus("all") }) else null

    if (searching) {
        // Search looks in every folder, and each row says where it is.
        val hits = articles.filter { it.matchesQuery(input.query) }
        if (hits.isEmpty()) item("lib-none") { Hint("Nothing matches \"${input.query}\".") }
        shown(sorted(hits), "s", where = true)
        return
    }

    when (st.view.value) {
        LibraryState.LATER -> {
            item("lw-head") { BackRow("Read later", { st.back() }, articleCount(input.later.size)) }
            if (input.later.isEmpty()) item("lw-none") { Hint("Nothing to read later. Hold an article and tap Read later.") }
            shown(sorted(input.later), "w", onMoreInList)
        }
        "every" -> {
            val list = inStatus.filter { !(input.pinnedAbove && it.pinned) }
            if (list.isEmpty()) item("lib-none") {
                Hint(if (articles.isNotEmpty() && articles.all { it.pinned } && input.pinnedAbove) "Everything here is pinned." else "No article matches this filter.")
            }
            shown(sorted(list), "e")
        }
        "sites", "tags", "categories" -> {
            val v = st.view.value
            val groups: Map<String, List<Article>> = when (v) {
                "sites" -> inStatus.groupBy { it.site() }
                // "AI" and "ai" are one tag, and an article with both shows in it once.
                "tags" -> inStatus.flatMap { a -> a.tags.map { it.lowercase() to a } }.groupBy({ it.first }, { it.second }).mapValues { (_, l) -> l.distinctBy { it.meta.id } }
                else -> inStatus.filter { it.category.isNotBlank() }.groupBy { it.category.trim() }
            }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
            val open = st.group.value
            if (open == null) {
                // Tags being added in the background, to articles saved before (Settings > AI service).
                if (v == "tags") item("lib-g-tagging") {
                    val p by app.obsi.core.ai.AutoTags.progress.collectAsState()
                    p?.takeIf { it.worthShowing }?.let { Hint(app.obsi.core.ai.AutoTags.progressLine(it, "articles")) }
                }
                if (groups.isEmpty()) item("lib-g-none") {
                    val anyAtAll = when (v) { "tags" -> articles.any { it.tags.isNotEmpty() }; "categories" -> articles.any { it.category.isNotBlank() }; else -> articles.isNotEmpty() }
                    FilterHint(when {
                        anyAtAll -> "Nothing matches this filter."
                        v == "tags" -> "No article has a tag yet. Hold an article to add tags."
                        v == "categories" -> "No article has a category yet. Hold an article and tap Edit details."
                        else -> "Nothing matches this filter."
                    }, clear)
                }
                groups.forEach { (name, list) ->
                    val icon = when (v) { "sites" -> Icons.Rounded.Public; "tags" -> Icons.Rounded.Tag; else -> Icons.Rounded.Category }
                    item("lib-g-$v-$name") {
                        // Hold a tag, a site or a category for what can be done to all of it.
                        HoldGroupRow(icon, if (v == "tags") "#$name" else name, articleCount(list.size), onLongClick = { if (v == "tags") st.tagFor.value = name else st.groupFor.value = v to name }) { st.group.value = name }
                    }
                }
            } else {
                val list = groups[open].orEmpty()
                item("lib-g-head") { BackRow(if (v == "tags") "#$open" else open, { st.group.value = null }, articleCount(list.size)) }
                if (list.isEmpty()) item("lib-g-empty") { FilterHint("Nothing here matches this filter.", clear) }
                shown(sorted(list), "g")
            }
        }
        else -> foldersView(st, input, inStatus, clear) { list -> shown(sorted(list), "a") }
    }
}

/**
 * The Folders view, like a file manager: where you are, the folders in it, then its articles. At the top,
 * Read later comes first, and the articles below are the ones in no folder.
 */
private fun LazyListScope.foldersView(st: LibraryState, input: LibraryInput, inStatus: List<Article>, clear: (() -> Unit)?, articlesOf: (List<Article>) -> Unit) {
    val fv = input.folders
    // A folder that is gone (deleted, or emptied on another phone): up to the nearest one still there.
    var at = st.path.value
    while (at.isNotEmpty() && !fv.has(at)) at = FolderTree.parent(at)
    if (at != st.path.value) st.path.value = at
    val here = fv.spell(at)
    val byId = input.everything.associateBy { it.meta.id }
    if (here.isNotEmpty()) item("lf-head") {
        FolderHeader(
            "Library", here, fv.label(here, "article", "articles"), onBack = { st.back() }, onGo = { st.path.value = it },
            trailing = { IconButton(onClick = { st.folderFor.value = here }) { Icon(Icons.Rounded.MoreHoriz, "Folder options") } },
        )
    }
    if (here.isEmpty() && input.later.isNotEmpty()) item("lf-later") {
        HoldGroupRow(Icons.Rounded.WatchLater, "Read later", articleCount(input.later.size), null) { st.openLater() }
    }
    val kids = fv.children(here, folderSortFor(input.sort))
    items(kids, key = { "lf-f-" + it.lowercase() }) { p ->
        FolderRow(
            FolderTree.name(p), fv.label(p, "article", "articles"),
            fv.coverIds(p).mapNotNull { id -> byId[id]?.meta?.image?.takeIf { it.isNotBlank() } },
            onClick = { st.path.value = p }, onLongClick = { st.folderFor.value = p },
        )
    }
    val inHere = fv.itemsIn(here).toHashSet()
    val list = inStatus.filter { it.meta.id in inHere && !(here.isEmpty() && input.pinnedAbove && it.pinned) }
    if (list.isNotEmpty()) {
        if (kids.isNotEmpty()) item("lf-gap") { Spacer(Modifier.padding(top = 8.dp)) }
        articlesOf(list)
    }
    // Every article in this folder done: one row at the foot opens the next folder with something left, or puts
    // this one away in Archive. Folders already in Archive are never offered as next.
    if (here.isNotEmpty() && input.query.isBlank()) {
        fun put(p: String) = p.equals(ListFinish.ARCHIVE, true) || p.startsWith(ListFinish.ARCHIVE + "/", true)
        val mine = fv.itemsIn(here)
        val offer = ListFinish.offer(
            fv.paths.filter { it == here || !put(it) }.map { p -> ListFinish.Part(p, FolderTree.where(p), fv.itemsIn(p)) },
            here, { byId[it]?.done == true }, canArchive = !put(here),
        )
        if (offer != null) item("lf-finish") { FolderFinish(offer, mine.size, here, fv.space) { st.path.value = it } }
    }
    if (kids.isEmpty() && list.isEmpty()) item("lf-none") {
        when {
            here.isNotEmpty() && fv.count(here) == 0 ->
                EmptyState(Icons.Rounded.Folder, "This folder is empty", "Hold an article and tap Move to a folder. Or pick several, then Move.")
            here.isNotEmpty() -> FilterHint("Nothing in this folder matches this filter.", clear)
            input.articles.isNotEmpty() && input.articles.all { it.pinned } && input.pinnedAbove -> Hint("Everything here is pinned.")
            else -> FilterHint("No article matches this filter.", clear)
        }
    }
}

/** The finished folder's one row: Next opens that folder; Archive moves this one into Archive, with Undo. */
@Composable
private fun FolderFinish(offer: ListFinish.Offer, total: Int, here: String, space: String, onGo: (String) -> Unit) {
    val app = LocalApp.current
    FinishRow(offer, total, archive = "Archive this folder", onClick = {
        when (offer) {
            is ListFinish.Offer.Next -> onGo(offer.id)
            ListFinish.Offer.Archive -> {
                val folders = if (space == app.bookFolders.space) app.bookFolders else app.articleFolders
                val from = FolderTree.parent(here)
                val had = folders.paths().any { FolderTree.same(it, ListFinish.ARCHIVE) }
                val box = folders.ensure(ListFinish.ARCHIVE)
                folders.move(here, box)?.let { moved ->
                    onGo(from)
                    // The Archive folder, when this made it: Undo takes it away again while nothing else is in it.
                    app.undoable.value = ObsiReadApp.Undoable("Moved ${FolderTree.name(here)} to ${ListFinish.ARCHIVE}") {
                        folders.move(moved, from)
                        if (!had && folders.isEmpty(box)) folders.delete(box)
                    }
                }
            }
        }
    })
}

/** A line saying the filter hides everything, with Clear the filter under it when [onClear] is given. */
@Composable
private fun FilterHint(text: String, onClear: (() -> Unit)?) {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onClear != null) TextButton(onClick = onClear, contentPadding = PaddingValues(0.dp)) { Text("Clear the filter") }
    }
}

private fun articleCount(n: Int) = "$n article${if (n == 1) "" else "s"}"

/**
 * Quick reads, long reads and the ones you forgot: each shows only once [ReadingFlow.SMART_MIN] articles are in
 * it (or while it is the one picked), so the menu stays short until a list is worth having.
 */
private fun smartChoices(a: List<Article>, picked: String): List<MenuChoice> {
    val now = System.currentTimeMillis()
    val flow = app.obsiread.data.ReadingFlow
    return listOf(
        Triple("quick", "Quick reads, ${flow.QUICK_MINUTES} min or less", a.count { flow.isQuick(it) }),
        Triple("long", "Long reads, ${flow.LONG_MINUTES} min or more", a.count { flow.isLong(it) }),
        Triple("forgotten", "Not opened in a month", a.count { flow.isForgotten(it, now) }),
    ).filter { (id, _, n) -> n >= flow.SMART_MIN || id == picked }.map { (id, label, n) -> MenuChoice(id, label, n) }
}

/** One row: the view, which articles by how far you are, the sort, how they are laid out, and New folder. */
@Composable
private fun LibraryViews(st: LibraryState, input: LibraryInput, onLayout: (String) -> Unit, onSort: (String, Boolean) -> Unit, onStatus: (String) -> Unit) {
    val a = input.articles
    val hasCategories = a.any { it.category.isNotBlank() }
    LazyRow(Modifier.padding(top = 8.dp, bottom = 4.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item("view") {
            MenuChip(
                listOfNotNull(
                    MenuChoice(LibraryState.FOLDERS, "Folders"),
                    MenuChoice("every", "Every article"),
                    MenuChoice("sites", "Sites"),
                    MenuChoice("tags", "Tags"),
                    if (hasCategories || st.view.value == "categories") MenuChoice("categories", "Categories") else null,
                ),
                if (st.isFolders) LibraryState.FOLDERS else st.view.value, { id -> st.view.value = id; st.path.value = ""; st.group.value = null },
            )
        }
        item("status") {
            MenuChip(
                listOf(
                    MenuChoice("all", "Any state", a.size),
                    MenuChoice("notdone", "Not done", a.count { !it.done }),
                    MenuChoice("unread", "To read", a.count { !it.done && !it.reading() }),
                    MenuChoice("reading", "Reading", a.count { it.reading() }),
                    MenuChoice("done", "Done", a.count { it.done }),
                ) + smartChoices(a, st.status.value),
                st.status.value, { st.status.value = it; onStatus(it) },
            )
        }
        item("sort") { SortChip(LibrarySortChoices, input.sort, input.down, onSort) }
        item("layout") {
            MenuChip(
                listOf(MenuChoice("list", "Rows"), MenuChoice("grid", "Grid"), MenuChoice("compact", "Compact")),
                input.layout.takeIf { it in setOf("grid", "compact") } ?: "list", onLayout,
            )
        }
        if (st.isFolders) item("new-folder") {
            AssistChip(
                onClick = { st.newFolderIn.value = st.path.value },
                label = { Text(if (st.path.value.isEmpty()) "New folder" else "New folder here") },
                leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, Modifier.size(18.dp)) },
            )
        }
    }
}

/**
 * A folder's options, from holding it or from Options in it: the folder things everyone has (core's
 * [FolderOptionsSheet]), plus Add all to Up next and Export. Deleting it keeps every article.
 */
@Composable
fun LibraryFolderSheet(path: String, st: LibraryState, view: FolderView, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val settings by app.settings.state.collectAsState()
    var exporting by remember { mutableStateOf<String?>(null) }
    val inside = view.itemsUnder(path)
    val ex = exporting
    if (ex == null) FolderOptionsSheet(
        space = app.articleFolders, view = view, path = path, onDismiss = onDismiss,
        onOpen = if (st.isFolders && FolderTree.same(st.path.value, path)) null else ({ st.openFolder(path) }),
        onNewInside = { st.newFolderIn.value = path },
        onMoved = { from, to -> FolderTree.moved(st.path.value, from, to)?.let { st.path.value = it } },
        onDeleted = { name, undo ->
            FolderTree.moved(st.path.value, path, FolderTree.parent(path))?.let { st.path.value = it }
            app.undoable.value = ObsiReadApp.Undoable("Deleted $name", undo)
        },
        sort = folderSortFor(settings.librarySort),
        extra = { close ->
            if (inside.isNotEmpty()) {
                ListRow(Icons.AutoMirrored.Rounded.PlaylistPlay, "Listen to all next", subtitle = articleCount(inside.size)) { app.queue.playNext(inside); close() }
                ListRow(Icons.Rounded.QueueMusic, "Add all to Up next") { app.queue.addToEnd(inside); close() }
            }
        },
        more = { _, _ ->
            if (inside.isNotEmpty()) ListRow(Icons.Rounded.IosShare, "Export this folder") { exporting = path }
        },
    ) else {
        // The options sheet steps aside for the export sheet, which closes both when done.
        val videos by app.library.articles.collectAsState()
        val ids = view.itemsUnder(ex).toHashSet()
        val items = videos.filter { it.meta.id in ids }
        val name = FolderTree.name(ex)
        val marked = items.filter { it.highlights.isNotEmpty() }
        ExportSheet(
            "Export $name",
            buildList {
                add(ExportChoice("items", "Articles", name, count = items.size, rows = { items.map(app::exportRow) }))
                if (marked.isNotEmpty()) add(ExportChoice("hl", "Highlights", "$name highlights", count = marked.sumOf { it.highlights.size }, highlights = { marked.map(app::exportSource) }))
            },
            onDismiss = { exporting = null; onDismiss() },
        )
    }
}

/** A site, tag or category row. [onLongClick], when given, opens its options. */
@Composable
private fun HoldGroupRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onLongClick: (() -> Unit)?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(16.dp))
            .combinedClickable(onLongClick = onLongClick, onClick = onClick)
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

/** A tag's options, from holding it in the Tags view: rename it, or take it off every article. */
@Composable
fun TagOptionsSheet(tag: String, st: LibraryState, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val videos by app.library.articles.collectAsState()
    val with = videos.filter { a -> a.tags.any { it.equals(tag, true) } }
    var step by remember { mutableStateOf<String?>(null) }
    val scheme = MaterialTheme.colorScheme
    SmoothSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
        SheetPages(step, onBack = { step = null }) { page -> when (page) {
            null -> Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetHeader("#$tag", articleCount(with.size))
                GroupCard {
                    ListRow(Icons.Rounded.SelectAll, "Select") { selectGroup(st, tag.lowercase(), with); onDismiss() }
                }
                GroupCard {
                    ListRow(Icons.Rounded.Edit, "Rename", subtitle = "A name another tag has joins the two") { step = "rename" }
                    ListRow(Icons.Rounded.Delete, "Delete this tag", scheme.error, "The articles stay") {
                        val before = with.associate { it.meta.id to it.tags }
                        app.library.editMany(before.keys) { a -> a.copy(tags = a.tags.filterNot { it.equals(tag, true) }) }
                        app.undoable.value = ObsiReadApp.Undoable("Deleted #$tag") {
                            app.library.editMany(before.keys) { a -> a.copy(tags = before[a.meta.id] ?: a.tags) }
                        }
                        if (st.group.value.equals(tag, true)) st.group.value = null
                        onDismiss()
                    }
                }
            }
            "rename" -> TextStep("Rename #$tag", tag, "A tag, like reading", onBack = { step = null }) { raw ->
                val to = raw.trim().removePrefix("#").replace(' ', '-')
                if (to.isNotEmpty()) {
                    app.library.editMany(with.map { it.meta.id }.toSet()) { a ->
                        a.copy(tags = a.tags.map { if (it.equals(tag, true)) to else it }.distinctBy { it.lowercase() })
                    }
                    if (st.group.value.equals(tag, true)) st.group.value = to.lowercase()
                }
                onDismiss()
            }
            else -> androidx.compose.runtime.LaunchedEffect(page) { step = null }
        } }
    }
}

/** Opens a tag, site or category and picks every article in it, so the bar at the top acts on all of them. */
private fun selectGroup(st: LibraryState, name: String, list: List<Article>) {
    st.group.value = name
    st.startPicking(list.map { it.meta.id }.toSet())
}

/** What can be done to every article of one site or category: pick them all, finish them all, or rename a category. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun GroupOptionsSheet(view: String, name: String, st: LibraryState, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val videos by app.library.articles.collectAsState()
    val removing by app.removing.collectAsState()
    val inIt = videos.filter { a ->
        a.playlistId.isEmpty() && !a.meta.isBook && a.meta.id !in removing && a.inStatus(st.status.value) &&
            if (view == "sites") a.site() == name else a.category.trim() == name
    }
    var step by remember { mutableStateOf<String?>(null) }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
        SheetPages(step, onBack = { step = null }) { page -> when (page) {
            null -> Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetHeader(name, articleCount(inIt.size))
                GroupCard {
                    ListRow(Icons.Rounded.SelectAll, "Select") { selectGroup(st, name, inIt); onDismiss() }
                }
                val open = inIt.filter { !it.done }
                if (open.isNotEmpty() || view == "categories") GroupCard {
                    if (open.isNotEmpty()) ListRow(Icons.Rounded.CheckCircle, "Mark all as done") {
                        val before = open.associate { it.meta.id to it.doneAt }
                        app.setDone(before.keys, true)
                        app.undoable.value = ObsiReadApp.Undoable(if (before.size == 1) "Marked as done" else "Marked ${before.size} as done") {
                            app.library.editMany(before.keys) { a -> a.copy(doneAt = before[a.meta.id] ?: a.doneAt) }
                        }
                        onDismiss()
                    }
                    if (view == "categories") {
                        ListRow(Icons.Rounded.Edit, "Rename") { step = "rename" }
                        ListRow(Icons.Rounded.Delete, "Clear this category", MaterialTheme.colorScheme.error, "The articles stay") {
                            val before = inIt.associate { it.meta.id to it.category }
                            app.library.editMany(before.keys) { it.copy(category = "") }
                            app.undoable.value = ObsiReadApp.Undoable("Cleared $name") {
                                app.library.editMany(before.keys) { a -> a.copy(category = before[a.meta.id] ?: a.category) }
                            }
                            if (st.group.value == name) st.group.value = null
                            onDismiss()
                        }
                    }
                }
            }
            "rename" -> TextStep("Rename $name", name, "A category, like Learning", onBack = { step = null }) { to ->
                val ids = inIt.map { it.meta.id }.toSet()
                app.library.editMany(ids) { it.copy(category = to.trim()) }
                if (st.group.value == name) st.group.value = to.trim()
                onDismiss()
            }
            else -> androidx.compose.runtime.LaunchedEffect(page) { step = null }
        } }
    }
}
