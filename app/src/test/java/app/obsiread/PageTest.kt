package app.obsiread

import app.obsiread.data.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageTest {
    @Test fun aBookWithNoPagesUsesPrintedPages() {
        assertEquals(1, Place.page(0.0, 1000))
        assertEquals(1, Place.page(249.0, 1000))
        assertEquals(2, Place.page(250.0, 1000))
        assertNull(Place.page(10.0, 0))
    }

    @Test fun aPdfUsesItsOwnPages() {
        // Pages of 100, 0 (a picture) and 300 words; the app's text has the same 400 words.
        val pages = listOf(100, 0, 300)
        assertEquals(1, Place.page(50.0, 400, pages))
        assertEquals(3, Place.page(100.0, 400, pages))
        assertEquals(3, Place.page(400.0, 400, pages))
        // The app's text is half as long: pages scale to it.
        assertEquals(3, Place.page(60.0, 200, pages))
    }
}
