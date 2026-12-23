package app.obsiread

import app.obsiread.data.BookPace
import app.obsiread.data.Feed
import app.obsiread.data.FeedItem
import app.obsiread.data.FeedParser
import app.obsiread.data.FeedSmarts
import app.obsiread.data.FeedState
import app.obsiread.data.FeedStore
import app.obsiread.data.FreshItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

class FeedSmartsTest {
    private val day = 86_400_000L
    private val now = 1_800_000_000_000L
    private fun feed(url: String, title: String, vararg items: FeedItem) = Feed(url, title, site = url, items = items.toList())
    private fun fi(item: FeedItem, f: Feed) = FreshItem(item, f)

    @Test fun normLinkDropsWhatDoesNotChangeThePage() {
        assertEquals(
            FeedSmarts.normLink("https://example.com/post/1"),
            FeedSmarts.normLink("http://www.Example.com/post/1/?utm_source=rss&utm_medium=feed#comments"),
        )
        // A real query stays: ?p=2 is another page.
        assertTrue(FeedSmarts.normLink("https://e.com/a?p=2") != FeedSmarts.normLink("https://e.com/a?p=3"))
        assertEquals(FeedSmarts.normLink("https://e.com/a?b=1&a=2"), FeedSmarts.normLink("https://e.com/a?a=2&b=1&fbclid=x"))
    }

    @Test fun samePostInTwoFeedsShowsOnceAndSaysWhereElse() {
        val a = feed("https://a.com/feed", "A", FeedItem("Same post", "https://news.com/x?utm_source=a", now))
        val b = feed("https://b.com/feed", "B", FeedItem("Same post", "https://news.com/x", now - 1000))
        val got = FeedStore.fresh(FeedState(listOf(a, b)), emptySet())
        assertEquals(1, got.size)
        assertEquals(listOf("B"), got[0].alsoIn)
    }

    @Test fun sameLongTitleWithinDaysIsOnePost() {
        val title = "The city council votes to rebuild the old bridge"
        val a = feed("https://a.com/feed", "A", FeedItem(title, "https://a.com/1", now))
        val b = feed("https://b.com/feed", "B", FeedItem("$title!", "https://b.com/9", now - day))
        assertEquals(1, FeedStore.fresh(FeedState(listOf(a, b)), emptySet()).size)
        // A week apart: two posts.
        val c = feed("https://b.com/feed", "B", FeedItem(title, "https://b.com/9", now - 8 * day))
        assertEquals(2, FeedStore.fresh(FeedState(listOf(a, c)), emptySet()).size)
        // Short titles never fold together.
        val d = feed("https://a.com/feed", "A", FeedItem("Links", "https://a.com/l1", now))
        val e = feed("https://b.com/feed", "B", FeedItem("Links", "https://b.com/l2", now))
        assertEquals(2, FeedStore.fresh(FeedState(listOf(d, e)), emptySet()).size)
    }

    @Test fun hidingOneCopyHidesEveryCopy() {
        val a = feed("https://a.com/feed", "A", FeedItem("Same", "https://news.com/x", now))
        val b = feed("https://b.com/feed", "B", FeedItem("Same", "https://news.com/x/", now - 1000))
        // The copy shown is A's; B's link is the one hidden. Neither shows.
        val got = FeedStore.fresh(FeedState(listOf(a, b), hidden = listOf("https://news.com/x/")), emptySet())
        assertTrue(got.isEmpty())
    }

    @Test fun mutesMatchWholeWordsWritersAndSites() {
        val f = feed("https://hn.com/rss", "HN")
        val post = fi(FeedItem("Why AI chips are scarce", "https://medium.com/@x/chips", now, "A long said story", author = "Ann Lee"), f)
        assertTrue(FeedSmarts.muteHits("ai", post))
        assertTrue(FeedSmarts.muteHits("AI CHIPS", post))
        // Not inside another word: "said" has no "ai".
        assertFalse(FeedSmarts.muteHits("ai", post.copy(item = post.item.copy(title = "Chips"))))
        assertTrue(FeedSmarts.muteHits("by:ann lee", post))
        assertFalse(FeedSmarts.muteHits("by:Bob", post))
        assertTrue(FeedSmarts.muteHits("site:medium.com", post))
        assertTrue(FeedSmarts.muteHits("site:medium.com", post.copy(item = post.item.copy(link = "https://blog.medium.com/y"))))
        assertFalse(FeedSmarts.muteHits("site:dium.com", post))
    }

    @Test fun mutedPostsLeaveTheNewList() {
        val f = feed("https://e.com/feed", "E", FeedItem("Crypto again", "https://e.com/1", now), FeedItem("Gardens", "https://e.com/2", now - 1))
        val got = FeedStore.fresh(FeedState(listOf(f), mutes = listOf("crypto")), emptySet())
        assertEquals(listOf("https://e.com/2"), got.map { it.item.link })
    }

    @Test fun cleanMuteAndChoices() {
        assertEquals("by:Ann Lee", FeedSmarts.cleanMute("  BY:  Ann   Lee "))
        assertEquals("site:medium.com", FeedSmarts.cleanMute("site: www.Medium.com"))
        assertNull(FeedSmarts.cleanMute("site:"))
        assertNull(FeedSmarts.cleanMute(" a "))
        val f = feed("https://hn.com/rss", "HN")
        val post = fi(FeedItem("Rust compilers explained", "https://medium.com/p", now, author = "Ann"), f)
        val c = FeedSmarts.muteChoices(post)
        assertEquals("by:Ann", c[0])
        assertEquals("site:medium.com", c[1])
        assertTrue("rust" in c && "compilers" in c && "explained" in c)
        // A post on the feed's own site does not offer to mute that site.
        val own = fi(FeedItem("Hello there world", "https://hn.com/item", now), f)
        assertTrue(FeedSmarts.muteChoices(own).none { it.startsWith("site:") })
    }

    @Test fun readingTimeOnlyForWholePosts() {
        assertNull(FeedSmarts.minutes(80))
        assertEquals(2, FeedSmarts.minutes(300))
        assertEquals(5, FeedSmarts.minutes(1150))
    }

    @Test fun catchUpPutsTheFeedYouReadFirstAndCapsEachFeed() {
        val loved = feed("https://loved.com/feed", "Loved", *(1..20).map { FeedItem("Loved $it", "https://loved.com/$it", now - it * 60_000L) }.toTypedArray())
        val meh = feed("https://meh.com/feed", "Meh", *(1..30).map { FeedItem("Meh $it", "https://meh.com/$it", now - it * 1000L) }.toTypedArray())
        val state = FeedState(listOf(loved, meh), hidden = (1..10).map { "https://meh.com/$it" })
        val past = (100..105).map { FeedSmarts.Past("https://loved.com/$it", "Old loved $it", read = true) }
        val fresh = FeedStore.fresh(state, emptySet())
        assertTrue(fresh.size > FeedSmarts.CATCH_UP_AT)
        val best = FeedSmarts.catchUp(fresh, FeedSmarts.tastes(state, past), FeedSmarts.topics(past), now, show = 8, perFeed = 5)
        assertEquals(8, best.size)
        assertEquals("Loved", best[0].feed.title)
        assertEquals(5, best.count { it.feed.title == "Loved" })
    }

    @Test fun catchUpLeavesShortListsAlone() {
        val f = feed("https://e.com/feed", "E", FeedItem("a", "https://e.com/a", now))
        val fresh = FeedStore.fresh(FeedState(listOf(f)), emptySet())
        assertEquals(fresh, FeedSmarts.catchUp(fresh, emptyMap(), emptyMap(), now))
    }

    @Test fun topicWordsLiftAPost() {
        val f = feed("https://e.com/feed", "E")
        val past = listOf(FeedSmarts.Past("https://x.com/1", "Sourdough starter tips", read = true))
        val topics = FeedSmarts.topics(past)
        val bread = fi(FeedItem("A better sourdough loaf", "https://e.com/1", now), f)
        val cars = fi(FeedItem("A better electric car", "https://e.com/2", now), f)
        assertTrue(FeedSmarts.score(bread, emptyMap(), topics, now) > FeedSmarts.score(cars, emptyMap(), topics, now))
    }

    @Test fun parserCountsWordsAndFindsTheWriter() {
        val body = (1..400).joinToString(" ") { "word$it" }
        val rss = """<?xml version="1.0"?>
<rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/" xmlns:dc="http://purl.org/dc/elements/1.1/"><channel><title>T</title>
<item><title>Full</title><link>https://e.com/1</link><description>Short</description><content:encoded><![CDATA[<p>$body</p>]]></content:encoded><dc:creator>Ann Lee</dc:creator></item>
<item><title>Mail</title><link>https://e.com/2</link><description>Two words</description><author>ann@e.com (Ann Lee)</author></item>
</channel></rss>"""
        val p = FeedParser.parse(rss, "https://e.com/feed")!!
        assertEquals(400, p.items[0].words)
        assertEquals("Ann Lee", p.items[0].author)
        assertEquals(2, p.items[1].words)
        assertEquals("Ann Lee", p.items[1].author)
        val atom = """<?xml version="1.0"?><feed xmlns="http://www.w3.org/2005/Atom"><title>A</title>
<entry><title>E</title><link href="https://e.com/a"/><author><name>Bo</name><email>bo@e.com</email></author><content type="html">&lt;p&gt;one two three&lt;/p&gt;</content></entry></feed>"""
        val a = FeedParser.parse(atom, "https://e.com/atom")!!
        assertEquals("Bo", a.items[0].author)
        assertEquals(3, a.items[0].words)
        assertEquals("", FeedParser.author("ann@e.com"))
    }
}

class BookPaceTest {
    private val day = 86_400_000L
    private val start = 1_800_000_000_000L
    private val zone = ZoneOffset.UTC

    @Test fun forecastFromThePaceSinceStarting() {
        // 10,000 words in 5 days is 2,000 a day; 20,000 left is 10 days.
        val now = start + 5 * day
        val got = BookPace.finishDay(30_000, 10_000, 3 * 60 * 60_000L, start, now, zone)
        assertEquals(java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(10), got)
    }

    @Test fun noForecastOnTooLittleReading() {
        assertNull(BookPace.finishDay(30_000, 1_000, 3 * 60 * 60_000L, start, start + day, zone))
        assertNull(BookPace.finishDay(30_000, 10_000, 5 * 60_000L, start, start + day, zone))
        assertNull(BookPace.finishDay(30_000, 30_000, 3 * 60 * 60_000L, start, start + day, zone))
        assertNull(BookPace.finishDay(30_000, 10_000, 3 * 60 * 60_000L, 0, start, zone))
        // Years away is no forecast.
        assertNull(BookPace.finishDay(3_000_000, 4_000, 3 * 60 * 60_000L, start, start + 30 * day, zone))
    }

    @Test fun labelsSayTheDayPlainly() {
        val today = LocalDate.of(2026, 12, 23) // a Wednesday
        val en = Locale.ENGLISH
        assertEquals("done today", BookPace.label(today, today, en))
        assertEquals("done tomorrow", BookPace.label(today.plusDays(1), today, en))
        assertEquals("done around Friday", BookPace.label(today.plusDays(2), today, en))
        assertEquals("done around 14 Jan", BookPace.label(LocalDate.of(2027, 1, 14), today, en))
        assertEquals("done around Jun 2027", BookPace.label(LocalDate.of(2027, 6, 1), today, en))
        assertEquals("by Fri", BookPace.short(today.plusDays(2), today, en))
        assertEquals("by 14 Jan", BookPace.short(LocalDate.of(2027, 1, 14), today, en))
    }
}
