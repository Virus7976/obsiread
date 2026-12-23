package app.obsiread.ui

/** The plain rules behind the reader's second moves, kept apart so they can be tested. */
internal object ReadMoves {
    /** How many words past where you are a mark must be to count as "next", so the one on screen is skipped. */
    const val SLACK = 20

    /**
     * The word of the next mark (bookmark or highlight) after [here], going round to the first one after
     * the last. Null when there is none, or the only one is where you are now.
     */
    fun nextMark(words: List<Int>, here: Int, slack: Int = SLACK): Int? {
        val sorted = words.filter { it >= 0 }.distinct().sorted()
        if (sorted.isEmpty()) return null
        val from = here.coerceAtLeast(0)
        sorted.firstOrNull { it > from + slack }?.let { return it }
        val first = sorted.first()
        return first.takeIf { it < from - slack }
    }
}
