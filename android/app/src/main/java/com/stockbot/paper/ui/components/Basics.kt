package com.stockbot.paper.ui.components

import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stockbot.paper.theme.ShadowSpec
import com.stockbot.paper.theme.StockBotColors
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotSpace
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.theme.designText

// ------------------------------------------------------------------------------------------------------------------------- press

/** The design's press: the element shrinks a little while held. No ripple. */
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    pressedScale: Float = 0.975f,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) pressedScale else 1f,
        StockBotMotion.timed(StockBotTheme.reducedMotion, 180, StockBotMotion.Spring),
        label = "press",
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, null, enabled = enabled, role = role, onClickLabel = onClickLabel, onClick = onClick)
}

// ------------------------------------------------------------------------------------------------------------------------- text

/** A small field label ("Drawdown", "Total at risk"). */
@Composable
fun LabelText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = StockBotTheme.colors.muted, style = StockBotType.Label)
}

/** CSS `small`: 12sp muted. */
@Composable
fun SmallText(text: String, modifier: Modifier = Modifier, color: Color = StockBotTheme.colors.muted, textAlign: TextAlign? = null) {
    Text(text, modifier, color = color, style = StockBotType.Small, textAlign = textAlign)
}

/** The 12.5sp muted line under a symbol. */
@Composable
fun SubText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = StockBotTheme.colors.muted, style = StockBotType.Sub)
}

@Composable
fun SymbolText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = StockBotTheme.colors.text, style = StockBotType.Symbol)
}

/** Gain green, loss red, nothing for zero. */
fun StockBotColors.tone(value: Long): Color = if (value > 0) gain else if (value < 0) loss else Color.Unspecified
fun StockBotColors.tone(value: Double): Color = if (value > 0) gain else if (value < 0) loss else Color.Unspecified

/** A number in tabular figures. */
@Composable
fun Figure(
    text: String,
    size: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    weight: androidx.compose.ui.text.font.FontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
    lineHeight: Float = 1.4f,
    spacing: Float = 0f,
) {
    Text(text, modifier, color = color, style = designText(size, weight, tabular = true, lineHeight = lineHeight, spacing = spacing), maxLines = 1, softWrap = false)
}

// ------------------------------------------------------------------------------------------------------------------------- cards

/** The card of the design: 28dp corners, a hairline border and a soft deep shadow. Tappable cards shrink when pressed. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    padding: Dp = StockBotSpace.CardPad,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = StockBotTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick, onClickLabel = onClickLabel) else Modifier)
            .cssShadow(c.cardShadow, StockBotShapes.CardRadius)
            .clip(StockBotShapes.Card)
            .background(c.card)
            .border(1.dp, c.cardBorder, StockBotShapes.Card)
            .padding(padding),
        content = content,
    )
}

/** The hero card: warm glows over a dark base, a dot grid, a gold hairline. One per screen. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = StockBotTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .cssShadow(c.cardShadow, StockBotShapes.HeroRadius)
            .clip(StockBotShapes.Hero)
            .drawWithCache {
                val base = CssLinearBrush(150f, listOf(0f to c.heroBaseStart, 1f to c.heroBaseEnd))
                val step = 14.dp.toPx()
                val dot = 1.4.dp.toPx()
                onDrawBehind {
                    drawRect(base)
                    ellipseGlow(c.heroGlow2, Offset(size.width * -0.05f, size.height * 1.15f), 260.dp.toPx(), 200.dp.toPx())
                    ellipseGlow(c.heroGlow1, Offset(size.width, size.height * -0.10f), 300.dp.toPx(), 220.dp.toPx())
                    var y = step / 2
                    while (y < size.height) {
                        var x = step / 2
                        while (x < size.width) {
                            drawCircle(Color(0x14FFFFFF), dot, Offset(x, y))
                            x += step
                        }
                        y += step
                    }
                }
            }
            .border(1.dp, c.accent.copy(alpha = 0.38f), StockBotShapes.Hero)
            .padding(horizontal = 22.dp, vertical = 24.dp),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides c.heroInk) {
            androidx.compose.material3.ProvideTextStyle(StockBotType.Body.copy(color = c.heroInk)) { content() }
        }
    }
}

/** A divider and a row of small facts at the foot of a hero card. */
@Composable
fun HeroStats(stats: List<Pair<String, String>>, valueColor: Color = Color.Unspecified) {
    val c = StockBotTheme.colors
    Row(
        Modifier
            .padding(top = 18.dp)
            .fillMaxWidth()
            .drawBehind { drawLine(Color(0x38FFFFFF), Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .padding(top = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        stats.forEach { (label, value) ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(label, color = c.heroInk2, style = designText(11.5f))
                Text(value, color = if (valueColor == Color.Unspecified) c.heroInk else valueColor, style = designText(15f, androidx.compose.ui.text.font.FontWeight.SemiBold, tabular = true))
            }
        }
    }
}

/** A pill on a hero card; [up] fills it with the accent. */
@Composable
fun HeroPill(text: String, up: Boolean = false) {
    val c = StockBotTheme.colors
    Text(
        text,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (up) c.accent else Color(0x1FFFFFFF))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = if (up) c.accentInk else c.heroInk,
        style = designText(12.5f, androidx.compose.ui.text.font.FontWeight.SemiBold, tabular = true),
    )
}

@Composable
fun Chip(text: String, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Text(
        text,
        modifier = modifier.clip(CircleShape).background(c.chip).padding(horizontal = 9.dp, vertical = 3.dp),
        color = c.muted,
        style = StockBotType.Chip,
    )
}

/** "TC" for TCS, "MM" for M&M: the first two capitals of a symbol, in a ringed circle. Decorative: the symbol is next to it. */
@Composable
fun Monogram(symbol: String, size: Dp = 42.dp, textSize: Float = 14f) {
    val c = StockBotTheme.colors
    Box(
        Modifier
            .size(size)
            .clip(StockBotShapes.Monogram)
            .background(c.chip)
            .border(1.5.dp, c.accent.copy(alpha = 0.5f), StockBotShapes.Monogram)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            com.stockbot.paper.ui.DesignFormat.initials(symbol),
            color = c.accent,
            style = designText(textSize, androidx.compose.ui.text.font.FontWeight.ExtraBold, Unbounded),
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------------------------------------------------------- controls

/** The designer's raised pill button: a 4dp bottom edge; pressed, it moves down 3dp and the edge shrinks to 1dp. */
@Composable
fun RaisedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) 3.dp else 0.dp, StockBotMotion.timed(reduced, StockBotMotion.Press), label = "drop")
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.6f }
            .offset { IntOffset(0, drop.roundToPx()) }
            .raisedEdge(
                c.edge, 4.dp - drop,
                glow = if (pressed) null else ShadowSpec(12.dp, 18.dp, (-10).dp, c.accent.copy(alpha = 0.7f)),
            )
            .clip(CircleShape)
            .background(c.accent)
            .border(1.dp, c.cardBorder, CircleShape)
            .clickable(source, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 17.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = c.accentInk, style = StockBotType.Button) }
}

/** The round 40dp button of the top bar, the deck and the sheets (Compose widens its touch target to 48dp). */
@Composable
fun RoundIconButton(
    icon: StockIcon,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    spinning: Boolean = false,
) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) 2.dp else 0.dp, StockBotMotion.timed(reduced, StockBotMotion.Press), label = "drop")
    val turn = if (spinning) loop(800) else null
    Box(
        modifier
            .size(size)
            .offset { IntOffset(0, drop.roundToPx()) }
            .then(if (pressed) Modifier else Modifier.raisedEdge(mix(c.edge, c.bg, 0.45f), 3.dp))
            .clip(CircleShape)
            .background(c.card)
            .border(1.dp, c.cardBorder, CircleShape)
            .then(
                if (pressed) Modifier else Modifier.drawBehind {
                    // The 1px light along the top, inside the circle.
                    val circle = Path().apply { addOval(Rect(Offset.Zero, this@drawBehind.size)) }
                    val lower = Path().apply { addOval(Rect(Offset(0f, 1.dp.toPx()), this@drawBehind.size)) }
                    clipPath(circle) { clipPath(lower, ClipOp.Difference) { drawRect(Color(0x24FFFFFF)) } }
                },
            )
            .clickable(source, null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, c.text, Modifier.graphicsLayer { rotationZ = (turn?.value ?: 0f) * 360f })
    }
}

/** The "1M / All" pill switch. The same control chooses the theme on the Connection page. */
@Composable
fun <T> Pills(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Row(modifier.clip(CircleShape).background(c.chip).padding(3.dp).selectableGroup()) {
        options.forEach { (value, label) ->
            Choice(label, value == selected, { onSelect(value) }, horizontal = 13.dp, vertical = 5.dp, size = 12f, offColor = Color.Transparent, bordered = false)
        }
    }
}

/** The "All / Wins / Losses" chips. */
@Composable
fun <T> FilterChips(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            Choice(label, value == selected, { onSelect(value) }, horizontal = 18.dp, vertical = 9.dp, size = 13f, offColor = c.chip, bordered = true)
        }
    }
}

@Composable
private fun Choice(
    label: String,
    on: Boolean,
    onClick: () -> Unit,
    horizontal: Dp,
    vertical: Dp,
    size: Float,
    offColor: Color,
    bordered: Boolean,
) {
    val c = StockBotTheme.colors
    val spec = StockBotMotion.timed<Color>(StockBotTheme.reducedMotion, 250, StockBotMotion.CssEase)
    val bg by animateColorAsState(if (on) c.accent else offColor, spec, label = "bg")
    val fg by animateColorAsState(if (on) c.accentInk else c.muted, spec, label = "fg")
    Box(
        Modifier
            .then(
                if (on) Modifier.raisedEdge(c.edge, 4.dp, glow = ShadowSpec(12.dp, 18.dp, (-10).dp, c.accent.copy(alpha = 0.7f))) else Modifier,
            )
            .clip(CircleShape)
            .background(bg)
            .then(if (bordered) Modifier.border(1.dp, c.cardBorder, CircleShape) else Modifier)
            .selectable(selected = on, interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab, onClick = onClick)
            .padding(horizontal = horizontal + if (bordered) 1.dp else 0.dp, vertical = vertical + if (bordered) 1.dp else 0.dp),
    ) { Text(label, color = fg, style = designText(size, androidx.compose.ui.text.font.FontWeight.Bold)) }
}

/** The design's switch. */
@Composable
fun Toggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, description: String, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = StockBotTheme.reducedMotion
    val track by animateColorAsState(if (checked) c.accent else c.line, StockBotMotion.timed(reduced, 300, StockBotMotion.CssEase), label = "track")
    val x by animateDpAsState(if (checked) 27.dp else 3.dp, StockBotMotion.timed(reduced, 400, StockBotMotion.Spring), label = "knob")
    Box(
        modifier
            .size(width = 56.dp, height = 32.dp)
            .clip(CircleShape)
            .background(track)
            .toggleable(checked, remember { MutableInteractionSource() }, null, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { contentDescription = description },
    ) {
        Box(
            Modifier
                .offset { IntOffset(x.roundToPx(), 3.dp.roundToPx()) }
                .size(26.dp)
                .cssShadow(ShadowSpec(2.dp, 6.dp, 0.dp, Color(0x44000000)), 13.dp)
                .clip(CircleShape)
                .background(c.card),
        )
    }
}

// ------------------------------------------------------------------------------------------------------------------------- states

/** The amber banner: data that is behind, or the copy kept on the phone. */
@Composable
fun Banner(text: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: () -> Unit = {}) {
    val c = StockBotTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(StockBotShapes.Tile)
            .background(c.warn.copy(alpha = 0.15f))
            .border(1.dp, c.warn.copy(alpha = 0.45f), StockBotShapes.Tile)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(StockIcon.ALERT, c.warn, size = 18.dp)
        Text(text, Modifier.weight(1f), color = c.text, style = designText(13f))
        if (actionLabel != null) {
            Text(
                actionLabel,
                Modifier.pressable(onAction).padding(horizontal = 4.dp, vertical = 6.dp),
                color = c.accent,
                style = designText(13f, androidx.compose.ui.text.font.FontWeight.Bold),
            )
        }
    }
}

/** Nothing to list yet: an icon in a circle, a title and one line. */
@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, icon: StockIcon = StockIcon.LAYERS) {
    val c = StockBotTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(c.chip), contentAlignment = Alignment.Center) {
            Icon(icon, c.accent, size = 32.dp)
        }
        Text(
            title,
            Modifier.padding(top = 14.dp).semantics { heading() },
            color = c.text,
            style = designText(20f, androidx.compose.ui.text.font.FontWeight.Bold, Unbounded, spacing = -0.02f),
            textAlign = TextAlign.Center,
        )
        if (body.isNotEmpty()) Text(body, Modifier.padding(top = 4.dp), color = c.muted, style = StockBotType.Body, textAlign = TextAlign.Center)
    }
}

/** The loading skeleton: four shimmering blocks. */
@Composable
fun SkeletonBlocks() {
    val c = StockBotTheme.colors
    val phase = loop(1100)
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(StockBotSpace.Gap),
    ) {
        listOf(210.dp, 150.dp, 150.dp, 80.dp).forEach { h ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(h)
                    .clip(StockBotShapes.Card)
                    .drawBehind {
                        val length = size.width * 2
                        val start = (phase.value - 1f) * length
                        drawRect(
                            Brush.linearGradient(
                                0.0f to c.chip, 0.25f to c.chip, 0.5f to c.card2, 0.75f to c.chip, 1.0f to c.chip,
                                start = Offset(start, 0f), end = Offset(start + length, 0f), tileMode = TileMode.Repeated,
                            ),
                        )
                    },
            )
        }
    }
}

/** A heading above a list, with a hint on the right. */
@Composable
fun SectionHeader(title: String, hint: String) {
    val c = StockBotTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            title,
            Modifier.alignByBaseline().semantics { heading() },
            color = c.text,
            style = designText(16f, androidx.compose.ui.text.font.FontWeight.Bold, Unbounded, spacing = -0.01f),
        )
        Text(hint, Modifier.alignByBaseline(), color = c.muted, style = StockBotType.Small)
    }
}

/** A centred line with one bold part: "Verdict: not demonstrated". */
@Composable
fun CentredNote(plain: String, modifier: Modifier = Modifier, strong: String = "") {
    val c = StockBotTheme.colors
    val text = androidx.compose.ui.text.buildAnnotatedString {
        append(plain)
        pushStyle(androidx.compose.ui.text.SpanStyle(color = c.text, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
        append(strong)
        pop()
    }
    Text(text, modifier.fillMaxWidth().padding(6.dp), color = c.muted, style = designText(13f), textAlign = TextAlign.Center)
}

/** A labelled value on a tinted tile, two to a row in the detail sheets. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color.Unspecified) {
    val c = StockBotTheme.colors
    Column(
        modifier
            .clip(StockBotShapes.Tile)
            .background(c.chip)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        SmallText(label, Modifier.padding(bottom = 2.dp))
        Text(value, color = if (valueColor == Color.Unspecified) c.text else valueColor, style = designText(15.5f, androidx.compose.ui.text.font.FontWeight.Bold, tabular = true))
    }
}
