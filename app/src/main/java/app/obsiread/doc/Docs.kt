package app.obsiread.doc

import android.os.Build
import android.os.ParcelFileDescriptor
import android.graphics.pdf.PdfRenderer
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
        setOf("html", "htm", "xhtml", "md", "markdown", "csv", "tsv", "docx", "pptx", "xlsx", "odt", "epub", "rtf", "pdf") + legacy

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
        if (kind in pdf) {
            // Text first, so highlights, Listen and search work. A scan shows its pages instead.
            return PdfText.article(file, pictures) ?: PdfText.picturePages(file, pictures ?: file.parentFile!!)
        }
        if (kind in pages) return DocHtml.body(file, "html")
        if (kind == "rtf") return paragraphs(rtf(file.readText()))
        // Plain text becomes paragraphs, so it reads and listens like any other page.
        if (kind == "txt" || kind == "text") return paragraphs(file.readText())
        DocHtml.body(file, kind)?.let { return it }
        if (kind in legacy) return legacyText(file)?.let { paragraphs(it) }
        // A type nobody knows: use it when it reads as text. A picture of an unknown type is not text.
        return sniffText(file)?.let { paragraphs(it) }
    }

    /** True when this file can be looked at as pages, as it was made. */
    fun hasPages(ext: String): Boolean = ext.lowercase() == "pdf" && Build.VERSION.SDK_INT >= 35

    // ---------- plain text into paragraphs ----------

    /**
     * Plain text as paragraphs. A blank line starts a new one. With [joinLines] (PDF text), lines that run
     * on are joined, and a word broken with a hyphen at the end of a line is put back together.
     */
    fun paragraphs(text: String, joinLines: Boolean = false): String {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n').map { it.trimEnd() }
        val out = StringBuilder()
        val para = StringBuilder()
        val longest = lines.map { it.trim().length }.sorted().let { if (it.isEmpty()) 0 else it[(it.size * 0.8).toInt().coerceAtMost(it.lastIndex)] }
        fun flush() {
            val t = para.toString().trim()
            if (t.isNotEmpty()) {
                val bullet = Regex("""^([•●▪◦‣\-–*]|\d{1,3}[.)])\s+""").find(t)
                if (bullet != null) out.append("<ul><li>").append(DocHtml.esc(t.substring(bullet.range.last + 1))).append("</li></ul>")
                else out.append("<p>").append(DocHtml.esc(t)).append("</p>")
            }
            para.setLength(0)
        }
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) { flush(); continue }
            val startsItem = Regex("""^([•●▪◦‣\-–*]|\d{1,3}[.)])\s+""").containsMatchIn(line)
            if (startsItem) flush()
            if (!joinLines) {
                if (para.isNotEmpty()) para.append(' ')
                para.append(line)
                continue
            }
            if (para.isEmpty()) para.append(line)
            else if (para.endsWith("-") && line.firstOrNull()?.isLowerCase() == true) { para.setLength(para.length - 1); para.append(line) }
            else { para.append(' ').append(line) }
            // A short line that ends a sentence ends the paragraph.
            if (line.length < longest * 0.7 && line.last() in ".!?:\"”") flush()
        }
        flush()
        return out.toString()
    }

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

    /** RTF to plain text: control words and groups out, paragraph marks kept. */
    fun rtf(src: String): String {
        val noGroups = src.replace(Regex("""\{\\\*[^{}]*\}"""), "").replace(Regex("""\{\\(fonttbl|colortbl|stylesheet|info)[\s\S]*?\}\s*\}"""), "")
        return noGroups
            .replace(Regex("""\\par[d]?\b ?"""), "\n")
            .replace(Regex("""\\line\b ?"""), "\n")
            .replace(Regex("""\\'([0-9a-fA-F]{2})""")) { m -> m.groupValues[1].toInt(16).toChar().toString() }
            .replace(Regex("""\\u(-?\d+)\??""")) { m -> m.groupValues[1].toInt().let { if (it < 0) it + 65536 else it }.toChar().toString() }
            .replace(Regex("""\\[a-zA-Z]+-?\d* ?"""), "")
            .replace(Regex("""[{}]"""), "")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    /** A file of an unknown type that is really text: shown as text. Binary files give null. */
    fun sniffText(file: File): String? {
        val buf = ByteArray(64 * 1024)
        val n = file.inputStream().use { it.read(buf) }
        if (n <= 0) return null
        val head = buf.copyOf(n)
        val bad = head.count { val c = it.toInt() and 0xFF; c < 9 || c in 14..31 }
        if (bad > head.size / 100) return legacyText(file)
        return runCatching { file.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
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
