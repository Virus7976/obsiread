package app.obsiread.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File

/**
 * Turns a PDF into the HTML the reader shows. The reader is the same one that shows articles, so
 * highlights, search, Listen and the picture menu work on a PDF too.
 *
 * On Android 15 and up (and 12 to 14 with a recent system update) the text is read page by page, pictures are cut out where they sit on the page,
 * and text printed on every page (a header, a page number) is left out. On older phones, and for PDFs
 * that are only pictures (a scan), each page is drawn as a picture instead.
 */
object PdfText {
    /** Can this phone read text out of a PDF? Android 15 and up can, and 12 to 14 with a recent system update. */
    val canReadText: Boolean get() = app.obsi.core.doc.PdfTextDoc.available

    /** Pages are drawn this many pixels wide: sharp on a phone, small enough for a whole page on disk. */
    private const val WIDTH = 1400

    /**
     * The PDF's text as HTML, one section per page, pictures where they sit on the page. Null when the
     * phone cannot read PDF text, or when the PDF has almost no text (a scan): the caller shows the pages.
     * [pics] is the folder the pictures are kept in. Built by the core, the same way as in ObsiLearn.
     */
    fun article(pdf: File, pics: File?): String? = app.obsi.core.doc.PdfHtml.article(pdf, pics)

    /** Each page's lines of text, or null when the phone cannot read them. */
    fun lines(pdf: File): List<List<String>>? = app.obsi.core.doc.PdfTextDoc.lines(pdf)

    /** How many pages the PDF has, or 0 when it cannot be opened. */
    fun pageCount(pdf: File): Int = runCatching {
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { it.pageCount } }
    }.getOrDefault(0)

    /**
     * Every page drawn as a picture, as HTML. Used when the text cannot be read: an older phone, or a
     * scan. Stops after [maxPages] so a huge PDF does not fill the phone. Null when no page could be drawn.
     */
    fun picturePages(pdf: File, dir: File, maxPages: Int = 40): String? {
        dir.mkdirs()
        val out = StringBuilder()
        val count = pageCount(pdf)
        for (i in 0 until minOf(count, maxPages)) {
            // A page drawn by an older version is kept as it is.
            val old = File(dir, "page-${i + 1}.png")
            val file = if (old.exists()) old else File(dir, "page-${i + 1}.jpg")
            if (!file.exists()) {
                val bmp = render(pdf, i) ?: continue
                file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                bmp.recycle()
            }
            out.append("<h6>Page ${i + 1}</h6><img src=\"").append(Uri.fromFile(file)).append("\">")
        }
        if (out.isEmpty()) return null
        if (count > maxPages) out.append("<p>" + esc("This PDF has $count pages. Here are the first $maxPages. Use Show as PDF in the ⋮ menu to read all $count.") + "</p>")
        return out.toString()
    }

    /**
     * Why the PDF cannot be opened at all, in one plain sentence, or null when it opens. A PDF locked
     * with a password says so.
     */
    fun openError(pdf: File): String? = try {
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { if (it.pageCount <= 0) "This PDF has no pages." else null } }
    } catch (e: SecurityException) {
        "This PDF is locked with a password. Remove the password, then add it again."
    } catch (e: Throwable) {
        "This PDF is damaged, so it can't be opened."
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

    /** Plain text as paragraphs; see the core's [app.obsi.core.doc.PdfHtml.paragraphs]. */
    fun paragraphs(text: String, joinLines: Boolean = false): String = app.obsi.core.doc.PdfHtml.paragraphs(text, joinLines)

    /** Text as HTML, so a title or a sentence with & or < in it shows as it is. */
    fun esc(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
