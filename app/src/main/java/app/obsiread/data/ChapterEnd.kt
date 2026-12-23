package app.obsiread.data

import app.obsi.core.data.Highlight

/**
 * The card at the end of a chapter: when you read on into the next chapter, your highlights from the one you
 * just finished, to look over before going on. Only for a step you read, never for a jump.
 */
object ChapterEnd {
    /** A step forward bigger than this, in words, is a jump, not reading. */
    const val MAX_STEP = 1_200
    /** Read this far into the next chapter and the card goes by itself. */
    const val READ_ON = 700
    /** At most this many highlights on the card; the rest are a "more" line. */
    const val SHOWN = 3

    /** What the card shows: the chapter's name, its highlights in order, and the word where it showed. */
    data class Card(val title: String?, val highlights: List<Highlight>, val at: Int, val range: IntRange)

    /**
     * The first word of each chapter. A chapter is a heading of the biggest level the book uses at least twice:
     * a book of parts and chapters counts its chapters, not each small heading inside them. [heads] are
     * (level, first word) in order.
     */
    fun chapters(heads: List<Pair<Int, Int>>): List<Int> {
        if (heads.isEmpty()) return emptyList()
        val counts = heads.groupingBy { it.first }.eachCount()
        // The smallest level number (the biggest heading) that comes at least twice; a lone title does not count.
        val level = counts.filter { it.value >= 2 }.keys.minOrNull() ?: return emptyList()
        // Bigger headings (parts) start a chapter too, so a part's first pages are not folded into the chapter before.
        return heads.filter { it.first <= level }.map { it.second }.distinct().sorted()
    }

    /**
     * The chapter you just finished when the place moved from word [from] to word [to]: its words, or null. Only a
     * step forward, of at most [MAX_STEP] words, into the chapter right after. The pages before the first chapter
     * are not a chapter.
     */
    fun finished(starts: List<Int>, from: Int, to: Int): IntRange? {
        if (from < 0 || to <= from || to - from > MAX_STEP) return null
        val i = starts.indexOfLast { it <= from }
        val j = starts.indexOfLast { it <= to }
        if (i < 0 || j != i + 1) return null
        return starts[i] until starts[j]
    }

    /** Your highlights that start in [range], in the order they come, pictures left out. */
    fun highlightsIn(all: List<Highlight>, range: IntRange): List<Highlight> =
        all.filter { !it.picture && it.w0 in range && (it.text.isNotBlank() || it.note.isNotBlank()) }.sortedBy { it.w0 }

    /** True when the card should go by itself: you read well on, or went back before the new chapter. */
    fun stale(card: Card, word: Int): Boolean = word - card.at > READ_ON || word < card.range.last
}
