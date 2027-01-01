package app.obsiread.ui

import app.obsiread.ObsiReadApp

import app.obsi.core.ui.PrivateListRow
import app.obsi.core.lock.PrivateMarks
import app.obsi.core.folder.FolderShelf
import app.obsi.core.folder.FolderTree
import app.obsi.core.ai.HighlightContext
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.SelectAll
import app.obsi.core.data.Export
import app.obsi.core.ui.ExportChoice
import app.obsi.core.ui.FileExport
import app.obsi.core.ui.FileExportPanel
import app.obsiread.data.DocStore
import app.obsi.core.ui.ExportSheet
import app.obsi.core.ui.TagIdeasRow
import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DriveFileMove
import app.obsi.core.data.WATCH_LATER
import app.obsiread.data.ArticleMeta
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import app.obsi.core.export.ExportPanel as SaveSharePanel
import app.obsi.core.speech.ReadAloud
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import app.obsi.core.ui.DrawerMenu
import app.obsi.core.ui.MenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.obsi.core.data.AppSettings
import app.obsi.core.data.Playlist
import app.obsiread.data.Article
import app.obsi.core.obsidian.Sender
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Search
import app.obsi.core.export.AnalyzeListRow
import app.obsi.core.export.rememberAnalyzeState
import app.obsi.core.export.AnalyzePanel

val LibrarySorts = listOf(
    "recent" to "Recently opened",
    "added" to "Date added",
    "title" to "Title",
    "author" to "Author",
    "length" to "Length",
    "progress" to "Progress",
    "highlights" to "Most highlights",
)

/** How far through an article you are, 0 to 1. Done counts as the whole way. */
fun Article.progress(): Float = when {
    done -> 1f
    meta.words > 0 -> (positionSec / meta.words).toFloat().coerceIn(0f, 1f)
    meta.durationSec > 0 -> (positionSec / meta.durationSec).toFloat().coerceIn(0f, 1f)
    else -> 0f
}

fun List<Article>.sortedBy(sort: String, reversed: Boolean = false): List<Article> = when (sort) {
    "title" -> sortedBy { it.meta.title.lowercase() }
    "author" -> sortedWith(compareBy({ it.meta.author.ifBlank { it.meta.siteName }.lowercase() }, { it.meta.title.lowercase() }))
    "highlights" -> sortedByDescending { it.highlights.size }
    "added" -> sortedByDescending { it.addedAt }
    // Longest first, the way a "Date added" sort puts the newest first.
    "length" -> sortedByDescending { it.meta.words }
    "progress" -> sortedByDescending { it.progress() }
    // The one you opened last first; one never opened counts from when it was added.
    else -> sortedByDescending { maxOf(it.playedAt, it.addedAt) }
}.let { if (reversed) it.reversed() else it }

/** A filter picked in the library: a category or a tag. */
data class LibraryFilter(val category: String? = null, val tag: String? = null) {
    fun matches(v: Article) = (category == null || v.category.equals(category, true)) && (tag == null || v.tags.any { it.equals(tag, true) })
    val active get() = category != null || tag != null
}

/** Everything you can do to one video, in one sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
/**
 * [pending] is a video that is not in the library yet, for example one from the feed. The sheet can
 * show it and act on it. It joins the library only when you choose something that needs it.
 */
fun VideoActionsSheet(
    videoId: String,
    inPlaylist: Boolean = false,
    pending: ArticleMeta? = null,
    /** Opens the item to read. When set, the sheet shows a Read button under its header. */
    onOpen: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    /** Starts picking several, with this one picked. When set, "Select" is the sheet's first row. */
    onSelect: (() -> Unit)? = null,
    /** A step to open at ("move", "save", "analyze", "remove"), for a hold menu row that goes deeper. Back goes to the first page. */
    startStep: String? = null,
) {
    val app = LocalApp.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val videos by app.library.articles.collectAsState()
    val playlists by app.playlists.all.collectAsState()
    val queue by app.queue.ids.collectAsState()
    val scheme = MaterialTheme.colorScheme
    val inLib = videos.any { it.meta.id == videoId }
    val v = videos.firstOrNull { it.meta.id == videoId }
        ?: pending?.takeIf { it.id == videoId }?.let { Article(meta = it) }
    if (v == null) { onDismiss(); return }
    val scope = rememberCoroutineScope()
    // Looking costs nothing. A choice that needs the video in the library puts it there first.
    fun act(block: () -> Unit) { if (inLib) block() }
    var step by remember(videoId) { mutableStateOf(startStep) }
    // A step opened from More goes back to More; one opened from the first page goes back there.
    var parent by remember(videoId) { mutableStateOf<String?>(null) }
    fun go(to: String) { parent = step; step = to }
    fun back() { step = if (step == "export-hl") "export" else if (step == "more") null else parent.takeIf { it != step } }
    val book = v.meta.isBook

    val sheet = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = false)
    // A deeper step slides in inside this sheet, and gets the whole height.
    androidx.compose.runtime.LaunchedEffect(step) { if (step != null) runCatching { sheet.expand() } }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = sheet) {
      SheetPages(step, onBack = { back() }, depth = { when (it) { null -> 0; "more" -> 1; "export-hl" -> 3; else -> 2 } }) { page -> when (page) {
        null -> Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // header: what this is. A book shows its cover and how far you are.
            if (book) Row {
                BookCover(v, Modifier.width(92.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)))
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(v.meta.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (v.meta.author.isNotBlank()) Text(v.meta.author, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    if (v.meta.series.isNotBlank()) Text(v.meta.series + if (v.meta.seriesIndex > 0) " #" + v.meta.seriesIndex.toString().removeSuffix(".0") else "",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    val p = v.bookProgress()
                    Text(
                        listOfNotNull(
                            if (v.done) "Done" else if (p > 0.005f) "${(p * 100).toInt()}% read" else "Not started",
                            if (v.readMs > 60_000) readTimeLabel(v.readMs) + " spent" else null,
                            readTimes(v.reads).ifBlank { null },
                            if (p > 0.005f && !v.done) "${minutesLabel(((v.meta.words * (1 - p)).toInt() + 229) / 230)} left"
                            else "${minutesLabel((v.meta.words + 229) / 230)} to read",
                        ).joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    )
                }
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                ArticleThumb(
                    v.meta, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.width(104.dp).aspectRatio(16 / 9f).clip(RoundedCornerShape(16.dp)),
                )
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(v.meta.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(v.meta.author, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // What the row leaves out to stay short: how often it was read, and whether it went to the vault.
                    val also = RowLines.join(readTimes(v.reads).ifBlank { null }, "Clipped".takeIf { v.clippedAt > 0 })
                    if (also.isNotEmpty()) Text(also, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onOpen != null && inLib) {
                val p = if (book) v.bookProgress() else 0f
                PillButton(if (p > 0.005f && !v.done) "Go on reading" else "Read", { onDismiss(); onOpen(videoId) })
            }

            // quick actions. A book gets book things: done, its folder, its highlights.
            val inQueue = videoId in queue
            if (book && inLib) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile(Icons.Rounded.CheckCircle, if (v.done) "Done" else "Mark as done", v.done, Modifier.weight(1f)) { app.setDone(videoId, !v.done) }
                ActionTile(Icons.Rounded.DriveFileMove, v.meta.shelf.substringAfterLast('/').ifBlank { "Folder" }, v.meta.shelf.isNotBlank(), Modifier.weight(1f)) { go("move") }
                ActionTile(Icons.Rounded.IosShare, "Save and share", false, Modifier.weight(1f)) { go("save") }
            } else Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Up next is read aloud, one after another. Listen next and Add to Up next side by side, like a
                // music app; each says so in a small notice with Undo.
                val tile = Modifier.weight(1f).fillMaxHeight()
                ActionTile(Icons.AutoMirrored.Rounded.PlaylistPlay, QueueWords.next, false, tile) { act { app.queue.playNext(videoId); onDismiss() } }
                if (inQueue) ActionTile(Icons.Rounded.Close, QueueWords.remove, true, tile) { app.queue.remove(videoId); onDismiss() }
                else ActionTile(Icons.Rounded.QueueMusic, QueueWords.add, false, tile) { act { app.queue.add(videoId); onDismiss() } }
                val later = playlists.firstOrNull { it.id == WATCH_LATER }?.videoIds?.contains(videoId) == true
                ActionTile(if (later) Icons.Rounded.CheckCircle else Icons.Rounded.WatchLater, if (later) "On the list" else "Read later", later, tile) {
                    act {
                        if (later) app.playlists.removeVideo(WATCH_LATER, videoId)
                        else {
                            app.playlists.watchLater()
                            app.playlists.addVideo(WATCH_LATER, videoId)
                            android.widget.Toast.makeText(ctx, "Added to Read later.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            // The few things done most. Everything else is one tap away under More, so this page reads at a glance.
            GroupCard {
                if (inLib && !book) {
                    ListRow(Icons.Rounded.DriveFileMove, "Move to a folder", subtitle = FolderTree.where(v.meta.shelf).ifEmpty { "Not in a folder" }) { go("move") }
                    RowDivider()
                    ListRow(Icons.Rounded.CheckCircle, if (v.done) "Mark as not done" else "Mark as done", if (v.done) scheme.primary else scheme.onSurface) {
                        act { app.setDone(videoId, !v.done); onDismiss() }
                    }
                    RowDivider()
                }
                if (!book && v.meta.url.startsWith("http")) {
                    ListRow(Icons.Rounded.Share, "Share") {
                        runCatching {
                            ctx.startActivity(android.content.Intent.createChooser(
                                android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(android.content.Intent.EXTRA_SUBJECT, v.meta.title)
                                    .putExtra(android.content.Intent.EXTRA_TEXT, v.meta.url),
                                null,
                            ))
                        }
                        onDismiss()
                    }
                    RowDivider()
                }
                if (inLib && !book) {
                    ListRow(Icons.Rounded.IosShare, "Save and share…", subtitle = "PDF, e-book, Markdown, Obsidian and more") { go("save") }
                    RowDivider()
                }
                // With AI set up: Analyze, as in the reader's ⋮.
                val analyze = rememberAnalyzeState("read:$videoId", v.meta.title, available = inLib)
                if (analyze != null) {
                    AnalyzeListRow(analyze, "read:$videoId") { go("analyze") }
                    RowDivider()
                }
                ListRow(Icons.Rounded.MoreHoriz, "More") { go("more") }
            }
            // An article goes at once, with Undo on Home. A book still asks first.
            if (inLib) GroupCard {
                ListRow(Icons.Rounded.Delete, if (book) "Remove the book" else "Remove from ObsiRead", scheme.error) {
                    if (book) go("remove") else { onDismiss(); app.removeSoon(listOf(videoId)) }
                }
            }
        }
        // Everything else, in the same order in every Obsi app.
        "more" -> Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 8.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader("More", onBack = { step = null })
            GroupCard(Modifier.padding(start = 12.dp)) {
                var any = false
                if (onSelect != null && inLib) {
                    ListRow(Icons.Rounded.SelectAll, "Select") { onDismiss(); onSelect() }; any = true
                }
                val qAt = queue.indexOf(videoId)
                if (qAt >= 0 && qAt < queue.size - 1 && !book) {
                    if (any) RowDivider(); ListRow(Icons.Rounded.ArrowDownward, "Move to end of Up next") { app.queue.moveToEnd(videoId); onDismiss() }; any = true
                }
                // A book you finished or started can go back to the start, as if never read.
                if (book && inLib && (v.done || v.positionSec > 30)) {
                    if (any) RowDivider(); ListRow(Icons.Rounded.Replay, "Start over") { app.startOver(videoId); onDismiss() }; any = true
                }
                if (v.highlights.any { it.text.isNotBlank() } && HighlightContext.allowed(ctx)) {
                    if (any) RowDivider()
                    val cr = contextRow(v.meta.id)
                    ListRow(
                        cr.label, cr.note.takeIf { !cr.enabled || cr.label != "Make context" }, cr.icon,
                        titleColor = if (cr.enabled) androidx.compose.ui.graphics.Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        subtitleColor = if (cr.enabled) androidx.compose.ui.graphics.Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        onClick = if (cr.enabled) ({ HighlightContext.makeNow(ctx, v.meta.id); onDismiss() }) else null,
                    )
                    any = true
                }
                // A row you can only fail with is not offered. It shows up once there is a note to open.
                if (videoNote(app, v) != null) {
                    if (any) RowDivider(); ListRow(Icons.Rounded.Description, "Open note") { if (openVideoNote(ctx, app, v)) onDismiss() }; any = true
                }
                // Everything AI made or found for this one, to see or undo. Only when there is something.
                rememberAiDidFor("read:$videoId")?.let { did ->
                    if (any) RowDivider()
                    ListRow(Icons.Rounded.AutoAwesome, "What AI did for this", subtitle = did) { AnalysisUi.openAiDid(ctx, "read:$videoId"); onDismiss() }
                    any = true
                }
                // Name, picture, category and tags: all the typing lives here, never on the first page.
                if (inLib) {
                    if (any) RowDivider(); ListRow(Icons.Rounded.Edit, "Edit details") { go(if (book) "edit" else "edit-article") }; any = true
                }
                // Audio to listen with no internet. Only for a voice that needs the internet.
                val listen = remember { ReadAloud.get(ctx) }
                val keeps by listen.keeps.collectAsState()
                val k = keeps[videoId]
                val saved by androidx.compose.runtime.produceState(false, videoId, k?.done, k?.running) {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { listen.hasKept(videoId) }
                }
                // Some audio is there but how much is not known yet: count it, so the row can say saved or finish.
                androidx.compose.runtime.LaunchedEffect(saved) { if (saved && keeps[videoId] == null) app.listenDoc(videoId)?.let { listen.refreshKeep(it) } }
                if (inLib && listen.keepVoice("en-US")?.online == true) {
                    if (any) RowDivider()
                    when {
                        k?.running == true -> ListRow(Icons.Rounded.Download, "Stop saving audio (${k.done} of ${k.total})") { listen.stopKeep(videoId) }
                        saved && k?.complete == true -> ListRow(Icons.Rounded.DownloadDone, "Delete saved audio") { listen.removeKept(videoId) }
                        else -> ListRow(Icons.Rounded.Download, if (saved) "Finish saving audio" else "Save audio for offline") {
                            scope.launch { app.listenDoc(videoId)?.let { listen.keep(it) } }
                        }
                    }
                    any = true
                }
                // A book is a file on this phone: it has no web page to open.
                if (!book && v.meta.url.startsWith("http")) {
                    if (any) RowDivider()
                    ListRow(Icons.Rounded.OpenInNew, "Open the web page") {
                        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(v.meta.url))) }
                        onDismiss()
                    }
                    any = true
                }
                if (inLib) {
                    if (any) RowDivider(); ListRow(Icons.Rounded.PushPin, if (v.pinned) "Unpin" else "Pin to the top") { app.library.edit(videoId) { it.copy(pinned = !it.pinned) } }; any = true
                }
                if (inLib && inPlaylist) {
                    if (any) RowDivider(); ListRow(Icons.Rounded.Add, "Move to library") { app.library.edit(videoId) { it.copy(playlistId = "") }; onDismiss() }; any = true
                }
                // Make private; on a private one (seen while Settings › Private is open), Make not private.
                if (inLib) {
                    if (any) RowDivider(); PrivateListRow("article", videoId) { onDismiss() }; any = true
                }
            }
        }
        "remove" -> if (book) ConfirmStep(
            "Remove this book?", "The book, its highlights and its notes leave this phone. Notes already in Obsidian stay.", "Remove",
            onBack = { back() },
        ) { onDismiss(); app.removeVideo(videoId) }
        else androidx.compose.runtime.LaunchedEffect(page) { step = null }
        // Save and share: the whole text in every format, highlights only, the original file, a .obsi file, a note.
        "analyze" -> {
            val options = remember(videoId, v.highlights) { ReadShare.analyze(app, v) }
            AnalyzePanel(v.meta.title, options, onBack = { back() })
        }
        "save" -> {
            val options = remember(videoId) { ReadShare.options(app, v) }
            SaveSharePanel(v.meta.title, options, onBack = { back() })
        }
        "rename" -> TextStep("Change the name", v.meta.title, "A name you will know", onBack = { back() }) { name ->
            app.library.edit(videoId) { it.copy(meta = it.meta.copy(title = name)) }; back()
        }
        // Edit details: the fields, then category (and for an article, tags), saved as you go.
        "edit" -> BookEditStep(v, onBack = { back() }) { CategoryTagsCard(v, videos, tags = false) }
        "edit-article" -> ArticleEditStep(v, onBack = { back() }) { CategoryTagsCard(v, videos) }
        "move" -> {
            // Articles and books each have their own folders. Typing a new name makes that folder.
            val space = if (book) app.bookFolders else app.articleFolders
            val records by FolderShelf.all.collectAsState()
            // A private folder is a place to move to only while Settings › Private is open.
            val hidden by PrivateMarks.inLists.collectAsState()
            val fv = remember(videos, records, hidden) { app.folderView(book, videos, records, hidden, false) }
            FolderPickPanel(
                "Move to a folder", fv.paths, now = fv.folderOf(videoId),
                onPick = { to ->
                    val before = v.meta.shelf
                    space.moveItems(listOf(videoId), to)
                    // Done: the menu closes, and Undo puts it back where it was.
                    onDismiss()
                    val where = FolderTree.name(to).ifEmpty { "Library" }
                    app.undoable.value = ObsiReadApp.Undoable("Moved to $where") {
                        app.library.editMany(setOf(videoId)) { a -> a.copy(meta = a.meta.copy(shelf = before)) }
                    }
                },
                onBack = { back() },
                newIn = fv.folderOf(videoId),
                // The folder used last comes first, and the next hold offers it in one tap.
                usualKey = if (book) Usual.FOLDER + ":book" else Usual.FOLDER,
            )
        }
        else -> androidx.compose.runtime.LaunchedEffect(page) { step = null }
      } }
    }

}

/**
 * What a hold on a library row opens: a menu growing out of the row ([LibraryHoldMenu]), in the same order as in
 * ObsiTube and ObsiLearn. "Move to" the folder you used last is one tap, with Undo. A deeper row opens the item's
 * sheet at that step through [onSheet]; null opens its first page.
 */
@Composable
fun VideoHoldMenu(
    videoId: String,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
    onSheet: (String?) -> Unit,
    onSelect: (() -> Unit)?,
    /** Marks it done or not, with Undo on Home. */
    onToggleDone: (String) -> Unit,
) {
    val app = LocalApp.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val videos by app.library.articles.collectAsState()
    val v = videos.firstOrNull { it.meta.id == videoId } ?: return
    val book = v.meta.isBook
    val space = if (book) app.bookFolders else app.articleFolders
    val key = if (book) Usual.FOLDER + ":book" else Usual.FOLDER
    // The folder you moved to last, while it is still there, not private, and not where this one already is.
    // With one folder to move to and none picked yet, that one: there is nothing to ask.
    val last = remember(expanded, v.meta.shelf) {
        val choices = space.paths().filter { p -> !p.equals(v.meta.shelf, true) && !space.isPrivate(p) }
        val saved = Usual.get(ctx, key)?.let { s -> choices.firstOrNull { it.equals(s, true) } }
        Usual.pick(saved, emptyMap(), choices)
    }
    val analyze = rememberAnalyzeState("read:$videoId", v.meta.title)
    LibraryHoldMenu(
        expanded, onDismiss,
        open = HoldItem(if (book) "Read" else "Open", Icons.AutoMirrored.Rounded.MenuBook) { onOpen(videoId) },
        playNext = if (book) null else HoldItem(QueueWords.next, Icons.AutoMirrored.Rounded.PlaylistPlay) { app.queue.playNext(videoId) },
        addToLast = last?.let { to ->
            HoldItem("Move to ${FolderTree.name(to)}", Icons.Rounded.DriveFileMove) {
                val before = v.meta.shelf
                space.moveItems(listOf(videoId), to)
                Usual.used(ctx, key, to)
                app.undoable.value = ObsiReadApp.Undoable("Moved to ${FolderTree.name(to)}") {
                    app.library.editMany(setOf(videoId)) { a -> a.copy(meta = a.meta.copy(shelf = before)) }
                }
            }
        },
        addTo = HoldItem(if (last != null) "Move to another folder…" else "Move to a folder…", Icons.Rounded.DriveFileMove) { onSheet("move") },
        done = HoldItem(if (v.done) "Mark as not done" else "Mark as done", Icons.Rounded.CheckCircle) { onToggleDone(videoId) },
        analyze = analyze, analyzeKey = "read:$videoId", onAnalyze = { onSheet("analyze") },
        saveShare = HoldItem("Save and share…", Icons.Rounded.IosShare) { onSheet("save") },
        more = HoldItem("More…", Icons.Rounded.MoreHoriz) { onSheet(null) },
        // An article goes at once, with Undo on Home. A book still asks first.
        remove = HoldItem("Remove", Icons.Rounded.Delete, danger = true) { if (book) onSheet("remove") else app.removeSoon(listOf(videoId)) },
        onSelect = onSelect,
    )
}

/** A book's details on Edit the book, as text you can change. Nothing is saved until you tap Save. */
private class BookForm(m: ArticleMeta, tags: List<String>) {
    var title by mutableStateOf(m.title)
    var subtitle by mutableStateOf(m.subtitle)
    var author by mutableStateOf(m.author)
    var series by mutableStateOf(m.series)
    var number by mutableStateOf(if (m.seriesIndex > 0) m.seriesIndex.toString().removeSuffix(".0") else "")
    var total by mutableStateOf(if (m.seriesTotal > 0) m.seriesTotal.toString() else "")
    var isbn by mutableStateOf(m.isbn)
    var publisher by mutableStateOf(m.publisher)
    var published by mutableStateOf(m.published)
    var language by mutableStateOf(m.lang)
    var identifier by mutableStateOf(m.identifier)
    var subjects by mutableStateOf(m.subjects.joinToString(", "))
    var tags by mutableStateOf(tags.joinToString(", "))
    var description by mutableStateOf(m.description)
    var image by mutableStateOf(m.image)

    /** Fills from the book file. [all] false fills only what is still blank. */
    fun fill(d: app.obsi.core.data.Epub.Details, all: Boolean) {
        fun pick(now: String, from: String) = if (all || now.isBlank()) from else now
        title = pick(title, d.title); author = pick(author, d.author); series = pick(series, d.series)
        if (all || number.isBlank()) number = if (d.seriesIndex > 0) d.seriesIndex.toString().removeSuffix(".0") else ""
        if (all) { subtitle = ""; total = "" }
        isbn = pick(isbn, d.isbn); publisher = pick(publisher, d.publisher); published = pick(published, d.published)
        language = pick(language, d.language.take(2).lowercase()); identifier = pick(identifier, d.identifier)
        subjects = pick(subjects, d.subjects.joinToString(", ")); description = pick(description, d.description)
    }

    /** Fills from a book found online. What it does not know stays as it is. */
    fun fill(f: app.obsi.core.data.BookLookup.Match) {
        fun pick(now: String, from: String) = from.ifBlank { now }
        title = pick(title, f.title); subtitle = pick(subtitle, f.subtitle); author = pick(author, f.author)
        isbn = pick(isbn, f.isbn); publisher = pick(publisher, f.publisher); published = pick(published, f.published)
        language = pick(language, f.language); description = pick(description, f.description)
        subjects = pick(subjects, f.subjects.joinToString(", "))
    }

    fun toMeta(m: ArticleMeta): ArticleMeta = m.copy(
        title = title.trim(), subtitle = subtitle.trim(), author = author.trim(), series = series.trim(),
        seriesIndex = number.toDoubleOrNull()?.takeIf { series.isNotBlank() } ?: 0.0,
        seriesTotal = total.toIntOrNull()?.takeIf { series.isNotBlank() } ?: 0,
        isbn = isbn.trim(), publisher = publisher.trim(), published = published.trim(), lang = language.trim(),
        identifier = identifier.trim(), subjects = commaList(subjects), description = description.trim(), image = image,
    )

    fun tagList(): List<String> = commaList(tags).map { it.removePrefix("#").replace(' ', '-') }.distinctBy { it.lowercase() }

    private fun commaList(s: String) = s.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}

/** Every detail of a book, like Readest: name, author, series, ISBN, publisher and more, and its cover. Auto finds them online. */
@Composable
private fun BookEditStep(v: Article, onBack: () -> Unit, extra: @Composable () -> Unit = {}) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val m = v.meta
    val form = remember(m.id) { BookForm(m, v.tags) }
    var own by remember { mutableStateOf<String?>(null) }
    var details by remember { mutableStateOf<app.obsi.core.data.Epub.Details?>(null) }
    androidx.compose.runtime.LaunchedEffect(m.id) {
        details = app.bookDetails(m.id)
        // A book added before this page shows what its file says, where nothing was set by hand.
        if (!m.edited) details?.let { form.fill(it, all = false) }
        own = app.bookOwnCover(m.id)
    }
    var page by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf<List<app.obsi.core.data.BookLookup.Match>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var gettingCover by remember { mutableStateOf(false) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { app.takeCover(m.id, uri)?.let { form.image = it } }
    }
    fun save() { if (form.title.isNotBlank()) { app.editBook(m.id, form.toMeta(m), form.tagList()); onBack() } }
    fun auto() {
        page = "auto"; found = null; searching = true
        scope.launch {
            found = runCatching { app.lookUpBook(form.title.substringBefore('(').trim(), form.author.split(',').first().trim(), form.isbn.filter { it.isDigit() || it == 'X' }, form.language.trim()) }.getOrDefault(emptyList())
            searching = false
        }
    }

    SheetPages(page, onBack = { page = null }) { p ->
        if (p == "auto") Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 8.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SheetHeader("Pick the book", subtitle = "Tap one to fill in its details and cover.", onBack = { page = null })
            val list = found
            when {
                searching || list == null -> Row(Modifier.padding(start = 12.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Looking on Open Library and Google Books", Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                list.isEmpty() -> Text("Nothing found. Check the name and the author, or the internet, then try again.",
                    Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> list.forEach { f ->
                    MatchCard(f, Modifier.padding(start = 12.dp)) {
                        form.fill(f)
                        page = null
                        if (f.cover.isNotBlank()) {
                            gettingCover = true
                            scope.launch { app.takeCoverFrom(m.id, f.cover)?.let { form.image = it }; gettingCover = false }
                        }
                    }
                }
            }
        } else Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(start = 8.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader("Edit details", onBack = onBack, trailing = {
                TextButton(onClick = { save() }, enabled = form.title.isNotBlank()) { Text("Save") }
            })
            Row(Modifier.padding(start = 12.dp)) {
                Box(Modifier.width(104.dp)) {
                    BookCover(v.copy(meta = m.copy(title = form.title, author = form.author, image = form.image)),
                        Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)), alwaysShow = true)
                    if (gettingCover) androidx.compose.material3.CircularProgressIndicator(Modifier.align(Alignment.Center).size(24.dp), strokeWidth = 2.dp)
                }
                Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = { auto() }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Search, null, Modifier.size(18.dp)); Text("Auto", Modifier.padding(start = 6.dp))
                    }
                    androidx.compose.material3.OutlinedButton(onClick = {
                        pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, Modifier.fillMaxWidth()) { Text("Pick a picture") }
                    if (form.image.isNotBlank()) androidx.compose.material3.OutlinedButton(onClick = { form.image = "" }, Modifier.fillMaxWidth()) { Text("Remove the cover") }
                    else if (!own.isNullOrBlank()) androidx.compose.material3.OutlinedButton(onClick = { form.image = own!! }, Modifier.fillMaxWidth()) { Text("Use the book's cover") }
                }
            }
            Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditField("Name", form.title, { form.title = it }, "The book's name")
                EditField("Subtitle", form.subtitle, { form.subtitle = it }, "None")
                EditField("Author", form.author, { form.author = it }, "Who wrote it")
                SectionTitle("Series")
                PillField(form.series, { form.series = it }, "Not in a series")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { PillField(form.number, { s -> form.number = s.filter { it.isDigit() || it == '.' }.take(5) }, "Book number") }
                    Text("of", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(Modifier.weight(1f)) { PillField(form.total, { s -> form.total = s.filter { it.isDigit() }.take(4) }, "Books in it") }
                }
                EditField("ISBN", form.isbn, { form.isbn = it }, "Like 9780123456789")
                EditField("Publisher", form.publisher, { form.publisher = it }, "Who published it")
                EditField("Published", form.published, { form.published = it }, "Like 1949-06-08")
                EditField("Language", form.language, { form.language = it }, "Like en")
                EditField("Identifier", form.identifier, { form.identifier = it }, "The book's own id")
                EditField("Subjects", form.subjects, { form.subjects = it }, "Like Fiction, Classics")
                EditField("Tags", form.tags, { form.tags = it }, "Like Favourites, To read")
                SectionTitle("Description")
                LongField(form.description, { form.description = it }, "What the book is about")
            }
            extra()
            Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = {
                    details?.let { form.fill(it, all = true) }
                    form.image = own.orEmpty()
                }, enabled = details != null, modifier = Modifier.weight(1f)) { Text("Reset") }
                FilledTonalButton(enabled = form.title.isNotBlank(), onClick = { save() }, modifier = Modifier.weight(1f)) { Text("Save") }
            }
            Text("Reset puts back what the book file says.", Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Edit an article: its name and its picture. The page's own picture is kept, so it can come back. */
@Composable
private fun ArticleEditStep(v: Article, onBack: () -> Unit, extra: @Composable () -> Unit = {}) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val m = v.meta
    // The page's own picture: kept from the first edit, else the one it has now, unless that is one you picked.
    val page = m.pageImage.ifBlank { m.image }.takeUnless { "/own-cover-" in it }.orEmpty()
    var title by remember(m.id) { mutableStateOf(m.title) }
    var image by remember(m.id) { mutableStateOf(m.image) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { app.takeCover(m.id, uri)?.let { image = it } }
    }
    fun save() {
        if (title.isBlank()) return
        app.editArticle(m.id, title.trim(), image, page)
        onBack()
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(start = 8.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetHeader("Edit details", onBack = onBack, trailing = {
            TextButton(onClick = { save() }, enabled = title.isNotBlank()) { Text("Save") }
        })
        Row(Modifier.padding(start = 12.dp)) {
            ArticleThumb(m.copy(image = image), null, modifier = Modifier.width(120.dp).aspectRatio(4f / 3f).clip(RoundedCornerShape(10.dp)), alwaysShow = true)
            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = {
                    pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, Modifier.fillMaxWidth()) { Text("Pick a picture") }
                if (image.isNotBlank()) androidx.compose.material3.OutlinedButton(onClick = { image = "" }, Modifier.fillMaxWidth()) { Text("Remove the picture") }
                if (page.isNotBlank() && image != page) androidx.compose.material3.OutlinedButton(onClick = { image = page }, Modifier.fillMaxWidth()) { Text("Use the page's picture") }
            }
        }
        Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditField("Name", title, { title = it }, "A name you will know")
        }
        extra()
        FilledTonalButton(enabled = title.isNotBlank(), onClick = { save() }, modifier = Modifier.padding(start = 12.dp).fillMaxWidth()) { Text("Save") }
        Text("Save keeps the name and picture. Category and tags save as you type. Pictures inside the article stay.", Modifier.padding(start = 12.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Category and tags of one item, saved as you type. Lives in Edit details, so a hold menu never asks you to type. */
@Composable
private fun CategoryTagsCard(v: Article, videos: List<Article>, tags: Boolean = true) {
    val app = LocalApp.current
    val videoId = v.meta.id
    GroupCard(Modifier.padding(start = 12.dp)) {
        val everyCategory = remember(videos) { videos.map { it.category }.filter { it.isNotBlank() }.distinctBy { it.lowercase() } }
        var cat by remember(videoId) { mutableStateOf(v.category) }
        FieldBlock("Category") {
            PillField(cat, { cat = it; app.library.edit(videoId) { x -> x.copy(category = it.trim()) } }, "For example: Learning")
            val catSuggestions = suggestFor(everyCategory, cat)
            if (catSuggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(catSuggestions, key = { "sc$it" }) { c ->
                        FilterChip(selected = false, onClick = { cat = c; app.library.edit(videoId) { x -> x.copy(category = c) } }, label = { Text(c) })
                    }
                }
            }
        }
        RowDivider(16.dp)

        var newTag by remember(videoId) { mutableStateOf("") }
        fun addTag(raw: String) {
            val t = raw.trim().removePrefix("#").replace(' ', '-')
            if (t.isNotEmpty()) app.library.edit(videoId) { x -> x.copy(tags = (x.tags + t).distinctBy { it.lowercase() }) }
            newTag = ""
        }
        FieldBlock("Tags") {
            if (v.tags.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                v.tags.forEach { t ->
                    InputChip(
                        selected = true, onClick = { app.library.edit(videoId) { x -> x.copy(tags = x.tags - t) } },
                        label = { Text("#$t") }, trailingIcon = { Icon(Icons.Rounded.Close, "Remove $t", Modifier.size(16.dp)) },
                    )
                }
            }
            PillField(
                newTag, { newTag = it }, "Add a tag", onDone = { addTag(newTag) },
                trailing = { if (newTag.isNotBlank()) IconButton(onClick = { addTag(newTag) }) { Icon(Icons.Rounded.Add, "Add tag") } },
            )
            val everyTag = remember(videos) { videos.flatMap { it.tags }.distinctBy { it.lowercase() } }
            val tagSuggestions = suggestFor(everyTag.filter { t -> v.tags.none { it.equals(t, true) } }, newTag.removePrefix("#"))
            if (tagSuggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tagSuggestions, key = { "st$it" }) { t ->
                        FilterChip(selected = false, onClick = { addTag(t) }, label = { Text("#$t") })
                    }
                }
            }
            // Auto (Settings › AI service): the ideas are added by themselves, with Undo.
            TagIdeasRow(
                v.meta.title, everyTag, v.tags, { addTag(it) },
                onAutoAdd = { more -> app.library.edit(videoId) { x -> x.copy(tags = (x.tags + more).distinctBy { it.lowercase() }) } },
                onUndo = { back -> app.library.edit(videoId) { x -> x.copy(tags = x.tags.filterNot { t -> back.any { it.equals(t, true) } }) } },
                // Tags added in the background (Settings › AI service) show here once, with Undo.
                itemId = videoId,
            )
        }
    }
}

@Composable
private fun EditField(label: String, value: String, onChange: (String) -> Unit, placeholder: String) {
    SectionTitle(label)
    PillField(value, onChange, placeholder)
}

/** A text box for a few lines, like a description. It grows up to about eight lines. */
@Composable
private fun LongField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onChange,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
        modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp, max = 200.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().background(scheme.surfaceContainerHighest, RoundedCornerShape(14.dp)).padding(14.dp)) {
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = scheme.outline)
                inner()
            }
        },
    )
}

/** One book found online: its cover, where it came from, and what it says. */
@Composable
private fun MatchCard(f: app.obsi.core.data.BookLookup.Match, modifier: Modifier, onPick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerHigh).clickable(onClick = onPick).padding(12.dp),
    ) {
        Box(Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(scheme.surfaceContainerHighest)) {
            if (f.cover.isNotBlank()) coil3.compose.AsyncImage(model = f.cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(f.source, style = MaterialTheme.typography.labelSmall, color = scheme.primary)
            Text(f.title + if (f.subtitle.isNotBlank()) ": " + f.subtitle else "", style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (f.author.isNotBlank()) Text(f.author, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val line = listOf(f.language, f.publisher, f.published).filter { it.isNotBlank() }.joinToString(" · ")
            if (line.isNotBlank()) Text(line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (f.isbn.isNotBlank()) Text("ISBN " + f.isbn, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            if (f.description.isNotBlank()) Text(f.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RowDivider(start: androidx.compose.ui.unit.Dp = 50.dp) {
    androidx.compose.material3.HorizontalDivider(Modifier.padding(start = start), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

/** A titled block inside a [GroupCard]. */
@Composable
private fun FieldBlock(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

/** A slim one-line text field. The outlined field is 56dp tall, which is too big inside a panel. */
@Composable
internal fun PillField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    onDone: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().height(44.dp).background(scheme.surfaceContainerHighest, RoundedCornerShape(14.dp)).padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = scheme.outline)
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
}

/** One big, rounded button with an icon over a short label (up to two lines). Filled when it is switched on. */
@Composable
private fun ActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    busy: Float? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    androidx.compose.material3.Surface(
        onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick)
            onClick()
        },
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = if (active) selectedFill() else scheme.surfaceContainerHigh,
    ) {
        // A two-line label makes its row taller; every tile in the row fills that height and keeps its icon centred.
        Column(
            Modifier.fillMaxSize().padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            val tint = if (active) scheme.primary else scheme.onSurface
            if (busy != null) {
                if (busy >= 0f) androidx.compose.material3.CircularProgressIndicator(progress = { busy }, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                else androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
            } else Icon(icon, null, Modifier.size(24.dp), tint = tint)
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** The three-dot button that opens the sheet. */
@Composable
fun MoreButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(Icons.Rounded.MoreVert, "More", tint = MaterialTheme.colorScheme.outline) }
}

// ---------- playlists tab ----------

/** The first article's own picture, or its site's letter. A list with none of its articles here gets a plain tile. */
@Composable
fun PlaylistThumb(p: Playlist, videos: Map<String, Article>, modifier: Modifier = Modifier) {
    val first = p.videoIds.firstNotNullOfOrNull { videos[it] }
    val shape = RoundedCornerShape(16.dp)
    if (first != null) ArticleThumb(
        first.meta, contentDescription = null, contentScale = ContentScale.Crop,
        modifier = modifier.androidxAspect().clip(shape),
    ) else androidx.compose.foundation.layout.Box(
        modifier.androidxAspect().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.QueueMusic, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun Modifier.androidxAspect(): Modifier = this.aspectRatio(16 / 9f)

// ---------- queue tab ----------

/**
 * Up next: articles read aloud one after another. When one ends it leaves the list and the next starts.
 * [nowId] is the article being read aloud now. [onMove] puts one just before another, or at the end for null.
 * Swipe a row right to hear it next ([onPlayNext]), left to take it out ([onRemove]); both are in its actions too.
 */
fun LazyListScope.queueTab(
    queue: List<String>, videos: Map<String, Article>, nowId: String?, playing: Boolean, onOpenVideo: (String) -> Unit,
    onPlay: (String) -> Unit, onToggle: () -> Unit, onClear: () -> Unit, onRemove: (String) -> Unit, onMore: (String) -> Unit,
    onMove: (id: String, before: String?) -> Unit = { _, _ -> },
    onPlayNext: ((String) -> Unit)? = null,
) {
    val now = nowId?.let { videos[it] }
    if (now != null) {
        item("q-now") { Text("Listening now", Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.titleSmall) }
        item("q-now-row") {
            QueueRow(now, onClick = { onOpenVideo(now.meta.id) }, onLongClick = { onMore(now.meta.id) }, trailing = {
                androidx.compose.material3.FilledIconButton(onClick = onToggle) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Pause" else "Play")
                }
            })
        }
    }
    val rows = queue.filter { it != nowId }.distinct().mapNotNull { videos[it] }
    // What is left to hear, at reading pace: the part you read already is not counted.
    val left = rows.sumOf { v -> if (v.meta.words > 0) ((1f - v.progress()) * v.meta.words).toInt() else 0 }
    if (rows.isNotEmpty() || now != null) item("q-label") {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                GroupLabel("Up next")
                if (rows.isNotEmpty()) Text(
                    listOfNotNull("${rows.size} article${if (rows.size == 1) "" else "s"}", if (left > 0) minutesLabel((left + 229) / 230) else null).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (rows.isNotEmpty() && now == null) TextButton(onClick = { onPlay(rows.first().meta.id) }) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Play all")
            }
            if (rows.isNotEmpty()) TextButton(onClick = onClear) { Text("Clear", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
    if (rows.isEmpty()) {
        item("q-empty") {
            // The tab's own icon, and the words the hold menu uses, so the hint can be followed as written.
            EmptyState(Icons.AutoMirrored.Rounded.PlaylistPlay, "Nothing is waiting", "Hold an article and tap ${QueueWords.next}. Up next reads them aloud, one after another.")
        }
    }
    items(rows, key = { "q" + it.meta.id }) { v ->
        val first = rows.firstOrNull()?.meta?.id == v.meta.id
        androidx.compose.foundation.layout.Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
            SwipeRow(
                // The first one is next already.
                start = onPlayNext?.takeIf { !first }?.let { go -> SwipeAction("Play next", Icons.AutoMirrored.Rounded.PlaylistPlay) { go(v.meta.id) } },
                end = SwipeAction("Remove", Icons.Rounded.Close) { onRemove(v.meta.id) },
            ) {
                QueueRow(v, onClick = { onOpenVideo(v.meta.id) }, onLongClick = { onMore(v.meta.id) }, trailing = {
                    IconButton(onClick = { onPlay(v.meta.id) }) { Icon(Icons.Rounded.PlayArrow, "Listen now") }
                    QueueRowMenu(
                        first = first, last = rows.lastOrNull()?.meta?.id == v.meta.id,
                        onTop = { rows.firstOrNull()?.let { onMove(v.meta.id, it.meta.id) } },
                        onUp = { rows.getOrNull(rows.indexOfFirst { it.meta.id == v.meta.id } - 1)?.let { onMove(v.meta.id, it.meta.id) } },
                        onBottom = { onMove(v.meta.id, null) },
                        onRemove = { onRemove(v.meta.id) },
                    )
                })
            }
        }
    }
}

/** A queued article's ⋮: move it, or take it out. The menu unrolls from the button. */
@Composable
private fun QueueRowMenu(first: Boolean, last: Boolean, onTop: () -> Unit, onUp: () -> Unit, onBottom: () -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = MaterialTheme.colorScheme.outline) }
        DrawerMenu(open, { open = false }) {
            if (!first) MenuItem(text = { Text("Move to top") }, onClick = { open = false; onTop() }, leadingIcon = { Icon(Icons.Rounded.VerticalAlignTop, null) })
            if (!first) MenuItem(text = { Text("Move up") }, onClick = { open = false; onUp() }, leadingIcon = { Icon(Icons.Rounded.ArrowUpward, null) })
            if (!last) MenuItem(text = { Text("Move to bottom") }, onClick = { open = false; onBottom() }, leadingIcon = { Icon(Icons.Rounded.VerticalAlignBottom, null) })
            MenuItem(text = { Text("Remove from Up next") }, onClick = { open = false; onRemove() }, leadingIcon = { Icon(Icons.Rounded.Close, null) })
        }
    }
}

@Composable
fun QueueRow(v: Article, onClick: () -> Unit, onLongClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().combinedClickable(onLongClick = onLongClick, onClick = onClick).padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArticleThumb(
            model = v.meta, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.width(104.dp).androidxAspect().clip(RoundedCornerShape(Radius.thumb)),
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(v.meta.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
            Text(byLine(v), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OfflineBadge(v.meta.id)
        }
        trailing()
    }
}

/** Used by the settings search and the home screen to describe the sort in words. */
fun AppSettings.sortLabel() = LibrarySorts.firstOrNull { it.first == librarySort }?.second ?: "Recently opened"

/** A small, plain mark on a video you finished. */
@Composable
fun DoneBadge() {
    val tone = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Rounded.CheckCircle, null, Modifier.size(14.dp), tint = tone)
        Text("Done", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium, color = tone)
    }
}

/** A small mark on an article whose read-aloud audio is on the phone, or is being saved now. */
@Composable
fun OfflineBadge(id: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val listen = remember { ReadAloud.get(ctx) }
    val keeps by listen.keeps.collectAsState()
    val k = keeps[id]
    val saved by androidx.compose.runtime.produceState(false, id, k?.done, k?.running) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { listen.hasKept(id) }
    }
    val tone = MaterialTheme.colorScheme.onSurfaceVariant
    val label = when {
        k?.running == true && k.total > 0 -> "Saving audio ${k.done * 100 / k.total}%"
        saved -> "Audio saved"
        else -> return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(if (k?.running == true) Icons.Rounded.Download else Icons.Rounded.DownloadDone, null, Modifier.size(14.dp), tint = tone)
        Text(label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium, color = tone)
    }
}

/**
 * Opens the note for this video in Obsidian. Uses where the last clip went,
 * and falls back to finding the note by its source link in the vault index.
 * Returns false, after telling the user why, when there is nothing to open.
 */
private fun videoNote(application: app.obsiread.ObsiReadApp, v: Article): Pair<String, String>? {
    val s = application.settings.value
    val vault = v.noteVault.ifBlank { s.vault }
    if (v.notePath.isNotBlank() && vault.isNotBlank()) return vault to v.notePath
    val key = s.linkedVault(s.vault) ?: return null
    val ref = application.vaults.indexes.value[key]?.noteForSource(v.meta.url) ?: return null
    return key to ref.path
}

fun openVideoNote(ctx: android.content.Context, application: app.obsiread.ObsiReadApp, v: Article): Boolean {
    val found = videoNote(application, v)
    if (found == null) {
        android.widget.Toast.makeText(ctx, "No note yet. Clip this article first.", android.widget.Toast.LENGTH_SHORT).show()
        return false
    }
    val (vault, path) = found
    val ok = Sender.openNote(ctx, vault, path)
    if (!ok) android.widget.Toast.makeText(ctx, "Obsidian is not installed.", android.widget.Toast.LENGTH_SHORT).show()
    return ok
}


/** Asks for a name, then makes the playlist. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    // A sheet that asks for the name, like every other name in the app.
    val sheet = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SmoothSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        TextStep("New list", placeholder = "For example: Read this week", saveLabel = "Create", onBack = onDismiss, onSave = onCreate)
    }
}
