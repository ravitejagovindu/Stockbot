package com.stockbot.paper

import com.stockbot.paper.format.DesignFormat
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.ui.SheetRequest
import com.stockbot.paper.ui.components.CardPose
import com.stockbot.paper.ui.components.DRAG_HORIZONTAL
import com.stockbot.paper.ui.components.DRAG_UP
import com.stockbot.paper.ui.components.DeckAction
import com.stockbot.paper.ui.components.DeckSpec
import com.stockbot.paper.ui.components.RiskReward
import com.stockbot.paper.ui.components.cardPose
import com.stockbot.paper.ui.components.decideRelease
import com.stockbot.paper.ui.components.slideUnlocked
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DeckAndLogicTest {
    // ------------------------------------------------------------------------------------------------------------------ slide to reveal

    @Test fun slideUnlocksOnlyPast78Percent() {
        assertFalse(slideUnlocked(0f))
        assertFalse(slideUnlocked(0.5f))
        assertFalse(slideUnlocked(0.78f))          // exactly 78% is not "past" it
        assertTrue(slideUnlocked(0.7801f))
        assertTrue(slideUnlocked(0.9f))
        assertTrue(slideUnlocked(1f))
    }

    // ------------------------------------------------------------------------------------------------------------------ decideRelease

    private val width = 1000f
    private val density = 2f   // so 500 dp/s is 1000 px/s and 24 dp is 48 px

    private fun release(dx: Float, dy: Float = 0f, vx: Float = 0f, vy: Float = 0f, nextIsLeft: Boolean = true) =
        decideRelease(dx, dy, vx, vy, width, density, nextIsLeft)

    @Test fun slowShortDragCancels() {
        assertEquals(DeckAction.Cancel, release(-100f))
        assertEquals(DeckAction.Cancel, release(100f))
        assertEquals(DeckAction.Cancel, release(0f, 0f))
    }

    @Test fun dragPast22PercentOfTheWidthMovesOn() {
        assertEquals(DeckAction.Cancel, release(-220f))                     // exactly 22%: not past it
        assertEquals(DeckAction.Next, release(-221f))                       // left is next by default
        assertEquals(DeckAction.Previous, release(221f))
    }

    @Test fun swipeDirectionSettingFlipsNextAndPrevious() {
        assertEquals(DeckAction.Next, release(-300f, nextIsLeft = true))
        assertEquals(DeckAction.Previous, release(300f, nextIsLeft = true))
        assertEquals(DeckAction.Next, release(300f, nextIsLeft = false))
        assertEquals(DeckAction.Previous, release(-300f, nextIsLeft = false))
    }

    @Test fun fastFlingNeedsSpeedAndAMinimumDistance() {
        // faster than 500 dp/s (1000 px/s) and further than 24 dp (48 px)
        assertEquals(DeckAction.Next, release(-60f, vx = -1500f))
        assertEquals(DeckAction.Previous, release(60f, vx = 1500f))
        assertEquals(DeckAction.Cancel, release(-60f, vx = -900f))          // too slow
        assertEquals(DeckAction.Cancel, release(-40f, vx = -1500f))         // too short
        assertEquals(DeckAction.Cancel, release(-60f, vx = -1000f))         // exactly the speed: not past it
        assertEquals(DeckAction.Next, release(60f, vx = 1500f, nextIsLeft = false))
    }

    @Test fun swipeUpOpensTheListPast70DpOrFastPast30Dp() {
        assertEquals(DeckAction.Cancel, release(0f, -140f))                 // exactly 70 dp
        assertEquals(DeckAction.ShowList, release(0f, -141f))
        assertEquals(DeckAction.ShowList, release(0f, -70f, vy = -1500f))   // fast and past 30 dp
        assertEquals(DeckAction.Cancel, release(0f, -50f, vy = -1500f))     // fast but not past 30 dp (60 px)
        assertEquals(DeckAction.Cancel, release(0f, -100f, vy = -900f))     // slow and short
    }

    @Test fun swipeUpWorksTheSameWhicheverWayNextIs() {
        assertEquals(DeckAction.ShowList, release(0f, -200f, nextIsLeft = false))
        assertEquals(DeckAction.ShowList, release(0f, -200f, nextIsLeft = true))
    }

    @Test fun swipeDownNeverDoesAnything() {
        assertEquals(DeckAction.Cancel, release(0f, 400f))
        assertEquals(DeckAction.Cancel, release(0f, 140f, vy = 3000f))
    }

    @Test fun mostlyVerticalDragIsNotAHorizontalSwipe() {
        // horizontal only when |dx| >= 0.9 x |dy|
        assertEquals(DeckAction.ShowList, release(-300f, -400f))            // up wins: 300 < 360
        assertEquals(DeckAction.Next, release(-400f, -420f))                // 400 >= 378: horizontal wins
        assertEquals(DeckAction.Cancel, release(-100f, -1f))
    }

    @Test fun designersConstantsAreUnchanged() {
        assertEquals(0.22f, DeckSpec.CommitFraction, 0f)
        assertEquals(500f, DeckSpec.FlingVelocityDp, 0f)
        assertEquals(24f, DeckSpec.FlingMinDistDp, 0f)
        assertEquals(70f, DeckSpec.UpCommitDp, 0f)
        assertEquals(30f, DeckSpec.UpFlingMinDp, 0f)
        assertEquals(0.22f, DeckSpec.RubberBand, 0f)
        assertEquals(20f, DeckSpec.ExitTiltDeg, 0f)
        assertEquals(16f, DeckSpec.StackStepDp, 0f)
        assertEquals(0.05f, DeckSpec.StackScaleStep, 0f)
        assertEquals(140f, DeckSpec.ExitExtraDp, 0f)
    }

    // ------------------------------------------------------------------------------------------------------------------ where the cards sit

    @Test fun stackPositionsAtRest() {
        val d = 2f
        fun pose(k: Int, sgn: Int = -1) = cardPose(k, 5, 2, sgn, 1000f, d)
        assertEquals(CardPose(0f, 0f, 1f, 0f, 1f), pose(0))
        assertEquals(CardPose(0f, 32f, 0.95f, 0f, 1f), pose(1))
        assertEquals(CardPose(0f, 64f, 0.90f, 0f, 1f), pose(2))
        assertEquals(CardPose(0f, 64f, 0.90f, 0f, 0f), pose(3))              // the rest are hidden
        // thrown cards: out by width + 140 dp, up 8 dp, tilted 20 degrees away, invisible
        assertEquals(CardPose(-(1000f + 280f), -16f, 1f, -20f, 0f), pose(-1))
        assertEquals(CardPose(1000f + 280f, -16f, 1f, 20f, 0f), pose(-2, sgn = 1))
    }

    @Test fun draggingTowardNextMovesTheTopCardAndLiftsTheOthers() {
        val d = 2f
        val top = cardPose(0, 3, 0, -1, 1000f, d, DRAG_HORIZONTAL, dx = -200f)
        assertEquals(-200f, top.x, 0f)
        assertEquals(-200f / 18f, top.rot, 0.0001f)                           // tilt = dx / 18
        val next = cardPose(1, 3, 0, -1, 1000f, d, DRAG_HORIZONTAL, dx = -500f)
        assertEquals(0f, next.y, 0.0001f)                                     // fully risen after half the width
        assertEquals(1f, next.scale, 0.0001f)
    }

    @Test fun atTheEndsTheCardOnlyRubberBands() {
        val last = cardPose(0, 3, 2, -1, 1000f, 2f, DRAG_HORIZONTAL, dx = -300f)
        assertEquals(-300f * DeckSpec.RubberBand, last.x, 0.0001f)
        val first = cardPose(0, 3, 0, -1, 1000f, 2f, DRAG_HORIZONTAL, dx = 300f)
        assertEquals(300f * DeckSpec.RubberBand, first.x, 0.0001f)
    }

    @Test fun draggingBackBringsThePreviousCardInFromItsSide() {
        val pv = cardPose(-1, 3, 1, -1, 1000f, 2f, DRAG_HORIZONTAL, dx = 600f)
        assertEquals(0f, pv.x, 0.0001f)                                       // 600 px is 60% of the width: arrived
        assertEquals(1f, pv.alpha, 0.0001f)
        val half = cardPose(-1, 3, 1, -1, 1000f, 2f, DRAG_HORIZONTAL, dx = 300f)
        assertTrue(half.x < 0f && half.alpha > 0f && half.alpha < 1f)
    }

    @Test fun draggingUpLiftsTheTopCardAndFadesTheOthers() {
        val top = cardPose(0, 3, 0, -1, 1000f, 2f, DRAG_UP, dy = -220f)
        assertEquals(-110f, top.y, 0.0001f)                                   // dy / 2
        assertEquals(1f - 0.05f, top.scale, 0.0001f)                          // fully past 110 dp
        val other = cardPose(1, 3, 0, -1, 1000f, 2f, DRAG_UP, dy = -220f)
        assertEquals(0f, other.alpha, 0.0001f)
    }

    // ------------------------------------------------------------------------------------------------------------------ risk and reward

    @Test fun rLevelsAreEntryPlusMultiplesOfTheRisk() {
        // the design's TCS example: entry 3,985, stop 3,812, 11 shares
        val entry = 398_500L
        val stop = 381_200L
        assertEquals(415_800L, RiskReward.levelPaise(entry, stop, 1))
        assertEquals(433_100L, RiskReward.levelPaise(entry, stop, 2))         // "+2R  ₹4,331"
        assertEquals(450_400L, RiskReward.levelPaise(entry, stop, 3))
        assertEquals(entry, RiskReward.levelPaise(entry, stop, 0))
    }

    @Test fun ifStoppedAndAtRUseTheTicketsOwnRisk() {
        val risk = 190_300L                                                    // "If stopped −₹1,903"
        assertEquals(-190_300L, RiskReward.ifStoppedPaise(risk))
        assertEquals(380_600L, RiskReward.atRPaise(risk, 2))                  // "At +2R +₹3,806"
        assertEquals(190_300L, RiskReward.atRPaise(risk, 1))
        assertEquals(570_900L, RiskReward.atRPaise(risk, 3))
    }

    @Test fun markersSitWhereTheDesignPutsThem() {
        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f, 1f), RiskReward.markerFractions.toList())
    }

    // ------------------------------------------------------------------------------------------------------------------ design formatting

    @Test fun resultInRIsWrittenWithTwoDecimalsAndASpace() {
        assertEquals("+3.10 R", DesignFormat.r(3.1))
        assertEquals("−1.05 R", DesignFormat.r(-1.05))
        assertEquals("0.00 R", DesignFormat.r(0.0))
        assertEquals("+0.50 R", DesignFormat.r(0.5))
    }

    @Test fun monogramIsTheFirstTwoCapitals() {
        assertEquals("TC", DesignFormat.monogram("TCS"))
        assertEquals("MM", DesignFormat.monogram("M&M"))
        assertEquals("BA", DesignFormat.monogram("BAJFINANCE"))
        assertEquals("1", DesignFormat.monogram("123"))
    }

    @Test fun heldDaysAndDates() {
        assertEquals(84L, DesignFormat.heldDays(LocalDate.of(2026, 12, 2), LocalDate.of(2027, 2, 24)))
        assertEquals("Mon 1 Mar", DesignFormat.weekdayDate(LocalDate.of(2027, 3, 1)))
        assertEquals("1 suggestion", DesignFormat.plural(1, "suggestion"))
        assertEquals("3 suggestions", DesignFormat.plural(3, "suggestion"))
        assertEquals(0.25f, DesignFormat.share(25, 100), 0f)
        assertEquals(0f, DesignFormat.share(25, 0), 0f)
    }

    @Test fun rowMarkerStaysInsideTheTrack() {
        assertEquals(0.05f, DesignFormat.rowMarker(100, 150, 90), 0f)
        assertEquals(0.95f, DesignFormat.rowMarker(100, 150, 10_000), 0f)
        val mid = DesignFormat.rowMarker(100, 150, 150)
        assertTrue(mid > 0.05f && mid < 0.95f)
    }

    // ------------------------------------------------------------------------------------------------------------------ remembered sheet

    @Test fun sheetRequestsSurviveBeingSavedAsText() {
        for (r in listOf(SheetRequest.Ticket("TCS"), SheetRequest.Blocked, SheetRequest.Position("INFY"), SheetRequest.Trade("M&M", "2027-02-24"), SheetRequest.Profile)) {
            assertEquals(r, SheetRequest.parse(r.key))
        }
        assertNull(SheetRequest.parse(null))
        assertNull(SheetRequest.parse("nonsense"))
        assertNull(SheetRequest.parse("trade:ONLYONE"))
    }

    @Test fun designersScreenTransitionIsHalfASecond() {
        assertEquals(500, StockBotMotion.Screen)
    }
}
