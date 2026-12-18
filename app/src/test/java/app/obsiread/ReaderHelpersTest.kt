package app.obsiread

import app.obsi.core.data.Bookmark
import app.obsi.core.data.Para
import app.obsi.core.data.Styled
import app.obsi.core.data.TranscriptDoc
import app.obsi.core.data.Word
import app.obsi.core.ui.Heading
import app.obsiread.ui.bookmarkHere
import app.obsiread.ui.chapterLeft
import app.obsiread.ui.footnoteAt
import app.obsiread.ui.foundLines
import app.obsiread.ui.pickLink
import app.obsiread.ui.quoteText
import app.obsiread.ui.readingWpm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderHelpersTest {
    @Test fun aFootnoteMarkGluedToAWordIsFound() {
        // "sulcus.20": the word runs 0..9, the link covers only "20" (7..8).
        val note = Styled(7..8, "link", "book:#fn20")
        assertEquals(note, pickLink(listOf(note), 0, 9, tap = 2))
        // Two links in one word: the one under the finger wins.
        val other = Styled(0..5, "link", "https://example.com")
        assertEquals(note, pickLink(listOf(other, note), 0, 9, tap = 8))
        assertEquals(other, pickLink(listOf(other, note), 0, 9, tap = 3))
        // A link in the next word is not this word's.
        assertNull(pickLink(listOf(Styled(10..12, "link", "x")), 0, 9, tap = 2))
    }

    private fun doc(vararg paras: String): TranscriptDoc {
        val sb = StringBuilder()
        val words = ArrayList<Word>()
        val ps = ArrayList<Para>()
        for (p in paras) {
            val start = sb.length
            val first = words.size
            for (w in p.split(' ')) {
                if (sb.length > start) sb.append(' ')
                words += Word(words.size.toDouble(), sb.length, sb.length + w.length)
                sb.append(w)
            }
            ps += Para(start, sb.length, 0.0, first, words.size - 1)
            sb.append('\n')
        }
        return TranscriptDoc(sb.toString(), words, ps, emptyList(), emptyList())
    }

    @Test fun aFarFootnoteShowsOverThePage() {
        val body = List(400) { "word" }.joinToString(" ")
        val d = doc(body, "Notes", "20.", "A long note about the sulcus.")
        val noteWord = d.paras[2].firstWord
        val n = footnoteAt(d, listOf(Heading("Notes", 2, d.paras[1].firstWord)), noteWord, 5)
        assertEquals("20. A long note about the sulcus.", n?.text)
        assertEquals(noteWord, n?.word)
    }

    @Test fun aHeadingOrANearbyPlaceIsGoneTo() {
        val body = List(400) { "word" }.joinToString(" ")
        val d = doc(body, "Chapter Two", "Text")
        val heads = listOf(Heading("Chapter Two", 1, d.paras[1].firstWord))
        assertNull(footnoteAt(d, heads, d.paras[1].firstWord, 5))
        assertNull(footnoteAt(d, emptyList(), 200, 100))
    }

    @Test fun aQuoteSaysWhereItIsFrom() {
        assertEquals("“To be.”\n\nHamlet, Shakespeare", quoteText(" To be. ", "Hamlet", "Shakespeare", ""))
        assertEquals("“Hi”\n\nA page\nhttps://a.b/c", quoteText("Hi", "A page", "", "https://a.b/c"))
    }

    @Test fun yourOwnSpeedOnceThereIsEnough() {
        assertEquals(230, readingWpm(5 * 60_000L, 3000))
        assertEquals(300, readingWpm(20 * 60_000L, 6000))
        // A jump to the middle of a book is not reading 9,000 words a minute.
        assertEquals(230, readingWpm(20 * 60_000L, 180_000))
    }

    @Test fun longTimesReadInHours() {
        val heads = listOf(Heading("One", 1, 0), Heading("Two", 1, 100_000), Heading("Three", 1, 200_000))
        assertEquals("7 h 15 min left in chapter", chapterLeft(heads, 0, 0, 300_000))
        assertEquals("5 h 34 min left in chapter", chapterLeft(heads, 0, 0, 300_000, wpm = 300))
    }

    @Test fun matchesListedWithTheirWords() {
        val text = "In the beginning God created the heaven and the earth."
        val at = text.indexOf("God")
        val lines = foundLines(text, listOf(at), 3, listOf(Heading("Genesis", 1, 0)), { 0 }, room = 10)
        assertEquals(1, lines.size)
        assertEquals("God", lines[0].match)
        assertEquals("Genesis", lines[0].chapter)
        assertTrue(lines[0].before.endsWith("beginning "))
        assertTrue(lines[0].after.startsWith(" created"))
    }

    @Test fun theBookmarkHereIsTheSameEverywhere() {
        val marks = listOf(Bookmark(word = 120, label = "x"))
        assertEquals(marks[0], bookmarkHere(marks, 100, 130))
        assertNull(bookmarkHere(marks, 300, 330))
        assertNull(bookmarkHere(marks, -1, -1))
    }
}
