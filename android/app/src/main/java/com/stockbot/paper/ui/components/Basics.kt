package com.stockbot.paper.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.theme.FoilColors
import com.stockbot.paper.theme.FoilStops
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotColors
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotShapes
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.max
import kotlin.math.min

// ------------------------------------------------------------------------------------------------------------------ small helpers

/** The prototype's `color-mix(in srgb, a p%, b)`: [p] of [a] over [b]. */
fun mix(a: Color, p: Float, b: Color): Color = lerp(b, a, p)

/** Soft drop shadow, like CSS `box-shadow: 0 dy blur spread color`. */
fun Modifier.softShadow(color: Color, corner: Dp, blur: Dp = 34.dp, dy: Dp = 18.dp, spread: Dp = (-20).dp): Modifier = drawBehind {
    if (color.alpha == 0f) return@drawBehind
    val fp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    fp.color = color.toArgb()
    val b = blur.toPx()
    if (b > 0f) fp.maskFilter = BlurMaskFilter(b, BlurMaskFilter.Blur.NORMAL)
    val s = spread.toPx()
    val r = (corner.toPx() + s).coerceAtLeast(0f)
    drawIntoCanvas { c ->
        c.nativeCanvas.drawRoundRect(-s, dy.toPx() - s, size.width + s, size.height + dy.toPx() + s, r, r, fp)
    }
}

/** Press feedback: scale 0.975 and spring back (cards), as the prototype's `button.card:active`. */
@Composable
fun Modifier.pressable(source: MutableInteractionSource, scaleTo: Float = 0.975f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val s by animateFloatAsState(if (pressed && !reduced) scaleTo else 1f, tween(StockBotMotion.Press), label = "press")
    return this.graphicsLayer { scaleX = s; scaleY = s }
}

/** Pairs a stagger order to composition order so each item of a screen rises 85 ms after the one before. Read once per item. */
class Stagger {
    private var n = 0
    fun next(): Int = min(n++, 10)
}

@Composable
fun rememberStagger(key: Any? = Unit): Stagger = remember(key) { Stagger() }

/**
 * Entry animation of every item on a screen: it swoops in from the right and fades in over 0.8 s, 85 ms after the one before.
 * The prototype also skews it by 6 degrees, which Compose cannot do on a layer; nothing else is dropped.
 */
@Composable
fun Modifier.enter(stagger: Stagger): Modifier {
    val reduced = LocalReducedMotion.current
    val index = remember { stagger.next() }
    val density = LocalDensity.current
    val p = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) p.snapTo(1f) else {
            delay((index * StockBotMotion.Stagger + 60).toLong())
            p.animateTo(1f, tween(800, easing = StockBotMotion.Ease))
        }
    }
    val dx = with(density) { 40.dp.toPx() }
    return this.graphicsLayer {
        val v = p.value
        alpha = v.coerceIn(0f, 1f)
        translationX = (1f - v) * dx
    }
}

// ------------------------------------------------------------------------------------------------------------------ cards and chips

/** A card: 28dp corners, 16dp padding, 1dp edge, soft shadow. With [onClick] it presses in and is a button. */
@Composable
fun SbCard(
    modifier: Modifier = Modifier,
    shape: Shape = StockBotShapes.Card,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = StockBotTheme.colors
    val src = remember { MutableInteractionSource() }
    var m = modifier
        .fillMaxWidth()
    if (onClick != null) m = m.pressable(src)
    m = m
        .softShadow(c.shadow, 28.dp)
        .clip(shape)
        .background(c.card)
        .border(1.dp, c.cardBorder, shape)
    if (onClick != null) m = m.clickable(interactionSource = src, indication = null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    Column(m.padding(padding), content = content)
}

@Composable
fun Chip(text: String, modifier: Modifier = Modifier, bg: Color = StockBotTheme.colors.chip, fg: Color = StockBotTheme.colors.muted) {
    Text(
        text,
        style = TextStyle(fontFamily = StockBotType.Chip.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.clip(CircleShape).background(bg).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** The two-letter symbol badge: rounded square (14dp, per the design system), gold letters, 1.5dp gold ring at half strength. */
@Composable
fun Monogram(symbol: String, size: Dp = 42.dp, fontSize: TextUnitSp = 14.sp, modifier: Modifier = Modifier, circle: Boolean = false) {
    val c = StockBotTheme.colors
    val shape: Shape = if (circle) CircleShape else StockBotShapes.Monogram
    val letters = com.stockbot.paper.format.DesignFormat.monogram(symbol)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(c.chip)
            .border(1.5.dp, c.accent.copy(alpha = 0.5f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(letters, style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = fontSize), color = c.accent, maxLines = 1)
    }
}

typealias TextUnitSp = androidx.compose.ui.unit.TextUnit

/** The round gold avatar (top bar and profile sheet). */
@Composable
fun Avatar(letter: String, size: Dp, fontSize: TextUnitSp, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Box(
        modifier
            .size(size)
            .drawBehind {
                drawCircle(c.edge, radius = this.size.minDimension / 2f, center = Offset(this.size.width / 2f, this.size.height / 2f + 3.dp.toPx()))
            }
            .clip(CircleShape)
            .background(com.stockbot.paper.theme.BlobBrush),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = fontSize), color = Color(0xFF2A1200))
    }
}

// ------------------------------------------------------------------------------------------------------------------ buttons

/** Raised pill button: 4dp bottom edge, moves down 3dp when pressed. */
@Composable
fun RaisedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = StockBotTheme.colors
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) 3.dp else 0.dp, tween(StockBotMotion.Press), label = "drop")
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp + 4.dp)
            .alpha(if (enabled) 1f else 0.6f)
            .semantics { if (!enabled) disabled() },
    ) {
        Box(Modifier.fillMaxWidth().height(56.dp).offset(y = 4.dp).background(c.edge, CircleShape))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .offset(y = drop)
                .background(c.accent, CircleShape)
                .clickable(enabled = enabled, interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Text(text, style = StockBotType.Button, color = c.accentInk) }
    }
}

/** A small raised pill (the Retry button of the error and stale states, the "Back to cards" pill). */
@Composable
fun SmallPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val c = StockBotTheme.colors
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(StockBotMotion.Press), label = "drop")
    Box(modifier.height(48.dp).clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick).semantics { if (description != null) contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(Modifier.offset(y = 3.dp).clip(CircleShape).background(mix(c.edge, 0.45f, c.bg))) {
            Row(Modifier.padding(horizontal = 15.dp, vertical = 9.dp).alpha(0f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
        Row(
            Modifier.offset(y = drop).clip(CircleShape).background(c.chip).padding(horizontal = 15.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/** Round icon button (prototype `.ib`): 44dp face with a raised 3dp edge inside a 48dp hit area. */
@Composable
fun IconBtn(
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    face: Dp = 44.dp,
    enabled: Boolean = true,
    spin: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = StockBotTheme.colors
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(StockBotMotion.Press), label = "drop")
    val reduced = LocalReducedMotion.current
    val rot = if (spin && !reduced) {
        val t = rememberInfiniteTransition(label = "spin")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "rot").value
    } else 0f
    Box(
        modifier
            .size(maxOf(48.dp, face))
            .alpha(if (enabled) 1f else 0.3f)
            .clickable(enabled = enabled, interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(face).offset(y = 3.dp - 0.dp).background(mix(c.edge, 0.45f, c.bg), CircleShape))
        Box(
            Modifier.size(face).offset(y = drop).clip(CircleShape).background(c.card).border(1.dp, c.cardBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.graphicsLayer { rotationZ = rot }, contentAlignment = Alignment.Center, content = content)
        }
    }
}

// ------------------------------------------------------------------------------------------------------------------ segmented pills

/** The pill track with a selected pill (1M/All, All/Wins/Losses, Cards/List, Dark/Light). Each segment is a 48dp-high touch target. */
@Composable
fun Pills(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    groupDescription: String? = null,
    stretch: Boolean = false,
    hPad: Dp = 13.dp,
    vPad: Dp = 5.dp,
    fontSize: TextUnitSp = 12.sp,
    trackHeight: Dp = 0.dp,
) {
    val c = StockBotTheme.colors
    Row(
        modifier
            .height(48.dp)
            .drawBehind {
                val h = (trackHeight.takeIf { it > 0.dp } ?: (fontSize.toDp() * 1.3f + vPad * 2 + 6.dp)).toPx()
                drawRoundRect(c.chip, Offset(0f, (size.height - h) / 2f), Size(size.width, h), CornerRadius(h / 2f))
            }
            .padding(horizontal = 0.dp)
            .semantics { if (groupDescription != null) contentDescription = groupDescription },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                (if (stretch) Modifier.weight(1f) else Modifier)
                    .height(48.dp)
                    .clickable(role = Role.RadioButton, interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) }
                    .semantics { this.selected = on },
                contentAlignment = Alignment.Center,
            ) {
                val bg by animateFloatAsState(if (on) 1f else 0f, tween(250), label = "pill")
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .then(if (on) Modifier.drawBehind {
                            drawRoundRect(c.edge, Offset(0f, 4.dp.toPx() * bg), Size(size.width, size.height), CornerRadius(size.height / 2f))
                        } else Modifier)
                        .clip(CircleShape)
                        .background(if (on) c.accent else Color.Transparent)
                        .padding(horizontal = hPad, vertical = vPad)
                        .then(if (stretch) Modifier.fillMaxWidth() else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = TextStyle(fontFamily = StockBotType.Button.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = fontSize), color = if (on) c.accentInk else c.muted, maxLines = 1)
                }
            }
        }
    }
}

/** The larger filter chips (All, Wins, Losses). */
@Composable
fun FilterChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .height(48.dp)
                    .clickable(role = Role.RadioButton, interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) }
                    .semantics { this.selected = on },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .then(if (on) Modifier.drawBehind {
                            drawRoundRect(c.edge, Offset(0f, 4.dp.toPx()), this.size, CornerRadius(this.size.height / 2f))
                        } else Modifier)
                        .clip(CircleShape)
                        .background(if (on) c.accent else c.chip)
                        .border(1.dp, c.cardBorder, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                ) {
                    Text(label, style = TextStyle(fontFamily = StockBotType.Button.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp), color = if (on) c.accentInk else c.muted)
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------------ text

/** Gold foil number. The gradient slides across the digits over 7 s; still when motion is reduced. */
@Composable
fun FoilText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    var wPx by remember { mutableIntStateOf(0) }
    val phase = if (reduced) 0f else rememberInfiniteTransition(label = "foil").animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "foil").value
    val w = (if (wPx > 0) wPx else 400) * 2.2f
    val brush = Brush.linearGradient(
        colorStops = arrayOf(FoilStops[0] to FoilColors[0], FoilStops[1] to FoilColors[1], FoilStops[2] to FoilColors[2], FoilStops[3] to FoilColors[3]),
        start = Offset(-phase * w, 0f), end = Offset(-phase * w + w, 0f), tileMode = TileMode.Repeated,
    )
    Text(text, style = style.copy(brush = brush), modifier = modifier, maxLines = 1, onTextLayout = { wPx = it.size.width })
}

/** A number that counts up once (1.1 s, after 0.3 s) the first time it is shown, then follows the value. */
@Composable
fun countUp(target: Double): Double {
    val reduced = LocalReducedMotion.current
    var done by remember { mutableStateOf(reduced) }
    val p = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!done) {
            delay(300)
            p.animateTo(1f, tween(StockBotMotion.CountUp, easing = StockBotMotion.CountEase))
            done = true
        }
    }
    return if (done) target else target * p.value
}

// ------------------------------------------------------------------------------------------------------------------ hero

/** A hero card: dark plum base with two warm glows, a dot grid and a gold edge. The same in light and dark mode. */
@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = StockBotShapes.Hero,
    padding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(horizontal = 22.dp, vertical = 24.dp),
    borderAlpha: Float = 0.38f,
    shadow: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = StockBotTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .then(if (shadow) Modifier.softShadow(c.shadow, 34.dp) else Modifier)
            .clip(shape)
            .drawBehind { drawHero(c) }
            .border(1.dp, c.accent.copy(alpha = borderAlpha), shape)
            .padding(padding),
        content = content,
    )
}

private fun DrawScope.drawHero(c: StockBotColors) {
    val w = size.width
    val h = size.height
    // linear-gradient(150deg, top, bottom)
    val a = Math.toRadians(150.0)
    val dx = sin(a).toFloat()
    val dy = -cos(a).toFloat()
    val len = kotlin.math.abs(w * dx) + kotlin.math.abs(h * dy)
    val cx = w / 2f
    val cy = h / 2f
    drawRect(
        Brush.linearGradient(
            listOf(c.heroBaseTop, c.heroBaseBottom),
            start = Offset(cx - dx * len / 2f, cy - dy * len / 2f),
            end = Offset(cx + dx * len / 2f, cy + dy * len / 2f),
        ),
    )
    fun glow(rx: Float, ry: Float, ox: Float, oy: Float, color: Color) {
        val center = Offset(ox, oy)
        scale(1f, ry / rx, pivot = center) {
            drawCircle(Brush.radialGradient(0f to color, 0.7f to Color.Transparent, center = center, radius = rx), radius = rx, center = center)
        }
    }
    glow(300.dp.toPx(), 220.dp.toPx(), w, -0.1f * h, c.heroGlowA)
    glow(260.dp.toPx(), 200.dp.toPx(), -0.05f * w, 1.15f * h, c.heroGlowB)
    // dot grid: radial-gradient(rgba(255,255,255,.08) 1.2px, transparent 1.6px) every 14dp
    val step = 14.dp.toPx()
    val pts = ArrayList<Offset>()
    var y = step / 2f
    while (y < h) {
        var x = step / 2f
        while (x < w) {
            pts.add(Offset(x, y))
            x += step
        }
        y += step
    }
    drawPoints(pts, androidx.compose.ui.graphics.PointMode.Points, Color.White.copy(alpha = 0.08f), 2.6.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
}

/** The pulsing live dot. [quiet] is the grey one. */
@Composable
fun LiveDot(quiet: Boolean = false) {
    val reduced = LocalReducedMotion.current
    val color = if (quiet) Color(0xFFB7B7C9) else Color(0xFF46E6A8)
    val t = rememberInfiniteTransition(label = "pulse")
    val p = if (reduced) 0f else t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "p").value
    Box(Modifier.size(8.dp).drawBehind {
        drawCircle(color.copy(alpha = 0.7f * (1f - p)), radius = size.minDimension / 2f * (0.8f + 1.4f * p))
        drawCircle(color, radius = size.minDimension / 2f)
    })
}

/** The label row at the top of a hero: pulsing dot and upper-case text. */
@Composable
fun LiveLabel(text: String, quiet: Boolean = false) {
    val c = StockBotTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LiveDot(quiet)
        Text(text.uppercase(), style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.05.sp * 12), color = c.heroInk)
    }
}

/** Small upper-case label in a hero. */
@Composable
fun HeroLabel(text: String) {
    Text(text.uppercase(), style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, letterSpacing = 0.72.sp), color = StockBotTheme.colors.heroInk2)
}

/** Paragraph in a hero. */
@Composable
fun HeroText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = TextStyle(fontFamily = StockBotType.Body.fontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp), color = StockBotTheme.colors.heroInk2, modifier = modifier)
}

/** The footer figures of a hero: a hairline, then labelled values. */
@Composable
fun HeroStats(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.padding(top = 18.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.22f)))
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), content = content)
    }
}

@Composable
fun HeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.Medium, fontSize = 11.5.sp), color = StockBotTheme.colors.heroInk2)
        Text(value, style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, fontFeatureSettings = "tnum"), color = StockBotTheme.colors.heroInk)
    }
}

/** A pill on a hero. [up] is the gold one. */
@Composable
fun HeroPill(text: String, up: Boolean = false) {
    val c = StockBotTheme.colors
    Text(
        text,
        style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, fontFeatureSettings = "tnum"),
        color = if (up) c.accentInk else c.heroInk,
        modifier = Modifier.clip(CircleShape).background(if (up) c.accent else Color.White.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

// ------------------------------------------------------------------------------------------------------------------ states

/** Empty state: round chip with an icon, a title and one line. */
@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(c.chip), contentAlignment = Alignment.Center) { Icon(Ico.LAYERS, c.accent, 32.dp) }
        Text(title, style = StockBotType.EmptyTitle, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp))
        Text(body, style = StockBotType.Body, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

/** The tinted caution card (data behind, kept copy, corporate action). [action] adds a Retry on the right. */
@Composable
fun StaleCard(text: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    val c = StockBotTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(mix(c.warn, 0.15f, Color.Transparent))
            .border(1.dp, mix(c.warn, 0.45f, Color.Transparent), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Ico.ALERT, c.warn, 18.dp)
        Text(text, style = TextStyle(fontFamily = StockBotType.Body.fontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp), color = c.text, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                style = StockBotType.Button,
                color = c.accent,
                modifier = Modifier.heightIn48().clickable(role = Role.Button, onClick = onAction).padding(horizontal = 6.dp),
            )
        }
    }
}

private fun Modifier.heightIn48(): Modifier = this.then(Modifier.height(48.dp)).then(Modifier.wrapCenter())
private fun Modifier.wrapCenter(): Modifier = this.then(Modifier.padding(0.dp))

/** The shimmering placeholder blocks shown while a screen loads. */
@Composable
fun SkeletonBlock(height: Dp, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val phase = if (reduced) 0f else rememberInfiniteTransition(label = "sk").animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "sk").value
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(StockBotShapes.Card)
            .drawBehind {
                val w = size.width * 2f
                val x0 = -phase * w
                drawRect(Brush.linearGradient(listOf(c.chip, c.card2, c.chip), start = Offset(x0, 0f), end = Offset(x0 + w / 2f * 2f, 0f), tileMode = TileMode.Repeated))
            },
    )
}

/** Loading state: the four skeleton blocks of the prototype (210, 150, 150 and 80 dp). */
@Composable
fun LoadingSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeletonBlock(210.dp)
        SkeletonBlock(150.dp)
        SkeletonBlock(150.dp)
        SkeletonBlock(80.dp)
    }
}

@Composable
fun Modifier.sizeFill(): Modifier = this.fillMaxSize()
