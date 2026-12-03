package com.stockbot.paper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.Position
import com.stockbot.paper.data.PositionsState
import com.stockbot.paper.format.DesignFormat
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.ui.components.AllocBar
import com.stockbot.paper.ui.components.AllocLegendDot
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.DeckSection
import com.stockbot.paper.ui.components.EmptyState
import com.stockbot.paper.ui.components.FoilText
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroLabel
import com.stockbot.paper.ui.components.MiniMeter
import com.stockbot.paper.ui.components.Monogram
import com.stockbot.paper.ui.components.PositionMeter
import com.stockbot.paper.ui.components.StubCol
import com.stockbot.paper.ui.components.TicketFrame
import com.stockbot.paper.ui.components.TicketRow
import com.stockbot.paper.ui.components.countUp
import com.stockbot.paper.ui.components.enter
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PositionsScreen(
    state: ScreenState<PositionsState>,
    env: ScreenEnv,
    onRetry: () -> Unit,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
) {
    ScreenHost(state, "Positions", env, onRetry, refreshing, onRefresh) { data, isEmpty, stagger ->
        val c = StockBotTheme.colors
        val ps = data.positions
        val open = ps.sumOf { it.unrealisedPnlPaise }
        // each position's share of the book: its value at the last close, with cash (display arithmetic on existing fields)
        val values = ps.map { it.shares.toLong() * it.lastClosePaise }
        val book = values.sum() + data.cashPaise
        HeroCard(Modifier.enter(stagger)) {
            HeroLabel("Open profit and loss")
            if (ps.isNotEmpty()) {
                FoilText(RupeeFormat.format(countUp(open.toDouble()).roundToLong(), signed = true), StockBotType.Hero.copy(fontSize = 34.sp), Modifier.padding(top = 10.dp, bottom = 6.dp))
            } else {
                Text("Nothing open yet", style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, letterSpacing = (-0.85).sp), color = c.heroInk, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            }
            AllocBar(values.map { DesignFormat.share(it, book) }, DesignFormat.share(data.cashPaise, book))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ps.forEachIndexed { i, p ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AllocLegendDot(i, false)
                        Text(p.symbol, style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium), color = c.heroInk2)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AllocLegendDot(ps.size, true)
                    Text("Cash ${RupeeFormat.format(data.cashPaise)}", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"), color = c.heroInk2)
                }
            }
        }
        if (isEmpty || ps.isEmpty()) {
            EmptyState("Nothing open yet", "Positions appear here after a signal day fills.", Modifier.enter(stagger))
        } else {
            DeckSection(
                state = env.decks.positions, count = ps.size, label = "Open positions", listTitle = "${ps.size} open positions",
                nextIsLeft = env.nextIsLeft, hint = env.hint, stageHeight = 280.dp,
                onOpen = { env.openSheet(SheetRequest.Position(ps[it].symbol)) },
                modifier = Modifier.enter(stagger),
                card = { PositionCard(ps[it]) },
                row = { i, current, click -> PositionRow(ps[i], current, click) },
            )
        }
    }
}

private fun chipText(p: Position) = if (p.corporateActionFlag) "Corporate action" else "Since ${RupeeFormat.date(p.entryDate)}"

@Composable
private fun PositionCard(p: Position) {
    val c = StockBotTheme.colors
    val win = p.unrealisedPnlPaise >= 0
    val pc = RupeeFormat.percent((p.lastClosePaise - p.entryPricePaise).toDouble() / p.entryPricePaise * 100.0)
    val atStop = (p.stopPaise - p.entryPricePaise) * p.shares
    TicketFrame(
        top = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Monogram(p.symbol)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.symbol, style = StockBotType.Symbol, color = c.text, maxLines = 1)
                    Chip(chipText(p))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(RupeeFormat.format(p.unrealisedPnlPaise, signed = true), style = StockBotType.Hero.copy(fontSize = 44.sp, letterSpacing = (-0.02).sp * 1f), color = if (win) c.gain else c.loss, maxLines = 1)
                Chip(pc, bg = if (win) c.accent else c.chip, fg = if (win) c.accentInk else c.text)
            }
            PositionMeter(p.entryPricePaise, p.stopPaise, p.lastClosePaise)
        },
        stub = {
            StubCol("Shares", p.shares.toString(), c.text, 20.sp)
            StubCol("Entry", RupeeFormat.format(p.entryPricePaise), c.text, 20.sp)
            StubCol(
                if (p.stopPaise >= p.entryPricePaise) "Locked if stopped" else "If stopped",
                RupeeFormat.format(atStop, signed = true), if (atStop > 0) c.gain else if (atStop < 0) c.loss else c.text, 20.sp, align = Alignment.End,
            )
        },
    )
}

@Composable
private fun PositionRow(p: Position, current: Boolean, onClick: () -> Unit) {
    val c = StockBotTheme.colors
    val win = p.unrealisedPnlPaise >= 0
    val pc = RupeeFormat.percent((p.lastClosePaise - p.entryPricePaise).toDouble() / p.entryPricePaise * 100.0)
    TicketRow(
        symbol = p.symbol, barColor = if (win) c.gain else c.loss, current = current, wide = false, onClick = onClick,
        description = "${p.symbol}. ${RupeeFormat.format(p.unrealisedPnlPaise, signed = true)}, $pc",
        middle = {
            Text(p.symbol, style = StockBotType.Symbol.copy(fontSize = 14.5.sp), color = c.text, maxLines = 1)
            Chip(chipText(p))
            MiniMeter(DesignFormat.rowMarker(p.stopPaise, p.entryPricePaise, p.lastClosePaise), Modifier.widthIn(max = 150.dp))
        },
        stub = {
            Text(RupeeFormat.format(p.unrealisedPnlPaise, signed = true), style = StockBotType.NumberBold.copy(fontSize = 18.sp), color = if (win) c.gain else c.loss, maxLines = 1)
            Text(pc, style = StockBotType.Label.copy(fontSize = 11.5.sp, letterSpacing = 0.sp), color = c.muted, maxLines = 1)
        },
    )
}
