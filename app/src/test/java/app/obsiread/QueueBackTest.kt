package app.obsiread

import app.obsiread.data.QueueBack
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueBackTest {
    @Test fun oneGoesBackToItsOldPlace() {
        assertEquals(listOf("a", "b", "c"), QueueBack.putBack(listOf("a", "c"), listOf(1 to "b"), playing = null))
    }

    @Test fun severalGoBackFrontFirst() {
        assertEquals(listOf("x", "a", "y", "b"), QueueBack.putBack(listOf("a", "b"), listOf(2 to "y", 0 to "x"), playing = null))
    }

    @Test fun oneQueuedAgainIsNotAddedTwice() {
        assertEquals(listOf("b", "a"), QueueBack.putBack(listOf("b", "a"), listOf(0 to "a"), playing = null))
    }

    @Test fun theOneBeingReadAloudStaysOut() {
        assertEquals(listOf("a"), QueueBack.putBack(listOf("a"), listOf(0 to "b"), playing = "b"))
    }

    @Test fun aPlacePastTheEndGoesLast() {
        assertEquals(listOf("a", "b"), QueueBack.putBack(listOf("a"), listOf(9 to "b"), playing = null))
    }
}
