package app.obsiread.data

import java.net.URI
import java.util.Locale

/**
 * The thinking behind the new posts, kept apart from the screens so it can be tested: the same post in two
 * feeds shows once, muted words and writers stay away, a post says how long it takes when the feed gives the
 * whole of it, and after time away the posts you are most likely to read come first. No AI: only what you did.
 */
object FeedSmarts {
    /** More new posts than this, and the Feeds page shows the best few first. */
    const val CATCH_UP_AT = 30
    /** How many posts a catch-up shows before Show all. */
    const val CATCH_UP_SHOW = 20
    /** At most this many from one feed in a catch-up, so one busy site does not fill it. */
    const val CATCH_UP_PER_FEED = 5
    /** Fewer words than this and the feed gave a summary, not the post: no reading time. */
    const val FULL_TEXT_WORDS = 250

    private val tracking = setOf("fbclid", "gclid", "mc_cid", "mc_eid", "ref", "ref_src", "source", "cmpid", "igshid", "spm")

    /**
     * A link with what does not change the page taken off: http or https, www., a # place, a slash at the end,
     * and tracking like utm_source. Two links that differ only in those are the same post.
     */
    fun normLink(link: String): String {
        val u = runCatching { URI(link.trim()) }.getOrNull() ?: return link.trim().lowercase(Locale.ROOT)
        val host = u.host?.lowercase(Locale.ROOT)?.removePrefix("www.") ?: return link.trim().lowercase(Locale.ROOT)
        val path = (u.rawPath ?: "").trimEnd('/')
        val query = u.rawQuery?.split('&')
            ?.filter { p -> val k = p.substringBefore('=').lowercase(Locale.ROOT); k.isNotEmpty() && !k.startsWith("utm_") && k !in tracking }
            ?.sorted()?.joinToString("&").orEmpty()
        return host + path + if (query.isEmpty()) "" else "?$query"
    }

    /** A title for matching: small letters and digits only, one space between words. */
    fun normTitle(title: String): String =
        title.lowercase(Locale.ROOT).map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").split(' ').filter { it.isNotEmpty() }.joinToString(" ")

    /** A title this long or longer is taken to be one post wherever it shows. Short ones ("Links", "Weekly") are not. */
    private const val SAME_TITLE_MIN = 24
    private const val SAME_TITLE_DAYS = 4L * 24 * 60 * 60_000

    /**
     * The same post in several feeds, once: by its link, or by a long title within a few days. [items] come in
     * the order to show them; each copy past the first is folded into the first's [FreshItem.alsoIn]. When
     * [gone] is true of any copy (you hid it, or it is in the library), no copy shows. A later copy that [prefer]
     * picks stands for the group instead of an earlier one it does not (the auto-saving feed's copy, for saving).
     */
    fun dedupe(items: List<FreshItem>, gone: (FreshItem) -> Boolean = { false }, prefer: (FreshItem) -> Boolean = { false }): List<FreshItem> {
        class Group(var first: FreshItem) { val also = LinkedHashSet<String>(); var dead = false }
        val groups = ArrayList<Group>()
        val byLink = HashMap<String, Group>()
        val byTitle = HashMap<String, Group>()
        for (it in items) {
            val lk = normLink(it.item.link)
            val tk = normTitle(it.item.title).takeIf { t -> t.length >= SAME_TITLE_MIN }
            val g = byLink[lk] ?: tk?.let { t ->
                byTitle[t]?.takeIf { g ->
                    val a = g.first.item.published; val b = it.item.published
                    a <= 0 || b <= 0 || kotlin.math.abs(a - b) <= SAME_TITLE_DAYS
                }
            }
            if (g == null) {
                val n = Group(it)
                if (gone(it)) n.dead = true
                groups += n
                byLink[lk] = n
                if (tk != null) byTitle.putIfAbsent(tk, n)
            } else {
                if (gone(it)) g.dead = true
                if (prefer(it) && !prefer(g.first)) {
                    // This copy stands for the post now; the one before becomes an "also in".
                    val was = g.first
                    g.first = it
                    g.also -= it.feed.title.ifBlank { it.feed.url }
                    if (was.feed.url != it.feed.url) g.also += was.feed.title.ifBlank { was.feed.url }
                } else if (it.feed.url != g.first.feed.url) g.also += it.feed.title.ifBlank { it.feed.url }
                byLink.putIfAbsent(lk, g)
            }
        }
        return groups.filterNot { it.dead }.map { g -> if (g.also.isEmpty()) g.first else g.first.copy(alsoIn = g.also.toList()) }
    }

    /** A mute as kept: trimmed, one space between words, and its "by:" or "site:" in small letters. Null when empty. */
    fun cleanMute(raw: String): String? {
        val t = raw.trim().replace(Regex("\\s+"), " ")
        val kind = t.substringBefore(':', "").lowercase(Locale.ROOT)
        if (kind == "by" || kind == "site") {
            val rest = t.substringAfter(':').trim()
            if (rest.isEmpty()) return null
            return "$kind:" + if (kind == "site") rest.lowercase(Locale.ROOT).removePrefix("www.") else rest
        }
        return t.takeIf { it.length >= 2 }
    }

    /** How a mute reads on screen: "Posts by Ann Lee", "Posts from medium.com", or the word in quote marks. */
    fun muteLabel(m: String): String = when {
        m.startsWith("by:") -> "Posts by " + m.removePrefix("by:")
        m.startsWith("site:") -> "Posts from " + m.removePrefix("site:")
        else -> "\u201C$m\u201D"
    }

    private fun host(link: String): String =
        runCatching { URI(link).host.orEmpty().lowercase(Locale.ROOT).removePrefix("www.") }.getOrDefault("")

    /**
     * True when [mute] keeps [f] away: "by:Ann" when the writer has those words, "site:medium.com" when the post
     * is on that site (or a part of it), and anything else when the title or summary has it as a whole word or
     * phrase. Case does not matter.
     */
    fun muteHits(mute: String, f: FreshItem): Boolean {
        val m = mute.trim()
        if (m.isEmpty()) return false
        return when {
            m.startsWith("by:", true) -> {
                val who = m.substring(3).trim()
                who.isNotEmpty() && f.item.author.isNotBlank() && wordIn(who, f.item.author)
            }
            m.startsWith("site:", true) -> {
                val site = m.substring(5).trim().lowercase(Locale.ROOT).removePrefix("www.")
                val h = host(f.item.link)
                site.isNotEmpty() && (h == site || h.endsWith(".$site"))
            }
            else -> wordIn(m, f.item.title) || wordIn(m, f.item.summary)
        }
    }

    fun isMuted(f: FreshItem, mutes: List<String>): Boolean = mutes.any { muteHits(it, f) }

    /** How many of [fresh] a new [mute] would hide. */
    fun muteCount(mute: String, fresh: List<FreshItem>): Int = fresh.count { muteHits(mute, it) }

    /** [word] in [text] as a whole word or phrase, not inside a longer word: "AI" is not in "said". */
    fun wordIn(word: String, text: String): Boolean {
        if (word.isBlank() || text.isBlank()) return false
        val w = word.lowercase(Locale.ROOT)
        val t = text.lowercase(Locale.ROOT)
        var at = t.indexOf(w)
        while (at >= 0) {
            val before = if (at == 0) ' ' else t[at - 1]
            val end = at + w.length
            val after = if (end >= t.length) ' ' else t[end]
            if (!before.isLetterOrDigit() && !after.isLetterOrDigit()) return true
            at = t.indexOf(w, at + 1)
        }
        return false
    }

    /** Small words that say nothing about what a post is about. */
    private val stop = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "you", "are", "was", "were", "have", "has", "had",
        "but", "not", "all", "can", "will", "just", "into", "about", "over", "after", "before", "what", "when", "where",
        "which", "while", "who", "why", "how", "its", "it's", "our", "out", "new", "more", "most", "than", "then",
        "they", "them", "their", "there", "here", "these", "those", "some", "any", "one", "two", "get", "got", "make",
        "made", "like", "does", "did", "doing", "been", "being", "also", "only", "very", "much", "many", "now", "why",
        "best", "every", "week", "weekly", "today", "says", "said", "could", "would", "should", "first", "last",
    )

    /** The words of a title worth matching on: four letters or more, and not a small word. */
    fun keyWords(title: String): List<String> =
        normTitle(title).split(' ').filter { it.length >= 4 && it !in stop && !it.all(Char::isDigit) }.distinct()

    /**
     * What a hold on a post offers to mute: its writer, the site it is on when that is not the feed's own
     * (a feed that gathers links from many sites), then the title's telling words. Each is ready for [cleanMute].
     */
    fun muteChoices(f: FreshItem, max: Int = 6): List<String> {
        val out = ArrayList<String>()
        if (f.item.author.isNotBlank()) out += "by:" + f.item.author.trim()
        val h = host(f.item.link)
        val feedHost = host(f.feed.site.ifBlank { f.feed.url })
        if (h.isNotEmpty() && h != feedHost && !h.endsWith(".$feedHost")) out += "site:$h"
        out += keyWords(f.item.title).take((max - out.size).coerceAtLeast(0))
        return out.distinct().take(max)
    }

    /** "6 min", from the words the feed gave, or null when it gave a summary only. At [wpm] words a minute. */
    fun minutes(words: Int, wpm: Int = 230): Int? =
        if (words < FULL_TEXT_WORDS) null else ((words + wpm - 1) / wpm).coerceAtLeast(1)

    /** True when the feed gives only summaries: none of its posts is long enough to read in the list. */
    fun summariesOnly(feed: Feed): Boolean = feed.items.isNotEmpty() && feed.items.none { it.words >= FULL_TEXT_WORDS }

    /**
     * What you did with a feed's posts before: how many you saved, how many of those you read, how many you
     * hid. From it, how likely you are to want its next post.
     */
    data class Taste(val saved: Int, val read: Int, val hid: Int) {
        /** Above 1: you read this one. Below 1: you mostly hide it. A feed you have done nothing with is 0.5. */
        val weight: Double get() = (1.0 + saved + 2.0 * read) / (2.0 + hid)
    }

    /** One saved article, as much as ranking needs. */
    data class Past(val url: String, val title: String, val read: Boolean)

    /**
     * Each feed's [Taste], by its address, from the library ([past]) and the posts you hid. A saved article
     * counts for a feed when it is one of its posts, or on the feed's own site.
     */
    fun tastes(state: FeedState, past: List<Past>): Map<String, Taste> {
        val hidden = state.hidden.toSet()
        val pastByLink = past.associateBy { normLink(it.url) }
        val pastByHost = past.groupBy { host(it.url) }
        return state.feeds.associate { f ->
            val links = f.items.map { normLink(it.link) }.toSet()
            val feedHost = host(f.site.ifBlank { f.url })
            val mine = LinkedHashMap<String, Past>()
            links.forEach { l -> pastByLink[l]?.let { mine[l] = it } }
            if (feedHost.isNotEmpty()) pastByHost[feedHost]?.forEach { mine.putIfAbsent(normLink(it.url), it) }
            f.url to Taste(saved = mine.size, read = mine.values.count { it.read }, hid = f.items.count { it.link in hidden })
        }
    }

    /** How often each telling word comes up in the titles of what you read to the end or spent time on. */
    fun topics(past: List<Past>): Map<String, Int> {
        val out = HashMap<String, Int>()
        past.filter { it.read }.forEach { p -> keyWords(p.title).forEach { w -> out[w] = (out[w] ?: 0) + 1 } }
        return out
    }

    /**
     * How much you are likely to want [f]: the feed's weight, times how fresh it is (half after three days),
     * times a little more for each word it shares with what you read, and a little more when it is in two feeds.
     */
    fun score(f: FreshItem, tastes: Map<String, Taste>, topics: Map<String, Int>, now: Long): Double {
        val feed = tastes[f.feed.url]?.weight ?: 0.5
        val ageDays = if (f.item.published > 0) ((now - f.item.published).coerceAtLeast(0) / 86_400_000.0) else 3.0
        val fresh = 1.0 / (1.0 + ageDays / 3.0)
        val shared = keyWords(f.item.title).count { (topics[it] ?: 0) > 0 }.coerceAtMost(3)
        val topic = 1.0 + 0.25 * shared
        val echo = 1.0 + 0.2 * f.alsoIn.size.coerceAtMost(2)
        return feed * fresh * topic * echo
    }

    /**
     * After time away: the [show] posts you are most likely to read, best first, at most [perFeed] from one
     * feed. When there are not more than [CATCH_UP_AT], all of them, as they came.
     */
    fun catchUp(
        fresh: List<FreshItem>, tastes: Map<String, Taste>, topics: Map<String, Int>,
        now: Long = System.currentTimeMillis(), show: Int = CATCH_UP_SHOW, perFeed: Int = CATCH_UP_PER_FEED,
    ): List<FreshItem> {
        if (fresh.size <= CATCH_UP_AT) return fresh
        val ranked = fresh.map { it to score(it, tastes, topics, now) }.sortedByDescending { it.second }.map { it.first }
        val per = HashMap<String, Int>()
        val out = ArrayList<FreshItem>()
        for (f in ranked) {
            if (out.size >= show) break
            val n = per[f.feed.url] ?: 0
            if (n >= perFeed) continue
            per[f.feed.url] = n + 1
            out += f
        }
        // A few feeds only: fill up from the rest, best first.
        if (out.size < show) ranked.filterNot { it in out }.take(show - out.size).let { out += it }
        return out
    }
}
