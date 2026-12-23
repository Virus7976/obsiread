package app.obsiread

import app.obsiread.data.Clipper
import app.obsiread.data.Feed
import app.obsiread.data.FeedItem
import app.obsiread.data.FeedState
import app.obsiread.data.FeedStore
import app.obsiread.data.Waiting
import app.obsiread.ui.followedLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Feeds that save their new posts by themselves, like a newsletter. */
class FeedSaveTest {
    private fun items(site: String, n: Int) = (1..n).map { FeedItem("Post $it", "https://$site/$it", published = it.toLong()) }

    @Test fun onlyFeedsThatSaveGiveTheirNewPosts() {
        val s = FeedState(listOf(
            Feed("https://a.test/feed", "A", items = items("a.test", 3), autoSave = true, seen = listOf("https://a.test/1")),
            Feed("https://b.test/feed", "B", items = items("b.test", 2)),
        ))
        val got = FeedStore.toSave(s, emptySet())
        assertEquals(listOf("https://a.test/3", "https://a.test/2"), got.map { it.item.link })
    }

    @Test fun aPostAlreadySavedIsNotSavedAgain() {
        val s = FeedState(listOf(Feed("https://a.test/feed", "A", items = items("a.test", 2), autoSave = true)))
        // Saved and read, or saved and still waiting to be read (its stand-in id, without the mark).
        val read = Clipper.idFor("https://a.test/2")
        val waiting = Waiting.idFor("https://a.test/1").removePrefix(Waiting.PREFIX)
        assertTrue(FeedStore.toSave(s, setOf(read, waiting)).isEmpty())
    }

    @Test fun atMostAFewFromEachFeed() {
        val s = FeedState(listOf(Feed("https://a.test/feed", "A", items = items("a.test", 30), autoSave = true)))
        assertEquals(10, FeedStore.toSave(s, emptySet()).size)
    }

    @Test fun aPostInTwoFeedsIsSavedByTheOneThatSaves() {
        // The same post in a plain feed (listed first, newer copy) and in the auto-saving one: it is still saved,
        // and Home shows it once.
        val post = FeedItem("The same long post title here", "https://a.test/post", published = 5)
        val s = FeedState(listOf(
            Feed("https://b.test/feed", "B", items = listOf(post.copy(published = 6))),
            Feed("https://a.test/feed", "A", items = listOf(post), autoSave = true),
        ))
        val got = FeedStore.toSave(s, emptySet())
        assertEquals(listOf("https://a.test/feed"), got.map { it.feed.url })
        assertEquals(listOf("B"), got.single().alsoIn)
        assertEquals(1, FeedStore.fresh(s, emptySet()).size)
    }

    @Test fun theFeedLineSaysItSaves() {
        assertEquals("saves new posts", followedLine(Feed("https://a.test/feed", "A", autoSave = true)))
    }
}
