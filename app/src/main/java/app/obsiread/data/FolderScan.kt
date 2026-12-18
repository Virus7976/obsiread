package app.obsiread.data

/**
 * What a look through the book folders did: books added, books that were in the library already, books
 * read again because their file changed, and the names of books that could not be read. [unreadFolders]
 * counts folders that could not be opened at all.
 */
data class FolderScan(
    val added: Int = 0,
    val already: Int = 0,
    val failed: List<String> = emptyList(),
    val unreadFolders: Int = 0,
    val updated: Int = 0,
) {
    operator fun plus(o: FolderScan) = FolderScan(added + o.added, already + o.already, failed + o.failed, unreadFolders + o.unreadFolders, updated + o.updated)

    /** True when there is nothing to say: no book came in, none failed. */
    val quiet: Boolean get() = added == 0 && already == 0 && updated == 0 && failed.isEmpty() && unreadFolders == 0

    /** One short line, like "Added 2 new books. 1 was already in your library." */
    fun said(): String {
        fun books(n: Int) = if (n == 1) "1 book" else "$n books"
        val parts = ArrayList<String>()
        parts += if (added == 0) "No new books." else "Added ${books(added)}."
        if (updated > 0) parts += "Read ${books(updated)} again, since the file changed."
        if (already > 0) parts += (if (already == 1) "1 was" else "$already were") + " already in your library."
        if (failed.isNotEmpty()) parts += (if (failed.size == 1) "1 could not be read: " else "${failed.size} could not be read: ") + failed.take(3).joinToString(", ") + (if (failed.size > 3) "…" else ".")
        if (unreadFolders > 0) parts += if (unreadFolders == 1) "A folder could not be opened. Add it again." else "$unreadFolders folders could not be opened. Add them again."
        return parts.joinToString(" ")
    }
}

/**
 * How a book from an added folder is named: its folder, its file and its size. The size tells a changed
 * file; [base] leaves it out, so the changed file is still the same book.
 */
object FolderKeys {
    fun key(tree: String, file: String, size: Long) = "$tree|$file|$size"

    /** The key without the size at its end. */
    fun base(key: String) = key.replace(Regex("\\|-?\\d+$"), "")
}
