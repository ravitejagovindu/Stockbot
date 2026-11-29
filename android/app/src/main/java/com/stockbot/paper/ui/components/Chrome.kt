package com.stockbot.paper.ui.components

import androidx.compose.ui.unit.IntOffset
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.stockbot.paper.theme.BlobBrush
import com.stockbot.paper.theme.BlobInk
import com.stockbot.paper.theme.MarkColors
import com.stockbot.paper.theme.ScreenGlow1
import com.stockbot.paper.theme.ScreenGlow2
import com.stockbot.paper.theme.ShadowSpec
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotSpace
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.theme.designText

/** The two soft glows behind every screen. */
@Composable
fun ScreenBackground() {
    val c = StockBotTheme.colors
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(c.bg)
            ellipseGlow(ScreenGlow2, Offset(size.width * -0.10f, size.height * 0.45f), 360.dp.toPx(), 260.dp.toPx())
            ellipseGlow(ScreenGlow1, Offset(size.width * 1.05f, size.height * -0.08f), 420.dp.toPx(), 300.dp.toPx())
        },
    )
}

/** The gradient square with the rising line: the app's mark. */
@Composable
fun AppMark(size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp, corner: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .size(size)
            .cssShadow(c.markShadow, corner)
            .clip(shape)
            .background(cssLinear(135f, MarkColors)),
        contentAlignment = Alignment.Center,
    ) { Icon(StockIcon.MARK, BlobInk, size = iconSize) }
}

/**
 * The bar over every screen: the mark and name, the sample-data tag, refresh and Connection. Once the screen has scrolled it
 * takes a frosted fill ([content] is the screen's drawing, blurred behind the bar on Android 12 and later).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopBar(
    sample: Boolean,
    refreshing: Boolean,
    scrolled: Boolean,
    content: GraphicsLayer?,
    onBrandLongPress: () -> Unit,
    onRefresh: () -> Unit,
    onConnection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val frost by animateFloatAsState(if (scrolled) 1f else 0f, StockBotMotion.timed(reduced, 300, StockBotMotion.CssEase), label = "frost")
    val tag by animateFloatAsState(if (sample) 1f else 0f, StockBotMotion.timed(reduced, 300, StockBotMotion.CssEase), label = "tag")
    val blur = if (Build.VERSION.SDK_INT >= 31 && content != null) rememberGraphicsLayer() else null
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Row(
        modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true; traversalIndex = -1f }
            .drawBehind {
                val a = frost.coerceIn(0f, 1f)
                if (a > 0f) {
                    if (blur != null && content != null) {
                        val radius = 16.dp.toPx()
                        blur.renderEffect = androidx.compose.ui.graphics.BlurEffect(radius, radius, TileMode.Clamp)
                        blur.alpha = a
                        blur.record(IntSize(size.width.toInt(), size.height.toInt())) {
                            drawRect(c.bg)
                            drawLayer(content)
                        }
                        clipRect { drawLayer(blur) }
                    }
                    drawRect(c.topBar, alpha = a)
                    drawLine(c.line, Offset(0f, size.height + 0.5.dp.toPx()), Offset(size.width, size.height + 0.5.dp.toPx()), 1.dp.toPx(), alpha = a)
                }
            }
            .pointerInput(Unit) { detectTapGestures {} }
            .padding(start = 16.dp, end = 16.dp, top = top + 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .combinedClickable(remember { MutableInteractionSource() }, null, onClick = {}, onLongClick = onBrandLongPress)
                .clearAndSetSemantics { contentDescription = "StockBot Paper" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppMark(30.dp, 18.dp, StockBotShapes.MarkRadius)
            Text("StockBot", color = c.text, style = designText(14f, FontWeight.Bold, Unbounded, spacing = -0.01f), maxLines = 1, softWrap = false)
            Text(
                "PAPER",
                Modifier.clip(RoundedCornerShape(5.dp)).background(c.chip).padding(horizontal = 6.dp, vertical = 3.dp),
                color = c.muted,
                style = designText(9.5f, FontWeight.Bold, Unbounded, spacing = 0.14f),
                maxLines = 1,
                softWrap = false,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "SAMPLE DATA",
                Modifier
                    .padding(end = 4.dp)
                    .graphicsLayer { alpha = tag.coerceIn(0f, 1f) }
                    .border(1.dp, c.line, RoundedCornerShape(5.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp)
                    .then(if (sample) Modifier else Modifier.clearAndSetSemantics {}),
                color = c.muted,
                style = designText(9.5f, FontWeight.Bold, spacing = 0.12f),
                maxLines = 1,
                softWrap = false,
            )
            RoundIconButton(StockIcon.REFRESH, "Refresh", onRefresh, spinning = refreshing)
            RoundIconButton(StockIcon.LINK, "Connection", onConnection)
        }
    }
}

/** One place on the dock. */
data class DockItem(val label: String, val icon: StockIcon)

/** The floating dock: a gold blob slides under the selected tab. */
@Composable
fun Dock(items: List<DockItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier
            .padding(start = StockBotSpace.DockMargin, end = StockBotSpace.DockMargin, bottom = StockBotSpace.DockMargin + bottom)
            .fillMaxWidth()
            .height(StockBotSpace.DockHeight)
            .cssShadow(c.dockShadow, StockBotShapes.DockRadius)
            .clip(StockBotShapes.Dock)
            .background(c.dock)
            .border(1.dp, c.accent.copy(alpha = 0.28f), StockBotShapes.Dock)
            .pointerInput(Unit) { detectTapGestures {} }
            .padding(7.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val slot = maxWidth / items.size
            val x by animateDpAsState(slot * selected, StockBotMotion.timed(reduced, 500, StockBotMotion.Spring), label = "blob")
            Box(
                Modifier
                    .offset { IntOffset(x.roundToPx(), 0) }
                    .width(slot)
                    .fillMaxHeight()
                    .raisedEdge(c.edge, 3.dp, StockBotShapes.DockRadius - 6.dp, ShadowSpec(10.dp, 16.dp, (-8).dp, c.accent))
                    .clip(RoundedCornerShape(StockBotShapes.DockRadius - 6.dp))
                    .background(BlobBrush),
            )
            Row(Modifier.fillMaxSize().selectableGroup()) {
                items.forEachIndexed { i, item -> DockButton(item, i == selected, Modifier.weight(1f)) { onSelect(i) } }
            }
        }
    }
}

@Composable
private fun DockButton(item: DockItem, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.9f else 1f, StockBotMotion.timed(reduced, 200), label = "press")
    val color by animateColorAsState(if (on) BlobInk else c.dockMuted, StockBotMotion.timed(reduced, 250, StockBotMotion.CssEase), label = "tab")
    // The chosen icon bounces in.
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(on) {
        if (on && !reduced) {
            bounce.snapTo(0f)
            bounce.animateTo(1f, tween(500, easing = StockBotMotion.Spring))
        } else {
            bounce.snapTo(1f)
        }
    }
    Column(
        modifier
            .fillMaxHeight()
            .graphicsLayer { scaleX = press; scaleY = press }
            .selectable(on, source, null, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(
            item.icon, color,
            Modifier.graphicsLayer {
                val p = bounce.value
                val s = if (p < 0.6f) 0.4f + p / 0.6f * 0.8f else 1.2f - (p - 0.6f) / 0.4f * 0.2f
                scaleX = s
                scaleY = s
            },
        )
        Text(item.label, color = color, style = designText(10.5f, FontWeight.SemiBold), maxLines = 1, softWrap = false)
    }
}

/** The opening: the mark bounces in and glows, the name follows. */
@Composable
fun Splash(visible: Boolean) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val fade = remember { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(visible) {
        if (!visible) fade.animateTo(0f, StockBotMotion.timed(reduced, 500, StockBotMotion.CssEase, delay = 100))
    }
    if (!visible && fade.value == 0f) return
    val mark = remember { Animatable(if (reduced) 1f else 0f) }
    val name = remember { Animatable(if (reduced) 1f else 0f) }
    val line = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            mark.snapTo(1f); name.snapTo(1f); line.snapTo(1f)
        }
    }
    LaunchedEffect(Unit) { if (!reduced) mark.animateTo(1f, tween(800, easing = StockBotMotion.Spring)) }
    LaunchedEffect(Unit) { if (!reduced) name.animateTo(1f, tween(600, 300, StockBotMotion.CssEase)) }
    LaunchedEffect(Unit) { if (!reduced) line.animateTo(1f, tween(600, 500, StockBotMotion.CssEase)) }
    val glow = loop(800, mode = RepeatMode.Reverse)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(c.bg)
            .pointerInput(Unit) { detectTapGestures {} }
            .clearAndSetSemantics { contentDescription = "StockBot" },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppMark(
                84.dp, 46.dp, StockBotShapes.MarkRadius * 2.2f,
                Modifier
                    .graphicsLayer {
                        // From 40% up past full size and back.
                        val p = mark.value
                        val s = if (p < 0.6f) 0.4f + p / 0.6f * 0.8f else 1.2f - (p - 0.6f) / 0.4f * 0.2f
                        scaleX = s
                        scaleY = s
                    }
                    .drawBehind {
                        // The glow breathes: a stronger halo at the middle of each beat.
                        boxShadow(
                            ShadowSpec(0.dp, 34.dp, 2.dp, MarkColors[0].copy(alpha = 0.45f * glow.value)),
                            (StockBotShapes.MarkRadius * 2.2f).toPx(),
                        )
                    },
            )
            Text(
                "StockBot",
                Modifier.padding(top = 18.dp).graphicsLayer { alpha = name.value },
                color = c.text,
                style = designText(26f, FontWeight.Bold, Unbounded, spacing = -0.02f),
            )
            Text(
                "SUNSET GOLD",
                Modifier.graphicsLayer { alpha = line.value },
                color = c.muted,
                style = designText(12f, spacing = 0.2f),
            )
        }
    }
}
