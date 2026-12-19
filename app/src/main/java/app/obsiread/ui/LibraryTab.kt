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
import app.obsi.core.data.ListTree
import app.obsi.core.data.Playlist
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
import app.obsiread.data.Article
import app.obsiread.ObsiReadApp

/**
 * What the Library tab shows, like the Books tab: its view (all, lists, sites, tags, categories), the list
 * folder or the site, tag or category you opened, and which articles by how far you are.
 */
class LibraryState(
    val view: MutableState<String>,
    /** The list you are in, as a name like "Work/Research". "" is the top. */
    val path: MutableState<String>,
    /** The site, tag or category you opened, in the matching view. */
    val group: MutableState<String?>,
    val status: MutableState<String>,
    /** The list or folder whose options are open. */
    val listFor: MutableState<String?>,
    /** Where a new list goes, while its name is asked for. */
    val newListIn: MutableState<String?>,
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
    val deep: Boolean get() = group.value != null || (view.value == "lists" && path.value.isNotEmpty())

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
            path.value.isNotEmpty() -> path.value = ListTree.parent(path.value)
        }
    }

    /** Opens a list by its name, from anywhere. */
    fun openList(title: String) {
        view.value = "lists"
        group.value = null
        path.value = ListTree.clean(title)
    }
}

/** [status] is the state filter you used last; blank follows the older "hide done" setting. */
@Composable
fun rememberLibraryState(status: String, hideDone: Boolean) = LibraryState(
    rememberSaveable { mutableStateOf("all") },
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

/** Where an article is from, for the Sites view. A file is grouped by its type, like "PDF", not by its page count. */
internal fun Article.site(): String =
    if (meta.doc) meta.docExt.uppercase().ifBlank { "Files" }
    else meta.siteName.ifBlank { android.net.Uri.parse(meta.url).host?.removePrefix("www.").orEmpty() }.ifBlank { "Other" }

/** Everything the Library tab needs from the screen around it. */
class LibraryInput(
    val articles: List<Article>,
    /** Every item, also ones only in a list, so a list can show them all. */
    val everything: List<Article>,
    val playlists: List<Playlist>,
    val query: String,
    val layout: String,
    val sort: String,
    val down: Boolean,
    /** True when the pinned row above already shows pinned items, so the main list leaves them out. */
    val pinnedAbove: Boolean,
)

/**
 * The library, like the Books tab: one row of chips, then the articles as you picked to see them.
 * Lists are folders: a list can hold lists ("Work/Research"), and a list can be opened like a folder.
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
) {
    val articles = input.articles
    val searching = input.query.isNotBlank()
    if (articles.isEmpty() && input.playlists.isEmpty()) {
        item("lib-empty") { EmptyShelf() }
        return
    }
    if (!searching) item("lib-views") { LibraryViews(st, input, onLayout, onSort, onStatus) }

    fun sorted(list: List<Article>) = list.sortedFor(LibrarySortChoices.firstOrNull { it.id == input.sort }, input.down) { it.sortedBy(input.sort) }
    // While picking, a tap picks. A long press opens the article's actions, like everywhere in the app; picking
    // several starts from the "Select" row at the top of that sheet.
    val picking = st.picking.value
    val picked = st.picked.value
    val tap: (String) -> Unit = { id -> if (st.picking.value) st.toggle(id) else onOpen(id) }
    st.shownIds = emptySet()
    fun shown(all: List<Article>, tag: String, more: (String) -> Unit = onMore) {
        val hold: (String) -> Unit = { id -> if (st.picking.value) st.toggle(id) else more(id) }
        // An article can be in a list twice after a sync merge; each shows once, so no two rows share a key.
        val list = all.distinctBy { it.meta.id }
        st.shownIds = st.shownIds + list.map { it.meta.id }
        if (list.isEmpty()) return
        when (input.layout) {
            "grid" -> items(list.chunked(2), key = { "lg$tag" + it.first().meta.id }) { pair -> VideoGridRow(pair, tap, more, onLongPress = hold, picked = picked) }
            "compact" -> items(list, key = { "lc$tag" + it.meta.id }) { v -> VideoCompactRow(v, tap, more, onLongPress = hold, picked = v.meta.id in picked) }
            else -> items(list, key = { "lv$tag" + it.meta.id }) { v ->
                Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
                    val app = LocalApp.current
                    SwipeDone(v.done, { onToggleDone(v.meta.id) }, v.pinned, { app.library.edit(v.meta.id) { it.copy(pinned = !it.pinned) } }, enabled = !picking) {
                        VideoRow(v, more, onLongPress = hold, picked = if (picking) v.meta.id in picked else null) { tap(v.meta.id) }
                    }
                }
            }
        }
    }
    val status = st.status.value
    val inStatus = articles.filter { it.inStatus(status) }

    if (searching) {
        val hits = articles.filter { it.matchesQuery(input.query) }
        if (hits.isEmpty()) item("lib-none") { Hint("Nothing matches \"${input.query}\".") }
        shown(sorted(hits), "s")
        return
    }

    when (st.view.value) {
        "lists" -> listsView(st, input) { list -> shown(sorted(list), "l", onMoreInList) }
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
                if (groups.isEmpty()) item("lib-g-none") {
                    val anyAtAll = when (v) { "tags" -> articles.any { it.tags.isNotEmpty() }; "categories" -> articles.any { it.category.isNotBlank() }; else -> articles.isNotEmpty() }
                    Hint(when {
                        anyAtAll -> "Nothing matches this filter."
                        v == "tags" -> "No article has a tag yet. Hold an article to add tags."
                        v == "categories" -> "No article has a category yet."
                        else -> "Nothing matches this filter."
                    })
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
                if (list.isEmpty()) item("lib-g-empty") { Hint("Nothing here matches this filter.") }
                shown(sorted(list), "g")
            }
        }
        else -> {
            val list = inStatus.filter { !(input.pinnedAbove && it.pinned) }
            if (list.isEmpty()) item("lib-none") {
                Hint(if (articles.isNotEmpty() && articles.all { it.pinned } && input.pinnedAbove) "Everything here is pinned." else "No article matches this filter.")
            }
            shown(sorted(list), "a")
        }
    }
}

/** One list folder: the lists inside it, then the articles in the list of the same name, shown by [articlesOf]. */
private fun LazyListScope.listsView(st: LibraryState, input: LibraryInput, articlesOf: (List<Article>) -> Unit) {
    val here = st.path.value
    val names = input.playlists.map { it.title }
    val list = input.playlists.firstOrNull { ListTree.clean(it.title) == here && here.isNotEmpty() }
    val kids = ListTree.children(names, here)
    val byId = input.everything.associateBy { it.meta.id }
    if (here.isNotEmpty()) {
        val inside = list?.videoIds?.distinct()?.size ?: 0
        item("ls-head") {
            // The path above it is in the title, so the line under it can say what it holds, like every other list.
            BackRow(ListTree.leaf(here), { st.back() }, listOfNotNull(ListTree.parent(here).ifEmpty { null }, countsLabel(inside, kids.size)).joinToString(" · "))
        }
        item("ls-actions") {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item("new") { AssistChip(onClick = { st.newListIn.value = here }, label = { Text("New list here") }, leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)) }) }
                item("more") { AssistChip(onClick = { st.listFor.value = here }, label = { Text("Options") }, leadingIcon = { Icon(Icons.Rounded.MoreHoriz, null, Modifier.size(18.dp)) }) }
            }
        }
    } else {
        item("ls-new") {
            TextButton(onClick = { st.newListIn.value = "" }, modifier = Modifier.padding(horizontal = 10.dp)) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("New list")
            }
        }
    }
    kids.forEach { (path, below) ->
        val node = input.playlists.firstOrNull { ListTree.clean(it.title) == path }
        val subLists = below.count { it != path }
        item("ls-k-$path") {
            ListNodeRow(node, byId, ListTree.leaf(path), countsLabel(node?.videoIds?.distinct()?.size ?: 0, subLists), subLists > 0,
                onClick = { st.path.value = path }, onLongClick = { st.listFor.value = path })
        }
    }
    val inList = list?.videoIds.orEmpty().distinct().mapNotNull { byId[it] }.filter { it.inStatus(st.status.value) }
    if (inList.isNotEmpty()) {
        if (kids.isNotEmpty()) item("ls-gap") { Spacer(Modifier.padding(top = 8.dp)) }
        articlesOf(inList)
    }
    if (kids.isEmpty() && inList.isEmpty()) item("ls-none") {
        Hint(
            when {
                here.isEmpty() -> "No lists yet. Tap New list to make one. A list can hold other lists, like folders."
                (list?.videoIds?.isNotEmpty() == true) -> "Nothing in this list matches this filter."
                else -> "This list is empty. Hold an article and tap Add to a list."
            },
        )
    }
}

private fun articleCount(n: Int) = "$n article${if (n == 1) "" else "s"}"

private fun countsLabel(articles: Int, lists: Int): String = listOfNotNull(
    if (articles > 0 || lists == 0) articleCount(articles) else null,
    if (lists > 0) "$lists list${if (lists == 1) "" else "s"}" else null,
).joinToString(" · ")

/** A list in the lists view: its first article's picture, or a folder when it holds other lists. */
@Composable
private fun ListNodeRow(node: Playlist?, videos: Map<String, Article>, title: String, subtitle: String, folder: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(16.dp))
            .combinedClickable(source, null, onLongClick = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onLongClick()
            }, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (node != null && !folder && node.videoIds.isNotEmpty()) {
            PlaylistThumb(node, videos, Modifier.width(72.dp))
        } else {
            Box(Modifier.width(72.dp).androidxAspect().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                Icon(if (folder) Icons.Rounded.Folder else Icons.Rounded.QueueMusic, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One row: the view, which articles by how far you are, the sort, and how they are laid out. */
@Composable
private fun LibraryViews(st: LibraryState, input: LibraryInput, onLayout: (String) -> Unit, onSort: (String, Boolean) -> Unit, onStatus: (String) -> Unit) {
    val a = input.articles
    val hasCategories = a.any { it.category.isNotBlank() }
    LazyRow(Modifier.padding(top = 8.dp, bottom = 4.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item("view") {
            MenuChip(
                listOfNotNull(
                    MenuChoice("all", "All articles"),
                    MenuChoice("lists", "Lists", input.playlists.size),
                    MenuChoice("sites", "Sites"),
                    MenuChoice("tags", "Tags"),
                    if (hasCategories || st.view.value == "categories") MenuChoice("categories", "Categories") else null,
                ),
                st.view.value, { id -> st.view.value = id; st.path.value = ""; st.group.value = null },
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
                ),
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
    }
}

/**
 * What you can do with a list or a folder of lists: open it, read it all aloud, rename it, move it into another
 * list, make a list inside it, and delete it. Renaming or moving takes the lists inside it along.
 */
@Composable
fun ListOptionsSheet(path: String, st: LibraryState, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val playlists by app.playlists.all.collectAsState()
    val videos by app.library.articles.collectAsState()
    val list = playlists.firstOrNull { ListTree.clean(it.title) == path }
    val below = playlists.filter { ListTree.clean(it.title).let { t -> t == path || t.startsWith("$path/") } }
    // Rename, move and export slide in inside this sheet. Back slides back to the list's rows.
    var step by remember { mutableStateOf<String?>(null) }
    val back = { step = null }
    val scheme = MaterialTheme.colorScheme
    val ctx = androidx.compose.ui.platform.LocalContext.current
    /** Renames or moves the list, and says so when it joined a list that already had the name. */
    fun moveTo(to: String) {
        val merges = app.playlists.wouldMerge(path, to)
        app.playlists.renamePath(path, to)
        if (merges) android.widget.Toast.makeText(ctx, "Joined with ${ListTree.leaf(to)}", android.widget.Toast.LENGTH_SHORT).show()
        if (st.path.value == path || st.path.value.startsWith("$path/")) st.path.value = to + st.path.value.removePrefix(path)
        onDismiss()
    }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
      SheetPages(step, onBack = back) { page -> when (page) {
        null -> Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader(ListTree.leaf(path), ListTree.parent(path).ifEmpty { "Lists" })
            val all = below.flatMap { it.videoIds }.distinct()
            GroupCard {
                ListRow(Icons.Rounded.Folder, "Open", subtitle = countsLabel(list?.videoIds?.distinct()?.size ?: 0, below.count { it.id != list?.id })) { st.openList(path); onDismiss() }
                if (all.isNotEmpty()) ListRow(Icons.Rounded.QueueMusic, "Add all to Up next", subtitle = "${articleCount(all.size)}, lists inside it too") { app.queue.add(*all.toTypedArray()); onDismiss() }
                if (list != null) ListRow(
                    Icons.Rounded.CheckCircle,
                    if (list.removeWhenWatched) "Keep articles I finish" else "Remove articles as I finish them",
                    subtitle = if (list.removeWhenWatched) "Now a finished article leaves this list." else "Now finished articles stay in this list.",
                ) { app.playlists.setRemoveWhenWatched(list.id, !list.removeWhenWatched) }
            }
            GroupCard {
                ListRow(Icons.Rounded.CreateNewFolder, "New list inside", subtitle = "It goes in ${ListTree.leaf(path)}") { st.newListIn.value = path; onDismiss() }
                ListRow(Icons.Rounded.Edit, "Rename", subtitle = "Lists inside it keep their place") { step = "rename" }
                ListRow(Icons.Rounded.DriveFileMove, "Move into a list", subtitle = ListTree.parent(path).ifEmpty { "Now at the top" }) { step = "move" }
                if (all.isNotEmpty()) ListRow(Icons.Rounded.IosShare, "Export this list", subtitle = "As a file: its articles, or their highlights") { step = "export" }
            }
            // A folder that only holds lists can go too. The articles always stay in your library, and Undo brings the lists back.
            if (below.isNotEmpty()) GroupCard {
                val inside = below.count { it.id != list?.id }
                ListRow(
                    Icons.Rounded.Delete, if (inside > 0) "Delete with the lists inside" else "Delete this list", scheme.error,
                    "The articles stay in your library",
                ) {
                    val gone = below
                    app.playlists.removePath(path)
                    val n = gone.size
                    app.undoable.value = ObsiReadApp.Undoable(if (n == 1) "Deleted ${ListTree.leaf(path)}" else "Deleted $n lists") {
                        app.playlists.editAll { now -> now + gone.filter { g -> now.none { it.id == g.id } } }
                    }
                    if (st.path.value == path || st.path.value.startsWith("$path/")) st.path.value = ListTree.parent(path)
                    onDismiss()
                }
            }
        }
        "export" -> {
            val byId = videos.associateBy { it.meta.id }
            val items = below.flatMap { it.videoIds }.distinct().mapNotNull { byId[it] }
            val name = ListTree.leaf(path)
            ExportPanel(
                "Export $name",
                buildList {
                    add(ExportChoice("items", "Articles", name, count = items.size, rows = { items.map(app::exportRow) }))
                    val marked = items.filter { it.highlights.isNotEmpty() }
                    if (marked.isNotEmpty()) add(ExportChoice("hl", "Highlights", "$name highlights", count = marked.sumOf { it.highlights.size }, highlights = { marked.map(app::exportSource) }))
                },
                onDone = onDismiss, onBack = back,
            )
        }
        "rename" -> TextStep("Rename", ListTree.leaf(path), "A name you will know", onBack = back) { name ->
            moveTo(ListTree.clean(ListTree.parent(path).let { if (it.isEmpty()) name.replace('/', ' ') else "$it/${name.replace('/', ' ')}" }))
        }
        "move" -> {
            val targets = ListTree.allPaths(playlists.map { it.title }).filter { it != path && !it.startsWith("$path/") && it != ListTree.parent(path) }
            QuickPickPanel(
                title = "Move into a list",
                items = (if (ListTree.parent(path).isNotEmpty()) listOf(PickItem("", "The top", "Not inside a list")) else emptyList()) +
                    targets.map { PickItem(it, ListTree.leaf(it), ListTree.parent(it)) },
                selected = ListTree.parent(path),
                onPick = { pick -> moveTo(ListTree.clean(if (pick.id.isEmpty()) ListTree.leaf(path) else "${ListTree.clean(pick.id)}/${ListTree.leaf(path)}")) },
                placeholder = "Type a list, like Work/Research",
                allowTyped = true,
                onBack = back,
            )
        }
        else -> androidx.compose.runtime.LaunchedEffect(page) { step = null }
      } }
    }
}

/** A site, tag or category row. [onLongClick], when given, opens its options. */
@Composable
private fun HoldGroupRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onLongClick: (() -> Unit)?, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(16.dp))
            .combinedClickable(onLongClick = onLongClick?.let { go -> { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); go() } }, onClick = onClick)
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

/**
 * Puts [ids] on a list, picked like Obsidian's quick switcher: a few letters find it, and typing a new name,
 * like "Work/New", makes that list. With one article a list it is already on is marked, and picking it takes it off.
 */
@Composable
fun AddToListPanel(ids: Set<String>, onDone: () -> Unit, onBack: (() -> Unit)? = null) {
    val app = LocalApp.current
    val playlists by app.playlists.all.collectAsState()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val items = remember(playlists, ids) {
        ListTree.allPaths(playlists.map { it.title }).map { p ->
            val node = playlists.firstOrNull { ListTree.clean(it.title) == p }
            val inIt = node != null && ids.all { it in node.videoIds }
            PickItem(p, ListTree.leaf(p), ListTree.parent(p), tag = if (inIt) "Added" else "")
        }
    }
    QuickPickPanel(
        title = if (ids.size == 1) "Add to a list" else "Add ${ids.size} to a list",
        items = items,
        selected = null,
        onPick = { pick ->
            val path = ListTree.clean(pick.id)
            if (path.isNotEmpty()) {
                val node = ListTree.find(playlists, path)
                if (node != null && ids.size == 1 && ids.first() in node.videoIds) {
                    app.playlists.removeVideo(node.id, ids.first())
                    android.widget.Toast.makeText(ctx, "Taken off ${ListTree.leaf(path)}", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    val p = node ?: app.playlists.create(path)
                    app.playlists.addVideos(p.id, ids.toList())
                    android.widget.Toast.makeText(ctx, "Added to ${ListTree.leaf(p.title)}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            onDone()
        },
        placeholder = "Find a list, or type a new one like Work/New",
        empty = "No lists yet. Type a name to make one.",
        allowTyped = true,
        onBack = onBack,
    )
}
