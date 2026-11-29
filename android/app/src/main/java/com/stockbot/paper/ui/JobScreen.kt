package com.stockbot.paper.ui

import com.stockbot.paper.ui.components.lineBox
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.JobAttempt
import com.stockbot.paper.data.JobDay
import com.stockbot.paper.data.JobState
import com.stockbot.paper.data.JobStatus
import com.stockbot.paper.format.JobFormat
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.ThemeTokens
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.AppCard
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.HeroStats
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.LabelText
import com.stockbot.paper.ui.components.StockIcon
import com.stockbot.paper.ui.components.SubText
import com.stockbot.paper.ui.components.foil

/** How many chips the strip shows: the last ten days. */
const val HISTORY_SLOTS = 10

/** The colour of a state. It is never the only signal: the word and the icon always come with it. */
fun stateColor(state: JobState, t: ThemeTokens): Color = when (state) {
    JobState.DONE -> t.gain
    JobState.RUNNING -> t.accent
    JobState.RETRYING -> t.warning
    JobState.ALERT -> t.loss
    JobState.NO_FILE, JobState.WAITING, JobState.WEEKEND -> t.muted
}

/** The icon of a state. */
fun stateIcon(state: JobState): StockIcon = when (state) {
    JobState.DONE -> StockIcon.CHECK
    JobState.RUNNING -> StockIcon.PULSE
    JobState.RETRYING -> StockIcon.CLOCK
    JobState.ALERT -> StockIcon.ALERT
    JobState.NO_FILE, JobState.WAITING, JobState.WEEKEND -> StockIcon.WAIT
}

/** The Job screen: one question, "did tonight's job run?". Read-only: there is no button that changes anything. */
@Composable
fun JobScreen(state: ScreenState<JobStatus>, controls: ScreenControls) {
    ScreenHost(state, Tab.JOB.title, controls, headDate = { it.today.date }) { data, _ ->
        item("status") { StatusHero(data) }
        item("history") { HistoryCard(data) }
        item("attempts") { AttemptsCard(data) }
    }
}

@Composable
private fun StatusHero(s: JobStatus) {
    val c = StockBotTheme.colors
    val state = s.today.state
    // The design tints the hero's figures green for a finished day and red for an alert.
    val sectionColor = if (state == JobState.DONE || state == JobState.ALERT) stateColor(state, c) else c.heroInk
    val iconColor = if (state == JobState.DONE || state == JobState.RETRYING || state == JobState.ALERT) stateColor(state, c) else c.heroInk
    HeroCard {
        Row(
            Modifier.clearAndSetSemantics { contentDescription = "Tonight’s job. " + JobFormat.description(state) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(66.dp).clip(CircleShape).background(Color(0x1AFFFFFF)), contentAlignment = Alignment.Center) {
                Icon(stateIcon(state), iconColor, size = 30.dp)
            }
            Column {
                Text("TONIGHT’S JOB", color = c.heroInk2, style = designText(12f, spacing = 0.06f))
                Text(
                    JobFormat.word(state),
                    Modifier.padding(top = 10.dp, bottom = 6.dp).lineBox(46f, 1.05f).foil(),
                    color = Color.White,
                    style = designText(34f, FontWeight.Bold, spacing = -0.034f),
                    maxLines = 1,
                )
            }
        }
        Text(s.today.message, Modifier.padding(top = 14.dp), color = c.heroInk2, style = StockBotType.Body)
        HeroStats(
            listOf(
                "Next attempt" to JobFormat.nextAttempt(s.nextAttemptAt, s.service.running),
                "Data as of" to (s.data.latestSealedDate?.let { RupeeFormat.date(it) } ?: "Not known"),
            ),
            valueColor = sectionColor,
        )
    }
}

@Composable
private fun HistoryCard(s: JobStatus) {
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            LabelText("Last 10 days")
            Chip("Expected ${RupeeFormat.date(s.data.expectedAsOf)}")
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat((HISTORY_SLOTS - s.history.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            s.history.takeLast(HISTORY_SLOTS).forEachIndexed { i, d -> HistoryChip(d, i, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun HistoryChip(d: JobDay, index: Int, modifier: Modifier) {
    val c = StockBotTheme.colors
    val color = stateColor(d.state, c)
    val reduced = StockBotTheme.reducedMotion
    val pop = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduced) pop.snapTo(1f) else pop.animateTo(1f, tween(500, index * 60, StockBotMotion.Spring))
    }
    val description = "${JobFormat.weekday(d.date)} ${JobFormat.dayOfMonth(d.date)}: ${JobFormat.description(d.state)}"
    Column(
        modifier
            .graphicsLayer {
                // A pop: from 40% up past full size and back.
                val p = pop.value
                val scale = if (p < 0.6f) 0.4f + p / 0.6f * 0.8f else 1.2f - (p - 0.6f) / 0.4f * 0.2f
                scaleX = scale
                scaleY = scale
            }
            .clip(StockBotShapes.Tile)
            .background(color.copy(alpha = 0.15f))
            .padding(vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(stateIcon(d.state), color, size = 13.dp)
        Text(JobFormat.weekday(d.date).take(1), color = c.muted, style = designText(9.5f))
        Text(
            JobFormat.dayOfMonth(d.date),
            color = if (d.state == JobState.DONE || d.state == JobState.ALERT) color else c.text,
            style = designText(12f, FontWeight.Bold, tabular = true),
            maxLines = 1,
        )
    }
}

@Composable
private fun AttemptsCard(s: JobStatus) {
    val rows = JobFormat.todayAttempts(s)
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            LabelText("Today’s attempts")
            Chip(JobFormat.serviceLine(s.service))
        }
        if (rows.isEmpty()) {
            SubText("No attempts yet.", Modifier.padding(top = 8.dp))
        } else {
            rows.forEach { AttemptRow(it) }
        }
    }
}

@Composable
private fun AttemptRow(a: JobAttempt) {
    val c = StockBotTheme.colors
    val style = designText(13.5f, tabular = true)
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .padding(top = 12.dp, bottom = 2.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(JobFormat.time(a.at), color = c.text, style = style)
        Text("exit ${a.exitCode}", color = c.text, style = style)
        Spacer(Modifier.weight(1f))
        Text(a.decision.label, color = c.text, style = designText(13.5f, FontWeight.Bold))
    }
}
