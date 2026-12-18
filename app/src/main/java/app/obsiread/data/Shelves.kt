package app.obsiread.data

/**
 * Folders of the Books tab. A folder is only a path like "Fantasy/Tolkien" kept on each book, so a
 * folder is renamed or moved by changing that path on the books in it.
 */
object Shelves {
    /**
     * Where a book in [shelf] goes when the folder [from] becomes [to]: the same folders under it come
     * along. Null when the book is not in [from] or below it.
     */
    fun moved(shelf: String, from: String, to: String): String? {
        val f = from.trim('/')
        val t = to.trim('/').trim()
        return when {
            f.isEmpty() -> null
            shelf == f -> t
            shelf.startsWith("$f/") -> (if (t.isEmpty()) "" else "$t/") + shelf.removePrefix("$f/")
            else -> null
        }
    }

    /** The folder a folder is in, or "" for the top. */
    fun parent(path: String): String = path.trim('/').substringBeforeLast('/', "")

    /** The last part of a folder's path, its own name. */
    fun name(path: String): String = path.trim('/').substringAfterLast('/')

    /** Every folder these books are in, and every folder above those, in order. */
    fun all(shelves: List<String>): List<String> = shelves.filter { it.isNotBlank() }
        .flatMap { s -> s.split('/').runningReduce { a, c -> "$a/$c" } }.distinct().sortedWith(String.CASE_INSENSITIVE_ORDER.thenBy { it })
}

/** A book's author line as people: "Stephen King, Owen King" is two authors, "Tolkien, J. R. R." is one. */
object BookAuthors {
    /** Each author named in [author]. Blank gives none. */
    fun split(author: String): List<String> {
        val a = author.trim()
        if (a.isEmpty()) return emptyList()
        val parts = a.split(Regex("\\s*(?:;|&| and )\\s*")).flatMap { p ->
            val bits = p.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            // "Last, First" has a one-word part: it is one name, not two.
            if (bits.size > 1 && bits.all { it.contains(' ') }) bits else listOf(p.trim())
        }
        return parts.filter { it.isNotBlank() }.distinct()
    }

    /** How an author sorts: by last name, so "Ursula K. Le Guin" comes under G and "Tolkien, J. R. R." under T. */
    fun key(name: String): String = name.split(',').first().trim().substringAfterLast(' ').lowercase()

    /** Authors in order of last name. Two authors with one last name stay two. */
    val order: Comparator<String> = compareBy<String>({ key(it) }, { it.lowercase() }, { it })
}
