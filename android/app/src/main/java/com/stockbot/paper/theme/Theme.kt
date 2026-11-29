package com.stockbot.paper.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * The single source of styling: [StockBotColors] (Color.kt), [StockBotType], [StockBotShapes], [StockBotSpace] and [StockBotMotion].
 * Screens read colours from [StockBotTheme.colors] and never hard-code one.
 */
typealias ThemeTokens = StockBotColors

/** The two themes by the names the app and its tests use. */
object Palette {
    val Light: ThemeTokens = SunsetLight
    val Dark: ThemeTokens = SunsetDark
}

object StockBotTheme {
    val colors: StockBotColors @Composable get() = LocalStockBotColors.current

    /** True when the system's animations are switched off: every motion in the app is then skipped. */
    val reducedMotion: Boolean @Composable get() = LocalReducedMotion.current
}

val LocalReducedMotion = staticCompositionLocalOf { false }

/** Resolves the saved mode to light or dark. */
@Composable
fun ThemeMode.resolveDark(): Boolean = when (this) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

/** Watches the system's animator duration scale, so switching animations off takes effect without a restart. */
@Composable
private fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun read() = StockBotMotion.isReducedMotion(Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f))
    var reduced by remember { mutableStateOf(read()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = read()
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        reduced = read()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}

@Composable
fun StockBotTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val c = if (mode.resolveDark()) SunsetDark else SunsetLight
    val base = if (c.isDark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.accent, onPrimary = c.accentInk, background = c.bg, onBackground = c.text,
        surface = c.card, onSurface = c.text, surfaceContainerHigh = c.sheet, onSurfaceVariant = c.muted, outline = c.line,
    )
    CompositionLocalProvider(LocalStockBotColors provides c, LocalReducedMotion provides rememberReducedMotion()) {
        MaterialTheme(colorScheme = scheme) {
            CompositionLocalProvider(LocalContentColor provides c.text) {
                ProvideTextStyle(StockBotType.Body.copy(color = c.text), content)
            }
        }
    }
}
