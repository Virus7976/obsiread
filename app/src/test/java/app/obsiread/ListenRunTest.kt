package app.obsiread

import app.obsiread.data.ListenRun
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenRunTest {
    @Test fun forwardMovesAtOnce() {
        val r = ListenRun(); r.heard("a", 0)
        assertTrue(r.mayMove(5000, 5200, 0))
    }

    @Test fun startOfBookNeverWipesThePlace() {
        val r = ListenRun(); r.heard("a", 0)
        assertFalse(r.mayMove(5000, 0, 10_000))
        r.heard("a", 60_000)
        assertFalse(r.mayMove(5000, 120, 60_000))
    }

    @Test fun listeningThereLongEnoughMovesIt() {
        val r = ListenRun()
        var t = 0L
        while (t <= ListenRun.STAY_MS) { r.heard("a", t); t += 10_000 }
        assertTrue(r.mayMove(5000, 300, t - 10_000))
    }

    @Test fun aBreakStartsOver() {
        val r = ListenRun()
        var t = 0L
        while (t <= ListenRun.STAY_MS) { r.heard("a", t); t += 10_000 }
        r.heard("a", t + 60_000)
        assertFalse(r.mayMove(5000, 300, t + 60_000))
    }

    @Test fun smallStepBackIsFine() {
        val r = ListenRun(); r.heard("a", 0)
        assertTrue(r.mayMove(5000, 4800, 0))
    }

    @Test fun noPlaceYetMoves() {
        val r = ListenRun(); r.heard("a", 0)
        assertTrue(r.mayMove(0, 0, 0))
    }
}
