package app.obsiread.data

/** Putting articles back in Up next for Undo, kept apart so it can be tested. */
object QueueBack {
    /**
     * [now] with each of [was] (its old place, its id) put back at that place, front first. One that is in
     * the queue again already, or is being read aloud ([playing]), stays where it is.
     */
    fun putBack(now: List<String>, was: List<Pair<Int, String>>, playing: String?): List<String> {
        val out = now.toMutableList()
        was.sortedBy { it.first }.forEach { (at, id) ->
            if (id == playing || id in out) return@forEach
            out.add(at.coerceIn(0, out.size), id)
        }
        return out
    }
}
