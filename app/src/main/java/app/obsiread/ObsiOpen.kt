package app.obsiread

import app.obsi.core.data.HttpWords
import app.obsi.core.export.ObsiFile
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.ReadExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A `.obsi` file for ObsiRead, opened: the article, book or file comes into the library (from the file inside, the
 * saved text inside, or its web address), its highlights join yours, and it opens at the sender's place.
 */
object ObsiOpen {
    /** Set up once, in [ObsiReadApp.onCreate]. */
    fun register(app: ObsiReadApp) {
        ObsiFile.onOpen { _, pack -> open(app, pack) }
    }

    /** Takes [pack] in and opens it. True when it is something ObsiRead can open (the work goes on in the background). */
    fun open(app: ObsiReadApp, pack: ObsiFile.Pack): Boolean {
        val item = pack.item
        val word = item.place?.word?.toDouble() ?: -1.0
        val had = app.library.get(item.id)
        if (had != null) {
            app.library.edit(item.id) { ReadExport.takeIn(it, item) }
            app.library.get(item.id)?.let { app.say(ReadExport.saidAfter(had, it)) }
            app.openItem.value = item.id to word
            return true
        }
        val meta = ReadExport.metaOf(item)
        val text = pack.assets[ReadExport.ARTICLE_ASSET]
        val file = pack.assets.entries.firstOrNull { it.key != ReadExport.ARTICLE_ASSET }
        val url = item.url.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        if (file == null && text == null && url == null) return false
        val key = item.title.ifBlank { "A shared ${item.kind}" }
        app.appScope.launch {
            app.clipping.update { it + (key to "Opening the Obsi file…") }
            try {
                val (id, isNew) = when {
                    // The book or file itself: read as if it was added here. Same file, same id, same words.
                    file != null -> app.addDocFrom(android.net.Uri.fromFile(file.value), file.key, toBooks = meta?.isBook == true)
                    // The saved text of a web page: no internet needed, and it reads as the sender read it.
                    text != null -> withContext(Dispatchers.IO) {
                        val m = meta?.copy(id = item.id) ?: ArticleMeta(id = item.id, title = item.title, author = item.author, url = item.url)
                        keepText(app, m, text)
                    } to true
                    url != null -> app.addLink(url)
                    else -> throw java.io.IOException("This Obsi file has nothing to open.")
                }
                val before = if (isNew) null else app.library.get(id)
                app.library.edit(id) { ReadExport.takeIn(it, item) }
                app.library.get(id)?.let { app.say(ReadExport.saidAfter(before, it)) }
                app.openItem.value = id to word
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                app.say(HttpWords.error(e, "Could not open this Obsi file."))
            } finally {
                app.clipping.update { it - key }
                // The copies the file came with are not needed any more: the library keeps its own.
                pack.assets.values.firstOrNull()?.parentFile?.let { dir -> if (dir.parentFile?.name == "obsi-open") dir.deleteRecursively() }
            }
        }
        return true
    }

    /** A web page's saved text into the library, under [meta]. */
    private fun keepText(app: ObsiReadApp, meta: ArticleMeta, text: File): String {
        val html = text.readText(Charsets.UTF_8)
        app.library.saveBody(meta.id, html)
        app.library.upsert(Article(meta = meta, addedAt = System.currentTimeMillis()))
        return meta.id
    }
}
