package com.stockbot.paper.ui

import com.stockbot.paper.ui.components.lineBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.BlockReason
import com.stockbot.paper.data.PendingFill
import com.stockbot.paper.data.Side
import com.stockbot.paper.data.Ticket
import com.stockbot.paper.data.TodayState
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.LiveDot
import com.stockbot.paper.theme.QuietDot
import com.stockbot.paper.theme.StockBotSpace
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.AppCard
import com.stockbot.paper.ui.components.CardDeck
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.EmptyState
import com.stockbot.paper.ui.components.Figure
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroStats
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.Ladder
import com.stockbot.paper.ui.components.Monogram
import com.stockbot.paper.ui.components.SectionHeader
import com.stockbot.paper.ui.components.SlideToReveal
import com.stockbot.paper.ui.components.SmallText
import com.stockbot.paper.ui.components.StockIcon
import com.stockbot.paper.ui.components.SubText
import com.stockbot.paper.ui.components.SymbolText
import com.stockbot.paper.ui.components.TicketCard
import com.stockbot.paper.ui.components.foil
import com.stockbot.paper.ui.components.loop
import com.stockbot.paper.ui.components.rememberCountUp
import kotlin.math.roundToInt

const val SEALED_NOTE = "Your picks are sealed until you open them. Nothing here is an order."
const val FILL_TIME = "Tomorrow, 9:15"

/** Names one set of picks, so opening them lasts until the picks themselves change. */
fun picksKey(data: TodayState): String = data.dataAsOf.toString() + "|" + data.tickets.joinToString(",") { it.symbol }

@Composable
fun TodayScreen(
    state: ScreenState<TodayState>,
    controls: ScreenControls,
    openedPicks: String,
    onReveal: (String) -> Unit,
    onOpen: (Detail) -> Unit,
) {
    val unlocked = when (state) {
        is ScreenState.Content -> openedPicks == picksKey(state.data)
        else -> false
    }
    ScreenHost(state, Tab.TODAY.title, controls, generation = unlocked) { data, _ ->
        if (data.isSignalDay && data.tickets.isNotEmpty()) {
            item("signal") { SignalHero(data, unlocked) }
            if (!unlocked) {
                item("slide") { SlideToReveal({ onReveal(picksKey(data)) }) }
                item("sealed") { SealedNote() }
            } else {
                item("deck") { TicketDeck(data.tickets) { onOpen(Detail.Ticket(it)) } }
                item("tiles") { SignalTiles(data) { onOpen(Detail.Blocked) } }
            }
        } else {
            item("quiet") { QuietHero(data) }
            if (data.pendingFills.isNotEmpty()) {
                item("pendingHead", 6.dp) { SectionHeader("Pending", "Fill at tomorrow’s open") }
                data.pendingFills.forEach { p -> item("pending-${p.symbol}-${p.side}") { PendingCard(p) } }
            } else {
                item("nothing") { EmptyState("Nothing waiting", "Orders show here after a signal day.") }
            }
        }
    }
}

/** "● SIGNAL DAY · MON 1 MAR", the dot pulsing. */
@Composable
private fun LiveLine(text: String, quiet: Boolean) {
    val c = StockBotTheme.colors
    val dot = if (quiet) QuietDot else LiveDot
    val pulse = loop(1800, rest = 1f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(8.dp).drawBehind {
                val p = pulse.value
                if (p < 1f) drawCircle(dot.copy(alpha = 0.7f * (1f - p)), size.width / 2 * (0.8f + 1.4f * p))
                drawCircle(dot)
            },
        )
        Text(text.uppercase(), color = c.heroInk, style = designText(12f, FontWeight.Bold, spacing = 0.05f))
    }
}

@Composable
private fun SignalHero(data: TodayState, unlocked: Boolean) {
    val c = StockBotTheme.colors
    val n = data.tickets.size
    val shown = rememberCountUp(n.toDouble()).roundToInt()
    val words = if (unlocked) (if (n == 1) "suggestion" else "suggestions") else "picks are ready"
    val risk = RupeeFormat.wholeOrOneDecimal(data.riskPerTradePct)
    HeroCard {
        LiveLine("Signal day · ${DesignFormat.weekDay(data.dataAsOf)}", quiet = false)
        Row(
            Modifier.padding(top = 10.dp, bottom = 6.dp).lineBox(46f, 1.05f).semantics(mergeDescendants = true) { contentDescription = "$n $words" },
        ) {
            Text(shown.toString(), Modifier.alignByBaseline().foil().clearAndSetSemantics {}, color = Color.White, style = StockBotType.Hero)
            Text(" $words", Modifier.alignByBaseline().clearAndSetSemantics {}, color = c.heroInk, style = designText(20f, FontWeight.SemiBold))
        }
        Text("Buy at tomorrow’s open. Risk $risk% each.", color = c.heroInk2, style = StockBotType.Body)
        HeroStats(listOf("Total at risk" to DesignFormat.rupees(DesignFormat.totalRisk(data.tickets)), "Fills" to FILL_TIME))
    }
}

@Composable
private fun SealedNote() {
    Text(
        SEALED_NOTE,
        Modifier.fillMaxWidth(),
        color = StockBotTheme.colors.muted,
        style = designText(12.5f, lineHeight = 1.55f),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun TicketDeck(tickets: List<Ticket>, onOpen: (String) -> Unit) {
    CardDeck(
        keys = tickets.map { it.symbol },
        height = 292.dp,
        onOpen = { onOpen(tickets[it].symbol) },
        describe = { i ->
            val t = tickets[i]
            "Suggestion ${i + 1} of ${tickets.size}: ${t.symbol}${t.sector?.let { ", $it" } ?: ""}, ${t.shares} shares, " +
                "entry ${DesignFormat.price(t.entryReferencePaise)}, stop ${DesignFormat.price(t.stopPaise)}, risk ${DesignFormat.rupees(t.riskPaise)}"
        },
        openLabel = "open details",
    ) { i -> SuggestionCard(tickets[i], i, tickets.size) }
}

/** Monogram, symbol and one chip, with the card's place in the deck on the right. */
@Composable
fun CardHeader(symbol: String, chip: String?, index: Int, count: Int) {
    val c = StockBotTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Monogram(symbol)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            SymbolText(symbol)
            if (chip != null) Chip(chip, Modifier.padding(top = 4.dp))
        }
        Text("${index + 1}/$count", color = c.muted, style = designText(12f, tabular = true))
    }
}

/** A labelled figure in a ticket's stub. */
@Composable
fun StubFigure(label: String, value: String, size: Float, color: Color = Color.Unspecified) {
    val c = StockBotTheme.colors
    Column {
        SmallText(label)
        Figure(value, size, color = if (color == Color.Unspecified) c.text else color)
    }
}

@Composable
private fun SuggestionCard(t: Ticket, index: Int, count: Int) {
    TicketCard(
        top = {
            Column {
                CardHeader(t.symbol, t.sector, index, count)
                Ladder(t.stopPaise, t.entryReferencePaise)
            }
        },
        stub = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StubFigure("Shares", t.shares.toString(), 17f)
                StubFigure("Risk", DesignFormat.rupees(t.riskPaise), 17f)
                StubFigure("Fills", "At open", 15f)
            }
        },
    )
}

@Composable
private fun SignalTiles(data: TodayState, onBlocked: () -> Unit) {
    val c = StockBotTheme.colors
    val blocked = data.blocked.count { it.reason == BlockReason.SECTOR_CAP }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(StockBotSpace.Gap)) {
        AppCard(Modifier.weight(1f).fillMaxHeight().semantics(mergeDescendants = true) {}) {
            SmallText("Total at risk")
            Figure(DesignFormat.rupees(DesignFormat.totalRisk(data.tickets)), 26f, Modifier.padding(top = 4.dp))
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            AppCard(
                Modifier.fillMaxHeight().semantics(mergeDescendants = true) {},
                onClick = if (blocked > 0) onBlocked else null,
                onClickLabel = "list the blocked ideas",
            ) {
                SmallText("Blocked by sector cap")
                Figure(blocked.toString(), 26f, Modifier.padding(top = 4.dp))
            }
            if (blocked > 0) Icon(StockIcon.CHEVRON, c.accent, Modifier.align(Alignment.BottomEnd).padding(14.dp), size = 20.dp)
        }
    }
}

/**
 * A day with no signal. The design also shows the date of the next signal and the days left until it; the app is only told the
 * rule in words ([TodayState.nextSignalRule]), so both show a dash.
 */
@Composable
private fun QuietHero(data: TodayState) {
    val c = StockBotTheme.colors
    HeroCard {
        LiveLine(DesignFormat.weekDay(data.dataAsOf), quiet = true)
        Text(
            "No signal today",
            Modifier.padding(top = 10.dp, bottom = 6.dp).lineBox(46f, 1.05f),
            color = c.heroInk,
            style = designText(34f, FontWeight.Bold, Unbounded, spacing = -0.034f),
        )
        Text(DesignFormat.nextSignal(data.nextSignalRule), color = c.heroInk2, style = StockBotType.Body)
        HeroStats(listOf("Next signal" to NOT_SENT, "Days to go" to NOT_SENT))
    }
}

/** The mark for a figure the data does not hold. */
const val NOT_SENT = "—"

/** "Sell 11 LT at tomorrow’s open". */
fun pendingText(p: PendingFill): String {
    val verb = when (p.side) {
        Side.BUY -> "Buy"
        Side.SELL -> "Sell"
        Side.OTHER -> "Order for"
    }
    return "$verb ${p.shares} ${p.symbol} at tomorrow’s open"
}

@Composable
private fun PendingCard(p: PendingFill) {
    val c = StockBotTheme.colors
    AppCard(Modifier.semantics(mergeDescendants = true) {}) {
        SubText("Pending")
        Text(pendingText(p), Modifier.padding(vertical = 2.dp), color = c.text, style = StockBotType.BodyBold)
        SubText(p.note)
    }
}
