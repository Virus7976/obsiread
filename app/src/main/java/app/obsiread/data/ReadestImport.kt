package app.obsiread.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * Reads a Readest backup (the zip from Readest's Settings: back up the library). The zip holds
 * library.json (every book), and a folder per book named by the book's fingerprint, with the book file
 * and config.json (your place in it).
 *
 * Only plain JSON reading is used here, so it runs in unit tests. The import itself is in the app.
 */
object ReadestImport {
    /** A book in Readest's library. [progress] is the page you were on and the number of pages. */
    data class Book(
        val hash: String,
        val title: String,
        val author: String,
        val format: String,
        val group: String,
        val finished: Boolean,
        val finishedAt: Long,
        val progress: Pair<Int, Int>?,
        val updatedAt: Long,
    )

    /** Your place in one book: an EPUB CFI ([location]), the page and number of pages, and when it was saved. */
    data class Place(val location: String, val progress: Pair<Int, Int>?, val updatedAt: Long)

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** The books in library.json. Books you removed in Readest are left out. */
    fun library(text: String): List<Book> {
        val arr = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonArray ?: return emptyList()
        return arr.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val hash = o.str("hash").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if ((o["deletedAt"] as? JsonPrimitive)?.doubleOrNull?.let { it > 0 } == true) return@mapNotNull null
            val status = o.str("readingStatus")
            Book(
                hash = hash,
                title = o.str("title").ifBlank { o.str("sourceTitle") },
                author = o.str("author"),
                format = o.str("format").lowercase(),
                group = o.str("groupName"),
                finished = status == "finished",
                finishedAt = o.long("readingStatusUpdatedAt"),
                progress = o.pages("progress"),
                updatedAt = o.long("updatedAt"),
            )
        }
    }

    /** Your place, from a book's config.json. Null when the file says nothing about it. */
    fun place(text: String): Place? {
        val o = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
        val loc = o.str("location")
        val pages = o.pages("progress")
        if (loc.isBlank() && pages == null) return null
        return Place(loc, pages, o.long("updatedAt"))
    }

    /**
     * A highlight, note or bookmark from a book's config.json. [cfi] is where it starts. [color] is an index
     * into this app's colours, and [style] is 0 fill, 1 underline, 2 wavy underline, like [app.obsi.core.data.Highlight].
     */
    data class Note(
        val id: String,
        val bookmark: Boolean,
        val cfi: String,
        val text: String,
        val note: String,
        val color: Int,
        val style: Int,
        val createdAt: Long,
    )

    /** The highlights, notes and bookmarks in a book's config.json. Ones you removed in Readest are left out. */
    fun notes(text: String): List<Note> {
        val o = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return emptyList()
        val arr = o["booknotes"] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { e ->
            val n = e as? JsonObject ?: return@mapNotNull null
            if ((n["deletedAt"] as? JsonPrimitive)?.doubleOrNull?.let { it > 0 } == true) return@mapNotNull null
            val type = n.str("type")
            val bookmark = type == "bookmark"
            val words = n.str("text").trim()
            val note = n.str("note").trim()
            if (!bookmark && words.isEmpty() && note.isEmpty()) return@mapNotNull null
            Note(
                id = n.str("id"),
                bookmark = bookmark,
                cfi = n.str("cfi"),
                text = words,
                note = note,
                color = color(n.str("color")),
                style = when (n.str("style")) { "underline" -> 1; "squiggly" -> 2; else -> 0 },
                createdAt = n.long("createdAt").takeIf { it > 0 } ?: n.long("updatedAt"),
            )
        }
    }

    /**
     * A highlight's note here with a Readest note added. A note already in it is not added again; a different
     * one goes on a new line after it, so nothing you wrote here is lost.
     */
    fun mergeNote(here: String, readest: String): String {
        val r = readest.trim()
        if (r.isEmpty()) return here
        val h = here.trim()
        if (h.isEmpty()) return r
        if (r in h) return here
        return h + "\n\n" + r
    }

    /** Readest's colour name as this app's colour. A colour this app does not have becomes yellow. */
    fun color(name: String): Int = when (name.lowercase()) {
        "red" -> 1
        "green" -> 2
        "blue" -> 3
        "violet", "purple" -> 4
        "orange" -> 5
        else -> 0
    }

    /** How far into a book a page is, from 0 to 1. Pages count from 1, so page 1 is the start. */
    fun fraction(pages: Pair<Int, Int>?): Double? {
        val (at, of) = pages ?: return null
        if (of <= 0 || at <= 0) return null
        return ((at - 1).toDouble() / of).coerceIn(0.0, 1.0)
    }

    /**
     * The word a place falls on, given the words in each chapter.
     *
     * @param chapters each chapter's place in the reading order and its number of words, in order.
     * @param spine the chapter of the place.
     * @param inChapter how far into that chapter, from 0 to 1.
     */
    fun word(chapters: List<Pair<Int, Int>>, spine: Int, inChapter: Double): Int {
        var start = 0
        for ((s, w) in chapters) {
            if (s == spine) return start + (w * inChapter.coerceIn(0.0, 1.0)).toInt()
            // A place in a page that is left out (like a blank page) is the start of the next chapter.
            if (s > spine) return start
            start += w
        }
        return start
    }

    /**
     * The fingerprints Readest may give [file]: an MD5 of up to twelve 1 KB pieces at set places in the
     * file. Two first pieces are tried (at 0 and at 256), as apps that use this way differ there.
     */
    fun fingerprints(file: File): Set<String> = runCatching {
        RandomAccessFile(file, "r").use { f -> setOf(partialMd5(f, 0L), partialMd5(f, 256L)) }
    }.getOrDefault(emptySet())

    private fun partialMd5(f: RandomAccessFile, first: Long): String {
        val size = f.length()
        val md = MessageDigest.getInstance("MD5")
        val buf = ByteArray(1024)
        for (i in -1..10) {
            val start = minOf(size, if (i < 0) first else 1024L shl (2 * i))
            if (start >= size) break
            f.seek(start)
            val n = f.read(buf, 0, minOf(1024L, size - start).toInt())
            if (n > 0) md.update(buf, 0, n)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** A name in a form that matches across apps: small letters and digits only. */
    fun key(title: String, author: String = ""): String =
        (title + "|" + author).lowercase().filter { it.isLetterOrDigit() || it == '|' }

    private fun JsonObject.str(k: String): String = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.contentOrNull.orEmpty()

    private fun JsonObject.long(k: String): Long = (this[k] as? JsonPrimitive)?.doubleOrNull?.toLong() ?: 0L

    private fun JsonObject.pages(k: String): Pair<Int, Int>? {
        val a = this[k] as? JsonArray ?: return null
        if (a.size < 2) return null
        val at = (a[0] as? JsonPrimitive)?.doubleOrNull?.toInt() ?: return null
        val of = (a[1] as? JsonPrimitive)?.doubleOrNull?.toInt() ?: return null
        return at to of
    }
}
