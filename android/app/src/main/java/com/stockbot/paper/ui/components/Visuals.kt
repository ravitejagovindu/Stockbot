package com.stockbot.paper.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.EquityPoint
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// ------------------------------------------------------------------------------------------------------------------ risk and reward (pure arithmetic)

/**
 * Reference levels for a suggestion. 1R is the money at risk (entry minus stop). +1R, +2R and +3R are reference levels only:
 * StockBot has no profit target. All values are paise, computed from the ticket's own entry reference, stop and risk. Display arithmetic only.
 */
object RiskReward {
    /** entry + k x (entry - stop) */
    fun levelPaise(entryPaise: Long, stopPaise: Long, k: Int): Long = entryPaise + k * (entryPaise - stopPaise)

    /** What is lost if the stop is hit, as a negative amount. */
    fun ifStoppedPaise(riskPaise: Long): Long = -riskPaise

    /** What a gain of k times the risk would be. */
    fun atRPaise(riskPaise: Long, k: Int): Long = riskPaise * k

    /** Where the markers sit on the bar: stop at the left end, entry at 25%, then +1R, +2R and +3R. */
    val markerFractions = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
}

// ------------------------------------------------------------------------------------------------------------------ risk and reward bar

@Composable
fun RiskRewardBar(entryPaise: Long, stopPaise: Long, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val grow = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) grow.animateTo(1f, tween(1000, delayMillis = 350, easing = StockBotMotion.Ease)) }
    val measurer = rememberTextMeasurer()
    val twoR = RiskReward.levelPaise(entryPaise, stopPaise, 2)
    Column(modifier.fillMaxWidth().padding(top = 20.dp).semantics {
        contentDescription = "Stop ${RupeeFormat.format(stopPaise)}, entry ${RupeeFormat.format(entryPaise)}, plus 2R reference level ${RupeeFormat.format(twoR)}"
    }) {
        Canvas(Modifier.fillMaxWidth().height(36.dp)) {
            val l = 6.dp.toPx()
            val w = size.width - 2 * l
            val ty = 20.dp.toPx()
            val th = 8.dp.toPx()
            val top = ty - th / 2f
            fun x(f: Float) = l + w * f
            drawRoundRect(c.chip, Offset(l, top), Size(w, th), CornerRadius(th / 2f))
            // loss part: left 25%
            val lossW = w * 0.25f
            val lossPath = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(l, top, l + lossW, top + th, CornerRadius(th / 2f, th / 2f), CornerRadius.Zero, CornerRadius.Zero, CornerRadius(th / 2f, th / 2f)))
            }
            drawPath(lossPath, Brush.horizontalGradient(listOf(c.loss, mix(c.loss, 0.45f, c.accent)), startX = l, endX = l + lossW))
            // gain part: from 25% to 100%, grows from the left
            val gx = l + lossW
            val gw = (w - lossW) * grow.value
            if (gw > 0f) {
                val gainPath = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(gx, top, gx + gw, top + th, CornerRadius.Zero, CornerRadius(th / 2f, th / 2f), CornerRadius(th / 2f, th / 2f), CornerRadius.Zero))
                }
                drawPath(gainPath, Brush.horizontalGradient(listOf(mix(c.accent, 0.7f, c.gain), c.gain), startX = gx, endX = l + w))
            }
            // R labels above the bar
            listOf(0.5f to "1R", 0.75f to "2R", 1f to "3R").forEach { (f, s) ->
                val r = measurer.measure(s, TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = c.muted))
                drawText(r, topLeft = Offset(x(f) - r.size.width / 2f, 0f))
            }
            fun marker(f: Float, d: Dp, fill: Color, border: Color) {
                val cx = x(f)
                drawCircle(border, d.toPx() / 2f, Offset(cx, ty))
                drawCircle(fill, d.toPx() / 2f - 2.dp.toPx(), Offset(cx, ty))
            }
            marker(0f, 10.dp, c.loss, c.loss)
            // entry: gold dot with a card-coloured edge and a 2dp gold ring around it
            drawCircle(c.accent, 8.5.dp.toPx(), Offset(x(0.25f), ty))
            drawCircle(c.card, 6.5.dp.toPx(), Offset(x(0.25f), ty))
            drawCircle(c.accent, 4.5.dp.toPx(), Offset(x(0.25f), ty))
            marker(0.5f, 10.dp, c.card, c.muted)
            marker(0.75f, 10.dp, c.gain, c.gain)
            marker(1f, 10.dp, c.card, c.muted)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            RrCol("Stop", RupeeFormat.format(stopPaise), c.text, Alignment.Start)
            RrCol("Entry", RupeeFormat.format(entryPaise), c.text, Alignment.CenterHorizontally)
            RrCol("+2R", RupeeFormat.format(twoR), c.gain, Alignment.End)
        }
    }
}

@Composable
private fun RrCol(label: String, value: String, valueColor: Color, align: Alignment.Horizontal) {
    val c = StockBotTheme.colors
    Column(horizontalAlignment = align) {
        Text(label, style = StockBotType.Label.copy(letterSpacing = 0.sp), color = c.muted)
        Text(value, style = StockBotType.NumberBold.copy(fontSize = 12.sp), color = valueColor, modifier = Modifier.padding(top = 1.dp))
    }
}

// ------------------------------------------------------------------------------------------------------------------ position meter

/** Stop to last close: loss zone up to the entry tick, gain zone after it, and a dot at the last close. */
@Composable
fun PositionMeter(entryPaise: Long, stopPaise: Long, lastPaise: Long, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val lo = stopPaise.toDouble()
    val hi = max(lastPaise, entryPaise) * 1.03
    fun f(v: Long): Float = if (hi <= lo) 0f else ((v - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f)
    val up = lastPaise >= entryPaise
    val pos = remember { Animatable(if (reduced) f(lastPaise) else 0f) }
    LaunchedEffect(lastPaise, stopPaise, entryPaise) { if (reduced) pos.snapTo(f(lastPaise)) else pos.animateTo(f(lastPaise), tween(1300, easing = StockBotMotion.Ease)) }
    Column(modifier.fillMaxWidth().padding(top = 14.dp).semantics {
        contentDescription = "Stop ${RupeeFormat.format(stopPaise)}, entry ${RupeeFormat.format(entryPaise)}, last close ${RupeeFormat.format(lastPaise)}"
    }) {
        Canvas(Modifier.fillMaxWidth().height(18.dp)) {
            val l = 8.dp.toPx()
            val w = size.width - 2 * l
            val th = 10.dp.toPx()
            val top = (size.height - th) / 2f
            val ex = l + w * f(entryPaise)
            drawRoundRect(c.chip, Offset(l, top), Size(w, th), CornerRadius(th / 2f))
            val zoneLoss = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(l, top, ex, top + th, CornerRadius(th / 2f), CornerRadius.Zero, CornerRadius.Zero, CornerRadius(th / 2f)))
            }
            drawPath(zoneLoss, mix(c.loss, 0.38f, Color.Transparent))
            val zoneGain = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(ex, top, l + w, top + th, CornerRadius.Zero, CornerRadius(th / 2f), CornerRadius(th / 2f), CornerRadius.Zero))
            }
            drawPath(zoneGain, mix(c.gain, 0.38f, Color.Transparent))
            drawRoundRect(c.text.copy(alpha = 0.65f), Offset(ex - 1.5.dp.toPx(), top - 4.dp.toPx()), Size(3.dp.toPx(), th + 8.dp.toPx()), CornerRadius(2.dp.toPx()))
            val cx = l + w * pos.value
            drawCircle(c.card, 9.dp.toPx(), Offset(cx, size.height / 2f))
            drawCircle(if (up) c.gain else c.loss, 6.dp.toPx(), Offset(cx, size.height / 2f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            MeterLabel("Stop", RupeeFormat.format(stopPaise), c.text)
            MeterLabel("Last", RupeeFormat.format(lastPaise), if (up) c.gain else c.loss)
        }
    }
}

@Composable
private fun MeterLabel(label: String, value: String, valueColor: Color) {
    val c = StockBotTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium), color = c.muted)
        Text(value, style = StockBotType.Number.copy(fontSize = 12.sp), color = valueColor)
    }
}

// ------------------------------------------------------------------------------------------------------------------ small meters used in rows and trade cards

/** The thin stop-to-last marker on a list row (`.mv`): loss on the left, gain on the right, a dot at [fraction]. */
@Composable
fun MiniMeter(fraction: Float, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Canvas(modifier.fillMaxWidth().height(11.dp)) {
        val th = 5.dp.toPx()
        val top = (size.height - th) / 2f
        drawRoundRect(
            Brush.horizontalGradient(listOf(mix(c.loss, 0.6f, Color.Transparent), c.chip, mix(c.gain, 0.6f, Color.Transparent))),
            Offset(0f, top), Size(size.width, th), CornerRadius(th / 2f),
        )
        val cx = size.width * fraction.coerceIn(0f, 1f)
        drawCircle(c.card, 5.5.dp.toPx(), Offset(cx, size.height / 2f))
        drawCircle(c.text, 3.5.dp.toPx(), Offset(cx, size.height / 2f))
    }
}

/** The reference-level strip on a suggestion row: stop red, then gold to green, marker at the entry (25%). */
@Composable
fun MiniRiskBar(modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Canvas(modifier.fillMaxWidth().height(11.dp)) {
        val th = 5.dp.toPx()
        val top = (size.height - th) / 2f
        val r = CornerRadius(th / 2f)
        drawRoundRect(c.loss, Offset(0f, top), Size(size.width * 0.25f + r.x, th), r)
        drawRoundRect(
            Brush.horizontalGradient(listOf(mix(c.accent, 0.55f, c.gain), c.gain), startX = size.width * 0.25f, endX = size.width),
            Offset(size.width * 0.25f, top), Size(size.width * 0.75f, th), r,
        )
        drawRoundRect(c.loss, Offset(0f, top), Size(size.width * 0.25f, th), CornerRadius(th / 2f, th / 2f))
        val cx = size.width * 0.25f
        drawCircle(c.card, 5.5.dp.toPx(), Offset(cx, size.height / 2f))
        drawCircle(c.text, 3.5.dp.toPx(), Offset(cx, size.height / 2f))
    }
}

/** The R bar on a trade row: a centre tick and a bar growing left (loss) or right (win). [r] is the net R. */
@Composable
fun MiniRBar(r: Double, win: Boolean, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val col = if (win) c.gain else c.loss
    Canvas(modifier.fillMaxWidth().height(11.dp)) {
        val th = 5.dp.toPx()
        val top = (size.height - th) / 2f
        drawRoundRect(c.chip, Offset(0f, top), Size(size.width, th), CornerRadius(th / 2f))
        drawRoundRect(c.muted.copy(alpha = 0.55f), Offset(size.width / 2f - 1.dp.toPx(), top - 3.dp.toPx()), Size(2.dp.toPx(), th + 6.dp.toPx()))
        val frac = min(1.0, abs(r) / 3.2).toFloat() * 0.5f
        val bw = size.width * frac
        val x0 = if (win) size.width / 2f else size.width / 2f - bw
        drawRoundRect(col.copy(alpha = 0.25f), Offset(x0 - 3.dp.toPx(), top - 2.dp.toPx()), Size(bw + 6.dp.toPx(), th + 4.dp.toPx()), CornerRadius(th))
        drawRoundRect(col, Offset(x0, top), Size(bw, th), CornerRadius(th / 2f))
    }
}

/** The trade card's R meter: gradient track, a centre line and a marker where the result sits, from -3R to +3R. */
@Composable
fun RMeter(r: Double, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val pos = (50 + max(-3.0, min(3.0, r)) / 3.0 * 46.0).toFloat() / 100f
    Canvas(modifier.fillMaxWidth().padding(top = 18.dp).height(18.dp)) {
        val th = 8.dp.toPx()
        val top = (size.height - th) / 2f
        drawRoundRect(
            Brush.horizontalGradient(listOf(mix(c.loss, 0.55f, Color.Transparent), c.chip, mix(c.gain, 0.55f, Color.Transparent))),
            Offset(0f, top), Size(size.width, th), CornerRadius(th / 2f),
        )
        drawRect(c.muted.copy(alpha = 0.6f), Offset(size.width / 2f - 1.dp.toPx(), top - 4.dp.toPx()), Size(2.dp.toPx(), th + 8.dp.toPx()))
        val cx = size.width * pos
        drawCircle(c.line, 9.5.dp.toPx(), Offset(cx, size.height / 2f))
        drawCircle(c.card, 9.dp.toPx(), Offset(cx, size.height / 2f))
        drawCircle(c.text, 6.dp.toPx(), Offset(cx, size.height / 2f))
    }
}

// ------------------------------------------------------------------------------------------------------------------ ring, gauge, milestones, allocation

/** Win-rate ring: chip track, accent arc that fills over 1.5 s, label and caption in the middle. */
@Composable
fun Ring(fraction: Float, size: Dp, label: String, caption: String, modifier: Modifier = Modifier, labelSize: androidx.compose.ui.unit.TextUnit = 26.sp) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val p = remember { Animatable(if (reduced) fraction else 0f) }
    LaunchedEffect(fraction) { if (reduced) p.snapTo(fraction) else p.animateTo(fraction, tween(1500, easing = StockBotMotion.Ease)) }
    Box(modifier.size(size).semantics { contentDescription = "$label $caption" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = 9.dp.toPx()
            val d = this.size.width - sw
            drawArc(c.chip, 0f, 360f, false, Offset(sw / 2f, sw / 2f), Size(d, d), style = Stroke(sw))
            drawArc(c.accent, -90f, 360f * p.value.coerceIn(0.001f, 1f), false, Offset(sw / 2f, sw / 2f), Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = StockBotType.Figure.copy(fontSize = labelSize, lineHeight = labelSize * 1.1f), color = c.text)
            if (caption.isNotEmpty()) Text(caption, style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
        }
    }
}

/** Half-circle drawdown gauge: filled to the share of the review mark, with a needle at the worst point so far. */
@Composable
fun DrawdownGauge(fraction: Float, worstFraction: Float, modifier: Modifier = Modifier, color: Color = StockBotTheme.colors.accent) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val target = max(fraction, 0.015f).coerceIn(0f, 1f)
    val p = remember { Animatable(if (reduced) target else 0f) }
    LaunchedEffect(target) { if (reduced) p.snapTo(target) else p.animateTo(target, tween(1400, easing = StockBotMotion.Ease)) }
    Canvas(modifier.fillMaxWidth().padding(top = 6.dp).height(84.dp)) {
        val sx = size.width / 140f
        val s = min(sx, size.height / 80f)
        val ox = (size.width - 140f * s) / 2f
        fun pt(x: Float, y: Float) = Offset(ox + x * s, y * s)
        val sw = 11f * s
        val topLeft = pt(10f, 10f)
        val dia = 120f * s
        drawArc(c.chip, 180f, 180f, false, topLeft, Size(dia, dia), style = Stroke(sw, cap = StrokeCap.Round))
        drawArc(color, 180f, 180f * p.value, false, topLeft, Size(dia, dia), style = Stroke(sw, cap = StrokeCap.Round))
        val th = (Math.PI - min(1f, worstFraction) * Math.PI).toFloat()
        val a = pt(70f + 48f * cos(th), 70f - 48f * sin(th))
        val b = pt(70f + 60f * cos(th), 70f - 60f * sin(th))
        drawLine(c.text, a, b, strokeWidth = 2.5f * s, cap = StrokeCap.Round)
    }
}

/** Closed-trade milestones: a gold track and diamond gems at 10, 20 and 30 (the first verdict at the target). */
@Composable
fun Milestones(closed: Int, target: Int, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val measurer = rememberTextMeasurer()
    val frac = if (target <= 0) 0f else (closed.toFloat() / target).coerceIn(0f, 1f)
    val p = remember { Animatable(if (reduced) frac else 0f) }
    LaunchedEffect(frac) { if (reduced) p.snapTo(frac) else p.animateTo(frac, tween(1500, easing = StockBotMotion.Ease)) }
    val marks = remember(target) { listOf(10, 20, 30).filter { it <= target || target == 30 } }
    Canvas(modifier.fillMaxWidth().height(70.dp).padding(start = 8.dp, end = 14.dp, top = 26.dp)) {
        val th = 10.dp.toPx()
        val cy = th / 2f
        drawRoundRect(c.chip, Offset(0f, 0f), Size(size.width, th), CornerRadius(th / 2f))
        val w = size.width * p.value
        if (w > 0f) drawRoundRect(Brush.horizontalGradient(listOf(c.accent2, c.accent), startX = 0f, endX = size.width * p.value.coerceAtLeast(0.001f)), Offset(0f, 0f), Size(w, th), CornerRadius(th / 2f))
        marks.forEach { m ->
            val x = size.width * (m.toFloat() / max(1, target))
            val got = closed >= m
            val half = 11.dp.toPx()
            val r = 6.dp.toPx()
            val path = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(-half, -half, half, half, CornerRadius(r)))
            }
            withTransform({ translate(x, cy); rotate(45f, Offset.Zero) }) {
                if (got) drawCircle(c.accent.copy(alpha = 0.25f), half * 1.5f)
                drawPath(path, if (got) c.accent else c.bg)
                drawPath(path, if (got) c.accent else c.line, style = Stroke(2.dp.toPx()))
            }
            val tl = measurer.measure(m.toString(), TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = c.muted))
            drawText(tl, topLeft = Offset(x - tl.size.width / 2f, cy + 28.dp.toPx() - tl.size.height / 2f))
        }
    }
}

/** The allocation bar in the positions hero: each position's share of the book, then cash. Segments 2 and 3 are fainter. */
@Composable
fun AllocBar(shares: List<Float>, cashShare: Float, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val grow = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) grow.animateTo(1f, tween(1000, easing = StockBotMotion.Ease)) }
    Canvas(modifier.fillMaxWidth().padding(top = 16.dp, bottom = 10.dp).height(12.dp)) {
        val gap = 3.dp.toPx()
        drawRoundRect(Color.White.copy(alpha = 0.12f), Offset.Zero, size, CornerRadius(size.height / 2f))
        val total = (shares.sum() + cashShare).takeIf { it > 0f } ?: 1f
        val avail = size.width - gap * (shares.size)       // gaps between all segments including cash
        var x = 0f
        val all = shares + cashShare
        all.forEachIndexed { i, s ->
            val w = avail * (s / total) * grow.value
            val isCash = i == all.lastIndex
            val col = when {
                isCash -> Color.White.copy(alpha = 0.28f)
                i == 1 -> c.accent.copy(alpha = 0.66f)
                i == 2 -> c.accent.copy(alpha = 0.4f)
                else -> c.accent
            }
            if (w > 0f) clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height) {
                drawRoundRect(col, Offset(x, 0f), Size(w, size.height), CornerRadius(if (i == 0 || isCash) size.height / 2f else 0f))
            }
            x += w + gap
        }
    }
}

/** The legend dot of [allocDotColor]. */
@Composable
fun AllocLegendDot(index: Int, cash: Boolean) {
    val c = StockBotTheme.colors
    val col = when {
        cash -> Color.White.copy(alpha = 0.4f)
        index == 1 -> c.accent.copy(alpha = 0.66f)
        index == 2 -> c.accent.copy(alpha = 0.4f)
        else -> c.accent
    }
    Box(Modifier.size(8.dp).background(col, CircleShape))
}

// ------------------------------------------------------------------------------------------------------------------ equity chart

private const val ONE_MONTH_POINTS = 22

/** The account against Nifty, with the 1M/All switch, a finger-scrubbed readout and the first and last dates. */
@Composable
fun EquityChartBlock(curve: List<EquityPoint>, startingCapitalPaise: Long, emptyNote: Boolean) {
    val c = StockBotTheme.colors
    var range by rememberSaveable { mutableIntStateOf(1) }       // 0 = 1M, 1 = All
    val pts = remember(curve, range) { if (range == 0) curve.takeLast(ONE_MONTH_POINTS) else curve }
    var scrub by remember(pts) { mutableIntStateOf(-1) }
    val last = pts.lastIndex
    val shown = if (scrub in pts.indices) scrub else last
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendItem(true, "Account")
                LegendItem(false, "Nifty")
            }
            Pills(listOf("1M", "All"), range, { range = it }, groupDescription = "Chart range")
        }
        if (emptyNote || pts.size < 2) {
            Box(Modifier.fillMaxWidth().height(170.dp).padding(top = 6.dp), contentAlignment = Alignment.Center) {
                Text("The line moves after the first trade closes.", style = StockBotType.Small.copy(fontSize = 13.sp), color = c.muted, textAlign = TextAlign.Center)
            }
        } else {
            val p = pts[shown]
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(if (shown == last) "Latest, ${RupeeFormat.date(p.date)}" else RupeeFormat.date(p.date), style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                    Text(RupeeFormat.format(p.accountPaise), style = StockBotType.NumberBold.copy(fontSize = 21.sp), color = c.text)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Nifty", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
                    Text(RupeeFormat.format(p.niftyPaise), style = StockBotType.NumberBold.copy(fontSize = 21.sp), color = c.text)
                }
            }
            EquityChart(pts, scrub, { scrub = it }, Modifier.padding(top = 6.dp))
            val diff = if (startingCapitalPaise > 0) (p.accountPaise - p.niftyPaise).toDouble() / startingCapitalPaise * 100.0 else 0.0
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(RupeeFormat.date(pts.first().date), style = StockBotType.Small.copy(fontSize = 11.5.sp, fontFeatureSettings = "tnum"), color = c.muted)
                Text(
                    "${if (diff >= 0) "+" else RupeeFormat.MINUS}${String.format(java.util.Locale.US, "%.1f", abs(diff))} pts vs Nifty",
                    style = StockBotType.Label.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, letterSpacing = 0.sp),
                    color = if (diff >= 0) c.gain else c.loss,
                )
                Text(RupeeFormat.date(pts.last().date), style = StockBotType.Small.copy(fontSize = 11.5.sp, fontFeatureSettings = "tnum"), color = c.muted)
            }
        }
    }
}

@Composable
private fun LegendItem(solid: Boolean, label: String) {
    val c = StockBotTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(width = 16.dp, height = 4.dp)) {
            if (solid) drawRoundRect(c.accent, Offset(0f, 0.5.dp.toPx()), Size(size.width, 3.dp.toPx()), CornerRadius(2.dp.toPx()))
            else drawLine(c.muted, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
        }
        Text(label, style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium), color = c.muted)
    }
}

@Composable
private fun EquityChart(pts: List<EquityPoint>, scrub: Int, onScrub: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val line = remember(pts) { Animatable(if (reduced) 1f else 0f) }
    val area = remember(pts) { Animatable(if (reduced) 1f else 0f) }
    val nifty = remember(pts) { Animatable(if (reduced) 1f else 0f) }
    val endDot = remember(pts) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(pts) {
        if (!reduced) {
            coroutineScope {
                launch { line.animateTo(1f, tween(StockBotMotion.ChartDraw, easing = StockBotMotion.ChartEase)) }
                launch { area.animateTo(1f, tween(1200, delayMillis = 400)) }
                launch { nifty.animateTo(1f, tween(800, delayMillis = 600)) }
                launch { endDot.animateTo(1f, tween(400, delayMillis = 1300)) }
            }
        }
    }
    var released by remember { mutableIntStateOf(0) }
    LaunchedEffect(released) {
        if (released > 0) {
            delay(900)
            onScrub(-1)
        }
    }
    val m = pts.size
    Canvas(
        modifier
            .fillMaxWidth()
            .height(170.dp)
            .semantics { contentDescription = "Equity curve of the account against Nifty. Drag a finger across it to read a day." }
            .pointerInput(pts) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun at(x: Float) = ((x / size.width) * (m - 1)).roundToInt().coerceIn(0, m - 1)
                    val start = down.position
                    var horizontal: Boolean? = null
                    onScrub(at(start.x))
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull() ?: break
                        if (!ch.pressed) break
                        val dx = ch.position.x - start.x
                        val dy = ch.position.y - start.y
                        if (horizontal == null && (abs(dx) > viewConfiguration.touchSlop || abs(dy) > viewConfiguration.touchSlop)) horizontal = abs(dx) >= abs(dy)
                        if (horizontal == false) { onScrub(-1); return@awaitEachGesture }
                        onScrub(at(ch.position.x))
                        if (horizontal == true) ch.consume()
                    }
                    released++
                }
            },
    ) {
        if (m < 2) return@Canvas
        val W = size.width
        val H = size.height
        val pt = 12.dp.toPx()
        val pb = 6.dp.toPx()
        val all = pts.flatMap { listOf(it.accountPaise.toDouble(), it.niftyPaise.toDouble()) }
        var lo = all.min()
        var hi = all.max()
        val pad = (hi - lo).takeIf { it > 0 }?.times(0.14) ?: (hi * 0.01)
        lo -= pad
        hi += pad
        fun X(i: Int) = W * i / (m - 1)
        fun Y(v: Double) = (pt + (H - pt - pb) * (1 - (v - lo) / (hi - lo))).toFloat()
        for (k in 0..3) {
            val y = pt + (H - pt - pb) * k / 3f
            drawLine(c.line, Offset(0f, y), Offset(W, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx())))
        }
        fun path(pick: (EquityPoint) -> Long) = Path().apply {
            pts.forEachIndexed { i, p -> if (i == 0) moveTo(X(i), Y(pick(p).toDouble())) else lineTo(X(i), Y(pick(p).toDouble())) }
        }
        val acct = path { it.accountPaise }
        val areaPath = Path().apply {
            addPath(acct)
            lineTo(W, H); lineTo(0f, H); close()
        }
        drawPath(areaPath, Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.38f * area.value), Color.Transparent), startY = 0f, endY = H))
        drawPath(path { it.niftyPaise }, c.muted.copy(alpha = nifty.value), style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))))
        val seg = Path()
        val pm = PathMeasure()
        pm.setPath(acct, false)
        pm.getSegment(0f, pm.length * line.value, seg, true)
        drawPath(seg, c.accent, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (scrub in pts.indices) {
            val i = scrub
            val x = X(i)
            drawLine(c.muted, Offset(x, 0f), Offset(x, H), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
            drawCircle(c.card, 6.dp.toPx(), Offset(x, Y(pts[i].niftyPaise.toDouble())))
            drawCircle(c.muted, 4.dp.toPx(), Offset(x, Y(pts[i].niftyPaise.toDouble())))
            drawCircle(c.card, 9.dp.toPx(), Offset(x, Y(pts[i].accountPaise.toDouble())))
            drawCircle(c.accent, 6.dp.toPx(), Offset(x, Y(pts[i].accountPaise.toDouble())))
        } else if (endDot.value > 0f) {
            val e = Offset(X(m - 1), Y(pts[m - 1].accountPaise.toDouble()))
            drawCircle(c.card.copy(alpha = endDot.value), 8.dp.toPx(), e)
            drawCircle(c.accent.copy(alpha = endDot.value), 5.dp.toPx(), e)
        }
    }
}

