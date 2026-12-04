package app.obsiread

import app.obsi.core.data.ArticleDoc
import app.obsiread.data.Clipper
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A Reddit thread as Defuddle writes it: one blockquote level per reply (see buildCommentTree). */
class ThreadTest {
    private fun c(author: String, text: String) =
        """<div class="comment"><div class="comment-metadata"><span class="comment-author"><strong>$author</strong></span> · <span class="comment-date">2026-11-29</span> · <span class="comment-points">1 points</span></div><div class="comment-content"><p>$text</p></div></div>"""

    private val html = "<p>" + "The post asks which novels will become classics. ".repeat(4) + "</p>" +
        """<hr><div class="reddit comments"><h2>Comments</h2>""" +
        "<blockquote>" + c("ann", "Top one.") +
        "<blockquote>" + c("bob", "Reply to ann.") +
        "<blockquote>" + c("cat", "Reply to bob.") + "</blockquote>" +
        "</blockquote><blockquote>" + c("poster", "Second reply to ann, far below her.") + "</blockquote>" +
        "</blockquote><blockquote>" + c("dan", "Another top one.") + "</blockquote></div>"

    private val json = buildJsonObject {
        put("ok", true); put("url", "https://www.reddit.com/r/books/comments/abc/x"); put("title", "Classics")
        put("author", "poster"); put("content", html)
    }.toString()

    private val clipped = Clipper.fromDefuddle(json, "https://www.reddit.com/r/books/comments/abc/x")
    private val comments = Jsoup.parse(clipped.html).select("comment")
    private fun meta(i: Int) = comments[i].selectFirst("cmeta")!!.text()

    @Test fun depthsFollowTheTree() {
        assertEquals(listOf("0", "1", "2", "1", "0"), comments.map { it.attr("depth") })
    }

    @Test fun aReplyFarFromItsParentNamesIt() {
        assertTrue(meta(3), meta(3).contains("replying to ann"))
        assertEquals(comments[0].attr("hue"), comments[3].attr("phue"))
    }

    @Test fun aReplyRightUnderItsParentDoesNotRepeatTheName() {
        assertFalse(meta(1).contains("replying to"))
        assertFalse(meta(2).contains("replying to"))
    }

    @Test fun thePostAuthorIsMarked() {
        assertTrue(meta(3).contains("(post author)"))
        assertFalse(meta(0).contains("(post author)"))
    }

    @Test fun onePointIsSingular() {
        assertTrue(meta(0), meta(0).endsWith("1 point"))
    }

    @Test fun bothNamesAreColouredAndTopCommentsGetARule() {
        val built = ArticleDoc.build(clipped.html, clipped.meta.title, "", "")
        val names = built.styles.filter { it.kind == "cauthor" }.map { built.doc.text.substring(it.range.first, it.range.last + 1) }
        assertTrue(names.toString(), names.containsAll(listOf("ann", "bob", "cat", "poster", "dan")))
        assertEquals(2, names.count { it == "ann" }) // her own line, and "replying to ann"
        assertEquals(1, built.styles.count { it.kind == "threadtop" }) // above dan, not above the first
    }
}
