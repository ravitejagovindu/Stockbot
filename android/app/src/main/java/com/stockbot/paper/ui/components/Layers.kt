package com.stockbot.paper.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.Unbounded
import kotlinx.coroutines.launch

/** Dragging the handle down further than this closes a sheet. */
const val SHEET_DISMISS_DP = 110

/**
 * The bottom sheet of the design: scrim that fades, a 36dp-radius sheet that springs up, a grab handle (drag it down 110dp to close),
 * a title with a close button, and a scrolling body. [content] is kept for the exit animation by the caller.
 */
@Composable
fun BottomSheetLayer(visible: Boolean, title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    BackHandler(enabled = visible) { onClose() }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(if (reduced) tween(0) else tween(350)), exit = fadeOut(if (reduced) tween(0) else tween(350))) {
            Box(
                Modifier.fillMaxSize().background(c.scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close") { onClose() },
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            val maxH = maxHeight * 0.88f
            val dragY = remember { Animatable(0f) }
            val scope = rememberCoroutineScope()
            AnimatedVisibility(
                visible,
                enter = slideInVertically(if (reduced) tween(0) else tween(StockBotMotion.Screen, easing = StockBotMotion.Spring)) { it },
                exit = slideOutVertically(if (reduced) tween(0) else tween(350, easing = StockBotMotion.Ease)) { it },
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxH)
                        .graphicsLayer { translationY = dragY.value }
                        .clip(StockBotShapes.Sheet)
                        .background(c.sheet)
                        .border(1.dp, c.cardBorder, StockBotShapes.Sheet)
                        .semantics { paneTitle = title },
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { change, dy ->
                                        change.consume()
                                        scope.launch { dragY.snapTo((dragY.value + dy).coerceAtLeast(0f)) }
                                    },
                                    onDragEnd = {
                                        scope.launch {
                                            if (dragY.value > SHEET_DISMISS_DP.dp.toPx()) { onClose(); dragY.snapTo(0f) } else dragY.animateTo(0f, tween(400, easing = StockBotMotion.Spring))
                                        }
                                    },
                                    onDragCancel = { scope.launch { dragY.animateTo(0f) } },
                                )
                            }
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
                    ) {
                        Box(Modifier.align(Alignment.CenterHorizontally).width(42.dp).height(5.dp).clip(CircleShape).background(c.line))
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(title, style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp), color = c.text)
                            IconBtn(onClick = onClose, description = "Close", face = 34.dp) { Icon(Ico.CLOSE, c.text, 22.dp) }
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 24.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

/** A full-screen page that slides in from the right (the Connection page): back button and title on top. */
@Composable
fun PageLayer(visible: Boolean, title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    BackHandler(enabled = visible) { onBack() }
    AnimatedVisibility(
        visible,
        enter = slideInHorizontally(if (reduced) tween(0) else tween(StockBotMotion.Screen, easing = StockBotMotion.Spring)) { it },
        exit = slideOutHorizontally(if (reduced) tween(0) else tween(350, easing = StockBotMotion.Ease)) { it },
    ) {
        Column(Modifier.fillMaxSize().background(c.bg).semantics { paneTitle = title }) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconBtn(onClick = onBack, description = "Back", face = 38.dp) { Icon(Ico.BACK, c.text, 22.dp) }
                Text(title, style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp), color = c.text)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            Column(
                Modifier.weight(1f).fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }
    }
}

/** Keeps the last non-null value so a sheet can finish its exit animation after the request has gone. */
@Composable
fun <T : Any> rememberLast(value: T?): T? {
    var last by remember { mutableStateOf(value) }
    if (value != null && value != last) last = value
    return value ?: last
}

@Suppress("unused")
private val keepColor = Color.Unspecified
