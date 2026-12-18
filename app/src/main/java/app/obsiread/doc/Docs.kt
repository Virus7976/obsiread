package app.obsiread.doc

import app.obsi.core.doc.DocHtml
import app.obsi.core.doc.FileKind
import app.obsi.core.doc.TextBytes
import java.io.IOException
import app.obsiread.pdf.PdfText
import java.io.File
import java.util.zip.ZipFile

/**
 * Reads a file the reader was handed and turns it into HTML for the reader: PDF, Word, slides, sheets,
 * OpenDocument text, EPUB, Markdown, CSV, plain text, an old Office file, or a file that is only text
 * under another name. Null means the file has no readable text.
 *
 * [pictures] is a folder for a PDF's pictures. Without it, a PDF shows its text only.
 */
object Docs {
    /** Old Office files: no structure can be read, but the words can. */
    private val legacy = setOf("doc", "ppt", "xls", "pps", "dot", "wps", "pub")
    private val pages = setOf("html", "htm", "xhtml")
    private val pdf = setOf("pdf")

    /** The file types this app reads itself. Anything else is tried as text. */
    val known: Set<String> = DocHtml.texts + DocHtml.images +
        setOf("html", "htm", "xhtml", "md", "markdown", "csv", "tsv", "docx", "pptx", "xlsx", "odt", "epub", "rtf", "pdf",
            "fb2", "cbz", "mhtml", "mht") + legacy

    /** The types that are books: they go to the Books tab when added from a folder or a .zip of books. */
    val bookTypes: Set<String> = setOf("epub", "pdf", "fb2", "cbz")

    /** True when a file named [name] is a book, by its name. "x.fb2.zip" is a FictionBook. */
    fun isBookName(name: String): Boolean {
        val n = name.lowercase()
        return n.endsWith(".fb2.zip") || n.substringAfterLast('.', "") in bookTypes
    }

    /** True when this is a file the reader would make a good page of. */
    fun maybe(ext: String): Boolean = ext.lowercase() in known || ext.isBlank()

    /**
     * The file as HTML for the reader, or null when it holds no text.
     *
     * @param file the file on the phone.
     * @param ext the lower-cased type, like "pdf" or "docx".
     * @param pictures a folder for a PDF's pictures, or null to leave them out.
     */
    fun build(file: File, ext: String, pictures: File? = null): String? {
        val kind = ext.lowercase()
        // A type no reader here can open says so plainly, instead of showing junk.
        FileKind.refusal(kind)?.let { throw IOException(it) }
        if (kind == "zip") throw IOException("A .zip file can't be read as one document. Use Add books in the Books tab, or unzip it first.")
        if (kind in pdf) {
            PdfText.openError(file)?.let { throw IOException(it) }
            // Text first, so highlights, Listen and search work. A scan shows its pages instead.
            return PdfText.article(file, pictures) ?: PdfText.picturePages(file, pictures ?: file.parentFile!!)
        }
        if (kind in pages) return DocHtml.webPage(TextBytes.xml(file.readBytes()))
        // A web page saved as one file, as Chrome saves it.
        if (kind == "mhtml" || kind == "mht") return app.obsi.core.doc.Mhtml.html(file, pictures)?.let { DocHtml.webPage(it) }
        if (kind == "fb2") return app.obsi.core.doc.Fb2.read(file, pictures)?.html
        if (kind == "cbz") return app.obsi.core.doc.Cbz.read(file, pictures ?: file.parentFile!!, file.nameWithoutExtension)?.html
        if (kind == "rtf") return paragraphs(rtf(text(file)))
        // Plain text becomes paragraphs, so it reads and listens like any other page.
        if (kind == "txt" || kind == "text") return paragraphs(text(file))
        if (kind == "md" || kind == "markdown") return DocHtml.markdown(text(file))
        DocHtml.body(file, kind)?.let { return it }
        if (kind in legacy) return legacyText(file)?.let { paragraphs(it) }
        // A type nobody knows: use it when it reads as text. A picture of an unknown type is not text.
        return sniffText(file)?.let { paragraphs(it) }
    }

    /** True when this file can be looked at as pages, as it was made. Every phone can draw a PDF's pages. */
    fun hasPages(ext: String): Boolean = ext.lowercase() == "pdf"

    /** A text file's text, in its own encoding: UTF-8, UTF-16 or an older Windows one. */
    fun text(file: File): String = TextBytes.decode(file.readBytes())

    // ---------- plain text into paragraphs ----------

    /** Plain text as paragraphs; see the core's [app.obsi.core.doc.PdfHtml.paragraphs]. */
    fun paragraphs(text: String, joinLines: Boolean = false): String = app.obsi.core.doc.PdfHtml.paragraphs(text, joinLines)

    // ---------- old and unknown files ----------

    /**
     * The words in an old Office file. These keep text as runs of plain characters, in one byte or two
     * bytes per letter. Runs of real words are kept; the rest is binary and is dropped.
     */
    fun legacyText(file: File): String? {
        val bytes = file.readBytes()
        val runs = LinkedHashSet<String>()
        // Two bytes per letter (UTF-16LE), as newer old Office files keep text.
        run {
            val sb = StringBuilder()
            var i = 0
            while (i + 1 < bytes.size) {
                val c = (bytes[i].toInt() and 0xFF) or ((bytes[i + 1].toInt() and 0xFF) shl 8)
                val ch = c.toChar()
                if (ch == '\r' || ch == '\n' || ch == '\u000b') sb.append('\n')
                else if (ch.isLetterOrDigit() || ch in " .,;:!?'\"()-–—’“”&%$/\t") sb.append(ch)
                else { keep(sb, runs); sb.setLength(0) }
                i += 2
            }
            keep(sb, runs)
        }
        // One byte per letter, as older files keep text.
        run {
            val sb = StringBuilder()
            for (b in bytes) {
                val c = b.toInt() and 0xFF
                val ch = if (c in 0x80..0x9F) ' ' else c.toChar()
                if (c == 13 || c == 10 || c == 11) sb.append('\n')
                else if (c in 32..126 || c in 0xA0..0xFF) sb.append(ch)
                else { keep(sb, runs); sb.setLength(0) }
            }
            keep(sb, runs)
        }
        val text = runs.joinToString("\n\n").trim()
        return text.takeIf { it.length > 40 }
    }

    /** Keeps a run that reads like words: long enough, mostly letters and spaces, with real words in it. */
    private fun keep(sb: StringBuilder, into: MutableSet<String>) {
        val t = sb.toString().replace(Regex("[ \t]+"), " ").trim()
        if (t.length < 24) return
        val letters = t.count { it.isLetter() }
        val spaces = t.count { it == ' ' }
        if (letters < t.length * 0.6 || spaces < t.length / 14) return
        // Font names and style names are binary filler, not text.
        if (Regex("""(Times New Roman|Calibri|Arial|Normal|Default Paragraph Font|Microsoft|Heading \d|Table Grid)""").findAll(t).count() > 2) return
        into += t
    }

    /**
     * RTF to plain text: control words and hidden groups (fonts, colours, pictures, list tables) out,
     * paragraph marks kept. Accented letters and curly quotes come out once, in the file's code page.
     */
    fun rtf(src: String): String {
        val out = StringBuilder(src.length / 2)
        // Each group keeps its own "skip this group" flag and how many fallback characters follow a \u letter.
        val skipStack = ArrayDeque<Boolean>()
        val ucStack = ArrayDeque<Int>()
        var skip = false
        var uc = 1
        var pendingSkip = 0
        var codePage: java.nio.charset.Charset = cp1252
        val bytes = java.io.ByteArrayOutputStream()
        fun flushBytes() { if (bytes.size() > 0) { if (!skip) out.append(String(bytes.toByteArray(), codePage)); bytes.reset() } }
        fun emit(s: String) { flushBytes(); if (!skip) out.append(s) }
        val hidden = setOf("fonttbl", "colortbl", "stylesheet", "info", "pict", "object", "themedata", "colorschememapping",
            "latentstyles", "datastore", "listtable", "listoverridetable", "rsidtbl", "generator", "xmlnstbl", "mmathPr", "header", "footer",
            "headerl", "headerr", "headerf", "footerl", "footerr", "footerf", "fldinst", "bkmkstart", "bkmkend", "revtbl", "filetbl", "pgdsctbl")
        var i = 0
        var groupStart = false
        while (i < src.length) {
            val c = src[i]
            when {
                c == '{' -> { flushBytes(); skipStack.addLast(skip); ucStack.addLast(uc); groupStart = true; i++; continue }
                c == '}' -> { flushBytes(); skip = skipStack.removeLastOrNull() ?: false; uc = ucStack.removeLastOrNull() ?: 1; pendingSkip = 0; i++ }
                c == '\\' && i + 1 < src.length -> {
                    val n = src[i + 1]
                    when {
                        n == '\\' || n == '{' || n == '}' -> { if (pendingSkip > 0) pendingSkip-- else emit(n.toString()); i += 2 }
                        n == '*' -> { skip = true; i += 2 }
                        n == '~' -> { emit("\u00A0"); i += 2 }
                        n == '_' -> { emit("\u2011"); i += 2 }
                        n == '-' -> i += 2
                        n == '\'' -> {
                            val hex = src.substring(i + 2, minOf(i + 4, src.length)).toIntOrNull(16)
                            if (pendingSkip > 0) pendingSkip-- else if (hex != null) bytes.write(hex)
                            i += 4
                        }
                        n == '\n' || n == '\r' -> { emit("\n"); i += 2 }
                        n.isLetter() -> {
                            var j = i + 1
                            while (j < src.length && src[j].isLetter()) j++
                            val word = src.substring(i + 1, j)
                            var k = j
                            if (k < src.length && (src[k] == '-' || src[k].isDigit())) { k++; while (k < src.length && src[k].isDigit()) k++ }
                            val num = src.substring(j, k).toIntOrNull()
                            if (k < src.length && src[k] == ' ') k++
                            i = k
                            if (groupStart && word in hidden) skip = true
                            when (word) {
                                "par", "line", "sect", "page", "row" -> emit("\n")
                                "tab", "cell" -> emit("\t")
                                "emdash" -> emit("\u2014"); "endash" -> emit("\u2013")
                                "lquote" -> emit("\u2018"); "rquote" -> emit("\u2019")
                                "ldblquote" -> emit("\u201C"); "rdblquote" -> emit("\u201D")
                                "bullet" -> emit("\u2022")
                                "uc" -> uc = num ?: 1
                                "u" -> if (num != null) { emit(String(Character.toChars(if (num < 0) num + 65536 else num))); pendingSkip = uc }
                                "ansicpg" -> num?.let { cp -> TextBytes.charset("windows-$cp")?.let { codePage = it } ?: TextBytes.charset("cp$cp")?.let { codePage = it } }
                                "pard", "plain" -> {}
                            }
                        }
                        else -> i += 2
                    }
                    groupStart = false
                    continue
                }
                c == '\r' || c == '\n' -> i++
                else -> {
                    if (pendingSkip > 0) pendingSkip-- else { flushBytes(); if (!skip) out.append(c) }
                    i++
                }
            }
            groupStart = false
        }
        flushBytes()
        return out.toString().replace(Regex("[ \t]+\n"), "\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private val cp1252: java.nio.charset.Charset = java.nio.charset.Charset.forName("windows-1252")

    /** A file of an unknown type that is really text: shown as text. Binary files give null. */
    fun sniffText(file: File): String? {
        val buf = ByteArray(64 * 1024)
        val n = file.inputStream().use { it.read(buf) }
        if (n <= 0) return null
        val head = buf.copyOf(n)
        val bad = head.count { val c = it.toInt() and 0xFF; c < 9 || c in 14..31 }
        if (bad > head.size / 100) return legacyText(file)
        return runCatching { text(file) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    // ---------- zip ----------

    class Entry(val path: String, val size: Long)

    /** What is inside a zip file. Folders and system files are left out. */
    fun zipEntries(file: File): List<Entry> = ZipFile(file).use { z ->
        z.entries().asSequence().filter { !it.isDirectory && !it.name.startsWith("__MACOSX") && !it.name.substringAfterLast('/').startsWith(".") }
            .map { Entry(it.name, it.size) }.sortedBy { it.path.lowercase() }.toList()
    }

    /** Takes one file out of a zip into [dir], and returns it. */
    fun unzip(file: File, path: String, dir: File): File {
        val name = path.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_")
        val out = File(dir, app.obsiread.data.Clipper.idFor(file.path + path).take(8) + "-" + name)
        if (out.length() > 0) return out
        ZipFile(file).use { z -> z.getInputStream(z.getEntry(path)).use { i -> out.outputStream().use { o -> i.copyTo(o) } } }
        return out
    }
}
