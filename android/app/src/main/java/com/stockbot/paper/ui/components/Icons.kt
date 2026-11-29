package com.stockbot.paper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The prototype's line icons: 24x24 paths, drawn with a 1.8 round stroke. [dot] is the one filled part (the app mark). */
enum class StockIcon(val path: String, val dot: String? = null) {
    BOLT("M13 2L4 14h7l-1 8 9-12h-7z"),
    WALLET(
        "M3 7a2 2 0 0 1 2-2h12v3 M3 7v11a2 2 0 0 0 2 2h14a1 1 0 0 0 1-1V9a1 1 0 0 0-1-1H5a2 2 0 0 1-2-1z " +
            "M15.4 14a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z",
    ),
    LAYERS("M12 3l9 5-9 5-9-5z M3 13l9 5 9-5"),
    SWAP("M7 4L3 8l4 4 M3 8h14 M17 20l4-4-4-4 M21 16H7"),
    PULSE("M3 12h4l3-8 4 16 3-8h4"),
    LINK("M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1 M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"),
    REFRESH("M20 11a8 8 0 0 0-14.9-3M4 4v4h4 M4 13a8 8 0 0 0 14.9 3M20 20v-4h-4"),
    CLOSE("M6 6l12 12M18 6L6 18"),
    CHECK("M5 13l4 4 10-10"),
    ALERT("M12 3l10 18H2z M12 10v5M12 18v.4"),
    CHEVRON("M9 6l6 6-6 6"),
    BACK("M15 6l-6 6 6 6"),
    LOCK("M7 11h10a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2z M8 11V8a4 4 0 0 1 8 0v3"),
    CLOCK("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z M12 7v5l3 2"),
    WAIT("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z M9 9v6M15 9v6"),
    MARK("M4 17l5-5 4 3 7-8", dot = "M18.4 7a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z"),
}

private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

/** Decorative by default: the control that holds an icon carries the content description. */
@Composable
fun Icon(icon: StockIcon, color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val path = remember(icon) { parse(icon.path) }
    val dot = remember(icon) { icon.dot?.let(::parse) }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, color, style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (dot != null) {
                drawPath(dot, color)
                drawPath(dot, color, style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
