package app.obsiread.ui

/**
 * Where you were really reading, worked out from how you move through the book.
 *
 * Each time the page comes to rest, [settle] looks at the screen you just left:
 * - You moved on a little, after enough time to read it: that screen was read.
 * - You moved on faster than a person reads: you were skimming. The run starts again.
 * - You jumped far, back or forward: you are looking around. The run starts again.
 * - You stayed a very long time: you stepped away. It does not count, but it does not break the run.
 *
 * A run that goes on from [spot] moves the spot with each page you read.
 * A run somewhere new becomes the spot only after a few pages read at reading speed.
 * [mark] is for sure signs, like a highlight or the voice reading aloud: the spot goes there at once.
 */
data class ReadingPlace(
    val spot: Int = -1,
    private val runStart: Int = -1,
    private val last: Int = -1,
    private val enteredAt: Long = 0L,
    private val pages: Int = 0,
    private val words: Int = 0,
    private val ms: Long = 0L,
) {
    private fun newRun(word: Int, at: Long) = copy(runStart = word, last = word, enteredAt = at, pages = 0, words = 0, ms = 0L)

    /** The page came to rest with [word] at the top, at time [at]. */
    fun settle(word: Int, at: Long): ReadingPlace {
        if (word < 0) return this
        if (spot < 0) return copy(spot = word).newRun(word, at)
        if (runStart < 0) return newRun(word, at)
        val moved = word - last
        val stayed = at - enteredAt
        if (moved !in -BACK..NEAR) return newRun(word, at)
        var next = copy(last = word, enteredAt = at)
        if (moved > 0) {
            next = when {
                stayed > IDLE_MS -> next
                moved * 60_000L > stayed * MAX_WPM -> return newRun(word, at)
                else -> next.copy(pages = pages + 1, words = words + moved, ms = ms + stayed)
            }
        }
        val goesOn = next.runStart in spot - BACK..spot + NEAR
        val readThere = next.pages >= MIN_PAGES && next.words >= MIN_WORDS && next.ms >= MIN_MS
        return if (next.pages > 0 && (goesOn || readThere)) next.copy(spot = word).newRun(word, at) else next
    }

    /** A sure sign you are reading at [word]. */
    fun mark(word: Int, at: Long = System.currentTimeMillis()): ReadingPlace =
        if (word < 0) this else copy(spot = word).newRun(word, at)

    companion object {
        /** About two screens: a small move, not a jump. */
        const val NEAR = 400
        /** A small step back, to read a line again. */
        const val BACK = 80
        /** Faster than this is skimming. */
        const val MAX_WPM = 700
        /** Longer than this on one screen, you stepped away. */
        const val IDLE_MS = 5 * 60_000L
        const val MIN_PAGES = 3
        const val MIN_WORDS = 300
        const val MIN_MS = 60_000L
    }
}
