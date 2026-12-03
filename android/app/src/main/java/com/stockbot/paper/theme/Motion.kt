package com.stockbot.paper.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

object StockBotMotion {
    val Ease = CubicBezierEasing(0.22f, 1.2f, 0.36f, 1f)
    val Spring = CubicBezierEasing(0.34f, 1.45f, 0.5f, 1f)

    /** Plain ease-out used for the count-up (the prototype's 1 - (1 - p)^4). */
    val CountEase = CubicBezierEasing(0.25f, 0.46f, 0.45f, 0.94f)
    val ChartEase = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)

    const val Screen = 500
    const val CountUp = 1100
    const val Press = 150
    const val Fling = 300
    const val Stagger = 85
    const val ChartDraw = 1400
    const val SlideUnlockAt = 0.78f      // release past 78% to unlock

    fun <T> screen(reduced: Boolean = false) = spec<T>(Screen, Spring, reduced)
    fun <T> countUp(reduced: Boolean = false) = spec<T>(CountUp, Ease, reduced)

    /** A tween that becomes a snap when motion is reduced. */
    fun <T> spec(ms: Int, easing: Easing, reduced: Boolean, delayMs: Int = 0): AnimationSpec<T> =
        if (reduced) snap() else tween(ms, delayMillis = delayMs, easing = easing)

    /** The duration to use for [ms] under the current motion setting. */
    fun duration(ms: Int, reduced: Boolean): Int = if (reduced) 0 else ms
}

/** The system's "animation scale" of 0 (Settings > Developer options, or Remove animations) means every animation is switched off. */
fun reducedMotionFor(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

fun readAnimatorScale(context: Context): Float =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

val LocalReducedMotion = compositionLocalOf { false }

/** Reads the system setting now and again every time the app comes back to the front. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember { mutableStateOf(reducedMotionFor(readAnimatorScale(context))) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) reduced = reducedMotionFor(readAnimatorScale(context)) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    return reduced
}
