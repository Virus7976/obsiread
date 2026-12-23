package app.obsiread.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil

/**
 * When you will finish a book at the pace you really read it: the words you got through since you started,
 * over the days since then (the days you did not read count too, so the date is honest). Said only once
 * there is enough to go on; a guess from ten minutes of reading would be wrong.
 */
object BookPace {
    private const val DAY_MS = 86_400_000.0
    /** Less reading than this and there is no forecast. */
    const val MIN_READ_MS = 20 * 60_000L
    const val MIN_WORDS_READ = 3_000
    /** Further off than this is not a forecast worth showing. */
    const val MAX_DAYS = 365L

    /** The day you will likely finish, or null when it cannot be said yet (or the book is done). */
    fun finishDay(words: Int, wordsRead: Int, readMs: Long, startedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate? {
        if (words <= 0 || startedAt <= 0 || now <= startedAt) return null
        if (wordsRead < MIN_WORDS_READ || readMs < MIN_READ_MS || wordsRead >= words) return null
        val days = ((now - startedAt) / DAY_MS).coerceAtLeast(1.0)
        val perDay = wordsRead / days
        val daysLeft = ceil((words - wordsRead) / perDay).toLong().coerceAtLeast(0)
        if (daysLeft > MAX_DAYS) return null
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(daysLeft)
    }

    /** "done today", "done tomorrow", "done around Friday", "done around 14 Jan", "done around Mar 2028". */
    fun label(finish: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String = when {
        !finish.isAfter(today) -> "done today"
        finish == today.plusDays(1) -> "done tomorrow"
        finish.isBefore(today.plusDays(7)) -> "done around " + finish.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        finish.year == today.year || finish.isBefore(today.plusDays(120)) -> "done around " + finish.format(DateTimeFormatter.ofPattern("d MMM", locale))
        else -> "done around " + finish.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
    }

    /** The short form for a book's tile: "by Fri", "by 14 Jan". */
    fun short(finish: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String = when {
        !finish.isAfter(today) -> "by today"
        finish.isBefore(today.plusDays(7)) -> "by " + finish.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
        else -> "by " + finish.format(DateTimeFormatter.ofPattern("d MMM", locale))
    }

    /** The forecast for [a], as [label] says it, or null. */
    fun of(a: Article, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): LocalDate? {
        if (a.done) return null
        val read = a.placeWord.coerceIn(0, a.meta.words.coerceAtLeast(0))
        return finishDay(a.meta.words, read, a.readMs, a.startedAt, now, zone)
    }
}
