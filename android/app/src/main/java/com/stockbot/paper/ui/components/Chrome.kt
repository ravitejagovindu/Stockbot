package com.stockbot.paper.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.theme.BlobBrush
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.MarkBrush
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ------------------------------------------------------------------------------------------------------------------ the slide-to-reveal rule

/** The slide unlocks when it is released past 78% of the way. */
fun slideUnlocked(progress: Float): Boolean = progress > StockBotMotion.SlideUnlockAt

/**
 * "Slide to reveal today's picks". Drag the knob past 78% (or tap it, or use the accessibility action) to unlock: gold sparks burst and
 * [onRevealed] is called 0.8 s later.
 */
@Composable
fun SlideToReveal(onRevealed: () -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var trackW by remember { mutableIntStateOf(0) }
    val knob = 60.dp
    val maxPx = with(density) { (trackW - knob.toPx() - 8.dp.toPx()).coerceAtLeast(1f) }
    val x = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val sparks = remember { Animatable(0f) }
    val seeds = remember { List(14) { 46f + Random(it * 7 + 3).nextFloat() * 60f } }
    val progress = (x.value / maxPx).coerceIn(0f, 1f)

    fun reveal() {
        if (done) return
        done = true
        scope.launch {
            launch { x.animateTo(maxPx, if (reduced) tween(0) else tween(StockBotMotion.Screen, easing = StockBotMotion.Spring)) }
            if (!reduced) launch { sparks.animateTo(1f, tween(800, easing = StockBotMotion.Ease)) }
            delay(if (reduced) 50 else 800)
            onRevealed()
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(CircleShape)
            .background(c.card)
            .border(1.dp, c.accent.copy(alpha = 0.35f), CircleShape)
            .onSizeChanged { trackW = it.width }
            .semantics(mergeDescendants = true) {
                contentDescription = "Slide to reveal today's picks"
                role = Role.Button
                onClick(label = "Reveal today's picks") { reveal(); true }
                customActions = listOf(CustomAccessibilityAction("Reveal today's picks") { reveal(); true })
            },
        contentAlignment = Alignment.Center,
    ) {
        // the fill behind the knob
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(4.dp)
                .height(60.dp)
                .width(with(density) { (if (done) (trackW - 8.dp.toPx()) else x.value + knob.toPx() + 4.dp.toPx()).coerceAtLeast(0f).toDp() })
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(c.accent.copy(alpha = 0.25f), c.accent.copy(alpha = 0.6f)))),
        )
        ShimmerText("Slide to reveal today's picks", Modifier.padding(start = 40.dp).alpha((1f - progress * 1.5f).coerceIn(0f, 1f)))
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(4.dp)
                .graphicsLayer { translationX = x.value }
                .size(knob)
                .drawBehind {
                    drawCircle(c.accent.copy(alpha = 0.28f), size.minDimension / 2f + 3.dp.toPx(), Offset(size.width / 2f, size.height / 2f + 8.dp.toPx()))
                    drawCircle(c.edge, size.minDimension / 2f, Offset(size.width / 2f, size.height / 2f + 4.dp.toPx()))
                }
                .clip(CircleShape)
                .background(BlobBrush)
                .pointerInput(maxPx, done) {
                    if (done) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onHorizontalDrag = { change, dx -> change.consume(); scope.launch { x.snapTo((x.value + dx).coerceIn(0f, maxPx)) } },
                        onDragEnd = {
                            dragging = false
                            if (slideUnlocked(x.value / maxPx)) reveal() else scope.launch { x.animateTo(0f, if (reduced) tween(0) else tween(StockBotMotion.Screen, easing = StockBotMotion.Spring)) }
                        },
                        onDragCancel = { dragging = false; scope.launch { x.animateTo(0f) } },
                    )
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { reveal() },
            contentAlignment = Alignment.Center,
        ) { Icon(Ico.CHEV, Color(0xFF2A1200), 26.dp) }
        if (sparks.value > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                val origin = Offset(size.width - 30.dp.toPx(), size.height / 2f)
                for (i in 0 until 14) {
                    val a = Math.toRadians(i * 360.0 / 14)
                    val d = seeds[i].dp.toPx() * sparks.value
                    val p = Offset(origin.x + (cos(a) * d).toFloat(), origin.y + (sin(a) * d).toFloat())
                    val s = 1f - 0.8f * sparks.value
                    val al = 1f - sparks.value
                    drawCircle(c.accent.copy(alpha = 0.4f * al), 6.dp.toPx() * s, p)
                    drawCircle(c.accent.copy(alpha = al), 3.5.dp.toPx() * s, p)
                }
            }
        }
    }
}

/** Text with a light sweep (muted, bright, muted) that moves across it every 2.6 s. */
@Composable
fun ShimmerText(text: String, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    var wPx by remember { mutableIntStateOf(0) }
    val phase = if (reduced) 0f else rememberInfiniteTransition(label = "sh").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "sh").value
    val w = (if (wPx > 0) wPx else 300) * 2f
    val brush = Brush.linearGradient(
        colorStops = arrayOf(0.3f to c.muted, 0.5f to c.text, 0.7f to c.muted),
        start = Offset(-phase * w, 0f), end = Offset(-phase * w + w, 0f), tileMode = TileMode.Repeated,
    )
    Text(
        text,
        style = TextStyle(fontFamily = StockBotType.Button.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.28.sp, brush = brush),
        modifier = modifier,
        maxLines = 1,
        onTextLayout = { wPx = it.size.width },
    )
}

// ------------------------------------------------------------------------------------------------------------------ top bar

/** Logo, SAMPLE DATA tag, refresh button and the avatar. A long press on the logo name opens the debug menu (debug builds). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopBar(
    scrolled: Boolean,
    showSampleTag: Boolean,
    refreshing: Boolean,
    avatarLetter: String,
    onRefresh: () -> Unit,
    onProfile: () -> Unit,
    onBrandLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = StockBotTheme.colors
    val bg by animateFloatAsState(if (scrolled) 1f else 0f, tween(300), label = "tb")
    Column(modifier.fillMaxWidth().background(c.topBar.copy(alpha = c.topBar.alpha * bg))) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.combinedClickable(onClick = {}, onLongClick = onBrandLongPress),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MarkTile(30.dp)
                Text("StockBot", style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = (-0.14).sp), color = c.text)
                Text(
                    "PAPER",
                    style = StockBotType.Tag,
                    color = c.muted,
                    modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(c.chip).padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (showSampleTag) {
                    Text(
                        "SAMPLE DATA",
                        style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 9.5.sp, letterSpacing = 1.1.sp),
                        color = c.muted,
                        modifier = Modifier.padding(end = 4.dp).border(1.dp, c.line, RoundedCornerShape(5.dp)).padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
                IconBtn(onClick = onRefresh, description = "Refresh", spin = refreshing, face = 40.dp) { Icon(Ico.REFRESH, c.text, 22.dp) }
                Box(Modifier.size(48.dp).clickable(role = Role.Button, onClickLabel = "Open profile", onClick = onProfile).semantics { contentDescription = "Profile" }, contentAlignment = Alignment.Center) {
                    Avatar(avatarLetter, 40.dp, 16.sp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line.copy(alpha = bg)))
    }
}

/** The logo tile: rounded square, amber-to-coral, the chart mark inside. */
@Composable
fun MarkTile(size: androidx.compose.ui.unit.Dp, radius: androidx.compose.ui.unit.Dp = 14.dp) {
    val c = StockBotTheme.colors
    Box(
        Modifier
            .size(size)
            .drawBehind {
                drawRoundRect(
                    if (c.isDark) Color(0x88FF8A4A) else Color(0x99FF7A45), Offset(-2.dp.toPx(), if (c.isDark) -2.dp.toPx() else 3.dp.toPx()),
                    Size(this.size.width + 4.dp.toPx(), this.size.height + 4.dp.toPx()), CornerRadius(radius.toPx() + 2.dp.toPx()), alpha = if (c.isDark) 0.35f else 0.4f,
                )
            }
            .clip(RoundedCornerShape(radius * size.value / 30f))
            .background(MarkBrush),
        contentAlignment = Alignment.Center,
    ) { Icon(Ico.MARK, Color(0xFF2A1200), size * 0.6f) }
}

// ------------------------------------------------------------------------------------------------------------------ dock

/** The floating dock: 68dp pill, five tabs, a gold blob that slides under the active one. */
@Composable
fun Dock(labels: List<String>, icons: List<Ico>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val n = labels.size
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .height(68.dp)
            .softShadow(if (c.isDark) Color.Black else Color(0x887C3A0A), 34.dp, 40.dp, 22.dp, (-10).dp)
            .clip(StockBotShapes.Dock)
            .background(c.dock)
            .border(1.dp, c.accent.copy(alpha = 0.28f), StockBotShapes.Dock)
            .semantics { contentDescription = "Main navigation" },
    ) {
        val cell = (maxWidth - 12.dp) / n
        val slot by animateFloatAsState(selected.toFloat(), if (reduced) tween(0) else tween(StockBotMotion.Screen, easing = StockBotMotion.Ease), label = "blob")
        Box(
            Modifier
                .offset(x = 6.dp + cell * slot, y = 6.dp)
                .width(cell)
                .height(54.dp)
                .drawBehind {
                    val r = CornerRadius(28.dp.toPx())
                    drawRoundRect(c.accent.copy(alpha = 0.25f), Offset(0f, 10.dp.toPx()), Size(size.width, size.height), r)
                    drawRoundRect(c.edge, Offset(0f, 3.dp.toPx()), size, r)
                }
                .clip(RoundedCornerShape(28.dp))
                .background(BlobBrush),
        )
        Row(Modifier.fillMaxSize().padding(6.dp)) {
            labels.forEachIndexed { i, label ->
                val on = i == selected
                val bounce = remember { Animatable(1f) }
                LaunchedEffect(on) {
                    if (on && !reduced) { bounce.snapTo(0.4f); bounce.animateTo(1f, tween(500, easing = StockBotMotion.Spring)) } else bounce.snapTo(1f)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(i) }
                        .semantics { this.selected = on; contentDescription = label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    Box(Modifier.graphicsLayer { scaleX = bounce.value; scaleY = bounce.value }) { Icon(icons[i], if (on) Color(0xFF2A1200) else c.dockMuted, 22.dp) }
                    Text(label, style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp), color = if (on) Color(0xFF2A1200) else c.dockMuted)
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------------ splash and background

/** The opening splash: the mark, the name and "Sunset Gold". [visible] false fades it out over half a second. */
@Composable
fun Splash(visible: Boolean) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val a by animateFloatAsState(if (visible) 1f else 0f, if (reduced) tween(0) else tween(500, delayMillis = 100), label = "splash")
    if (a <= 0.001f && !visible) return
    val pop = remember { Animatable(if (reduced) 1f else 0.4f) }
    val txt = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            launch { pop.animateTo(1f, tween(800, easing = StockBotMotion.Spring)) }
            delay(300)
            txt.animateTo(1f, tween(600))
        }
    }
    val glow = if (reduced) 1f else rememberInfiniteTransition(label = "g").animateFloat(1f, 1.25f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "g").value
    Box(Modifier.fillMaxSize().alpha(a).background(c.bg).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = (glow - 0.0f).coerceAtMost(1f) }) { MarkTile(84.dp) }
            Text("StockBot", style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, letterSpacing = (-0.52).sp), color = c.text, modifier = Modifier.padding(top = 18.dp).alpha(txt.value))
            Text("SUNSET GOLD", style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 2.4.sp), color = c.muted, modifier = Modifier.alpha(txt.value))
        }
    }
}

/** The two soft glows behind every screen (amber top right, magenta on the left). */
@Composable
fun BackgroundFx(modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Box(
        modifier.fillMaxSize().background(c.bg).drawBehind {
            fun glow(rx: Float, ry: Float, ox: Float, oy: Float, color: Color) {
                val center = Offset(ox, oy)
                scale(1f, ry / rx, pivot = center) {
                    drawCircle(Brush.radialGradient(0f to color, 0.7f to Color.Transparent, center = center, radius = rx), radius = rx, center = center)
                }
            }
            val a = if (c.isDark) Color(0x40FF8A4A) else Color(0x40FF8A4A)
            val b = Color(0x26E0206E)
            glow(420.dp.toPx(), 300.dp.toPx(), size.width * 1.05f, -0.08f * size.height, a)
            glow(360.dp.toPx(), 260.dp.toPx(), -0.10f * size.width, 0.45f * size.height, b)
        },
    )
}
