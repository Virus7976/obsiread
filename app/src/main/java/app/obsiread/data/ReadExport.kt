package app.obsiread.data

import app.obsi.core.ObsiApp
import app.obsi.core.data.Highlight
import app.obsi.core.export.ExportDoc
import app.obsi.core.export.ExportNames
import app.obsi.core.export.ExportPictures
import app.obsi.core.export.ObsiFile
import app.obsi.core.link.Links
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import java.io.File

/**
 * The pure part of Save and share in ObsiRead: an article or book as one [ExportDoc], as a `.obsi` item, and a
 * `.obsi` item taken back in. No Android here but `java.io`, so it is tested on the computer.
 */
object ReadExport {
    /** The asset name of an article's saved text inside a `.obsi` file. */
    const val ARTICLE_ASSET = "article.html"

    /** The largest original file put inside a `.obsi` file. A bigger book goes as its text. */
    const val MAX_FILE_IN_OBSI = 200L * 1024 * 1024

    /** Files that come out as they came in (the "Original file" row). */
    val originalKinds = setOf("epub", "pdf", "cbz", "fb2", "docx", "doc", "odt", "rtf", "md", "txt", "pptx", "xlsx")

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false; explicitNulls = false }

    /** What it is, one word: "book", "file" or "article". Goes into frontmatter and the `.obsi` file. */
    fun kind(meta: ArticleMeta): String = when {
        meta.isBook -> "book"
        meta.doc -> "file"
        else -> "article"
    }

    /** What the group of whole-item rows is called in the sheet: "Book", "File", "Article". */
    fun groupName(meta: ArticleMeta): String = kind(meta).replaceFirstChar { it.uppercase() }

    /** "2024-05-01" or "2024-05-01T10:00:00Z" as milliseconds, or 0 when it is not a date. */
    fun publishedMillis(published: String): Long {
        val day = Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(published.trim()) ?: return 0L
        return runCatching {
            val (y, m, d) = day.destructured
            java.time.LocalDate.of(y.toInt(), m.toInt(), d.toInt()).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrDefault(0L)
    }

    /**
     * The article or book as a document. [html] is its stored text (null or blank for a "highlights only" file);
     * [place] says where each highlight is for people ("p. 12", "40% in"). Highlights are marked in the body.
     */
    fun doc(a: Article, html: String?, place: (Highlight) -> String = { Place.label(it.startSec, a.meta.words) }): ExportDoc {
        val m = a.meta
        val marks = a.highlights.filter { it.text.isNotBlank() || it.note.isNotBlank() }.sortedBy { it.startSec }
            .map { h -> ExportDoc.Mark.of(h, place = place(h), link = Links.readLink(m.id, h.startSec)) }
        val date = publishedMillis(m.published)
        val props = buildMap {
            if (date == 0L && m.published.isNotBlank()) put("published", m.published)
            if (m.series.isNotBlank()) put("series", m.series + if (m.seriesIndex > 0) " " + m.seriesIndex.toString().removeSuffix(".0") else "")
            if (m.publisher.isNotBlank()) put("publisher", m.publisher)
            if (m.isbn.isNotBlank()) put("isbn", m.isbn)
            if (m.words > 0) put("words", m.words.toString())
        }
        return ExportDoc(
            title = m.title, author = m.author, url = m.url, site = m.siteName, date = date, kind = kind(m), app = ObsiApp.Read.title,
            blocks = if (html.isNullOrBlank()) emptyList() else ExportDoc.blocksFromHtml(html, m.url),
            highlights = marks, tags = a.tags, link = Links.readLink(m.id),
            language = m.lang.ifBlank { "en" }, summary = m.description.takeIf { m.isBook }.orEmpty(), properties = props,
            // A deep analysis links each point to where it is said: the word ObsiRead opens at.
            openAt = { w -> Links.readLink(m.id, w) },
        ).markBody()
    }

    /** The meta that goes inside a `.obsi` file: nothing that only makes sense on this phone. */
    fun portableMeta(m: ArticleMeta): ArticleMeta = m.copy(docPath = "", source = "", shelf = "")

    /**
     * The `.obsi` item: opens on any phone with ObsiRead at [word] (your place), with every highlight. The meta goes
     * in [ObsiFile.Item.extra] so the friend's library shows it as you see it.
     */
    fun obsiItem(a: Article, word: Int = a.placeWord): ObsiFile.Item = ObsiFile.Item(
        app = ObsiFile.appKey(ObsiApp.Read), kind = kind(a.meta), id = a.meta.id, url = a.meta.url,
        title = a.meta.title, author = a.meta.author,
        place = ObsiFile.Place(word = word.takeIf { it > 0 }),
        highlights = a.highlights, tags = a.tags,
        extra = buildJsonObject { put("meta", json.encodeToJsonElement(ArticleMeta.serializer(), portableMeta(a.meta))) },
    )

    /** The meta inside a `.obsi` item, or null when it has none (a file from another app's version). */
    fun metaOf(item: ObsiFile.Item): ArticleMeta? = runCatching {
        item.extra?.get("meta")?.let { json.decodeFromJsonElement(ArticleMeta.serializer(), it) }
    }.getOrNull()?.takeIf { it.id.isNotBlank() }

    /** The asset name the original file goes in as: "Dune.epub". */
    fun fileAssetName(m: ArticleMeta, file: File): String = ExportNames.fileName(m.title, m.docExt.ifBlank { file.extension })

    /** True for a file worth giving back as it came in. */
    fun hasOriginal(m: ArticleMeta, file: File?): Boolean =
        m.doc && file != null && file.isFile && m.docExt.ifBlank { file.extension }.lowercase() in originalKinds

    /**
     * Highlights from a `.obsi` file added to [a]: the ones it does not have yet (by id). Each new one is stamped in
     * [Article.markAt], and taken out of [Article.marksGone], so sync keeps it. Tags are joined.
     */
    fun takeIn(a: Article, item: ObsiFile.Item, now: Long = System.currentTimeMillis()): Article {
        val have = a.highlights.map { it.id }.toSet()
        val fresh = item.highlights.filter { it.id.isNotBlank() && it.id !in have }
        val tags = (a.tags + item.tags).distinctBy { it.lowercase() }
        if (fresh.isEmpty() && tags == a.tags) return a
        return a.copy(
            highlights = (a.highlights + fresh).sortedBy { it.startSec },
            markAt = a.markAt + fresh.associate { it.id to now },
            marksGone = a.marksGone - fresh.map { it.id }.toSet(),
            tags = tags,
        )
    }

    /** "Opened with 3 new highlights." and the like, after [takeIn]. */
    fun saidAfter(before: Article?, after: Article): String {
        val added = after.highlights.size - (before?.highlights?.size ?: 0)
        return when {
            before == null && after.highlights.isNotEmpty() -> "Added, with ${count(after.highlights.size)}."
            before == null -> "Added to your library."
            added > 0 -> "Added ${count(added)}."
            else -> "Already in your library."
        }
    }

    private fun count(n: Int) = if (n == 1) "1 highlight" else "$n highlights"

    /** The type of a picture file from its first bytes, for pictures a book keeps on the phone. */
    fun pictureFromFile(f: File, max: Long = ExportPictures.MAX_PICTURE): ExportDoc.Picture? {
        if (!f.isFile || f.length() > max || f.length() == 0L) return null
        val bytes = runCatching { f.readBytes() }.getOrNull() ?: return null
        val mime = ExportPictures.sniff(bytes) ?: return null
        return ExportDoc.Picture(bytes, mime)
    }

    /** A picture's file on the phone from its src (`file:///...` or a plain path), or null for a web picture. */
    fun localFile(src: String): File? = when {
        src.startsWith("file:") -> runCatching { File(java.net.URI(src)) }.getOrNull()
        src.startsWith("/") -> File(src)
        else -> null
    }
}
