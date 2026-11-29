package com.stockbot.paper.ui

import com.stockbot.paper.data.AccountSummary
import com.stockbot.paper.data.EquityPoint
import com.stockbot.paper.data.Position
import com.stockbot.paper.data.Ticket
import com.stockbot.paper.format.RupeeFormat
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/**
 * How the design writes figures, and the small sums it shows. Display only: every value comes from fields the app already
 * receives; nothing is stored, sent or guessed. Money stays integer paise until it becomes text.
 */
object DesignFormat {
    private const val MINUS = RupeeFormat.MINUS

    /** Whole rupees with Indian grouping, rounded half up: "₹2,05,600"; "−₹869". */
    fun rupees(paise: Long): String {
        val whole = wholeRupees(paise)
        return (if (whole < 0) MINUS else "") + "₹" + RupeeFormat.group(abs(whole).toString())
    }

    /** Whole rupees that always carry a sign: "+₹1,407", "−₹869", "+₹0". */
    fun signedRupees(paise: Long): String {
        val whole = wholeRupees(paise)
        return (if (whole < 0) MINUS else "+") + "₹" + RupeeFormat.group(abs(whole).toString())
    }

    fun wholeRupees(paise: Long): Long = BigDecimal.valueOf(paise, 2).setScale(0, RoundingMode.HALF_UP).toLong()

    /** A price: paise only when there are some ("₹3,985", "₹1,642.30"). */
    fun price(paise: Long): String = RupeeFormat.format(paise)

    /** "+3.10 R", "−1.05 R", "0.00 R". */
    fun r(value: Double): String {
        val rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
        val sign = if (rounded.signum() > 0) "+" else if (rounded.signum() < 0) MINUS else ""
        return sign + String.format(Locale.US, "%.2f R", rounded.abs())
    }

    fun twoDecimals(value: Double): String = String.format(Locale.US, "%.2f", value)

    private val HERO = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

    /** "1 Mar". */
    fun day(d: LocalDate): String = RupeeFormat.date(d)

    /** "1 Mar 2027". */
    fun dayYear(d: LocalDate): String = RupeeFormat.dateYear(d)

    /** "Mon 1 Mar". */
    fun weekDay(d: LocalDate): String = d.format(HERO)

    /** The first two capital letters of a symbol; its first character when it has none. */
    fun initials(symbol: String): String = symbol.filter { it in 'A'..'Z' }.take(2).ifEmpty { symbol.take(1) }

    fun count(n: Int, one: String, many: String = "${one}s"): String = "$n ${if (n == 1) one else many}"

    /** The banner for data that is older than expected. */
    fun behind(days: Int): String = "Data is ${count(days, "day")} behind. Showing the last copy from your laptop."

    /** The sentence of the next-signal rule, with its full stop. */
    fun nextSignal(rule: String): String = "Next signal: " + rule.trim().let { if (it.endsWith(".")) it else "$it." }

    // ------------------------------------------------------------------------------------------------------------- sums

    fun totalRisk(tickets: List<Ticket>): Long = tickets.sumOf { it.riskPaise }

    /** How far the stop sits below the entry reference, percent. */
    fun stopDistancePct(entryPaise: Long, stopPaise: Long): Double =
        if (entryPaise == 0L) 0.0 else (entryPaise - stopPaise) * 100.0 / entryPaise

    fun valueNow(p: Position): Long = p.shares * p.lastClosePaise

    /** Cash plus every position at its last close (the contract's definition of equity). */
    fun equity(cashPaise: Long, positions: List<Position>): Long = cashPaise + positions.sumOf(::valueNow)

    fun changePct(p: Position): Double =
        if (p.entryPricePaise == 0L) 0.0 else (p.lastClosePaise - p.entryPricePaise) * 100.0 / p.entryPricePaise

    /** Profit or loss if the stop in force is hit, before costs. */
    fun atStop(p: Position): Long = (p.stopPaise - p.entryPricePaise) * p.shares

    /** Account minus Nifty on one day, in points of the starting capital. */
    fun pointsVsNifty(point: EquityPoint, summary: AccountSummary): Double =
        if (summary.startingCapitalPaise == 0L) 0.0
        else (point.accountPaise - point.niftyPaise) * 100.0 / summary.startingCapitalPaise

    fun pointsText(points: Double): String =
        (if (points >= 0) "+" else MINUS) + String.format(Locale.US, "%.1f pts vs Nifty", abs(points))

    fun heldDays(entry: LocalDate, exit: LocalDate): Long = ChronoUnit.DAYS.between(entry, exit)

    /** The three milestone marks on the way to the first verdict: 10, 20 and 30 for a target of 30. */
    fun milestones(target: Int): List<Int> = if (target < 3) listOf(target) else listOf(target / 3, target * 2 / 3, target)
}
