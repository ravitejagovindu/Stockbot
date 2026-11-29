package com.stockbot.paper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.stockbot.paper.theme.BlobColors
import com.stockbot.paper.theme.FoilStops
import com.stockbot.paper.theme.Palette
import com.stockbot.paper.theme.StockBotColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The theme's tokens against the "Sunset Gold" design system's table, value for value, in both themes. */
class SunsetThemeTest {

    /** "#140a12" or "rgba(33,18,32,.95)", as the design system writes its tokens, as an ARGB int. */
    private fun argb(css: String): Int {
        if (css.startsWith("#")) return (0xFF000000L or css.substring(1).toLong(16)).toInt()
        val parts = css.removePrefix("rgba(").removeSuffix(")").split(",")
        val (r, g, b) = parts.take(3).map { it.toInt() }
        val a = Math.round(parts[3].toDouble() * 255).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private val tokens: List<Pair<String, (StockBotColors) -> Color>> = listOf(
        "bg" to { it.bg }, "card" to { it.card }, "card2" to { it.card2 }, "text" to { it.text }, "muted" to { it.muted },
        "line" to { it.line }, "accent" to { it.accent }, "accent2" to { it.accent2 }, "gain" to { it.gain }, "loss" to { it.loss },
        "warn" to { it.warn }, "chip" to { it.chip }, "accentInk" to { it.accentInk }, "edge" to { it.edge },
        "heroInk" to { it.heroInk }, "heroInk2" to { it.heroInk2 }, "sheet" to { it.sheet }, "dock" to { it.dock },
        "dockMuted" to { it.dockMuted }, "scrim" to { it.scrim },
    )

    private val dark = listOf(
        "#140a12", "#211220", "#2d1830", "#fff0e6", "#cbaab3", "#3a2338", "#ffb347", "#ff6a3d", "#4ee3a0", "#ff6b88",
        "#ffd166", "#2d1830", "#2a1200", "#b8561a", "#fff0e6", "#dcbcc3", "#1a0d18", "rgba(33,18,32,.95)", "#cbaab3", "rgba(10,0,8,.7)",
    )

    private val light = listOf(
        "#fff1e3", "#fffaf5", "#ffe6d2", "#2c1220", "#715660", "#f2d7c2", "#b45309", "#e2552b", "#0a7a50", "#c21d4a",
        "#96550a", "#ffe2cc", "#ffffff", "#7c3a0a", "#fff0e6", "#e2c4ca", "#fff7ee", "rgba(42,18,34,.96)", "#dcbcc3", "rgba(60,10,30,.45)",
    )

    private fun check(theme: StockBotColors, expected: List<String>) {
        assertEquals(tokens.size, expected.size)
        tokens.zip(expected).forEach { (token, css) ->
            assertEquals(token.first, Integer.toHexString(argb(css)), Integer.toHexString(token.second(theme).toArgb()))
        }
    }

    @Test fun darkTokensAreTheDesignSystems() {
        check(Palette.Dark, dark)
        assertTrue(Palette.Dark.isDark)
    }

    @Test fun lightTokensAreTheDesignSystems() {
        check(Palette.Light, light)
        assertFalse(Palette.Light.isDark)
    }

    @Test fun theStateColourNamedWarningIsTheDesignsWarn() {
        assertEquals(Palette.Dark.warn, Palette.Dark.warning)
        assertEquals(Palette.Light.warn, Palette.Light.warning)
    }

    @Test fun gradientsAreTheDesignSystems() {
        assertEquals(listOf("#ffe6a3", "#ffb347", "#ff8a4a", "#ffd27a").map(::argb), FoilStops.map { it.second.toArgb() })
        assertEquals(listOf(0.0f, 0.4f, 0.7f, 1.0f), FoilStops.map { it.first })
        assertEquals(listOf("#ffc15e", "#ff7a45").map(::argb), BlobColors.map { it.toArgb() })
        assertEquals(argb("#2d1526"), Palette.Dark.heroBaseStart.toArgb())
        assertEquals(argb("#160a14"), Palette.Dark.heroBaseEnd.toArgb())
        assertEquals(argb("#321629"), Palette.Light.heroBaseStart.toArgb())
        assertEquals(argb("#170b15"), Palette.Light.heroBaseEnd.toArgb())
    }
}
