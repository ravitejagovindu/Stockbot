package com.stockbot.paper.ui

import com.stockbot.paper.ui.components.lineBox
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.AccountSnapshot
import com.stockbot.paper.data.AccountSummary
import com.stockbot.paper.data.ReviewMarks
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotSpace
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.ThemeTokens
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.AppCard
import com.stockbot.paper.ui.components.CHART_EMPTY_TEXT
import com.stockbot.paper.ui.components.CentredNote
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.EquityChart
import com.stockbot.paper.ui.components.Figure
import com.stockbot.paper.ui.components.Gauge
import com.stockbot.paper.ui.components.GrowBar
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroPill
import com.stockbot.paper.ui.components.HeroStats
import com.stockbot.paper.ui.components.Milestones
import com.stockbot.paper.ui.components.Pills
import com.stockbot.paper.ui.components.SmallText
import com.stockbot.paper.ui.components.foil
import com.stockbot.paper.ui.components.rememberCountUp

/** The drawdown gauge turns to the warning colour at this share of the review mark. */
const val DRAWDOWN_WARNING_FRACTION = 0.75f

/** Share of the drawdown review mark used, 0 to 1 (can exceed 1 past the mark). */
fun drawdownFraction(nowPct: Double, markPct: Double): Float = if (markPct <= 0.0) 0f else (nowPct / markPct).toFloat()

/** Gauge colour: the accent, warning near the mark, loss at or past it. */
fun drawdownColor(fraction: Float, t: ThemeTokens): Color = when {
    fraction >= 1f -> t.loss
    fraction >= DRAWDOWN_WARNING_FRACTION -> t.warning
    else -> t.accent
}

/** The chart's two ranges: the last 22 trading days, or everything. */
enum class ChartRange(val label: String) { MONTH("1M"), ALL("All") }

const val MONTH_POINTS = 22

@Composable
fun AccountScreen(state: ScreenState<AccountSnapshot>, controls: ScreenControls, range: ChartRange, onRange: (ChartRange) -> Unit) {
    ScreenHost(state, Tab.ACCOUNT.title, controls) { data, _ ->
        val s = data.summary
        item("equity") { EquityHero(s) }
        item("curve") { CurveCard(data, range, onRange) }
        item("pair") { DrawdownAndReturn(s, data.marks) }
        item("miles") { MilestoneCard(s, data.marks) }
        item("verdict") { CentredNote("Verdict: ", strong = data.marks.verdict) }
    }
}

@Composable
private fun EquityHero(s: AccountSummary) {
    val c = StockBotTheme.colors
    val equity = rememberCountUp(s.equityPaise.toDouble())
    val ret = rememberCountUp(s.returnPct)
    val description = "Equity ${DesignFormat.rupees(s.equityPaise)}"
    HeroCard {
        Text("EQUITY", color = c.heroInk2, style = designText(12f, spacing = 0.06f))
        Text(
            DesignFormat.rupees(if (equity == s.equityPaise.toDouble()) s.equityPaise else equity.toLong()),
            Modifier.padding(top = 10.dp, bottom = 6.dp).lineBox(46f, 1.05f).foil().clearAndSetSemantics { contentDescription = description },
            color = Color.White,
            style = StockBotType.Hero,
            maxLines = 1,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroPill("${RupeeFormat.percent(ret)} since ${DesignFormat.day(s.startDate)}", up = s.returnPct > 0)
            HeroPill("Nifty ${RupeeFormat.percent(s.niftyReturnPct)}")
        }
        HeroStats(listOf("Cash" to DesignFormat.rupees(s.cashPaise), "Started with" to DesignFormat.rupees(s.startingCapitalPaise)))
    }
}

@Composable
private fun Legend() {
    val c = StockBotTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.width(16.dp).height(3.dp).clip(CircleShape).background(c.accent))
            SmallText("Account")
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.width(16.dp).height(2.dp).drawBehind {
                    drawLine(
                        c.muted, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                    )
                },
            )
            SmallText("Nifty")
        }
    }
}

@Composable
private fun CurveCard(data: AccountSnapshot, range: ChartRange, onRange: (ChartRange) -> Unit) {
    val c = StockBotTheme.colors
    val curve = remember(data.curve, range) { if (range == ChartRange.MONTH) data.curve.takeLast(MONTH_POINTS) else data.curve }
    val drawn = curve.size >= 2
    var scrubbed by remember(curve) { mutableStateOf<Int?>(null) }
    val index = scrubbed?.coerceIn(0, curve.lastIndex.coerceAtLeast(0)) ?: curve.lastIndex
    val point = curve.getOrNull(index)
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Legend()
            Pills(ChartRange.entries.map { it to it.label }, range, onRange)
        }
        if (drawn && point != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    SmallText((if (index == curve.lastIndex) "Latest, " else "") + DesignFormat.day(point.date))
                    Figure(DesignFormat.rupees(point.accountPaise), 21f)
                }
                Column(horizontalAlignment = Alignment.End) {
                    SmallText("Nifty")
                    Figure(DesignFormat.rupees(point.niftyPaise), 21f)
                }
            }
        }
        EquityChart(
            curve,
            description = "Equity curve of the account against Nifty",
            onScrub = { scrubbed = it },
            modifier = Modifier.padding(top = 6.dp),
        )
        if (drawn && point != null) {
            val points = DesignFormat.pointsVsNifty(point, data.summary)
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(DesignFormat.day(curve.first().date), color = c.muted, style = designText(11.5f, tabular = true))
                Text(
                    DesignFormat.pointsText(points),
                    Modifier.weight(1f),
                    color = if (points >= 0) c.gain else c.loss,
                    style = designText(12.5f, FontWeight.Bold, tabular = true),
                    textAlign = TextAlign.Center,
                )
                Text(DesignFormat.day(curve.last().date), color = c.muted, style = designText(11.5f, tabular = true))
            }
            // A line that has not moved yet says why.
            if (data.summary.closedTrades == 0 && data.curve.map { it.accountPaise }.distinct().size <= 1) {
                Text(CHART_EMPTY_TEXT, Modifier.fillMaxWidth().padding(top = 8.dp), color = c.muted, style = designText(13f), textAlign = TextAlign.Center)
            }
        }
    }
}

/** Moves a block up into the empty lower half of the dial above it. */
private fun Modifier.pullUp(by: Dp): Modifier = layout { measurable, constraints ->
    // Measured at its natural height: the room it gives back must not squeeze its own lines.
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val shift = by.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}

@Composable
private fun DrawdownAndReturn(s: AccountSummary, marks: ReviewMarks) {
    val c = StockBotTheme.colors
    val fraction = drawdownFraction(s.drawdownNowPct, marks.drawdownReviewPct)
    val worst = drawdownFraction(s.drawdownWorstPct, marks.drawdownReviewPct)
    val now = RupeeFormat.percent(s.drawdownNowPct, signed = false)
    val worstText = RupeeFormat.percent(s.drawdownWorstPct, signed = false)
    val review = RupeeFormat.wholeOrOneDecimal(marks.drawdownReviewPct) + "%"
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(StockBotSpace.Gap)) {
        AppCard(
            Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics {
                contentDescription = "Drawdown now $now, worst $worstText, review at $review"
            },
        ) {
            SmallText("Drawdown")
            Gauge(fraction, worst, drawdownColor(fraction, c), Modifier.padding(top = 6.dp))
            Column(Modifier.fillMaxWidth().pullUp(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Figure(now, 22f, Modifier.lineBox(22f, 1.1f))
                SmallText("now · worst $worstText", textAlign = TextAlign.Center)
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0", color = c.muted, style = designText(11f))
                Text(review, color = c.muted, style = designText(11f))
            }
        }
        AppCard(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
                SmallText("Return vs Nifty")
                val most = maxOf(s.returnPct, s.niftyReturnPct, 0.1)
                ReturnRow("You", s.returnPct, (s.returnPct / most).toFloat(), c.accent)
                ReturnRow("Nifty", s.niftyReturnPct, (s.niftyReturnPct / most).toFloat(), c.muted)
            }
        }
    }
}

@Composable
private fun ReturnRow(label: String, value: Double, share: Float, color: Color) {
    val c = StockBotTheme.colors
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, Modifier.width(40.dp), color = c.text, style = designText(12.5f), maxLines = 1)
        GrowBar(share, 12.dp, SolidColor(color), c.chip, 1300, Modifier.weight(1f))
        Text(
            RupeeFormat.percent(value),
            Modifier.defaultMinSize(minWidth = 44.dp),
            color = c.text,
            style = designText(12.5f, FontWeight.Bold, tabular = true),
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun MilestoneCard(s: AccountSummary, marks: ReviewMarks) {
    val target = marks.closedTradesTarget
    val toGo = (target - s.closedTrades).coerceAtLeast(0)
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                SmallText("First verdict at $target closed trades")
                Figure("${s.closedTrades} of $target", 26f, Modifier.padding(top = 4.dp))
            }
            Chip("$toGo to go")
        }
        Milestones(s.closedTrades, target, DesignFormat.milestones(target))
    }
}
