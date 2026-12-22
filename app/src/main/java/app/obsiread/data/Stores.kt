package app.obsiread.data

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

class Library(private val context: Context) :
    JsonFileStore<List<Article>>(File(context.filesDir, "library.json")) {
    /**
     * Empty at first, then filled once the file is read off the main thread, so a big library never
     * holds up the app's start. Nothing is written until the file has been read, so an empty list can
     * never land over it.
     */
    private val _state = MutableStateFlow<List<Article>>(emptyList())
    val articles: StateFlow<List<Article>> = _state.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    /** True once the library file has been read. Screens wait for it, so nothing opens on an empty list. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()
    private val loadLatch = java.util.concurrent.CountDownLatch(1)
    /** A save was asked for before the file was read: it is written once it has been. */
    @Volatile private var saveWaiting = false

    /**
     * The read-aloud place of each article, in its own small file (see PlaceStore). Listening moves the place
     * every few seconds for hours with the screen off; that used to rewrite the whole library each minute.
     */
    private val places = PlaceStore(File(context.filesDir, "positions.json"))

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val file = readOrNull().orEmpty()
                val saved = runCatching { places.all() }.getOrDefault(emptyMap())
                val read = PlaceStore.mergeInto(file, saved, { it.meta.id }, { it.playedAt }) { a, p ->
                    a.copy(positionSec = p.sec, readingSpot = p.sec.toInt(), playedAt = p.at)
                }
                val inFile = file.associateBy { it.meta.id }
                places.prune { id, p -> inFile[id]?.let { p.at > it.playedAt } ?: false }
                // Anything added before the file was read (a page shared in at a cold start) stays, first.
                _state.update { now ->
                    if (now.isEmpty()) read
                    else {
                        val ids = now.mapTo(HashSet()) { it.meta.id }
                        now + read.filter { it.meta.id !in ids }
                    }
                }
            } finally {
                _loaded.value = true
                loadLatch.countDown()
                if (saveWaiting) save()
            }
        }
    }

    /** The whole list, once the file has been read. Waits for it: call off the main thread only. */
    fun loadedArticles(): List<Article> {
        loadLatch.await()
        return _state.value
    }

    /** Waits until the file has been read. */
    suspend fun awaitLoaded() { _loaded.first { it } }

    override fun encode(value: List<Article>) = storeJson.encodeToString(ListSerializer(Article.serializer()), value)
    override fun decode(text: String) = storeJson.decodeFromString(ListSerializer(Article.serializer()), text)

    fun get(id: String): Article? = _state.value.firstOrNull { it.meta.id == id }

    /** Puts in the whole list at once (another device's changes). */
    fun replaceAll(list: List<Article>) {
        syncEdit { list }
    }

    /**
     * Sync's change, made on the list as it is at this moment. Each article sync brings in is merged with
     * the copy here ([PlaceGuard.merge]): the newer place wins, and highlights and bookmarks merge one by one.
     */
    fun syncEdit(step: (List<Article>) -> List<Article>) {
        loadLatch.await()
        _state.update { now ->
            val mine = now.associateBy { it.meta.id }
            step(now).map { theirs ->
                val m = mine[theirs.meta.id]
                if (m == null || m === theirs) theirs else PlaceGuard.merge(m, theirs)
            }
        }
        save()
    }

    private val soonScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val soonLock = Any()
    /** A change kept in memory only, waiting for [flush]. */
    @Volatile private var dirty = false
    private var soonJob: kotlinx.coroutines.Job? = null

    private fun save() {
        if (!_loaded.value) { saveWaiting = true; return }
        saveWaiting = false
        dirty = false
        persist(_state.value)
    }

    /**
     * Like [edit], for changes that come often: your place and time spent reading. The change shows at once,
     * but the whole library file is written at most every [SOON_MS], when you leave the reader, and when
     * the app goes to the background ([flush]). Any other change writes it at once, this one included.
     */
    fun editSoon(id: String, block: (Article) -> Article) {
        _state.update { list -> list.map { if (it.meta.id == id) PlaceGuard.keep(it, block(it)) else it } }
        dirty = true
        synchronized(soonLock) {
            if (soonJob?.isActive != true) soonJob = soonScope.launch { kotlinx.coroutines.delay(SOON_MS); flush() }
        }
    }

    /** Writes changes made with [editSoon] and [setPlace] now. */
    fun flush() {
        if (dirty) save()
        places.flushNow()
    }

    /**
     * Moves the place, like [editSoon], but writes only the small place file, not the library. The library
     * file takes the place with its next change. For read aloud, which moves the place all the time.
     */
    fun setPlace(id: String, block: (Article) -> Article) {
        _state.update { list -> list.map { if (it.meta.id == id) PlaceGuard.keep(it, block(it)) else it } }
        get(id)?.let { places.put(id, it.placeWord.toDouble(), it.playedAt) }
    }

    fun upsert(video: Article) {
        _state.update { list ->
            val without = list.filterNot { it.meta.id == video.meta.id }
            val old = list.firstOrNull { it.meta.id == video.meta.id }
            listOf(PlaceGuard.keep(old, video).copy(updatedAt = System.currentTimeMillis())) + without
        }
        save()
    }

    /** Adds many at once with one write, like a saved list brought in. Ones already here are left as they are. */
    fun addAll(items: List<Article>) {
        if (items.isEmpty()) return
        _state.update { list ->
            val have = list.mapTo(HashSet()) { it.meta.id }
            list + items.filter { have.add(it.meta.id) }
        }
        save()
    }

    /** Change one video in place without moving it to the top. */
    fun edit(id: String, block: (Article) -> Article) {
        _state.update { list -> list.map { if (it.meta.id == id) PlaceGuard.keep(it, block(it)) else it } }
        save()
    }

    /** Changes several at once, in place, with one write: for picking many and acting on all of them. */
    fun editMany(ids: Set<String>, block: (Article) -> Article) {
        if (ids.isEmpty()) return
        _state.update { list -> list.map { if (it.meta.id in ids) PlaceGuard.keep(it, block(it)) else it } }
        save()
    }

    fun remove(id: String) {
        _state.update { list -> list.filterNot { it.meta.id == id } }
        save()
        File(bodyDir(), "$id.html").delete()
        File(bodyDir(), "$id.html.bak").delete()
    }

    private fun bodyDir() = File(context.filesDir, "articles").also { it.mkdirs() }

    /** When an article's text was last saved, so search reads it again. One file looked at, not the whole folder. 0 when none. */
    fun bodyStamp(id: String): Long = File(bodyDir(), "$id.html").lastModified()

    /**
     * The cleaned article, as HTML. It is kept apart from the list so the list stays small. A save that
     * fails (the phone is full) is told to the app, which shows it, and throws, so nothing is added
     * without its text.
     */
    fun saveBody(id: String, html: String) {
        val file = File(bodyDir(), "$id.html")
        try {
            StoreFiles.write(file, File(bodyDir(), "$id.html.bak"), html)
        } catch (e: Throwable) {
            android.util.Log.w("ObsiRead", "Could not save ${file.name}", e)
            runCatching { StoreFiles.onFail?.invoke(file.name) }
            throw java.io.IOException(app.obsiread.data.SaveWords.of(e), e)
        }
    }

    /** The body file's size and time, which change when the body does. Null when there is none. Cheap: reads nothing. */
    fun bodyVersion(id: String): String? = File(bodyDir(), "$id.html").takeIf { it.isFile }?.let { "${it.length()}@${it.lastModified()}" }

    companion object {
        /** How long a place or reading time waits in memory before the library file is written. */
        const val SOON_MS = 45_000L
    }

    fun loadBody(id: String): String? = runCatching {
        StoreFiles.read(File(bodyDir(), "$id.html"), File(bodyDir(), "$id.html.bak")) { it }
    }.getOrNull()

    /** At most the first [chars] letters of the body, for a preview: a whole book is never read for it. */
    fun loadBodyStart(id: String, chars: Int): String? = runCatching {
        val f = File(bodyDir(), "$id.html").takeIf { it.isFile } ?: return@runCatching null
        f.bufferedReader(Charsets.UTF_8).use { r ->
            val buf = CharArray(chars)
            var n = 0
            while (n < chars) {
                val got = r.read(buf, n, chars - n)
                if (got < 0) break
                n += got
            }
            String(buf, 0, n)
        }
    }.getOrNull()
}

/** Why a file could not be saved on the phone, in plain words. */
object SaveWords {
    fun of(e: Throwable?): String {
        var c: Throwable? = e
        while (c != null) {
            val m = c.message.orEmpty()
            if ("ENOSPC" in m || "No space left" in m) return "Your phone is full. Free some space, then try again."
            c = c.cause
        }
        return "Could not save it on this phone."
    }
}
