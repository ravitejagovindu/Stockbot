package com.stockbot.paper.ui.components

import kotlin.math.abs

enum class DeckAction { Next, Previous, ShowList, Cancel }

object DeckSpec {
    const val CommitFraction = 0.22f     // of card width
    const val FlingVelocityDp = 500f     // dp per second
    const val FlingMinDistDp = 24f
    const val UpCommitDp = 70f
    const val UpFlingMinDp = 30f
    const val RubberBand = 0.22f         // drag at the ends of the deck
    const val ExitTiltDeg = 20f
    const val StackStepDp = 16f          // second card +16dp, third +32dp
    const val StackScaleStep = 0.05f
    const val ExitExtraDp = 140f
}

/** Pure function so the gesture rules are unit-testable. Velocities are px per second. */
fun decideRelease(
    dx: Float, dy: Float, vx: Float, vy: Float,
    widthPx: Float, density: Float, nextIsLeft: Boolean = true
): DeckAction {
    val horizontal = abs(dx) >= abs(dy) * 0.9f
    if (horizontal) {
        val dist = abs(dx)
        val fast = abs(vx) > DeckSpec.FlingVelocityDp * density && dist > DeckSpec.FlingMinDistDp * density
        if (dist > widthPx * DeckSpec.CommitFraction || fast) {
            val towardNext = if (nextIsLeft) dx < 0 else dx > 0
            return if (towardNext) DeckAction.Next else DeckAction.Previous
        }
        return DeckAction.Cancel
    }
    val up = -dy
    val fastUp = vy < -DeckSpec.FlingVelocityDp * density && up > DeckSpec.UpFlingMinDp * density
    return if (dy < 0 && (up > DeckSpec.UpCommitDp * density || fastUp)) DeckAction.ShowList else DeckAction.Cancel
}

/*
 State per deck (keep with rememberSaveable so it survives opening a detail):
   index: Int           current card
   showList: Boolean    cards or list view

 Layout for each card at offset k = itemIndex - index:
   k < 0  : thrown. x = +-(width + 140dp), y = -8dp, tilt +-20deg, alpha 0 (k == -1 sits above the other thrown cards)
   k == 0 : x 0, y 0, scale 1, alpha 1, receives the drag
   k == 1 : y +16dp, scale 0.95
   k == 2 : y +32dp, scale 0.90
   k > 2  : same as k == 2 but alpha 0
 Animate offset, rotation and alpha with StockBotMotion.Spring over 500 ms.
 Dragging toward next: card 0 follows the finger (tilt = dx / 18), cards 1 and 2 scale up.
 Dragging toward previous: card -1 slides in from its side as the finger moves, card 0 stays.
 Swiping up: card 0 moves up by dy / 2 and cards 1 and 2 fade; on commit cross-fade to the list
 (rows rise 28dp, 45 ms stagger). The list header has a Back to cards pill; pulling the header down also goes back.
*/
