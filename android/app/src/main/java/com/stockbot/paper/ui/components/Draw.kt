package com.stockbot.paper.ui.components

import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stockbot.paper.theme.ShadowSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The start and end of a CSS linear gradient at [angleDeg] (180 points down, 90 right) over a box of [size]. */
fun cssGradientLine(angleDeg: Float, size: Size): Pair<Offset, Offset> {
    val a = angleDeg * PI.toFloat() / 180f
    val dx = sin(a)
    val dy = -cos(a)
    val length = abs(size.width * dx) + abs(size.height * dy)
    val c = Offset(size.width / 2, size.height / 2)
    val half = Offset(dx * length / 2, dy * length / 2)
    return (c - half) to (c + half)
}

/** A CSS `linear-gradient(angle, stops...)` as a brush that sizes itself to whatever it paints. */
class CssLinearBrush(private val angleDeg: Float, private val stops: List<Pair<Float, Color>>) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val (from, to) = cssGradientLine(angleDeg, size)
        return LinearGradientShader(from, to, stops.map { it.second }, stops.map { it.first }, TileMode.Clamp)
    }

    override fun equals(other: Any?) = other is CssLinearBrush && other.angleDeg == angleDeg && other.stops == stops
    override fun hashCode() = 31 * angleDeg.hashCode() + stops.hashCode()
}

/** The same with evenly spaced colours. */
fun cssLinear(angleDeg: Float, colors: List<Color>): CssLinearBrush =
    CssLinearBrush(angleDeg, colors.mapIndexed { i, c -> (if (colors.size == 1) 0f else i / (colors.size - 1f)) to c })

/** CSS `radial-gradient(rx ry at center, color, transparent 70%)`: an elliptical glow. */
fun DrawScope.ellipseGlow(color: Color, center: Offset, rx: Float, ry: Float, end: Float = 0.7f) {
    if (rx <= 0f || ry <= 0f) return
    scale(1f, ry / rx, pivot = center) {
        drawCircle(
            Brush.radialGradient(0f to color, end to color.copy(alpha = 0f), 1f to color.copy(alpha = 0f), center = center, radius = rx),
            radius = rx,
            center = center,
        )
    }
}

/** Draws a CSS box-shadow for a rounded rectangle of the current size (or [bounds]). */
fun DrawScope.boxShadow(shadow: ShadowSpec, corner: Float, bounds: Rect = Rect(Offset.Zero, size)) {
    // Blur on a hardware canvas needs Android 9; older phones simply have no soft shadow.
    if (Build.VERSION.SDK_INT < 28 || shadow.color.alpha == 0f) return
    val spread = shadow.spread.toPx()
    val blur = shadow.blur.toPx()
    val y = shadow.y.toPx()
    val r = Rect(bounds.left - spread, bounds.top - spread + y, bounds.right + spread, bounds.bottom + spread + y)
    if (r.width <= 0f || r.height <= 0f) return
    val paint = Paint()
    val frame = paint.asFrameworkPaint()
    frame.isAntiAlias = true
    frame.color = shadow.color.toArgb()
    // A CSS blur radius b is a Gaussian with sigma b/2; Android's mask filter has sigma = 0.57735 r + 0.5.
    val radius = ((blur / 2f - 0.5f) / 0.57735f)
    if (radius > 0f) frame.maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
    val c = (corner.coerceAtMost(min(bounds.width, bounds.height) / 2) + spread).coerceAtLeast(0f)
    // The shadow is only seen outside the box (a translucent box must not show it through).
    val own = Path().apply {
        val k = corner.coerceAtMost(min(bounds.width, bounds.height) / 2)
        addRoundRect(RoundRect(bounds, CornerRadius(k)))
    }
    clipPath(own, ClipOp.Difference) {
        drawIntoCanvas { it.drawRoundRect(r.left, r.top, r.right, r.bottom, c, c, paint) }
    }
}

fun Modifier.cssShadow(shadow: ShadowSpec, corner: Dp): Modifier = drawBehind { boxShadow(shadow, corner.toPx()) }

/** The raised bottom edge of the design's buttons: the same shape [depth] lower, in [color]. Shadows are listed front to back in CSS, so this is drawn after any soft glow. */
fun Modifier.raisedEdge(color: Color, depth: Dp, corner: Dp = 999.dp, glow: ShadowSpec? = null): Modifier = drawBehind {
    val r = corner.toPx().coerceAtMost(min(size.width, size.height) / 2)
    if (glow != null) boxShadow(glow, r)
    val d = depth.toPx()
    if (d > 0f) {
        val own = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(r))) }
        clipPath(own, ClipOp.Difference) {
            drawRoundRect(color, topLeft = Offset(0f, d), size = size, cornerRadius = CornerRadius(r))
        }
    }
}

/** Mixes [a] over [b] like CSS `color-mix(in srgb, a p%, b)` for opaque colours. */
fun mix(a: Color, b: Color, p: Float): Color = Color(
    red = a.red * p + b.red * (1 - p),
    green = a.green * p + b.green * (1 - p),
    blue = a.blue * p + b.blue * (1 - p),
    alpha = a.alpha * p + b.alpha * (1 - p),
)

/**
 * Gives one line of text the design's line box, [size]sp times [factor], also when that is tighter than the font's own
 * metrics (Android would otherwise keep the taller font box and push everything below down).
 */
fun Modifier.lineBox(size: Float, factor: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val height = (size.sp.toPx() * factor).roundToInt()
    layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
}
