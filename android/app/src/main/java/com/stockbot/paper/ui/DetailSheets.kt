package com.stockbot.paper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.BlockReason
import com.stockbot.paper.data.ClosedTrade
import com.stockbot.paper.data.Position
import com.stockbot.paper.data.Ticket
import com.stockbot.paper.data.TodayState
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.AppCard
import com.stockbot.paper.ui.components.Banner
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.Figure
import com.stockbot.paper.ui.components.HeldSpan
import com.stockbot.paper.ui.components.LabelText
import com.stockbot.paper.ui.components.Ladder
import com.stockbot.paper.ui.components.Monogram
import com.stockbot.paper.ui.components.PriceMeter
import com.stockbot.paper.ui.components.SmallText
import com.stockbot.paper.ui.components.StatTile
import com.stockbot.paper.ui.components.swoopIn
import com.stockbot.paper.ui.components.tone

const val CORPORATE_ACTION_TEXT = "Corporate action: figures may be off"
const val CORPORATE_ACTION_TRADE_TEXT = "Corporate action: figures may be off. Counted, but left out of win rate and profit factor."
const val BLOCKED_TITLE = "Blocked by the sector cap"
const val UNKNOWN_SECTOR = "Sector not known"

/** What a bottom sheet is showing. Saved as text so it survives a rotation. */
sealed interface Detail {
    data class Ticket(val symbol: String) : Detail
    data object Blocked : Detail
    data class Held(val symbol: String) : Detail
    data class Trade(val key: String) : Detail

    fun encode(): String = when (this) {
        is Ticket -> "ticket:$symbol"
        Blocked -> "blocked:"
        is Held -> "held:$symbol"
        is Trade -> "trade:$key"
    }

    companion object {
        fun decode(text: String?): Detail? {
            if (text == null) return null
            val kind = text.substringBefore(':')
            val rest = text.substringAfter(':', "")
            return when (kind) {
                "ticket" -> Ticket(rest)
                "blocked" -> Blocked
                "held" -> Held(rest)
                "trade" -> Trade(rest)
                else -> null
            }
        }
    }
}

/** The sectors of the ideas blocked by the sector cap, in the order sent. */
fun blockedBySector(data: TodayState): Map<String, List<String>> =
    data.blocked.filter { it.reason == BlockReason.SECTOR_CAP }
        .groupBy({ it.sector ?: UNKNOWN_SECTOR }, { it.symbol })

/** A sheet's block, swooping in at place [index]. */
@Composable
private fun Block(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().swoopIn(index)) { content() }
}

@Composable
private fun DetailHead(leading: @Composable () -> Unit, title: String, chip: String?, rightLabel: String, rightValue: String, rightColor: Color) {
    val c = StockBotTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading()
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, style = designText(24f, FontWeight.Bold, Unbounded, spacing = -0.02f), maxLines = 1)
            if (chip != null) Chip(chip, Modifier.padding(top = 4.dp))
        }
        Column(horizontalAlignment = Alignment.End) {
            SmallText(rightLabel)
            Figure(rightValue, 22f, color = rightColor.orText(c.text))
        }
    }
}

@Composable
private fun Grid(tiles: List<Triple<String, String, Color>>) {
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (label, value, color) -> StatTile(label, value, Modifier.weight(1f).fillMaxHeight(), color) }
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, Modifier.padding(bottom = 12.dp), color = StockBotTheme.colors.muted, style = designText(12.5f, lineHeight = 1.55f))
}

/** [equityPaise] comes from the account screen's data; null while that is not loaded. */
@Composable
fun TicketSheet(data: TodayState, t: Ticket, equityPaise: Long?) {
    Column(Modifier.fillMaxWidth()) {
        Block(0) {
            DetailHead({ Monogram(t.symbol, 56.dp, 19f) }, t.symbol, t.sector, "Risk", DesignFormat.rupees(t.riskPaise), Color.Unspecified)
        }
        Block(1, Modifier.padding(bottom = 14.dp)) {
            AppCard {
                LabelText("If the stop is hit you lose about this much")
                Ladder(t.stopPaise, t.entryReferencePaise)
            }
        }
        Block(2) {
            Grid(
                listOf(
                    Triple("Shares", t.shares.toString(), Color.Unspecified),
                    Triple("Entry reference", DesignFormat.price(t.entryReferencePaise), Color.Unspecified),
                    Triple("Stop", DesignFormat.price(t.stopPaise), Color.Unspecified),
                    Triple("Position value", DesignFormat.rupees(t.shares * t.entryReferencePaise), Color.Unspecified),
                    Triple("Risk each", "${RupeeFormat.wholeOrOneDecimal(data.riskPerTradePct)}% of equity", Color.Unspecified),
                    Triple("Equity", equityPaise?.let(DesignFormat::rupees) ?: NOT_SENT, Color.Unspecified),
                ),
            )
        }
        Timeline(
            listOf(
                Step("Tonight", "Signal on the close of ${DesignFormat.day(data.dataAsOf)}", true),
                Step(FILL_TIME, "Buy at the open", false),
                Step("After the fill", "Stop sits at ${DesignFormat.price(t.stopPaise)}", false),
            ),
            firstIndex = 3,
        )
        Block(6) { Note("Entry reference is the last close. The real fill is at the next open.") }
    }
}

private data class Step(val title: String, val text: String, val on: Boolean)

@Composable
private fun Timeline(steps: List<Step>, firstIndex: Int) {
    val c = StockBotTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 14.dp)
            .drawBehind {
                drawLine(c.line, Offset(9.dp.toPx(), 14.dp.toPx()), Offset(9.dp.toPx(), size.height - 14.dp.toPx()), 2.dp.toPx())
            },
    ) {
        steps.forEachIndexed { i, s ->
            Block(firstIndex + i) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {}) {
                    Box(Modifier.padding(start = 2.dp, top = 4.dp, end = 12.dp)) {
                        Box(
                            Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (s.on) c.accent else c.sheet)
                                .border(2.dp, if (s.on) c.accent else c.line, CircleShape),
                        )
                    }
                    Column {
                        Text(s.title, color = c.text, style = StockBotType.BodyBold)
                        // Small text sitting in a body-sized line, as the design has it.
                        Text(s.text, color = c.muted, style = designText(12f, lineHeight = 1.63f))
                    }
                }
            }
        }
    }
}

@Composable
fun BlockedSheet(data: TodayState) {
    Column(Modifier.fillMaxWidth()) {
        Block(0) { Note("Each sector has a limit. These ideas would have gone over it, so they are not suggested.") }
        blockedBySector(data).entries.forEachIndexed { i, (sector, symbols) ->
            Block(i + 1, Modifier.padding(bottom = 14.dp)) { SectorCard(sector, symbols) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectorCard(sector: String, symbols: List<String>) {
    val c = StockBotTheme.colors
    AppCard(Modifier.semantics(mergeDescendants = true) {}) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(sector, color = c.text, style = StockBotType.BodyBold)
            Chip("${symbols.size} blocked")
        }
        FlowRow(
            Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            symbols.forEach { s ->
                Text(
                    s,
                    Modifier.clip(CircleShape).background(c.chip).padding(horizontal = 11.dp, vertical = 5.dp),
                    color = c.text,
                    style = designText(12.5f, FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
fun PositionSheet(p: Position) {
    val c = StockBotTheme.colors
    val atStop = DesignFormat.atStop(p)
    Column(Modifier.fillMaxWidth()) {
        Block(0) {
            DetailHead(
                { Monogram(p.symbol, 56.dp, 19f) }, p.symbol, "${p.shares} shares since ${DesignFormat.day(p.entryDate)}",
                "Unrealised", DesignFormat.signedRupees(p.unrealisedPnlPaise), c.tone(p.unrealisedPnlPaise),
            )
        }
        Block(1, Modifier.padding(bottom = 14.dp)) {
            AppCard {
                LabelText("Stop to last close")
                PriceMeter(p.stopPaise, p.entryPricePaise, p.lastClosePaise)
            }
        }
        Block(2) {
            Grid(
                listOf(
                    Triple("Entry", DesignFormat.price(p.entryPricePaise), Color.Unspecified),
                    Triple("Stop", DesignFormat.price(p.stopPaise), Color.Unspecified),
                    Triple("Last close", DesignFormat.price(p.lastClosePaise), Color.Unspecified),
                    Triple("Value now", DesignFormat.rupees(DesignFormat.valueNow(p)), Color.Unspecified),
                    Triple("Change", RupeeFormat.percent(DesignFormat.changePct(p)), c.tone(p.unrealisedPnlPaise)),
                    Triple("If stop is hit", DesignFormat.signedRupees(atStop), c.tone(atStop)),
                ),
            )
        }
        if (p.corporateActionFlag) Block(3) { Banner(CORPORATE_ACTION_TEXT) }
    }
}

@Composable
fun TradeSheet(t: ClosedTrade) {
    val c = StockBotTheme.colors
    val days = DesignFormat.heldDays(t.entryDate, t.exitDate)
    val pnlTone = c.tone(t.netPnlPaise)
    Column(Modifier.fillMaxWidth()) {
        Block(0) {
            DetailHead(
                {
                    Box(Modifier.size(58.dp).clip(CircleShape).background(c.chip), contentAlignment = Alignment.Center) {
                        Text(
                            DesignFormat.r(t.netR),
                            color = pnlTone.orText(c.text),
                            style = designText(13f, FontWeight.ExtraBold, tabular = true),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                },
                t.symbol, t.exitReason.label, "After costs", DesignFormat.signedRupees(t.netPnlPaise), pnlTone,
            )
        }
        Block(1, Modifier.padding(bottom = 14.dp)) {
            AppCard {
                LabelText("Held ${DesignFormat.count(days.toInt(), "day")}")
                HeldSpan(DesignFormat.day(t.entryDate), DesignFormat.day(t.exitDate))
            }
        }
        Block(2) {
            Grid(
                listOf(
                    Triple("Net P&L", DesignFormat.signedRupees(t.netPnlPaise), pnlTone),
                    Triple("Result in R", DesignFormat.r(t.netR), c.tone(t.netR)),
                    Triple("Exit", t.exitReason.label, Color.Unspecified),
                    Triple("Days held", days.toString(), Color.Unspecified),
                ),
            )
        }
        if (t.corporateActionFlag) Block(3) { Banner(CORPORATE_ACTION_TRADE_TEXT) }
    }
}
