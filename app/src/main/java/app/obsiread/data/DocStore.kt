package app.obsiread.data

import android.content.Context
import android.net.Uri
import app.obsiread.doc.Docs
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/**
 * The documents the reader has taken in: PDFs, Word files, slides, sheets, EPUBs, text and the like.
 * A document is big next to an article, so its file is kept as it came and the reader's text is made
 * from it once. Figures cut out of a PDF are kept beside it.
 */
object DocStore {
    /** Where the document files live, under the app's files folder. The library only keeps their names. */
    fun dir(context: Context): File = File(context.filesDir, "docs").also { it.mkdirs() }

    /** Where the figures and page drawings of a document live. */
    fun pictures(context: Context): File = File(context.filesDir, "doc-pictures").also { it.mkdirs() }

    /** The type of a file from its address or its name: the last part after a dot, in small letters. */
    fun ext(nameOrUrl: String): String {
        val clean = Uri.decode(nameOrUrl.substringBefore('#').substringBefore('?'))
        val last = clean.substringAfterLast('/').substringAfterLast(':')
        return last.substringAfterLast('.', "").lowercase().let { if (it.length in 1..5 && it.all { c -> c.isLetterOrDigit() }) it else "" }
    }

    /** True when the address names a document this app can read. */
    fun looksLikeDoc(url: String): Boolean = ext(url) in Docs.known

    /** A document's name for the library: the last part of the address without its type. */
    fun title(url: String, ext: String = ext(url), fallback: String = "A document"): String {
        val last = Uri.decode(url.substringBefore('#').substringBefore('?').substringAfterLast('/'))
        val name = if (ext.isNotEmpty()) last.substringBeforeLast('.', last) else last
        return name.ifBlank { fallback }.trim().ifBlank { fallback }
    }

    /** The file for an article, or null when it is gone. */
    fun file(context: Context, id: String): File? =
        dir(context).listFiles()?.firstOrNull { it.name.startsWith("$id.") && it.length() > 0 }

    /** Where a document called [id] is kept, with its type. */
    fun target(context: Context, id: String, ext: String): File = File(dir(context), if (ext.isBlank()) id else "$id.$ext")

    /** The figures and page drawings of a document. */
    fun pictureDir(context: Context, id: String): File = File(pictures(context), id)

    /** Copies a file picked on the phone into the document folder. Returns the copy, or null. */
    fun copy(context: Context, uri: Uri, id: String, ext: String): File? = runCatching {
        val target = target(context, id, ext)
        context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { input.copyTo(it) } }
        target.takeIf { it.length() > 0 }
    }.getOrNull()

    /**
     * Takes a file the phone picked or another app shared. Returns its id, the name to show and its type,
     * or null when the file cannot be copied.
     */
    fun take(context: Context, uri: Uri, shownName: String?): Triple<String, String, String>? {
        val ext = ext(shownName.orEmpty())
        val name = (shownName ?: "A document").substringAfterLast('/').substringAfterLast(':')
            .let { if (ext.isNotEmpty()) it.substringBeforeLast('.', it) else it }.trim().ifBlank { "A document" }
        val id = idOf(context, uri, name)
        copy(context, uri, id, ext) ?: return null
        return Triple(id, name, ext)
    }

    /** Downloads a document from the web. Returns the file, or null when the server did not send it. */
    fun download(url: String, into: File, client: okhttp3.OkHttpClient): File? = runCatching {
        val request = okhttp3.Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) ObsiRead")
            .build()
        client.newCall(request).execute().use { res ->
            if (!res.isSuccessful) throw IOException("HTTP ${res.code}")
            val body = res.body ?: throw IOException("The server sent nothing.")
            // A page that answers with a web page is not a document, even when its address said so.
            val type = body.contentType()?.toString().orEmpty()
            if (type.contains("text/html", true) && into.name.substringAfterLast('.').lowercase() !in setOf("html", "htm")) return@runCatching null
            into.outputStream().use { out -> body.byteStream().copyTo(out) }
        }
        into.takeIf { it.length() > 4 }
    }.getOrNull()

    /** The library id for a document from the web: the same address always gets the same name. */
    fun idForUrl(url: String): String = Clipper.idFor(Clipper.canonical(url))

    private fun idOf(context: Context, uri: Uri, name: String): String = runCatching {
        val length = context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
        hash(uri.toString() + "\n" + name + "\n" + length)
    }.getOrDefault(hash(uri.toString() + name))

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).take(8).joinToString("") { "%02x".format(it) }

    /**
     * The library entry for a document already in the folder: its details and the HTML the reader shows.
     * Null when the file holds no readable text.
     *
     * @param context the app.
     * @param id the library id.
     * @param ext the file's type, like "pdf".
     * @param title the name to show.
     * @param url where it came from, or empty.
     */
    fun entry(context: Context, id: String, ext: String, title: String, url: String = ""): Pair<ArticleMeta, String>? {
        val file = file(context, id) ?: return null
        val dir = pictureDir(context, id)
        if (ext == "epub") return book(file, dir, id, title, url)
        val md = ext.lowercase() in setOf("md", "markdown")
        // An Obsidian note shows the way Obsidian shows it, with its pictures from the vault.
        val note = if (md) runCatching {
            val settings = (context.applicationContext as? app.obsi.core.ObsiHost)?.settings?.value
            app.obsi.core.obsidian.VaultFiles.noteHtml(context, settings, file.readText(), dir)
        }.onFailure { android.util.Log.w("ObsiRead", "Note could not be shown as a note", it) }.getOrNull() else null
        val html = note ?: Docs.build(file, ext, dir) ?: return null
        val words = Markdown.from(html).split(Regex("\\s+")).count { it.isNotBlank() }
        // The first picture of the file makes a cover for the library card.
        val cover = dir.walkTopDown().filter { it.isFile && it.length() > 0 && it.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp") }.minByOrNull { it.name }
        val meta = ArticleMeta(
            id = id,
            title = title,
            author = "",
            url = url,
            site = label(ext, file),
            image = cover?.let { android.net.Uri.fromFile(it).toString() }.orEmpty(),
            words = words,
            doc = true,
            docExt = ext,
            docPath = (file.parentFile?.name ?: "docs") + "/" + file.name,
            bookVer = if (note != null) NOTE_VER else 0,
        )
        return meta to html
    }

    /** The version of the note reader. Raise it when Obsidian notes are shown differently, so old ones are read again. */
    const val NOTE_VER = 1

    /** The version of the book reader. Raise it when [book] makes different text, so old books are read again. */
    const val BOOK_VER = 1

    /** An EPUB: its own name, author, cover and series, and its chapters in order. */
    private fun book(file: File, dir: File, id: String, title: String, url: String): Pair<ArticleMeta, String>? {
        val b = app.obsi.core.data.Epub.read(file, dir) ?: return null
        val html = b.html
        val words = Markdown.from(html).split(Regex("\\s+")).count { it.isNotBlank() }
        val meta = ArticleMeta(
            id = id,
            title = b.title.ifBlank { title },
            author = b.author,
            url = url,
            site = "EPUB",
            image = b.cover?.let { android.net.Uri.fromFile(it).toString() }.orEmpty(),
            words = words,
            lang = b.language.take(2).lowercase(),
            doc = true,
            docExt = "epub",
            docPath = (file.parentFile?.name ?: "docs") + "/" + file.name,
            series = b.series,
            seriesIndex = b.seriesIndex,
            bookVer = BOOK_VER,
        ).let { m ->
            // The rest of what the book says about itself, for Edit the book.
            val d = app.obsi.core.data.Epub.details(file) ?: return@let m
            m.copy(publisher = d.publisher, published = d.published, description = d.description, subjects = d.subjects, isbn = d.isbn, identifier = d.identifier)
        }
        return meta to html
    }

    /** What the library shows under a document's name: its type, and the pages for a PDF. */
    private fun label(ext: String, file: File): String = when (ext) {
        "pdf" -> {
            val pages = app.obsiread.pdf.PdfText.pageCount(file)
            when {
                pages <= 0 -> "PDF"
                pages == 1 -> "PDF · 1 page"
                else -> "PDF · $pages pages"
            }
        }
        "docx", "doc" -> "Word"
        "pptx", "ppt" -> "Slides"
        "xlsx", "xls", "csv", "tsv" -> "Sheets"
        "odt" -> "Writer"
        "epub" -> "EPUB"
        "md", "markdown" -> "Markdown"
        "rtf" -> "Rich text"
        "html", "htm", "xhtml" -> "Web page"
        else -> if (ext.isBlank()) "File" else ext.uppercase()
    }
}
