package app.obsiread

import app.obsi.core.data.AppSettings
import app.obsi.core.data.Highlight
import app.obsi.core.data.TemplateProperty
import app.obsi.core.data.VocabWord
import app.obsi.core.obsidian.BuiltProperty
import app.obsi.core.obsidian.ClipperImport
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.obsidian.NoteBuilder
import app.obsiread.obsidian.Updater
import java.io.File
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Notes in people's vaults are updated in place, so a note built for an article or a book must come out
 * exactly as the app wrote it before the note code moved into core. The golden files were made by the old
 * app code. Its ids are its own: NoteBuilder keeps comment links and chapters by id across tests.
 * GOLDEN_WRITE=1 writes them again (only after a change to the note format is meant).
 */
class NoteGoldenTest {
    // The templates the golden notes were made with (the app's own until 0.80). The shipped defaults can change
    // (DefaultTemplateTest checks them) without every golden note changing with them.
    private val base = ClipperImport.apply(File("src/test/resources/golden/clipper-settings-0.80.json").readText(), AppSettings())
    private val now = ZonedDateTime.of(2026, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC)

    private val webHtml = "<p>genetics and poverty is a big topic</p><comment url=\"https://www.reddit.com/r/x/comments/1/c/abc\"><cbody>a brand new thought from a comment</cbody></comment>"
    private val bookHtml = "<h2>Chapter 1</h2><p>one two three four five</p><img src=\"https://x.test/p.png\"><p>after the picture</p><h2>Chapter 2</h2><p>six seven eight nine ten</p>"

    private val marks = listOf(
        Highlight("b", 11.0, 12.0, "a brand new\nthought from a comment", note = "my own\nnote", color = 2, tags = listOf("idea", "big-one")),
        Highlight("a", 0.0, 1.0, "genetics and poverty", color = 1),
        Highlight("c", 3.0, 3.0, "", note = "a note on its own", tags = listOf("song")),
        Highlight("d", 4.0, 8.0, "look at this chart", pictures = listOf("https://x.test/a b.png")),
        Highlight("e", 13.0, 14.0, "the context one", about = "Said right after\nthe break."),
    )
    private val web = Article(
        ArticleMeta("gweb0000001", "Eugenics \"debate\"", "Destiny", "First line.\nSecond line.", "2021-06-04", url = "https://site.test/a-b?x=1#top", site = "Site", image = "https://site.test/i.png", words = 1234, lang = "en"),
        highlights = marks, tags = listOf("history", "talk"), category = "Debate",
    )
    private val book = Article(
        ArticleMeta("gbook000001", "A Book", "Someone", words = 16, doc = true, docExt = "epub"),
        highlights = listOf(
            Highlight("h2", 12.0, 13.0, "seven eight", w0 = 12, w1 = 13, note = "chapter two note"),
            Highlight("h1", 3.0, 9.0, "two three four five after the", w0 = 3, w1 = 9),
            Highlight("p1", 12.0, 12.0, "Picture", w0 = 12, w1 = 12, pictures = listOf("file:///pics/a%20b.png"), picture = true, note = "my note"),
            Highlight("n1", 2.0, 2.0, "", note = "just a note"),
        ),
    )
    private val articleMd = "# Heading\n\nSome article text."

    init {
        NoteBuilder.vocab = { listOf(VocabWord("eugenics", context = "the eugenics\ndebate", sourceId = "gweb0000001", meaning = "a bad idea", addedAt = 5L), VocabWord("other", sourceId = "zzz", addedAt = 6L)) }
        NoteBuilder.bodyOf = { id -> if (id == "gweb0000001") webHtml else if (id == "gbook000001") bookHtml else null }
    }
    @After fun reset() { NoteBuilder.vocab = { emptyList() }; NoteBuilder.bodyOf = { null } }

    private fun mask(s: String): String = s
        .replace(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}[^\\s\"]*"), "NOW")
        .replace(java.time.LocalDate.now().toString(), "TODAY")

    private fun check(name: String, actual: String) {
        val f = File("src/test/resources/golden/$name.txt")
        if (System.getenv("GOLDEN_WRITE") == "1") { f.parentFile.mkdirs(); f.writeText(actual) }
        assertEquals(name, f.readText(Charsets.UTF_8).replace("\r\n", "\n"), actual)
    }

    private val arrow = base.copy(highlightFormat = "> {text} [↗]({link})")
    private val timed = base.copy(highlightFormat = "> {text}\n> [{time}]({link})", highlightSyntax = "plain", contextInNote = "text", highlightBehavior = "keep-content")

    @Test fun builtNotes() {
        val out = StringBuilder()
        for ((sn, s) in listOf("arrow" to arrow, "timed" to timed)) for (t in s.templates) for ((kind, a) in listOf("web" to web, "book" to book)) {
            out.append("=== ").append(kind).append(' ').append(sn).append(' ').append(t.name).append('\n')
            out.append(mask(NoteBuilder.build(t, a, articleMd, s).markdown)).append("\n\n")
            val b = NoteBuilder.build(t, a, articleMd, s, mapOf(t.properties.first().id to "Over"), "My name", "/A/B/", "V2")
            out.append("--- override: ").append(b.vault).append(" | ").append(b.path).append('\n').append(mask(b.markdown)).append("\n\n")
        }
        check("article-notes", out.toString())
    }

    @Test fun variables() {
        check("article-variables", NoteBuilder.variables(web, articleMd, arrow, now).entries.joinToString("\n") { "${it.key} = ${it.value}" })
        check("book-variables", NoteBuilder.variables(book, "", arrow, now).entries.joinToString("\n") { "${it.key} = ${it.value}" })
    }

    @Test fun mergeIntoAnOldNote() {
        val note = NoteBuilder.build(arrow.templates.first(), web, articleMd, arrow)
        val old = "---\ntitle: \"Old\"\ntags:\n  - history\n---\n\nMy own words.\n\n> ==\uD83D\uDFE1genetics and poverty==\n\n## Vocabulary\n\n- **old**\n"
        val m = Updater.merge(old, note, web, arrow, replace = setOf(note.properties.first().property.id))
        check("article-merge", mask(m.text) + "\n#" + m.addedHighlights + "/" + m.addedProps)
        assertEquals(false, Updater.merge(m.text, note, web, arrow).changed)

        // A book note written before chapters were named: the quote's line gets its chapter.
        val bnote = NoteBuilder.build(arrow.templates.first(), book, "", arrow)
        val plain = NoteBuilder.highlightEntry(book, book.highlights[0], arrow, withChapter = false)
        val bold = "---\ntitle: x\n---\n\nmine\n\n$plain\n"
        val bm = Updater.merge(bold, bnote, book, arrow)
        check("book-merge", mask(bm.text) + "\n#" + bm.addedHighlights + "/" + bm.addedProps)
        // A picture alone is found in the note by its picture, so a second update adds nothing (it was added every time).
        assertEquals(false, Updater.merge(bm.text, bnote, book, arrow).changed)
    }

    @Test fun yaml() {
        val ps = listOf(
            "multitext" to "a, \"b c\", #d", "multitext" to "", "date" to "2024-03-09T10:00:00Z", "date" to "", "datetime" to "2024-03-09 10:11",
            "number" to "12.5", "number" to "x", "checkbox" to "yes", "checkbox" to "no", "text" to "say \"hi\"\nthere \\ ok", "text" to "",
        )
        val out = ps.mapIndexed { i, (t, v) -> NoteBuilder.yaml(BuiltProperty(TemplateProperty("p$i", if (i == 0) "weird: key" else "key $i", "", t), t, v)) }
        check("yaml", out.joinToString("") + listOf("true", "2024-01-02", "2024-01-02T10:00:00", "-3.5", "words").joinToString(",") { NoteBuilder.inferType(it) })
    }

    @Test fun quoteLinks() {
        check("quote-links", listOf(
            NoteBuilder.quoteLink("https://site.test/a#x", "one two, three-four"),
            NoteBuilder.quoteLink("https://site.test/a", "one two three four five six seven eight nine ten"),
            NoteBuilder.quoteLink("", "x"),
        ).joinToString("\n"))
    }
}
