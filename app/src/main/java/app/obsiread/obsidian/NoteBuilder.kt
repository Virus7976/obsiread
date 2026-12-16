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



object NoteBuilder {
    /**
     * A link that opens the web page scrolled to [text], with the words marked. Browsers call this a
     * text fragment. Long text is cut to its first and last few words, the way Chrome makes these links.
     */
    fun quoteLink(url: String, text: String): String {
        if (url.isBlank()) return ""
        val words = text.replace(Regex("\\s+"), " ").trim().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return url
        fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20").replace("-", "%2D").replace(",", "%2C")
        val frag = if (words.size <= 8) enc(words.joinToString(" "))
        else enc(words.take(4).joinToString(" ")) + "," + enc(words.takeLast(4).joinToString(" "))
        return url.substringBefore('#') + "#:~:text=" + frag
    }

    /** The colour is a coloured circle right after the opening marks, then the text. */
    fun styled(h: app.obsi.core.data.Highlight, settings: AppSettings): String {
        val text = h.text.replace(Regex("\\s*\\n\\s*"), " ").trim()
        if (settings.highlightSyntax != "obsidian") return text
        val emoji = app.obsi.core.data.HighlightColors.getOrNull(h.color)?.emoji.orEmpty()
        return "==$emoji$text=="
    }

    fun highlightEntry(video: Article, h: app.obsi.core.data.Highlight, settings: AppSettings, withChapter: Boolean = true): String {
        // A picture alone: the picture stands where the quote's words go.
        if (h.picture && h.pictures.isNotEmpty()) {
            var body = settings.highlightFormat
                .replace("{text}", app.obsi.core.data.Highlights.picturesMarkdown(h.pictures))
                .replace("{time}", Place.label(h.startSec, video.meta.words))
                .replace("{link}", commentLink(video.meta.id, "") ?: video.meta.url)
            if (withChapter) chapterOf(video, h.startSec)?.let { c -> body = body.replaceFirst("[↗](", "[$c ↗](") }
            return (if (h.note.isBlank()) body else body + "\n\n" + h.note.trim()) + tagText(h)
        }
        // A note with no highlighted words, such as one written while a song plays.
        if (h.text.isBlank()) {
            val note = h.note.replace(Regex("\\s*\\n\\s*"), " ").trim()
            return "- " + (if (note.isEmpty()) "" else note) + tagText(h)
        }
        var body = settings.highlightFormat
            .replace("{text}", styled(h, settings))
            .replace("{time}", Place.label(h.startSec, video.meta.words))
            .replace("{link}", commentLink(video.meta.id, h.text) ?: quoteLink(video.meta.url, h.text))
        // A book's quote names its chapter on the link, like Readest: [Chapter 7 ↗](...).
        if (withChapter) chapterOf(video, h.startSec)?.let { c -> body = body.replaceFirst("[↗](", "[$c ↗](") }
        val ctx = app.obsi.core.ai.HighlightContext.markdown(h, video.highlights, settings.contextInNote)
        // Your note and tags right under the quote, as always; the context after them, in its own callout,
        // so Clips and Obsidian search can tell your words from the AI's.
        // The pictures the highlight goes around, under the quote, when the reader shows pictures.
        // Highlights made before pictures were kept look them up in the page.
        val pics = h.pictures.ifEmpty { if (video.picturesOn(settings)) picturesOf(video, h) else emptyList() }
        if (pics.isNotEmpty()) body += "\n\n" + app.obsi.core.data.Highlights.picturesMarkdown(pics)
        val mine = (if (h.note.isBlank()) body else body + "\n\n" + h.note.trim()) + tagText(h)
        return if (ctx.isEmpty()) mine else mine + "\n\n" + ctx
    }

    /** The chapters of each book, by id and size, so a note with many quotes reads the book once. */
    private val chapterCache = java.util.concurrent.ConcurrentHashMap<String, List<app.obsi.core.ui.Heading>>()

    /** The heading of the part of a book that [word] is in, or null for a web article or a book with no headings. */
    fun chapterOf(video: Article, word: Double): String? {
        if (!video.meta.doc) return null
        val heads = chapterCache.getOrPut("${video.meta.id}|${video.meta.words}") {
            val html = bodyOf(video.meta.id) ?: return null
            runCatching { app.obsi.core.ui.headingsOf(ArticleDoc.cached(video.meta.id, html)) }.getOrDefault(emptyList())
        }
        val h = heads.lastOrNull { it.word <= word.toInt() } ?: return null
        // Only what a link label can hold: one line, no brackets.
        return h.text.replace(Regex("\\s+"), " ").replace(Regex("[\\[\\]()]"), "").trim().take(60).ifBlank { null }
    }

    /** The pictures between the highlight's first and last word. */
    fun picturesOf(video: Article, h: app.obsi.core.data.Highlight): List<String> {
        if (h.w0 < 0 || h.w1 <= h.w0) return emptyList()
        val html = bodyOf(video.meta.id) ?: return emptyList()
        if (!html.contains("<img", true)) return emptyList()
        return runCatching { ArticleDoc.picturesIn(ArticleDoc.cached(video.meta.id, html), h.w0, h.w1) }.getOrDefault(emptyList())
    }

    /** The tags of one highlight as Obsidian tags, after a space. Empty when it has none. */
    private fun tagText(h: app.obsi.core.data.Highlight): String =
        if (h.tags.isEmpty()) "" else " " + h.tags.joinToString(" ") { "#" + it }

    /** The saved page of an article, by id. The app sets it when it starts. */
    @Volatile var bodyOf: (String) -> String? = { null }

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
    fun highlightsMarkdown(video: Article, settings: AppSettings): String {
        val marks = video.highlights.sortedBy { it.startSec }.joinToString("\n\n") { highlightEntry(video, it, settings) }
            .let { m -> app.obsi.core.ai.HighlightContext.overviewMarkdown(video.meta.id, video.highlights, settings.contextInNote).let { o -> if (o.isBlank() || m.isBlank()) m else o + "\n\n" + m } }
        val words = VocabNote.section(vocabFor(video))
        return listOf(marks, words).filter { it.isNotBlank() }.joinToString("\n\n")
    }

    /**
     * The values a template can use, by the same names Obsidian Web Clipper uses. [article] is the
     * article as Markdown.
     */
    fun variables(video: Article, article: String, settings: AppSettings, now: ZonedDateTime = ZonedDateTime.now()): Map<String, String> {
        val m = video.meta
        val highlights = highlightsMarkdown(video, settings)
        val content = when {
            highlights.isNotBlank() && settings.highlightBehavior == "replace-content" -> highlights
            article.isNotBlank() -> article
            else -> m.description
        }
        return mapOf(
            "title" to m.title,
            "url" to m.url,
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
        )
    }

    /**
     * Adds the always-on tags and properties to a template's properties.
     * A template value that is already filled in is kept. Tags are joined, never replaced.
     */
    fun withAutos(base: List<TemplateProperty>, autoTags: List<String>, autoProps: List<TemplateProperty>): List<TemplateProperty> {
        val out = base.toMutableList()
        fun clean(t: String) = t.trim().removePrefix("#").trim('"')
        val tagsToAdd = autoTags.map(::clean).filter { it.isNotBlank() }
        if (tagsToAdd.isNotEmpty()) {
            val i = out.indexOfFirst { it.name.equals("tags", ignoreCase = true) }
            if (i < 0) {
                out += TemplateProperty("auto:tags", "tags", tagsToAdd.joinToString(","), "multitext")
            } else {
                val have = splitList(out[i].value).map(::clean).filter { it.isNotBlank() }
                out[i] = out[i].copy(value = (have + tagsToAdd).distinct().joinToString(","))
            }
        }
        for (a in autoProps) {
            if (a.name.isBlank() || a.name.equals("tags", ignoreCase = true)) continue
            val i = out.indexOfFirst { it.name.equals(a.name, ignoreCase = true) }
            if (i < 0) out += a.copy(id = "auto:" + a.name)
            else if (out[i].value.isBlank()) out[i] = out[i].copy(value = a.value)
        }
        return out
    }

    fun build(
        template: ClipTemplate,
        video: Article,
        article: String,
        settings: AppSettings,
        valueOverrides: Map<String, String> = emptyMap(),
        nameOverride: String? = null,
        folderOverride: String? = null,
        vaultOverride: String? = null,
    ): BuiltNote {
        val vars = variables(video, article, settings)
        val props = withAutos(template.properties, settings.autoTags, settings.autoProps).map { p ->
            val raw = valueOverrides[p.id] ?: Template.render(p.value, vars)
            val type = p.type.ifBlank { settings.propertyTypes[p.name] ?: inferType(raw) }
            BuiltProperty(p, type, raw)
        }
        val content = Template.render(template.noteContentFormat, vars)
        val name = Template.safeName(nameOverride ?: Template.render(template.noteNameFormat, vars)).ifBlank { video.meta.id }
        val folder = (folderOverride ?: Template.render(template.path, vars)).trim().trim('/')
        // The vault chosen in Settings wins. A vault name inside an imported template is only a fallback.
        val vault = vaultOverride ?: settings.vault.ifBlank { template.vault }
        val md = buildString {
            if (props.isNotEmpty()) {
                append("---\n")
                props.forEach { append(yaml(it)) }
                append("---\n\n")
            }
            append(content)
        }
        return BuiltNote(vault, folder, name, template.behavior, props, content, md)
    }

    /** Obsidian's Automatic: the value decides the type. */
    fun inferType(value: String): String {
        val t = value.trim()
        return when {
            t.equals("true", true) || t.equals("false", true) -> "checkbox"
            Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(t) -> "date"
            Regex("^\\d{4}-\\d{2}-\\d{2}T.*").matches(t) && Template.parseDate(t) != null -> "datetime"
            Regex("^-?\\d+(\\.\\d+)?$").matches(t) -> "number"
            else -> "text"
        }
    }

    // ---------- YAML properties ----------

    private fun quote(s: String) =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace(Regex("\\s*\\n\\s*"), " ").trim() + "\""

    fun splitList(value: String): List<String> = NoteLists.split(value)

    fun yaml(p: BuiltProperty): String {
        val key = if (Regex("^[A-Za-z0-9_ -]+$").matches(p.property.name)) p.property.name else quote(p.property.name)
        val v = p.value.trim()
        return when (p.type) {
            "multitext" -> {
                val items = splitList(v)
                if (items.isEmpty()) "$key:\n" else "$key:\n" + items.joinToString("") { "  - ${quote(it)}\n" }
            }
            "date" -> {
                val f = Template.formatDate(v, "YYYY-MM-DD")
                if (v.isEmpty()) "$key:\n" else "$key: ${f ?: v}\n"
            }
            "datetime" -> {
                val f = Template.formatDate(v, "YYYY-MM-DD[T]HH:mm:ss")
                if (v.isEmpty()) "$key:\n" else "$key: ${f ?: v}\n"
            }
            "number" -> if (v.toDoubleOrNull() != null) "$key: $v\n" else "$key:\n"
            "checkbox" -> "$key: ${v.equals("true", true) || v == "1" || v.equals("yes", true)}\n"
            else -> if (v.isEmpty()) "$key:\n" else "$key: ${quote(v)}\n"
        }
    }
}
