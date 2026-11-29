package com.stockbot.paper.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object StockBotShapes {
    val CardRadius = 28.dp
    val HeroRadius = 34.dp
    val TicketRadius = 32.dp
    val TileRadius = 18.dp
    val DockRadius = 34.dp
    val SheetRadius = 36.dp
    val MarkRadius = 14.dp

    val Card = RoundedCornerShape(CardRadius)          // cards, tiles
    val Hero = RoundedCornerShape(HeroRadius)
    val Ticket = RoundedCornerShape(TicketRadius)      // the swipe cards
    val Tile = RoundedCornerShape(TileRadius)          // inner tiles, inputs, banners
    /** The prototype draws monograms and round buttons as circles (the design system sheet lists 14dp for monograms). */
    val Monogram = CircleShape
    val Dock = RoundedCornerShape(DockRadius)
    val Sheet = RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius)
    val Pill = CircleShape                             // fully round
}

object StockBotSpace {
    val Screen = 16.dp
    val Gap = 14.dp
    val CardPad = 16.dp
    val DockHeight = 68.dp
    val DockMargin = 14.dp
    val TouchTarget = 48.dp
    /** From the top of the content area (under the status bar) to the first line of a screen. */
    val ScreenTop = 62.dp
    /** Room under the last item so it clears the floating dock. */
    val ScreenBottom = 120.dp
}
