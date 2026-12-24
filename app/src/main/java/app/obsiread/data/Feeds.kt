package app.obsiread.data

import android.content.Context
import app.obsi.core.data.HttpWords
import app.obsi.core.data.JsonFileStore
import app.obsi.core.data.KnownFeeds
import app.obsi.core.data.storeJson
import app.obsiread.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.io.IOException
import java.net.URI
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

/**
 * One post in a feed. [words] counts the words the feed itself gives (0 when not known): a feed that gives the
 * whole post has hundreds, one that gives a summary only has a few. [author] is the writer, when the feed says.
 */
@Serializable
data class FeedItem(
    val title: String,
    val link: String,
    val published: Long = 0,
    val summary: String = "",
    val words: Int = 0,
    val author: String = "",
)

/** A site you follow. */
@Serializable
data class Feed(
    val url: String,
    val title: String,
    val site: String = "",
    val items: List<FeedItem> = emptyList(),
    val checkedAt: Long = 0,
    val addedAt: Long = 0,
    /** Posts that are not new any more: the old ones when you followed, and all of them after Hide all. */
    val seen: List<String> = emptyList(),
    /** New posts go into the library by themselves and are read to be there offline, like a newsletter. */
    val autoSave: Boolean = false,
    /** What the site said its feed was last time (ETag, Last-Modified), so the next check can ask only for news. */
    val etag: String = "",
    val modified: String = "",
)

@Serializable
data class FeedState(
    val feeds: List<Feed> = emptyList(),
    val hidden: List<String> = emptyList(),
    /** Words, "by:" writers and "site:" sites whose posts never show as new (see [FeedSmarts.muteHits]). */
    val mutes: List<String> = emptyList(),
)

/**
 * A new post, with the feed it came from. [alsoIn] names the other feeds that carry the same post: it shows
 * once, and hiding or saving it takes every copy away.
 */
data class FreshItem(val item: FeedItem, val feed: Feed, val alsoIn: List<String> = emptyList())

/** Reads RSS and Atom feeds, and finds the feed of a web page. */
object FeedParser {
    data class Parsed(val title: String, val site: String, val items: List<FeedItem>)

    /**
     * The feed in [xml], or null when it is not a feed. A strict XML reader goes first; a feed it refuses, such
     * as one with a DOCTYPE or an HTML entity like &nbsp;, is read again by a forgiving one.
     */
    fun parse(xml: String, base: String): Parsed? = parseStrict(xml, base) ?: parseLenient(xml, base)

    /** The forgiving reader: Jsoup in XML mode. */
    fun parseLenient(xml: String, base: String): Parsed? = runCatching {
        val doc = org.jsoup.Jsoup.parse(xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t'), base, org.jsoup.parser.Parser.xmlParser())
        fun local(e: org.jsoup.nodes.Element) = e.tagName().substringAfter(':').lowercase()
        fun kids(e: org.jsoup.nodes.Element, n: String) = e.children().filter { local(it) == n }
        fun kid(e: org.jsoup.nodes.Element, n: String) = kids(e, n).firstOrNull()
        fun txt(e: org.jsoup.nodes.Element, n: String) = kid(e, n)?.let { k -> k.wholeText().ifBlank { k.text() } }?.trim().orEmpty()
        fun link(e: org.jsoup.nodes.Element): String {
            val links = kids(e, "link")
            val pick = links.firstOrNull { it.attr("rel").let { r -> r.isEmpty() || r == "alternate" } && it.hasAttr("href") } ?: links.firstOrNull { it.hasAttr("href") }
            return pick?.attr("href")?.trim() ?: links.firstOrNull()?.text()?.trim().orEmpty()
        }
        fun rss(e: org.jsoup.nodes.Element): FeedItem? {
            val l = txt(e, "link").ifBlank { link(e) }.ifBlank { kid(e, "guid")?.takeIf { it.attr("isPermaLink") != "false" }?.text()?.trim().orEmpty() }
            if (l.isBlank()) return null
            val title = txt(e, "title").ifBlank { plain(txt(e, "description"), 80) }
            val body = txt(e, "encoded").ifBlank { txt(e, "description") }
            return FeedItem(
                plain(title, 300), abs(l, base), date(txt(e, "pubDate".lowercase()).ifBlank { txt(e, "date") }), plain(txt(e, "description")),
                words = wordCount(body), author = author(txt(e, "creator").ifBlank { txt(e, "author") }),
            )
        }
        fun atom(e: org.jsoup.nodes.Element): FeedItem? {
            val l = link(e).ifBlank { return null }
            return FeedItem(
                plain(txt(e, "title"), 300), abs(l, base), date(txt(e, "published").ifBlank { txt(e, "updated") }), plain(txt(e, "summary").ifBlank { txt(e, "content") }),
                words = wordCount(txt(e, "content").ifBlank { txt(e, "summary") }),
                author = author(kid(e, "author")?.let { a -> txt(a, "name").ifBlank { a.text() } }.orEmpty()),
            )
        }
        val root = doc.children().firstOrNull { local(it) in setOf("rss", "rdf", "feed") } ?: return null
        when (local(root)) {
            "rss" -> {
                val ch = kid(root, "channel") ?: return null
                Parsed(txt(ch, "title"), abs(txt(ch, "link"), base), kids(ch, "item").mapNotNull(::rss))
            }
            "rdf" -> {
                val ch = kid(root, "channel")
                Parsed(ch?.let { txt(it, "title") }.orEmpty(), abs(ch?.let { txt(it, "link") }.orEmpty(), base), kids(root, "item").mapNotNull(::rss))
            }
            else -> Parsed(txt(root, "title"), abs(link(root), base), kids(root, "entry").mapNotNull(::atom))
        }
    }.getOrNull()

    /** The strict reader: the platform's XML parser, with DOCTYPEs refused. */
    private fun parseStrict(xml: String, base: String): Parsed? = runCatching {
        val f = DocumentBuilderFactory.newInstance()
        f.isNamespaceAware = true
        f.isExpandEntityReferences = false
        runCatching { f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        val doc = f.newDocumentBuilder().parse(xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t').byteInputStream())
        val root = doc.documentElement
        when (name(root)) {
            "rss" -> {
                val ch = child(root, "channel") ?: return null
                Parsed(text(ch, "title"), abs(text(ch, "link"), base), children(ch, "item").mapNotNull { rssItem(it, base) })
            }
            "RDF" -> {
                val ch = child(root, "channel")
                Parsed(ch?.let { text(it, "title") }.orEmpty(), abs(ch?.let { text(it, "link") }.orEmpty(), base), children(root, "item").mapNotNull { rssItem(it, base) })
            }
            "feed" -> Parsed(text(root, "title"), abs(atomLink(root), base), children(root, "entry").mapNotNull { atomItem(it, base) })
            else -> null
        }
    }.getOrNull()

    /** Where sites often keep a feed without naming it: /feed, /rss and the like, at the site's root. */
    fun usualPlaces(page: String): List<String> {
        val root = runCatching { URI(page).let { u -> URI(u.scheme, u.authority, "/", null, null) } }.getOrNull() ?: return emptyList()
        return listOf("feed", "rss", "feed.xml", "rss.xml", "atom.xml", "index.xml").map { root.resolve(it).toString() }
    }

    /** The address of the feed a web page names in its head, or null. */
    fun discover(html: String, base: String): String? {
        val tags = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(html).map { it.value }
        fun attr(tag: String, a: String) =
            Regex("\\b$a\\s*=\\s*([\"'])(.*?)\\1", RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(2)
        val found = tags.firstOrNull { t ->
            attr(t, "rel")?.lowercase()?.split(' ')?.contains("alternate") == true &&
                attr(t, "type")?.lowercase()?.let { it.contains("rss+xml") || it.contains("atom+xml") } == true
        } ?: return null
        val href = attr(found, "href")?.replace("&amp;", "&") ?: return null
        return abs(href, base).takeIf { it.isNotBlank() }
    }

    /** A feed date as milliseconds, or 0 when it cannot be read. */
    fun date(s: String): Long {
        val t = s.trim()
        if (t.isEmpty()) return 0
        val tries = listOf<() -> Long>(
            { ZonedDateTime.parse(t, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() },
            { ZonedDateTime.parse(t, DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss zzz", Locale.ENGLISH)).toInstant().toEpochMilli() },
            { ZonedDateTime.parse(t, DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm zzz", Locale.ENGLISH)).toInstant().toEpochMilli() },
            { OffsetDateTime.parse(t).toInstant().toEpochMilli() },
            { Instant.parse(t).toEpochMilli() },
            // No zone given: read as UTC, so the post still sorts by its day.
            { java.time.LocalDateTime.parse(t).toInstant(java.time.ZoneOffset.UTC).toEpochMilli() },
            { java.time.LocalDateTime.parse(t, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss]", Locale.ENGLISH)).toInstant(java.time.ZoneOffset.UTC).toEpochMilli() },
            { java.time.LocalDateTime.parse(t, DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm[:ss]", Locale.ENGLISH)).toInstant(java.time.ZoneOffset.UTC).toEpochMilli() },
            { java.time.LocalDate.parse(t.take(10)).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli() },
        )
        for (f in tries) runCatching { return f() }
        return 0
    }

    /** Plain words from a summary that may hold HTML. */
    fun plain(s: String, max: Int = 220): String {
        val t = s.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&#8217;", "'")
            .replace(Regex("\\s+"), " ").trim()
        return if (t.length <= max) t else t.take(max).substringBeforeLast(' ') + "…"
    }

    /** Words in a post's body, which may hold HTML. */
    fun wordCount(html: String): Int {
        if (html.isBlank()) return 0
        val t = plain(html, Int.MAX_VALUE)
        return if (t.isEmpty()) 0 else t.split(' ').count { w -> w.any { it.isLetterOrDigit() } }
    }

    /**
     * A writer's name as feeds give it: RSS often sends "mail@site.com (Ann Lee)", or a bare address. The name
     * in brackets wins; a bare address gives nothing.
     */
    fun author(s: String): String {
        val t = plain(s, 120)
        Regex("\\(([^)]+)\\)").find(t)?.let { return it.groupValues[1].trim() }
        return if ('@' in t && ' ' !in t) "" else t
    }

    private fun rssItem(e: Element, base: String): FeedItem? {
        val link = text(e, "link").ifBlank { child(e, "guid")?.takeIf { it.getAttribute("isPermaLink") != "false" }?.textContent?.trim().orEmpty() }
        if (link.isBlank()) return null
        val title = text(e, "title").ifBlank { plain(text(e, "description"), 80) }
        return FeedItem(
            plain(title, 300), abs(link, base), date(text(e, "pubDate").ifBlank { text(e, "date") }), plain(text(e, "description")),
            words = wordCount(text(e, "encoded").ifBlank { text(e, "description") }),
            author = author(text(e, "creator").ifBlank { text(e, "author") }),
        )
    }

    private fun atomItem(e: Element, base: String): FeedItem? {
        val link = atomLink(e).ifBlank { return null }
        return FeedItem(
            plain(text(e, "title"), 300), abs(link, base),
            date(text(e, "published").ifBlank { text(e, "updated") }),
            plain(text(e, "summary").ifBlank { text(e, "content") }),
            words = wordCount(text(e, "content").ifBlank { text(e, "summary") }),
            author = author(child(e, "author")?.let { a -> text(a, "name").ifBlank { a.textContent?.trim().orEmpty() } }.orEmpty()),
        )
    }

    private fun atomLink(e: Element): String {
        val links = children(e, "link")
        val pick = links.firstOrNull { it.getAttribute("rel").let { r -> r.isEmpty() || r == "alternate" } } ?: links.firstOrNull()
        return pick?.getAttribute("href")?.trim().orEmpty()
    }

    private fun name(n: Node) = n.localName ?: n.nodeName.substringAfter(':')
    private fun children(e: Element, n: String): List<Element> {
        val out = ArrayList<Element>()
        val list = e.childNodes
        for (i in 0 until list.length) { val c = list.item(i); if (c is Element && name(c) == n) out += c }
        return out
    }
    private fun child(e: Element, n: String) = children(e, n).firstOrNull()
    private fun text(e: Element, n: String) = child(e, n)?.textContent?.trim().orEmpty()
    private fun abs(href: String, base: String): String =
        if (href.isBlank()) "" else runCatching { URI(base).resolve(href.trim()).toString() }.getOrDefault(href.trim())
}

/** The feeds you follow, and the posts you hid. */
class FeedStore(context: Context) : JsonFileStore<FeedState>(File(context.filesDir, "feeds.json")) {
    private val _state = MutableStateFlow(readOrNull() ?: FeedState())
    val state: StateFlow<FeedState> = _state.asStateFlow()

    override fun encode(value: FeedState) = storeJson.encodeToString(FeedState.serializer(), value)
    override fun decode(text: String) = storeJson.decodeFromString(FeedState.serializer(), text)

    private val http by lazy {
        okhttp3.OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    }

    private suspend fun get(url: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val req = okhttp3.Request.Builder().url(url)
            .header("User-Agent", "ObsiRead/" + BuildConfig.VERSION_NAME + " (https://github.com/Virus7976/obsiread)")
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8")
            .build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException(app.obsi.core.data.HttpWords.say(r.code, "The site"))
            val body = r.body ?: throw IOException("The site sent nothing.")
            if (body.contentLength() > 8_000_000) throw IOException("That page is too big.")
            r.request.url.toString() to body.string()
        }
    }

    /** A feed's text and what the site called this copy of it. */
    private class Fetched(val body: String, val etag: String, val modified: String)

    /**
     * Reads [f] again, or null when the site says nothing changed since the last read (a 304: a few bytes, not
     * the whole feed). It asks that only when there are posts from last time to keep showing.
     */
    private suspend fun getIfChanged(f: Feed): Fetched? = withContext(Dispatchers.IO) {
        val b = okhttp3.Request.Builder().url(f.url)
            .header("User-Agent", "ObsiRead/" + BuildConfig.VERSION_NAME + " (https://github.com/Virus7976/obsiread)")
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8")
        if (f.items.isNotEmpty()) {
            if (f.etag.isNotBlank()) b.header("If-None-Match", f.etag)
            if (f.modified.isNotBlank()) b.header("If-Modified-Since", f.modified)
        }
        http.newCall(b.build()).execute().use { r ->
            if (r.code == 304) return@use null
            if (!r.isSuccessful) throw IOException(HttpWords.say(r.code, "The site"))
            val body = r.body ?: throw IOException("The site sent nothing.")
            if (body.contentLength() > 8_000_000) throw IOException("That page is too big.")
            Fetched(body.string(), r.header("ETag").orEmpty(), r.header("Last-Modified").orEmpty())
        }
    }

    /**
     * Follows the feed at [url], or the feed that the page at [url] names, or one at a usual place like /feed.
     * Only its newest few posts show as new. Returns it, or throws with a message.
     */
    suspend fun follow(url: String): Feed {
        var feedUrl = url
        var parsed: FeedParser.Parsed? = null
        // A subreddit, a Medium writer, a Mastodon account: sites whose feed is in a known place. Some, like
        // Reddit, turn apps away from the page but not from the feed, so the known place is tried first.
        for (k in KnownFeeds.guess(url)) {
            val got = runCatching { get(k) }.getOrNull() ?: continue
            parsed = FeedParser.parse(got.second, got.first) ?: continue
            feedUrl = got.first
            break
        }
        if (parsed == null) {
            val (at, body) = get(url)
            feedUrl = at
            parsed = FeedParser.parse(body, at)
            if (parsed == null) {
                // The feed the page names, then the one of the section it is in, then the site's own.
                val tries = listOfNotNull(FeedParser.discover(body, at)) + KnownFeeds.sections(at) + FeedParser.usualPlaces(at)
                for (t in tries.distinct()) {
                    val got = runCatching { get(t) }.getOrNull() ?: continue
                    parsed = FeedParser.parse(got.second, got.first) ?: continue
                    feedUrl = got.first
                    break
                }
                if (parsed == null) throw IOException("That page has no feed.")
            }
        }
        val now = System.currentTimeMillis()
        val old = _state.value.feeds.firstOrNull { it.url == feedUrl }
        val items = parsed.items.take(MAX_ITEMS)
        val feed = Feed(
            url = feedUrl, title = parsed.title.ifBlank { URI(feedUrl).host.orEmpty().removePrefix("www.") },
            site = parsed.site, items = items, checkedAt = now, addedAt = old?.addedAt ?: now,
            seen = old?.seen ?: oldPosts(items),
        )
        _state.update { s -> s.copy(feeds = s.feeds.filterNot { it.url == feedUrl } + feed) }
        persist(_state.value)
        return feed
    }

    /** Follows every feed in [urls], one after another. Returns how many could not be followed. */
    suspend fun followAll(urls: List<String>, onEach: (done: Int) -> Unit = {}): Int {
        var failed = 0
        urls.distinct().forEachIndexed { i, u ->
            if (_state.value.feeds.none { it.url == u }) runCatching { follow(u) }.onFailure { failed++ }
            onEach(i + 1)
        }
        return failed
    }

    /** Stops following. Returns the feed, so [restore] can bring it back. */
    fun unfollow(url: String): Feed? {
        val was = _state.value.feeds.firstOrNull { it.url == url }
        _state.update { s -> s.copy(feeds = s.feeds.filterNot { it.url == url }) }
        persist(_state.value)
        return was
    }

    /** Follows [feed] again just as it was, for Undo. */
    fun restore(feed: Feed) {
        _state.update { s -> s.copy(feeds = s.feeds.filterNot { it.url == feed.url } + feed) }
        persist(_state.value)
    }

    /** Every post in every feed is not new any more. Returns what was seen before, for Undo. */
    fun hideAll(): Map<String, List<String>> {
        val before = _state.value.feeds.associate { it.url to it.seen }
        _state.update { s -> s.copy(feeds = s.feeds.map { f -> f.copy(seen = f.items.map { it.link }) }) }
        persist(_state.value)
        return before
    }

    /** Puts back what [hideAll] changed. */
    fun unhideAll(before: Map<String, List<String>>) {
        _state.update { s -> s.copy(feeds = s.feeds.map { f -> before[f.url]?.let { f.copy(seen = it) } ?: f }) }
        persist(_state.value)
    }

    /** Turns on or off saving this feed's new posts by themselves. */
    fun setAutoSave(url: String, on: Boolean) {
        _state.update { s -> s.copy(feeds = s.feeds.map { if (it.url == url) it.copy(autoSave = on) else it }) }
        persist(_state.value)
    }

    /**
     * Every new post but [keep] is not new any more: "Hide the rest" after a catch-up. Returns what was seen
     * before, for Undo with [unhideAll].
     */
    fun hideAllBut(keep: Set<String>): Map<String, List<String>> {
        val before = _state.value.feeds.associate { it.url to it.seen }
        _state.update { s -> s.copy(feeds = s.feeds.map { f -> f.copy(seen = f.items.map { it.link }.filter { it !in keep || it in f.seen }) }) }
        persist(_state.value)
        return before
    }

    /** Posts with [mute] in them stop showing as new. Returns false when it was muted already. */
    fun mute(mute: String): Boolean {
        val m = FeedSmarts.cleanMute(mute) ?: return false
        if (_state.value.mutes.any { it.equals(m, true) }) return false
        _state.update { s -> s.copy(mutes = s.mutes + m) }
        persist(_state.value)
        return true
    }

    /** Takes a mute away, for Undo or from the list of muted words. */
    fun unmute(mute: String) {
        _state.update { s -> s.copy(mutes = s.mutes.filterNot { it.equals(mute, true) }) }
        persist(_state.value)
    }

    /** Hides one post, for one you read or do not want. */
    fun hide(link: String) {
        _state.update { s -> if (link in s.hidden) s else s.copy(hidden = (s.hidden + link).takeLast(2000)) }
        persist(_state.value)
    }

    /** Shows a hidden post again, for Undo. */
    fun unhide(link: String) {
        _state.update { s -> if (link !in s.hidden) s else s.copy(hidden = s.hidden - link) }
        persist(_state.value)
    }

    /**
     * Reads each feed again, when it was last read more than [olderThanMs] ago. A feed that fails keeps its
     * old posts. Returns how many feeds could not be read.
     */
    suspend fun check(olderThanMs: Long = 30 * 60_000L): Int = checking.withLock {
        val now = System.currentTimeMillis()
        var failed = 0
        val due = _state.value.feeds.filter { now - it.checkedAt >= olderThanMs }
        // Four sites at a time, so a pull to refresh waits for the slowest site, not for every site in turn.
        val gate = Semaphore(4)
        val answers = coroutineScope { due.map { f -> async { gate.withPermit { runCatching { getIfChanged(f) } } } }.awaitAll() }
        for ((i, f) in due.withIndex()) {
            val got = answers[i]
            if (got.isFailure) { failed++; continue }
            val fetched = got.getOrNull()
            // Nothing new on the site: only the time it was checked changes, and nothing is read or parsed.
            if (fetched == null) {
                _state.update { s -> s.copy(feeds = s.feeds.map { if (it.url == f.url) it.copy(checkedAt = now) else it }) }
                continue
            }
            val parsed = runCatching { FeedParser.parse(fetched.body, f.url) }.getOrNull()
            if (parsed == null) { failed++; continue }
            val known = parsed.items.map { it.link }.toSet()
            // Merged with the feed as it is now, not as it was before the reads: a follow or change made while
            // the sites answered is kept.
            _state.update { s ->
                s.copy(feeds = s.feeds.map {
                    if (it.url != f.url) it else {
                        val items = (parsed.items + it.items.filterNot { p -> p.link in known }).take(MAX_ITEMS)
                        val links = items.map { p -> p.link }.toSet()
                        it.copy(items = items, checkedAt = now, seen = it.seen.filter { l -> l in links }, etag = fetched.etag, modified = fetched.modified)
                    }
                })
            }
        }
        persist(_state.value)
        failed
    }

    /** One check at a time: a pull to refresh while Home checks waits, then finds the feeds fresh. */
    private val checking = kotlinx.coroutines.sync.Mutex()

    companion object {
        const val MAX_ITEMS = 50
        /** How many posts of a site you just followed show as new. */
        const val NEW_ON_FOLLOW = 3

        /** The links of every post but the newest few: they were there before you followed. */
        fun oldPosts(items: List<FeedItem>): List<String> {
            val newest = if (items.any { it.published > 0 }) items.sortedByDescending { it.published } else items
            return newest.drop(NEW_ON_FOLLOW).map { it.link }
        }

        /** New posts of the feeds that save them by themselves, at most [perFeed] from each. */
        fun toSave(s: FeedState, inLibrary: Set<String>, perFeed: Int = 10): List<FreshItem> =
            // A post in two feeds is saved by the auto-saving one, even when the other's copy came first.
            fresh(s, inLibrary, prefer = { it.feed.autoSave }).filter { it.feed.autoSave }.groupBy { it.feed.url }.values.flatMap { it.take(perFeed) }

        /**
         * New posts from every feed: not hidden, not muted, and not in the library yet. Newest first. The same
         * post in two feeds (the same link, or the same long title a few days apart) shows once, and when any
         * copy of it was hidden or saved, none shows.
         */
        fun fresh(s: FeedState, inLibrary: Set<String>, prefer: (FreshItem) -> Boolean = { false }): List<FreshItem> {
            val hidden = s.hidden.toSet()
            val all = s.feeds.flatMap { f -> val seen = f.seen.toSet(); f.items.filter { it.link !in seen }.map { FreshItem(it, f) } }
                .sortedByDescending { it.item.published }
            val gone: (FreshItem) -> Boolean = { it.item.link in hidden || Clipper.idFor(it.item.link) in inLibrary }
            return FeedSmarts.dedupe(all, gone, prefer).filterNot { FeedSmarts.isMuted(it, s.mutes) }
        }
    }
}
