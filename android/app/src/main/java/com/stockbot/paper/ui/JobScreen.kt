package com.stockbot.paper.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.JobDay
import com.stockbot.paper.data.JobState
import com.stockbot.paper.data.JobStatus
import com.stockbot.paper.format.JobFormat
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotColors
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.FoilText
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroLabel
import com.stockbot.paper.ui.components.HeroStat
import com.stockbot.paper.ui.components.HeroStats
import com.stockbot.paper.ui.components.HeroText
import com.stockbot.paper.ui.components.Ico
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.SbCard
import com.stockbot.paper.ui.components.enter
import com.stockbot.paper.ui.components.mix

/** How many chips the strip shows: the last ten days. */
const val HISTORY_SLOTS = 10

/** The colour of a state. It is never the only signal: the word and the icon always come with it. */
fun stateColor(state: JobState, c: StockBotColors): Color = when (state) {
    JobState.DONE -> c.gain
    JobState.RUNNING -> c.accent
    JobState.RETRYING -> c.warn
    JobState.ALERT -> c.loss
    JobState.NO_FILE, JobState.WAITING, JobState.WEEKEND -> c.muted
}

/** The design's icon for each state: check, pulse, clock, triangle, and the pause ring for the three quiet states. */
fun stateIcon(state: JobState): Ico = when (state) {
    JobState.DONE -> Ico.CHECK
    JobState.RUNNING -> Ico.PULSE
    JobState.RETRYING -> Ico.CLOCK
    JobState.ALERT -> Ico.ALERT
    JobState.NO_FILE, JobState.WAITING, JobState.WEEKEND -> Ico.WAIT
}

/** The Job screen: one question, "did tonight's job run?". Read-only: there is no button that changes anything. */
@Composable
fun JobScreen(
    state: ScreenState<JobStatus>,
    env: ScreenEnv,
    onRetry: () -> Unit,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
) {
    ScreenHost(state, "Job", env, onRetry, refreshing, onRefresh) { s, _, stagger ->
        val c = StockBotTheme.colors
        val jc = stateColor(s.today.state, c)
        HeroCard(Modifier.enter(stagger)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StateDisc(s.today.state, jc)
                Column {
                    HeroLabel("Tonight's job")
                    FoilText(JobFormat.word(s.today.state), StockBotType.Hero.copy(fontSize = 34.sp), Modifier.padding(top = 10.dp))
                }
            }
            HeroText(s.today.message, Modifier.padding(top = 14.dp))
            HeroStats {
                HeroStat("Next attempt", JobFormat.nextAttempt(s.nextAttemptAt, s.service.running))
                HeroStat("Data as of", s.data.latestSealedDate?.let { RupeeFormat.date(it) } ?: "Not known")
            }
        }
        SbCard(Modifier.enter(stagger)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Last 10 days", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted)
                Chip("Expected ${RupeeFormat.date(s.data.expectedAsOf)}")
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat((HISTORY_SLOTS - s.history.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                s.history.takeLast(HISTORY_SLOTS).forEachIndexed { i, d -> HistoryCell(d, i, Modifier.weight(1f)) }
            }
        }
        SbCard(Modifier.enter(stagger)) {
            val rows = JobFormat.todayAttempts(s)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Today's attempts", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted)
                Chip(JobFormat.serviceLine(s.service))
            }
            if (rows.isEmpty()) {
                Text("No attempts yet today.", style = StockBotType.Small.copy(fontSize = 12.5.sp), color = c.muted, modifier = Modifier.padding(top = 8.dp))
            } else {
                rows.forEach { a ->
                    Column(Modifier.padding(top = 10.dp)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                        Spacer(Modifier.size(11.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(JobFormat.time(a.at), style = StockBotType.Number.copy(fontSize = 13.5.sp), color = c.text)
                            Text("exit ${a.exitCode}", style = StockBotType.Number.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium), color = c.text, modifier = Modifier.weight(1f))
                            Text(a.decision.label, style = StockBotType.Button.copy(fontSize = 13.5.sp), color = c.text)
                        }
                    }
                }
            }
        }
    }
}

/** The big round state badge with a slow pulse ring. */
@Composable
private fun StateDisc(state: JobState, color: Color) {
    val reduced = LocalReducedMotion.current
    val p = if (reduced) 0f else rememberInfiniteTransition(label = "pu").animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "pu").value
    Box(
        Modifier
            .size(66.dp)
            .drawBehind {
                val r = size.minDimension / 2f
                drawCircle(color.copy(alpha = 0.7f * (1f - p)), radius = r * (0.8f + 1.4f * p), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .border(2.dp, color, CircleShape)
            .semantics { contentDescription = JobFormat.description(state) },
        contentAlignment = Alignment.Center,
    ) { Icon(stateIcon(state), color, 30.dp) }
}

@Composable
private fun HistoryCell(d: JobDay, i: Int, modifier: Modifier) {
    val c = StockBotTheme.colors
    val color = stateColor(d.state, c)
    val reduced = LocalReducedMotion.current
    val pop = remember { Animatable(if (reduced) 1f else 0.4f) }
    LaunchedEffect(Unit) { if (!reduced) { kotlinx.coroutines.delay(i * 60L); pop.animateTo(1f, tween(500, easing = StockBotMotion.Spring)) } }
    Column(
        modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = pop.value.coerceIn(0f, 1f) }
            .clip(RoundedCornerShape(18.dp))
            .background(mix(color, 0.15f, Color.Transparent))
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = "${JobFormat.weekday(d.date)} ${JobFormat.dayOfMonth(d.date)}: ${JobFormat.description(d.state)}" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(stateIcon(d.state), color, 13.dp)
        Text(JobFormat.weekday(d.date).take(1), style = StockBotType.Small.copy(fontSize = 9.5.sp), color = c.muted)
        Text(JobFormat.dayOfMonth(d.date), style = StockBotType.NumberBold.copy(fontSize = 12.sp), color = c.text)
    }
}
