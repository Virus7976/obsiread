package app.obsiread

import app.obsi.core.ReviewCount
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.obsi.core.ReviewReminders
import kotlinx.coroutines.launch

/** The daily Review nudge (Settings > Review). The work is shared by every Obsi app, in obsi-core. */
object ReviewReminder {
    const val EXTRA_REVIEW = ReviewReminders.EXTRA_REVIEW

    /**
     * Sets the alarm to match the settings. Safe to call again and again. One alarm at a time: the receiver
     * sets the next, so a clock change (summer time) never moves the reminder off its hour for long.
     */
    fun schedule(context: Context, on: Boolean, hour: Int) =
        ReviewReminders.schedule(context, ReviewReceiver::class.java, "app.obsiread.REVIEW", on, hour, repeat = false)

    fun post(app: ObsiReadApp, others: Int = 0) =
        ReviewReminders.post(app, app.reviews, app.library.loadedArticles(), { it.meta.title }, MainActivity::class.java, R.drawable.ic_highlight, others)
}

class ReviewReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as ObsiReadApp
        val s = app.settings.value
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReviewReminder.schedule(app, s.reviewReminder, s.reviewHour)
            return
        }
        // The next one first, so it is set even if this one fails.
        ReviewReminder.schedule(app, s.reviewReminder, s.reviewHour)
        if (!s.reviewReminder) return
        // The other apps' cards count too, as last heard: an alarm never starts the other apps to ask.
        val done = goAsync()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try { runCatching { ReviewReminder.post(app, ReviewCount.othersCached(app)) } } finally { done.finish() }
        }
    }
}
