package com.stockbot.paper.ui

import com.stockbot.paper.ui.components.lineBox
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stockbot.paper.data.Envelope
import com.stockbot.paper.data.Freshness
import com.stockbot.paper.format.RupeeFormat
import com.stockbot.paper.theme.StockBotSpace
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.designText
import com.stockbot.paper.ui.components.Banner
import com.stockbot.paper.ui.components.EmptyState
import com.stockbot.paper.ui.components.RaisedButton
import com.stockbot.paper.ui.components.SkeletonBlocks
import com.stockbot.paper.ui.components.StockIcon
import com.stockbot.paper.ui.components.swoopIn

/** The items of a screen, top to bottom. Each one swoops in after the one before it. */
class ScreenItems {
    internal class Entry(val id: String, val gap: Dp, val content: @Composable () -> Unit)

    internal val entries = mutableListOf<Entry>()

    /** [id] keeps the item's state when items appear above it; [gap] is the space above the item. */
    fun item(id: String, gap: Dp = StockBotSpace.Gap, content: @Composable () -> Unit) {
        entries.add(Entry(id, gap, content))
    }
}

/** The offline line, exactly as the app has always worded it. */
fun offlineText(generatedAt: String): String = "Can't reach your laptop. Showing data from ${RupeeFormat.dateTime(generatedAt)}."

/** What every screen needs besides its data. */
class ScreenControls(
    val scroll: ScrollState,
    val refreshing: Boolean,
    val onRefresh: () -> Unit,
    val onRetry: () -> Unit,
    val onTitleLongPress: () -> Unit,
)

/**
 * Renders a screen from its state: the skeleton while loading, a calm error with Retry, or the title and a scrolling column
 * that can be pulled down to refresh. A copy kept on the phone, and data that is behind, each get a banner under the title.
 * [content] lists the screen's items; [generation] replays the entrance when it changes (the revealed picks).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T : Envelope> ScreenHost(
    state: ScreenState<T>,
    title: String,
    controls: ScreenControls,
    headDate: (T) -> java.time.LocalDate = { it.dataAsOf },
    generation: Any = Unit,
    content: ScreenItems.(data: T, isEmpty: Boolean) -> Unit,
) {
    val data: T?
    val offlineAt: String?
    val empty: Boolean
    when (state) {
        is ScreenState.Content -> { data = state.data; offlineAt = state.offlineAt; empty = false }
        is ScreenState.Empty -> { data = state.data; offlineAt = state.offlineAt; empty = true }
        else -> { data = null; offlineAt = null; empty = false }
    }
    when {
        state == ScreenState.Loading -> ScreenColumn(controls.scroll) { SkeletonBlocks() }
        state is ScreenState.Error -> ScreenColumn(controls.scroll) {
            ScreenTitle(title, null, controls.onTitleLongPress)
            EmptyState(state.message, "", icon = StockIcon.ALERT)
            RaisedButton("Retry", controls.onRetry)
        }
        data != null -> {
            val pull = rememberPullToRefreshState()
            val c = StockBotTheme.colors
            val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            PullToRefreshBox(
                isRefreshing = controls.refreshing,
                onRefresh = controls.onRefresh,
                state = pull,
                modifier = Modifier.fillMaxSize(),
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = statusBar + 48.dp),
                        isRefreshing = controls.refreshing,
                        state = pull,
                        containerColor = c.card,
                        color = c.accent,
                    )
                },
            ) {
                val items = ScreenItems()
                items.item("title", 0.dp) { ScreenTitle(title, headDate(data), controls.onTitleLongPress) }
                if (offlineAt != null) items.item("offline") { Banner(offlineText(offlineAt), actionLabel = "Retry", onAction = controls.onRetry) }
                Freshness.daysBehind(data)?.let { days -> items.item("behind") { Banner(DesignFormat.behind(days)) } }
                items.content(data, empty)
                ScreenColumn(controls.scroll) {
                    key(generation) {
                        items.entries.forEachIndexed { i, entry ->
                            key(entry.id) {
                                if (i > 0) Spacer(Modifier.height(entry.gap))
                                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().swoopIn(i)) { entry.content() }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The scrolling column of a screen: clear of the top bar above and the dock below. */
@Composable
private fun ScreenColumn(scroll: ScrollState, content: @Composable () -> Unit) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(
                start = StockBotSpace.Screen, end = StockBotSpace.Screen,
                top = top + StockBotSpace.ScreenTop, bottom = bottom + StockBotSpace.ScreenBottom,
            ),
    ) { content() }
}

/** The date of the data over the screen's name. A long press on the name opens the debug menu (debug builds). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScreenTitle(title: String, date: java.time.LocalDate?, onLongPress: () -> Unit) {
    val c = StockBotTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp).semantics(mergeDescendants = true) { heading() }) {
        if (date != null) Text(DesignFormat.dayYear(date), color = c.muted, style = designText(12f, spacing = 0.04f))
        Text(
            title,
            Modifier.lineBox(36f, 1.1f).combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onLongPress,
            ),
            color = c.text,
            style = StockBotType.PageTitle,
        )
    }
}
