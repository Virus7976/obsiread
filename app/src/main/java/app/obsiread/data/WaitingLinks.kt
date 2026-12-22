package app.obsiread.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import app.obsi.core.data.HttpWords
import app.obsiread.ObsiReadApp
import app.obsiread.web.WebWords
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A link shared with no internet is never lost. It is saved in the library at once as a stand-in that says
 * "Waiting for internet", and the page is read when the phone is online again. The rules are here, with no
 * Android in them, so they can be tested; [WaitingLinks] does the waiting.
 */
object Waiting {
    const val LINE = "Waiting for internet"
    /** Stand-ins have their own ids, so reading the page is never taken for "already in your library". */
    const val PREFIX = "wait-"

    fun idFor(url: String): String = PREFIX + Clipper.idFor(url)

    fun isWaiting(a: Article): Boolean = a.waitingSince > 0

    /** What a waiting one says under its title. One from a saved list is read soon, online or not yet. */
    fun lineFor(a: Article): String = if (a.savedFrom.isNotBlank()) NOT_READ else LINE

    const val NOT_READ = "Not read yet"

    fun waiting(list: List<Article>): List<Article> = list.filter(::isWaiting)

    /** The stand-in for [url]: its address as the title, until the page is read. */
    fun placeholder(url: String, now: Long): Article {
        val link = url.trim()
        val host = runCatching { java.net.URI(link).host.orEmpty().removePrefix("www.") }.getOrDefault("")
        return Article(
            meta = ArticleMeta(id = idFor(link), title = titleFor(link), author = "", url = link, site = host),
            addedAt = now,
            waitingSince = now,
        )
    }

    /** "site.com/some/page", short enough for one line. The whole link when it is not a web address. */
    fun titleFor(url: String): String {
        val u = runCatching { java.net.URI(url.trim()) }.getOrNull()
        val host = u?.host?.removePrefix("www.").orEmpty()
        if (host.isEmpty()) return url.trim().take(80)
        val path = u?.rawPath.orEmpty().trimEnd('/')
        val all = host + runCatching { java.net.URLDecoder.decode(path, "UTF-8") }.getOrDefault(path)
        return if (all.length <= 80) all else all.take(79) + "…"
    }

    enum class Outcome {
        /** The page was read: the stand-in goes. */
        Read,
        /** Still no connection: it keeps waiting for the next network. */
        Wait,
        /** Online, and the page itself could not be read: it stops waiting and says why. */
        Failed,
    }

    /** What a try to read a waiting link came to. Null: it worked. */
    fun outcome(error: Throwable?): Outcome = when {
        error == null -> Outcome.Read
        // No connection, or a name the network could not look up yet (a network that has only just come back).
        WebWords.offline(error) -> Outcome.Wait
        else -> Outcome.Failed
    }

    /** The stand-in after a failed read: no longer waiting, with the reason where its description goes. */
    fun failed(a: Article, reason: String): Article = a.copy(waitingSince = 0L, meta = a.meta.copy(description = reason))

    /**
     * Stand-ins for a saved list brought in from another app ([app.obsi.core.data.SavedLinks]). A page not read
     * there waits to be read in the background, like a link shared with no internet. A page read there comes
     * in as done and is read only when you open it, so years of old reading cost no data. Pages already in
     * the library ([have] holds their ids) are left out.
     */
    fun standIns(links: List<app.obsi.core.data.SavedLinks.Link>, have: Set<String>, from: String, now: Long): List<Article> =
        links.mapNotNull { l ->
            if (Clipper.idFor(l.url) in have || idFor(l.url) in have) return@mapNotNull null
            val p = placeholder(l.url, now)
            val at = if (l.addedAt in 1..now) l.addedAt else now
            p.copy(
                meta = if (l.title.isNotBlank()) p.meta.copy(title = l.title.take(300)) else p.meta,
                tags = l.tags,
                addedAt = at,
                waitingSince = if (l.done) 0L else now,
                doneAt = if (l.done) at else 0L,
                savedFrom = from,
            )
        }

    /** The page once read takes what you gave its stand-in: tags, pin, list, when it was saved, and done. */
    fun carry(from: Article, to: Article, isNew: Boolean): Article =
        if (!isNew) to.copy(tags = (to.tags + from.tags).distinct())
        else to.copy(
            tags = (to.tags + from.tags).distinct(),
            pinned = to.pinned || from.pinned,
            category = to.category.ifBlank { from.category },
            addedAt = if (from.addedAt > 0) from.addedAt else to.addedAt,
            doneAt = if (to.doneAt > 0) to.doneAt else from.doneAt,
        )

    /** Newest saved first, so the pages you saved last are ready first. */
    fun order(list: List<Article>): List<Article> = waiting(list).sortedByDescending { it.addedAt }
}

/**
 * Reads the waiting links when the phone is online. A network listener is on only while a link waits, and
 * nothing checks on a timer: the phone says when a network comes, and that is the only time it tries.
 */
object WaitingLinks {
    private val lock = Any()
    private var listener: ConnectivityManager.NetworkCallback? = null
    private val running = Mutex()

    /** True when the phone has a network that reaches the internet. */
    fun online(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)

    /** Saves [url] as waiting, and returns its id. */
    fun save(app: ObsiReadApp, url: String): String {
        val p = Waiting.placeholder(url, System.currentTimeMillis())
        if (app.library.get(p.meta.id) == null) app.library.upsert(p)
        listen(app)
        return p.meta.id
    }

    /** Starts reading the waiting links once the phone is online, like after a saved list is brought in. */
    fun start(app: ObsiReadApp) {
        if (Waiting.waiting(app.library.articles.value).isNotEmpty()) listen(app)
    }

    /** When the app opens: listens again for the links still waiting from before. */
    suspend fun resume(app: ObsiReadApp) {
        app.library.awaitLoaded()
        if (Waiting.waiting(app.library.articles.value).isNotEmpty()) listen(app)
    }

    /** Reads every waiting link, one at a time. */
    suspend fun readAll(app: ObsiReadApp): Unit = running.withLock {
        val todo = Waiting.order(app.library.articles.value)
        // Many at once (a saved list): the ring on Home's Add button fills as they are read.
        val ring = todo.size > 1 && app.obsiread.ui.LinkBatch.progress.value == null
        if (ring) app.obsiread.ui.LinkBatch.start(todo.size)
        try { readEach(app, todo, ring) } finally { if (ring) app.obsiread.ui.LinkBatch.end() }
        if (Waiting.waiting(app.library.articles.value).isEmpty()) stop(app)
    }

    private suspend fun readEach(app: ObsiReadApp, todo: List<Article>, ring: Boolean) {
        for ((i, listed) in todo.withIndex()) {
            if (ring) app.obsiread.ui.LinkBatch.step(i)
            // Removed, or read by hand, since the list was taken.
            val a = app.library.get(listed.meta.id)?.takeIf { Waiting.isWaiting(it) } ?: continue
            if (!online(app)) break
            // Read again by hand from the reader while it waited: its text is here, so it waits no more.
            if (app.library.bodyVersion(a.meta.id) != null) {
                app.library.edit(a.meta.id) { it.copy(waitingSince = 0L) }
                continue
            }
            var read: Pair<String, Boolean>? = null
            val error = try {
                read = app.addLink(a.meta.url)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                e
            }
            when (Waiting.outcome(error)) {
                Waiting.Outcome.Read -> {
                    read?.let { (id, isNew) -> app.library.edit(id) { Waiting.carry(app.library.get(a.meta.id) ?: a, it, isNew) } }
                    app.library.remove(a.meta.id)
                }
                Waiting.Outcome.Wait -> break
                Waiting.Outcome.Failed -> app.library.edit(a.meta.id) { Waiting.failed(it, HttpWords.error(error, "Could not read it by itself.")) }
            }
        }
    }

    private fun listen(app: ObsiReadApp) {
        synchronized(lock) {
            if (listener != null) return
            val cm = app.getSystemService(ConnectivityManager::class.java) ?: return
            val l = object : ConnectivityManager.NetworkCallback() {
                // Also called at once when a network is there already. A network that has just come up
                // gets a moment to settle before the page is read.
                override fun onAvailable(network: Network) {
                    app.appScope.launch {
                        delay(3_000)
                        runCatching { readAll(app) }
                    }
                }
            }
            try {
                cm.registerDefaultNetworkCallback(l)
                listener = l
            } catch (_: Exception) {
            }
        }
    }

    private fun stop(app: ObsiReadApp) {
        synchronized(lock) {
            val l = listener ?: return
            listener = null
            try {
                app.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(l)
            } catch (_: Exception) {
            }
        }
    }
}
