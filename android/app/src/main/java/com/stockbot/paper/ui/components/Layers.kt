package com.stockbot.paper.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stockbot.paper.theme.ShadowSpec
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.theme.designText
import kotlinx.coroutines.launch

/** Drag the sheet's handle down this far and let go to close it. */
val SHEET_DISMISS = 110.dp

/**
 * A bottom sheet over a scrim: it springs up, takes at most 88% of the height, closes with its button, a tap on the scrim,
 * the back gesture (handled by the caller) or a 110dp pull on its handle.
 */
@Composable
fun SheetLayer(visible: Boolean, title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val open = remember { Animatable(0f) }
    val shade = remember { Animatable(0f) }
    val drag = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) drag.snapTo(0f)
        launch { shade.animateTo(if (visible) 1f else 0f, StockBotMotion.timed(reduced, 350, StockBotMotion.CssEase)) }
        open.animateTo(if (visible) 1f else 0f, StockBotMotion.timed(reduced, StockBotMotion.Sheet, StockBotMotion.Spring))
    }
    val present by remember(visible) { derivedStateOf { visible || open.value > 0f || shade.value > 0f } }
    if (!present) return
    val dismiss by rememberUpdatedState(onDismiss)
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize().semantics { isTraversalGroup = true }) {
        val tallest = maxHeight * 0.88f
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = shade.value.coerceIn(0f, 1f) }
                .background(c.scrim)
                .pointerInput(Unit) { detectTapGestures { dismiss() } },
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = tallest)
                .graphicsLayer { translationY = (1f - open.value) * size.height * 1.05f + drag.value }
                .cssShadow(ShadowSpec((-20).dp, 60.dp, 0.dp, Color(0x77000000)), StockBotShapes.SheetRadius)
                // The sheet carries on below its edge, so the spring's overshoot never shows a gap.
                .drawBehind { drawRect(c.sheet, Offset(0f, size.height - 1f), Size(size.width, 60.dp.toPx())) }
                .clip(StockBotShapes.Sheet)
                .background(c.sheet)
                .drawBehind {
                    drawRoundRect(
                        c.cardBorder, topLeft = Offset(0f, 0f), size = Size(size.width, size.height + 40.dp.toPx()),
                        cornerRadius = CornerRadius(StockBotShapes.SheetRadius.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx() * 2),
                    )
                }
                .pointerInput(Unit) { detectTapGestures {} }
                .semantics { paneTitle = title },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                if (total > SHEET_DISMISS.toPx()) dismiss()
                                else scope.launch { drag.animateTo(0f, StockBotMotion.timed(reduced, StockBotMotion.Sheet, StockBotMotion.Spring)) }
                            },
                            onDragCancel = { scope.launch { drag.snapTo(0f) } },
                        ) { change, amount ->
                            change.consume()
                            total = (total + amount).coerceAtLeast(0f)
                            scope.launch { drag.snapTo(total) }
                        }
                    }
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(width = 42.dp, height = 5.dp).clip(CircleShape).background(c.line))
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        Modifier.weight(1f).semantics { heading() },
                        color = c.text,
                        style = designText(15f, FontWeight.Bold, Unbounded),
                    )
                    RoundIconButton(StockIcon.CLOSE, "Close", onDismiss, size = 34.dp)
                }
            }
            val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 24.dp + bottom),
                content = content,
            )
        }
    }
}

/** A full page that slides in from the right, with a back button: the Connection page. */
@Composable
fun PageLayer(visible: Boolean, title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val open = remember { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(visible) {
        open.animateTo(if (visible) 1f else 0f, StockBotMotion.timed(reduced, StockBotMotion.Sheet, StockBotMotion.Spring))
    }
    val present by remember(visible) { derivedStateOf { visible || open.value > 0f } }
    if (!present) return
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = (1f - open.value) * size.width * 1.04f }
            .cssShadow(ShadowSpec(0.dp, 60.dp, 0.dp, Color(0x66000000)), 0.dp)
            // The page's colour carries on to its right, so the spring's overshoot never shows a gap.
            .drawBehind { drawRect(c.bg, Offset.Zero, Size(size.width * 1.1f, size.height)) }
            .pointerInput(Unit) { detectTapGestures {} }
            .semantics { paneTitle = title; isTraversalGroup = true },
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .drawBehind { drawLine(c.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                    .padding(start = 14.dp, end = 14.dp, top = top + 10.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RoundIconButton(StockIcon.BACK, "Back", onBack, size = 38.dp)
                Text(title, Modifier.semantics { heading() }, color = c.text, style = designText(16f, FontWeight.Bold, Unbounded))
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
                content = content,
            )
        }
    }
}
