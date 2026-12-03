package com.stockbot.paper.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Sunset Gold colour tokens (the designer's Color.kt, dark and light). The first twenty values are the design system's own table;
 * [isDark] and the last six are the prototype's extra surface values (card border, top bar, shadow, hero glows).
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
    val sheet: Color,
    val heroInk: Color,
    val heroInk2: Color,
    val dock: Color,
    val dockMuted: Color,
    val scrim: Color,
    val isDark: Boolean = true,
    /** The 1dp edge on cards (prototype --cb). */
    val cardBorder: Color = Color.Transparent,
    /** The top bar once the screen is scrolled (prototype --tbbg). */
    val topBar: Color = Color.Transparent,
    /** Card shadow tint (prototype --shadow). */
    val shadow: Color = Color.Black,
    val heroGlowA: Color = Color.Transparent,
    val heroGlowB: Color = Color.Transparent,
    val heroBaseTop: Color = Color.Transparent,
    val heroBaseBottom: Color = Color.Transparent,
)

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
    sheet = Color(0xFF1A0D18),
    heroInk = Color(0xFFFFF0E6),
    heroInk2 = Color(0xFFDCBCC3),
    dock = Color(0xF2211220),
    dockMuted = Color(0xFFCBAAB3),
    scrim = Color(0xB30A0008),
    isDark = true,
    cardBorder = Color(0x0DFFFFFF),
    topBar = Color(0xD9140A12),
    shadow = Color(0xFF000000),
    heroGlowA = Color(0x99FF6A3D),
    heroGlowB = Color(0x66E0206E),
    heroBaseTop = Color(0xFF2D1526),
    heroBaseBottom = Color(0xFF160A14),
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
    sheet = Color(0xFFFFF7EE),
    heroInk = Color(0xFFFFF0E6),
    heroInk2 = Color(0xFFE2C4CA),
    dock = Color(0xF52A1222),
    dockMuted = Color(0xFFDCBCC3),
    scrim = Color(0x733C0A1E),
    isDark = false,
    cardBorder = Color(0xFFFFFFFF),
    topBar = Color(0xE0FFF1E3),
    shadow = Color(0x77B45309),
    heroGlowA = Color(0xBBFF6A3D),
    heroGlowB = Color(0x77E0206E),
    heroBaseTop = Color(0xFF321629),
    heroBaseBottom = Color(0xFF170B15),
)

val LocalStockBotColors = staticCompositionLocalOf { SunsetDark }

/** Gold foil used for hero numbers. */
val FoilColors = listOf(Color(0xFFFFE6A3), Color(0xFFFFB347), Color(0xFFFF8A4A), Color(0xFFFFD27A))
val FoilStops = floatArrayOf(0f, 0.4f, 0.7f, 1f)

val FoilBrush = Brush.linearGradient(
    0f to FoilColors[0], 0.4f to FoilColors[1], 0.7f to FoilColors[2], 1f to FoilColors[3],
)

/** Gold to coral, used on the active tab blob, the slide knob, the mark and the avatar. */
val BlobBrush = Brush.linearGradient(listOf(Color(0xFFFFC15E), Color(0xFFFF7A45)))

/** The logo mark and avatar gradient (prototype --mkbg). */
val MarkBrush = Brush.linearGradient(listOf(Color(0xFFFFB347), Color(0xFFFF5A3A)))

/** Hero card base colour. The two glows are layered over it in the hero composable. */
fun heroBrush(dark: Boolean): Brush = if (dark)
    Brush.linearGradient(listOf(Color(0xFF2D1526), Color(0xFF160A14)))
else
    Brush.linearGradient(listOf(Color(0xFF321629), Color(0xFF170B15)))
