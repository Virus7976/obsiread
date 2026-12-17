package app.obsiread.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.obsi.core.data.ArticleDoc
import app.obsi.core.data.Highlight
import app.obsi.core.data.Highlights
import app.obsi.core.ui.PdfPageHighlights
import app.obsi.core.ui.PdfPagesScreen
import java.io.File

/**
 * A PDF as it really looks, full screen, light or dark. The page view itself is the shared one in the
 * core, so it works the same as in ObsiLearn. Until you pick, the pages follow the app's light or dark look.
 *
 * With [built], the PDF's text as the reader shows it, you can highlight on the pages. A highlight is
 * saved by the reader's own word numbers, so it shows in the text too, and goes to review and Obsidian.
 *
 * @param onNote open a highlight's note in the reader.
 */
@Composable
fun PdfPagesDialog(file: File, title: String, onClose: () -> Unit, articleId: String? = null, built: ArticleDoc.Built? = null, onNote: (Highlight) -> Unit = {}) {
    val app = LocalApp.current
    val settings by app.settings.state.collectAsState()
    val articles by app.library.articles.collectAsState()
    val article = articleId?.let { id -> articles.firstOrNull { it.meta.id == id } }
    val themeDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val marks = if (article == null || built == null) null else PdfPageHighlights(
        built = built,
        highlights = article.highlights,
        color = settings.highlightColor,
        onPick = { range ->
            // Made on the library's own copy, so a change from sync a moment ago is kept. The same as in the reader.
            val d = built.doc
            val picturesOn = article.picturesOn(settings)
            var next = article.highlights
            app.library.edit(article.meta.id) { cur ->
                next = Highlights.apply(cur.highlights, d.words, d::plainText, range.first, range.last, settings.highlightColor, settings.highlightStyle) { x, y ->
                    if (picturesOn) ArticleDoc.picturesIn(built, x, y) else emptyList()
                }
                cur.copy(highlights = next)
            }
            next.firstOrNull { it.w0 == range.first && it.w1 == range.last }?.id
        },
        onDelete = { h -> app.library.edit(article.meta.id) { v -> v.copy(highlights = v.highlights.filterNot { it.id == h.id }) } },
        onRestore = { h -> app.library.edit(article.meta.id) { v -> v.copy(highlights = v.highlights + h) } },
        onNote = onNote,
    )
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        PdfPagesScreen(
            file, title, dark = settings.darkPdf ?: themeDark,
            onDark = { d -> app.settings.update { it.copy(darkPdf = d) } },
            onClose = onClose,
            marks = marks,
        )
    }
}
