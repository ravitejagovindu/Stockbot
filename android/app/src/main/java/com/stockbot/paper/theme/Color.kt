package com.stockbot.paper.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A box-shadow as the design writes it: offset down [y], softness [blur], [spread] (negative shrinks the shadow). */
@Immutable
data class ShadowSpec(val y: Dp, val blur: Dp, val spread: Dp, val color: Color)

/**
 * "Sunset Gold" colour tokens. The first block is the design system's table (names and values as its Color.kt has them);
 * the second block holds the values the prototype (skin 3b) draws that the table does not list.
 */
@Immutable
data class StockBotColors(
    val bg: Color,
    val card: Color,
    val card2: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val accent2: Color,
    val gain: Color,
    val loss: Color,
    val warn: Color,
    val chip: Color,
    val accentInk: Color,
    val edge: Color,
    val heroInk: Color,
    val heroInk2: Color,
    val sheet: Color,
    val dock: Color,
    val dockMuted: Color,
    val scrim: Color,
    // ---- prototype-only values
    val isDark: Boolean,
    /** 1dp border of cards, round buttons and sheets. */
    val cardBorder: Color,
    /** The soft shadow under cards and heroes. */
    val cardShadow: ShadowSpec,
    /** Fill of the top bar once the screen has scrolled. */
    val topBar: Color,
    /** Warm glow of the hero card, top right and bottom left, over a diagonal base. */
    val heroGlow1: Color,
    val heroGlow2: Color,
    val heroBaseStart: Color,
    val heroBaseEnd: Color,
    val markShadow: ShadowSpec,
    val dockShadow: ShadowSpec,
) {
    /** The name the app's state colours use. */
    val warning: Color get() = warn
}

val SunsetDark = StockBotColors(
    bg = Color(0xFF140A12),
    card = Color(0xFF211220),
    card2 = Color(0xFF2D1830),
    text = Color(0xFFFFF0E6),
    muted = Color(0xFFCBAAB3),
    line = Color(0xFF3A2338),
    accent = Color(0xFFFFB347),
    accent2 = Color(0xFFFF6A3D),
    gain = Color(0xFF4EE3A0),
    loss = Color(0xFFFF6B88),
    warn = Color(0xFFFFD166),
    chip = Color(0xFF2D1830),
    accentInk = Color(0xFF2A1200),
    edge = Color(0xFFB8561A),
    heroInk = Color(0xFFFFF0E6),
    heroInk2 = Color(0xFFDCBCC3),
    sheet = Color(0xFF1A0D18),
    dock = Color(0xF2211220),
    dockMuted = Color(0xFFCBAAB3),
    scrim = Color(0xB30A0008),
    isDark = true,
    cardBorder = Color(0x0DFFFFFF),
    cardShadow = ShadowSpec(18.dp, 34.dp, (-20).dp, Color(0xFF000000)),
    topBar = Color(0xD9140A12),
    heroGlow1 = Color(0x99FF6A3D),
    heroGlow2 = Color(0x66E0206E),
    heroBaseStart = Color(0xFF2D1526),
    heroBaseEnd = Color(0xFF160A14),
    markShadow = ShadowSpec(0.dp, 22.dp, 0.dp, Color(0x88FF8A4A)),
    dockShadow = ShadowSpec(22.dp, 40.dp, (-10).dp, Color(0xFF000000)),
)

val SunsetLight = StockBotColors(
    bg = Color(0xFFFFF1E3),
    card = Color(0xFFFFFAF5),
    card2 = Color(0xFFFFE6D2),
    text = Color(0xFF2C1220),
    muted = Color(0xFF715660),
    line = Color(0xFFF2D7C2),
    accent = Color(0xFFB45309),
    accent2 = Color(0xFFE2552B),
    gain = Color(0xFF0A7A50),
    loss = Color(0xFFC21D4A),
    warn = Color(0xFF96550A),
    chip = Color(0xFFFFE2CC),
    accentInk = Color(0xFFFFFFFF),
    edge = Color(0xFF7C3A0A),
    heroInk = Color(0xFFFFF0E6),
    heroInk2 = Color(0xFFE2C4CA),
    sheet = Color(0xFFFFF7EE),
    dock = Color(0xF52A1222),
    dockMuted = Color(0xFFDCBCC3),
    scrim = Color(0x733C0A1E),
    isDark = false,
    cardBorder = Color(0xFFFFFFFF),
    cardShadow = ShadowSpec(18.dp, 32.dp, (-22).dp, Color(0x77B45309)),
    topBar = Color(0xE0FFF1E3),
    heroGlow1 = Color(0xBBFF6A3D),
    heroGlow2 = Color(0x77E0206E),
    heroBaseStart = Color(0xFF321629),
    heroBaseEnd = Color(0xFF170B15),
    markShadow = ShadowSpec(6.dp, 16.dp, (-6).dp, Color(0x99FF7A45)),
    dockShadow = ShadowSpec(22.dp, 40.dp, (-14).dp, Color(0x887C3A0A)),
)

val LocalStockBotColors = staticCompositionLocalOf { SunsetDark }

/** Gold foil used for hero numbers (stops as in the design: 0, 40, 70 and 100 percent). */
val FoilStops = arrayOf(
    0.0f to Color(0xFFFFE6A3), 0.4f to Color(0xFFFFB347), 0.7f to Color(0xFFFF8A4A), 1.0f to Color(0xFFFFD27A),
)

val FoilBrush = Brush.linearGradient(*FoilStops)

/** Gold to coral, used on the active tab blob and the slide knob. */
val BlobColors = listOf(Color(0xFFFFC15E), Color(0xFFFF7A45))
val BlobBrush = Brush.linearGradient(BlobColors)

/** Text and icons on the blob. */
val BlobInk = Color(0xFF2A1200)

/** The app mark (top bar and splash). */
val MarkColors = listOf(Color(0xFFFFB347), Color(0xFFFF5A3A))

/** The two soft glows behind every screen. */
val ScreenGlow1 = Color(0x40FF8A4A)
val ScreenGlow2 = Color(0x26E0206E)

/** The dot in "Signal day", and its grey twin on a quiet day. */
val LiveDot = Color(0xFF46E6A8)
val QuietDot = Color(0xFFB7B7C9)
