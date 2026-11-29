package com.stockbot.paper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.DesignFormat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A dot with a 3dp ring in the card colour, as used at the ends of ladders and meters. */
private fun DrawScope.ringedDot(center: Offset, diameter: Float, fill: Color, ring: Color, border: Float) {
    drawCircle(ring, diameter / 2, center)
    drawCircle(fill, diameter / 2 - border, center)
}

/** "Stop ₹3,812" with the figure in strong text. */
@Composable
private fun LabelFigure(label: String, value: String, valueColor: Color = Color.Unspecified) {
    val c = StockBotTheme.colors
    Text(
        buildAnnotatedString {
            append("$label ")
            pushStyle(SpanStyle(color = if (valueColor == Color.Unspecified) c.text else valueColor, fontWeight = FontWeight.SemiBold))
            append(value)
            pop()
        },
        color = c.muted,
        style = designText(12f, tabular = true),
    )
}

/** Stop to entry: the distance a trade can lose before the stop takes it out. */
@Composable
fun Ladder(stopPaise: Long, entryPaise: Long, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val drop = DesignFormat.stopDistancePct(entryPaise, stopPaise)
    val fill by rememberEntrance(1200)
    val dropText = RupeeFormat.MINUS + String.format(java.util.Locale.US, "%.1f%%", drop)
    Column(
        modifier.padding(top = 14.dp).clearAndSetSemantics {
            contentDescription = "Stop ${DesignFormat.price(stopPaise)}, $dropText below the entry ${DesignFormat.price(entryPaise)}"
        },
    ) {
        Canvas(Modifier.fillMaxWidth().padding(horizontal = 7.dp).height(8.dp)) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(c.chip, cornerRadius = r)
            val w = size.width * fill.coerceIn(0f, 1f)
            if (w > 0f) drawRoundRect(Brush.horizontalGradient(listOf(c.loss, c.accent), 0f, w), size = Size(w, size.height), cornerRadius = r)
            ringedDot(Offset(0f, size.height / 2), 16.dp.toPx(), c.loss, c.card, 3.dp.toPx())
            ringedDot(Offset(size.width, size.height / 2), 16.dp.toPx(), c.accent, c.card, 3.dp.toPx())
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            LabelFigure("Stop", DesignFormat.price(stopPaise))
            Text(dropText, color = c.loss, style = designText(12f, FontWeight.Bold, tabular = true))
            LabelFigure("Entry", DesignFormat.price(entryPaise))
        }
    }
}

/** Where the last close sits between the stop and a little above the higher of last and entry. */
@Composable
fun PriceMeter(stopPaise: Long, entryPaise: Long, lastPaise: Long, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val low = stopPaise.toDouble()
    val high = maxOf(lastPaise, entryPaise) * 1.03
    fun at(v: Long) = if (high <= low) 0f else ((v - low) / (high - low)).toFloat().coerceIn(0f, 1f)
    val up = lastPaise >= entryPaise
    val move by rememberEntrance(1300)
    Column(
        modifier.padding(top = 14.dp).clearAndSetSemantics {
            contentDescription = "Stop ${DesignFormat.price(stopPaise)}, last close ${DesignFormat.price(lastPaise)}, " +
                "${if (up) "above" else "below"} the entry ${DesignFormat.price(entryPaise)}"
        },
    ) {
        Canvas(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(10.dp)) {
            val radius = CornerRadius(size.height / 2)
            val entry = size.width * at(entryPaise)
            drawRoundRect(c.chip, cornerRadius = radius)
            drawSide(c.loss.copy(alpha = 0.38f), 0f, entry, roundLeft = true)
            drawSide(c.gain.copy(alpha = 0.38f), entry, size.width, roundLeft = false)
            drawRoundRect(
                c.text.copy(alpha = 0.65f), topLeft = Offset(entry - 1.5.dp.toPx(), -4.dp.toPx()),
                size = Size(3.dp.toPx(), size.height + 8.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()),
            )
            ringedDot(Offset(size.width * at(lastPaise) * move.coerceAtLeast(0f), size.height / 2), 18.dp.toPx(), if (up) c.gain else c.loss, c.card, 3.dp.toPx())
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            LabelFigure("Stop", DesignFormat.price(stopPaise))
            LabelFigure("Last", DesignFormat.price(lastPaise), if (up) c.gain else c.loss)
        }
    }
}

/** One side of the meter: a bar from [from] to [to], rounded only at the outer end. */
private fun DrawScope.drawSide(color: Color, from: Float, to: Float, roundLeft: Boolean) {
    val width = to - from
    if (width <= 0f) return
    val r = CornerRadius(min(size.height / 2, width))
    val path = androidx.compose.ui.graphics.Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = from, top = 0f, right = to, bottom = size.height,
                topLeftCornerRadius = if (roundLeft) r else CornerRadius.Zero,
                bottomLeftCornerRadius = if (roundLeft) r else CornerRadius.Zero,
                topRightCornerRadius = if (roundLeft) CornerRadius.Zero else r,
                bottomRightCornerRadius = if (roundLeft) CornerRadius.Zero else r,
            ),
        )
    }
    drawPath(path, color)
}

/** A ring filled to [fraction], with a figure and a caption in the middle. */
@Composable
fun Ring(fraction: Float, size: Dp, label: String, caption: String, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val fill by rememberEntrance(1500)
    Box(modifier.size(size).clearAndSetSemantics { contentDescription = "$caption $label" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val r = this.size.width / 2 - 9.dp.toPx()
            drawCircle(c.chip, r, style = Stroke(stroke))
            if (fraction > 0f) {
                drawArc(
                    c.accent, -90f, 360f * (fraction.coerceIn(0.001f, 1f) * fill).coerceIn(0f, 1f), useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2), style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, Modifier.lineBox(26f, 1.1f), color = c.heroInk, style = designText(26f, FontWeight.Bold, tabular = true))
            Text(caption, color = c.heroInk2, style = StockBotType.Small)
        }
    }
}

/** The drawdown half-dial: [now] filled, [worst] marked, both as shares of the review limit. */
@Composable
fun Gauge(now: Float, worst: Float, color: Color, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val fill by rememberEntrance(1400)
    Canvas(modifier.fillMaxWidth().aspectRatio(140f / 80f)) {
        val k = size.width / 140f
        val centre = Offset(70f * k, 70f * k)
        val r = 60f * k
        val topLeft = Offset(centre.x - r, centre.y - r)
        val box = Size(r * 2, r * 2)
        val stroke = Stroke(11f * k, cap = StrokeCap.Round)
        drawArc(c.chip, 180f, 180f, false, topLeft, box, style = stroke)
        drawArc(color, 180f, 180f * (now.coerceIn(0.015f, 1f) * fill).coerceIn(0f, 1f), false, topLeft, box, style = stroke)
        val angle = PI - min(1f, worst.coerceAtLeast(0f)) * PI
        fun at(radius: Float) = Offset(centre.x + radius * k * cos(angle).toFloat(), centre.y - radius * k * sin(angle).toFloat())
        drawLine(c.text, at(48f), at(60f), strokeWidth = 2.5f * k, cap = StrokeCap.Round)
    }
}

/** A thin bar filled to [fraction] of its width, growing on entry. */
@Composable
fun GrowBar(fraction: Float, height: Dp, fill: Brush, track: Color, millis: Int = 1300, modifier: Modifier = Modifier) {
    val grow by rememberEntrance(millis)
    Canvas(modifier.height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val w = size.width * (fraction.coerceIn(0f, 1f) * grow).coerceIn(0f, 1f)
        if (w > 0f) drawRoundRect(fill, size = Size(w, size.height), cornerRadius = CornerRadius(min(size.height / 2, w / 2)))
    }
}

/** The track to the first verdict, with a diamond at each third. */
@Composable
fun Milestones(done: Int, target: Int, marks: List<Int>) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val fraction = if (target <= 0) 0f else done.toFloat() / target
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 26.dp, end = 14.dp)
            .height(44.dp)
            .clearAndSetSemantics { contentDescription = "$done of $target closed trades. Marks at ${marks.joinToString()}" },
    ) {
        val width = maxWidth
        GrowBar(
            fraction, 10.dp, Brush.horizontalGradient(listOf(c.accent2, c.accent)), c.chip, 1500,
            Modifier.fillMaxWidth(),
        )
        marks.forEach { m ->
            val got = done >= m
            val lit by rememberEntrance(600, delay = 900, easing = StockBotMotion.Spring)
            val x = width * (if (target <= 0) 0f else m.toFloat() / target)
            val on = got && (reduced || lit > 0f)
            Canvas(Modifier.offset(x = x - 18.dp, y = (-13).dp).size(36.dp)) {
                val side = 22.dp.toPx()
                val corner = CornerRadius(6.dp.toPx())
                val topLeft = Offset(center.x - side / 2, center.y - side / 2)
                rotate(45f) {
                    if (on) {
                        boxShadow(
                            com.stockbot.paper.theme.ShadowSpec(0.dp, 16.dp, 0.dp, c.accent.copy(alpha = 0.8f * lit.coerceIn(0f, 1f))),
                            6.dp.toPx(), androidx.compose.ui.geometry.Rect(topLeft, Size(side, side)),
                        )
                    }
                    val t = if (got) lit.coerceIn(0f, 1f) else 0f
                    drawRoundRect(mix(c.accent, c.bg, t), topLeft, Size(side, side), corner)
                    drawRoundRect(
                        mix(c.accent, c.line, t), topLeft + Offset(1.dp.toPx(), 1.dp.toPx()),
                        Size(side - 2.dp.toPx(), side - 2.dp.toPx()), corner, style = Stroke(2.dp.toPx()),
                    )
                }
            }
            Text(
                m.toString(),
                Modifier.offset(x = x - 18.dp, y = 22.dp).width(36.dp),
                color = c.muted,
                style = designText(12f, FontWeight.SemiBold, tabular = true),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** What the equity is made of: one segment per position (three shades of the accent), then cash. */
@Composable
fun AllocationBar(shares: List<Float>, cashShare: Float) {
    val c = StockBotTheme.colors
    val grow by rememberEntrance(1000)
    Row(
        Modifier
            .padding(top = 16.dp, bottom = 10.dp)
            .fillMaxWidth()
            .height(12.dp)
            .clip(CircleShape)
            .background(Color(0x1FFFFFFF)),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val parts = shares.mapIndexed { i, s -> s to c.accent.copy(alpha = allocationAlpha(i)) } + (cashShare to Color(0x47FFFFFF))
        parts.filter { it.first > 0f }.forEach { (share, color) ->
            Box(
                Modifier
                    .weight(share)
                    .fillMaxHeight()
                    .graphicsLayer { scaleX = grow; transformOrigin = TransformOrigin(0f, 0.5f) }
                    .background(color),
            )
        }
    }
}

/** The design shades the second and third positions (66% and 40%); the rest are solid. */
fun allocationAlpha(index: Int): Float = when (index) {
    1 -> 0.66f
    2 -> 0.4f
    else -> 1f
}

/** Where a result in R falls between a 3 R loss and a 3 R gain. */
@Composable
fun RMeter(r: Double, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val at = ((50 + r.coerceIn(-3.0, 3.0) / 3 * 46) / 100).toFloat()
    Canvas(modifier.padding(top = 18.dp).fillMaxWidth().height(8.dp).clearAndSetSemantics { contentDescription = "Result ${DesignFormat.r(r)}" }) {
        drawRoundRect(
            Brush.horizontalGradient(listOf(c.loss.copy(alpha = 0.55f), c.chip, c.gain.copy(alpha = 0.55f))),
            cornerRadius = CornerRadius(size.height / 2),
        )
        drawRect(c.muted.copy(alpha = 0.6f), Offset(size.width / 2 - 1.dp.toPx(), -4.dp.toPx()), Size(2.dp.toPx(), size.height + 8.dp.toPx()))
        val centre = Offset(size.width * at, size.height / 2)
        drawCircle(c.line, 10.dp.toPx(), centre)
        ringedDot(centre, 18.dp.toPx(), c.text, c.card, 3.dp.toPx())
    }
}

/** "2 Dec ━━━━ 24 Feb". */
@Composable
fun HeldSpan(from: String, to: String, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Row(
        modifier.padding(top = 12.dp).fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(from, color = c.text, style = StockBotType.BodyBold)
        GrowBar(1f, 7.dp, androidx.compose.ui.graphics.SolidColor(c.accent), c.chip, 1300, Modifier.weight(1f))
        Text(to, color = c.text, style = StockBotType.BodyBold)
    }
}

/** A dashed line, used for the ticket's perforation. */
fun DrawScope.dashedRule(color: Color, y: Float, from: Float, to: Float, width: Float) {
    drawLine(color, Offset(from, y), Offset(to, y), strokeWidth = width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * 3, width * 2)))
}
