package com.stockbot.paper.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.stockbot.paper.theme.FoilStops
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import kotlin.math.PI
import kotlin.math.tan

/** A value that repeats from 0 to 1 for ever; it stays at [rest] when motion is reduced. Read it in a draw or layer block. */
@Composable
fun loop(millis: Int, rest: Float = 0f, easing: Easing = LinearEasing, mode: RepeatMode = RepeatMode.Restart): State<Float> {
    if (StockBotTheme.reducedMotion) return remember(rest) { mutableFloatStateOf(rest) }
    val transition = rememberInfiniteTransition(label = "loop")
    return transition.animateFloat(0f, 1f, infiniteRepeatable(tween(millis, easing = easing), mode), label = "loop")
}

/** Runs once from 0 to 1 when first shown (and again when [key] changes). Used by bars, rings, meters and lines that fill in on entry. */
@Composable
fun rememberEntrance(millis: Int, delay: Int = 0, easing: Easing = StockBotMotion.Ease, key: Any? = Unit): State<Float> {
    val reduced = StockBotTheme.reducedMotion
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key, reduced) {
        if (reduced) progress.snapTo(1f) else progress.animateTo(1f, tween(millis, delay, easing))
    }
    return progress.asState()
}

/**
 * A hero number that counts from zero to [target] once per screen visit (1.1 s after 0.3 s). A new value that arrives later,
 * during the same visit, is shown at once.
 */
@Composable
fun rememberCountUp(target: Double): Double {
    val reduced = StockBotTheme.reducedMotion
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduced) progress.snapTo(1f)
        else progress.animateTo(1f, tween(StockBotMotion.CountUp, StockBotMotion.CountUpDelay, StockBotMotion.CountEase))
    }
    val p = progress.value
    return if (p >= 1f) target else target * p
}

/**
 * The screen entrance of the prototype's Sunset Gold look: each item swoops in from the right with a slight skew,
 * 85 ms after the one before it (at most ten steps).
 */
@Composable
fun Modifier.swoopIn(index: Int): Modifier {
    val reduced = StockBotTheme.reducedMotion
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            val delay = index.coerceAtMost(10) * StockBotMotion.Stagger + StockBotMotion.StaggerStart
            progress.animateTo(1f, tween(StockBotMotion.Enter, delay, StockBotMotion.Ease))
        }
    }
    return this
        .graphicsLayer {
            val p = progress.value
            translationX = (1f - p) * 40.dp.toPx()
            alpha = p.coerceIn(0f, 1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
        .drawWithContent {
            val rest = 1f - progress.value
            if (rest == 0f) {
                drawContent()
            } else {
                val shear = tan(-6f * rest * PI.toFloat() / 180f)
                val cy = size.height / 2
                drawIntoCanvas { canvas ->
                    canvas.save()
                    canvas.translate(0f, cy)
                    canvas.skew(shear, 0f)
                    canvas.translate(0f, -cy)
                    drawContent()
                    canvas.restore()
                }
            }
        }
}

/** Paints whatever it wraps (white text) with the moving gold foil: a gradient 2.2 widths long that slides one length every 7 s. */
@Composable
fun Modifier.foil(): Modifier {
    val phase = loop(5850)
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val length = size.width * 2.2f
            val start = (phase.value - 1f) * length
            drawRect(
                Brush.linearGradient(
                    colorStops = FoilStops,
                    start = Offset(start, 0f),
                    // 100 degrees: almost level, falling a little to the right.
                    end = Offset(start + length, length * 0.17f),
                    tileMode = TileMode.Repeated,
                ),
                topLeft = Offset(-8f, -8f),
                size = Size(size.width + 16f, size.height + 16f),
                blendMode = BlendMode.SrcIn,
            )
        }
}

/** A light that runs across the text: [base] with a band of [light] in the middle, twice the width, one pass per [millis]. */
@Composable
fun Modifier.shimmerText(base: Color, light: Color, millis: Int = 2600): Modifier {
    val phase = loop(millis)
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val length = size.width * 2f
            val start = (phase.value - 1f) * length
            drawRect(
                Brush.linearGradient(
                    0.0f to base, 0.3f to base, 0.5f to light, 0.7f to base, 1.0f to base,
                    start = Offset(start, 0f),
                    end = Offset(start + length, length * 0.17f),
                    tileMode = TileMode.Repeated,
                ),
                blendMode = BlendMode.SrcIn,
            )
        }
}
