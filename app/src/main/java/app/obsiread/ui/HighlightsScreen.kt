package app.obsiread.ui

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
    val items by app.library.articles.collectAsState()
    val sources = remember(items) { items.map { HighlightSource(it.meta.id, it.meta.title, it.meta.author, it.addedAt, it.highlights, url = it.meta.url) } }
    HighlightsLibrary(
        onBack = onBack,
        videos = sources,
        place = { src, h -> Place.label(h.startSec, items.firstOrNull { it.meta.id == src.id }?.meta?.words ?: 0) },
        page = { src, h -> items.firstOrNull { it.meta.id == src.id }?.let { app.pageOf(it, h) } },
        onOpen = { id, h ->
            app.pendingSeek.value = id to h.startSec
            nav.openVideo(id)
        },
        onRemove = { id, h -> app.library.edit(id) { v -> v.copy(highlights = v.highlights.filterNot { it.id == h.id }) } },
        onRestore = { id, h -> app.library.edit(id) { v -> v.copy(highlights = v.highlights + h) } },
        emptyHint = "Hold a word in an article to highlight it. Everything you highlight or note shows up here.",
        canExport = true,
        reviews = app.reviews,
        onEdit = { id, hid, change ->
            app.library.edit(id) { v -> v.copy(highlights = v.highlights.map { if (it.id == hid) change(it) else it }) }
        },
        // The page laid out as the reader lays it out, so the highlight's words are found in it.
        context = { src, h ->
            // Reading the page is disk work, so it runs on IO.
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val a = items.firstOrNull { it.meta.id == src.id } ?: return@withContext null
                val body = app.library.loadBody(src.id) ?: return@withContext null
                val doc = ArticleDoc.cached(src.id, app.library.bodyVersion(src.id), a.meta.title, bylineOf(a.meta), a.meta.image) { body }?.doc ?: return@withContext null
                Highlights.around(doc, h)
            }
        },
    )
}
