package com.stockbot.paper.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween

object StockBotMotion {
    val Ease = CubicBezierEasing(0.22f, 1.2f, 0.36f, 1f)
    val Spring = CubicBezierEasing(0.34f, 1.45f, 0.5f, 1f)
    /** CSS "ease". */
    val CssEase = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
    val ChartEase = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)
    /** Numbers count up with a quartic ease-out. */
    val CountEase = Easing { p -> 1f - (1f - p) * (1f - p) * (1f - p) * (1f - p) }

    const val Screen = 500
    const val ScreenOut = 280
    const val CountUp = 1100
    const val CountUpDelay = 300
    const val Press = 150
    const val Fling = 300
    const val Settle = 550
    const val Stagger = 85
    const val StaggerStart = 60
    const val Enter = 800
    const val ChartDraw = 1400
    const val Sheet = 500
    const val RevealDelay = 800
    const val RevealDelayReduced = 50
    const val Splash = 1250
    const val SplashReduced = 200
    const val SlideUnlockAt = 0.78f      // release past 78% to unlock

    /** Release past 78% of the track opens the picks. */
    fun shouldUnlock(progress: Float): Boolean = progress > SlideUnlockAt

    /** The reduced-motion switch: the system's animator duration scale is 0. */
    fun isReducedMotion(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

    /** [spec] as drawn, or an instant jump when motion is reduced. */
    fun <T> spec(reduced: Boolean, spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> = if (reduced) snap() else spec

    fun <T> screen(reduced: Boolean): FiniteAnimationSpec<T> = spec(reduced, tween(Screen, easing = Ease))
    fun <T> countUp(reduced: Boolean): FiniteAnimationSpec<T> = spec(reduced, tween(CountUp, CountUpDelay, CountEase))

    /** A tween that obeys the reduced-motion switch. */
    fun <T> timed(reduced: Boolean, millis: Int, easing: Easing = Ease, delay: Int = 0): FiniteAnimationSpec<T> =
        spec(reduced, tween(millis, delay, easing))
}
