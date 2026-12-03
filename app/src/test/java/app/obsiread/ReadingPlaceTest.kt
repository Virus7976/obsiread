package app.obsiread

import app.obsiread.ui.ReadingPlace
import org.junit.Assert.assertEquals
import org.junit.Test

/** Times in seconds, words as the word at the top of the screen. A screen holds about 250 words. */
class ReadingPlaceTest {
    private fun ReadingPlace.go(vararg steps: Pair<Int, Int>): ReadingPlace =
        steps.fold(this) { p, (w, s) -> p.settle(w, s * 1000L) }

    private val atPage40 = ReadingPlace().settle(10_000, 0L)

    @Test fun readingOnFromTheSpotMovesItPageByPage() {
        val p = atPage40.go(10_250 to 60)
        assertEquals(10_250, p.spot)
        assertEquals(10_500, p.go(10_500 to 120).spot)
    }

    @Test fun stoppingOrLookingAtAPlaceDoesNotMoveTheSpot() {
        // Jump to the end, stay a while, jump to the middle, stay a while.
        val p = atPage40.go(50_000 to 70, 30_000 to 200, 30_000 to 900)
        assertEquals(10_000, p.spot)
    }

    @Test fun flickingThroughPagesIsSkimming() {
        var p = atPage40.go(40_000 to 10)
        for (i in 1..30) p = p.settle(40_000 + i * 250, (10 + i * 3) * 1000L)
        assertEquals(10_000, p.spot)
    }

    @Test fun skimmingOnFromTheSpotDoesNotMoveIt() {
        val p = atPage40.go(10_250 to 2, 10_500 to 4)
        assertEquals(10_000, p.spot)
    }

    @Test fun readingAFewPagesSomewhereNewMakesItTheSpot() {
        val p = atPage40.go(40_000 to 10, 40_250 to 70, 40_500 to 130)
        assertEquals(10_000, p.spot) // two pages: maybe only looking
        assertEquals(40_750, p.go(40_750 to 190).spot) // three pages at reading speed
    }

    @Test fun aJumpInTheMiddleStartsAgain() {
        val p = atPage40.go(40_000 to 10, 40_250 to 70, 40_500 to 130, 80_000 to 140, 40_750 to 200)
        assertEquals(10_000, p.spot)
    }

    @Test fun steppingAwayDoesNotCountButDoesNotBreakTheRun() {
        val p = atPage40.go(40_000 to 10, 40_250 to 70, 40_500 to 130, 40_750 to 1_000)
        assertEquals(10_000, p.spot)
        assertEquals(41_000, p.go(41_000 to 1_060).spot)
    }

    @Test fun aHighlightIsASureSign() {
        assertEquals(60_123, atPage40.go(60_000 to 10).mark(60_123).spot)
    }
}
