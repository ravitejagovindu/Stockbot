package com.stockbot.paper

import com.stockbot.paper.data.Contract
import com.stockbot.paper.net.TestResult
import com.stockbot.paper.ui.Detail
import com.stockbot.paper.ui.DesignFormat
import com.stockbot.paper.ui.TradeFilter
import com.stockbot.paper.ui.blockedBySector
import com.stockbot.paper.ui.connectionSteps
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** The design's way of writing figures, and the small sums the screens show, on the contract's examples. */
class DesignFormatTest {

    private fun example(name: String) = TestExamples.source.read(name)

    @Test fun wholeRupeesRoundHalfUpWithIndianGrouping() {
        assertEquals("₹2,05,600", DesignFormat.rupees(20_560_000))
        assertEquals("₹5,875", DesignFormat.rupees(587_490))
        assertEquals("₹1", DesignFormat.rupees(50))
        assertEquals("−₹869", DesignFormat.rupees(-86_900))
        assertEquals("+₹1,407", DesignFormat.signedRupees(140_700))
        assertEquals("−₹3,557", DesignFormat.signedRupees(-355_700))
        assertEquals("+₹0", DesignFormat.signedRupees(0))
        assertEquals("₹1,642.30", DesignFormat.price(164_230))
        assertEquals("₹3,985", DesignFormat.price(398_500))
    }

    @Test fun resultsInRHaveTwoDecimals() {
        assertEquals("+3.10 R", DesignFormat.r(3.1))
        assertEquals("−1.05 R", DesignFormat.r(-1.05))
        assertEquals("0.00 R", DesignFormat.r(0.0))
    }

    @Test fun monogramsTakeTwoCapitals() {
        assertEquals("TC", DesignFormat.initials("TCS"))
        assertEquals("MM", DesignFormat.initials("M&M"))
    }

    @Test fun wordsForDaysAndCounts() {
        assertEquals("Data is 1 day behind. Showing the last copy from your laptop.", DesignFormat.behind(1))
        assertEquals("Data is 3 days behind. Showing the last copy from your laptop.", DesignFormat.behind(3))
        assertEquals("Next signal: first trading day of next month.", DesignFormat.nextSignal("first trading day of next month"))
        assertEquals("1 loss", DesignFormat.count(1, "loss", "losses"))
        assertEquals("Mon 1 Mar", DesignFormat.weekDay(LocalDate.of(2027, 3, 1)))
        assertEquals(listOf(10, 20, 30), DesignFormat.milestones(30))
    }

    @Test fun signalDaySums() {
        val today = Contract.today(example("today_signal_day.json"))
        assertEquals("₹5,875", DesignFormat.rupees(DesignFormat.totalRisk(today.tickets)))
        assertEquals(listOf("Financials", "IT", "FMCG"), blockedBySector(today).keys.toList())
        assertEquals(12, blockedBySector(today).values.sumOf { it.size })
    }

    @Test fun equityFromPositionsIsTheAccountsEquity() {
        val positions = Contract.positions(example("positions_positions.json"))
        val account = Contract.account(example("account_positions.json"))
        assertEquals(account.summary.equityPaise, DesignFormat.equity(positions.cashPaise, positions.positions))
    }

    @Test fun filtersSplitTheTradesByResult() {
        val trades = Contract.trades(example("trades_trades.json")).trades
        assertEquals(trades.size, trades.count(TradeFilter.ALL::keeps))
        assertEquals(trades.size, trades.count(TradeFilter.WINS::keeps) + trades.count(TradeFilter.LOSSES::keeps))
        assertEquals(trades.count { it.netR > 0 }, trades.count(TradeFilter.WINS::keeps))
    }

    @Test fun connectionStepsClaimOnlyWhatTheResultProves() {
        val ok = connectionSteps("h", TestResult.Connected(LocalDate.of(2027, 3, 1)))
        assertEquals(listOf(true, true, true), ok.map { it.ok })
        assertEquals("Reaching h", ok.first().text)
        assertEquals(listOf<Boolean?>(null), connectionSteps("h", null).map { it.ok })
        assertEquals(listOf(true, false), connectionSteps("h", TestResult.WrongToken).map { it.ok })
        assertEquals(listOf(true, true, false), connectionSteps("h", TestResult.NotReady).map { it.ok })
        assertEquals(listOf(false), connectionSteps("h", TestResult.Unreachable).map { it.ok })
        assertEquals(listOf(true), connectionSteps("h", TestResult.Other).map { it.ok })
        assertEquals(0, connectionSteps("h", TestResult.NoToken).size)
    }

    @Test fun anOpenSheetSurvivesBeingSavedAsText() {
        listOf(Detail.Ticket("TCS"), Detail.Blocked, Detail.Held("M&M"), Detail.Trade("M&M|2026-12-02|2026-12-17")).forEach {
            assertEquals(it, Detail.decode(it.encode()))
        }
        assertEquals(null, Detail.decode(null))
    }
}
