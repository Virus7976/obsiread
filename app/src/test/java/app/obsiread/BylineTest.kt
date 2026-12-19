package app.obsiread

import app.obsiread.data.ArticleMeta
import app.obsiread.ui.bylineOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BylineTest {
    private val page = ArticleMeta(id = "a", title = "T", author = "Ann", words = 2300)

    @Test fun aWebPageSaysHowLongItTakes() {
        assertTrue(bylineOf(page).contains("10 min read"))
    }

    @Test fun aBookOrFileLeavesTheMinutesOut() {
        assertFalse(bylineOf(page.copy(doc = true, docExt = "epub")).contains("min read"))
        assertFalse(bylineOf(page.copy(doc = true, docExt = "pdf")).contains("min read"))
    }

    @Test fun aBookKeepsTheSameLineWhenItsWordsAreCountedAgain() {
        // The line is laid out with the text, so a change here would lay the whole book out again.
        val book = page.copy(doc = true, docExt = "epub")
        assertEquals(bylineOf(book), bylineOf(book.copy(words = 912_345)))
    }
}
