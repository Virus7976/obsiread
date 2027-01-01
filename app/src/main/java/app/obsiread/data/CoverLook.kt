package app.obsiread.data

import app.obsi.core.data.Covers

/** Which kind of cover an item has, for Settings › Look › Hide covers. Pure, for tests. */
object CoverLook {
    /** A book, a file that is not a book, a Wikipedia page, or any other web page. */
    fun kind(m: ArticleMeta): String = when {
        m.isBook -> Covers.BOOKS
        m.doc -> Covers.FILES
        isWikipedia(m.host) -> Covers.WIKIPEDIA
        else -> Covers.PAGES
    }

    /** True for wikipedia.org and its language sites, like en.wikipedia.org or en.m.wikipedia.org. */
    fun isWikipedia(host: String): Boolean = host.lowercase().let { it == "wikipedia.org" || it.endsWith(".wikipedia.org") }

    /**
     * True when [m]'s cover is hidden by [hide]. [private] is asked only when it matters, since finding out
     * whether an item is private reads the private marks.
     */
    fun hidden(m: ArticleMeta, hide: List<String>, private: () -> Boolean): Boolean {
        if (hide.isEmpty()) return false
        val kind = kind(m)
        if (Covers.hidden(hide, kind, private = false)) return true
        return Covers.PRIVATE in hide && private()
    }
}
