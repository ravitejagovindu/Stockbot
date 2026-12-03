package com.stockbot.paper.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.BlockReason
import com.stockbot.paper.data.ClosedTrade
import com.stockbot.paper.data.Position
import com.stockbot.paper.data.Ticket
import com.stockbot.paper.data.TodayState
import com.stockbot.paper.format.DesignFormat
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.Monogram
import com.stockbot.paper.ui.components.PositionMeter
import com.stockbot.paper.ui.components.RiskReward
import com.stockbot.paper.ui.components.RiskRewardBar
import com.stockbot.paper.ui.components.SbCard
import com.stockbot.paper.ui.components.StaleCard
import com.stockbot.paper.ui.components.Stagger
import com.stockbot.paper.ui.components.enter
import com.stockbot.paper.ui.components.rememberStagger

// ------------------------------------------------------------------------------------------------------------------ small pieces

@Composable
private fun StatTile(label: String, value: String, color: Color = StockBotTheme.colors.text, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(c.chip).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(label, style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
        Text(value, style = StockBotType.Number.copy(fontSize = 15.5.sp), color = color, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Two columns of tiles, as the prototype's `.dt-grid`. */
@Composable
private fun StatGrid(modifier: Modifier = Modifier, vararg tiles: Triple<String, String, Color?>) {
    val c = StockBotTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.toList().chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (l, v, col) -> StatTile(l, v, col ?: c.text, Modifier.weight(1f)) }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DetailHero(lead: @Composable () -> Unit, title: String, chip: String?, rightLabel: String, rightValue: String, rightColor: Color, modifier: Modifier) {
    val c = StockBotTheme.colors
    Row(modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        lead()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = (-0.48).sp), color = c.text, maxLines = 1)
            if (chip != null) Chip(chip)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(rightLabel, style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
            Text(rightValue, style = StockBotType.NumberBold.copy(fontSize = 22.sp), color = rightColor, maxLines = 1)
        }
    }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, style = StockBotType.Small.copy(fontSize = 12.5.sp, lineHeight = 19.sp), color = StockBotTheme.colors.muted, modifier = modifier.padding(bottom = 12.dp))
}

@Composable
private fun Timeline(items: List<Triple<String, String, Boolean>>, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = 26.dp, top = 4.dp, bottom = 14.dp)
            .drawBehind { drawRect(c.line, Offset(-18.dp.toPx(), 14.dp.toPx()), androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height - 28.dp.toPx())) },
    ) {
        items.forEach { (t, s, on) ->
            Box(Modifier.padding(vertical = 8.dp).drawBehind {
                val cx = -18.dp.toPx() + 1.dp.toPx()
                val cy = 12.dp.toPx() + 6.dp.toPx() - 8.dp.toPx() + 8.dp.toPx()
                drawCircle(if (on) c.accent else c.line, 6.dp.toPx(), Offset(cx, cy - 2.dp.toPx()))
                if (!on) drawCircle(c.bg, 4.dp.toPx(), Offset(cx, cy - 2.dp.toPx()))
            }) {
                Column {
                    Text(t, style = StockBotType.Button.copy(fontSize = 15.sp), color = c.text)
                    Text(s, style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------------ suggestion

/** The suggestion detail. [equityPaise] comes from the account (the Today data does not carry equity); null shows a dash. */
@Composable
fun TicketDetail(t: Ticket, today: TodayState, equityPaise: Long?) {
    val c = StockBotTheme.colors
    val stagger = rememberStagger()
    DetailHero(
        { Monogram(t.symbol, 56.dp, 19.sp) }, t.symbol, t.sector, "Risk", RupeeFormat.format(t.riskPaise), c.text, Modifier.enter(stagger),
    )
    SbCard(Modifier.padding(bottom = 14.dp).enter(stagger)) {
        Text("Loss at the stop, reference gains above", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted)
        RiskRewardBar(t.entryReferencePaise, t.stopPaise)
    }
    val levels = (1..3).map { k ->
        Triple("At +${k}R · ${RupeeFormat.format(RiskReward.levelPaise(t.entryReferencePaise, t.stopPaise, k))}", RupeeFormat.format(RiskReward.atRPaise(t.riskPaise, k), signed = true), c.gain as Color?)
    }
    StatGrid(
        Modifier.padding(bottom = 14.dp).enter(stagger),
        Triple("If stopped · ${RupeeFormat.format(t.stopPaise)}", RupeeFormat.format(RiskReward.ifStoppedPaise(t.riskPaise)), c.loss as Color?),
        levels[0], levels[1], levels[2],
    )
    Note("+1R, +2R and +3R are reference levels, not targets. StockBot has no profit target: it exits with a stop that trails up as the price rises.", Modifier.enter(stagger))
    StatGrid(
        Modifier.padding(bottom = 14.dp).enter(stagger),
        Triple("Shares", t.shares.toString(), null),
        Triple("Entry reference", RupeeFormat.format(t.entryReferencePaise), null),
        Triple("Stop", RupeeFormat.format(t.stopPaise), null),
        Triple("Position value", RupeeFormat.format(t.shares.toLong() * t.entryReferencePaise), null),
        Triple("Risk each", RupeeFormat.wholeOrOneDecimal(today.riskPerTradePct) + "% of equity", null),
        Triple("Equity", equityPaise?.let { RupeeFormat.format(it) } ?: "—", null),
    )
    Timeline(
        listOf(
            Triple("Tonight", "Signal on the close of ${RupeeFormat.date(today.dataAsOf)}", true),
            Triple("Tomorrow, 9:15", "Buy at the open", false),
            Triple("After the fill", "Stop sits at ${RupeeFormat.format(t.stopPaise)}", false),
        ),
        Modifier.enter(stagger),
    )
    Note("Entry reference is the last close. The real fill is at the next open.", Modifier.enter(stagger))
}

// ------------------------------------------------------------------------------------------------------------------ blocked

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockedDetail(today: TodayState) {
    val c = StockBotTheme.colors
    val stagger = rememberStagger()
    val groups = today.blocked.filter { it.reason == BlockReason.SECTOR_CAP }.groupBy { it.sector ?: "Sector not known" }
    Note("Each sector has a limit. These ideas would have gone over it, so they are not suggested.", Modifier.enter(stagger))
    groups.forEach { (sector, items) ->
        SbCard(Modifier.padding(bottom = 14.dp).enter(stagger)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(sector, style = StockBotType.Button.copy(fontSize = 15.sp), color = c.text)
                Chip("${items.size} blocked")
            }
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach {
                    Text(it.symbol, style = StockBotType.Label.copy(fontSize = 12.5.sp, letterSpacing = 0.sp), color = c.text, modifier = Modifier.clip(CircleShape).background(c.chip).padding(horizontal = 11.dp, vertical = 5.dp))
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------------ position

@Composable
fun PositionDetail(p: Position) {
    val c = StockBotTheme.colors
    val stagger = rememberStagger()
    val pnlColor = if (p.unrealisedPnlPaise > 0) c.gain else if (p.unrealisedPnlPaise < 0) c.loss else c.text
    val atStop = (p.stopPaise - p.entryPricePaise) * p.shares
    val change = (p.lastClosePaise - p.entryPricePaise).toDouble() / p.entryPricePaise * 100.0
    DetailHero(
        { Monogram(p.symbol, 56.dp, 19.sp) }, p.symbol, "${p.shares} shares since ${RupeeFormat.date(p.entryDate)}", "Unrealised",
        RupeeFormat.format(p.unrealisedPnlPaise, signed = true), pnlColor, Modifier.enter(stagger),
    )
    SbCard(Modifier.padding(bottom = 14.dp).enter(stagger)) {
        Text("Stop to last close", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted)
        PositionMeter(p.entryPricePaise, p.stopPaise, p.lastClosePaise)
    }
    StatGrid(
        Modifier.padding(bottom = 14.dp).enter(stagger),
        Triple("Entry", RupeeFormat.format(p.entryPricePaise), null),
        Triple("Stop", RupeeFormat.format(p.stopPaise), null),
        Triple("Last close", RupeeFormat.format(p.lastClosePaise), null),
        Triple("Value now", RupeeFormat.format(p.shares.toLong() * p.lastClosePaise), null),
        Triple("Change", RupeeFormat.percent(change), pnlColor),
        Triple(if (atStop >= 0) "Profit locked if stopped" else "If stop is hit", RupeeFormat.format(atStop, signed = true), if (atStop > 0) c.gain else if (atStop < 0) c.loss else null),
    )
    if (p.corporateActionFlag) StaleCard("Corporate action: figures may be off", Modifier.enter(stagger))
}

// ------------------------------------------------------------------------------------------------------------------ trade

@Composable
fun TradeDetail(t: ClosedTrade) {
    val c = StockBotTheme.colors
    val stagger = rememberStagger()
    val reduced = LocalReducedMotion.current
    val color = if (t.netPnlPaise > 0) c.gain else if (t.netPnlPaise < 0) c.loss else c.text
    val days = DesignFormat.heldDays(t.entryDate, t.exitDate)
    DetailHero(
        {
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(c.chip),
                contentAlignment = Alignment.Center,
            ) { Text(DesignFormat.r(t.netR).replace(" R", "R"), style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp), color = color) }
        },
        t.symbol, t.exitReason.label, "After costs", RupeeFormat.format(t.netPnlPaise, signed = true), color, Modifier.enter(stagger),
    )
    SbCard(Modifier.padding(bottom = 14.dp).enter(stagger)) {
        Text("Held $days days", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted)
        val fill = remember { Animatable(if (reduced) 1f else 0f) }
        LaunchedEffect(Unit) { if (!reduced) fill.animateTo(1f, tween(1300, easing = StockBotMotion.Ease)) }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(RupeeFormat.date(t.entryDate), style = StockBotType.NumberBold.copy(fontSize = 14.sp), color = c.text)
            Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(c.chip)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fill.value).background(c.accent))
            }
            Text(RupeeFormat.date(t.exitDate), style = StockBotType.NumberBold.copy(fontSize = 14.sp), color = c.text)
        }
    }
    StatGrid(
        Modifier.padding(bottom = 14.dp).enter(stagger),
        Triple("Net P&L", RupeeFormat.format(t.netPnlPaise, signed = true), color),
        Triple("Result in R", DesignFormat.r(t.netR), if (t.netR > 0) c.gain else if (t.netR < 0) c.loss else null),
        Triple("Exit", t.exitReason.label, null),
        Triple("Days held", days.toString(), null),
    )
    if (t.corporateActionFlag) StaleCard("Corporate action: figures may be off. Counted, but left out of win rate and profit factor.", Modifier.enter(stagger))
}
