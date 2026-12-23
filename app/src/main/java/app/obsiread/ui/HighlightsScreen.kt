package app.obsiread.ui

import app.obsi.core.ui.notPrivate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.obsiread.data.Place
import app.obsi.core.data.ArticleDoc
import app.obsi.core.data.Highlights
import app.obsi.core.data.TranscriptDoc
import app.obsi.core.ui.HighlightSource
import app.obsi.core.ui.HighlightsLibrary

/** Every highlight in one place. The page itself is shared by every Obsi app, in obsi-core. */
@Composable
fun HighlightsScreen(onBack: () -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    // Highlights from private articles and books stay in Settings › Private.
    val items = app.library.articles.collectAsState().value.notPrivate("article") { it.meta.id }
    val sources = remember(items) { items.map { HighlightSource(it.meta.id, it.meta.title, it.meta.author, it.addedAt, it.highlights, url = it.meta.url) } }
    // Each row finds its article by id, not by a walk through the whole library.
    val byId = remember(items) { items.associateBy { it.meta.id } }
    HighlightsLibrary(
        onBack = onBack,
        videos = sources,
        place = { src, h -> Place.label(h.startSec, byId[src.id]?.meta?.words ?: 0) },
        page = { src, h -> byId[src.id]?.let { app.pageOf(it, h) } },
        onOpen = { id, h ->
            app.pendingSeek.value = id to h.startSec
            nav.openVideo(id)
        },
        onRemove = { id, h -> app.library.edit(id) { v -> v.copy(highlights = v.highlights.filterNot { it.id == h.id }) } },
        onRestore = { id, h -> app.library.edit(id) { v -> v.copy(highlights = v.highlights + h) } },
        emptyHint = "Hold a word in an article to highlight it. Everything you highlight or note shows up here.",
        canExport = true,
        // Each card's Save and share: a .obsi file that opens the book or article at this highlight.
        saveShare = { src, h -> byId[src.id]?.let { ReadShare.highlightOptions(app, it, h) }.orEmpty() },
        reviews = app.reviews,
        onEdit = { id, hid, change ->
            app.library.edit(id) { v -> v.copy(highlights = v.highlights.map { if (it.id == hid) change(it) else it }) }
        },
        // The page laid out as the reader lays it out, so the highlight's words are found in it.
        context = { src, h ->
            // Reading the page is disk work, so it runs on IO.
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val a = byId[src.id] ?: return@withContext null
                // The text is read from disk only when the laid-out page is not kept already: a whole book's
                // text read for one highlight took seconds.
                val doc = ArticleDoc.cached(src.id, app.library.bodyVersion(src.id), a.meta.title, bylineOf(a.meta), a.meta.image) { app.library.loadBody(src.id) }?.doc
                    ?: return@withContext null
                Highlights.around(doc, h)
            }
        },
    )
}
