package com.stockbot.paper.format

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/** Display-only formatting used by the Sunset Gold screens. Pure functions, unit tested. Nothing here changes a figure. */
object DesignFormat {
    private val WEEKDAY_DATE = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

    /** Result in R as the design writes it: "+3.10 R", "−1.05 R", "0.00 R". */
    fun r(value: Double): String {
        val sign = if (value > 0.004) "+" else if (value < -0.004) RupeeFormat.MINUS else ""
        return sign + String.format(Locale.US, "%.2f", abs(value)) + " R"
    }

    /** "Mon 1 Mar". */
    fun weekdayDate(d: LocalDate): String = d.format(WEEKDAY_DATE)

    /** Calendar days from entry to exit (a held-day count from two existing dates). */
    fun heldDays(entry: LocalDate, exit: LocalDate): Long = ChronoUnit.DAYS.between(entry, exit)

    /** The letters of a monogram: the first two capital letters of the symbol ("M&M" gives "MM"), or its first character. */
    fun monogram(symbol: String): String = symbol.filter { it in 'A'..'Z' }.take(2).ifEmpty { symbol.take(1) }

    /** "1 suggestion", "3 suggestions". */
    fun plural(n: Int, word: String): String = "$n $word" + if (n == 1) "" else "s"

    /** A share of a total, 0 to 1; zero when the total is not positive. */
    fun share(part: Long, total: Long): Float = if (total <= 0L) 0f else (part.toDouble() / total).toFloat().coerceIn(0f, 1f)

    /** Where the last close sits between the stop and the larger of entry and last (plus 3%), for the thin marker on a row; kept 5% to 95%. */
    fun rowMarker(stopPaise: Long, entryPaise: Long, lastPaise: Long): Float {
        val hi = maxOf(lastPaise, entryPaise) * 1.03
        if (hi <= stopPaise) return 0.5f
        return (((lastPaise - stopPaise) / (hi - stopPaise)).toFloat()).coerceIn(0.05f, 0.95f)
    }
}
