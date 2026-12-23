package app.obsiread.data

import android.content.Context
import app.obsi.core.data.Highlight
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A few old highlights a day from books and articles you finished, on Home: read it again, then Got it (it comes
 * back much later) or Fuzzy (back in a few days). Nothing shows when there is nothing old enough. Highlights you
 * picked to memorize are left out: Review has those.
 */
object Again {
    const val PER_DAY = 3
    /** Younger than this and it is still fresh in your mind. */
    const val MIN_AGE_DAYS = 14
    /** Fuzzy brings it back this soon. */
    const val FUZZY_DAYS = 3
    /** Got it the first time waits this long; each Got it after waits longer. */
    const val FIRST_DAYS = 30
    const val MAX_DAYS = 365
    private const val DAY = 86_400_000L

    /** One highlight to see again, in the book or article [itemId]. */
    data class Pick(val itemId: String, val highlight: Highlight)

    /** When a highlight is due again, and the wait it was given last, in days. */
    @Serializable
    data class Mark(val next: Long = 0L, val days: Int = 0)

    /** Today's answers and every highlight's schedule. [day] is the day number the answers are from. */
    @Serializable
    data class State(val marks: Map<String, Mark> = emptyMap(), val day: Long = -1, val answered: List<String> = emptyList())

    /** The day number of [now] in the phone's time zone, so "a day" turns over at midnight, not at UTC. */
    fun dayOf(now: Long, offsetMs: Long = java.util.TimeZone.getDefault().getOffset(now).toLong()): Long = Math.floorDiv(now + offsetMs, DAY)

    /**
     * Highlights old enough to see again: words worth a second look (not a picture, not two words), made at least
     * [MIN_AGE_DAYS] ago. [finished] holds only the books and articles you finished, with their highlights.
     * [skip] leaves some out, like the ones you memorize in Review.
     */
    fun candidates(finished: List<Pair<String, List<Highlight>>>, now: Long, skip: (Highlight) -> Boolean = { false }): List<Pick> =
        finished.flatMap { (id, hs) ->
            hs.filter { h ->
                !h.picture && h.text.trim().length >= 24 && h.createdAt > 0 && now - h.createdAt >= MIN_AGE_DAYS * DAY && !skip(h)
            }.map { Pick(id, it) }
        }

    /**
     * Today's few: due ones you have not answered today, in an order that changes each day but holds all day (so the
     * card does not jump while you look). Fewer as you answer, none once [perDay] are answered.
     */
    fun today(cands: List<Pick>, state: State, now: Long, perDay: Int = PER_DAY, day: Long = dayOf(now)): List<Pick> {
        val answered = if (state.day == day) state.answered.toSet() else emptySet()
        val left = perDay - answered.size
        if (left <= 0) return emptyList()
        return cands
            .filter { p -> p.highlight.id !in answered && (state.marks[p.highlight.id]?.next ?: 0L) <= now }
            .sortedWith(compareBy<Pick> { mix(day, it.highlight.id) }.thenBy { it.highlight.id })
            .take(left)
    }

    /** A number from [day] and [id] that looks random but is the same all day. */
    internal fun mix(day: Long, id: String): Long {
        var x = day * 0x9E3779B97F4A7C15uL.toLong() xor id.hashCode().toLong()
        x = (x xor (x ushr 30)) * 0xBF58476D1CE4E5B9uL.toLong()
        x = (x xor (x ushr 27)) * 0x94D049BB133111EBuL.toLong()
        return x xor (x ushr 31)
    }

    /** The schedule after an answer. Got it waits [FIRST_DAYS], then two and a half times longer each time. */
    fun answer(old: Mark?, gotIt: Boolean, now: Long): Mark {
        val days = if (!gotIt) FUZZY_DAYS
            else if (old == null || old.days < FIRST_DAYS) FIRST_DAYS
            else (old.days * 5 / 2).coerceAtMost(MAX_DAYS)
        return Mark(now + days * DAY, days)
    }

    /** [s] after answering [id] at [now]: its new schedule, and it counts as one of today's. */
    fun answered(s: State, id: String, gotIt: Boolean, now: Long, day: Long = dayOf(now)): State {
        val today = if (s.day == day) s.answered else emptyList()
        return s.copy(marks = s.marks + (id to answer(s.marks[id], gotIt, now)), day = day, answered = (today + id).distinct())
    }

    // ---------- kept on the phone ----------

    private val json = Json { ignoreUnknownKeys = true }
    private var flow: MutableStateFlow<State>? = null
    private fun prefs(c: Context) = c.getSharedPreferences("obsiread_again", Context.MODE_PRIVATE)

    /** The state, read once and kept. */
    fun state(c: Context): StateFlow<State> = (flow ?: synchronized(this) {
        flow ?: MutableStateFlow(
            prefs(c).getString("state", null)?.let { runCatching { json.decodeFromString(State.serializer(), it) }.getOrNull() } ?: State(),
        ).also { flow = it }
    }).asStateFlow()

    private fun put(c: Context, s: State) {
        state(c)
        flow?.value = s
        prefs(c).edit().putString("state", json.encodeToString(State.serializer(), s)).apply()
    }

    /** Answers one. Returns the state before, for Undo. */
    fun answer(c: Context, id: String, gotIt: Boolean, now: Long = System.currentTimeMillis()): State {
        val before = state(c).value
        put(c, answered(before, id, gotIt, now))
        return before
    }

    /** Puts the state back as it was (Undo). */
    fun restore(c: Context, s: State) = put(c, s)
}
