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
import app.obsiread.data.Feed
import app.obsiread.data.FreshItem
import app.obsi.core.ui.ListRow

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

/** Saves a feed post to the library without opening it, and hides it from the new posts. Says how it went. */
internal fun saveFeedPost(readApp: app.obsiread.ObsiReadApp, link: String) {
    readApp.appScope.launch {
        runCatching { readApp.addLink(link) }
            .onSuccess { (_, isNew) -> readApp.feeds.hide(link); readApp.say(if (isNew) "Saved to your library." else "Already in your library.") }
            .onFailure { readApp.say(app.obsi.core.data.HttpWords.error(it, "Could not read that page.")) }
    }
}

/**
 * One post from a feed. A tap reads it into the library and opens it; [loading] shows while it is read.
 * A hold opens its actions ([FeedPostSheet]). The cross, when there is one, hides a new post.
 * Swipe it right to save it without opening, left to hide it, like the library's rows.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FeedRow(f: FreshItem, onOpen: () -> Unit, onHide: (() -> Unit)?, loading: Boolean = false, onHold: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val readApp = LocalApp.current
    app.obsi.core.ui.SwipeRow(
        start = app.obsi.core.ui.SwipeAction("Save", Icons.Rounded.BookmarkAdd) { saveFeedPost(readApp, f.item.link) },
        end = onHide?.let { h -> app.obsi.core.ui.SwipeAction("Hide", Icons.Rounded.VisibilityOff, h) },
        enabled = !loading,
    ) {
    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(enabled = !loading, onClick = onOpen, onLongClickLabel = "Actions", onLongClick = onHold?.let { h ->
                { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); h() }
            })
            .heightIn(min = 56.dp).padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = if (onHide == null) 16.dp else 0.dp)) {
            Text(f.item.title.ifBlank { f.item.link }, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(f.feed.title, ago(f.item.published)).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (loading) androidx.compose.material3.LoadingIndicator(Modifier.padding(horizontal = 6.dp).size(36.dp))
        else if (onHide != null) IconButton(onClick = onHide) { Icon(Icons.Rounded.Close, "Hide", Modifier.size(18.dp), tint = scheme.onSurfaceVariant) }
    }
    }
}

/** "12 posts · checked 5m ago": what the feed has and when it was last looked at. No "0 posts". */
internal fun followedLine(feed: Feed, now: Long = System.currentTimeMillis()): String {
    val posts = feed.items.size.takeIf { it > 0 }?.let { if (it == 1) "1 post" else "$it posts" }
    val checked = ago(feed.checkedAt, now).takeIf { it.isNotBlank() }?.let { if (it == "now") "checked just now" else "checked $it ago" }
    return listOfNotNull(posts, checked, if (feed.autoSave) "saves new posts" else null).joinToString(" · ")
}

/** A feed you follow. A tap shows its posts; a hold opens its actions; Stop unfollows it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FollowedRow(feed: Feed, onOpen: () -> Unit, onHold: () -> Unit, onUnfollow: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClickLabel = "Actions", onLongClick = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onHold()
            })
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
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FeedPostSheet(f: FreshItem, onDismiss: () -> Unit, onOpen: () -> Unit, onHide: (() -> Unit)?) {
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
fun FeedsMenu(canHide: Boolean, onHideAll: () -> Unit, onImport: () -> Unit) {
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, "More") }
        app.obsi.core.ui.DrawerMenu(open, { open = false }) {
            if (canHide) app.obsi.core.ui.MenuItem(text = { Text("Hide all") }, onClick = { open = false; onHideAll() }, leadingIcon = { Icon(Icons.Rounded.DoneAll, null) })
            app.obsi.core.ui.MenuItem(text = { Text("Import feeds (OPML)") }, onClick = { open = false; onImport() }, leadingIcon = { Icon(Icons.Rounded.FileOpen, null) })
        }
    }
}
