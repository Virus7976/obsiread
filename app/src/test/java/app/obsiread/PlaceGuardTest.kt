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

    private fun mark(id: String, note: String = "") = app.obsi.core.data.Highlight(id, 1.0, 2.0, "words", note = note)

    @Test fun highlightsFromBothDevicesStay() {
        val base = book(100)
        val mine = PlaceGuard.keep(base, base.copy(highlights = listOf(mark("a"))), 10)
        val theirs = PlaceGuard.keep(base, base.copy(highlights = listOf(mark("b"))), 20)
        val m = PlaceGuard.merge(mine, theirs, 30)
        assertEquals(setOf("a", "b"), m.highlights.map { it.id }.toSet())
    }

    @Test fun theNewerNoteWins() {
        val base = PlaceGuard.keep(null, book(100).copy(highlights = listOf(mark("a"))), 1)
        val mine = PlaceGuard.keep(base, base.copy(highlights = listOf(mark("a", "mine"))), 50)
        val theirs = PlaceGuard.keep(base, base.copy(highlights = listOf(mark("a", "theirs"))), 20)
        assertEquals("mine", PlaceGuard.merge(mine, theirs, 60).highlights.single().note)
        assertEquals("mine", PlaceGuard.merge(theirs, mine, 60).highlights.single().note)
    }

    @Test fun aRemovalWinsOverAnOlderCopy() {
        val base = PlaceGuard.keep(null, book(100).copy(highlights = listOf(mark("a"), mark("b"))), 1)
        val mine = PlaceGuard.keep(base, base.copy(highlights = listOf(mark("b"))), 50)
        assertEquals(listOf("b"), PlaceGuard.merge(mine, base, 60).highlights.map { it.id })
        assertEquals(listOf("b"), PlaceGuard.merge(base, mine, 60).highlights.map { it.id })
    }

    @Test fun aHighlightMadeAgainAfterItsRemovalStays() {
        val base = PlaceGuard.keep(null, book(100).copy(highlights = listOf(mark("a"))), 1)
        val gone = PlaceGuard.keep(base, base.copy(highlights = emptyList()), 10)
        val again = PlaceGuard.keep(base, base.copy(highlights = listOf(mark("a", "new"))), 20)
        assertEquals("new", PlaceGuard.merge(gone, again, 30).highlights.single().note)
    }

    @Test fun bookmarksMergeToo() {
        val base = book(100)
        val mine = PlaceGuard.keep(base, base.copy(bookmarks = listOf(app.obsi.core.data.Bookmark("x", 10))), 10)
        val theirs = PlaceGuard.keep(base, base.copy(bookmarks = listOf(app.obsi.core.data.Bookmark("y", 20))), 20)
        assertEquals(listOf("x", "y"), PlaceGuard.merge(mine, theirs, 30).bookmarks.map { it.id })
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
