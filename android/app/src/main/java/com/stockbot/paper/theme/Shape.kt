package com.stockbot.paper.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object StockBotShapes {
    val Card = RoundedCornerShape(28.dp)      // cards, tiles on screens
    val Hero = RoundedCornerShape(34.dp)      // Signature hero (prototype: 34)
    val Tile = RoundedCornerShape(18.dp)      // tiles, inputs
    val Monogram = RoundedCornerShape(14.dp)
    val Dock = RoundedCornerShape(34.dp)
    val Sheet = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    val Pill = CircleShape                    // fully round
}

object StockBotSpace {
    val Screen = 16.dp
    val Gap = 14.dp
    val CardPad = 18.dp
    val DockHeight = 68.dp
    val DockMargin = 14.dp
    val TouchTarget = 48.dp
}
