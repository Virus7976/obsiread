package app.obsiread.data

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

/** Says where a word sits in an article, for labels on highlights. */
object Place {
    /** "12% in", or "Start" near the top. [total] is the number of words in the article. */
    fun label(word: Double, total: Int): String {
        if (total <= 0) return ""
        val pct = (word * 100 / total).toInt().coerceIn(0, 100)
        return if (pct < 1) "Start" else "$pct% in"
    }

    /** Words on a printed page, used when a book has no pages of its own (an EPUB or a web article). */
    const val WORDS_PER_PAGE = 250

    /**
     * The page [word] is on, from 1. [pageWords] is the number of words on each page of a PDF; without it
     * a page is [WORDS_PER_PAGE] words. [total] is the words in the app's text, which can differ a little
     * from the PDF's own count, so the pages are scaled to it.
     */
    fun page(word: Double, total: Int, pageWords: List<Int>? = null): Int? {
        if (total <= 0) return null
        val w = word.coerceIn(0.0, total.toDouble())
        val sum = pageWords?.sum() ?: 0
        if (pageWords.isNullOrEmpty() || sum <= 0) return (w / WORDS_PER_PAGE).toInt() + 1
        val at = w * sum / total
        var run = 0
        pageWords.forEachIndexed { i, n -> run += n; if (at < run) return i + 1 }
        return pageWords.size
    }

    /** Seconds as 1:05 or 1:02:03. */
    fun time(sec: Double): String {
        val t = sec.toLong().coerceAtLeast(0)
        val h = t / 3600
        val m = (t % 3600) / 60
        val s = t % 60
        return if (h > 0) "%d:%02d:%02d".format(java.util.Locale.ROOT, h, m, s) else "%d:%02d".format(java.util.Locale.ROOT, m, s)
    }
}
