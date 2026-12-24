package app.obsiread.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.obsi.core.data.Highlight
import app.obsi.core.export.ExportDoc
import app.obsi.core.export.ExportOption
import app.obsi.core.export.analyzeOptions
import app.obsi.core.export.AnalyzeSheet
import app.obsi.core.export.ExportPictures
import app.obsi.core.export.ExportSheet
import app.obsi.core.export.HighlightExport
import app.obsi.core.export.ObsiFile
import app.obsi.core.ui.SheetOrigin
import app.obsiread.ObsiReadApp
import app.obsiread.data.Article
import app.obsiread.data.DocStore
import app.obsiread.data.Place
import app.obsiread.data.ReadExport
import app.obsiread.obsidian.AutoClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Save and share for one article, book or file: every way to get it out of ObsiRead, as rows of the one Obsi export
 * sheet. The reader's ⋮ menu, a library row's hold menu and the highlights sheet all open it.
 *
 * The text is read and laid out only when a row runs, off the main thread: a whole book can take seconds, and the
 * sheet opens at once.
 */
object ReadShare {
    /**
     * The rows for [a]. [highlightsOnly] (from the highlights sheet) leaves out the whole text and the original file.
     */
    fun options(app: ObsiReadApp, a: Article, highlightsOnly: Boolean = false): List<ExportOption> {
        val m = a.meta
        val id = m.id
        val hasMarks = a.highlights.any { it.text.isNotBlank() || it.note.isNotBlank() }
        val whole = DocOnce { build(app, id, a, withText = true) }
        val marks = DocOnce { build(app, id, a, withText = false) }
        val title = m.title.trim().ifEmpty { "Untitled" }
        val file = if (m.doc) DocStore.file(app, id) else null
        val out = ArrayList<ExportOption>()

        val original = if (!highlightsOnly && ReadExport.hasOriginal(m, file)) originalRow(m.docExt.ifBlank { file!!.extension }, m.isBook, file!!, title) else null
        // A book or file is most often wanted as it came in: that row comes first.
        if (original != null && m.doc) out += original
        if (!highlightsOnly) out += later(ExportOption.document(placeholder(a, true), group = ReadExport.groupName(m), pictures = pictures), title) { o ->
            ExportOption.document(whole.get(), group = o.group, pictures = pictures).first { it.id == o.id }
        }
        if (hasMarks) out += later(
            ExportOption.document(placeholder(a, false), group = if (highlightsOnly) "Highlights" else "Highlights only", prefix = "hl-", pictures = null),
            if (highlightsOnly) title else "$title (highlights)",
        ) { o -> ExportOption.document(marks.get(), group = o.group, prefix = "hl-", pictures = null).first { it.id == o.id } }

        out += ExportOption.obsi(ReadExport.obsiItem(a), obsiAssets(app, a, file))
        out += ExportOption.action("obsidian", "Note in Obsidian", "Makes or updates its note in your vault", Icons.Rounded.Diamond, group = "Obsi") {
            AutoClip.toObsidian(app, id)
        }
        if (!highlightsOnly || hasMarks) {
            out += analyzeOptions(app, ReadExport.doc(a, null), itemKey = "read:$id", words = m.words.takeIf { it > 0 }) { whole.get() }
        }
        return out
    }

    /** Only the Analyze rows for [a], for ⋮ › Analyze…: the text is read only when a row runs. */
    fun analyze(app: ObsiReadApp, a: Article): List<ExportOption> {
        val whole = DocOnce { build(app, a.meta.id, a, withText = true) }
        return analyzeOptions(app, ReadExport.doc(a, null), itemKey = "read:${a.meta.id}", words = a.meta.words.takeIf { it > 0 }) { whole.get() }
    }

    /**
     * Save and share for one highlight on the Highlights page: a `.obsi` file that opens the book or article at that
     * highlight, with just it. Core adds the highlight as text after this.
     */
    fun highlightOptions(app: ObsiReadApp, a: Article, h: Highlight): List<ExportOption> {
        val m = a.meta
        val title = m.title.trim().ifEmpty { "Untitled" }
        val file = if (m.doc) DocStore.file(app, m.id) else null
        // The place as the Highlights page shows it (a page number would read a whole PDF here, on the main thread).
        val where = Place.label(h.startSec, m.words)
        val item = ReadExport.obsiItem(a, word = h.startSec.toInt()).copy(highlights = listOf(h))
        val row = ExportOption.obsi(item, obsiAssets(app, a, file))
        return listOf(HighlightExport.named(row, HighlightExport.title(title, where)))
    }

    /** The original file's row: "The book (EPUB)", its size, as it came in. */
    private fun originalRow(ext: String, book: Boolean, file: File, title: String): ExportOption {
        val e = ext.lowercase()
        val about = when (e) {
            "epub" -> "As it came in. Opens in any e-book app"
            "pdf" -> "As it came in. Opens in any PDF app"
            "cbz" -> "As it came in. Opens in any comic reader"
            else -> "As it came in"
        }
        val icon = when (e) {
            "pdf" -> Icons.Rounded.PictureAsPdf
            else -> Icons.AutoMirrored.Rounded.MenuBook
        }
        return ExportOption.file("original", "${if (book) "The book" else "The file"} (${e.uppercase()})", about, file, name = title, icon = icon, group = "Original", ext = e)
    }

    /** Inside the `.obsi` file: the original file when it is not too big, else the saved text. */
    private fun obsiAssets(app: ObsiReadApp, a: Article, file: File?): List<ObsiFile.Asset> {
        val m = a.meta
        if (file != null && file.isFile && file.length() <= ReadExport.MAX_FILE_IN_OBSI) return listOf(ObsiFile.Asset.file(ReadExport.fileAssetName(m, file), file))
        val body = File(app.filesDir, "articles/${m.id}.html")
        return if (body.isFile) listOf(ObsiFile.Asset.file(ReadExport.ARTICLE_ASSET, body)) else emptyList()
    }

    /** A document with only the title and highlights, for the rows' labels; the real one is made when a row runs. */
    private fun placeholder(a: Article, withText: Boolean): ExportDoc = ExportDoc(title = a.meta.title, kind = ReadExport.kind(a.meta)).let { if (withText) it else it.onlyHighlights() }

    /** The real document: the latest copy of the item, its text when [withText], each highlight's page or place. */
    private suspend fun build(app: ObsiReadApp, id: String, first: Article, withText: Boolean): ExportDoc = withContext(Dispatchers.Default) {
        val a = app.library.get(id) ?: first
        val html = if (withText) withContext(Dispatchers.IO) { app.library.loadBody(id) } else null
        val place: (Highlight) -> String = { h ->
            (if (a.meta.doc) app.pageOf(a, h)?.let { "p. $it" } else null) ?: Place.label(h.startSec, a.meta.words)
        }
        val doc = ReadExport.doc(a, html, place)
        val cover = if (a.meta.isBook && a.meta.image.isNotBlank()) pictures(a.meta.image) else null
        val shaped = if (withText) doc else doc.onlyHighlights()
        if (cover != null) shaped.copy(cover = cover) else shaped
    }

    /** Pictures for the files: a book's own pictures from the phone, a web page's from the web. */
    private val pictures: suspend (String) -> ExportDoc.Picture? = { src ->
        val local = ReadExport.localFile(src)
        if (local != null) withContext(Dispatchers.IO) { ReadExport.pictureFromFile(local) } else ExportPictures.web(src)
    }

    /**
     * Rows whose files are made from a document that is not read yet: each keeps its label, icon and group, and
     * makes the real row from [real] when it runs. [name] names the files.
     */
    private fun later(rows: List<ExportOption>, name: String, real: suspend (ExportOption) -> ExportOption): List<ExportOption> = rows.map { o ->
        ExportOption(o.id, o.label, o.about, o.icon, o.ext, o.mime, o.size, name, o.group, o.measure, o.action) { ctx, stream, progress ->
            real(o).write(ctx, stream, progress)
        }
    }

    /** Makes the document once, the first time a row asks, however many rows ask at once. */
    private class DocOnce(private val make: suspend () -> ExportDoc) {
        private val lock = Mutex()
        @Volatile private var doc: ExportDoc? = null
        suspend fun get(): ExportDoc = doc ?: lock.withLock { doc ?: make().also { doc = it } }
    }
}

/** The Save and share sheet for one item, grown from [origin]. */
@Composable
fun ReadShareSheet(a: Article, onDismiss: () -> Unit, origin: SheetOrigin? = null, highlightsOnly: Boolean = false) {
    val app = LocalApp.current
    // Made once per opening: a highlight added meanwhile is read again when a row runs.
    val options = remember(a.meta.id, highlightsOnly) { ReadShare.options(app, a, highlightsOnly) }
    ExportSheet(
        title = a.meta.title,
        options = options,
        onDismiss = onDismiss,
        heading = if (highlightsOnly) "Save and share highlights" else "Save and share",
        origin = origin,
    )
}

/** The Analyze sheet for one item (⋮ › Analyze…): your highlights, deep analysis and past analyses, grown from [origin]. */
@Composable
fun ReadAnalyzeSheet(a: Article, onDismiss: () -> Unit, origin: SheetOrigin? = null) {
    val app = LocalApp.current
    val options = remember(a.meta.id, a.highlights) { ReadShare.analyze(app, a) }
    AnalyzeSheet(a.meta.title, options, onDismiss, origin = origin)
}
