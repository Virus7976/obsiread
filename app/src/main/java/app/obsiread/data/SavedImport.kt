package app.obsiread.data

import app.obsi.core.data.SavedLinks
import app.obsiread.ObsiReadApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Brings in a saved list from Pocket, Instapaper, Omnivore, Readwise, Raindrop, a browser's bookmarks or
 * any file of links. Every page shows in the library at once with its name and tags. The ones you had not
 * read are then read in the background, newest first, so they are there offline ([WaitingLinks]).
 */
object SavedImport {
    data class Result(val added: Int, val toRead: Int, val had: Int, val from: String)

    /** A list bigger than this is not a list. */
    private const val MAX_BYTES = 80L * 1024 * 1024

    /**
     * Brings in the list in the file at [uri]. With [onlyKnown], a file that is not plainly another app's
     * export (a CSV of something else, any web page) gives null and nothing is added, so it can be read as a file.
     */
    suspend fun bringIn(app: ObsiReadApp, uri: android.net.Uri, name: String?, onlyKnown: Boolean = false): Result? = withContext(Dispatchers.IO) {
        val size = runCatching {
            app.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize }
        }.getOrNull() ?: -1L
        if (size > MAX_BYTES) throw java.io.IOException("That file is too big to be a saved list.")
        val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw java.io.IOException("That file could not be opened.")
        val found = withContext(Dispatchers.Default) { SavedLinks.read(name.orEmpty(), bytes) }
        if (onlyKnown && (found.from == SavedLinks.UNKNOWN || found.links.isEmpty())) return@withContext null
        if (found.links.isEmpty()) throw java.io.IOException("No links found in that file.")
        app.library.awaitLoaded()
        val have = app.library.articles.value.mapTo(HashSet()) { it.meta.id }
        val items = Waiting.standIns(found.links, have, found.from, System.currentTimeMillis())
        app.library.addAll(items)
        WaitingLinks.start(app)
        Result(items.size, items.count { Waiting.isWaiting(it) }, found.links.size - items.size, found.from)
    }

    /**
     * New posts of the feeds you asked to save: each goes in the library as a page to read, named by its feed,
     * and is read in the background to be there offline. Returns how many were saved.
     */
    suspend fun saveFeedPosts(app: ObsiReadApp): Int {
        app.library.awaitLoaded()
        val list = app.library.articles.value
        val have = HashSet<String>().apply { list.forEach { add(it.meta.id); add(it.meta.id.removePrefix(Waiting.PREFIX)) } }
        val posts = FeedStore.toSave(app.feeds.state.value, have)
        if (posts.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val items = posts.groupBy { it.feed }.flatMap { (feed, ps) ->
            val links = ps.map { SavedLinks.Link(it.item.link, it.item.title, emptyList(), it.item.published) }
            Waiting.standIns(links, have, feed.title.ifBlank { "a feed" }, now)
        }
        app.library.addAll(items)
        WaitingLinks.start(app)
        return items.size
    }

    /** A file shared or opened that may be another app's saved list, by its name: worth a look before reading it as a file. */
    fun mayBeList(name: String?): Boolean {
        val n = name?.lowercase() ?: return false
        val ext = n.substringAfterLast('.', "")
        return ext in setOf("csv", "zip", "json") ||
            (ext in setOf("html", "htm") && listOf("pocket", "ril_export", "instapaper", "bookmarks", "raindrop").any { it in n })
    }

    /** One short line on how it went. */
    fun said(r: Result): String {
        if (r.added == 0) return if (r.had == 1) "That page is already here." else "All ${r.had} are already here."
        return listOfNotNull(
            if (r.added == 1) "Added 1 page from ${r.from}." else "Added ${r.added} pages from ${r.from}.",
            when {
                r.toRead == 0 -> null
                r.toRead == r.added -> if (r.added == 1) "It is being saved to read offline." else "They are being saved to read offline."
                else -> "The ${r.toRead} you had not read are being saved to read offline."
            },
            if (r.had == 1) "1 was already here." else if (r.had > 1) "${r.had} were already here." else null,
        ).joinToString(" ")
    }
}
