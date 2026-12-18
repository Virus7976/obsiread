package app.obsiread.data

/**
 * Keeps listening from moving your reading place to a wrong spot. Listening moves the place forward
 * at once. A move back of more than [BACK] words waits until you listened for [STAY_MS] without a break,
 * so a start in the wrong place (the start of a book) never wipes out where you were.
 */
class ListenRun {
    private var id = ""
    private var since = 0L
    private var last = 0L

    /** The voice is on [docId] at [now]. A gap of [GAP_MS] or a new article starts a new run. */
    fun heard(docId: String, now: Long) {
        if (docId != id || now - last > GAP_MS) { id = docId; since = now }
        last = now
    }

    /** True when the place may move from [saved] to [word]. */
    fun mayMove(saved: Int, word: Int, now: Long): Boolean =
        saved <= 0 || word >= saved - BACK || now - since >= STAY_MS

    companion object {
        const val BACK = 400
        const val STAY_MS = 3 * 60_000L
        /** Longer than any one paragraph takes to read: a gap means you stopped listening, not a long paragraph. */
        const val GAP_MS = 5 * 60_000L
    }
}
