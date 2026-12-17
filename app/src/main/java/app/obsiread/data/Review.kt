package app.obsiread.data

import android.content.Context
import app.obsi.core.data.HighlightReviews
import app.obsi.core.data.ReviewDue
import app.obsi.core.data.ReviewSource

/** A highlight Review can show, with the article it came from. */
typealias DueItem = ReviewDue<Article>

/** The shared review schedule, with this app's articles to pick highlights from. The rules are in obsi-core. */
class Reviews(context: Context) : HighlightReviews<Article>(context, ReviewSource({ it.highlights }, { it.addedAt }))
