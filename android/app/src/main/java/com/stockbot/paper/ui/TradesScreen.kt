package com.stockbot.paper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.ClosedTrade
import com.stockbot.paper.data.TradesState
import com.stockbot.paper.format.DesignFormat
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.DeckSection
import com.stockbot.paper.ui.components.EmptyState
import com.stockbot.paper.ui.components.FilterChips
import com.stockbot.paper.ui.components.FoilText
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroLabel
import com.stockbot.paper.ui.components.HeroPill
import com.stockbot.paper.ui.components.MiniRBar
import com.stockbot.paper.ui.components.Monogram
import com.stockbot.paper.ui.components.RMeter
import com.stockbot.paper.ui.components.Ring
import com.stockbot.paper.ui.components.StubCol
import com.stockbot.paper.ui.components.TicketFrame
import com.stockbot.paper.ui.components.TicketRow
import com.stockbot.paper.ui.components.countUp
import com.stockbot.paper.ui.components.enter
import java.util.Locale
import kotlin.math.roundToLong

/** A trade counts as a win when its result in R is above zero (the design's rule for colour, chips and the filter). */
fun isWin(t: ClosedTrade): Boolean = t.netR > 0

/** The trades the filter lets through: 0 all, 1 wins, 2 losses. */
fun filterTrades(trades: List<ClosedTrade>, filter: Int): List<ClosedTrade> = when (filter) {
    1 -> trades.filter { it.netR > 0 }
    2 -> trades.filter { it.netR < 0 }
    else -> trades
}

@Composable
fun TradesScreen(
    state: ScreenState<TradesState>,
    env: ScreenEnv,
    onRetry: () -> Unit,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
) {
    ScreenHost(state, "Trades", env, onRetry, refreshing, onRefresh) { data, isEmpty, stagger ->
        val c = StockBotTheme.colors
        if (isEmpty) {
            EmptyState("No closed trades yet", "Finished trades are listed here, newest first.", Modifier.enter(stagger))
            return@ScreenHost
        }
        val s = data.stats
        val net = data.trades.sumOf { it.netPnlPaise }
        HeroCard(Modifier.enter(stagger)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    HeroLabel("Net after costs")
                    FoilText(RupeeFormat.format(countUp(net.toDouble()).roundToLong(), signed = true), StockBotType.Hero.copy(fontSize = 34.sp), Modifier.padding(top = 10.dp, bottom = 6.dp))
                }
                Ring((s.winRatePct ?: 0.0).toFloat() / 100f, 92.dp, s.winRatePct?.let { RupeeFormat.wholePercent(it) } ?: "n/a", "win rate")
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroPill("${s.wins} wins", up = true)
                HeroPill("${s.losses} losses")
                HeroPill("Profit factor ${s.profitFactor?.let { String.format(Locale.US, "%.2f", it) } ?: "n/a"}")
            }
        }
        val filter = env.decks.tradeFilter
        FilterChips(listOf("All", "Wins", "Losses"), filter.intValue, {
            filter.intValue = it
            env.decks.trades.index = 0
        }, Modifier.enter(stagger))
        val list = remember(data.trades, filter.intValue) { filterTrades(data.trades, filter.intValue) }
        if (list.isEmpty()) {
            EmptyState("No trades here", "Nothing matches this filter.", Modifier)
        } else {
            DeckSection(
                state = env.decks.trades, count = list.size, label = "Closed trades", listTitle = "${list.size} closed trades",
                nextIsLeft = env.nextIsLeft, hint = env.hint, stageHeight = 268.dp,
                onOpen = { env.openSheet(SheetRequest.Trade(list[it].symbol, list[it].exitDate.toString())) },
                modifier = Modifier.enter(stagger),
                card = { TradeCard(list[it]) },
                row = { i, current, click -> TradeRow(list[i], current, click) },
            )
        }
        if (s.excludedFromStats > 0) {
            Text(
                "${DesignFormat.plural(s.excludedFromStats, "trade")} excluded from the win rate: corporate action",
                style = StockBotType.Small.copy(fontSize = 13.sp), color = c.muted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(6.dp).enter(stagger),
            )
        }
    }
}

private fun reasonChip(t: ClosedTrade) = if (t.corporateActionFlag) "Corporate action" else t.exitReason.label

@Composable
private fun TradeCard(t: ClosedTrade) {
    val c = StockBotTheme.colors
    val win = isWin(t)
    TicketFrame(
        top = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Monogram(t.symbol)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(t.symbol, style = StockBotType.Symbol, color = c.text, maxLines = 1)
                    Chip(reasonChip(t))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(DesignFormat.r(t.netR), style = StockBotType.Hero.copy(fontSize = 44.sp, letterSpacing = (-0.88).sp), color = if (win) c.gain else c.loss, maxLines = 1)
                Chip(if (win) "Win" else "Loss", bg = if (win) c.accent else c.chip, fg = if (win) c.accentInk else c.text)
            }
            RMeter(t.netR)
        },
        stub = {
            StubCol("Profit / loss", RupeeFormat.format(t.netPnlPaise, signed = true), if (win) c.gain else c.loss, 20.sp)
            StubCol("Held", "${RupeeFormat.date(t.entryDate)} to ${RupeeFormat.date(t.exitDate)}", c.text, 15.sp, plain = true, align = Alignment.End)
        },
    )
}

@Composable
private fun TradeRow(t: ClosedTrade, current: Boolean, onClick: () -> Unit) {
    val c = StockBotTheme.colors
    val win = isWin(t)
    TicketRow(
        symbol = t.symbol, barColor = if (win) c.gain else c.loss, current = current, wide = false, onClick = onClick,
        description = "${t.symbol}. ${DesignFormat.r(t.netR)}, ${RupeeFormat.format(t.netPnlPaise, signed = true)}",
        middle = {
            Text(t.symbol, style = StockBotType.Symbol.copy(fontSize = 14.5.sp), color = c.text, maxLines = 1)
            Chip(reasonChip(t))
            MiniRBar(t.netR, win, Modifier.widthIn(max = 150.dp))
        },
        stub = {
            Text(DesignFormat.r(t.netR), style = StockBotType.NumberBold.copy(fontSize = 18.sp), color = if (win) c.gain else c.loss, maxLines = 1)
            Text(RupeeFormat.format(t.netPnlPaise, signed = true), style = StockBotType.Label.copy(fontSize = 11.5.sp, letterSpacing = 0.sp), color = c.muted, maxLines = 1)
        },
    )
}
