package app.obsiread

import app.obsi.core.data.AppSettings
import app.obsi.core.data.Highlight
import app.obsiread.data.Again
import app.obsiread.data.BookLook
import app.obsiread.data.ChapterEnd
import app.obsiread.ui.isNoteMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightRoundThreeTest {
    private val day = 86_400_000L
    private val now = 1_800_000_000_000L
    private fun h(id: String, w0: Int, text: String = "A sentence long enough to read again later.", at: Long = now - 30 * day, picture: Boolean = false) =
        Highlight(id, w0.toDouble(), w0 + 1.0, text, w0 = w0, w1 = w0 + 3, createdAt = at, picture = picture)

    // ---------- Again: old highlights a few a day ----------

    @Test fun onlyOldWordyHighlightsAreCandidates() {
        val got = Again.candidates(
            listOf("book" to listOf(h("old", 1), h("new", 2, at = now - 2 * day), h("short", 3, text = "Too short"), h("pic", 4, picture = true), h("undated", 5, at = 0L))),
            now,
        )
        assertEquals(listOf("old"), got.map { it.highlight.id })
    }

    @Test fun skipLeavesOutTheOnesReviewHas() {
        val got = Again.candidates(listOf("b" to listOf(h("a", 1), h("b", 2))), now) { it.id == "a" }
        assertEquals(listOf("b"), got.map { it.highlight.id })
    }

    @Test fun aFewADayInAnOrderThatHoldsAllDay() {
        val cands = Again.candidates(listOf("b" to (1..10).map { h("h$it", it) }), now)
        val first = Again.today(cands, Again.State(), now)
        assertEquals(Again.PER_DAY, first.size)
        assertEquals(first, Again.today(cands, Again.State(), now + 60_000))
        // Other days bring other ones.
        assertTrue((1..5).any { Again.today(cands, Again.State(), now + it * day) != first })
    }

    @Test fun answeringTakesItOutAndCountsForToday() {
        val cands = Again.candidates(listOf("b" to (1..10).map { h("h$it", it) }), now)
        var s = Again.State()
        val d = Again.dayOf(now)
        repeat(Again.PER_DAY) {
            val p = Again.today(cands, s, now, day = d).first()
            s = Again.answered(s, p.highlight.id, gotIt = true, now = now, day = d)
        }
        assertTrue(Again.today(cands, s, now, day = d).isEmpty())
        // The next day there are new ones, and not the ones just answered.
        val next = Again.today(cands, s, now + day, day = d + 1)
        assertEquals(Again.PER_DAY, next.size)
        assertTrue(next.none { it.highlight.id in s.answered })
    }

    @Test fun gotItWaitsLongerEachTimeFuzzyComesBackSoon() {
        val a = Again.answer(null, gotIt = true, now = now)
        assertEquals(Again.FIRST_DAYS, a.days)
        val b = Again.answer(a, gotIt = true, now = now)
        assertEquals(Again.FIRST_DAYS * 5 / 2, b.days)
        assertEquals(Again.MAX_DAYS, Again.answer(Again.Mark(0, 300), gotIt = true, now = now).days)
        val f = Again.answer(b, gotIt = false, now = now)
        assertEquals(Again.FUZZY_DAYS, f.days)
        assertEquals(now + Again.FUZZY_DAYS * day, f.next)
    }

    @Test fun theDayTurnsOverAtLocalMidnight() {
        val offset = -7 * 3_600_000L
        val midnight = Math.floorDiv(now, day) * day - offset
        assertEquals(Again.dayOf(midnight, offset), Again.dayOf(midnight + day - 1, offset))
        assertEquals(Again.dayOf(midnight, offset) + 1, Again.dayOf(midnight + day, offset))
    }

    // ---------- the chapter-end card ----------

    @Test fun chaptersAreTheBiggestHeadingUsedTwice() {
        // A title (level 1, once), parts (level 2) and chapters (level 3) inside them.
        val heads = listOf(1 to 0, 2 to 10, 3 to 12, 3 to 200, 2 to 400, 3 to 402)
        assertEquals(listOf(0, 10, 400), ChapterEnd.chapters(heads))
        assertEquals(listOf(5, 90), ChapterEnd.chapters(listOf(3 to 5, 3 to 90)))
        assertEquals(emptyList<Int>(), ChapterEnd.chapters(listOf(1 to 0)))
    }

    @Test fun onlyReadingOnIntoTheNextChapterFinishesOne() {
        val starts = listOf(100, 500, 900)
        assertEquals(100 until 500, ChapterEnd.finished(starts, 480, 520))
        assertNull(ChapterEnd.finished(starts, 50, 120)) // the pages before the first chapter
        assertNull(ChapterEnd.finished(starts, 520, 480)) // going back
        assertNull(ChapterEnd.finished(starts, 120, 950)) // a jump over a chapter
        assertNull(ChapterEnd.finished(starts, 200, 200 + ChapterEnd.MAX_STEP + 400)) // a jump
        assertNull(ChapterEnd.finished(starts, 300, 400)) // still in the chapter
    }

    @Test fun theCardHoldsThatChaptersHighlightsAndGoesAsYouReadOn() {
        val all = listOf(h("b", 450), h("a", 120), h("out", 520), h("pic", 130, picture = true))
        val hs = ChapterEnd.highlightsIn(all, 100 until 500)
        assertEquals(listOf("a", "b"), hs.map { it.id })
        val card = ChapterEnd.Card("Two", hs, 520, 100 until 500)
        assertFalse(ChapterEnd.stale(card, 600))
        assertTrue(ChapterEnd.stale(card, 520 + ChapterEnd.READ_ON + 1))
        assertTrue(ChapterEnd.stale(card, 300))
    }

    // ---------- per-book look ----------

    @Test fun aBookKeepsItsLookAndArticlesShareOne() {
        val s = AppSettings(readerFontSize = 18f, readerFont = "serif", sideMargin = 18, highlightColor = 2)
        val big = BookLook.of(s.copy(readerFontSize = 24f, readerFont = "sans", sideMargin = 30))
        val back = big.applyTo(s)
        assertEquals(24f, back.readerFontSize)
        assertEquals("sans", back.readerFont)
        assertEquals(30, back.sideMargin)
        // Everything that is not the look stays.
        assertEquals(2, back.highlightColor)
        // A book never opened reads with the look you have now.
        assertEquals(s, BookLook.restore(s, null))
        assertEquals("id1", BookLook.keyFor("id1", true))
        assertEquals(BookLook.ARTICLES, BookLook.keyFor("id1", false))
    }

    @Test fun aBookKeepsItsThemeAndAnOldLookKeepsTheOneInUse() {
        val s = AppSettings(readerTheme = "app")
        assertEquals("sepia", BookLook.of(s.copy(readerTheme = "sepia")).applyTo(s).readerTheme)
        assertEquals("app", BookLook(theme = "").applyTo(s).readerTheme)
    }

    @Test fun aRemovedFontFileFallsBackToTheOneInUse() {
        val s = AppSettings(customFontPath = "/fonts/now.ttf")
        assertEquals("/fonts/now.ttf", BookLook(fontPath = "").applyTo(s).customFontPath)
    }

    // ---------- footnote marks ----------

    @Test fun noteMarksAreKnownByTheirTextOrWhereTheyGo() {
        assertTrue(isNoteMark("12", ""))
        assertTrue(isNoteMark("[3]", ""))
        assertTrue(isNoteMark("*", ""))
        assertTrue(isNoteMark("†", ""))
        assertTrue(isNoteMark("iv", ""))
        assertTrue(isNoteMark("²", ""))
        assertTrue(isNoteMark("see here", "fn12"))
        assertTrue(isNoteMark("x", "note-3"))
        assertTrue(isNoteMark("x", "ch01_endnote_4"))
        assertFalse(isNoteMark("Chapter Two", "chapter2"))
        assertFalse(isNoteMark("the map", "figure-3"))
    }
}
