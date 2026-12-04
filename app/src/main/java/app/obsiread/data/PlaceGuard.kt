package app.obsiread.data

import app.obsi.core.data.Bookmark

/**
 * Your reading place is the most important thing the app keeps. Every change to an article goes
 * through here. A big move of the place keeps the old place in [Article.earlierPlaces], so whatever
 * moved it (a bug, a sync, a tap in the wrong spot) can be undone from Bookmarks.
 */
object PlaceGuard {
    /** A move of more than this many words is a big move. About two screens. */
    const val BIG = 400
    /** How many earlier places are kept. */
    const val KEEP = 8

    /** [new] with the place it left behind kept, when the place made a big move from [old]. */
    fun keep(old: Article?, new: Article, now: Long = System.currentTimeMillis()): Article {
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

    /**
     * Another device's copy of an article. Its place wins only when it was read there more lately.
     * Earlier places from both are kept.
     */
    fun merge(mine: Article, theirs: Article): Article {
        val placed = if (theirs.playedAt >= mine.playedAt) theirs
        else theirs.copy(positionSec = mine.positionSec, readingSpot = mine.readingSpot, playedAt = mine.playedAt)
        val both = (mine.earlierPlaces + theirs.earlierPlaces).sortedByDescending { it.createdAt }
        var list = emptyList<Bookmark>()
        for (b in both.reversed()) list = remember(list, b.word, b.createdAt)
        return keep(mine, placed.copy(earlierPlaces = list))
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
