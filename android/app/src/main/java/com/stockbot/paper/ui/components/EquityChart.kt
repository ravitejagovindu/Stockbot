package com.stockbot.paper.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.EquityPoint
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.designText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** What the chart area says when there is no line to draw. */
const val CHART_EMPTY_TEXT = "The line moves after the first trade closes."

/**
 * The equity chart: the account as a solid accent line over a soft area, Nifty dashed, four faint grid lines.
 * Touch and slide to read any day; [onScrub] gets the index under the finger, and null (the latest day) 0.9 s after it lifts.
 * The lines draw themselves in each time the range changes.
 */
@Composable
fun EquityChart(
    points: List<EquityPoint>,
    description: String,
    onScrub: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = StockBotTheme.colors
    if (points.size < 2) {
        Box(modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            Text(CHART_EMPTY_TEXT, color = c.muted, style = designText(13f), textAlign = TextAlign.Center)
        }
        return
    }
    val reduced = StockBotTheme.reducedMotion
    val line = remember(points) { Animatable(if (reduced) 1f else 0f) }
    val area = remember(points) { Animatable(if (reduced) 1f else 0f) }
    val nifty = remember(points) { Animatable(if (reduced) 1f else 0f) }
    val end = remember(points) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(points, reduced) {
        if (reduced) {
            listOf(line, area, nifty, end).forEach { it.snapTo(1f) }
        } else {
            launch { line.animateTo(1f, tween(StockBotMotion.ChartDraw, easing = StockBotMotion.ChartEase)) }
            launch { area.animateTo(1f, tween(1200, 400, StockBotMotion.CssEase)) }
            launch { nifty.animateTo(1f, tween(800, 600, StockBotMotion.CssEase)) }
            launch { end.animateTo(1f, tween(400, 1300, StockBotMotion.CssEase)) }
        }
    }
    var scrub by remember(points) { mutableStateOf<Int?>(null) }
    val report by rememberUpdatedState(onScrub)
    val scope = rememberCoroutineScope()
    Canvas(
        modifier
            .fillMaxWidth()
            .height(170.dp)
            .semantics { contentDescription = description }
            .pointerInput(points) {
                var release: Job? = null
                fun show(x: Float) {
                    val i = (x.coerceIn(0f, size.width.toFloat()) / size.width * (points.size - 1)).roundToInt()
                    scrub = i
                    report(i)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    release?.cancel()
                    show(down.position.x)
                    // A sideways slide scrubs; an up or down slide is left to the scrolling screen.
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    if (drag != null) {
                        show(drag.position.x)
                        horizontalDrag(drag.id) { change ->
                            show(change.position.x)
                            change.consume()
                        }
                    }
                    release = scope.launch {
                        delay(900)
                        scrub = null
                        report(null)
                    }
                }
            },
    ) {
        val top = 12.dp.toPx()
        val bottom = 6.dp.toPx()
        val all = points.flatMap { listOf(it.accountPaise.toDouble(), it.niftyPaise.toDouble()) }
        var low = all.min()
        var high = all.max()
        val pad = ((high - low).takeIf { it > 0 } ?: (high * 0.01).coerceAtLeast(1.0)) * 0.14
        low -= pad
        high += pad
        val m = points.size
        fun x(i: Int) = size.width * i / (m - 1)
        fun y(v: Long) = (top + (size.height - top - bottom) * (1 - (v - low) / (high - low))).toFloat()
        fun path(pick: (EquityPoint) -> Long) = Path().apply {
            points.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(pick(p))) else lineTo(x(i), y(pick(p))) }
        }

        val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx()))
        for (k in 0..3) {
            val gy = top + (size.height - top - bottom) * k / 3
            drawLine(c.line, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx(), pathEffect = dash)
        }
        clipRect {
            val account = path { it.accountPaise }
            val fill = Path().apply {
                addPath(account)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                fill,
                Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.38f), c.accent.copy(alpha = 0f)), startY = points.minOf { y(it.accountPaise) }, endY = size.height),
                alpha = area.value.coerceIn(0f, 1f),
            )
            drawPath(
                path { it.niftyPaise }, c.muted, alpha = nifty.value.coerceIn(0f, 1f),
                style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))),
            )
            val drawn = if (line.value >= 1f) account else Path().also { part ->
                val measure = PathMeasure()
                measure.setPath(account, false)
                measure.getSegment(0f, measure.length * line.value.coerceAtLeast(0f), part, true)
            }
            drawPath(drawn, c.accent, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val at = scrub?.coerceIn(0, m - 1)
            if (at != null) {
                val p = points[at]
                drawLine(
                    c.muted, Offset(x(at), 0f), Offset(x(at), size.height), strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
                )
                drawCircle(c.card, 5.dp.toPx(), Offset(x(at), y(p.niftyPaise)))
                drawCircle(c.muted, 3.dp.toPx(), Offset(x(at), y(p.niftyPaise)))
                drawCircle(c.card, 7.5.dp.toPx(), Offset(x(at), y(p.accountPaise)))
                drawCircle(c.accent, 4.5.dp.toPx(), Offset(x(at), y(p.accountPaise)))
            } else {
                val last = Offset(x(m - 1), y(points.last().accountPaise))
                drawCircle(c.card, 6.5.dp.toPx(), last, alpha = end.value.coerceIn(0f, 1f))
                drawCircle(c.accent, 3.5.dp.toPx(), last, alpha = end.value.coerceIn(0f, 1f))
            }
        }
    }
}
