package app.obsiread

import app.obsi.core.ui.ListShortcuts
import app.obsi.core.ui.AppLockGate
import app.obsi.core.widget.WidgetActions

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.obsiread.data.Clipper
import app.obsiread.data.SavedImport
import app.obsiread.ui.AppRoot
import app.obsiread.ui.LinkBatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var incoming by mutableStateOf<String?>(null)
    private var routedAway = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ObsiReadApp
        // A restart (like a turn of the phone) must not send the same link again.
        // A .obsi file: read off the main thread (it may carry a whole book), then its item opens. Nothing else here.
        val obsi = savedInstanceState == null && openObsi(intent)
        if (savedInstanceState == null && !obsi) { incoming = linkFrom(intent); textFrom(app, intent) }
        // Opened only to pass a link on: step out of the way.
        if (routedAway) { finish(); return }
        openFrom(intent)
        WidgetActions.take(intent)
        // A PDF shared from Files or any other app: read it, then open it.
        if (savedInstanceState == null && !obsi) fileFrom(intent)?.let { if (takeFile(app, intent, it)) { finish(); return } }
        if (savedInstanceState == null && !obsi) filesFrom(intent).takeIf { it.isNotEmpty() }?.let { addDocs(app, it) }
        if (intent?.getBooleanExtra(ReviewReminder.EXTRA_REVIEW, false) == true) app.openReview.value = true
        setContent {
            // Settings › Private: the whole-app lock, when it is on, and the lock setup for a first "Make private".
            AppLockGate(app.settings) { AppRoot(app, incoming) { incoming = null } }
        }
    }

    /** While a book or article is open, the volume keys turn its pages, and a real keyboard has shortcuts. */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean =
        app.obsi.core.ui.ReaderShortcuts.handle(event) || app.obsi.core.ui.ReaderKeys.handle(event) || ListShortcuts.handle(event) || super.dispatchKeyEvent(event)

    /** Your place and reading time wait in memory. Going to the background writes them. */
    override fun onPause() {
        super.onPause()
        (application as ObsiReadApp).library.flush()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (openObsi(intent)) return
        if (intent.getBooleanExtra(ReviewReminder.EXTRA_REVIEW, false)) (application as ObsiReadApp).openReview.value = true
        linkFrom(intent)?.let { incoming = it }
        textFrom(application as ObsiReadApp, intent)
        openFrom(intent)
        WidgetActions.take(intent)
        fileFrom(intent)?.let { takeFile(application as ObsiReadApp, intent, it) }
        filesFrom(intent).takeIf { it.isNotEmpty() }?.let { addDocs(application as ObsiReadApp, it) }
    }

    /**
     * Opens the `.obsi` file in [intent], if it is one, and says so. It is read on a thread of its own with a looper,
     * so a book inside never holds up the screen and the file's own notes ("Opened in ObsiTube") still show.
     */
    private fun openObsi(intent: Intent?): Boolean {
        if (!app.obsi.core.export.ObsiFile.isObsi(this, intent)) return false
        val ctx = applicationContext
        val thread = android.os.HandlerThread("obsi-open").apply { start() }
        val handler = android.os.Handler(thread.looper)
        handler.post {
            runCatching { app.obsi.core.export.ObsiFile.open(ctx, intent) }
            // Kept a little longer, so a note shown from it has its looper.
            handler.postDelayed({ thread.quitSafely() }, 10_000)
        }
        return true
    }

    /** The files of a share of several at once (SEND_MULTIPLE). Empty for anything else. */
    private fun filesFrom(intent: Intent?): List<android.net.Uri> {
        if (intent?.action != Intent.ACTION_SEND_MULTIPLE) return emptyList()
        @Suppress("DEPRECATION")
        val list = intent.getParcelableArrayListExtra<android.os.Parcelable>(Intent.EXTRA_STREAM).orEmpty().mapNotNull { it as? android.net.Uri }
        // Some apps put the files only in the clip.
        return list.ifEmpty { intent.clipData?.let { c -> (0 until c.itemCount).mapNotNull { c.getItemAt(it).uri } }.orEmpty() }.distinct()
    }

    /**
     * Several files shared at once: each is read in turn, then one line says how it went. A single one opens
     * when it is ready, like one file shared alone.
     */
    private fun addDocs(app: ObsiReadApp, uris: List<android.net.Uri>) {
        if (uris.size == 1) { addDoc(app, uris.first()); return }
        app.appScope.launch {
            var added = 0; var had = 0; var failed = 0
            var lastError: Throwable? = null
            uris.forEachIndexed { i, uri ->
                val name = fileName(uri)
                app.bookWork.value = "Adding ${i + 1} of ${uris.size} files…"
                runCatching { app.addDocFrom(uri, name) }
                    .onSuccess { (_, isNew) -> if (isNew) added++ else had++ }
                    .onFailure { failed++; lastError = it }
            }
            app.bookWork.value = null
            app.say(listOfNotNull(
                if (added > 0) "Added $added." else null,
                if (had > 0) "$had already in your library." else null,
                if (failed > 0) (if (failed == 1 && added + had == 0) HttpWords.error(lastError, "Could not read that file.") else "$failed could not be read.") else null,
            ).joinToString(" "))
        }
    }

    /**
     * One file shared or opened here. A video or song goes to ObsiLearn when it is on the phone, and this returns
     * true: the app steps out of the way. Any other file is read and opened.
     */
    private fun takeFile(app: ObsiReadApp, intent: Intent?, uri: android.net.Uri): Boolean {
        val mime = Links.fileType(this, intent, uri)
        val name = fileName(uri)
        if (Links.routeFile(this, intent, uri, mime, name)) return true
        if (MediaRoute.forFile(mime, name) == ObsiApp.Learn) {
            android.widget.Toast.makeText(this, "That is a video or audio file. ObsiLearn plays them. Get ObsiLearn to open it.", android.widget.Toast.LENGTH_LONG).show()
            return false
        }
        addDoc(app, uri)
        return false
    }

    /** Reads a PDF another app shared, then opens it. A file that cannot be read says why. */
    private fun addDoc(app: ObsiReadApp, uri: android.net.Uri) {
        val name = fileName(uri)
        // A row that is still loading shows while it is read: a big book takes a while.
        val key = name ?: "A file"
        val book = name?.endsWith(".epub", true) == true
        app.appScope.launch {
            // A saved list from Pocket, Instapaper and the like, opened with the app: its pages come in.
            if (SavedImport.mayBeList(name)) {
                val list = runCatching { SavedImport.bringIn(app, uri, name, onlyKnown = true) }.getOrNull()
                if (list != null) { app.say(SavedImport.said(list)); return@launch }
            }
            app.clipping.update { it + (key to "Reading the file…") }
            if (book) app.bookWork.value = "Reading the book…"
            runCatching { app.addDocFrom(uri, name) }
                .also {
                    app.clipping.update { it - key }
                    if (book) app.bookWork.value = null
                }
                .onSuccess { (id, isNew) ->
                    if (!isNew) app.say("Already in your library.")
                    app.openItem.value = id to -1.0
                }
                .onFailure { e ->
                    val said = HttpWords.error(e, "Could not read that file.")
                    withContext(Dispatchers.Main) {
                        android.widget.Toast.makeText(this@MainActivity, said, android.widget.Toast.LENGTH_LONG).show()
                    }
                }
        }
    }

    /** The file a share or an open sent, when it is one: a document shared or opened from another app. */
    private fun fileFrom(intent: Intent?): android.net.Uri? {
        intent ?: return null
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM) as? android.net.Uri
            }
            // Any file opened with the app: a PDF, a Word file, an Obsidian note…
            Intent.ACTION_VIEW -> intent.data?.takeIf { it.scheme == "content" || it.scheme == "file" }
            else -> null
        }
    }

    /** The name the file has in the app that shared it. */
    private fun fileName(uri: android.net.Uri): String? = runCatching {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    /** A web address shared from a browser or any other app. Shared text often has the title first. */
    private fun linkFrom(intent: Intent?): String? {
        intent ?: return null
        val text = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_VIEW -> intent.dataString
            else -> null
        } ?: return null
        // A link in a note: obsiread://open?id=<id>&w=<word> opens that book, file or page at the quote.
        Links.parseOpen(text)?.takeIf { it.scheme == Links.READ }?.let { open ->
            (application as ObsiReadApp).openItem.value = open.id to open.at
            return null
        }
        // A link another Obsi app reads, like a video, goes to that app.
        if (app.obsi.core.link.Links.route(this, intent, text)) {
            routedAway = true
            return null
        }
        // Several links shared at once are each saved, by [textFrom].
        if (Clipper.findUrls(text).size > 1) return null
        return Clipper.findUrl(text)
    }

    /**
     * Shared words that are not one link: several links are each saved, and words with no link at all are
     * saved as a note. Either way it says what it did.
     */
    private fun textFrom(app: ObsiReadApp, intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || routedAway) return
        @Suppress("DEPRECATION")
        if (intent.getParcelableExtra<android.os.Parcelable>(Intent.EXTRA_STREAM) != null) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isEmpty()) return
        val links = Clipper.findUrls(text)
        when {
            links.size > 1 -> app.appScope.launch {
                // A ring on Home's Add button fills as each link is saved; one line at the end says how it went.
                val urls = links.distinct()
                var added = 0; var had = 0; var failed = 0
                LinkBatch.start(urls.size)
                try {
                    urls.forEachIndexed { i, u ->
                        runCatching { app.addLink(u) }
                            .onSuccess { if (it.second) added++ else had++ }
                            .onFailure { failed++ }
                        LinkBatch.step(i + 1)
                    }
                } finally {
                    LinkBatch.end()
                }
                app.say(listOfNotNull(
                    if (added > 0) (if (added == 1) "Saved 1 link." else "Saved $added links.") else null,
                    if (had > 0) "$had already in your library." else null,
                    if (failed > 0) "$failed could not be read." else null,
                ).joinToString(" "))
            }
            links.isEmpty() -> app.appScope.launch {
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
                runCatching { app.addNote(if (subject.isNotEmpty() && !text.startsWith(subject)) subject + "\n\n" + text else text) }
                    .onSuccess { id -> app.say("Saved as a note."); app.openItem.value = id to -1.0 }
                    .onFailure { e -> app.say(HttpWords.error(e, "Could not save that text.")) }
            }
        }
    }

    /** Another Obsi app asked to open one of our articles, at a highlight. */
    private fun openFrom(intent: Intent?) {
        // An answer you asked for, from another app's search: its Ask page.
        if (Links.takeAsk(this, intent)) return
        if (intent?.getBooleanExtra(app.obsi.core.speech.ReadAloudService.EXTRA_OPEN, false) == true) {
            intent.removeExtra(app.obsi.core.speech.ReadAloudService.EXTRA_OPEN)
            app.obsi.core.speech.ReadAloud.peek()?.ui?.value?.docId?.takeIf { it.isNotBlank() }?.let {
                (application as ObsiReadApp).openItem.value = it to -1.0
            }
            return
        }
        val id = intent?.getStringExtra(app.obsi.core.link.Links.EXTRA_OPEN_ID) ?: return
        val at = intent.getStringExtra(app.obsi.core.link.Links.EXTRA_OPEN_AT)?.toDoubleOrNull() ?: -1.0
        intent.removeExtra(app.obsi.core.link.Links.EXTRA_OPEN_ID)
        (application as ObsiReadApp).openItem.value = id to at
    }
}
