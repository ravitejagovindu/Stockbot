package com.stockbot.paper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stockbot.paper.BuildConfig
import com.stockbot.paper.data.AccountSnapshot
import com.stockbot.paper.data.JobScenario
import com.stockbot.paper.data.PositionsState
import com.stockbot.paper.data.Scenario
import com.stockbot.paper.data.TodayState
import com.stockbot.paper.data.TradesState
import com.stockbot.paper.theme.LocalReducedMotion
import com.stockbot.paper.theme.StockBotMotion
import com.stockbot.paper.theme.StockBotTheme
import com.stockbot.paper.theme.StockBotType
import com.stockbot.paper.theme.ThemeMode
import com.stockbot.paper.theme.resolveDark
import com.stockbot.paper.ui.components.BackgroundFx
import com.stockbot.paper.ui.components.BottomSheetLayer
import com.stockbot.paper.ui.components.DeckHint
import com.stockbot.paper.ui.components.Dock
import com.stockbot.paper.ui.components.Ico
import com.stockbot.paper.ui.components.PageLayer
import com.stockbot.paper.ui.components.Splash
import com.stockbot.paper.ui.components.SwipeUpToast
import com.stockbot.paper.ui.components.TopBar
import com.stockbot.paper.ui.components.rememberLast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A request to open a tab (debug intent extra). A class, not a data class, so repeating the same tab still counts as new. */
class TabRequest(val tab: Tab)

private val TAB_ICONS = listOf(Ico.BOLT, Ico.WALLET, Ico.LAYERS, Ico.SWAP, Ico.PULSE)

private fun <T> ScreenState<T>.dataOrNull(): T? = when (this) {
    is ScreenState.Content -> data
    is ScreenState.Empty -> data
    else -> null
}

private fun <T> ScreenState<T>.offlineAt(): String? = when (this) {
    is ScreenState.Content -> offlineAt
    is ScreenState.Empty -> offlineAt
    else -> null
}

@Composable
fun AppRoot(vm: PaperViewModel, tabRequest: TabRequest?, swipePrefs: SwipePreferenceStore) {
    val c = StockBotTheme.colors
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var showConnection by rememberSaveable { mutableStateOf(false) }
    var sheetKey by rememberSaveable { mutableStateOf<String?>(null) }
    var splashDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(tabRequest) { if (tabRequest != null) { tab = tabRequest.tab; sheetKey = null; showConnection = false } }
    LaunchedEffect(Unit) { if (!splashDone) { delay(if (reduced) 200 else 1250); splashDone = true } }

    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val scenario by vm.scenario.collectAsStateWithLifecycle()
    val jobScenario by vm.jobScenario.collectAsStateWithLifecycle()
    val isSample by vm.isSample.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val nextIsLeft by swipePrefs.nextIsLeft.collectAsStateWithLifecycle(true)
    var debugOpen by remember { mutableStateOf(false) }
    var scrolled by remember { mutableStateOf(false) }

    val today by vm.today.collectAsStateWithLifecycle()
    val account by vm.account.collectAsStateWithLifecycle()
    val positions by vm.positions.collectAsStateWithLifecycle()
    val trades by vm.trades.collectAsStateWithLifecycle()
    val job by vm.job.collectAsStateWithLifecycle()

    val decks = rememberDeckStates()
    val hint = remember { DeckHint() }
    val env = ScreenEnv(
        nextIsLeft = nextIsLeft, hint = hint, decks = decks,
        onScrolled = { scrolled = it },
        openSheet = { sheetKey = it.key },
    )

    // The refresh rule: ask again when the app opens (the view model's first load) and every time it comes back to the front.
    var started by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (started) vm.refreshAll() else started = true
    }

    Box(Modifier.fillMaxSize()) {
        BackgroundFx()
        val density = LocalDensity.current
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (reduced) EnterTransition.None togetherWith ExitTransition.None else {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    val inPx = with(density) { (30.dp * dir).roundToPx() }
                    val outPx = with(density) { (-24.dp * dir).roundToPx() }
                    (fadeIn(tween(500, easing = StockBotMotion.Spring)) + slideInHorizontally(tween(500, easing = StockBotMotion.Spring)) { inPx } + scaleIn(tween(500), 0.98f)) togetherWith
                        (fadeOut(tween(280)) + slideOutHorizontally(tween(280)) { outPx })
                }
            },
            label = "tabs",
        ) { t ->
            when (t) {
                Tab.TODAY -> TodayScreen(today, env, { vm.refresh(Tab.TODAY) }, Tab.TODAY in refreshing) { vm.refresh(Tab.TODAY) }
                Tab.ACCOUNT -> AccountScreen(account, env, { vm.refresh(Tab.ACCOUNT) }, Tab.ACCOUNT in refreshing) { vm.refresh(Tab.ACCOUNT) }
                Tab.POSITIONS -> PositionsScreen(positions, env, { vm.refresh(Tab.POSITIONS) }, Tab.POSITIONS in refreshing) { vm.refresh(Tab.POSITIONS) }
                Tab.TRADES -> TradesScreen(trades, env, { vm.refresh(Tab.TRADES) }, Tab.TRADES in refreshing) { vm.refresh(Tab.TRADES) }
                Tab.JOB -> JobScreen(job, env, { vm.refresh(Tab.JOB) }, Tab.JOB in refreshing) { vm.refresh(Tab.JOB) }
            }
        }
        TopBar(
            scrolled = scrolled,
            showSampleTag = isSample,
            refreshing = tab in refreshing,
            avatarLetter = PROFILE_INITIAL,
            onRefresh = { vm.refresh(tab) },
            onProfile = { sheetKey = SheetRequest.Profile.key },
            onBrandLongPress = { if (BuildConfig.DEBUG) debugOpen = true },
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Dock(
            labels = Tab.entries.map { it.title }, icons = TAB_ICONS, selected = tab.ordinal,
            onSelect = { tab = Tab.entries[it]; scrolled = false },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        SwipeUpToast(hint.visible, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 100.dp))

        // detail sheets
        val req = SheetRequest.parse(sheetKey)
        val shown = rememberLast(req)
        val todayData = today.dataOrNull()
        val posData = positions.dataOrNull()
        val tradeData = trades.dataOrNull()
        val accountData = account.dataOrNull()
        BottomSheetLayer(visible = req != null, title = sheetTitle(shown), onClose = { sheetKey = null }) {
            when (shown) {
                is SheetRequest.Ticket -> todayData?.tickets?.firstOrNull { it.symbol == shown.symbol }?.let { TicketDetail(it, todayData, accountData?.summary?.equityPaise) }
                SheetRequest.Blocked -> todayData?.let { BlockedDetail(it) }
                is SheetRequest.Position -> posData?.positions?.firstOrNull { it.symbol == shown.symbol }?.let { PositionDetail(it) }
                is SheetRequest.Trade -> tradeData?.trades?.firstOrNull { it.symbol == shown.symbol && it.exitDate.toString() == shown.exitDate }?.let { TradeDetail(it) }
                SheetRequest.Profile -> ProfileSheetContent(
                    account = accountData, isSample = isSample, offline = account.offlineAt() != null,
                    isDark = themeMode.resolveDark(),
                    onDark = { vm.setThemeMode(if (it) ThemeMode.DARK else ThemeMode.LIGHT) },
                    nextIsLeft = nextIsLeft, onSwipe = { scope.launch { swipePrefs.set(it) } },
                    onConnection = { sheetKey = null; showConnection = true },
                    versionName = BuildConfig.VERSION_NAME,
                )
                null -> Unit
            }
        }
        PageLayer(visible = showConnection, title = "Connection", onBack = { vm.clearTestResult(); showConnection = false }) { ConnectionContent(vm) }
        Splash(visible = !splashDone)
    }

    if (debugOpen && BuildConfig.DEBUG) {
        ScenarioDialog(
            current = scenario,
            currentJob = jobScenario,
            onPick = { vm.selectScenario(it); debugOpen = false },
            onPickJob = { vm.selectJobScenario(it); debugOpen = false },
            onDismiss = { debugOpen = false },
        )
    }
}

private fun sheetTitle(r: SheetRequest?): String = when (r) {
    is SheetRequest.Ticket -> r.symbol
    SheetRequest.Blocked -> "Blocked by the sector cap"
    is SheetRequest.Position -> r.symbol
    is SheetRequest.Trade -> r.symbol
    SheetRequest.Profile -> "Profile"
    null -> ""
}

@Composable
private fun ScenarioDialog(current: Scenario, currentJob: JobScenario, onPick: (Scenario) -> Unit, onPickJob: (JobScenario) -> Unit, onDismiss: () -> Unit) {
    val c = StockBotTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.sheet,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = c.accent) } },
        title = { Text("Mock scenario", color = c.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Scenario.entries.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(s) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = s == current, onClick = { onPick(s) })
                        Column {
                            Text(s.label, color = c.text)
                            Text(s.summary, style = StockBotType.Label, color = c.muted)
                        }
                    }
                }
                Text("Job screen", style = StockBotType.Label, color = c.muted, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                JobScenario.entries.forEach { j ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPickJob(j) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = j == currentJob, onClick = { onPickJob(j) })
                        Text(j.label, color = c.text)
                    }
                }
            }
        },
    )
}
