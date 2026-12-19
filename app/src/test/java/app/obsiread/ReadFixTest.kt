package app.obsiread

import app.obsi.core.data.AppSettings
import app.obsi.core.data.ClipTemplate
import app.obsi.core.data.Highlight
import app.obsi.core.data.storeJson
import app.obsi.core.obsidian.ClipperImport
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.Clipper
import app.obsiread.data.PlaceGuard
import app.obsiread.data.Waiting
import app.obsiread.obsidian.NoteBuilder
import app.obsiread.ui.countOf
import app.obsiread.web.WebWords
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shipped templates, book notes without the whole book, links shared offline, counts. */
class ReadFixTest {
    private val shipped = ClipperImport.apply(File("src/main/assets/default_clipper_settings.json").readText(), AppSettings())

    private val book = Article(
        ArticleMeta("fixbook0001", "A Book", "Someone", words = 1000, doc = true, docExt = "epub"),
        highlights = listOf(Highlight("h1", 10.0, 12.0, "a line worth keeping", w0 = 10, w1 = 12)),
    )
    private val bareBook = book.copy(highlights = emptyList(), meta = book.meta.copy(id = "fixbook0002", description = "A short blurb."))
    private val web = Article(ArticleMeta("fixweb00001", "A Page", "Writer", url = "https://site.test/a", words = 300))

    // ---------- the templates a new install gets ----------

    @Test fun aFreshInstallGetsTheDefaultTemplate() {
        assertEquals("Default", shipped.templates.first().name)
        assertEquals(shipped.templates.first().id, shipped.selectedTemplateId)
        assertEquals("17706624967972mb648x4n", shipped.selectedTemplateId)
    }

    @Test fun noLeftoverPropertyTypes() {
        assertFalse(shipped.propertyTypes.containsKey("Tag"))
        assertFalse(shipped.propertyTypes.containsKey("Tags"))
        assertEquals("multitext", shipped.propertyTypes["tags"])
        assertFalse(File("src/main/assets/default_clipper_settings.json").readText().contains("\"stats\""))
    }

    @Test fun theDefaultTagSaysArticleOrBook() {
        val t = shipped.templates.first()
        assertTrue(NoteBuilder.build(t, web, "", shipped).markdown.contains("tags:\n  - \"obsiread/article\"\n"))
        assertTrue(NoteBuilder.build(t, book, "", shipped).markdown.contains("tags:\n  - \"obsiread/book\"\n"))
        assertEquals("book", NoteBuilder.variables(book, "", shipped)["kind"])
        assertEquals("article", NoteBuilder.variables(web, "", shipped)["kind"])
    }

    // ---------- a book's note is never the whole book ----------

    private fun template(content: String) = ClipTemplate(id = "t", name = "T", noteContentFormat = content, properties = emptyList())

    @Test fun aBookNoteNeverMakesTheBooksText() {
        var made = 0
        val text = { made++; "THE WHOLE BOOK" }
        for (behavior in listOf("replace-content", "keep-content")) {
            val s = AppSettings().copy(highlightBehavior = behavior)
            val note = NoteBuilder.build(template("{{content}}"), book, text, s)
            assertTrue(note.content, note.content.contains("a line worth keeping"))
            assertFalse(note.content.contains("THE WHOLE BOOK"))
            // Even when the text is there, {{content}} of a book is its highlights.
            assertFalse(NoteBuilder.build(template("{{content}}"), book, "THE WHOLE BOOK", s).content.contains("THE WHOLE BOOK"))
        }
        assertEquals(0, made)
    }

    @Test fun aBookWithNoHighlightsGetsItsDescription() {
        var made = 0
        val note = NoteBuilder.build(template("{{content}}"), bareBook, { made++; "THE WHOLE BOOK" }, AppSettings())
        assertEquals("A short blurb.", note.content)
        assertEquals(0, made)
    }

    @Test fun onlyATemplateThatAsksForTheArticleGetsIt() {
        var made = 0
        val text = { made++; "THE WHOLE BOOK" }
        assertTrue(NoteBuilder.build(template("{{article}}"), book, text, AppSettings()).content.contains("THE WHOLE BOOK"))
        assertTrue(NoteBuilder.build(template("{{fullContent}}"), book, text, AppSettings()).content.contains("THE WHOLE BOOK"))
        assertEquals(2, made)
        assertTrue(NoteBuilder.usesArticle(template("x {{article|safe_name}}")))
        assertFalse(NoteBuilder.usesArticle(template("{{content}} {{articles_read}}")))
    }

    @Test fun aWebPageMakesItsTextOnlyWhenTheNoteShowsIt() {
        var made = 0
        val text = { made++; "page text" }
        val replace = AppSettings().copy(highlightBehavior = "replace-content")
        // No highlights: {{content}} is the page.
        assertEquals("page text", NoteBuilder.build(template("{{content}}"), web, text, replace).content)
        assertEquals(1, made)
        // Highlights take the page's place: it is not made.
        val marked = web.copy(highlights = listOf(Highlight("w1", 1.0, 2.0, "marked words", w0 = 1, w1 = 2)))
        assertFalse(NoteBuilder.build(template("{{content}}"), marked, text, replace).content.contains("page text"))
        // A template with no content at all never needs it.
        NoteBuilder.build(template("{{title}}"), web, text, replace)
        assertEquals(1, made)
        // Keep content: the page stays, so it is made.
        assertTrue(NoteBuilder.needsArticle(template("{{content}}"), marked, AppSettings().copy(highlightBehavior = "keep-content")))
    }

    // ---------- a link shared with no internet ----------

    @Test fun aWaitingLinkStandsInTheLibrary() {
        val url = "https://www.site.test/some/long-page/?utm_source=x"
        val p = Waiting.placeholder(url, 1234L)
        assertTrue(Waiting.isWaiting(p))
        assertEquals(1234L, p.waitingSince)
        assertEquals(url, p.meta.url)
        assertEquals("site.test", p.meta.site)
        assertEquals("site.test/some/long-page", p.meta.title)
        // Its own id: reading the page is never taken for "already in your library".
        assertTrue(p.meta.id.startsWith(Waiting.PREFIX))
        assertNotEquals(Clipper.idFor(url), p.meta.id)
        // The same link shared twice is one stand-in.
        assertEquals(p.meta.id, Waiting.placeholder("https://site.test/some/long-page", 99L).meta.id)
        assertEquals(listOf(p), Waiting.waiting(listOf(web, p, book)))
        assertTrue(Waiting.titleFor("https://site.test/" + "x".repeat(200)).length <= 80)
    }

    @Test fun whatATryComesTo() {
        assertEquals(Waiting.Outcome.Read, Waiting.outcome(null))
        assertEquals(Waiting.Outcome.Wait, Waiting.outcome(WebWords.NoConnection(WebWords.OFFLINE)))
        assertEquals(Waiting.Outcome.Wait, Waiting.outcome(java.io.IOException("x", java.net.UnknownHostException("site.test"))))
        assertEquals(Waiting.Outcome.Failed, Waiting.outcome(java.io.IOException(WebWords.TOO_LONG)))
        val gave = Waiting.failed(Waiting.placeholder("https://site.test/a", 5L), "Could not read it by itself.")
        assertFalse(Waiting.isWaiting(gave))
        assertEquals("Could not read it by itself.", gave.meta.description)
    }

    @Test fun waitingIsKeptInTheLibraryFile() {
        val p = Waiting.placeholder("https://site.test/a", 77L)
        val back = storeJson.decodeFromString(Article.serializer(), storeJson.encodeToString(Article.serializer(), p))
        assertEquals(77L, back.waitingSince)
        // A library written before this reads as not waiting.
        val old = storeJson.decodeFromString(Article.serializer(), """{"meta":{"id":"x","title":"t","author":""}}""")
        assertEquals(0L, old.waitingSince)
    }

    // ---------- sync with three phones ----------

    @Test fun threeCopiesKeepEveryHighlight() {
        fun copy(id: String, played: Long) = web.copy(
            highlights = listOf(Highlight(id, 1.0, 2.0, "words $id", w0 = 1, w1 = 2)), markAt = mapOf(id to played), playedAt = played,
        )
        val a = copy("a", 1); val b = copy("b", 2); val c = copy("c", 3)
        // DeviceSync folds the copies oldest first: combine(newer, acc).
        val combine = { newer: Article, older: Article -> PlaceGuard.merge(older, newer) }
        val joined = combine(c, combine(b, a))
        assertEquals(setOf("a", "b", "c"), joined.highlights.map { it.id }.toSet())
        assertEquals(3L, joined.playedAt)
    }

    // ---------- counts ----------

    @Test fun countsSayOneOnlyForOne() {
        val was = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("1 book", countOf(1, "book"))
            assertEquals("0 books", countOf(0, "book"))
            assertEquals("1,204 books", countOf(1204, "book"))
            assertEquals("2 series", countOf(2, "series", "series"))
        } finally {
            Locale.setDefault(was)
        }
    }
}
