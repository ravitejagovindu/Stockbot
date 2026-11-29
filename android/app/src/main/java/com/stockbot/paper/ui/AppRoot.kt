package com.stockbot.paper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stockbot.paper.BuildConfig
import com.stockbot.paper.data.JobScenario
import com.stockbot.paper.data.Scenario
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.ui.components.Dock
import com.stockbot.paper.ui.components.DockItem
import com.stockbot.paper.ui.components.LabelText
import com.stockbot.paper.ui.components.PageLayer
import com.stockbot.paper.ui.components.ScreenBackground
import com.stockbot.paper.ui.components.SheetLayer
import com.stockbot.paper.ui.components.Splash
import com.stockbot.paper.ui.components.StockIcon
import com.stockbot.paper.ui.components.SubText
import com.stockbot.paper.ui.components.TopBar
import kotlinx.coroutines.delay

/** A request to open a tab (debug intent extra). A class, not a data class, so repeating the same tab still counts as new. */
class TabRequest(val tab: Tab)

private val DOCK = listOf(
    DockItem(Tab.TODAY.title, StockIcon.BOLT),
    DockItem(Tab.ACCOUNT.title, StockIcon.WALLET),
    DockItem(Tab.POSITIONS.title, StockIcon.LAYERS),
    DockItem(Tab.TRADES.title, StockIcon.SWAP),
    DockItem(Tab.JOB.title, StockIcon.PULSE),
)

private fun <T> ScreenState<T>.dataOrNull(): T? = when (this) {
    is ScreenState.Content -> data
    is ScreenState.Empty -> data
    else -> null
}

@Composable
fun AppRoot(vm: PaperViewModel, tabRequest: TabRequest?) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var showConnection by rememberSaveable { mutableStateOf(false) }
    var detailText by rememberSaveable { mutableStateOf<String?>(null) }
    /** The picks that have been slid open; they stay open until the picks change or the app starts afresh. */
    var openedPicks by rememberSaveable { mutableStateOf("") }
    var range by rememberSaveable { mutableStateOf(ChartRange.ALL) }
    var splash by rememberSaveable { mutableStateOf(true) }
    var debugOpen by remember { mutableStateOf(false) }
    var scrolled by remember { mutableStateOf(false) }
    LaunchedEffect(tabRequest) {
        if (tabRequest != null && tabRequest.tab != tab) {
            tab = tabRequest.tab
            detailText = null
        }
    }

    val scenario by vm.scenario.collectAsStateWithLifecycle()
    val jobScenario by vm.jobScenario.collectAsStateWithLifecycle()
    val isSample by vm.isSample.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val account by vm.account.collectAsStateWithLifecycle()
    val positions by vm.positions.collectAsStateWithLifecycle()
    val trades by vm.trades.collectAsStateWithLifecycle()
    val job by vm.job.collectAsStateWithLifecycle()

    // The refresh rule: ask again when the app opens (the view model's first load) and every time it comes back to the front.
    var started by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (started) vm.refreshAll() else started = true
    }

    val reduced = StockBotTheme.reducedMotion
    LaunchedEffect(Unit) {
        if (splash) {
            delay((if (reduced) StockBotMotion.SplashReduced else StockBotMotion.Splash).toLong())
            splash = false
        }
    }

    // What the open sheet shows; a sheet whose data has gone closes itself.
    val detail = Detail.decode(detailText)
    val sheet = sheetFor(detail, today.dataOrNull(), account.dataOrNull()?.summary?.equityPaise, positions.dataOrNull(), trades.dataOrNull())
    // Kept so a closing sheet still has something to show on its way down. A plain holder: it never causes a recomposition itself.
    val lastSheet = remember { LastSheet() }
    if (sheet != null) lastSheet.sheet = sheet
    val shownSheet = sheet ?: lastSheet.sheet

    BackHandler(enabled = showConnection) { showConnection = false }
    BackHandler(enabled = sheet != null) { detailText = null }
    BackHandler(enabled = debugOpen) { debugOpen = false }

    val openDebug = { if (BuildConfig.DEBUG) debugOpen = true }
    val open: (Detail) -> Unit = { detailText = it.encode() }
    val content = rememberGraphicsLayer()
    val covered = showConnection || sheet != null || debugOpen || splash
    val density = LocalDensity.current

    Box(Modifier.fillMaxSize()) {
        // Everything under a sheet or page is hidden from screen readers while it is covered.
        Box(Modifier.fillMaxSize().then(if (covered) Modifier.clearAndSetSemantics {} else Modifier)) {
            Box(
                Modifier.fillMaxSize().drawWithContent {
                    content.record { this@drawWithContent.drawContent() }
                    drawLayer(content)
                },
            ) {
                ScreenBackground()
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        val inwards = with(density) { 30.dp.roundToPx() } * direction
                        val outwards = -with(density) { 24.dp.roundToPx() } * direction
                        (
                            fadeIn(StockBotMotion.screen(reduced)) +
                                slideInHorizontally(StockBotMotion.screen(reduced)) { inwards } +
                                scaleIn(StockBotMotion.screen(reduced), initialScale = 0.98f)
                            ).togetherWith(
                            fadeOut(StockBotMotion.timed(reduced, StockBotMotion.ScreenOut, StockBotMotion.CssEase)) +
                                slideOutHorizontally(StockBotMotion.timed(reduced, StockBotMotion.ScreenOut, StockBotMotion.CssEase)) { outwards } +
                                scaleOut(StockBotMotion.timed(reduced, StockBotMotion.ScreenOut, StockBotMotion.CssEase), targetScale = 0.98f),
                        ).using(SizeTransform(clip = false))
                    },
                    label = "screen",
                ) { shown ->
                    val soften by transition.animateDp({ StockBotMotion.screen(reduced) }, label = "blur") {
                        if (it == EnterExitState.PreEnter) 4.dp else 0.dp
                    }
                    val scroll = rememberScrollState()
                    val past = with(density) { 8.dp.roundToPx() }
                    LaunchedEffect(shown, tab) {
                        if (shown == tab) snapshotFlow { scroll.value > past }.collect { scrolled = it }
                    }
                    val controls = ScreenControls(
                        scroll = scroll,
                        refreshing = shown in refreshing,
                        onRefresh = { vm.refresh(shown) },
                        onRetry = { vm.refresh(shown) },
                        onTitleLongPress = openDebug,
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(if (soften > 0.05.dp) Modifier.blur(soften, BlurredEdgeTreatment.Unbounded) else Modifier),
                    ) {
                        when (shown) {
                            Tab.TODAY -> TodayScreen(today, controls, openedPicks, { openedPicks = it }, open)
                            Tab.ACCOUNT -> AccountScreen(account, controls, range) { range = it }
                            Tab.POSITIONS -> PositionsScreen(positions, controls, open)
                            Tab.TRADES -> TradesScreen(trades, controls, open)
                            Tab.JOB -> JobScreen(job, controls)
                        }
                    }
                }
            }
            val loading = when (tab) {
                Tab.TODAY -> today == ScreenState.Loading
                Tab.ACCOUNT -> account == ScreenState.Loading
                Tab.POSITIONS -> positions == ScreenState.Loading
                Tab.TRADES -> trades == ScreenState.Loading
                Tab.JOB -> job == ScreenState.Loading
            }
            TopBar(
                sample = isSample,
                refreshing = loading,
                scrolled = scrolled,
                content = content,
                onBrandLongPress = openDebug,
                // The design's refresh button shows the loading skeleton; pull-to-refresh keeps the screen and shows its spinner.
                onRefresh = { if (!loading) vm.reload(tab) },
                onConnection = { showConnection = true },
                modifier = Modifier.align(Alignment.TopCenter),
            )
            Dock(
                DOCK, tab.ordinal,
                onSelect = { i ->
                    val next = Tab.entries[i]
                    if (next != tab) {
                        scrolled = false
                        tab = next
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        SheetLayer(visible = sheet != null, title = shownSheet?.title.orEmpty(), onDismiss = { detailText = null }) {
            shownSheet?.body?.invoke()
        }

        PageLayer(
            visible = showConnection,
            title = "Connection",
            onBack = { vm.clearTestResult(); showConnection = false },
        ) { ConnectionScreen(vm) }

        if (BuildConfig.DEBUG) {
            SheetLayer(visible = debugOpen, title = "Mock scenario", onDismiss = { debugOpen = false }) {
                ScenarioList(
                    current = scenario,
                    currentJob = jobScenario,
                    onPick = { vm.selectScenario(it); debugOpen = false },
                    onPickJob = { vm.selectJobScenario(it); debugOpen = false },
                )
            }
        }

        Splash(visible = splash)
    }
}

/** A sheet ready to show. */
private class Sheet(val title: String, val body: @Composable () -> Unit)

private class LastSheet {
    var sheet: Sheet? = null
}

private fun sheetFor(
    detail: Detail?,
    today: com.stockbot.paper.data.TodayState?,
    equityPaise: Long?,
    positions: com.stockbot.paper.data.PositionsState?,
    trades: com.stockbot.paper.data.TradesState?,
): Sheet? = when (detail) {
    null -> null
    is Detail.Ticket -> today?.tickets?.firstOrNull { it.symbol == detail.symbol }?.let { t ->
        Sheet(t.symbol) { TicketSheet(today, t, equityPaise) }
    }
    Detail.Blocked -> today?.takeIf { blockedBySector(it).isNotEmpty() }?.let { Sheet(BLOCKED_TITLE) { BlockedSheet(it) } }
    is Detail.Held -> positions?.positions?.firstOrNull { it.symbol == detail.symbol }?.let { p -> Sheet(p.symbol) { PositionSheet(p) } }
    is Detail.Trade -> trades?.trades?.firstOrNull { tradeKey(it) == detail.key }?.let { t -> Sheet(t.symbol) { TradeSheet(t) } }
}

/** The debug menu: which sample data the app shows. */
@Composable
private fun ScenarioList(current: Scenario, currentJob: JobScenario, onPick: (Scenario) -> Unit, onPickJob: (JobScenario) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup()) {
        Scenario.entries.forEach { s -> ScenarioRow(s.label, s.summary, s == current) { onPick(s) } }
        LabelText("Job screen", Modifier.padding(top = 12.dp, bottom = 4.dp))
        JobScenario.entries.forEach { j -> ScenarioRow(j.label, null, j == currentJob) { onPickJob(j) } }
    }
}

@Composable
private fun ScenarioRow(label: String, summary: String?, selected: Boolean, onClick: () -> Unit) {
    val c = StockBotTheme.colors
    Row(
        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RadioButton(selected, onClick = null, Modifier.padding(12.dp), colors = RadioButtonDefaults.colors(selectedColor = c.accent, unselectedColor = c.muted))
        Column {
            Text(label, color = c.text, style = StockBotType.Body)
            if (summary != null) SubText(summary)
        }
    }
}
