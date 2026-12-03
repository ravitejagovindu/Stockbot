package com.stockbot.paper.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Which card is on top and whether the list is showing. Saved, so it survives opening a detail, changing tab and turning the phone. */
@Stable
class DeckState(index: Int = 0, showList: Boolean = false) {
    var index by mutableIntStateOf(index)
    var showList by mutableStateOf(showList)

    companion object {
        val Saver = listSaver<DeckState, Any>(save = { listOf(it.index, it.showList) }, restore = { DeckState(it[0] as Int, it[1] as Boolean) })
    }
}

@Composable
fun rememberDeckState(): DeckState = rememberSaveable(saver = DeckState.Saver) { DeckState() }

/** The one-time "Swipe up for the full list" hint. Lives for the app session. */
@Stable
class DeckHint {
    var seen by mutableStateOf(false)
    var visible by mutableStateOf(false)
    fun dismiss() { seen = true; visible = false }
}

/** Ticket shape: rounded card with two circular notches at [split] (0.64 = 64% down). */
class TicketShape(private val corner: Float, private val notch: Float, private val split: Float = 0.64f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val y = size.height * split
        val card = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(corner))) }
        val l = Path().apply { addOval(Rect(Offset(-notch, y - notch), Size(notch * 2, notch * 2))) }
        val r = Path().apply { addOval(Rect(Offset(size.width - notch, y - notch), Size(notch * 2, notch * 2))) }
        return Outline.Generic(Path.combine(PathOperation.Difference, Path.combine(PathOperation.Difference, card, l), r))
    }
}

// ------------------------------------------------------------------------------------------------------------------ where each card sits

/** One card's position: offsets and size in pixels, tilt in degrees. */
data class CardPose(val x: Float, val y: Float, val scale: Float, val rot: Float, val alpha: Float)

const val DRAG_NONE = 0
const val DRAG_HORIZONTAL = 1
const val DRAG_UP = 2
const val DRAG_DOWN = 3

/**
 * The prototype's layout of the stack. [k] is the card's place relative to the top card (negative = thrown), [sgn] is -1 when next is to the left
 * and +1 when next is to the right. Pure, so it is unit tested. While the finger is down ([mode] not [DRAG_NONE]) the cards follow it.
 */
fun cardPose(k: Int, n: Int, index: Int, sgn: Int, widthPx: Float, density: Float, mode: Int = DRAG_NONE, dx: Float = 0f, dy: Float = 0f): CardPose {
    val d = density
    val ex = sgn * (widthPx + DeckSpec.ExitExtraDp * d)
    fun base(kk: Int): CardPose =
        if (kk < 0) CardPose(ex, -8f * d, 1f, sgn * DeckSpec.ExitTiltDeg, 0f)
        else {
            val q = min(kk, 2)
            CardPose(0f, q * DeckSpec.StackStepDp * d, 1f - q * DeckSpec.StackScaleStep, 0f, if (kk > 2) 0f else 1f)
        }
    val b = base(k)
    when (mode) {
        DRAG_HORIZONTAL -> {
            val fwd = dx * sgn > 0
            val ad = abs(dx)
            if (fwd) {
                if (index < n - 1) {
                    val p = min(1f, ad / (widthPx * 0.5f))
                    return when (k) {
                        0 -> CardPose(dx, ad * 0.06f, 1f, dx / 18f, 1f - min(0.45f, ad / (widthPx * 1.5f)))
                        1 -> CardPose(0f, 16f * d * (1f - p), 0.95f + 0.05f * p, 0f, 1f)
                        2 -> CardPose(0f, 32f * d - 16f * d * p, 0.9f + 0.05f * p, 0f, 1f)
                        else -> b
                    }
                }
                return if (k == 0) CardPose(dx * DeckSpec.RubberBand, 0f, 1f, dx / 90f, 1f) else b
            }
            return when {
                k == 0 -> if (index > 0) b else CardPose(dx * DeckSpec.RubberBand, 0f, 1f, dx / 90f, 1f)
                k == 1 -> CardPose(0f, 16f * d, 0.95f, 0f, 1f)
                k == -1 && index > 0 -> {
                    val p = min(1f, ad / (widthPx * 0.6f))
                    CardPose(ex * (1f - p), -8f * d * (1f - p), 1f, sgn * DeckSpec.ExitTiltDeg * (1f - p), min(1f, p * 1.6f))
                }
                else -> b
            }
        }
        DRAG_UP -> {
            val p = min(1f, -dy / (110f * d)).coerceAtLeast(0f)
            return when {
                k == 0 -> CardPose(0f, dy * 0.5f, 1f - 0.05f * p, 0f, 1f - 0.35f * p)
                k > 0 -> b.copy(alpha = max(0f, 1f - p * 1.2f) * b.alpha)
                else -> b
            }
        }
    }
    return b
}

// ------------------------------------------------------------------------------------------------------------------ the deck section

/**
 * A deck of ticket cards with a list view: header (position, arrows, Cards/List), the swipeable stack, and the list of rows.
 * Cards are never removed: throwing one away only moves to the next, and swiping back returns it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DeckSection(
    state: DeckState,
    count: Int,
    label: String,
    listTitle: String,
    nextIsLeft: Boolean,
    hint: DeckHint,
    stageHeight: Dp,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable (Int) -> Unit,
    row: @Composable (index: Int, current: Boolean, onClick: () -> Unit) -> Unit,
) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(count) { if (state.index >= count) state.index = 0 }
    val index = state.index.coerceIn(0, max(0, count - 1))
    val sgn = if (nextIsLeft) -1 else 1

    LaunchedEffect(Unit) {
        if (!hint.seen) {
            delay(1200)
            if (!hint.seen) { hint.visible = true; delay(5300); hint.visible = false }
        }
    }
    BackHandler(enabled = state.showList) { state.showList = false }

    fun goNext(): Boolean { hint.dismiss(); val i = state.index.coerceIn(0, max(0, count - 1)); return if (i < count - 1) { state.index = i + 1; true } else false }
    fun goPrev(): Boolean { hint.dismiss(); val i = state.index.coerceIn(0, max(0, count - 1)); return if (i > 0) { state.index = i - 1; true } else false }
    fun setList(v: Boolean) {
        hint.dismiss()
        state.showList = v
        if (v) scope.launch { delay(if (reduced) 0 else 320); bring.bringIntoView() }
    }

    Column(modifier.fillMaxWidth().bringIntoViewRequester(bring)) {
        // header
        var pull by remember { mutableFloatStateOf(0f) }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .pointerInput(state.showList) {
                    if (state.showList) awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pull = 0f
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull() ?: break
                            if (!ch.pressed) break
                            pull = ch.position.y - down.position.y
                            if (pull > 50.dp.toPx()) { state.showList = false; break }
                        }
                    }
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.showList) {
                SmallPill(onClick = { setList(false) }, description = "Back to cards") {
                    Icon(Ico.BACK, c.text, 18.dp)
                    Text("Back to cards", style = TextStyle(fontFamily = StockBotType.Button.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp), color = c.text)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.widthIn(min = 76.dp).semantics { stateDescription = "${index + 1} of $count" }) {
                        Text("${index + 1} of $count", style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, fontFeatureSettings = "tnum"), color = c.text)
                        Text(label, style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp), color = c.muted)
                    }
                    Row(Modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconBtn(onClick = { goPrev() }, description = "Previous card", face = 38.dp, enabled = index > 0) { Icon(Ico.BACK, c.text, 18.dp) }
                        IconBtn(onClick = { goNext() }, description = "Next card", face = 38.dp, enabled = index < count - 1) { Icon(Ico.CHEV, c.text, 18.dp) }
                    }
                }
            }
            Pills(listOf("Cards", "List"), if (state.showList) 1 else 0, { setList(it == 1) }, groupDescription = "View", hPad = 15.dp, vPad = 7.dp, fontSize = 12.sp)
        }

        val show = state.showList
        // cards <-> list, cross-faded
        val cardsAlpha by animateFloatAsState(if (show) 0f else 1f, if (reduced) snap() else tween(300), label = "cardsA")
        val listAlpha by animateFloatAsState(if (show) 1f else 0f, if (reduced) snap() else tween(300, delayMillis = 120), label = "listA")
        if (cardsAlpha > 0.01f || !show) {
            Box(
                Modifier.graphicsLayer {
                    alpha = cardsAlpha
                    translationY = if (show) -28.dp.toPx() * (1f - cardsAlpha) else 0f
                    val s = if (show) 0.95f + 0.05f * cardsAlpha else 1f
                    scaleX = s; scaleY = s
                },
            ) {
                CardStage(
                    index = index, count = count, sgn = sgn, nextIsLeft = nextIsLeft, height = stageHeight, enabled = !show,
                    onNext = { goNext() }, onPrev = { goPrev() },
                    onShowList = { setList(true) }, onOpen = { hint.dismiss(); onOpen(index) }, card = card,
                )
            }
        }
        if (show || listAlpha > 0.01f) {
            Column(Modifier.graphicsLayer { alpha = listAlpha }) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Text(listTitle, style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, letterSpacing = (-0.01).sp), color = c.text)
                    Text("Tap a row for detail", style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = c.muted)
                }
                if (show) {
                    for (i in 0 until count) {
                        RowRise(i) { row(i, i == index) { hint.dismiss(); state.index = i; onOpen(i) } }
                    }
                }
            }
        }
    }
}

/** A list row rises in with a slight tilt, 55 ms after the one before. */
@Composable
private fun RowRise(i: Int, content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    val p = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) { delay(i * 55L + 80L); p.animateTo(1f, tween(650, easing = StockBotMotion.Ease)) } }
    Box(
        Modifier.graphicsLayer {
            val v = p.value
            alpha = v.coerceIn(0f, 1f)
            translationY = (1f - v) * 34.dp.toPx()
            rotationX = (1f - v) * 24f
            cameraDistance = 12f * density
            val s = 0.97f + 0.03f * v
            scaleX = s; scaleY = s
        },
    ) { content() }
}

@Composable
private fun CardStage(
    index: Int, count: Int, sgn: Int, nextIsLeft: Boolean, height: Dp, enabled: Boolean,
    onNext: () -> Boolean, onPrev: () -> Boolean, onShowList: () -> Unit, onOpen: () -> Unit,
    card: @Composable (Int) -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    var widthPx by remember { mutableFloatStateOf(0f) }
    var mode by remember { mutableIntStateOf(DRAG_NONE) }
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    var nudge by remember { mutableIntStateOf(0) }       // -1 or 1 while an end-of-deck nudge is showing
    val scope = rememberCoroutineScope()
    val dens = density.density
    val onNextS by androidx.compose.runtime.rememberUpdatedState(onNext)
    val onPrevS by androidx.compose.runtime.rememberUpdatedState(onPrev)
    val onShowListS by androidx.compose.runtime.rememberUpdatedState(onShowList)
    val onOpenS by androidx.compose.runtime.rememberUpdatedState(onOpen)

    fun nudgeEnd(towardNext: Boolean) {
        scope.launch {
            nudge = if (towardNext) 1 else -1
            delay(130)
            nudge = 0
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .semantics {
                contentDescription = "Card ${index + 1} of $count. Swipe, or use the next and previous buttons."
                onClick(label = "Open details") { onOpen(); true }
                customActions = listOf(
                    CustomAccessibilityAction("Next card") { if (!onNext()) nudgeEnd(true); true },
                    CustomAccessibilityAction("Previous card") { if (!onPrev()) nudgeEnd(false); true },
                    CustomAccessibilityAction("Show the full list") { onShowList(); true },
                )
            }
            .pointerInput(enabled, nextIsLeft, count) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var m = DRAG_NONE
                    var x = 0f
                    var y = 0f
                    val slop = 7.dp.toPx()
                    var released = false
                    while (!released) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) { released = true; break }
                        tracker.addPosition(ch.uptimeMillis, ch.position)
                        x = ch.position.x - down.position.x
                        y = ch.position.y - down.position.y
                        if (m == DRAG_NONE) {
                            if (hypot(x, y) < slop) continue
                            m = if (abs(x) >= abs(y) * 0.9f) DRAG_HORIZONTAL else if (y < 0) DRAG_UP else DRAG_DOWN
                        }
                        ch.consume()
                        mode = m; dx = x; dy = y
                    }
                    if (m == DRAG_NONE) {
                        onOpenS()
                    } else {
                        val v = tracker.calculateVelocity()
                        when (decideRelease(x, y, v.x, v.y, widthPx, dens, nextIsLeft)) {
                            DeckAction.Next -> if (!onNextS()) nudgeEnd(true)
                            DeckAction.Previous -> if (!onPrevS()) nudgeEnd(false)
                            DeckAction.ShowList -> onShowListS()
                            DeckAction.Cancel -> Unit
                        }
                    }
                    mode = DRAG_NONE; dx = 0f; dy = 0f
                }
            }
    ) {
        Box(Modifier.fillMaxSize().onSizeChanged { widthPx = it.width.toFloat() }) {
            for (j in 0 until count) {
                val k = j - index
                val live = cardPose(k, count, index, sgn, widthPx.coerceAtLeast(1f), dens, mode, dx, dy)
                val pose = if (k == 0 && nudge != 0) live.copy(x = nudge * sgn * 16f * dens, rot = nudge * sgn * 2f) else live
                val dragging = mode != DRAG_NONE
                val move = when {
                    reduced || dragging -> snap<Float>()
                    nudge != 0 -> tween(120)
                    else -> tween(StockBotMotion.Screen, easing = StockBotMotion.Spring)
                }
                val fade = if (reduced || dragging) snap<Float>() else tween(300)
                val ax by animateFloatAsState(pose.x, move, label = "x")
                val ay by animateFloatAsState(pose.y, move, label = "y")
                val asc by animateFloatAsState(pose.scale, move, label = "s")
                val ar by animateFloatAsState(pose.rot, move, label = "r")
                val aa by animateFloatAsState(pose.alpha, fade, label = "a")
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(if (k < 0) (if (k == -1) 30f else 5f) else (10 - k).toFloat())
                        .graphicsLayer {
                            translationX = ax; translationY = ay
                            scaleX = asc; scaleY = asc
                            rotationZ = ar
                            alpha = aa.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        }
                        .then(if (k != 0) Modifier.clearAndSetSemantics { } else Modifier),
                ) { if (k in -1..3) card(j) }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------------ the ticket card frame

/**
 * The ticket: 32dp corners, two 24dp notches 64% down, a dashed perforation, a gold glow in the corner, and a stub below the perforation.
 * [top] fills the upper 64%, [stub] the lower 36%.
 */
@Composable
fun TicketFrame(
    modifier: Modifier = Modifier,
    top: @Composable ColumnScope.() -> Unit,
    stub: @Composable RowScope.() -> Unit,
) {
    val c = StockBotTheme.colors
    val density = LocalDensity.current
    val shape = remember(density) { with(density) { TicketShape(32.dp.toPx(), 12.dp.toPx()) } }
    Box(
        modifier
            .fillMaxSize()
            .softShadow(c.shadow, 32.dp)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.cardBorder, shape)
            .drawBehind {
                val r = 90.dp.toPx()
                val ctr = Offset(size.width - 30.dp.toPx(), 30.dp.toPx())
                drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.22f), Color.Transparent), center = ctr, radius = r), r, ctr)
            },
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(0.64f).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 4.dp), content = top)
            Row(
                Modifier.weight(0.36f).fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                content = stub,
            )
        }
        // the perforation
        Box(
            Modifier.fillMaxWidth().fillMaxHeight(0.64f).padding(horizontal = 24.dp).drawBehind {
                drawLine(
                    c.text.copy(alpha = 0.22f), Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                )
            },
        )
    }
}

/** A column of one label above one value in a ticket stub. */
@Composable
fun StubCol(label: String, value: String, valueColor: Color, size: androidx.compose.ui.unit.TextUnit = 17.sp, plain: Boolean = false, align: Alignment.Horizontal = Alignment.Start) {
    val c = StockBotTheme.colors
    Column(horizontalAlignment = align) {
        Text(label, style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium), color = c.muted)
        Text(value, style = if (plain) StockBotType.NumberBold.copy(fontSize = size, fontFeatureSettings = null) else StockBotType.NumberBold.copy(fontSize = size), color = valueColor, maxLines = 1)
    }
}

// ------------------------------------------------------------------------------------------------------------------ list row

/**
 * A ticket-stub list row (92dp): a coloured edge bar, the monogram, the middle column, and a perforated right stub.
 * [wide] gives the stub 128dp instead of 108dp (suggestions show two figures).
 */
@Composable
fun TicketRow(
    symbol: String,
    barColor: Color,
    current: Boolean,
    wide: Boolean,
    onClick: () -> Unit,
    description: String,
    middle: @Composable ColumnScope.() -> Unit,
    stub: @Composable ColumnScope.() -> Unit,
) {
    val c = StockBotTheme.colors
    val shape = RoundedCornerShape(24.dp)
    val src = remember { MutableInteractionSource() }
    val borderColor = if (current) c.accent else mix(c.accent, 0.24f, c.line)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .pressable(src, 0.982f)
            .then(if (current) Modifier.softShadow(c.accent.copy(alpha = 0.7f), 24.dp, 30.dp, 14.dp, (-12).dp) else Modifier.softShadow(c.shadow, 24.dp))
            .height(92.dp)
            .clip(shape)
            .drawBehind {
                drawRect(Brush.linearGradient(listOf(mix(c.card2, 0.6f, c.card), c.card), start = Offset.Zero, end = Offset(size.width * 0.7f, size.height * 1.1f)))
                drawRect(barColor, Offset.Zero, Size(3.dp.toPx(), size.height))
                drawLine(Color.White.copy(alpha = 0.07f), Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx())
            }
            .border(1.dp, borderColor, shape)
            .clickable(interactionSource = src, indication = null, onClickLabel = "Open details") { onClick() }
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(start = 18.dp)) {
            Monogram(symbol, size = 46.dp, fontSize = 12.5.sp)
            if (current) Box(Modifier.align(Alignment.TopEnd).padding(end = 0.dp).size(11.dp).drawBehind {
                drawCircle(c.accent.copy(alpha = 0.4f), 9.dp.toPx())
                drawCircle(c.card, 7.dp.toPx())
                drawCircle(c.accent, 5.5.dp.toPx())
            })
        }
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = middle)
        Column(
            Modifier
                .widthIn(min = if (wide) 128.dp else 108.dp)
                .fillMaxHeight()
                .drawBehind {
                    drawLine(
                        c.text.copy(alpha = 0.2f), Offset(0f, 0f), Offset(0f, size.height), 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                    )
                    drawCircle(c.bg, 9.dp.toPx(), Offset(0f, 0f))
                    drawCircle(c.bg, 9.dp.toPx(), Offset(0f, size.height))
                }
                .padding(start = 14.dp, end = 18.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.End,
            content = stub,
        )
    }
}

/** The "Swipe up for the full list" pill. */
@Composable
fun SwipeUpToast(visible: Boolean, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(400), label = "toast")
    if (a <= 0.01f) return
    Row(
        modifier
            .graphicsLayer { alpha = a; translationY = (1f - a) * 14.dp.toPx() }
            .softShadow(Color.Black, 99.dp, 26.dp, 12.dp, (-8).dp)
            .clip(RoundedCornerShape(99.dp))
            .background(c.text)
            .padding(start = 11.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.graphicsLayer { rotationZ = -90f }) { Icon(Ico.CHEV, c.bg, 16.dp, strokeWidth = 2.2f) }
        Text("Swipe up for the full list", style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp), color = c.bg)
    }
}
