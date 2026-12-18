package app.obsiread

import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.BookAuthors
import app.obsiread.data.FolderKeys
import app.obsiread.data.FolderScan
import app.obsiread.data.Shelves
import app.obsiread.doc.Docs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFormatsTest {
    // ---------- RTF ----------

    @Test fun rtfAccentsAndQuotesComeOutOnce() {
        // Word writes a Unicode letter and then a one-byte fallback for older readers: only one may show.
        val src = """{\rtf1\ansi\ansicpg1252\uc1 {\fonttbl{\f0 Times New Roman;}}{\colortbl;\red0\green0\blue0;}""" +
            "\\pard Caf\\u233\\'e9 and it\\u8217\\'92s \\'93quoted\\'94.\\par Second line\\line same para.}"
        assertEquals("Café and it’s “quoted”.\nSecond line\nsame para.", Docs.rtf(src))
    }

    @Test fun rtfHiddenGroupsLeaveNoText() {
        val src = """{\rtf1{\*\generator Riched20;}{\*\listtable{\list{\listlevel{\leveltext\'02\'00.;}}}}{\info{\title Secret}}Visible \{text\}.\par}"""
        assertEquals("Visible {text}.", Docs.rtf(src))
    }

    @Test fun rtfUnicodeWithoutFallback() {
        assertEquals("a—b", Docs.rtf("{\\rtf1\\uc0 a\\u8212 b}"))
        assertEquals("x–y", Docs.rtf("""{\rtf1 x\endash y}"""))
    }

    // ---------- book types ----------

    @Test fun bookNames() {
        assertTrue(Docs.isBookName("Dune.epub"))
        assertTrue(Docs.isBookName("Notes.PDF"))
        assertTrue(Docs.isBookName("Война.fb2.zip"))
        assertTrue(Docs.isBookName("Issue 1.cbz"))
        assertFalse(Docs.isBookName("cover.jpg"))
        assertFalse(Docs.isBookName("metadata.opf"))
        assertTrue("fb2" in Docs.known && "mhtml" in Docs.known && "cbz" in Docs.known)
    }

    @Test fun anyFileAddedAsABookIsABook() {
        val pdf = ArticleMeta(id = "a", title = "t", author = "", doc = true, docExt = "pdf")
        assertFalse(pdf.isBook)
        assertTrue(pdf.copy(inBooks = true).isBook)
        assertTrue(pdf.copy(docExt = "epub").isBook)
        // Edits kept on a new reading keep it in Books too.
        val edited = pdf.copy(inBooks = true, edited = true, title = "Mine")
        assertTrue(pdf.copy(words = 9).keepEdits(edited).isBook)
    }

    // ---------- folders ----------

    @Test fun foldersMoveWithWhatIsInThem() {
        assertEquals("Sci-Fi", Shelves.moved("Fantasy", "Fantasy", "Sci-Fi"))
        assertEquals("Sci-Fi/Tolkien", Shelves.moved("Fantasy/Tolkien", "Fantasy", "Sci-Fi"))
        assertEquals("Old/Fantasy/Tolkien", Shelves.moved("Fantasy/Tolkien", "Fantasy", "Old/Fantasy"))
        // Removing a folder: its books and folders move up a level.
        assertEquals("Tolkien", Shelves.moved("Fantasy/Tolkien", "Fantasy", ""))
        assertEquals("", Shelves.moved("Fantasy", "Fantasy", ""))
        assertNull(Shelves.moved("Fantasy2", "Fantasy", "X"))
        assertNull(Shelves.moved("Other", "Fantasy", "X"))
        assertEquals("A", Shelves.parent("A/B"))
        assertEquals(listOf("A", "A/B", "c"), Shelves.all(listOf("A/B", "c", "", "A")))
    }

    @Test fun authorsSplitAndSort() {
        assertEquals(listOf("Stephen King", "Owen King"), BookAuthors.split("Stephen King, Owen King"))
        assertEquals(listOf("Tolkien, J. R. R."), BookAuthors.split("Tolkien, J. R. R."))
        assertEquals(listOf("Ann Lee", "Bo Chan"), BookAuthors.split("Ann Lee & Bo Chan"))
        assertEquals(emptyList<String>(), BookAuthors.split("  "))
        // Two authors with one last name stay two.
        val sorted = listOf("Stephen King", "Owen King", "Ann Austen").sortedWith(BookAuthors.order)
        assertEquals(listOf("Ann Austen", "Owen King", "Stephen King"), sorted)
        assertEquals(2, java.util.TreeMap<String, Int>(BookAuthors.order).apply { put("Stephen King", 1); put("Owen King", 2) }.size)
    }

    @Test fun folderKeysSeeAChangedFile() {
        val k1 = FolderKeys.key("tree", "content://x/doc/1", 100)
        val k2 = FolderKeys.key("tree", "content://x/doc/1", 120)
        assertEquals(FolderKeys.base(k1), FolderKeys.base(k2))
        assertEquals("tree|content://x/doc/1", FolderKeys.base(k1))
        assertTrue(FolderScan(updated = 1).said().contains("again"))
        assertFalse(FolderScan(updated = 1).quiet)
    }

    @Suppress("unused")
    private fun article(meta: ArticleMeta) = Article(meta = meta)
}
