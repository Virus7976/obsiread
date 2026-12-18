package app.obsiread

import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.Clipper
import app.obsiread.data.HitKind
import app.obsiread.data.LibrarySearch
import app.obsiread.ui.site
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryMoreTest {
    private val nyt = Article(ArticleMeta("n1", "A long read", "Jane Doe", url = "https://www.nytimes.com/2026/a.html", description = "About quantum computers"))
    private val pdf = Article(ArticleMeta("p1", "Report", "", doc = true, docExt = "pdf", site = "PDF · 12 pages"))
    private val pdf2 = Article(ArticleMeta("p2", "Other", "", doc = true, docExt = "pdf", site = "PDF · 3 pages"))

    @Test fun searchFindsTheSiteTheAddressAndTheDescription() {
        fun ids(q: String) = LibrarySearch.search(q, listOf(nyt, pdf), emptyList()).filter { it.kind == HitKind.Video }.map { it.videoId }
        assertEquals(listOf("n1"), ids("nytimes"))
        assertEquals(listOf("n1"), ids("quantum"))
        assertEquals(listOf("p1"), ids("pdf"))
    }

    @Test fun filesAreGroupedByTypeNotByPageCount() {
        assertEquals("PDF", pdf.site())
        assertEquals(pdf.site(), pdf2.site())
    }

    @Test fun severalLinksInSharedText() {
        val text = "Read https://a.example/x, and also (https://b.example/y). Again https://a.example/x"
        assertEquals(listOf("https://a.example/x", "https://b.example/y"), Clipper.findUrls(text))
        assertTrue(Clipper.findUrls("no links here").isEmpty())
    }
}
