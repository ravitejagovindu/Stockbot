package com.stockbot.paper.ui.components

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** A drag past this distance (the prototype's 70 px) or faster than [FLING_VELOCITY] throws the top card to the back. */
val FLING_DISTANCE = 70.dp
val FLING_VELOCITY = 600.dp

/** The perforation sits 64% down a ticket. */
private const val PERFORATION = 0.64f

/**
 * A ticket card: a figure area above a dashed perforation with a notch at each side, and a stub below.
 * The notches are painted in the screen colour, 24dp wide, on the card's edges.
 */
@Composable
fun TicketCard(modifier: Modifier = Modifier, top: @Composable () -> Unit, stub: @Composable () -> Unit) {
    val c = StockBotTheme.colors
    Box(
        modifier
            .fillMaxSize()
            .cssShadow(c.cardShadow, StockBotShapes.TicketRadius)
            .clip(StockBotShapes.Ticket)
            .drawWithContent {
                drawContent()
                val y = size.height * PERFORATION
                dashedRule(c.text.copy(alpha = 0.22f), y + 1.dp.toPx(), 25.dp.toPx(), size.width - 25.dp.toPx(), 2.dp.toPx())
                // Only the inner half of each notch shows: the card clips the rest.
                drawCircle(c.bg, 12.dp.toPx(), Offset(1.dp.toPx(), y))
                drawCircle(c.bg, 12.dp.toPx(), Offset(size.width - 1.dp.toPx(), y))
            }
            .background(c.card)
            .border(1.dp, c.cardBorder, StockBotShapes.Ticket),
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(PERFORATION).padding(start = 19.dp, end = 19.dp, top = 19.dp, bottom = 4.dp)) { top() }
            Box(Modifier.fillMaxWidth().weight(1f - PERFORATION).padding(horizontal = 25.dp), contentAlignment = Alignment.Center) { stub() }
        }
    }
}

/**
 * The swipe deck: up to three tickets show, each behind the one before it. Slide the top one sideways to send it to the
 * back; tap it for its detail. The round buttons throw it right ("Previous") or left ("Next"), as the prototype does:
 * both bring the following card forward. For a screen reader only the top card is read, with a "Next card" action.
 */
@Composable
fun CardDeck(
    keys: List<String>,
    height: androidx.compose.ui.unit.Dp,
    onOpen: (Int) -> Unit,
    describe: (Int) -> String,
    openLabel: String,
    card: @Composable (index: Int) -> Unit,
) {
    var order by remember(keys) { mutableStateOf(keys.indices.toList()) }
    var busy by remember(keys) { mutableStateOf(false) }
    /** Set by a throw: the index of the card going to the back, so it jumps there without gliding. */
    var recycled by remember(keys) { mutableIntStateOf(-1) }
    val drag = remember(keys) { Animatable(0f) }
    val tilt = remember(keys) { Animatable(0f) }
    val fade = remember(keys) { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val reduced = StockBotTheme.reducedMotion
    val density = androidx.compose.ui.platform.LocalDensity.current
    val away = with(density) { 440.dp.toPx() }

    fun fling(direction: Float) {
        if (busy || order.isEmpty()) return
        busy = true
        val spec = StockBotMotion.timed<Float>(reduced, StockBotMotion.Fling, StockBotMotion.Ease)
        scope.launch {
            try {
                coroutineScope {
                    launch { drag.animateTo(direction * away, spec) }
                    launch { tilt.animateTo(direction * 20f, spec) }
                    launch { fade.animateTo(0f, spec) }
                }
                val gone = order.first()
                drag.snapTo(0f)
                tilt.snapTo(0f)
                fade.snapTo(1f)
                recycled = gone
                order = order.drop(1) + gone
            } finally {
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(height)) {
            order.forEachIndexed { position, index ->
                // Cards further back than the fourth are never seen.
                if (position > 3) return@forEachIndexed
                key(keys[index]) {
                    DeckSlot(
                        position = position,
                        justRecycled = index == recycled,
                        top = position == 0,
                        drag = drag,
                        tilt = tilt,
                        fade = fade,
                        onDragEnd = { dx, velocity ->
                            val distance = with(density) { FLING_DISTANCE.toPx() }
                            val speed = with(density) { FLING_VELOCITY.toPx() }
                            if (abs(dx) > distance || (abs(velocity) > speed && sign(velocity) == sign(dx))) {
                                fling(sign(dx))
                            } else {
                                val spec = StockBotMotion.timed<Float>(reduced, StockBotMotion.Settle, StockBotMotion.Spring)
                                scope.launch { drag.animateTo(0f, spec) }
                                scope.launch { tilt.animateTo(0f, spec) }
                            }
                        },
                        busy = { busy },
                        onOpen = { onOpen(index) },
                        openLabel = openLabel,
                        description = describe(index),
                        onNext = if (keys.size > 1) ({ fling(-1f) }) else null,
                    ) { card(index) }
                }
            }
        }
        if (keys.isNotEmpty()) {
            Row(
                // The back cards hang up to 34dp below the deck.
                Modifier.fillMaxWidth().padding(top = 38.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(StockIcon.BACK, "Previous", { fling(1f) })
                DeckDots(keys.size, order.firstOrNull() ?: 0, Modifier.weight(1f, fill = false).padding(horizontal = 18.dp))
                RoundIconButton(StockIcon.CHEVRON, "Next", { fling(-1f) })
            }
        }
    }
}

@Composable
private fun DeckSlot(
    position: Int,
    justRecycled: Boolean,
    top: Boolean,
    drag: Animatable<Float, *>,
    tilt: Animatable<Float, *>,
    fade: Animatable<Float, *>,
    onDragEnd: (dx: Float, velocity: Float) -> Unit,
    busy: () -> Boolean,
    onOpen: () -> Unit,
    openLabel: String,
    description: String,
    onNext: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val reduced = StockBotTheme.reducedMotion
    // A card that was just thrown starts at its new place (no glide) and fades in there.
    val depth = remember { Animatable(position.toFloat()) }
    val shown = remember { Animatable(if (justRecycled || position > 2) 0f else 1f) }
    LaunchedEffect(position, justRecycled) {
        // Thrown just now: it was in front and belongs further back.
        if (justRecycled && position > 0 && depth.value < 0.5f) {
            depth.snapTo(position.toFloat())
            shown.snapTo(0f)
        }
        launch { depth.animateTo(position.toFloat(), StockBotMotion.timed(reduced, StockBotMotion.Settle, StockBotMotion.Spring)) }
        shown.animateTo(if (position > 2) 0f else 1f, StockBotMotion.timed(reduced, 300, StockBotMotion.CssEase))
    }
    val scope = rememberCoroutineScope()
    val release by rememberUpdatedState(onDragEnd)
    Box(
        Modifier
            .fillMaxSize()
            .zIndex(10f - position)
            .graphicsLayer {
                val o = depth.value
                translationY = o * 17.dp.toPx()
                translationX = if (top) drag.value else 0f
                val s = 1f - o * 0.055f
                scaleX = s
                scaleY = s
                rotationZ = if (top) tilt.value else 0f
                alpha = shown.value.coerceIn(0f, 1f) * (if (top) fade.value.coerceIn(0f, 1f) else 1f)
                transformOrigin = TransformOrigin(0.5f, 1f)
                compositingStrategy = CompositingStrategy.Auto
                clip = false
            }
            .drawWithContent {
                drawContent()
                // Each step back is 7% darker.
                val dim = (depth.value * 0.07f).coerceIn(0f, 1f)
                if (dim > 0f) {
                    drawRoundRect(Color.Black.copy(alpha = dim), cornerRadius = CornerRadius(StockBotShapes.TicketRadius.toPx()))
                }
            }
            .then(
                if (top) {
                    Modifier
                        // Restarted when the deck is rebuilt (new data), so it never moves a card that is gone.
                        .pointerInput(drag, tilt) {
                            val velocity = VelocityTracker()
                            var total = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { total = 0f; velocity.resetTracking() },
                                onDragEnd = { release(total, velocity.calculateVelocity().x) },
                                onDragCancel = { release(0f, 0f) },
                            ) { change, amount ->
                                if (!busy()) {
                                    total += amount
                                    velocity.addPosition(change.uptimeMillis, Offset(total, 0f))
                                    change.consume()
                                    val degrees = total.toDp().value / 16f
                                    scope.launch { drag.snapTo(total); tilt.snapTo(degrees) }
                                }
                            }
                        }
                        .pressable(onOpen, pressedScale = 1f, onClickLabel = openLabel)
                        .semantics(mergeDescendants = true) {
                            contentDescription = description
                            if (onNext != null) customActions = listOf(CustomAccessibilityAction("Next card") { onNext(); true })
                        }
                } else {
                    Modifier.clearAndSetSemantics {}
                },
            ),
    ) { content() }
}

/** One dot per card, the current one stretched. A long list shows a window of dots around the current one. */
@Composable
private fun DeckDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    BoxWithConstraints(modifier.clearAndSetSemantics { contentDescription = "Card ${current + 1} of $count" }) {
        // The active dot is 18dp, the others 6dp, 4dp apart.
        val fits = (((maxWidth.value - 18f) / 10f).toInt() + 1).coerceIn(1, count)
        val first = (current - fits / 2).coerceIn(0, count - fits)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in first until first + fits) {
                key(i) {
                    val w by animateDpAsState(if (i == current) 18.dp else 6.dp, StockBotMotion.timed(reduced, 400, StockBotMotion.Spring), label = "dot")
                    val color by animateColorAsState(if (i == current) c.accent else c.line, StockBotMotion.timed(reduced, 400, StockBotMotion.CssEase), label = "dotColor")
                    Box(Modifier.width(w.coerceAtLeast(0.dp)).height(6.dp).clip(CircleShape).background(color))
                }
            }
        }
    }
}
