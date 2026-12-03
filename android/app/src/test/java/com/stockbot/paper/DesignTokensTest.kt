package com.stockbot.paper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.stockbot.paper.theme.StockBotColors
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.SunsetDark
import com.stockbot.paper.theme.SunsetLight
import com.stockbot.paper.theme.reducedMotionFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The theme tokens equal the hex values of the designer's design system (the T table of "StockBot Paper . Design System (Sunset Gold)"), in both looks. */
class DesignTokensTest {
    /** "#rrggbb" or "rgba(r,g,b,a)" in the design's own notation to an ARGB int, rounding the alpha like the design page's Kotlin generator does. */
    private fun argb(spec: String): Int {
        Regex("^#([0-9a-fA-F]{6})$").matchEntire(spec)?.let { return (0xFF000000L or it.groupValues[1].toLong(16)).toInt() }
        val m = Regex("^rgba\\((\\d+),(\\d+),(\\d+),([0-9.]+)\\)$").matchEntire(spec) ?: error("bad spec $spec")
        val a = Math.round(m.groupValues[4].toDouble() * 255).toInt()
        return (a shl 24) or (m.groupValues[1].toInt() shl 16) or (m.groupValues[2].toInt() shl 8) or m.groupValues[3].toInt()
    }

    private fun check(name: String, spec: String, actual: Color) = assertEquals("$name should be $spec", argb(spec), actual.toArgb())

    private fun checkAll(t: Map<String, String>, c: StockBotColors) {
        check("bg", t.getValue("bg"), c.bg)
        check("card", t.getValue("card"), c.card)
        check("card2", t.getValue("card2"), c.card2)
        check("text", t.getValue("text"), c.text)
        check("muted", t.getValue("muted"), c.muted)
        check("line", t.getValue("line"), c.line)
        check("accent", t.getValue("accent"), c.accent)
        check("accent2", t.getValue("accent2"), c.accent2)
        check("gain", t.getValue("gain"), c.gain)
        check("loss", t.getValue("loss"), c.loss)
        check("warn", t.getValue("warn"), c.warn)
        check("chip", t.getValue("chip"), c.chip)
        check("accentInk", t.getValue("accentInk"), c.accentInk)
        check("edge", t.getValue("edge"), c.edge)
        check("sheet", t.getValue("sheet"), c.sheet)
        check("heroInk", t.getValue("heroInk"), c.heroInk)
        check("heroInk2", t.getValue("heroInk2"), c.heroInk2)
        check("dock", t.getValue("dock"), c.dock)
        check("dockMuted", t.getValue("dockMuted"), c.dockMuted)
        check("scrim", t.getValue("scrim"), c.scrim)
    }

    @Test fun darkTokensMatchTheDesignSystem() {
        checkAll(
            mapOf(
                "bg" to "#140a12", "card" to "#211220", "card2" to "#2d1830", "text" to "#fff0e6", "muted" to "#cbaab3", "line" to "#3a2338",
                "accent" to "#ffb347", "accent2" to "#ff6a3d", "gain" to "#4ee3a0", "loss" to "#ff6b88", "warn" to "#ffd166", "chip" to "#2d1830",
                "accentInk" to "#2a1200", "edge" to "#b8561a", "heroInk" to "#fff0e6", "heroInk2" to "#dcbcc3", "sheet" to "#1a0d18",
                "dock" to "rgba(33,18,32,.95)", "dockMuted" to "#cbaab3", "scrim" to "rgba(10,0,8,.7)",
            ),
            SunsetDark,
        )
        assertTrue(SunsetDark.isDark)
    }

    @Test fun lightTokensMatchTheDesignSystem() {
        checkAll(
            mapOf(
                "bg" to "#fff1e3", "card" to "#fffaf5", "card2" to "#ffe6d2", "text" to "#2c1220", "muted" to "#715660", "line" to "#f2d7c2",
                "accent" to "#b45309", "accent2" to "#e2552b", "gain" to "#0a7a50", "loss" to "#c21d4a", "warn" to "#96550a", "chip" to "#ffe2cc",
                "accentInk" to "#ffffff", "edge" to "#7c3a0a", "heroInk" to "#fff0e6", "heroInk2" to "#e2c4ca", "sheet" to "#fff7ee",
                "dock" to "rgba(42,18,34,.96)", "dockMuted" to "#dcbcc3", "scrim" to "rgba(60,10,30,.45)",
            ),
            SunsetLight,
        )
        assertFalse(SunsetLight.isDark)
    }

    @Test fun designersComposeFileValuesAreTheSame() {
        // the literals in the design page's own Color.kt, as printed there
        assertEquals(0xF2211220.toInt(), SunsetDark.dock.toArgb())
        assertEquals(0xB30A0008.toInt(), SunsetDark.scrim.toArgb())
        assertEquals(0xF52A1222.toInt(), SunsetLight.dock.toArgb())
        assertEquals(0x733C0A1E.toInt(), SunsetLight.scrim.toArgb())
    }

    // ------------------------------------------------------------------------------------------------------------------ reduced motion

    @Test fun reducedMotionIsOnlyAnAnimationScaleOfZero() {
        assertTrue(reducedMotionFor(0f))
        assertFalse(reducedMotionFor(1f))
        assertFalse(reducedMotionFor(0.5f))
        assertFalse(reducedMotionFor(10f))
    }

    @Test fun reducedMotionTurnsEveryDurationIntoZero() {
        for (ms in listOf(StockBotMotion.Screen, StockBotMotion.CountUp, StockBotMotion.Press, StockBotMotion.Fling, StockBotMotion.Stagger, StockBotMotion.ChartDraw)) {
            assertEquals(0, StockBotMotion.duration(ms, reduced = true))
            assertEquals(ms, StockBotMotion.duration(ms, reduced = false))
        }
    }

    @Test fun motionConstantsAreTheDesignersNumbers() {
        assertEquals(500, StockBotMotion.Screen)
        assertEquals(1100, StockBotMotion.CountUp)
        assertEquals(150, StockBotMotion.Press)
        assertEquals(300, StockBotMotion.Fling)
        assertEquals(85, StockBotMotion.Stagger)
        assertEquals(1400, StockBotMotion.ChartDraw)
        assertEquals(0.78f, StockBotMotion.SlideUnlockAt, 0f)
    }
}
