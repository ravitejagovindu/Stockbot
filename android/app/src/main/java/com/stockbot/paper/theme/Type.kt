package com.stockbot.paper.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.stockbot.paper.R

/*
 * Fonts. The design names Unbounded (titles, symbols) and Figtree (everything else). The designer's Type.kt loads them through the Google Fonts
 * provider, which needs a library that is not in the offline Gradle cache and Google Play services on the device. Both fonts are open (SIL OFL 1.1),
 * so the two variable font files are bundled in res/font and each weight is a variation of them. See FONT_LICENSE_*.txt and STAGE6_REPORT.md.
 */
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, declared: Int, axis: Int = declared) =
    Font(res, FontWeight(declared), variationSettings = FontVariation.Settings(FontVariation.weight(axis)))

val Unbounded = FontFamily(
    variable(R.font.unbounded, 800),
)

val Figtree = FontFamily(
    variable(R.font.figtree_w400, 400),
    variable(R.font.figtree_w500, 500),
    variable(R.font.figtree_w600, 600),
    // "Bold" is drawn at wght 680, between the design's 600 and 700: on the Android 12 emulator Figtree at exactly 700 or 800 came out at the lightest weight, and so did a second entry at the same wght (see STAGE6_REPORT.md).
    variable(R.font.figtree_w700, 800, 680),
)

object StockBotType {
    val Hero = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 46.sp, letterSpacing = (-0.025).em, fontFeatureSettings = "tnum")
    val PageTitle = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, letterSpacing = (-0.035).em, lineHeight = 40.sp)
    val Figure = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, fontFeatureSettings = "tnum")
    val Symbol = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
    val Body = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp)
    val Label = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.02.em)
    val Chip = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    val Button = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)

    // Further sizes the prototype uses, all from the same two families.
    val Small = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
    val Number = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, fontFeatureSettings = "tnum")
    val NumberBold = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, fontFeatureSettings = "tnum")
    val Heading = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = (-0.01).em)
    val EmptyTitle = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, letterSpacing = (-0.02).em)
    val Brand = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = (-0.01).em)
    val Tag = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 9.5.sp, letterSpacing = 0.14.em)
}

