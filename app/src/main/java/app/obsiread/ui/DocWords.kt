package app.obsiread.ui

import app.obsi.core.data.TranscriptDoc
import app.obsi.core.data.Word

/**
 * The words of a page as text, for speed reading. Each one is cut from the text only when it is asked for,
 * so a book of 700,000 words does not make 700,000 strings at once.
 */
class DocWords(private val text: String, private val words: List<Word>) : AbstractList<String>() {
    constructor(d: TranscriptDoc) : this(d.text, d.words)

    override val size: Int get() = words.size

    override fun get(index: Int): String = words[index].let { text.substring(it.charStart, it.charEnd) }
}
