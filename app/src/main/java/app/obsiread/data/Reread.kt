package app.obsiread.data

import app.obsi.core.data.Highlight

/** Reading a page or a file again: what moves, and what stays. */
object Reread {
    /**
     * [current] with each highlight that [moved] (from Highlights.reanchor) put on its new words. [start]
     * gives a word's place, so the highlight's place moves too. A highlight changed since [moved] was worked
     * out (its words are not the same) is left as it is now.
     */
    fun moveHighlights(current: List<Highlight>, moved: List<Highlight>?, start: (Int) -> Double): List<Highlight> {
        if (moved == null) return current
        val byId = moved.associateBy { it.id }
        return current.map { h ->
            val m = byId[h.id] ?: return@map h
            if (m.text != h.text || (m.w0 == h.w0 && m.w1 == h.w1) || m.w0 < 0) return@map h
            h.copy(w0 = m.w0, w1 = m.w1, startSec = start(m.w0), endSec = start(m.w1 + 1))
        }
    }
}

/** The file of a book or document is gone from the phone, so it cannot be read again. */
class MissingFile(message: String) : java.io.IOException(message)
