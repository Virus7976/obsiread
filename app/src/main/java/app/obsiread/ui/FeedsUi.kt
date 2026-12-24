package app.obsiread.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import app.obsiread.data.Feed
import app.obsiread.data.FeedSmarts
import app.obsiread.data.FreshItem
import app.obsi.core.ui.ListRow
import app.obsi.core.ui.HoldItem
import app.obsi.core.ui.LibraryHoldMenu
import androidx.compose.material.icons.rounded.MoreHoriz
import app.obsi.core.ui.GroupCard
import app.obsi.core.ui.RowAction
import app.obsi.core.ui.SheetHeader
import app.obsi.core.ui.SmoothSheet
import app.obsi.core.ui.reduceMotion

/** How long ago, in short words: "now", "5m", "3h", "2d". */
fun ago(ms: Long, now: Long = System.currentTimeMillis()): String {
    if (ms <= 0) return ""
    val m = (now - ms).coerceAtLeast(0) / 60_000
    return when {
        m < 1 -> "now"
        m < 60 -> "${m}m"
        m < 60 * 24 -> "${m / 60}h"
        m < 60 * 24 * 60 -> "${m / (60 * 24)}d"
        else -> "${m / (60 * 24 * 30)}mo"
    }
}

/**
 * Saves a feed post to the library without opening it, and hides it from the new posts. Says how it went; a
 * new save comes with Undo, which takes it out of the library and shows the post again.
 */
internal fun saveFeedPost(readApp: app.obsiread.ObsiReadApp, link: String) {
    readApp.appScope.launch {
        runCatching { readApp.addLink(link) }
            .onSuccess { (id, isNew) ->
                readApp.feeds.hide(link)
                if (isNew) readApp.undoable.value = app.obsiread.ObsiReadApp.Undoable("Saved to your library") {
                    readApp.removeVideo(id)
                    readApp.feeds.unhide(link)
                } else readApp.say("Already in your library.")
            }
            .onFailure { readApp.say(app.obsi.core.data.HttpWords.error(it, "Could not read that page.")) }
    }
}

/**
 * One post from a feed. A tap reads it into the library and opens it; [loading] shows while it is read.
 * A hold opens its actions ([FeedPostSheet]). The cross, when there is one, hides a new post ([onHide], which
 * offers Undo). Swipe it right to save it without opening, left to hide it.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FeedRow(f: FreshItem, onOpen: () -> Unit, onHide: (() -> Unit)?, loading: Boolean = false, onHold: (() -> Unit)? = null, selected: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val readApp = LocalApp.current
    app.obsi.core.ui.SwipeRow(
        start = app.obsi.core.ui.SwipeAction("Save", Icons.Rounded.BookmarkAdd) { saveFeedPost(readApp, f.item.link) },
        end = onHide?.let { h -> app.obsi.core.ui.SwipeAction("Hide", Icons.Rounded.VisibilityOff, h) },
        enabled = !loading,
    ) {
    Row(
        Modifier.fillMaxWidth()
            // The row a keyboard is on (J and K move it): a soft fill, nothing else changes.
            .then(if (selected) Modifier.background(scheme.secondaryContainer.copy(alpha = 0.6f)) else Modifier)
            .combinedClickable(enabled = !loading, onClick = onOpen, onLongClickLabel = "Actions", onLongClick = onHold)
            .heightIn(min = 56.dp).padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = if (onHide == null) 16.dp else 0.dp)) {
            Text(f.item.title.ifBlank { f.item.link }, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                feedPostLine(f),
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (loading) androidx.compose.material3.LoadingIndicator(Modifier.padding(horizontal = 6.dp).size(36.dp))
        else if (onHide != null) IconButton(onClick = onHide) { Icon(Icons.Rounded.Close, "Hide", Modifier.size(18.dp), tint = scheme.onSurfaceVariant) }
    }
    }
}

/**
 * "The Verge +1 · 6 min · 3h": the feed (and how many others carry the same post), how long it takes when the
 * feed gives the whole post, and how old it is.
 */
internal fun feedPostLine(f: FreshItem, now: Long = System.currentTimeMillis()): String {
    val from = f.feed.title.ifBlank { null }?.let { t -> if (f.alsoIn.isEmpty()) t else "$t +${f.alsoIn.size}" }
    val time = FeedSmarts.minutes(f.item.words)?.let { "$it min" }
    return listOfNotNull(from, time, ago(f.item.published, now).ifBlank { null }).joinToString(" · ")
}

/** "12 posts · checked 5m ago": what the feed has and when it was last looked at. No "0 posts". */
internal fun followedLine(feed: Feed, now: Long = System.currentTimeMillis()): String {
    val posts = feed.items.size.takeIf { it > 0 }?.let { if (it == 1) "1 post" else "$it posts" }
    // How many you have not seen yet, so the feed worth opening stands out.
    val fresh = if (feed.items.isEmpty()) 0 else { val seen = feed.seen.toHashSet(); feed.items.count { it.link !in seen } }
    val checked = ago(feed.checkedAt, now).takeIf { it.isNotBlank() }?.let { if (it == "now") "checked just now" else "checked $it ago" }
    return listOfNotNull(posts, if (fresh > 0) "$fresh new" else null, checked, if (feed.autoSave) "saves new posts" else null).joinToString(" · ")
}

/** A feed you follow. A tap shows its posts; a hold opens its actions; Stop unfollows it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FollowedRow(feed: Feed, onOpen: () -> Unit, onHold: () -> Unit, onUnfollow: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClickLabel = "Actions", onLongClick = onHold)
            .heightIn(min = 56.dp).padding(start = 20.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.RssFeed, null, Modifier.size(24.dp), tint = scheme.onSurface)
        Column(Modifier.weight(1f).padding(start = 16.dp, top = 8.dp, bottom = 8.dp)) {
            Text(feed.title.ifBlank { feed.url }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val line = followedLine(feed)
            if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1)
        }
        app.obsi.core.ui.RowAction("Stop", onUnfollow)
    }
}

/** What can be done with one feed post without opening it: save it, share it, open it in the browser, hide it. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedPostSheet(
    f: FreshItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onHide: (() -> Unit)?,
    onMute: ((String) -> Unit)? = null,
    muteCount: (String) -> Int = { 0 },
) {
    var muting by remember { mutableStateOf(false) }
    val readApp = LocalApp.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val link = f.item.link
    app.obsi.core.ui.SmoothSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            app.obsi.core.ui.SheetHeader(f.item.title.ifBlank { link }, f.feed.title.ifBlank { null })
            app.obsi.core.ui.GroupCard {
                app.obsi.core.ui.ListRow(Icons.AutoMirrored.Rounded.MenuBook, "Read") { onDismiss(); onOpen() }
                app.obsi.core.ui.ListRow(Icons.Rounded.BookmarkAdd, "Save without opening") {
                    onDismiss()
                    saveFeedPost(readApp, link)
                }
                app.obsi.core.ui.ListRow(Icons.Rounded.Share, "Share") {
                    onDismiss()
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(android.content.Intent.EXTRA_TEXT, link).putExtra(android.content.Intent.EXTRA_SUBJECT, f.item.title)
                    runCatching { ctx.startActivity(android.content.Intent.createChooser(send, null)) }
                }
                app.obsi.core.ui.ListRow(Icons.AutoMirrored.Rounded.OpenInNew, "Open in the browser") {
                    onDismiss()
                    runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))) }
                }
                if (onHide != null) app.obsi.core.ui.ListRow(Icons.Rounded.VisibilityOff, "Hide") { onDismiss(); onHide() }
                if (onMute != null) ListRow(Icons.Rounded.Block, "Mute posts like this", subtitle = if (muting) null else "A word, the writer or the site") { muting = !muting }
            }
            // The choices open under the row that asked for them, and each says how many new posts it hides.
            val still = reduceMotion()
            AnimatedVisibility(
                muting && onMute != null,
                enter = if (still) EnterTransition.None else expandVertically() + fadeIn(),
                exit = if (still) ExitTransition.None else shrinkVertically() + fadeOut(),
            ) {
                val choices = remember(f) { FeedSmarts.muteChoices(f) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (choices.isEmpty()) Text("Nothing to mute in this one.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEach { m ->
                            val n = muteCount(m)
                            MuteChip(FeedSmarts.muteLabel(m) + if (n > 1) " · $n" else "") { onDismiss(); onMute?.invoke(m) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * What a hold on a feed post opens: the same menu as a library row, in the same order, growing out of the row.
 * More… opens the post's sheet, with Open in the browser and Mute posts like this.
 */
@Composable
fun FeedPostHoldMenu(f: FreshItem, expanded: Boolean, onDismiss: () -> Unit, onOpen: () -> Unit, onHide: (() -> Unit)?, onMore: () -> Unit) {
    val readApp = LocalApp.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val link = f.item.link
    LibraryHoldMenu(
        expanded, onDismiss,
        open = HoldItem("Read", Icons.AutoMirrored.Rounded.MenuBook, onClick = onOpen),
        addTo = HoldItem("Save without opening", Icons.Rounded.BookmarkAdd) { saveFeedPost(readApp, link) },
        saveShare = HoldItem("Share…", Icons.Rounded.Share) {
            val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                .putExtra(android.content.Intent.EXTRA_TEXT, link).putExtra(android.content.Intent.EXTRA_SUBJECT, f.item.title)
            runCatching { ctx.startActivity(android.content.Intent.createChooser(send, null)) }
        },
        more = HoldItem("More…", Icons.Rounded.MoreHoriz, onClick = onMore),
        remove = onHide?.let { HoldItem("Hide", Icons.Rounded.VisibilityOff, onClick = it) },
    )
}

/** One thing to mute, as a round tap target. */
@Composable
private fun MuteChip(label: String, onClick: () -> Unit) {
    Text(
        label,
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The words, writers and sites you muted: each with Unmute (and Undo), and a box to mute a word by hand.
 * Opened from the Feeds page's ⋮, which shows it only once something is muted.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MutesSheet(mutes: List<String>, onDismiss: () -> Unit, onUnmute: (String) -> Unit, onMute: (String) -> Unit, muteCount: (String) -> Int) {
    var typed by remember { mutableStateOf("") }
    fun add() {
        val m = FeedSmarts.cleanMute(typed) ?: return
        onMute(m)
        typed = ""
    }
    SmoothSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader("Muted", "Posts with these never show as new")
            OutlinedTextField(
                typed, { typed = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Mute a word or phrase") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                trailingIcon = { if (FeedSmarts.cleanMute(typed) != null) TextButton(onClick = { add() }) { Text("Mute") } },
            )
            if (mutes.isNotEmpty()) GroupCard {
                mutes.forEach { m ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(FeedSmarts.muteLabel(m), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // How many it keeps away from the new posts now: a mute that hides nothing can go.
                            val n = muteCount(m)
                            Text(if (n == 0) "Hiding nothing now" else if (n == 1) "Hiding 1 post" else "Hiding $n posts",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RowAction("Unmute", { onUnmute(m) })
                    }
                }
            }
        }
    }
}

/** What can be done with a feed you follow: see its posts, open its site, or stop following it. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FollowedSheet(feed: Feed, onDismiss: () -> Unit, onOpen: () -> Unit, onUnfollow: () -> Unit, onAutoSave: (Boolean) -> Unit = {}) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    app.obsi.core.ui.SmoothSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            app.obsi.core.ui.SheetHeader(feed.title.ifBlank { feed.url }, followedLine(feed).ifBlank { null })
            app.obsi.core.ui.GroupCard {
                app.obsi.core.ui.ListRow(Icons.Rounded.RssFeed, "Show posts") { onDismiss(); onOpen() }
                // Like a newsletter: new posts land in the library and are there offline.
                if (feed.autoSave) ListRow(Icons.Rounded.BookmarkAdd, "Stop saving new posts", subtitle = "New posts show on Home only") { onDismiss(); onAutoSave(false) }
                else ListRow(Icons.Rounded.BookmarkAdd, "Save new posts", subtitle = "They go in your library to read offline") { onDismiss(); onAutoSave(true) }
                val site = feed.site.ifBlank { feed.url }
                if (site.startsWith("http")) app.obsi.core.ui.ListRow(Icons.AutoMirrored.Rounded.OpenInNew, "Open the site") {
                    onDismiss()
                    runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(site))) }
                }
                app.obsi.core.ui.ListRow(Icons.Rounded.Close, "Stop following", MaterialTheme.colorScheme.error) { onDismiss(); onUnfollow() }
            }
        }
    }
}

/** The Feeds page's ⋮: hide every post that is new now, or follow the feeds in an OPML file. */
@Composable
fun FeedsMenu(canHide: Boolean, onHideAll: () -> Unit, onImport: () -> Unit, muted: Int = 0, onMutes: () -> Unit = {}) {
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, "More") }
        app.obsi.core.ui.DrawerMenu(open, { open = false }) {
            if (canHide) app.obsi.core.ui.MenuItem(text = { Text("Hide all") }, onClick = { open = false; onHideAll() }, leadingIcon = { Icon(Icons.Rounded.DoneAll, null) })
            // Only once something is muted: the way in is a hold on a post.
            if (muted > 0) app.obsi.core.ui.MenuItem(text = { Text("Muted ($muted)") }, onClick = { open = false; onMutes() }, leadingIcon = { Icon(Icons.Rounded.Block, null) })
            app.obsi.core.ui.MenuItem(text = { Text("Import feeds (OPML)") }, onClick = { open = false; onImport() }, leadingIcon = { Icon(Icons.Rounded.FileOpen, null) })
        }
    }
}
