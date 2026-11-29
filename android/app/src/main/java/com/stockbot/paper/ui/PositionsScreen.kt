package com.stockbot.paper.ui

import com.stockbot.paper.ui.components.lineBox
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.Position
import com.stockbot.paper.data.PositionsState
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.AllocationBar
import com.stockbot.paper.ui.components.CardDeck
import com.stockbot.paper.ui.components.EmptyState
import com.stockbot.paper.ui.components.Figure
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.PriceMeter
import com.stockbot.paper.ui.components.TicketCard
import com.stockbot.paper.ui.components.allocationAlpha
import com.stockbot.paper.ui.components.foil
import com.stockbot.paper.ui.components.rememberCountUp
import com.stockbot.paper.ui.components.tone

const val CORPORATE_ACTION_CHIP = "Corporate action"

@Composable
fun PositionsScreen(state: ScreenState<PositionsState>, controls: ScreenControls, onOpen: (Detail) -> Unit) {
    ScreenHost(state, Tab.POSITIONS.title, controls) { data, isEmpty ->
        item("hero") { OpenHero(data) }
        if (isEmpty) {
            item("nothing") { EmptyState("Nothing open yet", "Positions appear here after a signal day fills.") }
        } else {
            item("deck") { PositionDeck(data.positions) { onOpen(Detail.Held(it)) } }
        }
    }
}

/** The open profit and loss, what the equity is made of, and the cash. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenHero(data: PositionsState) {
    val c = StockBotTheme.colors
    val total = data.positions.sumOf { it.unrealisedPnlPaise }
    val equity = DesignFormat.equity(data.cashPaise, data.positions)
    fun share(paise: Long) = if (equity <= 0L) 0f else (paise.toDouble() / equity).toFloat().coerceAtLeast(0f)
    HeroCard {
        Text("OPEN PROFIT AND LOSS", color = c.heroInk2, style = designText(12f, spacing = 0.06f))
        if (data.positions.isEmpty()) {
            Text(
                "Nothing open yet",
                Modifier.padding(top = 10.dp, bottom = 6.dp),
                color = c.heroInk,
                style = designText(34f, FontWeight.Bold, Unbounded, spacing = -0.025f, lineHeight = 1.05f),
            )
        } else {
            val counted = rememberCountUp(total.toDouble())
            val description = "Open profit and loss ${DesignFormat.signedRupees(total)}"
            Text(
                DesignFormat.signedRupees(if (counted == total.toDouble()) total else counted.toLong()),
                Modifier.padding(top = 10.dp, bottom = 6.dp).lineBox(34f, 1.05f).foil().clearAndSetSemantics { contentDescription = description },
                color = Color.White,
                style = designText(34f, FontWeight.Bold, spacing = -0.025f, lineHeight = 1.05f, tabular = true),
                maxLines = 1,
            )
        }
        AllocationBar(data.positions.map { share(DesignFormat.valueNow(it)) }, share(data.cashPaise))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            data.positions.forEachIndexed { i, p -> LegendDot(p.symbol, c.accent.copy(alpha = allocationAlpha(i))) }
            LegendDot("Cash ${DesignFormat.rupees(data.cashPaise)}", Color(0x66FFFFFF))
        }
    }
}

@Composable
private fun LegendDot(text: String, color: Color) {
    val c = StockBotTheme.colors
    Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(end = 6.dp).size(8.dp).clip(CircleShape).background(color))
        Text(text, color = c.heroInk2, style = designText(12f))
    }
}

@Composable
private fun PositionDeck(positions: List<Position>, onOpen: (String) -> Unit) {
    CardDeck(
        keys = positions.map { it.symbol },
        height = 318.dp,
        onOpen = { onOpen(positions[it].symbol) },
        describe = { i ->
            val p = positions[i]
            "Position ${i + 1} of ${positions.size}: ${p.symbol}, ${p.shares} shares since ${DesignFormat.day(p.entryDate)}, " +
                "unrealised ${DesignFormat.signedRupees(p.unrealisedPnlPaise)}, stop ${DesignFormat.price(p.stopPaise)}, " +
                "last close ${DesignFormat.price(p.lastClosePaise)}" + if (p.corporateActionFlag) ". $CORPORATE_ACTION_TEXT" else ""
        },
        openLabel = "open details",
    ) { i -> PositionCard(positions[i], i, positions.size) }
}

@Composable
private fun PositionCard(p: Position, index: Int, count: Int) {
    val c = StockBotTheme.colors
    val up = p.unrealisedPnlPaise >= 0
    TicketCard(
        top = {
            Column {
                CardHeader(p.symbol, if (p.corporateActionFlag) CORPORATE_ACTION_CHIP else "Since ${DesignFormat.day(p.entryDate)}", index, count)
                ResultRow(
                    DesignFormat.signedRupees(p.unrealisedPnlPaise),
                    c.tone(p.unrealisedPnlPaise).orText(c.text),
                    RupeeFormat.percent(DesignFormat.changePct(p)),
                    up,
                )
                PriceMeter(p.stopPaise, p.entryPricePaise, p.lastClosePaise)
            }
        },
        stub = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StubFigure("Shares", p.shares.toString(), 20f)
                StubFigure("Entry", DesignFormat.price(p.entryPricePaise), 20f)
                StubFigure("Value now", DesignFormat.rupees(DesignFormat.valueNow(p)), 20f)
            }
        },
    )
}

/** The large figure of a position or trade ticket with its pill. */
@Composable
fun ResultRow(figure: String, color: Color, pill: String, up: Boolean) {
    val c = StockBotTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Figure(figure, 44f, Modifier.lineBox(44f, 1f), color = color, spacing = -0.02f)
        Text(
            pill,
            Modifier.clip(CircleShape).background(if (up) c.accent else c.chip).padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (up) c.accentInk else c.text,
            style = designText(12.5f, FontWeight.SemiBold, tabular = true),
        )
    }
}

/** An unspecified tone (zero) falls back to [text]. */
fun Color.orText(text: Color): Color = if (this == Color.Unspecified) text else this
