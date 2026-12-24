package app.obsiread.data

import android.content.Context
import app.obsi.core.data.AppSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * How the text looks, kept for each book: the font, its size and weight, the spacing, the margins and the page's
 * colours. A book opens the way you left it; a book you never opened starts from the look you used last. Articles share one
 * look of their own, so a big novel font never lands on a news page.
 */
@Serializable
data class BookLook(
    val font: String = "serif",
    val fontPath: String = "",
    val fontName: String = "",
    val weight: Int = 400,
    val size: Float = 18f,
    val line: Float = 1.6f,
    val paragraph: Float = 1f,
    val letters: Float = 0f,
    val side: Int = 18,
    val width: Float = 38f,
    val lineLength: Int = 1,
    val justify: Boolean = false,
    val hyphenate: Boolean = true,
    /** The page's colours (Settings › Reader theme). Blank in a look kept before this: the theme in use stays. */
    val theme: String = "",
) {
    /** [s] with this look in it. Everything else in [s] stays. */
    fun applyTo(s: AppSettings): AppSettings = s.copy(
        readerFont = font,
        // A font file that was removed falls back to the font you use now, not to nothing.
        customFontPath = fontPath.ifBlank { s.customFontPath },
        customFontName = fontName.ifBlank { s.customFontName },
        fontWeight = weight,
        readerFontSize = size,
        lineHeight = line,
        paragraphSpacing = paragraph,
        letterSpacing = letters,
        sideMargin = side,
        maxWidth = width,
        lineLength = lineLength,
        justify = justify,
        hyphenate = hyphenate,
        readerTheme = theme.ifBlank { s.readerTheme },
    )

    companion object {
        /** The key every article shares. */
        const val ARTICLES = "_articles"

        fun of(s: AppSettings) = BookLook(
            font = s.readerFont, fontPath = s.customFontPath, fontName = s.customFontName, weight = s.fontWeight,
            size = s.readerFontSize, line = s.lineHeight, paragraph = s.paragraphSpacing, letters = s.letterSpacing,
            side = s.sideMargin, width = s.maxWidth, lineLength = s.lineLength, justify = s.justify, hyphenate = s.hyphenate,
            theme = s.readerTheme,
        )

        /** Whose look an item keeps: its own for a book or a file, the shared one for an article. */
        fun keyFor(id: String, ownLook: Boolean): String = if (ownLook) id else ARTICLES

        /** The settings to read [key] with: its kept look in [s], or [s] as it is for one never opened. */
        fun restore(s: AppSettings, kept: BookLook?): AppSettings = kept?.applyTo(s) ?: s

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        private fun prefs(c: Context) = c.getSharedPreferences("obsiread_book_look", Context.MODE_PRIVATE)

        fun saved(c: Context, key: String): BookLook? =
            prefs(c).getString(key, null)?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }

        fun save(c: Context, key: String, look: BookLook) {
            prefs(c).edit().putString(key, json.encodeToString(serializer(), look)).apply()
        }

        /** Forgets a removed book's look. */
        fun forget(c: Context, key: String) { prefs(c).edit().remove(key).apply() }
    }
}
