@file:OptIn(ExperimentalTextApi::class)

package com.stockbot.paper.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.stockbot.paper.R

/*
 * The designer's two families. The design system's Type.kt loads them with the Google Fonts provider; that library is not in this
 * project's offline Gradle cache, so the same two fonts (SIL Open Font Licence, from Google's fonts repository) are bundled as
 * variable fonts in res/font and each weight is picked on the "wght" axis. Licences: assets/font_licences.
 */
private fun variable(res: Int, weight: FontWeight, nudge: Int) =
    Font(res, weight = weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight + nudge)))

private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)

/*
 * Compose applies variation settings through one shared android.graphics.Paint, and that Paint ignores a setting equal to the one
 * it was given last. If both families asked for "wght 700", the second would silently stay at its default weight. So Unbounded asks
 * for one unit more (701), which looks the same and never repeats a Figtree setting.
 */
val Unbounded = FontFamily(WEIGHTS.map { variable(R.font.unbounded, it, nudge = 1) })
val Figtree = FontFamily(WEIGHTS.map { variable(R.font.figtree, it, nudge = 0) })

/**
 * A text style that lays out like the design's CSS: line height as a multiple of the size (1.4 unless said otherwise),
 * centred in its line, without Android's extra font padding.
 */
fun designText(
    size: Float,
    weight: FontWeight = FontWeight.Normal,
    family: FontFamily = Figtree,
    spacing: Float = 0f,
    lineHeight: Float = 1.4f,
    tabular: Boolean = false,
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    letterSpacing = if (spacing == 0f) TextUnit.Unspecified else spacing.em,
    lineHeight = lineHeight.em,
    fontFeatureSettings = if (tabular) "tnum" else null,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Named styles. Sizes are the prototype's (the design system sheet's names are kept). */
object StockBotType {
    val Hero = designText(46f, FontWeight.Bold, spacing = -0.025f, lineHeight = 1.05f, tabular = true)
    val PageTitle = designText(36f, FontWeight.Bold, Unbounded, spacing = -0.035f, lineHeight = 1.1f)
    val Figure = designText(26f, FontWeight.Bold, tabular = true)
    val Symbol = designText(17f, FontWeight.Bold, Unbounded, spacing = -0.01f)
    val Body = designText(14f)
    val BodyBold = designText(14f, FontWeight.Bold)
    val Label = designText(12f, FontWeight.SemiBold, spacing = 0.02f)
    val Small = designText(12f)
    val Sub = designText(12.5f)
    val Chip = designText(11.5f, FontWeight.SemiBold)
    val Button = designText(15f, FontWeight.Bold)
}
