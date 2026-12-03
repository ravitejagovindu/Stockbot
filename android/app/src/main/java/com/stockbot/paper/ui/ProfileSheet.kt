package com.stockbot.paper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.AccountSnapshot
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.ui.components.Avatar
import com.stockbot.paper.ui.components.Chip
import com.stockbot.paper.ui.components.FoilText
import com.stockbot.paper.ui.components.HeroCard
import com.stockbot.paper.ui.components.Ico
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.Pills
import com.stockbot.paper.ui.components.SbCard
import com.stockbot.paper.ui.components.Stagger
import com.stockbot.paper.ui.components.enter
import com.stockbot.paper.ui.components.rememberStagger

/** Words shown when the Profile sheet has no account facts yet. */
private const val NO_VALUE = "—"

/** The name line of the profile. The app does not know the owner's name (see "Needs data" in the stage 6 report), so it shows the app's own name. */
const val PROFILE_NAME = "StockBot"
const val PROFILE_INITIAL = "S"

/**
 * The profile sheet (opened from the round avatar): who, a performance strip, look (dark or light), swipe direction, account facts and the
 * Connection row. Every figure comes from the account the Account screen already loaded; with none loaded yet it shows dashes.
 */
@Composable
fun ProfileSheetContent(
    account: AccountSnapshot?,
    isSample: Boolean,
    offline: Boolean,
    isDark: Boolean,
    onDark: (Boolean) -> Unit,
    nextIsLeft: Boolean,
    onSwipe: (Boolean) -> Unit,
    onConnection: () -> Unit,
    versionName: String,
) {
    val c = StockBotTheme.colors
    val stagger = rememberStagger()
    val s = account?.summary
    val m = account?.marks
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).enter(stagger), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Avatar(PROFILE_INITIAL, 64.dp, 26.sp)
        Column(Modifier.weight(1f)) {
            Text(PROFILE_NAME, style = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = (-0.66).sp), color = c.text)
            Text(if (s != null) "Paper account · since ${RupeeFormat.date(s.startDate)}" else "Paper account", style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
        }
        Chip("Read-only")
    }
    HeroCard(
        Modifier.padding(bottom = 14.dp).enter(stagger), shape = RoundedCornerShape(18.dp), padding = PaddingValues(16.dp), borderAlpha = 0.35f, shadow = false,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.3f)) {
                Text("Equity", style = StockBotType.Small.copy(fontSize = 11.5.sp), color = c.heroInk2)
                if (s != null) FoilText(RupeeFormat.format(s.equityPaise), StockBotType.NumberBold.copy(fontSize = 17.sp)) else Text(NO_VALUE, style = StockBotType.NumberBold.copy(fontSize = 17.sp), color = c.heroInk)
            }
            Column(Modifier.weight(1f)) {
                Text("Return", style = StockBotType.Small.copy(fontSize = 11.5.sp), color = c.heroInk2)
                // bright green and red: this strip is always dark, in both looks
                Text(s?.let { RupeeFormat.percent(it.returnPct) } ?: NO_VALUE, style = StockBotType.NumberBold.copy(fontSize = 17.sp), color = if ((s?.returnPct ?: 0.0) >= 0) Color(0xFF4EE3A0) else Color(0xFFFF6B88))
            }
            Column(Modifier.weight(1f)) {
                Text("Closed trades", style = StockBotType.Small.copy(fontSize = 11.5.sp), color = c.heroInk2)
                Text(if (s != null && m != null) "${s.closedTrades} of ${m.closedTradesTarget}" else NO_VALUE, style = StockBotType.NumberBold.copy(fontSize = 17.sp), color = c.heroInk)
            }
        }
    }
    SbCard(Modifier.padding(bottom = 12.dp).enter(stagger)) {
        Text("Appearance", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted)
        Pills(listOf("Dark", "Light"), if (isDark) 0 else 1, { onDark(it == 0) }, Modifier.fillMaxWidth(), groupDescription = "Appearance", stretch = true, hPad = 12.dp, vPad = 10.dp)
    }
    SbCard(Modifier.padding(bottom = 12.dp).enter(stagger)) {
        Text("Swipe direction on cards", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted)
        Pills(listOf("Left is next", "Right is next"), if (nextIsLeft) 0 else 1, { onSwipe(it == 0) }, Modifier.fillMaxWidth(), groupDescription = "Swipe direction on cards", stretch = true, hPad = 12.dp, vPad = 10.dp)
        Text("Swipe up always opens the full list.", style = StockBotType.Small.copy(fontSize = 12.5.sp), color = c.muted, modifier = Modifier.padding(top = 2.dp))
    }
    SbCard(Modifier.padding(bottom = 12.dp).enter(stagger)) {
        Text("Account", style = StockBotType.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = c.muted, modifier = Modifier.padding(bottom = 0.dp))
        FactRow("Started with", s?.let { RupeeFormat.format(it.startingCapitalPaise) } ?: NO_VALUE, divider = true)
        FactRow("Drawdown review at", m?.let { RupeeFormat.percent(it.drawdownReviewPct, signed = false).replace(".0%", "%") } ?: NO_VALUE, divider = true)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Verdict", style = StockBotType.Body, color = c.muted)
            if (m != null) Chip(m.verdict) else Text(NO_VALUE, style = StockBotType.NumberBold, color = c.text)
        }
    }
    SbCard(Modifier.padding(bottom = 12.dp).enter(stagger), onClick = onConnection, onClickLabel = "Open Connection") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.chip), contentAlignment = Alignment.Center) { Icon(Ico.LINK, c.accent, 20.dp) }
            Column(Modifier.weight(1f)) {
                Text("Connection", style = StockBotType.Button, color = c.text)
                Text(
                    when {
                        isSample -> "Using sample data"
                        offline -> "Can't reach your laptop"
                        else -> "Connected to your laptop"
                    },
                    style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted,
                )
            }
            Icon(Ico.CHEV, c.muted, 18.dp)
        }
    }
    Row(Modifier.fillMaxWidth().enter(stagger), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Icon(Ico.LOCK, c.muted, 14.dp, Modifier.padding(top = 2.dp))
        Text("Read-only. This app never places or changes orders. Version $versionName.", style = StockBotType.Small.copy(fontSize = 12.5.sp, lineHeight = 19.sp), color = c.muted)
    }
}

@Composable
private fun FactRow(label: String, value: String, divider: Boolean) {
    val c = StockBotTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = StockBotType.Body, color = c.muted)
        Text(value, style = StockBotType.NumberBold, color = c.text)
    }
    if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
}
