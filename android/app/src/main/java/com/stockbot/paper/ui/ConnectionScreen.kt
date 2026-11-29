package com.stockbot.paper.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stockbot.paper.net.TestResult
import com.stockbot.paper.net.normalizeAddress
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.ThemeMode
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.AppCard
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.LabelText
import com.stockbot.paper.ui.components.Pills
import com.stockbot.paper.ui.components.RaisedButton
import com.stockbot.paper.ui.components.SmallText
import com.stockbot.paper.ui.components.StockIcon
import com.stockbot.paper.ui.components.SubText
import com.stockbot.paper.ui.components.Toggle
import com.stockbot.paper.ui.components.loop
import kotlinx.coroutines.delay
import java.net.URI

const val READ_ONLY_NOTE = "Read-only. The token stays on this phone, encrypted."

/** One line of a connection test: [ok] true when it passed, false when it failed, null while it is going on. */
data class ConnectionStep(val text: String, val ok: Boolean?)

/**
 * The design's three steps of a test, read from its one result. A step is marked passed only when the result proves it: a
 * "not ready" answer proves the token was accepted (the laptop checks it first); an unreadable answer proves only that
 * something answered.
 */
fun connectionSteps(host: String, result: TestResult?): List<ConnectionStep> {
    val reach = "Reaching $host"
    val token = "Checking the token"
    val read = "Reading today’s data"
    return when (result) {
        null -> listOf(ConnectionStep(reach, null))
        is TestResult.Connected -> listOf(ConnectionStep(reach, true), ConnectionStep(token, true), ConnectionStep(read, true))
        TestResult.WrongToken -> listOf(ConnectionStep(reach, true), ConnectionStep(token, false))
        TestResult.NotReady -> listOf(ConnectionStep(reach, true), ConnectionStep(token, true), ConnectionStep(read, false))
        TestResult.Unreachable -> listOf(ConnectionStep(reach, false))
        TestResult.Other -> listOf(ConnectionStep(reach, true))
        TestResult.BadAddress, TestResult.NoToken -> emptyList()
    }
}

/** The host of an address, for the first step's wording. */
fun hostOf(address: String): String =
    normalizeAddress(address)?.let { runCatching { URI(it).host }.getOrNull() } ?: address.trim()

/** The Connection page: where the laptop is, the token, a test, and the switch between the sample data and the real figures. */
@Composable
fun ColumnScope.ConnectionScreen(vm: PaperViewModel) {
    val c = StockBotTheme.colors
    val settings by vm.connection.collectAsStateWithLifecycle()
    val result by vm.testResult.collectAsStateWithLifecycle()
    val testing by vm.testing.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    var address by remember(settings.address) { mutableStateOf(settings.address) }
    var token by remember { mutableStateOf("") }                         // never saved with the screen state; cleared as soon as it is stored

    AppCard {
        LabelText("Your laptop")
        Field("Server address", address, { address = it }, "http://100.125.195.111:8765", KeyboardType.Uri, secret = false)
        Field(
            "Token", token, { token = it },
            if (settings.hasToken) "Saved. Leave empty to keep it." else "Paste the token",
            KeyboardType.Password, secret = true,
        )
        RaisedButton(
            if (testing) "Testing…" else "Test connection",
            onClick = { vm.saveAndTest(address, token); token = "" },
            modifier = Modifier.padding(top = 16.dp),
            enabled = !testing,
        )
        TestSteps(hostOf(address), testing, result)
    }
    // The design stacks these two cards without a gap.
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Use sample data", color = c.text, style = StockBotType.BodyBold)
                SubText("Made-up figures. Turn it off to see your laptop’s data.")
            }
            Toggle(settings.useSample, vm::setUseSample, "Use sample data")
        }
    }
    Row(
        Modifier.padding(top = 0.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(StockIcon.LOCK, c.muted, size = 14.dp)
        Text(READ_ONLY_NOTE, color = c.muted, style = designText(12.5f, lineHeight = 1.55f))
    }
    // The light and dark switch the app already had; the design's page has no place for it elsewhere.
    AppCard(Modifier.padding(top = 26.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Theme", color = c.text, style = StockBotType.BodyBold)
            Pills(ThemeMode.entries.map { it to it.label }, themeMode, vm::setThemeMode)
        }
    }
}

/** The steps appear one after another; the last line is the test's own sentence. */
@Composable
private fun TestSteps(host: String, testing: Boolean, result: TestResult?) {
    // The design keeps the list's top margin even while there is nothing in it.
    if (!testing && result == null) {
        Spacer(Modifier.height(12.dp))
        return
    }
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val steps = connectionSteps(host, if (testing) null else result)
    // How many steps have settled. A result that was already there when the page opened is shown at once.
    var settled by remember { mutableIntStateOf(if (result != null && !testing) steps.size else 0) }
    var finished by remember { mutableStateOf(result != null && !testing) }
    var tested by remember { mutableStateOf(false) }
    LaunchedEffect(testing, result) {
        if (testing) {
            tested = true
            settled = 0
            finished = false
        } else if (result != null && tested) {
            val total = connectionSteps(host, result).size
            if (!reduced) {
                while (settled < total) {
                    delay(520)
                    settled++
                    if (settled < total) delay(180)
                }
                delay(200)
            }
            settled = total
            finished = true
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        steps.take(settled + 1).forEachIndexed { i, step ->
            key(i, step.text) { StepRow(step.text, if (testing || i >= settled) null else step.ok, strong = false) }
        }
        if (finished && !testing && result != null) {
            StepRow(result.line, result is TestResult.Connected, strong = true)
        }
    }
}

@Composable
private fun StepRow(text: String, ok: Boolean?, strong: Boolean) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val rise = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (reduced) rise.snapTo(1f) else rise.animateTo(1f, tween(400, easing = StockBotMotion.Ease)) }
    val color = when {
        strong -> if (ok == true) c.gain else c.loss
        ok == null -> c.muted
        else -> c.text
    }
    val state = when (ok) {
        true -> "passed"
        false -> "failed"
        null -> "checking"
    }
    Row(
        Modifier
            .graphicsLayer {
                val p = rise.value
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 18.dp.toPx()
            }
            .semantics(mergeDescendants = true) {
                if (strong) liveRegion = LiveRegionMode.Polite
                if (!strong) contentDescription = state
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (ok) {
            true -> Icon(StockIcon.CHECK, c.gain, size = 16.dp)
            false -> Icon(StockIcon.ALERT, c.loss, size = 16.dp)
            null -> Spinner()
        }
        Text(text, color = color, style = designText(13.5f, if (strong) FontWeight.Bold else FontWeight.Normal))
    }
}

@Composable
private fun Spinner() {
    val c = StockBotTheme.colors
    val turn = loop(700)
    Box(
        Modifier.size(16.dp).padding(1.dp).graphicsLayer { rotationZ = turn.value * 360f }.drawBehind {
            val w = 2.dp.toPx()
            drawArc(c.accent, -45f, 270f, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w))
        },
    )
}

/** A labelled text field of the design: an inset box whose border and soft ring turn to the accent while it is focused. */
@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, placeholder: String, keyboard: KeyboardType, secret: Boolean) {
    val c = StockBotTheme.colors
    var focused by remember { mutableStateOf(false) }
    SmallText(label, Modifier.padding(top = 14.dp, bottom = 6.dp))
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = designText(14f).copy(color = c.text),
        cursorBrush = SolidColor(c.accent),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, autoCorrectEnabled = false),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (focused) {
                            val ring = 4.dp.toPx()
                            drawRoundRect(
                                c.accent.copy(alpha = 0.24f), Offset(-ring / 2, -ring / 2), Size(size.width + ring, size.height + ring),
                                CornerRadius(StockBotShapes.TileRadius.toPx() + ring / 2), style = Stroke(ring),
                            )
                        }
                    }
                    .background(c.bg, StockBotShapes.Tile)
                    .border(1.5.dp, if (focused) c.accent else c.line, StockBotShapes.Tile)
                    .padding(horizontal = 15.5.dp, vertical = 14.5.dp),
            ) {
                if (value.isEmpty()) Text(placeholder, color = c.muted, style = designText(14f), maxLines = 1)
                inner()
            }
        },
    )
}
