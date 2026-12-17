package app.obsiread

import app.obsi.core.data.Highlight
import app.obsi.core.data.Highlights
import app.obsi.core.data.Word
import app.obsiread.data.DocStore
import app.obsiread.data.FolderScan
import app.obsiread.data.Reread
import app.obsi.core.doc.DocHtml
import app.obsiread.ui.DocWords
import app.obsiread.web.WebWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FixesTest {
    // ---------- web links that end in .html are pages, not files ----------

    @Test fun aNewsPageIsNotDownloadedAsAFile() {
        assertFalse(DocStore.isWebDoc("html"))
        assertFalse(DocStore.isWebDoc("htm"))
        assertFalse(DocStore.isWebDoc("xhtml"))
        assertFalse(DocStore.isWebDoc("js"))
        assertFalse(DocStore.isWebDoc("xml"))
    }

    @Test fun realDocumentsAreStillDownloaded() {
        for (e in listOf("pdf", "epub", "docx", "txt", "md")) assertTrue(e, DocStore.isWebDoc(e))
        assertFalse(DocStore.isWebDoc(""))
    }

    @Test fun aSavedWebPageKeepsItsArticleAndDropsTheRest() {
        val html = "<html><head><script>var x=1</script></head><body><nav>Menu</nav><article><h1>Title</h1><p>Real words here.</p></article><footer>Foot</footer></body></html>"
        val body = DocHtml.webPage(html)!!
        assertTrue(body.contains("Real words here."))
        assertFalse(body.contains("Menu"))
        assertFalse(body.contains("var x"))
        assertFalse(body.contains("Foot"))
    }

    @Test fun anEmptyWebPageHasNoText() {
        assertNull(DocHtml.webPage("<html><body><script>only()</script></body></html>"))
    }

    // ---------- the same file always gets the same id ----------

    @Test fun theSameFileGetsTheSameId() {
        val head = "PK some bytes".toByteArray()
        assertEquals(DocStore.contentId("Book.epub", 100, head), DocStore.contentId("Book.epub", 100, head.copyOf()))
        assertEquals(DocStore.contentId("Book.epub", 100, head), DocStore.contentId(" book.EPUB ", 100, head))
    }

    @Test fun anotherFileGetsAnotherId() {
        val head = "PK some bytes".toByteArray()
        val id = DocStore.contentId("Book.epub", 100, head)
        assertNotEquals(id, DocStore.contentId("Book.epub", 101, head))
        assertNotEquals(id, DocStore.contentId("Other.epub", 100, head))
        assertNotEquals(id, DocStore.contentId("Book.epub", 100, "PK other bytes".toByteArray()))
    }

    @Test fun theIdFromAFileReadsItsFirstBytes() {
        val f = java.io.File.createTempFile("obsi", ".epub")
        try {
            f.writeBytes(ByteArray(200_000) { (it % 251).toByte() })
            val a = DocStore.contentId("x", f)
            assertEquals(DocStore.contentId("x", f.length(), f.readBytes().copyOf(64 * 1024)), a)
        } finally { f.delete() }
    }

    // ---------- reading a page again moves highlights to their words ----------

    private fun h(id: String, text: String, w0: Int, w1: Int) = Highlight(id = id, startSec = w0.toDouble(), endSec = (w1 + 1).toDouble(), text = text, w0 = w0, w1 = w1)

    @Test fun aHighlightMovesWithItsWords() {
        val before = listOf(h("a", "soft light", 2, 3))
        val after = "a new line came first and then soft light fell".split(' ')
        val moved = Highlights.reanchor(before, after)
        val out = Reread.moveHighlights(before, moved) { it.toDouble() }
        assertEquals(7, out.single().w0)
        assertEquals(8, out.single().w1)
        assertEquals(7.0, out.single().startSec, 0.0)
        assertEquals(9.0, out.single().endSec, 0.0)
    }

    @Test fun aHighlightChangedMeanwhileIsLeftAlone() {
        val before = listOf(h("a", "soft light", 2, 3))
        val moved = Highlights.reanchor(before, "x y z soft light".split(' '))
        val now = listOf(h("a", "something else", 2, 3))
        assertSame(now[0], Reread.moveHighlights(now, moved) { it.toDouble() }.single())
    }

    @Test fun nothingMovedKeepsTheList() {
        val now = listOf(h("a", "soft light", 0, 1))
        assertSame(now, Reread.moveHighlights(now, null) { it.toDouble() })
    }

    // ---------- what a folder check says ----------

    @Test fun booksAlreadyHereAreToldApart() {
        assertEquals("Added 2 books. 1 was already in your library.", FolderScan(added = 2, already = 1).said())
        assertEquals("No new books.", FolderScan().said())
        assertTrue(FolderScan().quiet)
        assertEquals("No new books. 1 could not be read: bad.epub.", FolderScan(failed = listOf("bad.epub")).said())
    }

    @Test fun scansAddUp() {
        val s = FolderScan(1, 0, listOf("a")) + FolderScan(2, 3, listOf("b"), unreadFolders = 1)
        assertEquals(FolderScan(3, 3, listOf("a", "b"), 1), s)
        assertFalse(s.quiet)
    }

    // ---------- browser errors in plain words ----------

    @Test fun browserErrorsNeverShowTheirCode() {
        for (d in listOf("net::ERR_NAME_NOT_RESOLVED", "net::ERR_TIMED_OUT", "net::ERR_CONNECTION_REFUSED", "net::ERR_CERT_DATE_INVALID", "net::ERR_SOMETHING_NEW", null)) {
            val m = WebWords.net(d).message.orEmpty()
            assertFalse(m, m.contains("ERR_") || m.contains("net::"))
            assertTrue(m, m.first().isUpperCase() && m.endsWith("."))
        }
    }

    @Test fun offlineIsKnown() {
        assertTrue(WebWords.offline(WebWords.net("net::ERR_INTERNET_DISCONNECTED")))
        assertTrue(WebWords.offline(java.io.IOException("x", java.net.UnknownHostException())))
        assertFalse(WebWords.offline(WebWords.net("net::ERR_TIMED_OUT")))
        assertEquals(WebWords.TOO_LONG, WebWords.net("net::ERR_CONNECTION_TIMED_OUT").message)
    }

    // ---------- speed reading cuts words only when asked ----------

    @Test fun speedReadingWordsComeFromTheText() {
        val text = "One two  three"
        val words = listOf(Word(0.0, 0, 3), Word(1.0, 4, 7), Word(2.0, 9, 14))
        val list = DocWords(text, words)
        assertEquals(3, list.size)
        assertEquals("two", list[1])
        assertEquals(listOf("One", "two", "three"), list.toList())
    }
}
