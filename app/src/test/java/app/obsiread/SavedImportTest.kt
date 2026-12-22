package app.obsiread

import app.obsi.core.data.SavedLinks
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.Clipper
import app.obsiread.data.SavedImport
import app.obsiread.data.Waiting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A saved list brought in from Pocket and the like: what lands in the library, and what is read. */
class SavedImportTest {
    private val now = 1_800_000_000_000L

    @Test fun notReadWaitsAndReadComesInDone() {
        val links = listOf(
            SavedLinks.Link("https://a.test/one", "One", listOf("x"), 1_700_000_000_000L, done = false),
            SavedLinks.Link("https://a.test/two", "", emptyList(), 1_600_000_000_000L, done = true),
        )
        val got = Waiting.standIns(links, emptySet(), "Pocket", now)
        assertEquals(2, got.size)
        val one = got[0]
        assertTrue(Waiting.isWaiting(one))
        assertEquals("One", one.meta.title)
        assertEquals(listOf("x"), one.tags)
        assertEquals(1_700_000_000_000L, one.addedAt)
        assertEquals("Pocket", one.savedFrom)
        assertEquals(Waiting.NOT_READ, Waiting.lineFor(one))
        val two = got[1]
        // Read in Pocket: done, and never read in the background.
        assertFalse(Waiting.isWaiting(two))
        assertTrue(two.done)
        assertEquals("a.test/two", two.meta.title)
        assertEquals(listOf(one), Waiting.order(got))
    }

    @Test fun pagesAlreadyHereAreLeftOut() {
        val url = "https://a.test/one"
        val links = listOf(SavedLinks.Link(url), SavedLinks.Link("https://a.test/new"))
        assertEquals(1, Waiting.standIns(links, setOf(Clipper.idFor(url)), "Pocket", now).size)
        assertEquals(1, Waiting.standIns(links, setOf(Waiting.idFor(url)), "Pocket", now).size)
    }

    @Test fun aDateInTheFutureOrMissingIsNow() {
        val got = Waiting.standIns(listOf(SavedLinks.Link("https://a.test/1", addedAt = now + 5), SavedLinks.Link("https://a.test/2")), emptySet(), "Pocket", now)
        assertEquals(listOf(now, now), got.map { it.addedAt })
    }

    @Test fun theReadPageKeepsWhatTheStandInHad() {
        val stand = Waiting.standIns(listOf(SavedLinks.Link("https://a.test/1", "T", listOf("x"), 1_700_000_000_000L)), emptySet(), "Pocket", now)[0]
            .copy(pinned = true)
        val page = Article(ArticleMeta(id = "p", title = "Real", author = ""), addedAt = now, tags = listOf("y"))
        val got = Waiting.carry(stand, page, isNew = true)
        assertEquals(listOf("y", "x"), got.tags)
        assertEquals(1_700_000_000_000L, got.addedAt)
        assertTrue(got.pinned)
        assertEquals("", got.savedFrom)
        // A page that was in the library already only takes the tags.
        val had = Waiting.carry(stand, page, isNew = false)
        assertEquals(now, had.addedAt)
        assertFalse(had.pinned)
        assertEquals(listOf("y", "x"), had.tags)
    }

    @Test fun aFileOpenedWithTheAppMayBeAList() {
        assertTrue(SavedImport.mayBeList("part_000000.csv"))
        assertTrue(SavedImport.mayBeList("pocket.zip"))
        assertTrue(SavedImport.mayBeList("ril_export.html"))
        assertTrue(SavedImport.mayBeList("bookmarks_12_22_26.html"))
        assertFalse(SavedImport.mayBeList("chapter.html"))
        assertFalse(SavedImport.mayBeList("book.epub"))
        assertFalse(SavedImport.mayBeList(null))
    }

    @Test fun oneLineSaysHowItWent() {
        assertEquals("Added 3 pages from Pocket. The 2 you had not read are being saved to read offline. 1 was already here.",
            SavedImport.said(SavedImport.Result(3, 2, 1, "Pocket")))
        assertEquals("Added 1 page from Instapaper. It is being saved to read offline.", SavedImport.said(SavedImport.Result(1, 1, 0, "Instapaper")))
        assertEquals("All 4 are already here.", SavedImport.said(SavedImport.Result(0, 0, 4, "Pocket")))
    }
}
