package app.obsiread

import app.obsiread.ui.ReadTrial
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadTrialTest {
    private fun walk(vararg steps: Pair<Int, Long>): ReadTrial =
        steps.fold(ReadTrial()) { t, (w, ms) -> t.step(w, ms) }

    @Test fun readingOnPageByPageBecomesTheSpot() {
        // Lands at 10000, then reads a page (about 250 words) every minute.
        val t = walk(10_000 to 0L, 10_250 to 60_000L, 10_500 to 120_000L, 10_750 to 180_000L)
        assertTrue(t.isReading(180_000L))
    }

    @Test fun stoppingForAMomentDoesNotMoveTheSpot() {
        val t = walk(10_000 to 0L)
        assertFalse(t.isReading(30_000L))
        assertFalse(t.isReading(600_000L)) // a long stop, but no reading on
    }

    @Test fun flickingFastThroughPagesIsNotReading() {
        var t = ReadTrial()
        for (i in 0..40) t = t.step(10_000 + i * 250, i * 2_000L)
        assertFalse(t.isReading(80_000L))
        assertFalse(t.isReading(95_000L)) // 10000 words in 95 s: far faster than a person reads
    }

    @Test fun jumpingAroundStartsAgain() {
        val t = walk(10_000 to 0L, 10_250 to 60_000L, 30_000 to 100_000L, 30_100 to 150_000L)
        assertFalse(t.isReading(150_000L))
    }
}
