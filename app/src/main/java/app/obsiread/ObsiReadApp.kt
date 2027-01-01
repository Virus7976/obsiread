package app.obsiread

import app.obsi.core.lock.withoutPrivate
import app.obsi.core.widget.ContinueText
import app.obsi.core.widget.WidgetSource
import app.obsi.core.widget.widgetDeck

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsiread.data.QueueBack
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import android.app.Application
import app.obsi.core.ai.AnalysisBook
import app.obsi.core.ai.AnalysisBooks
import app.obsiread.data.Article
import app.obsiread.data.ArticleMeta
import app.obsiread.data.Clipper
import app.obsiread.data.Library
import app.obsi.core.data.Playlists
import app.obsi.core.folder.Filed
import app.obsi.core.folder.Folder
import app.obsi.core.folder.FolderSpace
import app.obsi.core.folder.FolderTree
import app.obsi.core.folder.FolderView
import app.obsi.core.data.PlayQueue
import app.obsi.core.data.SettingsStore
import app.obsi.core.data.VaultStore
import app.obsi.core.obsidian.ClipperImport
import app.obsi.core.update.SelfUpdate
import app.obsi.core.data.ReadHabit
import app.obsi.core.data.ReadSittings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock

class ObsiReadApp : Application(), coil3.SingletonImageLoader.Factory, app.obsi.core.ObsiHost, app.obsi.core.widget.WidgetPlayerApp, WidgetSource, app.obsi.core.notify.NoticeHost {
    /**
     * Pictures are downloaded with the app's own name. Some sites, such as Wikipedia, refuse a download
     * that does not say who is asking.
     */
    override fun newImageLoader(context: coil3.PlatformContext): coil3.ImageLoader {
        val client = okhttp3.OkHttpClient.Builder().addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", "ObsiRead/" + BuildConfig.VERSION_NAME + " (https://github.com/Virus7976/obsiread)").build())
        }.build()
        return coil3.ImageLoader.Builder(context)
            .components { add(coil3.network.okhttp.OkHttpNetworkFetcherFactory(callFactory = { client })) }
            .build()
    }

    override lateinit var settings: SettingsStore
        private set
    lateinit var library: Library
    /** The full text of every transcript or article, for search. */
    lateinit var textIndex: app.obsi.core.data.TextIndex
        private set
    override lateinit var updates: SelfUpdate
        private set
    override lateinit var vaults: VaultStore
        private set
    lateinit var playlists: Playlists
        private set
    lateinit var queue: PlayQueue
        private set
    lateinit var reviews: app.obsiread.data.Reviews
        private set
    /** The sites you follow. */
    lateinit var feeds: app.obsiread.data.FeedStore
        private set

    /** The folders of articles, and of books. Each one keeps the path of its one folder in [app.obsiread.data.ArticleMeta.shelf]. */
    val articleFolders: FolderSpace by lazy { folderSpace(books = false) }
    val bookFolders: FolderSpace by lazy { folderSpace(books = true) }

    private fun folderSpace(books: Boolean) = FolderSpace(
        space = if (books) "books" else "articles",
        noun = if (books) "book" else "article",
        nouns = if (books) "books" else "articles",
        top = if (books) "Books" else "Library",
        read = { library.articles.value.filter { it.meta.isBook == books }.map { Filed(it.meta.id, it.meta.shelf) } },
        write = { moves -> library.editMany(moves.keys) { a -> moves[a.meta.id]?.let { a.copy(meta = a.meta.copy(shelf = it)) } ?: a } },
    )

    /** The folders of articles or books as the screens show them: private ones and what is in them left out. */
    fun folderView(books: Boolean, all: List<Article>, records: List<Folder>, hidden: Set<String>, unlocked: Boolean): FolderView {
        val space = if (books) "books" else "articles"
        val list = all.filter { it.meta.isBook == books }
        return FolderView(
            space,
            list.map { Filed(it.meta.id, it.meta.shelf) },
            list.filter { app.obsi.core.lock.PrivateMark.keyOf("article", it.meta.id) !in hidden }.mapTo(HashSet()) { it.meta.id },
            records.filter { it.space == space },
            app.obsi.core.lock.PrivateRules.ids(hidden, FolderTree.KIND),
            unlocked,
        )
    }

    /**
     * True when [a] sits in a private folder, so it shows only in Settings › Private. [hidden] is the set of
     * private keys to go by: screens pass [app.obsi.core.lock.PrivateMarks.inLists], so while Private is open
     * the folder's articles show like any other. The default (every mark) is for widgets, sync and the vault.
     */
    fun inPrivateFolder(a: Article, hidden: Set<String> = app.obsi.core.lock.PrivateMarks.hidden.value): Boolean = inPrivateFolder(a.meta, hidden)

    /** [inPrivateFolder] from an item's details alone. */
    fun inPrivateFolder(m: ArticleMeta, hidden: Set<String> = app.obsi.core.lock.PrivateMarks.hidden.value): Boolean {
        val marks = app.obsi.core.lock.PrivateRules.ids(hidden, FolderTree.KIND)
        if (marks.isEmpty() || m.shelf.isBlank()) return false
        return FolderTree.hiddenBy(m.shelf, FolderTree.privatePaths(if (m.isBook) "books" else "articles", marks))
    }

    /** True when [m]'s cover is hidden by Settings › Look › Hide covers. It then shows its made tile. */
    fun coverHidden(m: ArticleMeta, hide: List<String> = settings.value.hideCovers): Boolean =
        app.obsiread.data.CoverLook.hidden(m, hide) { app.obsi.core.lock.PrivateMarks.isPrivate("article", m.id) || inPrivateFolder(m) }

    /**
     * Lists are folders now. Once on each phone, every article and book on a list goes into the folder of the
     * list's name ("Work/Research" nests), and an empty list becomes an empty folder. Read later stays a list.
     * Nothing is deleted: the lists stay saved as they were, and an item that was on more lists than the one
     * folder it got is written down in folders-from-lists.txt. The choice is the same on every phone.
     */
    private fun listsToFolders() {
        val prefs = getSharedPreferences("folders", MODE_PRIVATE)
        if (prefs.getBoolean("fromLists", false)) return
        val all = library.loadedArticles()
        val m = FolderTree.fromLists(playlists.all.value, all.associate { it.meta.id to it.meta.shelf }, skip = setOf(WATCH_LATER))
        m.folders.filter { f -> m.items.values.none { FolderTree.same(it, f) } }.forEach { articleFolders.ensure(it) }
        if (m.items.isNotEmpty()) library.editMany(m.items.keys) { a -> m.items[a.meta.id]?.let { a.copy(meta = a.meta.copy(shelf = it)) } ?: a }
        if (m.alsoIn.isNotEmpty()) runCatching {
            val byId = all.associateBy { it.meta.id }
            val text = buildString {
                append("Lists became folders. Each of these was on more than one list, and went into one folder.\n\n")
                m.alsoIn.forEach { (id, others) ->
                    val a = byId[id] ?: return@forEach
                    val home = m.items[id] ?: a.meta.shelf
                    append("- ").append(a.meta.title).append(": in ").append(FolderTree.where(home).ifEmpty { "no folder" })
                        .append("; also on ").append(others.joinToString(", ")).append('\n')
                }
            }
            java.io.File(filesDir, "folders-from-lists.txt").writeText(text)
        }
        prefs.edit().putBoolean("fromLists", true).apply()
        if (m.items.isNotEmpty() || m.folders.isNotEmpty()) say("Your lists are folders now.")
    }

    override val recentTags: kotlinx.coroutines.flow.StateFlow<List<String>> by lazy {
        settings.state.map { it.recentTags }.stateIn(appScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, settings.value.recentTags)
    }

    /** Each sitting of reading on this phone, for how long you usually read of an evening ([ReadHabit]). */
    val readSittings: ReadSittings by lazy { ReadSittings(java.io.File(filesDir, "read-sittings.json")) }

    /** Your reading speed, words a minute, learned from everything you read; 230 until there is enough. */
    val readWpm: kotlinx.coroutines.flow.StateFlow<Int> by lazy {
        library.articles.map { list -> ReadHabit.wpm(list.map { it.readMs to it.placeWord.coerceIn(0, it.meta.words.coerceAtLeast(0)) }) }
            .distinctUntilChanged().stateIn(appScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, ReadHabit.FALLBACK_WPM)
    }

    /** How long you usually read of an evening, or null until a few evenings are known. */
    val usualEvening: kotlinx.coroutines.flow.StateFlow<Long?> by lazy {
        readSittings.log.map { ReadHabit.usualEvening(it, System.currentTimeMillis()) }
            .distinctUntilChanged().stateIn(appScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, null)
    }

    /** An article another Obsi app asked to open, and where in it. The app opens it and clears it. */
    val openItem = MutableStateFlow<Pair<String, Double>?>(null)

    val appScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Default)

    /** Downloading a PDF, and asking a server what it has. */
    private val client: okhttp3.OkHttpClient by lazy {
        okhttp3.OkHttpClient.Builder().build()
    }

    /** A highlight picked in search: the reader scrolls to it when it opens. Article id and word. */
    val pendingSeek = MutableStateFlow<Pair<String, Double>?>(null)

    /** Set when the review reminder was tapped. The app opens Review and clears it. */
    val openReview = MutableStateFlow(false)

    /** Pages being read right now, by address. The library shows them as rows that are still loading. */
    val clipping = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun onCreate() {
        super.onCreate()
        // Big books are kept once built, so they open without building again.
        app.obsi.core.data.ArticleDoc.diskCache = java.io.File(cacheDir, "pages")
        // PdfBox reads where the pictures sit on a PDF page. It needs its own files found first.
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(applicationContext)
        app.obsi.core.Brand.init(app.obsi.core.ObsiApp.Read)
        app.obsi.core.ObsiStart.onCreate(this)
        // A .obsi file sent by a friend (or yourself): the article or book comes in with its highlights, at its place.
        ObsiOpen.register(this)
        // NFC tags: ObsiRead's own actions (its screens, Up next, Listen).
        ReadNfc.register(this)
        // "Add to ObsiRead Books" on an analysis made here: straight into Books, no share step.
        AnalysisBooks.addHere = { _, file ->
            val (id, _) = addDocFrom(android.net.Uri.fromFile(file), file.name, toBooks = true)
            openItem.value = id to -1.0
            // Back to the reader from the analysis screen, where the book opens.
            withContext(Dispatchers.Main) {
                packageManager.getLaunchIntentForPackage(packageName)?.let { i ->
                    runCatching { startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)) }
                }
            }
        }
        showBookWork()
        // Notes list the words saved from each article, under its highlights.
        app.obsiread.obsidian.NoteBuilder.vocab = { app.obsi.core.data.Vocabulary.get(this).everything() }
        app.obsiread.obsidian.NoteBuilder.bodyOf = { id -> library.loadBody(id) }
        app.obsiread.obsidian.NoteBuilder.versionOf = { id -> library.bodyVersion(id) }
        app.obsi.core.share.SharedHighlights.source = ::sharedHighlights
        app.obsi.core.share.SharedSetup.source = { app.obsi.core.share.SharedSetup.of(settings.value) }
        app.obsi.core.share.SharedStyle.source = { app.obsi.core.share.ObsiStyle.of(settings.value) }
        app.obsi.core.share.SharedSettings.source = { settings.value }
        // Asked by the other Obsi apps, off the main thread: they wait for the library file to be read.
        app.obsi.core.share.SharedReview.due = { settings.state.value.let { st -> reviews.today(shown(library.loadedArticles()), st.reviewNewPerDay, st.reviewMaxPerDay) }.map { shared(it.item, it.highlight) } }
        app.obsi.core.share.SharedReview.act = { key, action -> reviews.act(key, action) }
        app.obsi.core.share.SharedSearch.source = { q ->
            app.obsiread.data.LibrarySearch.search(q, shown(library.loadedArticles()), playlists.all.value).mapNotNull { h ->
                when (h.kind) { app.obsiread.data.HitKind.Video -> hitFor(h, "item"); app.obsiread.data.HitKind.Highlight -> hitFor(h, "highlight"); else -> null }
            } + runCatching { textIndex.search(q, shown(library.articles.value).map { app.obsi.core.data.TextIndex.Item(it.meta.id, true) }, perItem = 2, limit = 20) }.getOrDefault(emptyList()).mapNotNull { f ->
                val v = library.get(f.id) ?: return@mapNotNull null
                app.obsi.core.share.SharedHit(app.obsi.core.ObsiApp.Read, "text", v.meta.title, "", f.snippet, f.id, f.at.toString(), 30.0)
            }
        }
        settings = SettingsStore(this)
        vaults = VaultStore(this) { settings.value.vaultFolders }
        updates = SelfUpdate(this, settings)
        library = Library(this)
        // Words are numbered as the reader numbers them, so a search hit opens at the right word.
        textIndex = app.obsi.core.data.TextIndex(java.io.File(filesDir, "text-index"), { null }, { library.bodyStamp(it) }, { id -> indexText(id) })
        reviews = app.obsiread.data.Reviews(this)
        feeds = app.obsiread.data.FeedStore(this)
        playlists = Playlists(this)
        // Lists became folders: once, when the library has been read.
        appScope.launch(Dispatchers.IO) { runCatching { listsToFolders() } }
        // The same library on every device, through files in the vault.
        app.obsi.core.share.DeviceSync.add(app.obsi.core.share.DeviceSync.Collection("playlists", app.obsi.core.data.Playlist.serializer(), { it.id }, { playlists.all.value }, { playlists.replaceAll(it) }, playlists.all))
        app.obsi.core.share.DeviceSync.add(app.obsi.core.share.DeviceSync.Collection("review", app.obsi.core.data.ReviewCard.serializer(), { it.id }, { reviews.cards.value.values.toList() }, { reviews.replaceAll(it) }, reviews.cards))
        // Sync waits for the library file to be read, so an empty list is never taken for "everything removed".
        // Each article is merged with the copy here: highlights and bookmarks one by one (PlaceGuard.merge).
        app.obsi.core.share.DeviceSync.add(app.obsi.core.share.DeviceSync.Collection(
            "library", app.obsiread.data.Article.serializer(), { it.meta.id }, { library.loadedArticles() }, { library.replaceAll(it) }, library.articles,
            edit = { step -> library.syncEdit(step) },
            // With three or more phones each copy is joined, not the newest winning whole: no highlight is lost.
            combine = { newer, older -> app.obsiread.data.PlaceGuard.merge(older, newer) },
            // Your place and reading time change all the time: on their own they rewrite the vault file once an hour.
            quiet = { it.copy(positionSec = 0.0, readingSpot = -1, playedAt = 0L, readMs = 0L, updatedAt = 0L) },
        ))
        app.obsi.core.share.DeviceSync.start(this)
        // Picked highlights go to the vault for the Spaced Writing plugin.
        app.obsi.core.share.ReviewShare.start(this, reviews)
        // A note in the vault for each word saved here, like the Spaced Writing plugin makes. Settings > AI > Word notes.
        app.obsi.core.ai.WordNotes.start(this)
        // The book web: context and links for every highlight, made by AI once you are done. Settings > AI.
        app.obsi.core.ai.HighlightContext.host = object : app.obsi.core.ai.HighlightContext.Host {
            // Private articles and books (and those in a private folder) never go to the AI service.
            override fun items() = shown(library.articles.value).filter { it.highlights.isNotEmpty() }.map { a ->
                app.obsi.core.ai.HighlightContext.Item(a.meta.id, a.meta.title, a.meta.author, if (a.meta.doc) "book" else "article", a.highlights, done = a.done, opened = a.playedAt)
            }
            override fun doc(itemId: String): app.obsi.core.data.TranscriptDoc? {
                val a = library.get(itemId)?.takeIf { shown(listOf(it)).isNotEmpty() } ?: return null
                // The text is read from disk only when the laid-out page is not kept already.
                return ArticleDoc.cached(itemId, library.bodyVersion(itemId), a.meta.title, app.obsiread.ui.bylineOf(a.meta), a.meta.image) { library.loadBody(itemId) }?.doc
            }
            override fun saveWeb(itemId: String, made: Map<String, app.obsi.core.ai.HighlightContext.Made>) {
                val mode = app.obsi.core.ai.HighlightContext.colourMode(this@ObsiReadApp)
                library.edit(itemId) { x -> x.copy(highlights = x.highlights.map { h ->
                    val m = made[h.id] ?: return@map h
                    app.obsi.core.ai.HighlightContext.apply(h, m, mode)
                }) }
            }
            override fun recolour(itemId: String, colours: Map<String, Int>) {
                library.edit(itemId) { x -> x.copy(highlights = x.highlights.map { h ->
                    val c = colours[h.id] ?: return@map h
                    h.copy(color = c, colourIdea = -1, colourWas = -1)
                }) }
            }
            override fun knownTags() = shown(library.articles.value).flatMap { x -> x.tags + x.highlights.flatMap { it.tags } }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
        }
        app.obsi.core.ai.HighlightContext.start(this, library.articles)
        // Tags for articles and books with none: when saved, and the ones saved before, slowly. Settings > AI.
        app.obsi.core.ai.AutoTags.host = object : app.obsi.core.ai.AutoTags.Host {
            override val nouns = "articles"
            override fun items() = library.articles.value.map { a ->
                app.obsi.core.ai.AutoTags.Item(
                    a.meta.id, a.meta.title, a.tags, added = a.addedAt,
                    // Private articles and books (and those in a private folder) never go to the AI service.
                    private = app.obsi.core.lock.PrivateMarks.isPrivate("article", a.meta.id) || inPrivateFolder(a),
                    waiting = a.waitingSince > 0L,
                )
            }
            override fun about(id: String): String {
                val a = library.get(id) ?: return ""
                // The start of the text, without its markup: enough to tell what it is about.
                val start = library.loadBodyStart(id, 12_000).orEmpty()
                    .replace(Regex("""(?is)<(script|style|figure|figcaption|nav)\b.*?</\1>"""), " ")
                    .replace(Regex("""<[^>]*(>|$)"""), " ")
                    .replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
                return listOf(a.meta.siteName, a.meta.description, a.meta.subjects.joinToString(", "), start)
                    .filter { it.isNotBlank() }.joinToString("\n")
            }
            override fun knownTags() = shown(library.articles.value).flatMap { x -> x.tags + x.highlights.flatMap { it.tags } }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
            override fun addTags(id: String, tags: List<String>) { library.edit(id) { x -> x.copy(tags = (x.tags + tags).distinctBy { it.lowercase() }) } }
            override fun removeTags(id: String, tags: List<String>) { library.edit(id) { x -> x.copy(tags = x.tags.filterNot { t -> tags.any { it.equals(t, true) } }) } }
        }
        app.obsi.core.ai.AutoTags.start(this, library.articles)
        // Find the source: who first said a quote in an article or book, from Wikiquote. See SourceFinder.
        app.obsi.core.source.SourceFinder.host = object : app.obsi.core.source.SourceFinder.Host {
            // Private ones are never looked up on the web.
            override fun items() = shown(library.articles.value).filter { it.highlights.isNotEmpty() }.map { a ->
                app.obsi.core.source.SourceFinder.Item(a.meta.id, a.meta.title, a.meta.author, if (a.meta.doc) "book" else "article", a.highlights, notePath = a.notePath)
            }
            override fun save(itemId: String, highlightId: String, source: app.obsi.core.data.QuoteSource?) {
                library.edit(itemId) { x -> x.copy(highlights = x.highlights.map { if (it.id == highlightId) it.copy(source = source) else it }) }
            }
        }
        app.obsi.core.source.SourceFinder.start(this, library.articles)
        app.obsi.core.ui.Dictionary.start(this)
        queue = PlayQueue(settings)
        appScope.launch {
            settings.state.map { it.reviewReminder to it.reviewHour }.distinctUntilChanged().collect { (on, hour) ->
                ReviewReminder.schedule(this@ObsiReadApp, on, hour)
            }
        }
        seedFromBundledClipperSettings()
        // No update check here: SelfUpdate looks when the app comes to the front, so a start by a widget or the
        // player in the background never goes to the network.
        // Up next is read aloud one after another: when one article ends, the next starts.
        val listen = app.obsi.core.speech.ReadAloud.get(this)
        // A private article (or one in a private folder) says "Private" on the notification, the lock screen and the widget.
        listen.isPrivate = { id ->
            app.obsi.core.lock.PrivateMarks.isPrivate("article", id) || library.get(id)?.let { inPrivateFolder(it) } == true
        }
        listen.upNext = { finished ->
            queue.remove(finished)
            // An article that can no longer be opened leaves the queue, so it never blocks the rest.
            var next: Pair<app.obsi.core.speech.ListenDoc, Int>? = null
            for (id in queue.ids.value) {
                next = listenFrom(id)
                // A new article is on: what you add with Listen next goes right after it again.
                if (next != null) { queue.nowPlaying(id); break }
                queue.remove(id)
            }
            next
        }
        // Previous at the very start of an article goes back to the one read before it, and the one you left goes
        // back to the front of the queue, so Next reads it again.
        listen.reopen = { id -> listenFrom(id) }
        listen.onWentBack = { left, started -> queue.putFirst(listOf(left)); queue.nowPlaying(started) }
        // Read aloud to the very end with nothing after it, while you are away: "Finished" with a box for a thought.
        listen.onStoppedAtEnd = { id, _ -> appScope.launch { runCatching { finishedNotice(id) } } }
        // Listening saves your place like reading does, so the article and the queue start there next time.
        // What the voice reads is what you are reading, so it is also "Where you were reading".
        // At most one save each 10 s, and the last paragraph heard is always saved: 10 s after it, or at
        // once when the voice pauses or stops. All of it runs on the main thread, where the voice reports.
        var lastPlace = 0L
        val run = app.obsiread.data.ListenRun()
        var pending: Pair<String, Int>? = null
        var trailing: kotlinx.coroutines.Job? = null
        val mainScope = kotlinx.coroutines.MainScope()
        fun savePlace(write: Boolean = false) {
            val (id, word) = pending ?: return
            pending = null
            trailing?.cancel()
            val now = System.currentTimeMillis()
            lastPlace = now
            appScope.launch {
                // Kept in memory and in the small place file: the whole library is not written for it.
                library.setPlace(id) {
                    // Listening never moves your place far back, unless you really listen there for a while.
                    if (!run.mayMove(it.readingSpot.takeIf { s -> s >= 0 } ?: it.positionSec.toInt(), word, now)) it
                    else it.copy(positionSec = word.toDouble(), readingSpot = word, playedAt = now)
                }
                // Paused or stopped: written now, so a phone that closes the app in the night keeps it.
                if (write) library.flush()
            }
        }
        listen.onPlace = { id, word ->
            val now = System.currentTimeMillis()
            run.heard(id, now)
            pending = id to word
            if (now - lastPlace > 10_000) savePlace()
            else if (trailing?.isActive != true) trailing = mainScope.launch { kotlinx.coroutines.delay(10_000); savePlace() }
        }
        mainScope.launch {
            listen.ui.map { it.playing || it.loading }.distinctUntilChanged().collect { going -> if (!going) savePlace(write = true) }
        }
        // Chinese, Japanese and Thai pages get real words, except pages that already had highlights or a place.
        appScope.launch {
            library.awaitLoaded()
            ArticleDoc.keepOldCut(java.io.File(filesDir, "article-old-cut.txt")) {
                library.articles.value.filter { it.highlights.isNotEmpty() || it.positionSec > 0 }.map { it.meta.id }
            }
        }
        // Books read by an older book reader are read again, for chapters, pictures and covers.
        appScope.launch { kotlinx.coroutines.delay(8_000); upgradeBooks() }
        keepNotesUpdated()
        // Audio that was still being saved when the app closed goes on saving.
        if (app.obsi.core.speech.ListenPrefs(this).queued().isNotEmpty()) {
            app.obsi.core.speech.ReadAloud.get(this).resumeKeeps { listenDoc(it) }
        }
    }

    /** The "Now playing" home-screen widget drives Listen: play or pause, a sentence back or on. */
    override val widgetPlayer by lazy { app.obsi.core.widget.ListenWidgetPlayer(this) { id -> listenFrom(id) } }

    /** An article as read aloud: the same paragraphs the reader shows, title and byline first. */
    suspend fun listenDoc(id: String): app.obsi.core.speech.ListenDoc? = withContext(Dispatchers.Default) {
        val a = library.get(id) ?: return@withContext null
        // The text is read from disk only when the laid-out page is not kept already: on a big book, Listen
        // started seconds late reading text it did not need.
        val b = ArticleDoc.cached(id, library.bodyVersion(id), a.meta.title, app.obsiread.ui.bylineOf(a.meta), a.meta.image) { library.loadBody(id) }
            ?: return@withContext null
        app.obsi.core.speech.ListenSkip.ofArticle(id, a.meta.title, a.meta.siteName, b)
    }

    /** An article to read aloud, and the paragraph where you stopped reading it. A finished one starts at the top. */
    suspend fun listenFrom(id: String): Pair<app.obsi.core.speech.ListenDoc, Int>? = withContext(Dispatchers.Default) {
        val a = library.get(id) ?: return@withContext null
        // The text is read from disk only when the laid-out page is not kept already: on a big book, Listen
        // started seconds late reading text it did not need.
        val b = ArticleDoc.cached(id, library.bodyVersion(id), a.meta.title, app.obsiread.ui.bylineOf(a.meta), a.meta.image) { library.loadBody(id) }
            ?: return@withContext null
        val at = a.positionSec.toInt()
        val para = if (a.done || at <= 0) 0 else b.doc.paras.indexOfFirst { at <= it.lastWord }.coerceAtLeast(0)
        app.obsi.core.speech.ListenSkip.ofArticle(id, a.meta.title, a.meta.siteName, b) to para
    }

    /** A new save gets its audio too, when asked for in Read aloud settings. */
    private fun keepAudio(id: String) {
        appScope.launch { listenDoc(id)?.let { app.obsi.core.speech.ReadAloud.get(this@ObsiReadApp).keepIfWanted(it) } }
    }

    /**
     * Reads the page at [url] and puts it in the library. A page that is already there is not read
     * again. Returns the article id, or throws with a message that can be shown.
     */
    suspend fun addFromUrl(url: String): String {
        val (id, isNew) = addLink(url)
        if (!isNew) say("Already in your library.")
        return id
    }

    /** Like [addFromUrl], quietly, and says whether it is new: false when it was in the library already. */
    suspend fun addLink(url: String): Pair<String, Boolean> {
        val id = Clipper.idFor(url)
        if (library.get(id) != null) return id to false
        fun had(docId: String?) = docId != null && library.get(docId) != null
        // A link to a document is downloaded instead of read as a page: by its name, or, for an address with
        // no type in it (arXiv's /pdf/2401.12345), by what a quick HEAD request says it sends.
        val store = app.obsiread.data.DocStore
        val isDoc = store.looksLikeDoc(url) || run {
            clipping.update { it + (url to "Reading the page…") }
            try { store.isDocType(withContext(Dispatchers.IO) { store.headType(url, client) }) } finally { clipping.update { it - url } }
        }
        if (isDoc) {
            val before = had(store.idForUrl(url))
            // Null: the site answered with a web page after all, so it is read as one below.
            addDocFromUrl(url)?.let { return it to !before }
        }
        clipping.update { it + (url to "Reading the page…") }
        try {
            val found = app.obsiread.web.WebReader(this).read(url)
            val clipped = withContext(Dispatchers.Default) { Clipper.fromDefuddle(found, url) }
            // The page may name another address as its real one, and that copy may be saved already.
            library.get(clipped.meta.id)?.let { return it.meta.id to false }
            withContext(Dispatchers.IO) { library.saveBody(clipped.meta.id, clipped.html) }
            library.upsert(Article(meta = clipped.meta, addedAt = System.currentTimeMillis()))
            keepAudio(clipped.meta.id)
            return clipped.meta.id to true
        } catch (e: Throwable) {
            // Some addresses answer with a file rather than a page: take it that way. A page that could not be
            // saved (a full phone) is not tried again as a file.
            if (e is kotlinx.coroutines.CancellationException || isDoc) throw e
            if (e is java.io.IOException && e.message == app.obsiread.data.SaveWords.of(e)) throw e
            val before = had(app.obsiread.data.DocStore.idForUrl(url))
            val page = runCatching { addDocFromUrl(url) }.getOrNull()
            if (page != null) return page to !before
            throw e
        } finally {
            clipping.update { it - url }
        }
    }

    /** A short line at the bottom of the screen, from anywhere. */
    fun say(text: String) {
        appScope.launch(Dispatchers.Main) { android.widget.Toast.makeText(this@ObsiReadApp, text, android.widget.Toast.LENGTH_SHORT).show() }
    }

    /**
     * Saves shared or pasted words with no link as a note of their own, and returns its id. The first line,
     * when it is short, is its name.
     */
    suspend fun addNote(text: String): String = withContext(Dispatchers.IO) {
        val body = text.trim()
        if (body.isEmpty()) throw java.io.IOException("There is nothing to save.")
        val first = body.lineSequence().first().trim()
        val title = (if (first.length in 1..90) first else body.take(60).substringBeforeLast(' ') + "…").ifBlank { "A note" }
        val tmp = java.io.File(cacheDir, "note-" + System.nanoTime() + ".txt").apply { writeText(body) }
        val id = app.obsiread.data.DocStore.contentId("$title.txt", tmp)
        if (library.get(id) != null) { tmp.delete(); return@withContext id }
        val file = app.obsiread.data.DocStore.target(this@ObsiReadApp, id, "txt")
        tmp.copyTo(file, overwrite = true); tmp.delete()
        try { keepDoc(file, id, "txt", title, "") } catch (e: Throwable) { file.delete(); throw e }
    }

    /** Several links at once, one after another. Returns how many were new, already there, and failed. */
    suspend fun addLinks(urls: List<String>): Triple<Int, Int, Int> {
        var added = 0; var had = 0; var failed = 0
        for (u in urls.distinct()) runCatching { addLink(u) }
            .onSuccess { if (it.second) added++ else had++ }
            .onFailure { failed++ }
        return Triple(added, had, failed)
    }

    /**
     * Adds a document from its web address: downloads it, then reads it into the library. Its type comes
     * from what the server says and what is in the file, so an address like ".../pdf/2401.12345" works.
     */
    suspend fun addDocFromUrl(url: String): String? {
        val store = app.obsiread.data.DocStore
        val id = store.idForUrl(url)
        if (library.get(id) != null) return id
        val named = store.ext(url).takeIf { it in app.obsiread.doc.Docs.known }.orEmpty()
        clipping.update { it + (url to "Downloading the file…") }
        try {
            // Named by its address's type for now, so a page saved as .html is still taken.
            val file = java.io.File(store.dir(this), ".download-" + id + "." + named.ifBlank { "bin" })
            var type: String? = null
            val got = withContext(Dispatchers.IO) {
                store.download(url, file, client) { type = it }
            } ?: run { file.delete(); return null }
            return withContext(Dispatchers.Default) {
                try {
                    val ext = store.kindOf(got, named, type)
                    val kept = store.target(this@ObsiReadApp, id, ext)
                    kept.delete()
                    if (!got.renameTo(kept)) got.copyTo(kept, overwrite = true)
                    keepDoc(kept, id, ext, store.title(url, named), url)
                } catch (e: Throwable) {
                    // Nothing half made is left behind.
                    store.file(this@ObsiReadApp, id)?.delete()
                    store.pictureDir(this@ObsiReadApp, id).deleteRecursively()
                    throw e
                } finally {
                    got.delete()
                }
            }
        } finally {
            clipping.update { it - url }
        }
    }

    /**
     * Adds a document picked on the phone or shared from another app. Returns the article id, or throws
     * with a message that can be shown.
     */
    suspend fun addDocFromUri(uri: android.net.Uri, name: String?): String = addDocFrom(uri, name).first

    /**
     * Adds a note from the linked vault, picked by its place in the vault. It is linked to its file at once, so an
     * edit in Obsidian shows in the reader without any guessing by name. A note added before is only opened.
     */
    suspend fun addVaultNote(vault: String, path: String): String {
        val ref = vaults.index(vault)?.notes?.firstOrNull { it.path == path } ?: throw java.io.IOException("That note is not in the vault any more.")
        library.articles.value.firstOrNull { it.meta.vaultName == vault && it.meta.vaultPath.equals(path, ignoreCase = true) }?.let { return it.meta.id }
        val uri = android.net.Uri.parse(ref.uri)
        val id = addDocFrom(uri, path.substringAfterLast('/')).first
        val mtime = withContext(Dispatchers.IO) { VaultFiles.mtime(this@ObsiReadApp, uri) } ?: 0L
        library.edit(id) { it.copy(meta = it.meta.copy(vaultName = vault, vaultPath = ref.path, vaultMtime = mtime)) }
        return id
    }

    /**
     * Like [addDocFromUri], and says whether it is new: false when the file was in the library already.
     * With [toBooks] the file goes to the Books tab, whatever its type; one already in the library moves there.
     */
    suspend fun addDocFrom(uri: android.net.Uri, name: String?, toBooks: Boolean = false): Pair<String, Boolean> {
        val taken = withContext(Dispatchers.IO) { app.obsiread.data.DocStore.take(this@ObsiReadApp, uri, name) }
            ?: throw java.io.IOException("That file could not be read.")
        val (id, title, ext) = taken
        // An analysis book (from Analyze, in any Obsi app) replaces the earlier book of the same analysis.
        val analysis = if (ext == "epub") app.obsiread.data.DocStore.file(this, id)?.let { AnalysisBook.keyIn(it) } else null
        library.get(id)?.let { a ->
            if (toBooks && !a.meta.isBook) library.edit(id) { it.copy(meta = it.meta.copy(inBooks = true)) }
            if (analysis != null) bookPrefs.edit().putString("analysis:$analysis", id).apply()
            return id to false
        }
        return withContext(Dispatchers.Default) {
            // A file with no text is not kept on the phone.
            try {
                val file = app.obsiread.data.DocStore.file(this@ObsiReadApp, id) ?: throw java.io.IOException("That file could not be read.")
                val kept = keepDoc(file, id, ext, title, "", toBooks)
                if (analysis != null) replaceAnalysisBook(analysis, kept)
                kept to true
            } catch (e: Throwable) {
                app.obsiread.data.DocStore.file(this@ObsiReadApp, id)?.delete()
                app.obsiread.data.DocStore.pictureDir(this@ObsiReadApp, id).deleteRecursively()
                throw e
            }
        }
    }

    /**
     * Reads a document already in the folder into the library, and returns the article id. [toBooks] puts
     * it in the Books tab; a FictionBook or a comic always goes there.
     */
    private fun keepDoc(file: java.io.File, id: String, ext: String, title: String, url: String, toBooks: Boolean = false): String {
        val entry = app.obsiread.data.DocStore.entry(this, id, ext, title, url)
            ?: throw java.io.IOException("That file has no readable text.")
        val (meta, html) = entry.let { (m, h) -> m.copy(inBooks = toBooks || ext in setOf("fb2", "cbz")) to h }
        library.saveBody(meta.id, html)
        library.upsert(Article(meta = meta, addedAt = System.currentTimeMillis()))
        // A document can run to hundreds of pages, so its voice is made only when it is asked for.
        return meta.id
    }

    /**
     * The new book of an analysis takes the earlier one's place: your reading place, time read, highlights,
     * bookmarks and tags come across, and the earlier book goes.
     */
    private fun replaceAnalysisBook(key: String, id: String) {
        val old = bookPrefs.getString("analysis:$key", null)?.takeIf { it != id }
        bookPrefs.edit().putString("analysis:$key", id).apply()
        val was = old?.let { library.get(it) } ?: return
        library.edit(id) { a ->
            a.copy(
                positionSec = was.positionSec, readingSpot = was.readingSpot, readMs = was.readMs, startedAt = was.startedAt,
                playedAt = was.playedAt, highlights = was.highlights, bookmarks = was.bookmarks, tags = was.tags, pinned = was.pinned,
            )
        }
        removeVideo(old)
    }

    // ---------- books ----------

    private val bookPrefs by lazy { getSharedPreferences("books", MODE_PRIVATE) }

    /** What the Books tab is doing, like "Adding 3 of 40 books…". Null when it is idle. */
    val bookWork = MutableStateFlow<String?>(null)

    /** Book imports show as a job too, over every screen and as a notification. Their report box says what they did. */
    private fun showBookWork() {
        appScope.launch {
            bookWork.collect { t ->
                if (t == null) { app.obsi.core.WorkNotice.cancel(this@ObsiReadApp, "books"); return@collect }
                val m = Regex("""(\d+) of (\d+)""").find(t)
                app.obsi.core.WorkNotice.progress(
                    this@ObsiReadApp, "books", "Adding books", t.removeSuffix("…"),
                    m?.groupValues?.get(1)?.toInt()?.minus(1) ?: 0, m?.groupValues?.get(2)?.toInt() ?: 0,
                )
            }
        }
    }

    /** The phone folders you added books from. */
    fun bookFolders(): List<android.net.Uri> = bookPrefs.getStringSet("folders", emptySet()).orEmpty().map { android.net.Uri.parse(it) }

    /** Adds every EPUB in a phone folder and its folders, keeping their folder names. It is checked again for new books later. */
    suspend fun addBookFolder(tree: android.net.Uri): app.obsiread.data.FolderScan {
        runCatching { contentResolver.takePersistableUriPermission(tree, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        bookPrefs.edit().putStringSet("folders", bookPrefs.getStringSet("folders", emptySet()).orEmpty() + tree.toString()).apply()
        return scanBookFolder(tree)
    }

    /** Looks in every added folder for books that are new. */
    suspend fun rescanBookFolders(): app.obsiread.data.FolderScan {
        var n = app.obsiread.data.FolderScan()
        for (f in bookFolders()) n += runCatching { scanBookFolder(f) }.getOrElse { app.obsiread.data.FolderScan(unreadFolders = 1) }
        return n
    }

    fun forgetBookFolder(tree: android.net.Uri) {
        bookPrefs.edit().putStringSet("folders", bookPrefs.getStringSet("folders", emptySet()).orEmpty() - tree.toString()).apply()
        runCatching { contentResolver.releasePersistableUriPermission(tree, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    private val scanLock = kotlinx.coroutines.sync.Mutex()

    private suspend fun scanBookFolder(tree: android.net.Uri): app.obsiread.data.FolderScan = scanLock.withLock {
        library.awaitLoaded()
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(this@ObsiReadApp, tree)
                ?: return@withContext app.obsiread.data.FolderScan(unreadFolders = 1)
            // A folder whose permission was taken back lists as empty: say so, not "no new books".
            if (!root.canRead()) return@withContext app.obsiread.data.FolderScan(unreadFolders = 1)
            val found = ArrayList<Pair<androidx.documentfile.provider.DocumentFile, String>>()
            fun walk(dir: androidx.documentfile.provider.DocumentFile, path: String, depth: Int) {
                if (depth > 8) return
                for (f in dir.listFiles()) {
                    val name = f.name.orEmpty()
                    if (name.startsWith(".")) continue
                    if (f.isDirectory) walk(f, if (path.isEmpty()) name else "$path/$name", depth + 1)
                    else if (app.obsiread.doc.Docs.isBookName(name)) found += f to path
                }
            }
            val top = root.name.orEmpty().ifBlank { "Books" }
            walk(root, top, 0)
            val fk = app.obsiread.data.FolderKeys
            val skipped = bookPrefs.getStringSet("skipped", emptySet()).orEmpty().map { fk.base(it) }.toSet()
            // Books that could not be read are tried again only when their file changes.
            val broken = bookPrefs.getStringSet("broken", emptySet()).orEmpty()
            // The books from folders, by their file (without its size), so a changed file is the same book.
            val known = library.articles.value.filter { it.meta.source.isNotEmpty() }.associateBy { fk.base(it.meta.source) }
            val fresh = ArrayList<Pair<androidx.documentfile.provider.DocumentFile, String>>()
            val changed = ArrayList<Pair<androidx.documentfile.provider.DocumentFile, Article>>()
            for ((f, shelf) in found) {
                val k = key(tree, f)
                val b = fk.base(k)
                val had = known[b]
                when {
                    b in skipped -> {}
                    had != null -> if (had.meta.source != k) changed += f to had
                    brokenKey(tree, f) !in broken -> fresh += f to shelf
                }
            }
            var added = 0
            var already = 0
            var updated = 0
            val failed = ArrayList<String>()
            val newlyBroken = HashSet<String>()
            val work = fresh.size + changed.size
            // Only real work shows as a job and a notification. A check that finds nothing new stays quiet.
            try {
                fresh.forEachIndexed { i, (f, shelf) ->
                    bookWork.value = "Adding ${i + 1} of $work books…"
                    runCatching {
                        val (id, isNew) = addDocFrom(f.uri, f.name, toBooks = true)
                        // A book already here keeps its folder; it is only marked as from this folder, so it is not looked at again.
                        library.edit(id) { it.copy(meta = it.meta.copy(shelf = if (isNew) shelf else it.meta.shelf, source = key(tree, f))) }
                        if (isNew) added++ else already++
                    }.onFailure {
                        failed += f.name.orEmpty().ifBlank { "A book" }
                        newlyBroken += brokenKey(tree, f)
                    }
                }
                // A file that changed (new details from Calibre, a new copy synced in) is read again into the same
                // book, so its place and highlights stay.
                changed.forEachIndexed { i, (f, a) ->
                    bookWork.value = "Adding ${fresh.size + i + 1} of $work books…"
                    runCatching {
                        withContext(Dispatchers.IO) { app.obsiread.data.DocStore.copy(this@ObsiReadApp, f.uri, a.meta.id, a.meta.docExt) }
                            ?: throw java.io.IOException("That file could not be read.")
                        library.get(a.meta.id)?.let { rebuildDoc(it) }
                        library.edit(a.meta.id) { it.copy(meta = it.meta.copy(source = key(tree, f))) }
                        updated++
                    }.onFailure {
                        // Marked as seen, so a file that will not read is not tried at every check.
                        library.edit(a.meta.id) { it.copy(meta = it.meta.copy(source = key(tree, f))) }
                        failed += f.name.orEmpty().ifBlank { "A book" }
                    }
                }
            } finally {
                if (work > 0) bookWork.value = null
            }
            if (newlyBroken.isNotEmpty()) bookPrefs.edit().putStringSet("broken", broken + newlyBroken).apply()
            app.obsiread.data.FolderScan(added, already, failed, updated = updated)
        }
    }

    /** A book file that could not be read, as it is now. A changed file has another key, so it is tried again. */
    private fun brokenKey(tree: android.net.Uri, f: androidx.documentfile.provider.DocumentFile) = key(tree, f) + "|" + f.lastModified()

    /** Names a book file in an added folder and its size, so the same file is never added twice and a changed one is seen. */
    private fun key(tree: android.net.Uri, f: androidx.documentfile.provider.DocumentFile) = app.obsiread.data.FolderKeys.key(tree.toString(), f.uri.toString(), f.length())

    /** The book types Readest backs up that this app reads. */
    private val readestTypes = setOf("epub", "pdf", "fb2", "cbz", "txt")

    /** Puts a book in a folder of the Books tab. */
    fun setShelf(id: String, shelf: String) = library.edit(id) { it.copy(meta = it.meta.copy(shelf = shelf.trim('/').trim())) }

    /**
     * The books in a .zip, copied out to the phone, in name order, so books named "01 …", "02 …"
     * come in that order. Each one is added like a book you picked.
     */
    fun unzipBooks(uri: android.net.Uri, dir: java.io.File = zipDir(), skipped: MutableList<String>? = null): List<Pair<android.net.Uri, String>> {
        dir.mkdirs()
        val out = ArrayList<Pair<android.net.Uri, String>>()
        contentResolver.openInputStream(uri)!!.use { raw ->
            java.util.zip.ZipInputStream(raw).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val name = e.name.replace('\\', '/').substringAfterLast('/')
                    if (e.isDirectory || name.startsWith(".") || e.name.startsWith("__MACOSX")) continue
                    // Books of every type come in. Anything else is named in the report.
                    if (!app.obsiread.doc.Docs.isBookName(name)) { skipped?.add(name); continue }
                    // Each book in its own folder: two books with one name in different folders of the zip both come in.
                    val f = java.io.File(java.io.File(dir, out.size.toString()).apply { mkdirs() }, name)
                    f.outputStream().use { zip.copyTo(it) }
                    out += android.net.Uri.fromFile(f) to name
                }
            }
        }
        return out.sortedBy { it.second.lowercase() }
    }

    /** A new folder for the books taken out of one .zip. Delete it when they are added. */
    fun zipDir(): java.io.File = java.io.File(cacheDir, "zip-books/" + System.nanoTime())

    /** What an import from Readest did. [skipped] counts books by a type this app cannot read, like "mobi". */
    data class ReadestResult(
        val added: Int, val placed: Int, val finished: Int, val skipped: Map<String, Int>, val missing: Int, val total: Int,
        val highlights: Int = 0, val bookmarks: Int = 0, val lost: Int = 0, val notes: Int = 0,
        /** Highlights in the backup for the books here, those already here, and books whose highlights could not be read. */
        val found: Int = 0, val already: Int = 0, val failed: Int = 0,
        /** Books whose file was in the backup but could not be read. */
        val unreadable: Int = 0,
    )

    /**
     * Takes in a Readest backup zip: books that are not here yet are added (in their Readest group as
     * a folder), and each book opens at the place you were in Readest. Books you finished there are
     * marked done. A place you read to later in this app is kept.
     */
    suspend fun importReadest(uri: android.net.Uri, keepFolders: Boolean = true): ReadestResult = withContext(Dispatchers.IO) {
        val rd = app.obsiread.data.ReadestImport
        library.awaitLoaded()
        bookWork.value = "Reading the Readest backup…"
        val zipFile = java.io.File(cacheDir, "readest-import.zip")
        try {
            contentResolver.openInputStream(uri)?.use { i -> zipFile.outputStream().use { o -> i.copyTo(o) } }
                ?: throw java.io.IOException("That file could not be read.")
            java.util.zip.ZipFile(zipFile).use { zip ->
                fun text(name: String) = zip.getEntry(name)?.let { e -> zip.getInputStream(e).use { it.readBytes().toString(Charsets.UTF_8) } }
                val books = text("library.json")?.let { rd.library(it) }
                    ?: throw java.io.IOException("This is not a Readest backup. It has no library.json.")
                // The books already here, by their Readest fingerprint and by name.
                val mine = library.articles.value.filter { it.meta.doc && it.meta.docExt in readestTypes }
                val byPrint = HashMap<String, String>()
                val byName = HashMap<String, String>()
                // A name alone ("Collected Poems") finds a book only when no other book here has it.
                val titleCount = mine.groupingBy { rd.key(it.meta.title) }.eachCount()
                for (a in mine) {
                    app.obsiread.data.DocStore.file(this@ObsiReadApp, a.meta.id)?.let { f -> rd.fingerprints(f).forEach { byPrint[it] = a.meta.id } }
                    byName.putIfAbsent(rd.key(a.meta.title, a.meta.author), a.meta.id)
                    if (titleCount[rd.key(a.meta.title)] == 1) byName.putIfAbsent(rd.key(a.meta.title), a.meta.id)
                }
                val entries = zip.entries().asSequence().map { it.name }.toList()
                var added = 0; var placed = 0; var finished = 0; var missing = 0; var unreadable = 0
                var marks = 0; var bookmarks = 0; var lost = 0; var notesAdded = 0; var found = 0; var already = 0; var failed = 0
                val skipped = sortedMapOf<String, Int>()
                books.forEachIndexed { n, b ->
                    bookWork.value = "Importing ${n + 1} of ${books.size} books…"
                    val ext = b.format
                    if (ext !in readestTypes) {
                        val k = ext.ifBlank { "other" }
                        skipped[k] = (skipped[k] ?: 0) + 1
                        return@forEachIndexed
                    }
                    var id = byPrint[b.hash] ?: byName[rd.key(b.title, b.author)] ?: byName[rd.key(b.title)]
                    if (id == null) {
                        val entry = entries.firstOrNull { it.startsWith(b.hash + "/") && it.endsWith(".$ext", true) }
                        if (entry == null) { missing++; return@forEachIndexed }
                        val newId = "rd" + b.hash.take(14)
                        if (library.get(newId) == null) {
                            val target = app.obsiread.data.DocStore.target(this@ObsiReadApp, newId, ext)
                            zip.getInputStream(zip.getEntry(entry)).use { i -> target.outputStream().use { o -> i.copyTo(o) } }
                            val name = b.title.ifBlank { entry.substringAfterLast('/').substringBeforeLast('.') }
                            // A book from Readest is a book here too, whatever its type.
                            if (runCatching { keepDoc(target, newId, ext, name, "", toBooks = true) }.isFailure) {
                                target.delete(); app.obsiread.data.DocStore.pictureDir(this@ObsiReadApp, newId).deleteRecursively()
                                unreadable++; return@forEachIndexed
                            }
                            if (keepFolders && b.group.isNotBlank()) setShelf(newId, b.group)
                            added++
                        }
                        id = newId
                    }
                    // A book already here that is in no folder goes into its Readest group.
                    if (keepFolders && b.group.isNotBlank() && library.get(id)?.meta?.shelf.isNullOrBlank()) setShelf(id, b.group)
                    val a = library.get(id) ?: return@forEachIndexed
                    val file = app.obsiread.data.DocStore.file(this@ObsiReadApp, id)
                    val config = text("${b.hash}/config.json")
                    val place = config?.let { rd.place(it) }
                    val at = place?.updatedAt?.takeIf { it > 0 } ?: b.updatedAt
                    // The book's chapters are read once, for its place and its highlights both.
                    val chapters = lazy { file?.let { readestChapters(a, it) } }
                    val word = file?.let { f -> runCatching { wordForReadest(a, f, place, b.progress) { chapters.value } }.getOrNull() }
                    // Readest's place wins unless you read on here after it.
                    if (word != null && word > 0 && (a.positionSec <= 0 || a.playedAt < at)) {
                        library.edit(id) { it.copy(positionSec = word.toDouble(), playedAt = maxOf(it.playedAt, at), startedAt = if (it.startedAt > 0) it.startedAt else at) }
                        placed++
                    }
                    val notes = config?.let { rd.notes(it) }.orEmpty()
                    if (notes.isNotEmpty() && file == null) { failed++; found += notes.count { !it.bookmark } }
                    if (notes.isNotEmpty() && file != null) {
                        // One book that cannot be read does not stop the others.
                        val m = runCatching { readestMarks(id, file, notes, b.progress) { chapters.value } }.getOrElse { failed++; ReadestMarks(found = notes.count { !it.bookmark }) }
                        marks += m.highlights; bookmarks += m.bookmarks; lost += m.lost; notesAdded += m.notes; found += m.found; already += m.already
                    }
                    if (b.finished && !a.done) {
                        library.edit(id) { it.copy(doneAt = if (b.finishedAt > 0) b.finishedAt else System.currentTimeMillis()) }
                        finished++
                    }
                }
                ReadestResult(added, placed, finished, skipped, missing, books.size, marks, bookmarks, lost, notesAdded, found, already, failed, unreadable)
            }
        } finally {
            zipFile.delete()
            bookWork.value = null
        }
    }

    /**
     * Puts a book's Readest highlights, notes and bookmarks on its words here. A highlight is found by its own
     * text, at the copy nearest to its Readest place. One brought in before is not added again.
     * Gives the number of highlights and bookmarks added, and the number of highlights whose text was not found.
     */
    data class ReadestMarks(val highlights: Int = 0, val bookmarks: Int = 0, val lost: Int = 0, val notes: Int = 0, val found: Int = 0, val already: Int = 0)

    private fun readestMarks(
        id: String, file: java.io.File, notes: List<app.obsiread.data.ReadestImport.Note>, libraryPages: Pair<Int, Int>?,
        bookChapters: () -> List<Pair<Int, Int>>?,
    ): ReadestMarks {
        val a = library.get(id) ?: error("The book is gone.")
        val body = library.loadBody(id) ?: error("The book has no text.")
        val doc = ArticleDoc.cached(id, library.bodyVersion(id), a.meta.title, app.obsiread.ui.bylineOf(a.meta), a.meta.image) { body }!!.doc
        val total = doc.words.size
        if (total == 0) error("The book has no words.")
        val finder = app.obsi.core.data.Highlights.Finder(doc.words.indices.map { doc.plainText(it, it) })
        val chapters by lazy { bookChapters() }
        fun near(cfi: String): Int? = readestWord(a, file, cfi, chapters, libraryPages, total)
        val have = a.bookmarks.map { it.id }.toHashSet()
        // A highlight already here, by its Readest id or by its words. Its Readest note is added to it.
        val byKey = a.highlights.associateBy { it.id }
        val byRange = a.highlights.filter { it.w0 >= 0 }.associateBy { it.w0..it.w1 }
        val ranges = byRange.keys.toHashSet()
        val notes2 = HashMap<String, String>()
        fun addNote(h: app.obsi.core.data.Highlight, note: String) {
            val now = notes2[h.id] ?: h.note
            val merged = app.obsiread.data.ReadestImport.mergeNote(now, note)
            if (merged != now) notes2[h.id] = merged
        }
        val newMarks = ArrayList<app.obsi.core.data.Highlight>()
        val newBookmarks = ArrayList<app.obsi.core.data.Bookmark>()
        var lost = 0
        var found = 0
        var already = 0
        // A Readest note saved apart from its highlight (older Readest) finds it by its place.
        val byCfi = HashMap<String, app.obsi.core.data.Highlight>()
        for (n in notes) {
            if (!n.bookmark) found++
            val key = "readest-" + n.id.ifBlank { n.cfi.hashCode().toString() }
            byKey[key]?.let { already++; byCfi[n.cfi] = it; addNote(it, n.note); continue }
            if (n.bookmark) {
                if (key in have) continue
                val w = near(n.cfi) ?: continue
                val words = doc.plainText(w, (w + 12).coerceAtMost(total - 1)).trim().split(' ').take(9).joinToString(" ")
                newBookmarks += app.obsi.core.data.Bookmark(id = key, word = w, label = "“$words…”", createdAt = n.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis())
                continue
            }
            if (n.text.isBlank()) {
                byCfi[n.cfi]?.let { addNote(it, n.note); already++; continue }
            }
            val r = n.text.takeIf { it.isNotBlank() }?.let { finder.find(it, near(n.cfi) ?: 0) }
            if (r == null) { lost++; continue }
            if (r in ranges) {
                already++
                (byRange[r] ?: newMarks.firstOrNull { it.w0 == r.first && it.w1 == r.last })?.let { byCfi[n.cfi] = it; addNote(it, n.note) }
                continue
            }
            ranges += r
            newMarks += app.obsi.core.data.Highlight(
                id = key, startSec = r.first.toDouble(), endSec = (r.last + 1).toDouble(), text = doc.plainText(r.first, r.last),
                note = n.note, color = n.color, w0 = r.first, w1 = r.last, style = n.style,
                createdAt = n.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
            ).also { byCfi[n.cfi] = it }
        }
        if (newMarks.isNotEmpty() || newBookmarks.isNotEmpty() || notes2.isNotEmpty()) {
            library.edit(id) { v ->
                v.copy(
                    highlights = (v.highlights.map { h -> notes2[h.id]?.let { h.copy(note = it) } ?: h } + newMarks.map { h -> notes2[h.id]?.let { h.copy(note = it) } ?: h }).sortedWith(compareBy({ it.startSec }, { -it.endSec })),
                    bookmarks = (v.bookmarks + newBookmarks).sortedBy { it.word },
                )
            }
        }
        return ReadestMarks(newMarks.size, newBookmarks.size, lost, notes2.keys.count { k -> newMarks.none { it.id == k } }, found, already)
    }

    /** Each chapter of an EPUB, by its reading-order place, with its number of words. Null for a PDF. */
    private fun readestChapters(a: Article, file: java.io.File): List<Pair<Int, Int>>? {
        if (a.meta.docExt != "epub") return null
        // One book too big to read is left out; the rest of the import goes on.
        val book = runCatching { app.obsi.core.data.Epub.read(file, app.obsiread.data.DocStore.pictureDir(this, a.meta.id)) }.getOrNull() ?: return null
        return book.chapters.map { it.spine to app.obsiread.data.Markdown.from(it.html).split(Regex("\\s+")).count { w -> w.isNotBlank() } }
    }

    /** The word, out of [total], that a Readest CFI falls on. For a PDF the CFI's page is used. */
    private fun readestWord(a: Article, file: java.io.File, cfi: String, chapters: List<Pair<Int, Int>>?, libraryPages: Pair<Int, Int>?, total: Int): Int? {
        if (cfi.isBlank()) return null
        if (chapters != null) {
            val p = app.obsi.core.data.Epub.cfiPlace(file, cfi) ?: return null
            val sum = chapters.sumOf { it.second }
            if (sum <= 0) return null
            return (app.obsiread.data.ReadestImport.word(chapters, p.first, p.second).toLong() * total / sum).toInt().coerceIn(0, total - 1)
        }
        // A PDF: the step before "!" is the page. Other types have no place this app can find.
        if (a.meta.docExt != "pdf") return null
        val step = Regex("^(?:epubcfi\\()?/6/(\\d+)").find(cfi.trim())?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val pages = libraryPages?.second?.takeIf { it > 0 } ?: return null
        return ((step / 2 - 1).toDouble() / pages * total).toInt().coerceIn(0, total - 1)
    }

    /** The word in this app's text that a Readest place falls on, or null when it cannot be worked out. */
    private fun wordForReadest(
        a: Article, file: java.io.File, place: app.obsiread.data.ReadestImport.Place?, libraryPages: Pair<Int, Int>?,
        bookChapters: () -> List<Pair<Int, Int>>?,
    ): Int? {
        val rd = app.obsiread.data.ReadestImport
        val total = a.meta.words
        if (total <= 0) return null
        val loc = place?.location.orEmpty()
        if (a.meta.docExt == "epub" && loc.isNotBlank()) {
            val cfi = app.obsi.core.data.Epub.cfiPlace(file, loc)
            val chapters = cfi?.let { bookChapters() }
            if (cfi != null && chapters != null) {
                val sum = chapters.sumOf { it.second }
                if (sum > 0) return (rd.word(chapters, cfi.first, cfi.second).toLong() * total / sum).toInt().coerceIn(0, total - 1)
            }
        }
        val frac = rd.fraction(place?.progress) ?: rd.fraction(libraryPages) ?: return null
        return (frac * total).toInt().coerceIn(0, total - 1)
    }

    /**
     * Books made by an older book reader are read again from their file. A book with highlights is only
     * changed when its words come out the same, so no highlight moves.
     */
    private suspend fun upgradeBooks() {
        library.awaitLoaded()
        library.articles.value.filter {
            it.meta.isBook && it.meta.docExt in setOf("epub", "fb2", "cbz") && it.meta.bookVer < app.obsiread.data.DocStore.BOOK_VER ||
                it.highlights.isEmpty() && it.meta.doc && it.meta.docExt.lowercase() in setOf("md", "markdown") && it.meta.bookVer < app.obsiread.data.DocStore.NOTE_VER
        }.forEach { a ->
            runCatching {
                val entry = withContext(Dispatchers.Default) {
                    app.obsiread.data.DocStore.entry(this@ObsiReadApp, a.meta.id, a.meta.docExt, a.meta.title, a.meta.url)
                } ?: return@runCatching
                val (meta, html) = entry
                // Counted as the reader counts, which is the count the book keeps once it has been opened.
                val shown = meta.copy(id = a.meta.id).keepEdits(a.meta)
                val readerWords = withContext(Dispatchers.Default) {
                    runCatching { ArticleDoc.cached(a.meta.id, html, shown.title, app.obsiread.ui.bylineOf(shown), shown.image).doc.words.size }.getOrDefault(0)
                }.takeIf { it > 0 } ?: meta.words
                if (a.highlights.isNotEmpty() && meta.words != a.meta.words && readerWords != a.meta.words) {
                    // Different words: keep the old text, and do not try again.
                    library.edit(a.meta.id) { it.copy(meta = it.meta.copy(bookVer = meta.bookVer)) }
                    return@runCatching
                }
                library.saveBody(a.meta.id, html)
                forgetIndex(a.meta.id)
                // A book read again keeps its place: every place moves by its share of the way through.
                library.edit(a.meta.id) {
                    val fresh = meta.copy(id = a.meta.id, shelf = it.meta.shelf, source = it.meta.source, inBooks = it.meta.inBooks, words = readerWords).keepEdits(it.meta)
                    app.obsiread.data.PlaceGuard.rescale(it, it.meta.words, fresh.words).copy(meta = fresh)
                }
            }
        }
    }

    /**
     * Reads a document again, from the file already on the phone. Throws [app.obsiread.data.MissingFile] when
     * the file is gone, so the reader can offer to pick it again.
     */
    private suspend fun rebuildDoc(a: Article) {
        if (app.obsiread.data.DocStore.file(this, a.meta.id) == null) {
            throw app.obsiread.data.MissingFile(if (a.meta.isBook) "This book's file is not on this phone." else "This file is not on this phone.")
        }
        val entry = withContext(Dispatchers.Default) {
            app.obsiread.data.DocStore.entry(this@ObsiReadApp, a.meta.id, a.meta.docExt, a.meta.title, a.meta.url)
        } ?: throw java.io.IOException("That file has no readable text.")
        val (meta, html) = entry
        saveReread(a.meta.id, meta, html)
    }

    // ---------- notes from the vault ----------

    /** The id of a note that was just brought up to date from the vault, so an open reader shows the new text. */
    val noteUpdated = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 8)
    private val noteLock = kotlinx.coroutines.sync.Mutex()
    /** Notes with no match in the vault, and the vault scan they were looked for in, so they are not looked for every time. */
    private val noVaultNote = java.util.concurrent.ConcurrentHashMap<String, Long>()

    private fun isNote(a: Article) = a.meta.doc && a.meta.docExt.lowercase() in setOf("md", "markdown")

    /**
     * Finds the vault note a note in the library was read from: the same name, and the same text (or, when only one
     * note has the name, the same start, for a note edited since). Never by name alone, so another file that
     * happens to share a name is never read in its place.
     */
    private fun linkVaultNote(a: Article): Article? {
        val scans = vaults.indexes.value.values.sumOf { it.scannedAt }
        if (noVaultNote[a.meta.id] == scans) return null
        val mine = app.obsiread.data.DocStore.file(this, a.meta.id)?.let { runCatching { it.readBytes() }.getOrNull() } ?: return null
        val name = a.meta.title.trim()
        val hits = vaults.indexes.value.flatMap { (v, idx) ->
            idx.notes.filter { it.path.substringAfterLast('/').removeSuffix(".md").equals(name, ignoreCase = true) }.map { v to it }
        }
        fun bytes(r: NoteRef) = runCatching { contentResolver.openInputStream(android.net.Uri.parse(r.uri))?.use { it.readBytes() } }.getOrNull()
        val exact = hits.firstOrNull { bytes(it.second)?.contentEquals(mine) == true }
        val head = minOf(300, mine.size)
        val close = exact ?: hits.singleOrNull()?.takeIf { h -> bytes(h.second)?.let { it.size >= head && it.copyOf(head).contentEquals(mine.copyOf(head)) } == true }
        if (close == null) { noVaultNote[a.meta.id] = scans; return null }
        val (v, ref) = close
        // The same text: up to date now. Edited since: it is read again at once.
        val mtime = if (exact != null) VaultFiles.mtime(this, android.net.Uri.parse(ref.uri)) ?: 0L else 0L
        library.edit(a.meta.id) { it.copy(meta = it.meta.copy(vaultName = v, vaultPath = ref.path, vaultMtime = mtime)) }
        return library.get(a.meta.id)
    }

    /**
     * Brings a note read from the vault up to date. When its file, or a picture or drawing in it, changed in the vault,
     * the note is read again: highlights move with their words, your place stays, and saved audio is made again for
     * the changed sentences only. True when it changed. When nothing changed it costs one look at the file's date,
     * so the reader runs it every few seconds.
     */
    suspend fun syncVaultNote(id: String): Boolean = withContext(Dispatchers.IO) {
        val first = library.get(id)?.takeIf { isNote(it) } ?: return@withContext false
        if (!noteLock.tryLock()) return@withContext false
        try {
            val a = if (first.meta.vaultPath.isBlank()) linkVaultNote(first) ?: return@withContext false else first
            val ref = vaults.indexes.value[a.meta.vaultName]?.notes?.firstOrNull { it.path.equals(a.meta.vaultPath, ignoreCase = true) }
                ?: return@withContext false
            val uri = android.net.Uri.parse(ref.uri)
            val mtime = VaultFiles.mtime(this@ObsiReadApp, uri) ?: return@withContext false
            val dir = app.obsiread.data.DocStore.pictureDir(this@ObsiReadApp, id)
            val pictures = VaultFiles.changedSources(this@ObsiReadApp, dir)
            if (mtime == a.meta.vaultMtime && pictures.isEmpty()) return@withContext false
            if (mtime != a.meta.vaultMtime) app.obsiread.data.DocStore.copy(this@ObsiReadApp, uri, id, a.meta.docExt) ?: return@withContext false
            VaultFiles.forget(dir, pictures)
            rebuildDoc(a)
            library.edit(id) { it.copy(meta = it.meta.copy(vaultMtime = mtime)) }
            noteUpdated.tryEmit(id)
            app.obsi.core.speech.ReadAloud.peek()?.let { listen ->
                if (listen.hasKept(id)) listenDoc(id)?.let { listen.keep(it, prune = true) }
            }
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            android.util.Log.w("ObsiRead", "Could not bring the note up to date", e)
            false
        } finally {
            noteLock.unlock()
        }
    }

    /** Brings every note read from the vault up to date, as when the app comes back to the front. */
    suspend fun syncVaultNotes() {
        library.articles.value.filter { isNote(it) && it.meta.vaultPath.isNotBlank() }.forEach { syncVaultNote(it.meta.id) }
    }

    /** Puts a file you picked in place of a book or document whose own file is gone, then reads it again. */
    suspend fun replaceDocFile(id: String, uri: android.net.Uri) {
        val a = library.get(id) ?: return
        withContext(Dispatchers.IO) {
            app.obsiread.data.DocStore.copy(this@ObsiReadApp, uri, id, a.meta.docExt)
        } ?: throw java.io.IOException("That file could not be read.")
        rebuildDoc(a)
    }

    /**
     * Saves the new text of a page or file read again. Highlights move to where their words are now,
     * every place keeps its spot in the text, and details you set by hand stay.
     */
    private suspend fun saveReread(id: String, meta: app.obsiread.data.ArticleMeta, html: String) = withContext(Dispatchers.Default) {
        val before = library.get(id) ?: return@withContext
        library.saveBody(id, html)
        // Laid out as the reader lays it out, so the word numbers are the reader's.
        val shown = meta.copy(id = id, shelf = before.meta.shelf, source = before.meta.source, inBooks = before.meta.inBooks).keepEdits(before.meta)
        val built = runCatching { ArticleDoc.cached(id, library.bodyVersion(id), shown.title, app.obsiread.ui.bylineOf(shown), shown.image) { html } }.getOrNull()
        val words = built?.doc?.words.orEmpty()
        val moved = if (built != null && before.highlights.any { it.w0 >= 0 }) {
            val texts = words.map { built.doc.text.substring(it.charStart, it.charEnd) }
            Highlights.reanchor(before.highlights, texts)
        } else null
        library.edit(id) { cur ->
            // The reader's own word count, so progress matches what you read.
            val counted = words.size.takeIf { it > 0 } ?: meta.words
            val fresh = meta.copy(id = id, shelf = cur.meta.shelf, source = cur.meta.source, inBooks = cur.meta.inBooks, words = counted).keepEdits(cur.meta)
            val placed = app.obsiread.data.PlaceGuard.rescale(cur, cur.meta.words, fresh.words)
            placed.copy(
                meta = fresh,
                highlights = app.obsiread.data.Reread.moveHighlights(cur.highlights, moved) { w -> words.getOrNull(w)?.start ?: ((words.lastOrNull()?.start ?: 0.0) + 1.0) },
            )
        }
        if (built != null) indexWords(id, built)
    }

    /** Keeps the words of a page or file for full-text search, numbered as the reader numbers them. */
    fun indexWords(id: String, built: ArticleDoc.Built) {
        runCatching { textIndex.putFile(id, listOf(wordsOf(built))) }
    }

    /** True when search has no words kept for [id], or kept them before its text last changed. */
    fun indexStale(id: String): Boolean = indexFile(id).let { !it.exists() || it.lastModified() < library.bodyStamp(id) }

    private fun indexFile(id: String) = java.io.File(filesDir, "text-index/$id.txt")

    /** Search forgets the words of [id], after its text changed or it was removed. */
    private fun forgetIndex(id: String) {
        indexFile(id).delete()
        textIndex.drop(id)
    }

    private fun wordsOf(built: ArticleDoc.Built): String {
        val d = built.doc
        val sb = StringBuilder(d.text.length)
        for (w in d.words) { if (sb.isNotEmpty()) sb.append(' '); sb.append(d.text, w.charStart, w.charEnd) }
        return sb.toString()
    }

    /** The text search reads for an item it has no words kept for. They are kept from now on. Off the main thread only. */
    private fun indexText(id: String): String? {
        val a = library.get(id) ?: return null
        val built = runCatching {
            ArticleDoc.cached(id, library.bodyVersion(id), a.meta.title, app.obsiread.ui.bylineOf(a.meta), a.meta.image) { library.loadBody(id) }
        }.getOrNull() ?: return null
        val text = wordsOf(built)
        runCatching { textIndex.putFile(id, listOf(text)) }
        return text
    }

    /** Saves the details you set for a book, and its tags. Covers you picked and no longer use are deleted. */
    fun editBook(id: String, meta: app.obsiread.data.ArticleMeta, tags: List<String>) {
        library.edit(id) { it.copy(meta = meta.copy(id = id, edited = true), tags = tags) }
        val dir = app.obsiread.data.DocStore.pictureDir(this, id)
        dir.listFiles()?.filter { it.name.startsWith(OWN_COVER) && android.net.Uri.fromFile(it).toString() != meta.image }?.forEach { it.delete() }
    }

    /**
     * Saves an article's name and picture. [page] is the picture the page came with, kept so it can come back.
     * A picture you picked and no longer use is deleted.
     */
    fun editArticle(id: String, title: String, image: String, page: String) {
        // A picture you picked is never kept as the page's own.
        val own = page.takeUnless { "/own-cover-" in it }.orEmpty()
        library.edit(id) { it.copy(meta = it.meta.copy(title = title, image = image, pageImage = own, edited = true)) }
        val dir = app.obsiread.data.DocStore.pictureDir(this, id)
        dir.listFiles()?.filter { it.name.startsWith(OWN_COVER) && android.net.Uri.fromFile(it).toString() != image }?.forEach { it.delete() }
    }

    /** What the book file says about itself, or null when it cannot be read. */
    suspend fun bookDetails(id: String): app.obsi.core.data.Epub.Details? = withContext(Dispatchers.IO) {
        app.obsiread.data.DocStore.file(this@ObsiReadApp, id)?.let { app.obsi.core.data.Epub.details(it) }
    }

    /** Books online that match, for Auto on Edit the book. */
    suspend fun lookUpBook(title: String, author: String, isbn: String, language: String) = app.obsi.core.data.BookLookup.search(client, title, author, isbn, language)

    /** Saves a cover from the internet next to the book. Returns its address, or null. */
    suspend fun takeCoverFrom(id: String, url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = app.obsiread.data.DocStore.pictureDir(this@ObsiReadApp, id).apply { mkdirs() }
            val f = java.io.File(dir, OWN_COVER + System.currentTimeMillis() + ".img")
            client.newCall(okhttp3.Request.Builder().url(url).header("User-Agent", "ObsiRead (Android)").build()).execute().use { r ->
                if (!r.isSuccessful) return@runCatching null
                r.body!!.byteStream().use { i -> f.outputStream().use { i.copyTo(it) } }
            }
            // Open Library sends a 1-pixel picture when it has no cover.
            if (f.length() < 1_000L) { f.delete(); null } else android.net.Uri.fromFile(f).toString()
        }.getOrNull()
    }

    /** Copies a picture you picked on the phone next to the book, as its cover. Returns its address, or null. */
    suspend fun takeCover(id: String, picked: android.net.Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = app.obsiread.data.DocStore.pictureDir(this@ObsiReadApp, id).apply { mkdirs() }
            val f = java.io.File(dir, OWN_COVER + System.currentTimeMillis() + ".img")
            contentResolver.openInputStream(picked)!!.use { i -> f.outputStream().use { i.copyTo(it) } }
            if (f.length() == 0L) { f.delete(); null } else android.net.Uri.fromFile(f).toString()
        }.getOrNull()
    }

    /** The cover inside the book file, or blank when it has none. */
    suspend fun bookOwnCover(id: String): String = withContext(Dispatchers.IO) {
        runCatching {
            val file = app.obsiread.data.DocStore.file(this@ObsiReadApp, id) ?: return@runCatching ""
            val dir = app.obsiread.data.DocStore.pictureDir(this@ObsiReadApp, id)
            // Only the cover is read, not the whole book.
            val cover = when (library.get(id)?.meta?.docExt) {
                "fb2" -> app.obsi.core.doc.Fb2.read(file, dir)?.cover
                "cbz" -> dir.listFiles()?.filter { it.name.startsWith("cbz-") }?.minByOrNull { it.name }
                else -> app.obsi.core.data.Epub.cover(file, dir)
            }
            cover?.let { android.net.Uri.fromFile(it).toString() }.orEmpty()
        }.getOrDefault("")
    }


    /** Saves a page Defuddle already read, from the app's own browser. Returns the article id. */
    suspend fun addFound(found: String, url: String): String {
        val clipped = withContext(Dispatchers.Default) { Clipper.fromDefuddle(found, url) }
        library.get(clipped.meta.id)?.let {
            // Read again by hand: keep the highlights, take the new text.
            saveReread(it.meta.id, clipped.meta, clipped.html)
            return it.meta.id
        }
        withContext(Dispatchers.IO) { library.saveBody(clipped.meta.id, clipped.html) }
        library.upsert(Article(meta = clipped.meta, addedAt = System.currentTimeMillis()))
        keepAudio(clipped.meta.id)
        return clipped.meta.id
    }

    /** Reads the page again, for an article that changed. Highlights stay by their words. */
    suspend fun refresh(id: String) {
        val a = library.get(id) ?: return
        // A PDF does not change on the web: read the file that is already here.
        if (a.meta.doc) return rebuildDoc(a)
        val found = app.obsiread.web.WebReader(this).read(a.meta.url)
        val clipped = withContext(Dispatchers.Default) { Clipper.fromDefuddle(found, a.meta.url) }
        saveReread(id, clipped.meta, clipped.html)
        // A waiting link read by hand: its text is here now, so it waits no more.
        if ((library.get(id)?.waitingSince ?: 0L) > 0L) library.edit(id) { it.copy(waitingSince = 0L) }
    }

    /**
     * Takes an article off this phone: queue, playlists and library. Safe from any thread: the voice is
     * stopped on the main thread (the player lives there), and files are deleted off it.
     */
    fun removeVideo(id: String) {
        // Read before it is gone: a book from an added folder is not added back the next time the folder is checked.
        val source = library.get(id)?.meta?.source.orEmpty()
        queue.remove(id)
        playlists.all.value.filter { id in it.videoIds }.forEach { playlists.removeVideo(it.id, id) }
        library.remove(id)
        if (source.isNotEmpty()) {
            bookPrefs.edit().putStringSet("skipped", bookPrefs.getStringSet("skipped", emptySet()).orEmpty() + source).apply()
        }
        // Its saved audio goes too. The player may only be touched on the main thread.
        appScope.launch(Dispatchers.Main) {
            val listen = app.obsi.core.speech.ReadAloud.peek()
            if (listen != null) {
                if (listen.ui.value.docId == id) listen.stop()
                withContext(Dispatchers.IO) { listen.removeKept(id) }
            } else withContext(Dispatchers.IO) { app.obsi.core.speech.KeptAudio.delete(this@ObsiReadApp, id) }
        }
        // Search's words, a PDF's own file and its pictures go too, off the main thread.
        appScope.launch(Dispatchers.IO) {
            forgetIndex(id)
            app.obsiread.data.DocStore.file(this@ObsiReadApp, id)?.delete()
            app.obsiread.data.DocStore.pictureDir(this@ObsiReadApp, id).deleteRecursively()
        }
    }

    /** Articles removed a moment ago. They are hidden at once, and their files go only once Undo has timed out. */
    val removing = MutableStateFlow<Set<String>>(emptySet())

    /** What was just done that can be undone. The app shows it with an Undo button, over every screen. */
    class Undoable(val said: String, val undo: () -> Unit) { val at = System.currentTimeMillis() }
    val undoable = MutableStateFlow<Undoable?>(null)

    /**
     * Removes [ids] the soft way: hidden now, gone for good after [UNDO_MS] unless [undo] runs first. Offers Undo
     * over every screen. A reader open on one of them closes at once.
     * A book or anything else asks first, so it is removed at once.
     */
    fun removeSoon(ids: Collection<String>) {
        val set = ids.toSet().filter { library.get(it) != null }.toSet()
        if (set.isEmpty()) return
        removing.update { it + set }
        val n = set.size
        undoable.value = Undoable(if (n == 1) "Removed" else "Removed $n", undo = { removing.update { it - set } })
        appScope.launch {
            kotlinx.coroutines.delay(UNDO_MS)
            val still = set.filter { it in removing.value }
            still.forEach { removeVideo(it) }
            removing.update { it - still.toSet() }
        }
    }

    /** [setDone] for many at once, with one write. */
    fun setDone(ids: Collection<String>, done: Boolean) {
        val set = ids.toSet()
        if (set.isEmpty()) return
        if (done) {
            val now = System.currentTimeMillis()
            set.forEach { id -> if (library.get(id)?.done == false) app.obsi.core.data.Activity.log(this).finished() }
            library.editMany(set) { if (it.done) it else it.copy(doneAt = now) }
            if (queue.ids.value.any { it in set }) queue.replace(queue.ids.value - set)
            set.forEach { playlists.finished(it) }
        } else library.editMany(set) { it.copy(doneAt = 0L) }
    }

    /**
     * [setDone] with a way back. Returns the Undo, or null when none of [ids] is here: it puts each one's
     * done time back, puts it back on the lists that let it go (like Read later), and back in Up next at its
     * old place, unless it is queued again or being read aloud by then.
     */
    fun setDoneWithUndo(ids: Collection<String>, done: Boolean): (() -> Unit)? {
        val before = ids.toSet().mapNotNull { library.get(it) }.associate { it.meta.id to it.doneAt }
        if (before.isEmpty()) return null
        // Each list's own places, so Undo puts an article back where it was, not at the end.
        val lists = playlists.all.value.map { p -> p.id to p.videoIds.withIndex().filter { it.value in before }.map { it.index to it.value } }.filter { it.second.isNotEmpty() }
        val queued = queue.ids.value.withIndex().filter { it.value in before }.map { it.index to it.value }
        // Finishing counts in today's activity; Undo takes back what this counted.
        val counted = if (done) before.count { it.value <= 0L } else 0
        setDone(before.keys, done)
        return {
            library.editMany(before.keys) { a -> a.copy(doneAt = before[a.meta.id] ?: a.doneAt) }
            if (counted > 0) Activity.log(this).unfinished(counted)
            lists.forEach { (pid, was) ->
                val now = playlists.get(pid)?.videoIds ?: return@forEach
                val back = QueueBack.putBack(now, was, null)
                if (back != now) playlists.setVideos(pid, back)
            }
            if (queued.isNotEmpty()) {
                val playing = app.obsi.core.speech.ReadAloud.get(this).current?.id
                queue.replace(app.obsiread.data.QueueBack.putBack(queue.ids.value, queued, playing))
            }
        }
    }

    /** Back to the start, as if never read: the place goes to the top and it is no longer done. */
    fun startOver(id: String) {
        library.edit(id) { it.copy(positionSec = 0.0, readingSpot = -1, doneAt = 0L, playedAt = System.currentTimeMillis()) }
    }

    /**
     * Renames a folder of the Books tab, or moves it: every book in [from] or below goes to [to] with the
     * same folders under it. An empty [to] puts them at the top.
     */
    fun moveBookFolder(from: String, to: String) {
        val f = from.trim('/')
        val t = to.trim('/').trim()
        if (f.isEmpty() || f == t) return
        library.articles.value.filter { it.meta.isBook }.forEach { a ->
            val s = a.meta.shelf
            app.obsiread.data.Shelves.moved(s, f, t)?.let { n -> library.edit(a.meta.id) { it.copy(meta = it.meta.copy(shelf = n)) } }
        }
    }

    fun setDone(id: String, done: Boolean) {
        if (done) {
            if (library.get(id)?.done == false) app.obsi.core.data.Activity.log(this).finished()
            library.edit(id) { if (it.done) it else it.copy(doneAt = System.currentTimeMillis()) }; queue.remove(id)
            // Lists set to "Remove articles as I finish them", like Read later, let it go.
            playlists.finished(id)
        }
        else library.edit(id) { it.copy(doneAt = 0L) }
    }

    // ---------- the home-screen widgets (the work is in obsi-core) ----------

    /** What Home lists under "Reading now": articles and books you started, the newest first. */
    override suspend fun recent(context: android.content.Context, n: Int) = shown(library.also { it.awaitLoaded() }.articles.value)
        .filter { a ->
            !a.done && if (a.meta.isBook) a.positionSec > 30 else a.playlistId.isEmpty() && a.positionSec > 5 && a.resumeSec > 0.0
        }
        .sortedByDescending { maxOf(it.playedAt, it.updatedAt) }.take(n)
        .map { a ->
            val extra = if (a.meta.isBook) "Book" else ""
            val at = maxOf(a.playedAt, a.updatedAt)
            if (a.meta.words > 0) ContinueText.read(a.meta.id, a.meta.title, a.positionSec.toInt(), a.meta.words, extra, at)
            else ContinueText.timed(a.meta.id, a.meta.title, a.positionSec, a.meta.durationSec.toDouble(), extra, at)
        }

    override fun reviewDeck() = reviews.widgetDeck(shown(library.articles.value)) { it.meta.title }

    /** The app icon's Continue says what you do here, and offers what you usually read at this hour. */
    override val continueWord = "Read"

    // ---------- the shade: Finished, a thought, Add to note ----------

    /**
     * "Finished · <article>" after Read aloud reached the end and nothing more plays, with you away from the app:
     * "Add a thought" (typed in the shade, saved as a note in the article's Obsidian note) and, when the sleep
     * timer stopped it with Up next waiting, "Up next" to open that one. Never for a private article.
     */
    private fun finishedNotice(id: String) {
        if (app.obsi.core.notify.NoticeKit.appOnShow()) return
        val a = library.get(id) ?: return
        if (shown(listOf(a)).isEmpty()) return
        val next = queue.ids.value.firstOrNull { it != id }?.let { library.get(it) }?.takeIf { shown(listOf(it)).isNotEmpty() }
        // Said a new way each time (Settings › Notifications › Wording); the lock screen keeps "Finished reading".
        val full = app.obsi.core.notify.NoticeRules.itemTitle(a.meta.title, false, "Finished")
        val said = app.obsi.core.notify.ObsiWords.say(
            this, app.obsi.core.notify.NoticePools.READ_DONE, app.obsi.core.notify.NoticePools.readDone,
            app.obsi.core.notify.NoticePools.item(a.meta.title, full, next?.meta?.title),
        )
        app.obsi.core.notify.ItemNotices.post(
            this,
            app.obsi.core.notify.ItemNotice(
                id = app.obsi.core.notify.NoticeIds.DONE,
                tag = id,
                title = said?.title ?: "Finished",
                text = said?.text ?: full,
                lockTitle = "Finished reading",
                open = app.obsi.core.notify.ObsiNotify.openItem(this, id),
                reply = app.obsi.core.notify.NoticeReply(KIND_THOUGHT, id, label = "Add a thought", hint = "What stayed with you?"),
                acts = listOfNotNull(next?.let { n ->
                    app.obsi.core.notify.NoticeAct("upnext", n.meta.id, label = "Up next", open = app.obsi.core.notify.ObsiNotify.openItem(this, n.meta.id))
                }),
            ),
        )
    }

    /**
     * A thought typed under "Finished", or text shared in with "Add to note": a note at your place in the article,
     * with no words highlighted. It goes into the article's Obsidian note like any other note.
     */
    override suspend fun noticeReply(context: android.content.Context, kind: String, item: String, ref: String, text: String): String? {
        if (kind != KIND_THOUGHT && kind != app.obsi.core.notify.AddToNoteActivity.KIND_SHARE) return null
        library.awaitLoaded()
        val a = library.get(item) ?: return null
        val at = a.placeWord.coerceAtLeast(0).toDouble()
        val note = app.obsi.core.data.Highlight(
            java.util.UUID.randomUUID().toString(), at, at, "", text.trim(), settings.value.highlightColor, createdAt = System.currentTimeMillis(),
        )
        library.edit(item) { x -> x.copy(highlights = (x.highlights + note).sortedWith(compareBy({ it.startSec }, { -it.endSec }))) }
        return if (kind == KIND_THOUGHT) "Thought saved" else "Added"
    }

    /** "Add to note" goes to the article being read aloud, else the one you read last. */
    override suspend fun noteTarget(context: android.content.Context): app.obsi.core.notify.NoteTarget? {
        library.awaitLoaded()
        val id = app.obsi.core.speech.ReadAloud.get(this).current?.id?.takeIf { library.get(it) != null }
            ?: shown(library.articles.value).maxByOrNull { maxOf(it.playedAt, it.updatedAt) }?.meta?.id
            ?: return null
        val a = library.get(id)?.takeIf { shown(listOf(it)).isNotEmpty() } ?: return null
        return app.obsi.core.notify.NoteTarget(a.meta.id, a.meta.title)
    }

    override fun sampleVariables(s: app.obsi.core.data.AppSettings): Map<String, String> {
        val v = library.articles.value.maxByOrNull { maxOf(it.playedAt, it.updatedAt) } ?: return emptyMap()
        // A preview: the start of the text is enough, so a whole book is never read or turned into text for it.
        val lines = library.loadBodyStart(v.meta.id, 60_000)?.let { app.obsiread.data.Markdown.from(it) }.orEmpty()
        return app.obsiread.obsidian.NoteBuilder.variables(v, lines, s)
    }

    @androidx.compose.runtime.Composable
    override fun IconPicker() = app.obsiread.ui.AppIconPicker()

    /** One article or book and its highlights, for an export. */
    fun exportSource(a: Article): app.obsi.core.data.Export.Source {
        val pages by lazy { pdfPageWords(a) }
        return app.obsi.core.data.Export.Source(
            a.meta.title, a.meta.author, a.meta.url, a.highlights,
            place = { h -> app.obsiread.data.Place.label(h.startSec, a.meta.words) },
            page = { h -> app.obsiread.data.Place.page(h.startSec, a.meta.words, pages) },
        )
    }

    /** The page [h] is on in [a]: the PDF's own page, or a printed-size page for other books. */
    fun pageOf(a: Article, h: app.obsi.core.data.Highlight): Int? = app.obsiread.data.Place.page(h.startSec, a.meta.words, pdfPageWords(a))

    private val pageWordsCache = java.util.concurrent.ConcurrentHashMap<String, List<Int>>()

    /** The words on each page of a PDF, so an export can say which page a highlight is on. Null for other files. */
    private fun pdfPageWords(a: Article): List<Int>? {
        if (a.meta.docExt != "pdf") return null
        pageWordsCache[a.meta.id]?.let { return it.ifEmpty { null } }
        val file = app.obsiread.data.DocStore.file(this, a.meta.id) ?: return null
        val pdf = app.obsiread.pdf.PdfText
        val words = pdf.lines(file)?.map { p -> p.sumOf { l -> l.split(Regex("\\s+")).count { it.isNotBlank() } } }
            // An older phone cannot read the text: share the words out over the pages evenly.
            ?: pdf.pageCount(file).takeIf { it > 0 }?.let { n -> List(n) { 1 } }
            ?: emptyList()
        pageWordsCache[a.meta.id] = words
        return words.ifEmpty { null }
    }

    /** One article or book as a row of a list export. */
    fun exportRow(a: Article) = app.obsi.core.data.Export.Row(
        title = a.meta.title, author = a.meta.author, url = a.meta.url, site = a.meta.siteName,
        kind = if (a.meta.isBook) "Book" else if (a.meta.doc) a.meta.docExt.uppercase() else "Article",
        added = a.addedAt, done = a.done,
        progress = if (a.meta.words > 0) (a.positionSec * 100 / a.meta.words).toInt().coerceIn(0, 100) else 0,
        tags = a.tags, lists = listOfNotNull(a.meta.shelf.ifBlank { null }) + playlists.all.value.filter { it.id == WATCH_LATER && a.meta.id in it.videoIds }.map { it.title },
        highlights = a.highlights.size,
    )

    /** Settings › Export: highlights, articles, books and feeds. */
    override fun exportChoices(): List<app.obsi.core.ui.ExportChoice> {
        val ex = app.obsi.core.data.Export
        val all = library.articles.value
        val marked = all.filter { it.highlights.isNotEmpty() }
        val articles = all.filter { !it.meta.isBook }
        val books = all.filter { it.meta.isBook }
        val feeds = this.feeds.state.value.feeds
        return buildList {
            add(app.obsi.core.ui.ExportChoice("hl", "Highlights", "ObsiRead highlights", count = marked.sumOf { it.highlights.size }, title = "Highlights", highlights = { marked.map(::exportSource) }))
            add(app.obsi.core.ui.ExportChoice("articles", "Articles", "ObsiRead articles", count = articles.size, title = "Articles", rows = { articles.map(::exportRow) }))
            if (books.isNotEmpty()) add(app.obsi.core.ui.ExportChoice("books", "Books", "ObsiRead books", count = books.size, title = "Books", rows = { books.map(::exportRow) }))
            if (feeds.isNotEmpty()) add(app.obsi.core.ui.ExportChoice(
                "feeds", "Feeds", "ObsiRead feeds", formats = listOf(app.obsi.core.data.Export.Format.Opml) + ex.Formats, count = feeds.size, title = "Feeds",
                rows = { feeds.map { app.obsi.core.data.Export.Row(title = it.title.ifBlank { it.url }, url = it.url, site = it.site, added = it.addedAt) } },
                // OPML is made here; the other formats come from the rows.
                build = { ex.opml(feeds.map { it.title.ifBlank { it.url } to it.url }, "ObsiRead feeds") },
            ))
        }
    }

    /** Every highlight, for the other Obsi apps to show. */

    // ---------- Settings › Private ----------

    /** [list] without private articles and books: for widgets, other Obsi apps, review. */
    private fun shown(list: List<Article>) = list.withoutPrivate("article") { it.meta.id }.filterNot { inPrivateFolder(it) }

    override fun privateItems(): List<app.obsi.core.lock.PrivateItem> {
        val all = library.articles.value
        fun item(a: Article) = app.obsi.core.lock.PrivateItem(
            "article", a.meta.id, a.meta.title, if (a.meta.isBook) "Books" else "Articles",
            a.meta.author.ifBlank { a.meta.siteName }, a.meta.image,
        )
        val items = all.filter { app.obsi.core.lock.PrivateMarks.isPrivate("article", it.meta.id) }.map(::item)
        // A private folder shows with everything in it, which opens from here.
        val folders = app.obsi.core.lock.PrivateMarks.ids(FolderTree.KIND).mapNotNull { id ->
            val space = id.substringBefore('|')
            val path = id.substringAfter('|')
            if (space != "articles" && space != "books" || FolderTree.clean(path).isEmpty()) return@mapNotNull null
            val books = space == "books"
            val inside = all.filter { it.meta.isBook == books && it.meta.shelf.isNotBlank() && FolderTree.isIn(it.meta.shelf, path) }
            app.obsi.core.lock.PrivateItem(
                FolderTree.KIND, id, FolderTree.name(path), "Folders",
                subtitle = listOf(if (books) "Books" else "Library", FolderTree.label(0, inside.size, if (books) "book" else "article", if (books) "books" else "articles")).joinToString(" · "),
                children = inside.map(::item), opens = false,
            )
        }
        return items + folders
    }

    /** This app's answer when another Obsi app searches. */
    private fun hitFor(h: app.obsiread.data.Hit, kind: String) = app.obsi.core.share.SharedHit(
        app = app.obsi.core.ObsiApp.Read, kind = kind, title = h.title, subtitle = h.subtitle, snippet = h.snippet.orEmpty(),
        itemId = h.videoId, at = if (kind == "item") "" else h.sec.toString(), score = h.score,
        color = if (kind == "highlight") app.obsi.core.data.HighlightColors.getOrNull(h.color)?.ui ?: 0 else 0,
    )

    private fun sharedHighlights(): List<app.obsi.core.share.SharedHighlight> =
        shown(library.loadedArticles()).flatMap { a -> a.highlights.map { h -> shared(a, h) } }

    private fun shared(a: Article, h: app.obsi.core.data.Highlight) = app.obsi.core.share.SharedHighlight(
        app = app.obsi.core.ObsiApp.Read, itemId = a.meta.id, itemTitle = a.meta.title, text = h.text, note = h.note,
        color = app.obsi.core.data.HighlightColors.getOrNull(h.color)?.ui ?: 0xFFF2C14E, at = h.startSec.toString(),
        place = a.meta.siteName, created = h.createdAt.takeIf { it > 0 } ?: a.addedAt, tags = h.tags, key = h.id, about = h.about, headline = h.headline,
    )

    /** First launch: load the clipper templates that ship inside the app. */
    private fun seedFromBundledClipperSettings() {
        if (settings.value.templates.isNotEmpty()) return
        runCatching {
            val text = assets.open("default_clipper_settings.json").bufferedReader().use { it.readText() }
            settings.update { ClipperImport.apply(text, it) }
        }
    }

    /**
     * Like Readest: a clipped book or article keeps its note up to date, and with "Save by itself" on, the first
     * highlight makes its note. See NoteKeeper.
     */
    private fun keepNotesUpdated() {
        app.obsi.core.data.NoteKeeper.watch(
            appScope,
            // Private ones are left out: making a book private stops new writes to its note.
            library.articles.map { l -> shown(l).map { app.obsi.core.data.NoteKeeper.Item(it.meta.id, it.highlights, it.clippedAt) } },
            { settings.value },
            update = { id -> app.obsiread.obsidian.AutoClip.run(this@ObsiReadApp, id, onlyExisting = true) },
            first = { id -> autoClip(id, quiet = true) },
            caughtUp = java.io.File(filesDir, "notes-caught-up-1"),
            waitingFile = java.io.File(filesDir, "notes-waiting.json"),
        )
    }

    /**
     * Saves a book or article's highlights to Obsidian by itself, at its first highlight, if that is switched on.
     * [quiet]: asked by NoteKeeper (it checks the setting itself), so a note that worked is not announced.
     */
    fun autoClip(id: String, quiet: Boolean = false) {
        if (!quiet && !settings.value.autoClip) return
        // A private book's note gets nothing new.
        val now = library.get(id)?.takeIf { shown(listOf(it)).isNotEmpty() }?.highlights ?: return
        if (!autoSaves.begin(id, now)) return
        appScope.launch {
            val result = runCatching { app.obsiread.obsidian.AutoClip.run(this@ObsiReadApp, id) }
            // Only a save that worked stops the next try. A failed one runs again at the next chance.
            val again = autoSaves.end(id, now, result.isSuccess && app.obsiread.obsidian.AutoClip.worked(result.getOrNull()))
            val message = result.getOrElse { app.obsi.core.obsidian.AutoSave.NOT_SAVED + (it.message ?: "something went wrong.") }
            // A failure waits in Settings › Vaults and is tried again; "pick your vault folder" shows once a session, not at every highlight.
            app.obsi.core.data.NoteKeeper.report(id, message)
            app.obsi.core.data.NoteKeeper.toShow(message, quiet)?.let { text ->
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(this@ObsiReadApp, text, android.widget.Toast.LENGTH_LONG).show()
                }
            }
            if (again) autoClip(id, quiet)
        }
    }

    private val autoSaves = app.obsi.core.obsidian.AutoSave.Guard()
}

/** The start of the file name of a cover you picked yourself. */
private const val OWN_COVER = "own-cover-"

/** How long Undo is offered before a removed article is gone for good. */
const val UNDO_MS = 7_000L

/** The kind of a thought typed under "Finished". */
private const val KIND_THOUGHT = "thought"
