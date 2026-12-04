package app.obsiread

import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.PlaceGuard
import app.obsiread.ui.contentsSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceGuardTest {
    private fun book(spot: Int, words: Int = 10_000, played: Long = 0) =
        Article(ArticleMeta(id = "b", title = "B", author = "", url = "u", words = words), positionSec = spot.toDouble(), readingSpot = spot, playedAt = played)

    @Test fun aBigMoveKeepsTheOldPlace() {
        val after = PlaceGuard.keep(book(5000), book(0))
        assertEquals(5000, after.earlierPlaces.first().word)
    }

    @Test fun readingOnKeepsNothing() {
        assertTrue(PlaceGuard.keep(book(5000), book(5200)).earlierPlaces.isEmpty())
    }

    @Test fun nearPlacesAreNotKeptTwice() {
        var a = book(5000)
        a = PlaceGuard.keep(a, a.copy(readingSpot = 0, positionSec = 0.0), 1)
        a = PlaceGuard.keep(a.copy(readingSpot = 5100, positionSec = 5100.0), a.copy(readingSpot = 9000, positionSec = 9000.0), 2)
        assertEquals(listOf(5100), a.earlierPlaces.map { it.word })
    }

    @Test fun atMostEight() {
        var a = book(1000)
        for (i in 1..20) a = PlaceGuard.keep(a, a.copy(readingSpot = i * 1000 + 1000, positionSec = (i * 1000 + 1000).toDouble()), i.toLong())
        assertEquals(PlaceGuard.KEEP, a.earlierPlaces.size)
    }

    @Test fun anOlderDeviceNeverWinsThePlace() {
        val mine = book(5000, played = 200)
        val theirs = book(100, played = 100).copy(tags = listOf("x"))
        val m = PlaceGuard.merge(mine, theirs)
        assertEquals(5000, m.readingSpot)
        assertEquals(listOf("x"), m.tags)
    }

    @Test fun aNewerDeviceWinsAndTheOldPlaceIsKept() {
        val m = PlaceGuard.merge(book(5000, played = 100), book(100, played = 200))
        assertEquals(100, m.readingSpot)
        assertEquals(5000, m.earlierPlaces.first().word)
    }

    @Test fun aBookReadAgainKeepsItsSpot() {
        val a = PlaceGuard.rescale(book(5000, words = 10_000), 10_000, 12_000)
        assertEquals(6000, a.readingSpot)
        assertEquals(6000, a.positionSec.toInt())
    }

    @Test fun summaryLine() {
        assertEquals("50% read · 2 h 11 min left · 3 highlights · 1 bookmark", contentsSummary(30_000, 60_000, 3, 1))
        assertEquals("0% read · 5 min left", contentsSummary(-1, 1000, 0, 0))
    }
}
