package com.stockbot.paper.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stockbot.paper.net.TestResult
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.ui.components.Ico
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.RaisedButton
import com.stockbot.paper.ui.components.SbCard
import com.stockbot.paper.ui.components.Stagger
import com.stockbot.paper.ui.components.enter
import com.stockbot.paper.ui.components.rememberStagger
import com.stockbot.paper.ui.components.mix

/**
 * The body of the Connection page: where the laptop is, the token, a test, and the switch between the sample data and the real figures.
 * What it does is unchanged: save the address and token and test once, show one result line, and the sample-data switch.
 */
@Composable
fun ConnectionContent(vm: PaperViewModel) {
    val c = StockBotTheme.colors
    val stagger = rememberStagger()
    val settings by vm.connection.collectAsStateWithLifecycle()
    val result by vm.testResult.collectAsStateWithLifecycle()
    val testing by vm.testing.collectAsStateWithLifecycle()
    var address by remember(settings.address) { mutableStateOf(settings.address) }
    var token by remember { mutableStateOf("") }                         // never saved with the screen state; cleared as soon as it is stored

    SbCard(Modifier.enter(stagger)) {
        Text("Your laptop", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight600), color = c.muted)
        Field("Server address", address, { address = it }, "http://100.125.195.111:8765", KeyboardType.Uri, secret = false)
        Field(
            "Token", token, { token = it },
            if (settings.hasToken) "Saved. Leave empty to keep it." else "Paste the token",
            KeyboardType.Password, secret = true,
        )
        Box(Modifier.padding(top = 12.dp)) {
            RaisedButton(if (testing) "Testing…" else "Test connection", { vm.saveAndTest(address, token); token = "" }, enabled = !testing)
        }
        if (testing) {
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Spinner() }
        }
        result?.let { r ->
            val ok = r is TestResult.Connected
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(if (ok) Ico.CHECK else Ico.ALERT, if (ok) c.gain else c.loss, 16.dp, Modifier.padding(top = 2.dp))
                Text(r.line, style = StockBotType.Body.copy(fontSize = 13.5.sp, fontWeight = FontWeight700), color = if (ok) c.gain else c.loss)
            }
        }
    }
    SbCard(Modifier.enter(stagger)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Use sample data", style = StockBotType.Button, color = c.text)
                Text("Made-up figures. Turn it off to see your laptop's data.", style = StockBotType.Small.copy(fontSize = 12.5.sp), color = c.muted)
            }
            Toggle(settings.useSample, vm::setUseSample, "Use sample data")
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).enter(stagger), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Icon(Ico.LOCK, c.muted, 14.dp, Modifier.padding(top = 2.dp))
        Text("Read-only. The token stays on this phone, encrypted.", style = StockBotType.Small.copy(fontSize = 12.5.sp, lineHeight = 19.sp), color = c.muted)
    }
}

private val FontWeight600 = androidx.compose.ui.text.font.FontWeight.SemiBold
private val FontWeight700 = androidx.compose.ui.text.font.FontWeight.ExtraBold

@Composable
private fun Spinner() {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val rot = if (reduced) 0f else rememberInfiniteTransition(label = "dotp").animateFloat(0f, 360f, infiniteRepeatable(tween(700, easing = LinearEasing)), label = "r").value
    Box(Modifier.size(14.dp).graphicsLayer { rotationZ = rot }.drawBehind {
        drawArc(c.accent, 30f, 300f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
    })
}

/** The design's switch: 56 x 32 pill, a round knob that springs across. */
@Composable
private fun Toggle(on: Boolean, onChange: (Boolean) -> Unit, description: String) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val x by animateDpAsState(if (on) 24.dp else 0.dp, if (reduced) tween(0) else tween(400, easing = StockBotMotion.Spring), label = "tgl")
    Box(
        Modifier
            .size(width = 56.dp, height = 48.dp)
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(width = 56.dp, height = 32.dp).clip(CircleShape).background(if (on) c.accent else c.line)) {
            Box(Modifier.offset(x = 3.dp + x, y = 3.dp).size(26.dp).clip(CircleShape).background(c.card))
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, placeholder: String, keyboard: KeyboardType, secret: Boolean) {
    val c = StockBotTheme.colors
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Text(label, style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
    val shape = RoundedCornerShape(18.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        interactionSource = src,
        textStyle = StockBotType.Body.copy(color = c.text, fontSize = 15.sp),
        cursorBrush = SolidColor(c.accent),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { if (focused) drawRoundRect(mix(c.accent, 0.24f, androidx.compose.ui.graphics.Color.Transparent), Offset(-4.dp.toPx(), -4.dp.toPx()), androidx.compose.ui.geometry.Size(size.width + 8.dp.toPx(), size.height + 8.dp.toPx()), CornerRadius(22.dp.toPx())) }
            .clip(shape)
            .background(c.bg)
            .border(1.5.dp, if (focused) c.accent else c.line, shape),
        decorationBox = { inner ->
            Box(Modifier.padding(horizontal = 14.dp, vertical = 13.dp)) {
                if (value.isEmpty()) Text(placeholder, style = StockBotType.Body.copy(fontSize = 15.sp), color = c.muted)
                inner()
            }
        },
    )
}
