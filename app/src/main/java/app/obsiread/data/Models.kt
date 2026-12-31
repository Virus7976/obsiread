package app.obsiread.data

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import kotlinx.serialization.Serializable

@Serializable
data class ArticleMeta(
    val id: String,
    val title: String,
    val author: String,
    val description: String = "",
    val published: String = "",
    /** Not used for articles. Kept so old code that reads it still builds. */
    val durationSec: Int = 0,
    /** The page the article came from, after redirects. */
    val url: String = "",
    /** The site name, like "The Verge". */
    val site: String = "",
    /** The main picture of the article. Blank when it has none. */
    val image: String = "",
    /** Words in the article, for the reading time. */
    val words: Int = 0,
    /** The page's language code, like "en". */
    val lang: String = "",
    /** True when this came from a file on the phone or a document online, not a web page. */
    val doc: Boolean = false,
    /** The file's type, like "pdf" or "docx". Empty for a web page. */
    val docExt: String = "",
    /** Where the file itself is kept, under the app's files folder. Empty for a web page. */
    val docPath: String = "",
    /** A book's folder in the Books tab, like "Fantasy/Tolkien". Empty is the top. */
    val shelf: String = "",
    /** A book's series and its number in it. */
    val series: String = "",
    val seriesIndex: Double = 0.0,
    /** Where a book came from on the phone (a folder you added), so it is not added twice. */
    val source: String = "",
    /** Which version of the book reader made this text. A book made by an older one is read again. */
    val bookVer: Int = 0,
    /** You changed the book's details by hand. Reading the file again keeps your changes. */
    val edited: Boolean = false,
    /** A book's details, as on Edit the book. Blank when not known. */
    val subtitle: String = "",
    val seriesTotal: Int = 0,
    val isbn: String = "",
    val publisher: String = "",
    val subjects: List<String> = emptyList(),
    /** The book's own id, often a "urn:uuid:" one. */
    val identifier: String = "",
    /** The picture the page came with, kept when you change or remove it, so you can put it back. */
    val pageImage: String = "",
    /** A file added as a book (a PDF, FictionBook, comic, text): it lives in the Books tab. An EPUB always does. */
    val inBooks: Boolean = false,
    /**
     * A note from a linked vault: the vault, the note's path in it and when the file last changed as read. The
     * note is read again when it changes there (ObsiReadApp.syncVaultNote). Empty for everything else.
     */
    val vaultName: String = "",
    val vaultPath: String = "",
    val vaultMtime: Long = 0L,
) {
    /** This new reading of the file, with the details you set by hand kept. Only what comes from the text is new. */
    fun keepEdits(old: ArticleMeta): ArticleMeta = if (!old.edited) copy(vaultName = old.vaultName, vaultPath = old.vaultPath, vaultMtime = old.vaultMtime)
        else old.copy(words = words, site = site, doc = doc, docExt = docExt, docPath = docPath, bookVer = bookVer)

    /** True for a book: an EPUB, or any file added as a book. It lives in the Books tab. */
    val isBook: Boolean get() = doc && (docExt == "epub" || inBooks)
    val thumb: String get() = image
    /** Minutes to read at 230 words a minute. At least 1. */
    val minutes: Int get() = ((words + 229) / 230).coerceAtLeast(1)
    val host: String get() = runCatching { java.net.URI(url).host.orEmpty().removePrefix("www.") }.getOrDefault("")
    val siteName: String get() = site.ifBlank { host }
}

@Serializable
data class Article(
    val meta: ArticleMeta,
    val chapters: List<Chapter> = emptyList(),
    val highlights: List<Highlight> = emptyList(),
    val positionSec: Double = 0.0,
    val pinned: Boolean = false,
    val updatedAt: Long = 0L,
    val clippedAt: Long = 0L,
    val tags: List<String> = emptyList(),
    val category: String = "",
    /** Empty = in the main library. Otherwise the video lives in that playlist only. */
    val playlistId: String = "",
    val addedAt: Long = 0L,
    /** Where the last clip of this video went, so it can be opened in Obsidian. */
    val noteVault: String = "",
    val notePath: String = "",
    /** What was filled in the last time this video was clipped. It comes back next time. */
    val lastClip: ClipMemo? = null,
    /** When you finished it, by hand or by watching it to the end. 0 means not done. */
    val doneAt: Long = 0L,
    /** Last time it played, so what you just watched comes first. */
    val playedAt: Long = 0L,
    /** Places you marked to come back to. */
    val bookmarks: List<app.obsi.core.data.Bookmark> = emptyList(),
    /** Time spent reading it, in milliseconds. */
    val readMs: Long = 0L,
    /**
     * The auto bookmark: the word where you were really reading. A big jump away leaves it behind, so the
     * reader can take you back. -1 means not known yet; the saved place is used then.
     */
    val readingSpot: Int = -1,
    /** When you first opened it. */
    val startedAt: Long = 0L,
    /** Your reading place before each big move, newest first, so a wrong move can be undone. */
    val earlierPlaces: List<app.obsi.core.data.Bookmark> = emptyList(),
    /** Pictures on or off in this one. Null: as set in Settings. */
    val showPictures: Boolean? = null,
    /** How many times you read it to the end. */
    val reads: Int = 0,
    /**
     * When each highlight and bookmark here last changed, by its id. Sync uses it so a highlight made or
     * changed on one device is never lost to another device's older copy of the same article.
     */
    val markAt: Map<String, Long> = emptyMap(),
    /** Highlights and bookmarks removed, by id, and when. A removal wins over an older copy from another device. */
    val marksGone: Map<String, Long> = emptyMap(),
    /**
     * A link shared with no internet: when it was saved. It stands in the library until the phone is online,
     * then the page is read and takes its place (WaitingLinks). 0 for everything else.
     */
    val waitingSince: Long = 0L,
    /**
     * The app a saved list was brought in from, like "Pocket", while its page is not read yet. Empty for
     * everything else. A page you had read there comes in as done and is read only when you open it.
     */
    val savedFrom: String = "",
) {
    /** Pictures on or off here: this one's own choice, else the one in Settings. */
    fun picturesOn(settings: app.obsi.core.data.AppSettings): Boolean = showPictures ?: settings.showPictures

    /** Your reading place as a word number: the auto bookmark, else where the page opens. */
    val placeWord: Int get() = if (readingSpot >= 0) readingSpot else positionSec.toInt()

    val done: Boolean get() = doneAt > 0

    /** Where to start. A video you finished starts over, so it does not end again in a few seconds. */
    val resumeSec: Double
        get() = if (meta.durationSec > 0 && positionSec >= meta.durationSec - 10) 0.0 else positionSec
}

