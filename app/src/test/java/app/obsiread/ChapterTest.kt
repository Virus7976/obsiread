package app.obsiread

import app.obsi.core.data.AppSettings
import app.obsi.core.data.ClipTemplate
import app.obsi.core.data.Highlight
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.obsidian.NoteBuilder
import app.obsiread.obsidian.Updater
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A book's quote names its chapter on its link, the way Readest does, so Clips can show it. */
class ChapterTest {
    private val html = "<h2>Chapter 1</h2><p>one two three four five</p><h2>Chapter 2</h2><p>six seven eight nine ten</p>"
    // Words: "Chapter 1" is 0-1, one..five 2-6, "Chapter 2" 7-8, six..ten 9-13.
    private val inTwo = Highlight("h2", 10.0, 11.0, "seven eight", w0 = 10, w1 = 11)
    private fun book(doc: Boolean = true, hs: List<Highlight> = listOf(inTwo)) =
        Article(ArticleMeta("book0000001", "A Book", "Someone", words = 14, doc = doc), highlights = hs)

    init { NoteBuilder.bodyOf = { html } }
    @After fun reset() { NoteBuilder.bodyOf = { null } }

    @Test fun aBookQuoteNamesItsChapter() {
        val line = NoteBuilder.highlightEntry(book(), inTwo, AppSettings())
        assertTrue(line, line.contains("[Chapter 2 ↗]("))
    }

    @Test fun aPictureAloneStandsWhereTheWordsGo() {
        val pic = Highlight("p1", 10.0, 11.0, "Picture", w0 = 10, w1 = 10, pictures = listOf("file:///pics/a%20b.png"), picture = true, note = "my note")
        val line = NoteBuilder.highlightEntry(book(hs = listOf(pic)), pic, AppSettings())
        assertTrue(line, line.startsWith("> ![](file:///pics/a%20b.png) [Chapter 2 ↗]("))
        assertTrue(line, line.endsWith("my note\n\n^hl-p1"))
        assertTrue(line, !line.contains("Picture"))
    }

    @Test fun aWebArticleKeepsTheBareArrow() {
        val a = book(doc = false).let { it.copy(meta = it.meta.copy(id = "web00000001")) }
        val line = NoteBuilder.highlightEntry(a, inTwo, AppSettings())
        assertTrue(line, line.contains("[↗]("))
    }

    @Test fun anOldNoteGetsItsChapterOnceAndKeepsEverythingElse() {
        val b = book().let { it.copy(meta = it.meta.copy(id = "book0000002")) }
        val plain = NoteBuilder.highlightEntry(b, inTwo, AppSettings(), withChapter = false)
        // Written before chapters and before ids: the quote line alone.
        val old = "---\ntitle: x\n---\n\nmy own words\n\n${plain.substringBefore("\n\n^hl-")}\n"
        val t = ClipTemplate(id = "t", name = "T", properties = emptyList())
        val built = NoteBuilder.build(t, b, "", AppSettings())
        val m = Updater.merge(old, built, b, AppSettings())
        assertTrue(m.changed)
        assertTrue(m.text, m.text.contains("[Chapter 2 ↗]("))
        assertTrue(m.text.contains("my own words"))
        assertEquals(1, Regex("seven eight").findAll(m.text).count())
        // Run again: nothing more to do.
        assertTrue(!Updater.merge(m.text, built, b, AppSettings()).changed)
    }
}
