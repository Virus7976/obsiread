package app.obsiread.data

/**
 * The small, smart moves around reading: what to read next, how long you were away, where a recap starts,
 * the next chapter, and the lists that show up only when there are enough to fill them. All pure, so tested.
 */
object ReadingFlow {
    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR

    /** A smart list shows only once this many articles are in it. Fewer is not worth a choice. */
    const val SMART_MIN = 3

    /** At most this long: a quick read. */
    const val QUICK_MINUTES = 5

    /** At least this long: a long read. */
    const val LONG_MINUTES = 20

    /** Not opened (or added) for this long, and not done: forgotten. */
    const val FORGOTTEN_DAYS = 30

    fun isQuick(a: Article): Boolean = !a.done && a.meta.words > 0 && a.meta.minutes <= QUICK_MINUTES
    fun isLong(a: Article): Boolean = !a.done && a.meta.minutes >= LONG_MINUTES

    /** Saved a while ago and left: not done, and neither added nor opened in [FORGOTTEN_DAYS] days. */
    fun isForgotten(a: Article, now: Long): Boolean {
        if (a.done) return false
        val last = maxOf(a.addedAt, a.playedAt, a.startedAt)
        return last > 0 && now - last > FORGOTTEN_DAYS * DAY
    }

    /**
     * How long since you last read this, said plainly, or null when it was under a day (no need to say).
     * "yesterday", "3 days ago", "2 weeks ago", "5 months ago".
     */
    fun awayLabel(lastAt: Long, now: Long): String? {
        if (lastAt <= 0 || now <= lastAt) return null
        val gap = now - lastAt
        if (gap < 20 * HOUR) return null
        val days = (gap / DAY).toInt()
        return when {
            days < 2 -> "yesterday"
            days < 14 -> "$days days ago"
            days < 60 -> "${days / 7} weeks ago"
            days < 365 * 2 -> "${days / 30} months ago"
            else -> "${days / 365} years ago"
        }
    }

    /**
     * Where to start a recap before [placeChar]: about [back] characters earlier (some 120 words), at the start
     * of that paragraph, so you reread whole sentences. Never past the start of the text.
     */
    fun recapChar(text: CharSequence, placeChar: Int, back: Int = 700): Int {
        if (text.isEmpty() || placeChar <= 0) return 0
        val from = (placeChar.coerceAtMost(text.length) - back).coerceAtLeast(0)
        if (from == 0) return 0
        var i = from
        while (i > 0 && text[i - 1] != '\n') i--
        // A paragraph so long the recap would go far back: start at a sentence instead.
        if (from - i > back) {
            var s = from
            while (s > i && !(text[s - 1] == ' ' && s >= 2 && text[s - 2] in ".!?")) s--
            return s
        }
        return i
    }

    /**
     * The next chapter (or the one before) from word [at]. [heads] are the first words of the chapters, in order.
     * Back goes to the start of this chapter first, unless you are already near its start.
     */
    fun chapterStep(heads: List<Int>, at: Int, forward: Boolean, near: Int = 40): Int? {
        if (heads.isEmpty()) return null
        val sorted = heads.sorted()
        if (forward) return sorted.firstOrNull { it > at + 1 }
        val here = sorted.lastOrNull { it <= at } ?: return null
        if (at - here > near) return here
        return sorted.lastOrNull { it < here }
    }

    /**
     * What to read after [currentId]: the first in Up next; else one you started and left, of the same kind
     * (book or article), last opened first; else the newest one you have not started. Null when nothing fits.
     * [hidden] leaves out private ones.
     */
    fun nextUp(articles: List<Article>, queue: List<String>, currentId: String, hidden: (Article) -> Boolean = { false }): String? {
        val byId = articles.associateBy { it.meta.id }
        val current = byId[currentId]
        fun ok(a: Article) = a.meta.id != currentId && !a.done && !hidden(a)
        queue.firstNotNullOfOrNull { id -> byId[id]?.takeIf { ok(it) } }?.let { return it.meta.id }
        val book = current?.meta?.isBook ?: false
        val same = articles.filter { ok(it) && it.meta.isBook == book }
        same.filter { it.positionSec > 5 || it.readingSpot > 0 }.maxByOrNull { it.playedAt }?.let { return it.meta.id }
        return same.filter { it.positionSec <= 5 && it.readingSpot <= 0 }.maxByOrNull { it.addedAt }?.meta?.id
    }

    /** True when [progress] is the end of the text: the last screen. */
    fun atEnd(progress: Float): Boolean = progress >= 0.985f
}
