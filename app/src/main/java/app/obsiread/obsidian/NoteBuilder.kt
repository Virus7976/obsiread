package app.obsiread.obsidian

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import app.obsi.core.data.AppSettings
import app.obsi.core.data.ClipTemplate
import app.obsiread.data.Article
import app.obsi.core.data.TemplateProperty
import app.obsiread.data.Place
import java.time.ZonedDateTime



/** How ObsiRead writes an article's or a book's note. What every Obsi app writes the same way is in core's [NoteKit]. */
object NoteBuilder : NoteShape<Article> {
    /**
     * A link that opens the web page scrolled to [text], with the words marked. Browsers call this a
     * text fragment. Long text is cut to its first and last few words, the way Chrome makes these links.
     */
    fun quoteLink(url: String, text: String, itemId: String = "", word: Double = -1.0): String {
        // A book, file, picture or note with no web page: the link opens it in ObsiRead, at the quote.
        if (url.isBlank()) return if (itemId.isBlank()) "" else Links.readLink(itemId, word)
        val words = text.replace(Regex("\\s+"), " ").trim().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return url
        fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20").replace("-", "%2D").replace(",", "%2C")
        val frag = if (words.size <= 8) enc(words.joinToString(" "))
        else enc(words.take(4).joinToString(" ")) + "," + enc(words.takeLast(4).joinToString(" "))
        return url.substringBefore('#') + "#:~:text=" + frag
    }

    /** The colour is a coloured circle right after the opening marks, then the text. */
    fun styled(h: app.obsi.core.data.Highlight, settings: AppSettings): String = NoteKit.styled(h, settings)

    /**
     * One highlight as it goes into the note. Its place is how far in it is; its link opens the page at the
     * quote, or the comment it is in. A book's quote names its chapter on the link, like Readest: [Chapter 7 ↗](...).
     */
    fun highlightEntry(video: Article, h: app.obsi.core.data.Highlight, settings: AppSettings, withChapter: Boolean = true): String {
        val place = Place.label(h.startSec, video.meta.words)
        val chapter = { if (withChapter) chapterOf(video, h.startSec) else null }
        return when {
            // A picture alone: the picture stands where the quote's words go.
            h.picture && h.pictures.isNotEmpty() ->
                NoteKit.entry(h, video.highlights, settings, place, pageComment(video, "") ?: video.meta.url.ifBlank { Links.readLink(video.meta.id, h.startSec) }, chapter = chapter())
            // A note with no highlighted words has no place of its own in a page.
            h.text.isBlank() -> NoteKit.entry(h, video.highlights, settings, place, "", timedNote = false)
            // Highlights made before pictures were kept look them up in the page, when the reader shows pictures.
            else -> NoteKit.entry(
                h, video.highlights, settings, place, pageComment(video, h.text) ?: quoteLink(video.meta.url, h.text, video.meta.id, h.startSec),
                pictures = h.pictures.ifEmpty { if (video.picturesOn(settings)) picturesOf(video, h) else emptyList() },
                chapter = chapter(),
            )
        }
    }

    override fun itemId(item: Article) = item.meta.id
    override fun highlightsOf(item: Article) = item.highlights
    override fun entry(item: Article, h: app.obsi.core.data.Highlight, settings: AppSettings) = highlightEntry(item, h, settings)
    override fun entryWithoutChapter(item: Article, h: app.obsi.core.data.Highlight, settings: AppSettings) = highlightEntry(item, h, settings, withChapter = false)
    override fun wordsOf(item: Article) = vocabFor(item)

    /** The chapters of each book, by id and size, so a note with many quotes reads the book once. */
    private val chapterCache = java.util.concurrent.ConcurrentHashMap<String, List<app.obsi.core.ui.Heading>>()

    /**
     * The article as the reader built it: the same cache key (title, byline, picture), so a big book is never
     * built a second time for its note, and word numbers are the reader's.
     */
    private fun built(video: Article): ArticleDoc.Built? = runCatching {
        val m = video.meta
        ArticleDoc.cached(m.id, versionOf(m.id), m.title, app.obsiread.ui.bylineOf(m), m.image) { bodyOf(m.id) }
    }.getOrNull()

    /** The heading of the part of a book that [word] is in, or null for a web article or a book with no headings. */
    fun chapterOf(video: Article, word: Double): String? {
        if (!video.meta.doc) return null
        val heads = chapterCache.getOrPut("${video.meta.id}|${video.meta.words}|${versionOf(video.meta.id)}") {
            val b = built(video) ?: return null
            runCatching { app.obsi.core.ui.headingsOf(b) }.getOrDefault(emptyList())
        }
        val h = heads.lastOrNull { it.word <= word.toInt() } ?: return null
        // Only what a link label can hold: one line, no brackets.
        return h.text.replace(Regex("\\s+"), " ").replace(Regex("[\\[\\]()]"), "").trim().take(60).ifBlank { null }
    }

    /** The pictures between the highlight's first and last word. */
    fun picturesOf(video: Article, h: app.obsi.core.data.Highlight): List<String> {
        if (h.w0 < 0 || h.w1 <= h.w0) return emptyList()
        val b = built(video) ?: return emptyList()
        return runCatching { ArticleDoc.picturesIn(b, h.w0, h.w1) }.getOrDefault(emptyList())
    }

    /** The saved page of an article, by id. The app sets it when it starts. */
    @Volatile var bodyOf: (String) -> String? = { null }

    /** The saved page's size and time, which change when it does (Library.bodyVersion). The app sets it when it starts. */
    @Volatile var versionOf: (String) -> String? = { null }

    /** The comment link for a web page. Books and files have no comments, so their (big) text is never parsed for them. */
    private fun pageComment(video: Article, text: String): String? = if (video.meta.doc) null else commentLink(video.meta.id, text)

    /** For each saved page: the text of each comment and its own link. */
    private val commentCache = java.util.concurrent.ConcurrentHashMap<String, List<Pair<String, String>>>()

    /** The comments in a saved page, with their links. */
    internal fun commentLinks(html: String): List<Pair<String, String>> =
        org.jsoup.Jsoup.parse(html).select("comment[url]").map { c ->
            squash(c.selectFirst("cbody")?.text().orEmpty()) to c.attr("url")
        }.filter { it.first.isNotEmpty() }

    private fun squash(s: String) = s.replace(Regex("\\s+"), " ").trim()

    /**
     * When a highlight is in a comment, the link to that comment. On Reddit it shows the comments
     * it answers too, so the highlight is read in its place in the thread. Null when it is not in a comment.
     */
    fun commentLink(id: String, text: String, comments: List<Pair<String, String>>? = null): String? {
        val list = comments ?: commentCache.getOrPut(id) { bodyOf(id)?.let { runCatching { commentLinks(it) }.getOrNull() }.orEmpty() }
        if (list.isEmpty()) return null
        val probe = squash(text).take(80)
        if (probe.isEmpty()) return null
        val url = list.firstOrNull { it.first.contains(probe) }?.second ?: return null
        return if (Regex("(^|[./])reddit\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(url) && !url.contains("context="))
            url.substringBefore('#') + (if ('?' in url) "&" else "?") + "context=3" else url
    }

    /** Every saved word, from every Obsi app. The app sets it when it starts. */
    @Volatile var vocab: () -> List<app.obsi.core.data.VocabWord> = { emptyList() }

    /** The words saved while reading [video]. */
    fun vocabFor(video: Article) = VocabNote.from(runCatching { vocab() }.getOrDefault(emptyList()), video.meta.id)

    /** The highlights, then the words you saved from it under a Vocabulary heading. */
    /** The highlights, then the words you saved from it under a Vocabulary heading. */
    fun highlightsMarkdown(video: Article, settings: AppSettings): String =
        NoteKit.highlightsMarkdown(video.meta.id, video.highlights, settings, vocabFor(video)) { highlightEntry(video, it, settings) }

    /**
     * The values a template can use, by the same names Obsidian Web Clipper uses. [article] is the
     * article as Markdown.
     *
     * A book's or a file's note is never its whole text: {{content}} is its highlights, or its description
     * when it has none. Only a template that asks for {{article}} or {{fullContent}} gets the whole text.
     */
    fun variables(video: Article, article: String, settings: AppSettings, now: ZonedDateTime = ZonedDateTime.now()): Map<String, String> {
        val m = video.meta
        val highlights = highlightsMarkdown(video, settings)
        val content = when {
            m.doc -> highlights.ifBlank { m.description }
            highlights.isNotBlank() && settings.highlightBehavior == "replace-content" -> highlights
            article.isNotBlank() -> article
            else -> m.description
        }
        return mapOf(
            "title" to m.title,
            "url" to m.url,
            // Opens it in the app on the phone, for a template that wants a link that never leaves for the web.
            "appLink" to Links.readLink(m.id),
            "author" to m.author,
            "published" to m.published,
            "date" to now.format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            "time" to now.format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            "description" to m.description.lines().firstOrNull { it.isNotBlank() }.orEmpty().take(300),
            "fullDescription" to m.description,
            "content" to content,
            "article" to article,
            "fullContent" to article,
            "highlights" to highlights,
            "vocabulary" to VocabNote.section(vocabFor(video)),
            "image" to m.image,
            "favicon" to (if (m.host.isBlank()) "" else "https://${m.host}/favicon.ico"),
            "minutes" to m.minutes.toString(),
            "readingTime" to "${m.minutes} min",
            "highlightCount" to video.highlights.size.toString(),
            "tags" to video.tags.joinToString(","),
            "category" to video.category,
            "domain" to m.host,
            "site" to m.siteName,
            "language" to m.lang,
            "words" to m.words.toString(),
            "id" to m.id,
            // "book" or "article", for a tag like obsiread/{{kind}}.
            "kind" to kindOf(video),
            // The note's type property: a book, a file or a web article.
            "obsiType" to if (m.doc) "obsiread-book" else "obsiread-article",
        )
    }

    /** "book" for a book, "article" for a web page or a file in Articles. */
    fun kindOf(video: Article): String = if (video.meta.isBook) "book" else "article"

    private val articleVar = Regex("""\{\{\s*(article|fullContent)\b""")
    private val contentVar = Regex("""\{\{\s*content\b""")

    private fun texts(template: ClipTemplate) =
        sequenceOf(template.noteContentFormat, template.noteNameFormat, template.path) + template.properties.asSequence().map { it.value }

    /** True when [template] puts the article's whole text in the note ({{article}} or {{fullContent}}). */
    fun usesArticle(template: ClipTemplate): Boolean = texts(template).any { articleVar.containsMatchIn(it) }

    /**
     * True when a note from [template] needs the article's text. A book's note needs it only for
     * {{article}}; a web page's {{content}} is its text too, unless its highlights take its place.
     */
    fun needsArticle(template: ClipTemplate, video: Article, settings: AppSettings): Boolean {
        if (usesArticle(template)) return true
        if (video.meta.doc) return false
        val marked = video.highlights.isNotEmpty() || vocabFor(video).isNotEmpty()
        if (marked && settings.highlightBehavior == "replace-content") return false
        return texts(template).any { contentVar.containsMatchIn(it) }
    }

    /**
     * Adds the always-on tags and properties to a template's properties.
     * A template value that is already filled in is kept. Tags are joined, never replaced.
     */
    fun withAutos(base: List<TemplateProperty>, autoTags: List<String>, autoProps: List<TemplateProperty>): List<TemplateProperty> =
        NoteKit.withAutos(base, autoTags, autoProps)

    fun build(
        template: ClipTemplate,
        video: Article,
        article: String,
        settings: AppSettings,
        valueOverrides: Map<String, String> = emptyMap(),
        nameOverride: String? = null,
        folderOverride: String? = null,
        vaultOverride: String? = null,
    ): BuiltNote = NoteKit.build(template, variables(video, article, settings), settings, video.meta.id, valueOverrides, nameOverride, folderOverride, vaultOverride)

    /**
     * The same, with the article's text made only when the template needs it ([needsArticle]). A book's whole
     * text is big: a note of its highlights should never wait for it.
     */
    fun build(
        template: ClipTemplate,
        video: Article,
        article: () -> String,
        settings: AppSettings,
        valueOverrides: Map<String, String> = emptyMap(),
        nameOverride: String? = null,
        folderOverride: String? = null,
        vaultOverride: String? = null,
    ): BuiltNote = build(
        template, video, if (needsArticle(template, video, settings)) article() else "", settings,
        valueOverrides, nameOverride, folderOverride, vaultOverride,
    )

    /** Obsidian's Automatic: the value decides the type. */
    fun inferType(value: String): String = NoteKit.inferType(value)

    fun splitList(value: String): List<String> = NoteKit.splitList(value)

    fun yaml(p: BuiltProperty): String = NoteKit.yaml(p)
}
