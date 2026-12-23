package app.obsiread

import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.ReadingFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingFlowTest {
    private val day = 24 * 3_600_000L
    private val now = 1_800_000_000_000L

    private fun art(id: String, words: Int = 1000, done: Boolean = false, pos: Double = 0.0, played: Long = 0L, added: Long = 0L, book: Boolean = false) =
        Article(
            meta = ArticleMeta(id = id, title = id, author = "", words = words, doc = book, docExt = if (book) "epub" else ""),
            positionSec = pos, playedAt = played, addedAt = added, doneAt = if (done) 1L else 0L,
        )

    @Test fun underADayAwaySaysNothing() {
        assertNull(ReadingFlow.awayLabel(now - 3_600_000L, now))
        assertNull(ReadingFlow.awayLabel(0L, now))
        assertNull(ReadingFlow.awayLabel(now + day, now))
    }

    @Test fun awaySaysHowLongPlainly() {
        assertEquals("yesterday", ReadingFlow.awayLabel(now - day - 1, now))
        assertEquals("3 days ago", ReadingFlow.awayLabel(now - 3 * day, now))
        assertEquals("2 weeks ago", ReadingFlow.awayLabel(now - 15 * day, now))
        assertEquals("4 months ago", ReadingFlow.awayLabel(now - 125 * day, now))
        assertEquals("3 years ago", ReadingFlow.awayLabel(now - 3 * 366 * day, now))
    }

    @Test fun recapStartsAtTheParagraphBefore() {
        val first = "a".repeat(400)
        val second = "b".repeat(500)
        val text = "$first\n$second\nccc"
        val place = text.indexOf("ccc")
        // 700 back lands in the first paragraph: the recap starts at its start.
        assertEquals(0, ReadingFlow.recapChar(text, place))
        // A short way back lands in the second paragraph.
        assertEquals(first.length + 1, ReadingFlow.recapChar(text, place, back = 200))
    }

    @Test fun recapInOneHugeParagraphStartsAtASentence() {
        val text = ("One sentence here. ".repeat(200))
        val place = text.length - 10
        val c = ReadingFlow.recapChar(text, place)
        assertTrue(c > 0 && c < place)
        assertEquals("One", text.substring(c, c + 3))
    }

    @Test fun recapNearTheTopIsTheTop() {
        assertEquals(0, ReadingFlow.recapChar("short text", 5))
        assertEquals(0, ReadingFlow.recapChar("", 5))
    }

    @Test fun chapterStepsForwardAndBack() {
        val heads = listOf(0, 500, 1200)
        assertEquals(500, ReadingFlow.chapterStep(heads, 10, forward = true))
        assertNull(ReadingFlow.chapterStep(heads, 1300, forward = true))
        // Deep in a chapter, back goes to its start first.
        assertEquals(500, ReadingFlow.chapterStep(heads, 800, forward = false))
        // At its start, back goes to the chapter before.
        assertEquals(0, ReadingFlow.chapterStep(heads, 510, forward = false))
        assertNull(ReadingFlow.chapterStep(emptyList(), 10, forward = true))
    }

    @Test fun nextIsUpNextFirst() {
        val list = listOf(art("cur"), art("a", added = now), art("q"))
        assertEquals("q", ReadingFlow.nextUp(list, listOf("cur", "q"), "cur"))
    }

    @Test fun nextSkipsDoneAndPrivateInUpNext() {
        val list = listOf(art("cur"), art("q1", done = true), art("q2"), art("q3"))
        assertEquals("q3", ReadingFlow.nextUp(list, listOf("q1", "q2", "q3"), "cur") { it.meta.id == "q2" })
    }

    @Test fun thenOneYouStartedThenTheNewest() {
        val started = art("s", pos = 300.0, played = now - day)
        val newer = art("n", added = now)
        assertEquals("s", ReadingFlow.nextUp(listOf(art("cur"), started, newer), emptyList(), "cur"))
        assertEquals("n", ReadingFlow.nextUp(listOf(art("cur"), newer, art("o", added = now - day)), emptyList(), "cur"))
    }

    @Test fun aBookLeadsToABookAndNothingLeadsToNull() {
        val list = listOf(art("cur", book = true), art("article", added = now), art("book", added = now - day, book = true))
        assertEquals("book", ReadingFlow.nextUp(list, emptyList(), "cur"))
        assertNull(ReadingFlow.nextUp(listOf(art("cur"), art("d", done = true)), emptyList(), "cur"))
    }

    @Test fun smartListsByLengthAndAge() {
        assertTrue(ReadingFlow.isQuick(art("q", words = 900)))
        assertFalse(ReadingFlow.isQuick(art("q", words = 900, done = true)))
        assertFalse(ReadingFlow.isQuick(art("unknown", words = 0)))
        assertTrue(ReadingFlow.isLong(art("l", words = 6000)))
        assertFalse(ReadingFlow.isLong(art("m", words = 3000)))
        assertTrue(ReadingFlow.isForgotten(art("f", added = now - 40 * day), now))
        assertFalse(ReadingFlow.isForgotten(art("f", added = now - 40 * day, played = now - day), now))
        assertFalse(ReadingFlow.isForgotten(art("never", added = 0L), now))
    }

    @Test fun theEndIsTheLastScreen() {
        assertTrue(ReadingFlow.atEnd(0.99f))
        assertFalse(ReadingFlow.atEnd(0.9f))
    }
}
