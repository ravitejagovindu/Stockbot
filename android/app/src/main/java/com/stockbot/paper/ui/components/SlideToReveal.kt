package com.stockbot.paper.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.stockbot.paper.theme.BlobBrush
import com.stockbot.paper.theme.BlobInk
import com.stockbot.paper.theme.ShadowSpec
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.designText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

const val SLIDE_TEXT = "Slide to reveal today’s picks"
const val SLIDE_ACTION = "Reveal today’s picks"

/**
 * "Slide to reveal": drag the knob past 78% of the way and let go (or tap it); gold sparks burst and [onRevealed] follows
 * 0.8 s later. A screen reader gets a button with the same action, so no sliding is needed.
 */
@Composable
fun SlideToReveal(onRevealed: () -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var done by remember { mutableStateOf(false) }
    val knob = remember { Animatable(0f) }          // pixels travelled
    val fill = remember { Animatable(0f) }          // pixels of trail
    val sparks = remember { Animatable(0f) }
    val revealed by rememberUpdatedState(onRevealed)

    LaunchedEffect(done) {
        if (done) {
            if (!reduced) launch { sparks.animateTo(1f, StockBotMotion.timed(false, 800)) }
            delay((if (reduced) StockBotMotion.RevealDelayReduced else StockBotMotion.RevealDelay).toLong())
            revealed()
        }
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(68.dp)) {
        val trackPx = with(density) { maxWidth.toPx() }
        val knobPx = with(density) { 60.dp.toPx() }
        val travel = (trackPx - knobPx - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)
        val full = trackPx - with(density) { 8.dp.toPx() }

        fun reveal() {
            if (done) return
            done = true
            scope.launch { knob.animateTo(travel, StockBotMotion.timed(reduced, 500, StockBotMotion.Spring)) }
            scope.launch { fill.animateTo(full, StockBotMotion.timed(reduced, 500, StockBotMotion.Spring)) }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(CircleShape)
                .background(c.card)
                .border(1.dp, c.accent.copy(alpha = 0.35f), CircleShape)
                .clearAndSetSemantics {
                    role = Role.Button
                    contentDescription = SLIDE_ACTION
                    onClick(label = "reveal") { reveal(); true }
                    customActions = listOf(CustomAccessibilityAction(SLIDE_ACTION) { reveal(); true })
                }
                .drawBehind {
                    val w = fill.value.coerceIn(0f, size.width - 8.dp.toPx())
                    if (w > 0f) {
                        val h = size.height - 8.dp.toPx()
                        drawRoundRect(
                            Brush.horizontalGradient(listOf(c.accent.copy(alpha = 0.25f), c.accent.copy(alpha = 0.6f)), 4.dp.toPx(), 4.dp.toPx() + w.coerceAtLeast(1f)),
                            topLeft = Offset(4.dp.toPx(), 4.dp.toPx()), size = Size(w, h), cornerRadius = CornerRadius(h / 2),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                SLIDE_TEXT,
                Modifier
                    .padding(start = 40.dp)
                    .graphicsLayer {
                        alpha = if (done) 0f else (1f - (knob.value / travel) * 1.5f).coerceIn(0f, 1f)
                    }
                    .shimmerText(c.muted, c.text),
                color = Color.White,
                style = designText(14f, FontWeight.SemiBold, spacing = 0.02f),
                maxLines = 1,
            )
        }
        Box(
            Modifier
                .offset { IntOffset((4.dp.toPx() + knob.value).roundToInt(), 4.dp.toPx().roundToInt()) }
                .size(60.dp)
                .raisedEdge(c.edge, 4.dp, glow = ShadowSpec(10.dp, 18.dp, (-8).dp, c.accent))
                .clip(CircleShape)
                .background(BlobBrush)
                .pointerInput(travel) {
                    var total = 0f
                    val lead = knobPx + 4.dp.toPx()
                    fun settle() {
                        if (StockBotMotion.shouldUnlock(total / travel)) {
                            reveal()
                        } else {
                            val spec = StockBotMotion.timed<Float>(reduced, 500, StockBotMotion.Spring)
                            scope.launch { knob.animateTo(0f, spec) }
                            scope.launch { fill.animateTo(0f, spec) }
                        }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { total = knob.value },
                        onDragEnd = { settle() },
                        onDragCancel = { settle() },
                    ) { change, amount ->
                        if (!done) {
                            change.consume()
                            total = (total + amount).coerceIn(0f, travel)
                            scope.launch { knob.snapTo(total); fill.snapTo(total + lead) }
                        }
                    }
                }
                .pointerInput(Unit) { detectTapGestures { reveal() } }
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) { Icon(StockIcon.CHEVRON, BlobInk, size = 26.dp) }

        if (done && !reduced) {
            val reach = remember { List(14) { 46f + Random.nextFloat() * 60f } }
            Canvas(Modifier.fillMaxWidth().height(68.dp)) {
                val p = sparks.value
                val alpha = (1f - p).coerceIn(0f, 1f)
                if (alpha > 0f) {
                    val origin = Offset(size.width - 33.5.dp.toPx(), size.height / 2)
                    val radius = 3.5.dp.toPx() * (1f - 0.8f * p).coerceAtLeast(0.2f)
                    reach.forEachIndexed { i, d ->
                        val a = i * 2 * PI.toFloat() / reach.size
                        val at = origin + Offset(cos(a), sin(a)) * (d.dp.toPx() * p)
                        drawCircle(c.accent.copy(alpha = alpha * 0.35f), radius * 2.2f, at)
                        drawCircle(c.accent.copy(alpha = alpha), radius, at)
                    }
                }
            }
        }
    }
}
