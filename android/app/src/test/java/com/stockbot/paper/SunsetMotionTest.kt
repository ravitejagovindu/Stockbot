package com.stockbot.paper

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import com.stockbot.paper.theme.StockBotMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The slide-to-reveal threshold and the reduced-motion switch. */
class SunsetMotionTest {

    @Test fun slideUnlocksOnlyPast78Percent() {
        assertEquals(0.78f, StockBotMotion.SlideUnlockAt, 0f)
        assertFalse(StockBotMotion.shouldUnlock(0f))
        assertFalse(StockBotMotion.shouldUnlock(0.5f))
        assertFalse(StockBotMotion.shouldUnlock(0.7799f))
        assertFalse(StockBotMotion.shouldUnlock(0.78f))
        assertTrue(StockBotMotion.shouldUnlock(0.7801f))
        assertTrue(StockBotMotion.shouldUnlock(1f))
    }

    @Test fun motionIsReducedOnlyWhenTheSystemAnimatorScaleIsZero() {
        assertTrue(StockBotMotion.isReducedMotion(0f))
        assertFalse(StockBotMotion.isReducedMotion(0.5f))
        assertFalse(StockBotMotion.isReducedMotion(1f))
        assertFalse(StockBotMotion.isReducedMotion(10f))
    }

    @Test fun reducedMotionTurnsEverySpecIntoASnap() {
        val drawn = tween<Float>(400)
        assertTrue(StockBotMotion.spec(true, drawn) is SnapSpec<*>)
        assertSame(drawn, StockBotMotion.spec(false, drawn))
        assertTrue(StockBotMotion.screen<Float>(true) is SnapSpec<*>)
        assertTrue(StockBotMotion.countUp<Float>(true) is SnapSpec<*>)
        assertTrue(StockBotMotion.timed<Float>(true, 500) is SnapSpec<*>)
    }

    @Test fun withMotionOnTheDesignsDurationsApply() {
        val screen = StockBotMotion.screen<Float>(false) as TweenSpec<Float>
        assertEquals(500, screen.durationMillis)
        val count = StockBotMotion.countUp<Float>(false) as TweenSpec<Float>
        assertEquals(1100, count.durationMillis)
        assertEquals(300, count.delay)
        assertEquals(150, StockBotMotion.Press)
        assertEquals(300, StockBotMotion.Fling)
        assertEquals(85, StockBotMotion.Stagger)
        assertEquals(1400, StockBotMotion.ChartDraw)
    }

    @Test fun countingEasesOutToTheFullValue() {
        assertEquals(0f, StockBotMotion.CountEase.transform(0f), 0f)
        assertEquals(0.9375f, StockBotMotion.CountEase.transform(0.5f), 1e-6f)
        assertEquals(1f, StockBotMotion.CountEase.transform(1f), 0f)
    }
}
