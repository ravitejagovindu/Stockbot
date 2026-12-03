package com.stockbot.paper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The prototype's icon set, drawn from the same 24 x 24 stroke paths (1.8 wide, round ends). No icon library. */
enum class Ico(
    internal val paths: List<String>,
    internal val circles: List<Triple<Float, Float, Float>> = emptyList(),
    internal val rect: FloatArray? = null,           // x, y, w, h, radius
    internal val dot: Triple<Float, Float, Float>? = null, // filled circle
) {
    BOLT(listOf("M13 2L4 14h7l-1 8 9-12h-7z")),
    WALLET(
        listOf("M3 7a2 2 0 0 1 2-2h12v3", "M3 7v11a2 2 0 0 0 2 2h14a1 1 0 0 0 1-1V9a1 1 0 0 0-1-1H5a2 2 0 0 1-2-1z"),
        circles = listOf(Triple(16.5f, 14f, 1.1f)),
    ),
    LAYERS(listOf("M12 3l9 5-9 5-9-5z", "M3 13l9 5 9-5")),
    SWAP(listOf("M7 4L3 8l4 4", "M3 8h14", "M17 20l4-4-4-4", "M21 16H7")),
    PULSE(listOf("M3 12h4l3-8 4 16 3-8h4")),
    LINK(listOf("M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1", "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")),
    REFRESH(listOf("M20 11a8 8 0 0 0-14.9-3M4 4v4h4", "M4 13a8 8 0 0 0 14.9 3M20 20v-4h-4")),
    CLOSE(listOf("M6 6l12 12M18 6L6 18")),
    CHECK(listOf("M5 13l4 4 10-10")),
    ALERT(listOf("M12 3l10 18H2z", "M12 10v5M12 18v.4")),
    SUN(
        listOf("M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M19.1 4.9l-1.4 1.4M6.3 17.7l-1.4 1.4"),
        circles = listOf(Triple(12f, 12f, 4f)),
    ),
    MOON(listOf("M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z")),
    CHEV(listOf("M9 6l6 6-6 6")),
    BACK(listOf("M15 6l-6 6 6 6")),
    LOCK(listOf("M8 11V8a4 4 0 0 1 8 0v3"), rect = floatArrayOf(5f, 11f, 14f, 9f, 2f)),
    CLOCK(listOf("M12 7v5l3 2"), circles = listOf(Triple(12f, 12f, 9f))),
    WAIT(listOf("M9 9v6M15 9v6"), circles = listOf(Triple(12f, 12f, 9f))),
    CAL(listOf("M3 10h18M8 3v4M16 3v4"), rect = floatArrayOf(3f, 5f, 18f, 16f, 3f)),
    MARK(listOf("M4 17l5-5 4 3 7-8"), dot = Triple(20f, 7f, 1.6f)),
}

private val parsed = HashMap<String, Path>()
private fun pathOf(d: String): Path = parsed.getOrPut(d) { PathParser().parsePathString(d).toPath() }

@Composable
fun Icon(ico: Ico, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier, strokeWidth: Float = 1.8f) {
    val paths = remember(ico) { ico.paths.map { pathOf(it) } }
    Canvas(modifier.size(size)) {
        val s = this.size.width / 24f
        scale(s, s, pivot = Offset.Zero) {
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            paths.forEach { drawPath(it, tint, style = stroke) }
            ico.circles.forEach { (x, y, r) -> drawCircle(tint, r, Offset(x, y), style = stroke) }
            ico.rect?.let { r ->
                drawRoundRect(tint, Offset(r[0], r[1]), Size(r[2], r[3]), CornerRadius(r[4]), style = stroke)
            }
            ico.dot?.let { (x, y, r) -> drawCircle(tint, r, Offset(x, y)) }
        }
    }
}
