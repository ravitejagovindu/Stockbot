package com.stockbot.paper.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.AccountSnapshot
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotColors
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.DrawdownGauge
import com.stockbot.paper.ui.components.EquityChartBlock
import com.stockbot.paper.ui.components.FoilText
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroLabel
import com.stockbot.paper.ui.components.HeroPill
import com.stockbot.paper.ui.components.HeroStat
import com.stockbot.paper.ui.components.HeroStats
import com.stockbot.paper.ui.components.Milestones
import com.stockbot.paper.ui.components.SbCard
import com.stockbot.paper.ui.components.countUp
import com.stockbot.paper.ui.components.enter
import kotlin.math.max
import kotlin.math.roundToLong

/** The drawdown gauge turns to the warning colour at this share of the review mark. */
const val DRAWDOWN_WARNING_FRACTION = 0.75f

/** Share of the drawdown review mark used, 0 to 1 (can exceed 1 past the mark). */
fun drawdownFraction(nowPct: Double, markPct: Double): Float = if (markPct <= 0.0) 0f else (nowPct / markPct).toFloat()

/** Gauge colour: gold normally, warning near the mark, loss at or past it. */
fun drawdownColor(fraction: Float, c: StockBotColors): Color = when {
    fraction >= 1f -> c.loss
    fraction >= DRAWDOWN_WARNING_FRACTION -> c.warn
    else -> c.accent
}

@Composable
fun AccountScreen(
    state: ScreenState<AccountSnapshot>,
    env: ScreenEnv,
    onRetry: () -> Unit,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
) {
    ScreenHost(state, "Account", env, onRetry, refreshing, onRefresh) { data, _, stagger ->
        val c = StockBotTheme.colors
        val s = data.summary
        val m = data.marks
        HeroCard(Modifier.enter(stagger)) {
            HeroLabel("Equity")
            FoilText(RupeeFormat.format(countUp(s.equityPaise.toDouble()).roundToLong()), StockBotType.Hero, Modifier.padding(top = 10.dp, bottom = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroPill("${RupeeFormat.percent(s.returnPct)} since ${RupeeFormat.date(s.startDate)}", up = s.returnPct > 0)
                HeroPill("Nifty ${RupeeFormat.percent(s.niftyReturnPct, signed = false)}")
            }
            HeroStats {
                HeroStat("Cash", RupeeFormat.format(s.cashPaise))
                HeroStat("Started with", RupeeFormat.format(s.startingCapitalPaise))
            }
        }
        SbCard(Modifier.enter(stagger)) {
            val flat = s.closedTrades == 0 && data.curve.map { it.accountPaise }.distinct().size <= 1
            EquityChartBlock(data.curve, s.startingCapitalPaise, emptyNote = flat)
        }
        val fr = drawdownFraction(s.drawdownNowPct, m.drawdownReviewPct)
        val fw = drawdownFraction(s.drawdownWorstPct, m.drawdownReviewPct)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).enter(stagger), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SbCard(Modifier.weight(1f).fillMaxHeight()) {
                Text("Drawdown", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                DrawdownGauge(fr, fw, color = drawdownColor(fr, c))
                Text(RupeeFormat.percent(s.drawdownNowPct, signed = false), style = StockBotType.Figure.copy(fontSize = 22.sp), color = c.text, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text("now · worst ${RupeeFormat.percent(s.drawdownWorstPct, signed = false)}", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("0", style = StockBotType.Small.copy(fontSize = 11.sp), color = c.muted)
                    Text(RupeeFormat.percent(m.drawdownReviewPct, signed = false).replace(".0%", "%"), style = StockBotType.Small.copy(fontSize = 11.sp), color = c.muted)
                }
            }
            SbCard(Modifier.weight(1f).fillMaxHeight()) {
                Text("Return vs Nifty", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                val mx = max(max(s.returnPct, s.niftyReturnPct), 0.1)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
                    VsRow("You", (s.returnPct / mx).toFloat(), RupeeFormat.percent(s.returnPct, signed = false), accent = true)
                    VsRow("Nifty", (s.niftyReturnPct / mx).toFloat(), RupeeFormat.percent(s.niftyReturnPct, signed = false), accent = false)
                }
            }
        }
        SbCard(Modifier.enter(stagger)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("First verdict at ${m.closedTradesTarget} closed trades", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                    Text("${s.closedTrades} of ${m.closedTradesTarget}", style = StockBotType.Figure, color = c.text, modifier = Modifier.padding(top = 4.dp))
                }
                Chip("${(m.closedTradesTarget - s.closedTrades).coerceAtLeast(0)} to go")
            }
            Milestones(s.closedTrades, m.closedTradesTarget)
        }
        Row(Modifier.fillMaxWidth().padding(6.dp).enter(stagger), horizontalArrangement = Arrangement.Center) {
            Text("Verdict: ", style = StockBotType.Small.copy(fontSize = 13.sp), color = c.muted)
            Text(m.verdict, style = StockBotType.Small.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold), color = c.text)
        }
    }
}

@Composable
private fun VsRow(label: String, fraction: Float, value: String, accent: Boolean) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val target = fraction.coerceIn(0f, 1f)
    val p = remember { Animatable(if (reduced) target else 0f) }
    LaunchedEffect(target) { if (reduced) p.snapTo(target) else p.animateTo(target, tween(1300, easing = StockBotMotion.Ease)) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = StockBotType.Small.copy(fontSize = 12.5.sp), color = c.text, modifier = Modifier.width(40.dp))
        Box(Modifier.weight(1f).height(12.dp).clip(CircleShape).background(c.chip)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(p.value).clip(CircleShape).background(if (accent) c.accent else c.muted))
        }
        Text(value, style = StockBotType.NumberBold.copy(fontSize = 12.5.sp), color = c.text, modifier = Modifier.width(44.dp), textAlign = TextAlign.End)
    }
}
