package com.stockbot.paper.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** The one place screens read styling from: [StockBotTheme.colors]. Type, shape and motion are in Type.kt, Shape.kt and Motion.kt. */
object StockBotTheme {
    val colors: StockBotColors @Composable get() = LocalStockBotColors.current
}

/** Resolves the saved mode to light or dark. */
@Composable
fun ThemeMode.resolveDark(): Boolean = when (this) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun StockBotTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val c = if (mode.resolveDark()) SunsetDark else SunsetLight
    val scheme = if (c.isDark) {
        darkColorScheme(primary = c.accent, background = c.bg, surface = c.card, onBackground = c.text, onSurface = c.text, outline = c.line)
    } else {
        lightColorScheme(primary = c.accent, background = c.bg, surface = c.card, onBackground = c.text, onSurface = c.text, outline = c.line)
    }
    CompositionLocalProvider(LocalStockBotColors provides c, LocalReducedMotion provides rememberReducedMotion()) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
