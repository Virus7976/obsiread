package app.obsiread

import app.obsi.core.data.Highlight
import app.obsi.core.export.ExportDoc
import app.obsi.core.export.ObsiFile
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.ReadExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files

class ReadExportTest {
    private val meta = ArticleMeta(
        id = "a1", title = "The Long Walk", author = "Ann Writer", url = "https://example.com/walk",
        site = "Example", published = "2024-05-01T10:00:00Z", words = 400,
    )
    private val html = "<article><h2>Start</h2><p>The road ran on into the hills for miles.</p>" +
        "<p>Nobody <b>knew</b> where it ended.</p><img src=\"https://example.com/p.jpg\" alt=\"Hills\"></article>"
    private val hl = Highlight(id = "h1", startSec = 3.0, endSec = 7.0, text = "ran on into the hills", note = "nice line", color = 2, w0 = 3, w1 = 7)
    private val article = Article(meta = meta, highlights = listOf(hl), tags = listOf("walking"), positionSec = 12.0)

    @Test fun kindsAndGroups() {
        assertEquals("article", ReadExport.kind(meta))
        assertEquals("book", ReadExport.kind(meta.copy(doc = true, docExt = "epub")))
        assertEquals("file", ReadExport.kind(meta.copy(doc = true, docExt = "pdf")))
        assertEquals("Book", ReadExport.groupName(meta.copy(doc = true, docExt = "pdf", inBooks = true)))
    }

    @Test fun publishedDates() {
        assertEquals(1714521600000L, ReadExport.publishedMillis("2024-05-01"))
        assertEquals(1714521600000L, ReadExport.publishedMillis("2024-05-01T10:00:00Z"))
        assertEquals(0L, ReadExport.publishedMillis("May 2024"))
        assertEquals(0L, ReadExport.publishedMillis("2024-13-40"))
    }

    @Test fun theDocumentHasTheTextAndTheHighlightMarkedInIt() {
        val doc = ReadExport.doc(article, html) { "12% in" }
        assertEquals("The Long Walk", doc.title)
        assertEquals("article", doc.kind)
        assertEquals("ObsiRead", doc.app)
        assertTrue(doc.blocks.any { it is ExportDoc.Block.Heading && it.text == "Start" })
        assertTrue(doc.blocks.any { it is ExportDoc.Block.Image })
        val para = doc.blocks.filterIsInstance<ExportDoc.Block.Para>().first { "road" in it.text }
        assertEquals(1, para.spans.size)
        assertEquals("ran on into the hills", para.text.substring(para.spans[0].start, para.spans[0].end))
        assertEquals("12% in", doc.highlights.single().place)
        assertTrue(doc.highlights.single().link.startsWith("obsiread://open?id=a1"))
        val md = doc.markdown()
        assertTrue(md, md.contains("==ran on into the hills=="))
        assertTrue(md, md.contains("type: \"article\""))
        assertTrue(md, md.contains("obsi: \"obsiread://open?id=a1"))
        assertTrue(md, md.contains("  - walking"))
        assertTrue(md, md.contains("nice line"))
    }

    @Test fun highlightsOnlyHasNoBody() {
        val doc = ReadExport.doc(article, null)
        assertTrue(doc.blocks.isEmpty())
        assertEquals(1, doc.highlights.size)
        assertFalse(doc.text().contains("Nobody"))
    }

    @Test fun anEmptyHighlightIsLeftOut() {
        val a = article.copy(highlights = listOf(hl, hl.copy(id = "h2", text = "", note = "")))
        assertEquals(1, ReadExport.doc(a, null).highlights.size)
    }

    @Test fun obsiFileRoundTrip() {
        val a = article.copy(meta = meta.copy(docPath = "/data/user/0/app.obsiread/files/docs/a1.pdf", shelf = "Mine"))
        val out = ByteArrayOutputStream()
        ObsiFile.write(out, ReadExport.obsiItem(a), listOf(ObsiFile.Asset.bytes(ReadExport.ARTICLE_ASSET, html.toByteArray())))
        val dir = Files.createTempDirectory("obsi").toFile()
        try {
            val pack = ObsiFile.read(ByteArrayInputStream(out.toByteArray()), dir)
            assertNotNull(pack)
            val item = pack!!.item
            assertEquals("obsiread", item.app)
            assertEquals("article", item.kind)
            assertEquals("a1", item.id)
            assertEquals(12, item.place?.word)
            assertEquals(listOf(hl), item.highlights)
            val back = ReadExport.metaOf(item)
            assertNotNull(back)
            assertEquals("The Long Walk", back!!.title)
            // Nothing that only makes sense on the sender's phone.
            assertEquals("", back.docPath)
            assertEquals("", back.shelf)
            assertEquals(html, pack.assets[ReadExport.ARTICLE_ASSET]!!.readText())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun noPlaceAtTheTop() {
        assertNull(ReadExport.obsiItem(article.copy(positionSec = 0.0)).place?.word)
    }

    @Test fun takingInAddsOnlyNewHighlights() {
        val incoming = ReadExport.obsiItem(article.copy(
            highlights = listOf(hl.copy(note = "changed there"), Highlight(id = "h9", startSec = 20.0, endSec = 22.0, text = "where it ended")),
            tags = listOf("Walking", "roads"),
        ))
        val gone = article.copy(marksGone = mapOf("h9" to 5L))
        val after = ReadExport.takeIn(gone, incoming, now = 100L)
        assertEquals(listOf("h1", "h9"), after.highlights.map { it.id })
        // Yours stays as it is.
        assertEquals("nice line", after.highlights.first().note)
        assertEquals(100L, after.markAt["h9"])
        assertFalse("h9" in after.marksGone)
        assertEquals(listOf("walking", "roads"), after.tags)
        assertEquals("Added 1 highlight.", ReadExport.saidAfter(article, after))
    }

    @Test fun takingInNothingNewChangesNothing() {
        assertSame(article, ReadExport.takeIn(article, ReadExport.obsiItem(article)))
        assertEquals("Already in your library.", ReadExport.saidAfter(article, article))
        assertEquals("Added, with 1 highlight.", ReadExport.saidAfter(null, article))
    }

    @Test fun localPictures() {
        assertNull(ReadExport.localFile("https://example.com/p.jpg"))
        assertEquals(File("/data/x/p.png"), ReadExport.localFile("/data/x/p.png"))
        val f = File.createTempFile("pic", ".png")
        try {
            f.writeBytes(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10))
            assertEquals(f.canonicalFile, ReadExport.localFile(f.toURI().toString())?.canonicalFile)
            assertEquals("image/png", ReadExport.pictureFromFile(f)?.mime)
            f.writeBytes("not a picture".toByteArray())
            assertNull(ReadExport.pictureFromFile(f))
        } finally {
            f.delete()
        }
    }

    @Test fun originalFiles() {
        val f = File.createTempFile("book", ".epub")
        try {
            val book = meta.copy(doc = true, docExt = "epub", title = "Dune: Part 1")
            assertTrue(ReadExport.hasOriginal(book, f))
            assertFalse(ReadExport.hasOriginal(meta, f))
            assertFalse(ReadExport.hasOriginal(book, null))
            assertEquals("Dune Part 1.epub", ReadExport.fileAssetName(book, f))
        } finally {
            f.delete()
        }
    }
}
