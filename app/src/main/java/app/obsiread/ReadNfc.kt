package app.obsiread

import app.obsi.core.Brand
import app.obsi.core.link.Links
import app.obsi.core.nfc.NfcActions
import app.obsi.core.nfc.NfcOption
import app.obsi.core.nfc.NfcParam
import app.obsi.core.nfc.NfcResult
import app.obsi.core.nfc.NfcScreens
import app.obsi.core.nfc.ParamKind
import app.obsi.core.speech.ReadAloud
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ObsiRead's own NFC tag actions, beside the ones every Obsi app has (Continue, Open an article, Play or pause…): its
 * screens, Up next, and Listen. Any Obsi app's Tags screen lists them, so a tag made in ObsiTime can call them too.
 */
object ReadNfc {
    fun register(read: ObsiReadApp) {
        NfcScreens.offer("highlights" to "Highlights", "stats" to "Stats", "review" to "Review", "listen" to "Listen settings")
        NfcActions.register(
            "upnext", "Up next", "The first article in Up next: read aloud, or opened.",
            params = listOf(NfcParam("how", "How", ParamKind.Pick, default = "listen")),
            front = true,
            options = { _, _ -> listOf(NfcOption("listen", "Listen to it", "Read aloud, then the rest of Up next"), NfcOption("open", "Open it", "At your place")) },
        ) { call ->
            val ids = read.queue.ids.value
            if (ids.isEmpty()) return@register NfcResult.fail("Up next is empty.")
            if (call.arg("how") == "open") {
                val id = ids.firstOrNull { read.library.get(it) != null } ?: return@register NfcResult.fail("Nothing in Up next can be opened.")
                Links.openIn(call.context, Brand.app, id)
                return@register NfcResult.done("Opened ${read.library.get(id)?.meta?.title.orEmpty().take(40)}")
            }
            // The first one that can still be read aloud. One that cannot stays in the list for you to see.
            for (id in ids) {
                val (doc, para) = read.listenFrom(id) ?: continue
                withContext(Dispatchers.Main) {
                    read.queue.nowPlaying(id)
                    ReadAloud.get(call.context.applicationContext).play(doc, para, inQueue = true)
                }
                return@register NfcResult.done("Listening to ${doc.title.take(40)}")
            }
            NfcResult.fail("Nothing in Up next can be read aloud.")
        }
        NfcActions.register(
            "listen", "Listen", "Reads aloud the article you had open last, from your place, or one you pick.",
            params = listOf(NfcParam("item", "Article", ParamKind.Pick, hint = "Empty: the one you read last", optional = true)),
            front = true,
            options = { ctx, _ -> read.recent(ctx.applicationContext, 120).map { NfcOption(it.id, it.title, it.subtitle) } },
        ) { call ->
            val id = call.arg("item").ifBlank { read.recent(call.context.applicationContext, 1).firstOrNull()?.id.orEmpty() }
            if (id.isBlank()) return@register NfcResult.fail("Nothing to listen to yet.")
            val (doc, para) = read.listenFrom(id) ?: return@register NfcResult.fail("That article is not here any more.")
            withContext(Dispatchers.Main) { ReadAloud.get(call.context.applicationContext).play(doc, para) }
            NfcResult.done("Listening to ${doc.title.take(40)}")
        }
    }
}
