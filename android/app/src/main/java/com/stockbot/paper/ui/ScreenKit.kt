package com.stockbot.paper.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.stockbot.paper.ui.components.enter
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockbot.paper.data.Envelope
import com.stockbot.paper.data.Freshness
import com.stockbot.paper.format.DesignFormat
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.Unbounded
import com.stockbot.paper.ui.components.DeckHint
import com.stockbot.paper.ui.components.DeckState
import com.stockbot.paper.ui.components.Ico
import com.stockbot.paper.ui.components.Icon
import com.stockbot.paper.ui.components.LoadingSkeleton
import com.stockbot.paper.ui.components.SmallPill
import com.stockbot.paper.ui.components.Stagger
import com.stockbot.paper.ui.components.StaleCard
import com.stockbot.paper.ui.components.rememberDeckState
import com.stockbot.paper.ui.components.rememberStagger
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** What a detail sheet or page is showing. Saved as text so it survives turning the phone. */
sealed interface SheetRequest {
    val key: String

    data class Ticket(val symbol: String) : SheetRequest { override val key get() = "ticket:$symbol" }
    data object Blocked : SheetRequest { override val key get() = "blocked" }
    data class Position(val symbol: String) : SheetRequest { override val key get() = "position:$symbol" }
    data class Trade(val symbol: String, val exitDate: String) : SheetRequest { override val key get() = "trade:$symbol|$exitDate" }
    data object Profile : SheetRequest { override val key get() = "profile" }

    companion object {
        fun parse(s: String?): SheetRequest? = when {
            s == null -> null
            s == "blocked" -> Blocked
            s == "profile" -> Profile
            s.startsWith("ticket:") -> Ticket(s.removePrefix("ticket:"))
            s.startsWith("position:") -> Position(s.removePrefix("position:"))
            s.startsWith("trade:") -> s.removePrefix("trade:").split("|").takeIf { it.size == 2 }?.let { Trade(it[0], it[1]) }
            else -> null
        }
    }
}

/** The local view preferences that only live in the UI: which card is on top, cards or list, the trades filter and whether today's picks are revealed. */
@Stable
class DeckStates(
    val today: DeckState,
    val positions: DeckState,
    val trades: DeckState,
    val unlocked: MutableState<Boolean>,
    val tradeFilter: MutableIntState,
)

@Composable
fun rememberDeckStates(): DeckStates {
    val today = rememberDeckState()
    val positions = rememberDeckState()
    val trades = rememberDeckState()
    val unlocked = rememberSaveable { mutableStateOf(false) }
    val filter = rememberSaveable { mutableIntStateOf(0) }
    return remember(today, positions, trades, unlocked, filter) { DeckStates(today, positions, trades, unlocked, filter) }
}

/** Everything a screen needs from the root that is not its own data. */
@Stable
class ScreenEnv(
    /** True when swiping left goes to the next card (the default). */
    val nextIsLeft: Boolean,
    val hint: DeckHint,
    val decks: DeckStates,
    val onScrolled: (Boolean) -> Unit,
    val openSheet: (SheetRequest) -> Unit,
)

/** The screen shell: loading skeleton, error, or the scrolling content under the top bar, with pull-to-refresh and the stale lines. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T : Envelope> ScreenHost(
    state: ScreenState<T>,
    title: String,
    env: ScreenEnv,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: (() -> Unit)?,
    content: @Composable ColumnScope.(data: T, isEmpty: Boolean, stagger: Stagger) -> Unit,
) {
    val c = StockBotTheme.colors
    val scroll = rememberScrollState()
    LaunchedEffect(scroll) { snapshotFlow { scroll.value > 8 }.distinctUntilChanged().collect { env.onScrolled(it) } }
    val pad = Modifier.padding(start = 16.dp, end = 16.dp)
    when (state) {
        ScreenState.Loading -> Column(
            Modifier.fillMaxSize().verticalScroll(scroll).statusBarsPadding().padding(top = 60.dp, start = 16.dp, end = 16.dp),
        ) { LoadingSkeleton() }
        is ScreenState.Error -> Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(top = 60.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.padding(bottom = 14.dp)) {
                Box(Modifier.size(76.dp).clip(CircleShape).background(c.chip), contentAlignment = Alignment.Center) { Icon(Ico.ALERT, c.warn, 32.dp) }
            }
            Text(state.message, style = StockBotType.Body, color = c.text, textAlign = TextAlign.Center)
            Box(Modifier.padding(top = 10.dp)) { SmallPill(onClick = onRetry, description = "Retry") { Text("Retry", style = StockBotType.Button.copy(fontSize = 13.sp), color = c.text) } }
        }
        is ScreenState.Empty -> Loaded(state.data, state.offlineAt, true, title, env, scroll, onRetry, refreshing, onRefresh, content)
        is ScreenState.Content -> Loaded(state.data, state.offlineAt, false, title, env, scroll, onRetry, refreshing, onRefresh, content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T : Envelope> Loaded(
    data: T, offlineAt: String?, isEmpty: Boolean, title: String, env: ScreenEnv, scroll: ScrollState,
    onRetry: () -> Unit, refreshing: Boolean, onRefresh: (() -> Unit)?,
    content: @Composable ColumnScope.(data: T, isEmpty: Boolean, stagger: Stagger) -> Unit,
) {
    val c = StockBotTheme.colors
    val stagger = rememberStagger()
    val body: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .padding(top = 60.dp, start = 16.dp, end = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PageHeader(data.dataAsOf.let { RupeeFormat.dateYear(it) }, title, Modifier.enter(stagger))
            if (offlineAt != null) {
                StaleCard(
                    "Can't reach your laptop. Showing data from ${RupeeFormat.dateTime(offlineAt)}.",
                    Modifier.enter(stagger), actionLabel = "Retry", onAction = onRetry,
                )
            }
            Freshness.line(data)?.let { StaleCard(it, Modifier.enter(stagger)) }
            content(data, isEmpty, stagger)
        }
    }
    if (onRefresh == null) body() else {
        val ptr = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = refreshing, onRefresh = onRefresh, state = ptr, modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = ptr, isRefreshing = refreshing, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 56.dp),
                    containerColor = c.card, color = c.accent,
                )
            },
        ) { body() }
    }
}

/** The page title: small date above, big title (Unbounded 36). */
@Composable
fun PageHeader(date: String, title: String, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Column(modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp)) {
        Text(date, style = TextStyle(fontFamily = StockBotType.Label.fontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.48.sp), color = c.muted)
        Text(title, style = StockBotType.PageTitle, color = c.text)
    }
}

/** "Suggestions" with a small remark on the right. */
@Composable
fun SectionHead(heading: String, note: String?, modifier: Modifier = Modifier) {
    val c = StockBotTheme.colors
    Row(modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Text(heading, style = StockBotType.Heading, color = c.text)
        if (note != null) Text(note, style = StockBotType.Small.copy(fontSize = 12.sp), color = c.muted)
    }
}
