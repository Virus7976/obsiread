package app.obsiread.obsidian

import app.obsiread.ObsiReadApp
import app.obsiread.data.Article
import app.obsiread.data.Markdown
import app.obsi.core.data.ClipMemo
import app.obsi.core.data.ClipTemplate
import app.obsi.core.obsidian.AutoSave
import app.obsi.core.obsidian.BuiltNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Saves a book's or an article's highlights to Obsidian by itself (Settings > Obsidian). Nothing opens,
 * nothing is asked. The rules are in core's [AutoSave], the same in every Obsi app.
 */
object AutoClip {
    /** False when [run] gave back a skip or a failure, so it should be tried again later. */
    fun worked(message: String?): Boolean = AutoSave.worked(message)

    /**
     * A short sentence to show, or null when there was nothing to do.
     * [onlyExisting]: keep a clipped note up to date. It adds to the note the book was clipped into and
     * never makes a new one; it does nothing when that note is not found.
     */
    suspend fun run(app: ObsiReadApp, id: String, onlyExisting: Boolean = false): String? {
        val article = withContext(Dispatchers.IO) { app.library.get(id) } ?: return null
        return AutoSave.run(app.applicationContext, app.settings.value, app.vaults, Item(app, article), onlyExisting)
    }

    private class Item(private val app: ObsiReadApp, private val article: Article) : AutoSave.Item {
        private val s = app.settings.value
        // Made only when the template needs the text (NoteBuilder.needsArticle): a book's note is its highlights.
        private val text by lazy { app.library.loadBody(article.meta.id)?.let { Markdown.from(it) }.orEmpty() }
        override val highlights get() = article.highlights
        override val lastClip get() = article.lastClip
        override val notePath get() = article.notePath
        override val noteVault get() = article.noteVault
        override val url get() = article.meta.url
        override val title get() = article.meta.title
        override val itemId get() = article.meta.id
        override fun build(template: ClipTemplate, overrides: Map<String, String>, name: String?, folder: String?, vault: String?): BuiltNote =
            NoteBuilder.build(template, article, { text }, s, overrides, name, folder, vault)
        override fun merge(old: String, note: BuiltNote) = Updater.merge(old, note, article, s, emptySet())
        override fun touched() { app.library.edit(article.meta.id) { it.copy(clippedAt = System.currentTimeMillis()) } }
        override fun saved(vault: String, notePath: String, memo: ClipMemo) {
            app.library.edit(article.meta.id) { it.copy(noteVault = vault, notePath = notePath, clippedAt = System.currentTimeMillis(), lastClip = memo) }
        }
    }
}
