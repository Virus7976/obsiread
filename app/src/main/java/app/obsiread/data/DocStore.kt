package app.obsiread.data

import android.content.Context
import android.net.Uri
import app.obsi.core.doc.FileKind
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
        if (last.lowercase().endsWith(".fb2.zip")) return "fb2"
        return last.substringAfterLast('.', "").lowercase().let { if (it.length in 1..8 && it.all { c -> c.isLetterOrDigit() }) it else "" }
    }

    /**
     * True when a web address names a document this app can read. A page that ends in .html (as many news
     * sites do), or a code file, is read as a web page, not downloaded.
     */
    fun looksLikeDoc(url: String): Boolean = isWebDoc(ext(url))

    /** The types a web link is downloaded as a file for. Pages and code files are read as web pages. */
    fun isWebDoc(ext: String): Boolean = ext in Docs.known && ext !in notWebDocs

    private val notWebDocs = setOf(
        "html", "htm", "xhtml", "php", "asp", "aspx", "jsp",
        "js", "css", "json", "xml", "py", "kt", "java", "c", "cpp", "cs", "sh", "yaml", "yml", "log",
    )

    /** A document's name for the library: the last part of the address without its type. */
    fun title(url: String, ext: String = ext(url), fallback: String = "A document"): String {
        val last = Uri.decode(url.substringBefore('#').substringBefore('?').substringAfterLast('/'))
        val name = if (ext.isNotEmpty()) last.substringBeforeLast('.', last) else last
        return name.ifBlank { fallback }.trim().ifBlank { fallback }
    }

    /** The file for an article, or null when it is gone. */
    fun file(context: Context, id: String): File? =
        dir(context).listFiles()?.firstOrNull { (it.name.startsWith("$id.") || it.name == id) && it.length() > 0 }

    /** Where a document called [id] is kept, with its type. */
    fun target(context: Context, id: String, ext: String): File = File(dir(context), if (ext.isBlank()) id else "$id.$ext")

    /** The figures and page drawings of a document. */
    fun pictureDir(context: Context, id: String): File = File(pictures(context), id)

    /**
     * Copies a file picked on the phone into the document folder, in place of the one there. Returns the
     * copy, or null. A copy that fails half way leaves the old file as it was.
     */
    fun copy(context: Context, uri: Uri, id: String, ext: String): File? {
        val target = target(context, id, ext)
        val tmp = File(dir(context), ".incoming-" + System.nanoTime())
        return try {
            context.contentResolver.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            if (tmp.length() <= 0) return null
            target.delete()
            if (!tmp.renameTo(target)) tmp.copyTo(target, overwrite = true)
            target.takeIf { it.length() > 0 }
        } catch (e: Exception) {
            // A full phone is said so; any other failure is "could not be read" by the caller.
            fullPhone(tmp, e)
            null
        } finally {
            tmp.delete()
        }
    }

    /** Throws with "Your phone is full" when [e] is a full disk, after telling the app. Otherwise does nothing. */
    private fun fullPhone(file: File, e: Throwable) {
        val words = SaveWords.of(e)
        if (words == SaveWords.of(null)) return
        android.util.Log.w("ObsiRead", "Could not save ${file.name}", e)
        runCatching { app.obsi.core.data.StoreFiles.onFail?.invoke(file.name) }
        throw IOException(words, e)
    }

    /**
     * The type to read a file as: what is in it first, then the type its app gave, then its name. Throws
     * with a plain reason for a type that cannot be read (like MOBI).
     */
    fun kindOf(file: File, named: String, mime: String?): String {
        val known = named.takeIf { it in Docs.known || FileKind.refusal(it) != null || it == "zip" }.orEmpty()
        val kind = FileKind.decide(known, FileKind.fromMime(mime), FileKind.sniff(file))
        FileKind.refusal(kind)?.let { throw IOException(it) }
        // A name no reader knows, and nothing in the file says more: tried as text.
        return kind.ifBlank { named }
    }

    /**
     * Takes a file the phone picked or another app shared. Returns its id, the name to show and its type,
     * or null when the file cannot be copied.
     */
    fun take(context: Context, uri: Uri, shownName: String?): Triple<String, String, String>? {
        val named = ext(shownName.orEmpty())
        val name = (shownName ?: "A document").substringAfterLast('/').substringAfterLast(':')
            .let { if (named.isNotEmpty()) it.substringBeforeLast('.', it).removeSuffix(".fb2") else it }.trim().ifBlank { "A document" }
        // Copied first, then named by what is in it, so the same file picked twice (or from two places) is one book.
        val tmp = File(dir(context), ".incoming-" + System.nanoTime())
        try {
            // A copy that stops half way is never kept as the file: a full phone says so, anything else is unreadable.
            try {
                context.contentResolver.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            } catch (e: Exception) {
                fullPhone(tmp, e)
                return null
            }
            if (tmp.length() <= 0) return null
            // Typed by what is in it: a file with no type in its name, or the wrong one, still reads.
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            val ext = kindOf(tmp, named, mime)
            val id = contentId(name, tmp)
            val target = target(context, id, ext)
            if (target.length() == tmp.length()) return Triple(id, name, ext)
            target.delete()
            if (!tmp.renameTo(target)) {
                try { tmp.copyTo(target, overwrite = true) } catch (e: Exception) { target.delete(); fullPhone(target, e); return null }
            }
            return Triple(id, name, ext).takeIf { target.length() == tmp.length() || (target.length() > 0 && !tmp.exists()) }
        } finally {
            tmp.delete()
        }
    }

    /** A file's id from what it holds: its name, its size and its first bytes. */
    fun contentId(name: String, file: File): String {
        val head = ByteArray(HEAD_BYTES)
        val n = file.inputStream().use { input ->
            var got = 0
            while (got < head.size) { val r = input.read(head, got, head.size - got); if (r <= 0) break; got += r }
            got
        }
        return contentId(name, file.length(), head.copyOf(n))
    }

    /** The same file always gets the same id, wherever it was picked from. */
    fun contentId(name: String, size: Long, head: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-1")
        md.update((name.trim().lowercase() + "\n" + size + "\n").toByteArray())
        md.update(head)
        return "f" + md.digest().take(8).joinToString("") { "%02x".format(it) }
    }

    private const val HEAD_BYTES = 64 * 1024

    /**
     * Downloads a document from the web. Returns the file, or null when the server answered with a web page
     * instead (read it as a page then). Throws with plain words on any other failure: no internet, the
     * site's own error, a full phone. [onType] hears the type the server said it sent, like "application/pdf".
     */
    fun download(url: String, into: File, client: okhttp3.OkHttpClient, onType: (String) -> Unit = {}): File? {
        try {
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) ObsiRead")
                .build()
            client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) throw IOException(app.obsi.core.data.HttpWords.say(res.code, "The site"))
                val body = res.body ?: throw IOException("The site sent nothing.")
                // A page that answers with a web page is not a document, even when its address said so.
                val type = body.contentType()?.toString().orEmpty()
                if (type.contains("text/html", true) && into.name.substringAfterLast('.').lowercase() !in setOf("html", "htm")) return null
                onType(type)
                try {
                    into.outputStream().use { out -> body.byteStream().copyTo(out) }
                } catch (e: IOException) {
                    fullPhone(into, e)
                    throw e
                }
            }
            if (into.length() <= 4) throw IOException("The site sent an empty file.")
            return into
        } catch (e: Throwable) {
            into.delete()
            if (e is IOException && e.message == SaveWords.of(e)) throw e
            throw IOException(app.obsi.core.data.HttpWords.error(e, "Could not download that file."), e)
        }
    }

    /**
     * The type a web address says it sends, like "application/pdf", from a quick HEAD request. Null when the
     * server does not answer one. Lets a document link with no ".pdf" in it (arXiv's /pdf/…) be downloaded
     * as a file instead of read as a page first.
     */
    fun headType(url: String, client: okhttp3.OkHttpClient): String? = runCatching {
        val quick = client.newBuilder()
            .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        val request = okhttp3.Request.Builder().url(url).head().header("User-Agent", "Mozilla/5.0 (Linux; Android 14) ObsiRead").build()
        quick.newCall(request).execute().use { res -> if (res.isSuccessful) res.header("Content-Type") else null }
    }.getOrNull()

    /** True when the server's [mime] type is a document this app downloads, not a web page. */
    fun isDocType(mime: String?): Boolean {
        val k = FileKind.fromMime(mime) ?: return false
        return k != "html" && (isWebDoc(k) || FileKind.refusal(k) != null)
    }

    /** The library id for a document from the web: the same address always gets the same name. */
    fun idForUrl(url: String): String = Clipper.idFor(Clipper.canonical(url))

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
        FileKind.refusal(ext)?.let { throw IOException(it) }
        if (ext == "epub") {
            if (app.obsi.core.data.Epub.locked(file)) throw IOException("This book is locked with DRM, so it can't be opened here. Use a DRM-free copy.")
            return book(file, dir, id, title, url)
        }
        // A FictionBook or a comic: a book with its own name, author and cover.
        if (ext == "fb2") return app.obsi.core.doc.Fb2.read(file, dir)?.let { other(it, file, id, title, url, ext) }
        if (ext == "cbz") return app.obsi.core.doc.Cbz.read(file, dir, title)?.let { other(it, file, id, title, url, ext) }
        val md = ext.lowercase() in setOf("md", "markdown")
        // An Obsidian note shows the way Obsidian shows it, with its pictures from the vault.
        val note = if (md) runCatching {
            val settings = (context.applicationContext as? app.obsi.core.ObsiHost)?.settings?.value
            app.obsi.core.obsidian.VaultFiles.noteHtml(context, settings, Docs.text(file), dir)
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
    const val BOOK_VER = 6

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

    /** A FictionBook or a comic, read by the core: its details as the file gives them. */
    private fun other(b: app.obsi.core.doc.DocBook, file: File, id: String, title: String, url: String, ext: String): Pair<ArticleMeta, String> {
        val words = Markdown.from(b.html).split(Regex("\\s+")).count { it.isNotBlank() }
        val meta = ArticleMeta(
            id = id,
            title = b.title.ifBlank { title },
            author = b.author,
            description = b.description,
            url = url,
            site = label(ext, file),
            image = b.cover?.let { android.net.Uri.fromFile(it).toString() }.orEmpty(),
            words = words,
            lang = b.language.take(2).lowercase(),
            doc = true,
            docExt = ext,
            docPath = (file.parentFile?.name ?: "docs") + "/" + file.name,
            series = b.series,
            seriesIndex = b.seriesIndex,
            bookVer = BOOK_VER,
        )
        return meta to b.html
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
        "html", "htm", "xhtml", "mhtml", "mht" -> "Web page"
        "fb2" -> "FictionBook"
        "cbz" -> "Comic"
        "txt", "text" -> "Text"
        else -> if (ext.isBlank()) "File" else ext.uppercase()
    }
}
