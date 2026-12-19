package app.obsiread

import app.obsiread.ui.HomePlaces
import app.obsiread.ui.homePlaceKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class HomePlacesTest {
    @Test fun aPlaceSurvivesPacking() {
        for ((i, o) in listOf(0 to 0, 3 to 120, 250 to 0, 0 to 4000, 100_000 to 77)) {
            val p = HomePlaces.pack(i, o)
            assertEquals(i, HomePlaces.index(p))
            assertEquals(o, HomePlaces.offset(p))
        }
    }

    @Test fun aBadNumberNeverScrollsBelowTheTop() {
        assertEquals(0, HomePlaces.index(-1L))
        assertEquals(0, HomePlaces.offset(HomePlaces.pack(2, -5)))
    }

    private fun key(
        tab: String, page: String? = null, libGroup: String? = null, libPath: String = "",
        booksFolder: String = "", booksAuthor: String? = null,
    ) = homePlaceKey(tab, page, "all", libGroup, libPath, "all", booksFolder, booksAuthor, null)

    @Test fun eachTabAndFolderHasItsOwnPlace() {
        assertNotEquals(key("library"), key("books"))
        assertNotEquals(key("library"), key("library", page = "feeds"))
        assertNotEquals(key("library"), key("library", libPath = "Work"))
        assertNotEquals(key("library", libGroup = "a.com"), key("library", libGroup = "b.com"))
        assertNotEquals(key("books"), key("books", booksAuthor = "Le Guin"))
    }

    @Test fun aFolderLeftOpenInOneTabDoesNotMoveTheOther() {
        // A Books folder left open must not change where Library was.
        assertEquals(key("library"), key("library", booksFolder = "Sci-fi"))
        assertEquals(key("books"), key("books", libPath = "Work"))
        assertEquals("queue", key("queue", libPath = "Work", booksFolder = "Sci-fi"))
    }
}
