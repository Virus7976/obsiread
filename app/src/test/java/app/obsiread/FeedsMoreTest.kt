package app.obsiread

import app.obsiread.data.Feed
import app.obsiread.data.FeedItem
import app.obsiread.data.FeedParser
import app.obsiread.data.FeedState
import app.obsiread.data.FeedStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedsMoreTest {
    @Test fun aFeedWithADoctypeAndHtmlEntitiesStillReads() {
        val xml = """<?xml version="1.0"?>
<!DOCTYPE rss PUBLIC "-//Netscape Communications//DTD RSS 0.91//EN" "http://my.netscape.com/publish/formats/rss-0.91.dtd">
<rss version="0.91"><channel><title>Hand&nbsp;made</title><link>https://h.example/</link>
<item><title>One &mdash; two</title><link>https://h.example/1</link><pubDate>Tue, 10 Nov 2026 09:00:00 GMT</pubDate></item>
</channel></rss>"""
        val p = FeedParser.parse(xml, "https://h.example/rss")!!
        assertEquals(1, p.items.size)
        assertEquals("https://h.example/1", p.items[0].link)
        assertTrue(p.items[0].title.startsWith("One"))
        assertTrue(p.items[0].published > 0)
    }

    @Test fun lenientReaderReadsAtom() {
        val xml = """<feed xmlns="http://www.w3.org/2005/Atom"><title>A</title><link href="https://a.example/"/>
<entry><title>E</title><link rel="alternate" href="/e"/><updated>2026-11-11T08:30:00</updated></entry></feed>"""
        val p = FeedParser.parseLenient(xml, "https://a.example/feed")!!
        assertEquals("https://a.example/e", p.items.single().link)
        assertTrue(p.items.single().published > 0)
    }

    @Test fun datesWithoutAZone() {
        assertTrue(FeedParser.date("2024-01-01T10:00:00") > 0)
        assertTrue(FeedParser.date("2024-01-01 10:00") > 0)
        assertTrue(FeedParser.date("2024-01-01") > 0)
        assertTrue(FeedParser.date("2024-01-02") > FeedParser.date("2024-01-01T10:00:00"))
    }

    @Test fun usualPlacesAreAtTheRoot() {
        val p = FeedParser.usualPlaces("https://blog.example/posts/x?y=1")
        assertEquals("https://blog.example/feed", p.first())
        assertTrue("https://blog.example/index.xml" in p)
    }

    @Test fun followingShowsOnlyTheNewestFewAsNew() {
        val items = (1..10).map { FeedItem("t$it", "https://s.example/$it", published = it * 1000L) }
        val old = FeedStore.oldPosts(items)
        assertEquals(7, old.size)
        val feed = Feed("https://s.example/feed", "S", items = items, seen = old)
        val fresh = FeedStore.fresh(FeedState(listOf(feed)), emptySet())
        assertEquals(listOf("https://s.example/10", "https://s.example/9", "https://s.example/8"), fresh.map { it.item.link })
    }
}
