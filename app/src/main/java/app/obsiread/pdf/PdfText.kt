package app.obsiread.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import java.io.File

/**
 * Turns a PDF into the HTML the reader shows. The reader is the same one that shows articles, so
 * highlights, search, Listen and the picture menu work on a PDF too.
 *
 * On Android 15 and up the text is read page by page, pictures are cut out where they sit on the page,
 * and text printed on every page (a header, a page number) is left out. On older phones, and for PDFs
 * that are only pictures (a scan), each page is drawn as a picture instead.
 */
object PdfText {
    /** Can this phone read text out of a PDF? Android 15 and up can. */
    val canReadText: Boolean get() = Build.VERSION.SDK_INT >= 35

    /** Pages are drawn this many pixels wide: sharp on a phone, small enough for a whole page on disk. */
    private const val WIDTH = 1400

    /**
     * The PDF's text as HTML, one section per page, pictures where they sit on the page. Null when the
     * phone cannot read PDF text, or when the PDF has almost no text (a scan): the caller shows the pages.
     * [pics] is the folder the pictures are kept in.
     */
    fun article(pdf: File, pics: File?): String? {
        val pages = lines(pdf) ?: return null
        val chars = pages.sumOf { p -> p.sumOf { it.length } }
        if (pages.isEmpty() || chars < 60 * pages.size) return null
        val found = pics?.let { runCatching { PdfPictures.find(pdf, it) }.getOrNull() }.orEmpty()
        val repeated = PdfClean.repeated(pages)
        return buildString {
            val part = StringBuilder()
            fun flush() { append(paragraphs(part.toString(), joinLines = true)); part.setLength(0) }
            pages.forEachIndexed { i, lines ->
                // Each picture goes in before the line under it, so it sits where it is on the page.
                val left = found.filter { it.page == i }.sortedBy { it.line }.toMutableList()
                var pageStart = true
                lines.forEachIndexed { n, text ->
                    while (left.isNotEmpty() && left.first().line <= n) { flush(); append(img(left.removeAt(0))) }
                    if (PdfClean.key(text) in repeated) return@forEachIndexed
                    // Over a page break, text is joined only when the new page goes on mid-sentence (a small letter).
                    if (pageStart && text.trim().firstOrNull()?.isLowerCase() != true) flush()
                    pageStart = false
                    part.append(text).append('\n')
                }
                if (left.isNotEmpty()) { flush(); left.forEach { append(img(it)) } }
            }
            flush()
        }
    }

    private fun img(p: PdfPictures.Picture) = "<img src=\"" + Uri.fromFile(p.file) + "\">"

    /** Each page's lines of text, or null when the phone cannot read them. */
    fun lines(pdf: File): List<List<String>>? {
        if (Build.VERSION.SDK_INT < 35) return null
        return runCatching {
            ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { r -> (0 until r.pageCount).map { i -> r.openPage(i).use { p -> PdfPictures.lines(p) } } }
            }
        }.getOrNull()
    }

    /** How many pages the PDF has, or 0 when it cannot be opened. */
    fun pageCount(pdf: File): Int = runCatching {
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { it.pageCount } }
    }.getOrDefault(0)

    /**
     * Every page drawn as a picture, as HTML. Used when the text cannot be read: an older phone, or a
     * scan. Stops after [maxPages] so a huge PDF does not fill the phone.
     */
    fun picturePages(pdf: File, dir: File, maxPages: Int = 40): String {
        dir.mkdirs()
        val out = StringBuilder()
        val count = pageCount(pdf)
        for (i in 0 until minOf(count, maxPages)) {
            val file = File(dir, "page-${i + 1}.png")
            if (!file.exists()) {
                val bmp = render(pdf, i) ?: continue
                file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
            }
            out.append("<h6>Page ${i + 1}</h6><img src=\"").append(Uri.fromFile(file)).append("\">")
        }
        if (count > maxPages) out.append("<p>" + esc("This PDF has $count pages. The reader shows the first $maxPages. Open the file to read the rest.") + "</p>")
        return out.toString()
    }

    /** One page drawn, [width] pixels wide. Null when it cannot be drawn. */
    fun render(pdf: File, page: Int, width: Int = WIDTH): Bitmap? = runCatching {
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { r ->
                if (page !in 0 until r.pageCount) return null
                r.openPage(page).use { p ->
                    val w = width
                    val h = (p.height * (w.toFloat() / p.width.toFloat())).toInt().coerceIn(1, w * 6)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }.getOrNull()

    // ---------- text into paragraphs ----------

    /**
     * Plain text as paragraphs. A blank line starts a new one. With [joinLines] (PDF text), lines that run
     * on are joined, and a word broken with a hyphen at the end of a line is put back together.
     */
    fun paragraphs(text: String, joinLines: Boolean = false): String {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n').map { it.trimEnd() }
        val out = StringBuilder()
        val para = StringBuilder()
        val longest = lines.map { it.trim().length }.sorted().let { if (it.isEmpty()) 0 else it[(it.size * 0.8).toInt().coerceAtMost(it.lastIndex)] }
        val item = Regex("""^([•●▪◦‣\-–*]|\d{1,3}[.)])\s+""")
        fun flush() {
            val t = para.toString().trim()
            if (t.isNotEmpty()) {
                val bullet = item.find(t)
                if (bullet != null) out.append("<ul><li>").append(esc(t.substring(bullet.range.last + 1))).append("</li></ul>")
                else out.append("<p>").append(esc(t)).append("</p>")
            }
            para.setLength(0)
        }
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) { flush(); continue }
            if (item.containsMatchIn(line)) flush()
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

    /** Text as HTML, so a title or a sentence with & or < in it shows as it is. */
    fun esc(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
