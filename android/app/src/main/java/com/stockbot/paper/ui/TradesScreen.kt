package com.stockbot.paper.ui

import com.stockbot.paper.ui.components.lineBox
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.ClosedTrade
import com.stockbot.paper.data.TradeStats
import com.stockbot.paper.data.TradesState
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.CardDeck
import com.stockbot.paper.ui.components.CentredNote
import com.stockbot.paper.ui.components.EmptyState
import com.stockbot.paper.ui.components.FilterChips
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroPill
import com.stockbot.paper.ui.components.RMeter
import com.stockbot.paper.ui.components.Ring
import com.stockbot.paper.ui.components.TicketCard
import com.stockbot.paper.ui.components.foil
import com.stockbot.paper.ui.components.rememberCountUp

enum class TradeFilter(val label: String) {
    ALL("All"), WINS("Wins"), LOSSES("Losses");

    fun keeps(t: ClosedTrade): Boolean = when (this) {
        ALL -> true
        WINS -> t.netR > 0
        LOSSES -> t.netR < 0
    }
}

/** Names a trade, for the deck and the detail sheet. */
fun tradeKey(t: ClosedTrade): String = "${t.symbol}|${t.entryDate}|${t.exitDate}"

/** "1 trade excluded from the win rate: corporate action". */
fun excludedText(n: Int): String = "${DesignFormat.count(n, "trade")} excluded from the win rate: corporate action"

@Composable
fun TradesScreen(state: ScreenState<TradesState>, controls: ScreenControls, onOpen: (Detail) -> Unit) {
    var filter by remember { mutableStateOf(TradeFilter.ALL) }      // back to All on every visit
    ScreenHost(state, Tab.TRADES.title, controls) { data, isEmpty ->
        if (isEmpty) {
            item("nothing") { EmptyState("No closed trades yet", "Finished trades are listed here, newest first.") }
        } else {
            item("hero") { ResultsHero(data) }
            item("filter") { FilterChips(TradeFilter.entries.map { it to it.label }, filter, { filter = it }) }
            item("deck") { TradeDeck(data.trades, filter) { onOpen(Detail.Trade(it)) } }
            if (data.stats.excludedFromStats > 0) {
                item("excluded") { CentredNote(excludedText(data.stats.excludedFromStats)) }
            }
        }
    }
}

/** Net after costs, the win-rate ring and the footer figures the server sends. */
@Composable
private fun ResultsHero(data: TradesState) {
    val c = StockBotTheme.colors
    val stats: TradeStats = data.stats
    val net = data.trades.sumOf { it.netPnlPaise }
    val counted = rememberCountUp(net.toDouble())
    val rate = stats.winRatePct
    val description = "Net after costs ${DesignFormat.signedRupees(net)}"
    HeroCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NET AFTER COSTS", color = c.heroInk2, style = designText(12f, spacing = 0.06f))
                Text(
                    DesignFormat.signedRupees(if (counted == net.toDouble()) net else counted.toLong()),
                    Modifier.padding(top = 10.dp, bottom = 6.dp).lineBox(34f, 1.05f).foil().clearAndSetSemantics { contentDescription = description },
                    color = Color.White,
                    style = designText(34f, FontWeight.Bold, spacing = -0.025f, lineHeight = 1.05f, tabular = true),
                    maxLines = 1,
                )
            }
            Ring(
                fraction = rate?.let { (it / 100).toFloat() } ?: 0f,
                size = 92.dp,
                label = rate?.let { RupeeFormat.wholePercent(it) } ?: "n/a",
                caption = "win rate",
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroPill(DesignFormat.count(stats.wins, "win"), up = true)
            HeroPill(DesignFormat.count(stats.losses, "loss", "losses"))
            HeroPill("Profit factor ${stats.profitFactor?.let(DesignFormat::twoDecimals) ?: "n/a"}")
        }
    }
}

@Composable
private fun TradeDeck(all: List<ClosedTrade>, filter: TradeFilter, onOpen: (String) -> Unit) {
    val reduced = StockBotTheme.reducedMotion
    AnimatedContent(
        targetState = filter,
        transitionSpec = {
            fadeIn(StockBotMotion.timed(reduced, 160, StockBotMotion.CssEase, delay = 160)) togetherWith
                fadeOut(StockBotMotion.timed(reduced, 160, StockBotMotion.CssEase))
        },
        label = "filter",
    ) { chosen ->
        val trades = all.filter(chosen::keeps)
        CardDeck(
            keys = trades.map(::tradeKey),
            height = 292.dp,
            onOpen = { onOpen(tradeKey(trades[it])) },
            describe = { i ->
                val t = trades[i]
                "Trade ${i + 1} of ${trades.size}: ${t.symbol}, ${if (t.netR > 0) "win" else "loss"}, ${DesignFormat.r(t.netR)}, " +
                    "${DesignFormat.signedRupees(t.netPnlPaise)} after costs, ${t.exitReason.label}, held ${DesignFormat.day(t.entryDate)} to " +
                    DesignFormat.day(t.exitDate) + if (t.corporateActionFlag) ". $CORPORATE_ACTION_TEXT" else ""
            },
            openLabel = "open details",
        ) { i -> TradeCard(trades[i], i, trades.size) }
    }
}

@Composable
private fun TradeCard(t: ClosedTrade, index: Int, count: Int) {
    val c = StockBotTheme.colors
    val win = t.netR > 0
    val tone = if (win) c.gain else c.loss
    TicketCard(
        top = {
            Column {
                CardHeader(t.symbol, if (t.corporateActionFlag) CORPORATE_ACTION_CHIP else t.exitReason.label, index, count)
                ResultRow(DesignFormat.r(t.netR), tone, if (win) "Win" else "Loss", win)
                RMeter(t.netR)
            }
        },
        stub = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StubFigure("Profit / loss", DesignFormat.signedRupees(t.netPnlPaise), 20f, tone)
                StubFigure("Held", "${DesignFormat.day(t.entryDate)} to ${DesignFormat.day(t.exitDate)}", 15f)
            }
        },
    )
}
