package app.obsiread

import app.obsi.core.data.AppSettings
import app.obsi.core.data.Covers
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.CoverLook
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pictures in articles (the default and one page's own choice) and which covers Hide covers hides. */
class PicturesAndCoversTest {
    private fun page(id: String, url: String = "https://example.com/$id") = Article(ArticleMeta(id, "T $id", "A", url = url, image = "https://example.com/p.jpg"))

    @Test fun picturesFollowTheSettingByDefault() {
        val a = page("a")
        assertTrue(a.picturesOn(AppSettings()))
        assertFalse(a.picturesOn(AppSettings(showPictures = false)))
    }

    @Test fun onePagesOwnChoiceBeatsTheSetting() {
        val off = AppSettings(showPictures = false)
        val on = AppSettings(showPictures = true)
        assertTrue(page("a").copy(showPictures = true).picturesOn(off))
        assertFalse(page("a").copy(showPictures = false).picturesOn(on))
    }

    @Test fun aNewLinkFollowsTheSettingNotTheLastPage() {
        // Pictures turned on in one Wikipedia page, with the setting off: a page opened from its link starts off.
        val off = AppSettings(showPictures = false)
        val first = page("w1", "https://en.wikipedia.org/wiki/Cat").copy(showPictures = true)
        val next = page("w2", "https://en.wikipedia.org/wiki/Dog")
        assertTrue(first.picturesOn(off))
        assertFalse(next.picturesOn(off))
    }

    @Test fun thePagesChoiceIsKeptWhenSaved() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val a = page("a").copy(showPictures = true)
        val back = json.decodeFromString(Article.serializer(), json.encodeToString(Article.serializer(), a))
        assertTrue(back.picturesOn(AppSettings(showPictures = false)))
        // An older saved page without the field follows the setting.
        val old = json.decodeFromString(Article.serializer(), """{"meta":{"id":"o","title":"T","author":"A"}}""")
        assertFalse(old.picturesOn(AppSettings(showPictures = false)))
    }

    @Test fun coverKinds() {
        assertEquals(Covers.WIKIPEDIA, CoverLook.kind(ArticleMeta("1", "T", "A", url = "https://en.wikipedia.org/wiki/Cat")))
        assertEquals(Covers.WIKIPEDIA, CoverLook.kind(ArticleMeta("2", "T", "A", url = "https://en.m.wikipedia.org/wiki/Cat")))
        assertEquals(Covers.PAGES, CoverLook.kind(ArticleMeta("3", "T", "A", url = "https://notwikipedia.org/x")))
        assertEquals(Covers.PAGES, CoverLook.kind(ArticleMeta("4", "T", "A", url = "https://www.theverge.com/x")))
        assertEquals(Covers.BOOKS, CoverLook.kind(ArticleMeta("5", "T", "A", doc = true, docExt = "epub")))
        assertEquals(Covers.BOOKS, CoverLook.kind(ArticleMeta("6", "T", "A", doc = true, docExt = "pdf", inBooks = true)))
        assertEquals(Covers.FILES, CoverLook.kind(ArticleMeta("7", "T", "A", doc = true, docExt = "pdf")))
    }

    @Test fun coversHideByKind() {
        val wiki = ArticleMeta("1", "T", "A", url = "https://en.wikipedia.org/wiki/Cat")
        val book = ArticleMeta("2", "T", "A", doc = true, docExt = "epub")
        assertFalse(CoverLook.hidden(wiki, emptyList()) { true })
        assertTrue(CoverLook.hidden(wiki, listOf(Covers.WIKIPEDIA)) { false })
        assertFalse(CoverLook.hidden(book, listOf(Covers.WIKIPEDIA)) { false })
        assertTrue(CoverLook.hidden(book, listOf(Covers.ALL)) { false })
    }

    @Test fun privateCoversHideOnlyPrivateItems() {
        val book = ArticleMeta("2", "T", "A", doc = true, docExt = "epub")
        assertTrue(CoverLook.hidden(book, listOf(Covers.PRIVATE)) { true })
        assertFalse(CoverLook.hidden(book, listOf(Covers.PRIVATE)) { false })
    }

    @Test fun privateIsNotAskedWhenItCannotMatter() {
        val book = ArticleMeta("2", "T", "A", doc = true, docExt = "epub")
        var asked = false
        CoverLook.hidden(book, listOf(Covers.WIKIPEDIA)) { asked = true; true }
        assertFalse(asked)
        CoverLook.hidden(book, emptyList()) { asked = true; true }
        assertFalse(asked)
    }
}
