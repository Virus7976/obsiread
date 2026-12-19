package app.obsiread.data

import app.obsi.core.data.Bookmark
import app.obsi.core.data.Highlight

/**
 * Your reading place is the most important thing the app keeps. Every change to an article goes
 * through here. A big move of the place keeps the old place in [Article.earlierPlaces], so whatever
 * moved it (a bug, a sync, a tap in the wrong spot) can be undone from Bookmarks.
 *
 * Highlights and bookmarks are stamped here too: each change gets its time in [Article.markAt], each
 * removal a dated mark in [Article.marksGone]. Sync then merges them one by one, so a highlight made on
 * the phone and one made on the tablet both stay.
 */
object PlaceGuard {
    /** A move of more than this many words is a big move. About two screens. */
    const val BIG = 400
    /** How many earlier places are kept. */
    const val KEEP = 8
    /** How long a removal mark is kept. Long enough for every device to have synced. */
    const val GONE_MS = 180L * 24 * 60 * 60 * 1000
    /** At most this many removal marks per article, the newest. */
    const val GONE_MAX = 500

    /** [new] with the place it left behind kept, when the place made a big move from [old], and its marks stamped. */
    fun keep(old: Article?, new: Article, now: Long = System.currentTimeMillis()): Article =
        stamp(old, keepPlace(old, new, now), now)

    private fun keepPlace(old: Article?, new: Article, now: Long): Article {
        if (old == null) return new
        // New word numbers (a book read again): rescale already moved every place.
        if (old.meta.words > 0 && old.meta.words != new.meta.words) return new
        val was = old.placeWord
        val isNow = new.placeWord
        if (was <= 0 || kotlin.math.abs(isNow - was) <= BIG) return new
        return new.copy(earlierPlaces = remember(new.earlierPlaces, was, now))
    }

    /** The list with [word] first. A place near one already in the list replaces it. */
    fun remember(list: List<Bookmark>, word: Int, now: Long): List<Bookmark> =
        (listOf(Bookmark(word = word, createdAt = now)) + list.filter { kotlin.math.abs(it.word - word) > BIG }).take(KEEP)

    /** Gives each highlight or bookmark that is new or changed since [old] the time [now], and dates each one removed. */
    fun stamp(old: Article?, new: Article, now: Long): Article {
        if (old == null) {
            if (new.highlights.isEmpty() && new.bookmarks.isEmpty()) return new
            val at = HashMap(new.markAt)
            new.highlights.forEach { at.putIfAbsent(it.id, now) }
            new.bookmarks.forEach { at.putIfAbsent(it.id, now) }
            return new.copy(markAt = at)
        }
        if (old.highlights === new.highlights && old.bookmarks === new.bookmarks) return new
        var at: HashMap<String, Long>? = null
        var gone: HashMap<String, Long>? = null
        fun atMap(): HashMap<String, Long> = at ?: HashMap(new.markAt).also { at = it }
        fun goneMap(): HashMap<String, Long> = gone ?: HashMap(new.marksGone).also { gone = it }
        fun <T> diff(before: List<T>, after: List<T>, idOf: (T) -> String) {
            if (before === after) return
            val was = before.associateBy(idOf)
            val ids = HashSet<String>(after.size * 2)
            for (x in after) {
                val id = idOf(x)
                ids += id
                if (was[id] != x) atMap()[id] = now
            }
            for (id in was.keys) if (id !in ids) {
                goneMap()[id] = now
                atMap().remove(id)
            }
        }
        diff(old.highlights, new.highlights) { it.id }
        diff(old.bookmarks, new.bookmarks) { it.id }
        val a = at
        val g = gone
        if (a == null && g == null) return new
        return new.copy(markAt = a ?: new.markAt, marksGone = g?.let { prune(it, now) } ?: new.marksGone)
    }

    private fun prune(gone: Map<String, Long>, now: Long): Map<String, Long> {
        val fresh = gone.filterValues { now - it < GONE_MS }
        return if (fresh.size <= GONE_MAX) fresh else fresh.entries.sortedByDescending { it.value }.take(GONE_MAX).associate { it.key to it.value }
    }

    /**
     * Another device's copy of an article. Its place wins only when it was read there more lately.
     * Earlier places from both are kept. Highlights and bookmarks are merged one by one: the newest
     * copy of each wins, a removal wins over an older copy, and one only one side has stays.
     */
    fun merge(mine: Article, theirs: Article, now: Long = System.currentTimeMillis()): Article {
        val placed = if (theirs.playedAt >= mine.playedAt) theirs
        else theirs.copy(positionSec = mine.positionSec, readingSpot = mine.readingSpot, playedAt = mine.playedAt)
        val both = (mine.earlierPlaces + theirs.earlierPlaces).sortedByDescending { it.createdAt }
        var list = emptyList<Bookmark>()
        for (b in both.reversed()) list = remember(list, b.word, b.createdAt)
        val at = HashMap(mine.markAt).apply { theirs.markAt.forEach { (k, v) -> if (v > (this[k] ?: 0L)) this[k] = v } }
        val gone = HashMap(mine.marksGone).apply { theirs.marksGone.forEach { (k, v) -> if (v > (this[k] ?: 0L)) this[k] = v } }
        val highlights = mergeMarks(mine.highlights, theirs.highlights, mine.markAt, theirs.markAt, gone) { it.id }
            .sortedWith(compareBy<Highlight>({ it.startSec }, { -it.endSec }))
        val bookmarks = mergeMarks(mine.bookmarks, theirs.bookmarks, mine.markAt, theirs.markAt, gone) { it.id }.sortedBy { it.word }
        val keptIds = HashSet<String>().apply { highlights.forEach { add(it.id) }; bookmarks.forEach { add(it.id) } }
        val merged = placed.copy(
            earlierPlaces = list,
            highlights = highlights,
            bookmarks = bookmarks,
            markAt = at.filterKeys { it in keptIds },
            marksGone = prune(gone.filterKeys { it !in keptIds }, now),
            readMs = maxOf(mine.readMs, theirs.readMs),
        )
        // Only the place is guarded here: the marks were merged with their own times, not changed now.
        return keepPlace(mine, merged, now)
    }

    /**
     * One list from both sides, by id. Where both have an item, the one changed later wins; on a tie
     * (an older app that keeps no times) the other device's copy wins, as it does for the whole article.
     * An item dated as removed at or after its last change is left out.
     */
    private fun <T> mergeMarks(
        mine: List<T>, theirs: List<T>, mineAt: Map<String, Long>, theirsAt: Map<String, Long>,
        gone: Map<String, Long>, idOf: (T) -> String,
    ): List<T> {
        val out = LinkedHashMap<String, Pair<T, Long>>()
        for (x in mine) out[idOf(x)] = x to (mineAt[idOf(x)] ?: 0L)
        for (x in theirs) {
            val id = idOf(x)
            val t = theirsAt[id] ?: 0L
            val have = out[id]
            if (have == null || t >= have.second) out[id] = x to t
        }
        return out.filter { (id, v) -> (gone[id] ?: -1L) < v.second }.values.map { it.first }
    }

    /**
     * A book read again from its file has new word numbers. Every place moves by its share of the way
     * through, so it stays at the same spot in the book.
     */
    fun rescale(a: Article, oldWords: Int, newWords: Int): Article {
        if (oldWords <= 0 || newWords <= 0 || oldWords == newWords) return a
        fun w(x: Int) = if (x <= 0) x else (x.toLong() * newWords / oldWords).toInt().coerceIn(0, newWords - 1)
        return a.copy(
            positionSec = w(a.positionSec.toInt()).toDouble(),
            readingSpot = w(a.readingSpot),
            bookmarks = a.bookmarks.map { it.copy(word = w(it.word)) },
            earlierPlaces = a.earlierPlaces.map { it.copy(word = w(it.word)) },
        )
    }
}
