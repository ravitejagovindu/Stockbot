package com.stockbot.paper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.BlockReason
import com.stockbot.paper.data.PendingFill
import com.stockbot.paper.data.Side
import com.stockbot.paper.data.Ticket
import com.stockbot.paper.data.TodayState
import com.stockbot.paper.format.DesignFormat
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.DeckSection
import com.stockbot.paper.ui.components.EmptyState
import com.stockbot.paper.ui.components.FoilText
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroLabel
import com.stockbot.paper.ui.components.HeroStat
import com.stockbot.paper.ui.components.HeroStats
import com.stockbot.paper.ui.components.HeroText
import com.stockbot.paper.ui.components.Ico
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.LiveLabel
import com.stockbot.paper.ui.components.MiniRiskBar
import com.stockbot.paper.ui.components.Monogram
import com.stockbot.paper.ui.components.RiskReward
import com.stockbot.paper.ui.components.RiskRewardBar
import com.stockbot.paper.ui.components.SbCard
import com.stockbot.paper.ui.components.SlideToReveal
import com.stockbot.paper.ui.components.StubCol
import com.stockbot.paper.ui.components.TicketFrame
import com.stockbot.paper.ui.components.TicketRow
import com.stockbot.paper.ui.components.countUp
import com.stockbot.paper.ui.components.enter
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    state: ScreenState<TodayState>,
    env: ScreenEnv,
    onRetry: () -> Unit,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
) {
    ScreenHost(state, "Today", env, onRetry, refreshing, onRefresh) { data, _, stagger ->
        val c = StockBotTheme.colors
        if (data.isSignalDay && data.tickets.isNotEmpty()) {
            val n = data.tickets.size
            val total = data.tickets.sumOf { it.riskPaise }
            val unlocked = env.decks.unlocked.value
            SignalHero(data, n, total, unlocked, Modifier.enter(stagger))
            if (!unlocked) {
                SlideToReveal({ env.decks.unlocked.value = true }, Modifier.enter(stagger))
                Text(
                    "Your picks are sealed until you open them. Nothing here is an order.",
                    style = StockBotType.Small, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().enter(stagger),
                )
            } else {
                val tickets = data.tickets
                DeckSection(
                    state = env.decks.today, count = tickets.size, label = "Today's picks", listTitle = "$n today's picks",
                    nextIsLeft = env.nextIsLeft, hint = env.hint, stageHeight = 268.dp,
                    onOpen = { env.openSheet(SheetRequest.Ticket(tickets[it].symbol)) },
                    modifier = Modifier.enter(stagger),
                    card = { SuggestionCard(tickets[it]) },
                    row = { i, current, click -> SuggestionRow(tickets[i], current, click) },
                )
                val sectorBlocked = data.blocked.count { it.reason == BlockReason.SECTOR_CAP }
                Row(Modifier.fillMaxWidth().enter(stagger), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SbCard(Modifier.weight(1f)) {
                        Text("Total at risk", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                        Text(RupeeFormat.format(total), style = StockBotType.Figure, color = c.text, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
                    }
                    if (sectorBlocked > 0) {
                        SbCard(Modifier.weight(1f), onClick = { env.openSheet(SheetRequest.Blocked) }, onClickLabel = "Show blocked ideas") {
                            Text("Blocked by sector cap", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                                Text(sectorBlocked.toString(), style = StockBotType.Figure, color = c.text, modifier = Modifier.padding(top = 4.dp))
                                Icon(Ico.CHEV, c.accent, 20.dp)
                            }
                        }
                    } else Box(Modifier.weight(1f))
                }
            }
        } else {
            QuietHero(data, Modifier.enter(stagger))
            if (data.pendingFills.isNotEmpty()) {
                SectionHead("Pending", "Fill at tomorrow's open", Modifier.enter(stagger))
                data.pendingFills.forEach { PendingCard(it, Modifier.enter(stagger)) }
            } else {
                EmptyState("Nothing waiting", "Orders show here after a signal day.", Modifier.enter(stagger))
            }
        }
    }
}

@Composable
private fun SignalHero(data: TodayState, n: Int, total: Long, unlocked: Boolean, modifier: Modifier) {
    val risk = RupeeFormat.wholeOrOneDecimal(data.riskPerTradePct)
    HeroCard(modifier) {
        LiveLabel("Signal day · ${DesignFormat.weekdayDate(data.dataAsOf)}")
        Row(Modifier.padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
            FoilText(countUp(n.toDouble()).roundToInt().toString(), StockBotType.Hero)
            Text(
                " " + if (unlocked) (if (n == 1) "suggestion" else "suggestions") else "picks are ready",
                style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
                color = StockBotTheme.colors.heroInk, modifier = Modifier.padding(bottom = 7.dp),
            )
        }
        HeroText("Buy at tomorrow's open. Risk $risk% each.")
        HeroStats {
            HeroStat("Total at risk", RupeeFormat.format(total))
            HeroStat("Fills", "Tomorrow, 9:15")
        }
    }
}

@Composable
private fun QuietHero(data: TodayState, modifier: Modifier) {
    HeroCard(modifier) {
        LiveLabel(DesignFormat.weekdayDate(data.dataAsOf), quiet = true)
        Text(
            "No signal today",
            style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, letterSpacing = (-0.85).sp),
            color = StockBotTheme.colors.heroInk, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
        )
        HeroText("Next signal: ${data.nextSignalRule}.")
        HeroStats {
            // The next signal's date and the days to go are not in /v1/today (only the rule text is): see "Needs data" in the stage 6 report.
            HeroStat("Next signal", "—")
            HeroStat("Days to go", "—")
        }
    }
}

/** The ticket on the deck: monogram, symbol, sector, the risk and reward bar, and the stub (shares, if stopped, at +2R). */
@Composable
private fun SuggestionCard(t: Ticket) {
    val c = StockBotTheme.colors
    TicketFrame(
        top = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Monogram(t.symbol)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(t.symbol, style = StockBotType.Symbol, color = c.text, maxLines = 1)
                    t.sector?.let { Chip(it) }
                }
            }
            RiskRewardBar(t.entryReferencePaise, t.stopPaise)
        },
        stub = {
            StubCol("Shares", t.shares.toString(), c.text)
            StubCol("If stopped", RupeeFormat.format(RiskReward.ifStoppedPaise(t.riskPaise)), c.loss)
            StubCol("At +2R", RupeeFormat.format(RiskReward.atRPaise(t.riskPaise, 2), signed = true), c.gain, align = Alignment.End)
        },
    )
}

@Composable
private fun SuggestionRow(t: Ticket, current: Boolean, onClick: () -> Unit) {
    val c = StockBotTheme.colors
    TicketRow(
        symbol = t.symbol, barColor = c.accent, current = current, wide = true, onClick = onClick,
        description = "${t.symbol}. If stopped ${RupeeFormat.format(RiskReward.ifStoppedPaise(t.riskPaise))}, at plus 2R ${RupeeFormat.format(RiskReward.atRPaise(t.riskPaise, 2), signed = true)}",
        middle = {
            Text(t.symbol, style = StockBotType.Symbol.copy(fontSize = 14.5.sp), color = c.text, maxLines = 1)
            t.sector?.let { Chip(it) }
            MiniRiskBar(Modifier.widthIn(max = 150.dp))
        },
        stub = {
            PriceLine(RupeeFormat.format(RiskReward.atRPaise(t.riskPaise, 2), signed = true), c.gain, "2R")
            PriceLine(RupeeFormat.format(RiskReward.ifStoppedPaise(t.riskPaise)), c.loss, "stop")
        },
    )
}

@Composable
private fun PriceLine(value: String, color: androidx.compose.ui.graphics.Color, unit: String) {
    val c = StockBotTheme.colors
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(value, style = StockBotType.NumberBold.copy(fontSize = 16.sp), color = color, maxLines = 1)
        Text(unit, style = StockBotType.Label.copy(fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.sp), color = c.muted, modifier = Modifier.size(width = 26.dp, height = 14.dp))
    }
}

@Composable
private fun PendingCard(p: PendingFill, modifier: Modifier) {
    val c = StockBotTheme.colors
    val verb = when (p.side) {
        Side.BUY -> "Buy"
        Side.SELL -> "Sell"
        Side.OTHER -> "Order for"
    }
    SbCard(modifier) {
        Text("Pending", style = StockBotType.Small.copy(fontSize = 12.5.sp), color = c.muted)
        Text("$verb ${p.shares} ${p.symbol} at tomorrow's open", style = StockBotType.Button.copy(fontSize = 15.sp), color = c.text, modifier = Modifier.padding(vertical = 2.dp))
        Text(p.note, style = StockBotType.Small.copy(fontSize = 12.5.sp), color = c.muted)
    }
}
