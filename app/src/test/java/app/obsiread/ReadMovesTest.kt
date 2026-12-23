package app.obsiread

import app.obsiread.ui.ReadMoves
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadMovesTest {
    @Test fun nextIsTheFirstMarkPastHere() {
        assertEquals(500, ReadMoves.nextMark(listOf(900, 100, 500), here = 200))
    }

    @Test fun theMarkOnScreenIsSkipped() {
        // A mark a few words below where you are is the one you are looking at, not the next one.
        assertEquals(900, ReadMoves.nextMark(listOf(100, 210, 900), here = 200))
    }

    @Test fun goesRoundToTheFirstAfterTheLast() {
        assertEquals(100, ReadMoves.nextMark(listOf(100, 500), here = 800))
    }

    @Test fun theOnlyMarkHereIsNoNextMark() {
        assertNull(ReadMoves.nextMark(listOf(205), here = 200))
        assertNull(ReadMoves.nextMark(listOf(195), here = 200))
    }

    @Test fun noMarksAndUnplacedMarksGiveNothing() {
        assertNull(ReadMoves.nextMark(emptyList(), here = 0))
        assertNull(ReadMoves.nextMark(listOf(-1, -1), here = 0))
    }

    @Test fun beforeTheBookOpensCountsAsTheStart() {
        assertEquals(300, ReadMoves.nextMark(listOf(300), here = -1))
    }
}
