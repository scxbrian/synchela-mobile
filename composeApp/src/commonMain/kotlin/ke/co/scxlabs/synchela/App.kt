package ke.co.scxlabs.synchela

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.core.network.ApiClient
import ke.co.scxlabs.synchela.core.network.AppLinks
import ke.co.scxlabs.synchela.core.prefs.ThemeMode
import ke.co.scxlabs.synchela.core.prefs.ThemePreference
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import ke.co.scxlabs.synchela.domain.insights.SignalTarget
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.components.FloatingNav
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.PeriodRow
import ke.co.scxlabs.synchela.ui.components.StubScreen
import ke.co.scxlabs.synchela.ui.components.SyncStatus
import ke.co.scxlabs.synchela.ui.components.TopBar
import ke.co.scxlabs.synchela.ui.components.accentGlow
import ke.co.scxlabs.synchela.ui.components.screenPadding
import ke.co.scxlabs.synchela.ui.navigation.BOTTOM_TABS
import ke.co.scxlabs.synchela.ui.navigation.Navigator
import ke.co.scxlabs.synchela.ui.navigation.Route
import ke.co.scxlabs.synchela.ui.platform.SystemBarsAppearance
import ke.co.scxlabs.synchela.ui.screens.auth.LoginScreen
import ke.co.scxlabs.synchela.ui.screens.auth.LoginViewModel
import ke.co.scxlabs.synchela.ui.screens.budgets.BudgetsScreen
import ke.co.scxlabs.synchela.ui.screens.budgets.BudgetsViewModel
import ke.co.scxlabs.synchela.ui.screens.categories.CategoriesScreen
import ke.co.scxlabs.synchela.ui.screens.categories.CategoriesViewModel
import ke.co.scxlabs.synchela.ui.screens.categories.CategoryDetailScreen
import ke.co.scxlabs.synchela.ui.screens.categories.CategoryDetailViewModel
import ke.co.scxlabs.synchela.ui.screens.insights.InsightsScreen
import ke.co.scxlabs.synchela.ui.screens.insights.InsightsViewModel
import ke.co.scxlabs.synchela.ui.screens.ledger.LedgerScreen
import ke.co.scxlabs.synchela.ui.screens.ledger.LedgerViewModel
import ke.co.scxlabs.synchela.ui.screens.overview.HomeActions
import ke.co.scxlabs.synchela.ui.screens.overview.OverviewScreen
import ke.co.scxlabs.synchela.ui.screens.overview.OverviewViewModel
import ke.co.scxlabs.synchela.ui.screens.transaction.TransactionDetailScreen
import ke.co.scxlabs.synchela.ui.theme.Synchela
import ke.co.scxlabs.synchela.ui.theme.SynchelaTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    val themePref = koinInject<ThemePreference>()
    val mode by themePref.mode.collectAsState(initial = ThemeMode.SYSTEM)
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    SynchelaTheme(dark = dark) {
        SystemBarsAppearance(dark)
        val auth = koinInject<AuthRepository>()
        val client = koinInject<ApiClient>()
        val session by auth.session.collectAsState()
        val navigator = remember { Navigator(Route.Overview) }

        LaunchedEffect(Unit) {
            auth.restore()
            auth.confirm()
        }

        LaunchedEffect(Unit) {
            client.unauthorized.collect {
                auth.signOut()
                navigator.replaceAll(Route.Overview)
            }
        }

        val current = session
        if (current == null) {
            val loginViewModel = koinViewModel<LoginViewModel>()
            LoginScreen(viewModel = loginViewModel, onSignedIn = { navigator.replaceAll(Route.Overview) })
            return@SynchelaTheme
        }

        Shell(navigator, displayName = current.displayName?.takeIf { it.isNotBlank() } ?: current.email.substringBefore('@'))
    }
}

/** "Good morning" before noon, "Good afternoon" until five, then "Good evening", in Nairobi. */
private fun greeting(): String {
    val hour = Clock.System.now().toLocalDateTime(Nairobi.zone).hour
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
private fun Shell(navigator: Navigator, displayName: String) {
    val colors = Synchela.colors
    val route = navigator.current
    val periods = koinInject<PeriodStore>()
    val links = koinInject<AppLinks>()
    val sync = koinInject<SyncEngine>()
    val pending by sync.pendingCount.collectAsState(initial = 0)
    val uriHandler = LocalUriHandler.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // The web's nav slides away while scrolling down and returns on the way back up.
    var navVisible by remember { mutableStateOf(true) }
    LaunchedEffect(route) { navVisible = true }
    val scrollWatcher = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -6f) navVisible = false
                if (available.y > 6f) navVisible = true
                return Offset.Zero
            }
        }
    }

    val toast: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }
    val seePlans = { uriHandler.openUri(links.plans) }

    CompositionLocalProvider(LocalToast provides toast) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.bg)
                .accentGlow()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Column(Modifier.fillMaxSize()) {
                // The web's header scrolls away with the page; here it slides away with the nav.
                AnimatedVisibility(visible = !route.bare && navVisible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    TopBar(
                        title = route.title,
                        displayName = displayName,
                        home = route == Route.Overview,
                        status = if (pending > 0) SyncStatus.PENDING else SyncStatus.SYNCED,
                        greeting = greeting(),
                        onAvatar = { navigator.go(Route.Account) },
                        onSettings = { if (route == Route.Settings) navigator.back() else navigator.go(Route.Settings) },
                        onLogo = { navigator.selectTab(Route.Overview) },
                        settingsActive = route == Route.Settings,
                    )
                }
                // Until each screen places its own period controls as the web does, the
                // remaining period screens get "Month ▾  ‹ December ›" under the header.
                if (route == Route.Insights) {
                    PeriodRow(periods, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
                Box(Modifier.fillMaxSize().nestedScroll(scrollWatcher)) {
                    Screen(route, navigator, periods, seePlans)
                }
            }

            Column(
                Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                SnackbarHost(snackbar, Modifier.padding(horizontal = 12.dp)) { data ->
                    Snackbar(containerColor = colors.ink, contentColor = colors.onInk) {
                        Text(data.visuals.message)
                    }
                }
                if (!route.bare) {
                    FloatingNav(
                        tabs = BOTTOM_TABS,
                        current = route,
                        visible = navVisible,
                        onSelect = { navigator.selectTab(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Screen(route: Route, navigator: Navigator, periods: PeriodStore, seePlans: () -> Unit) {
    when (route) {
        Route.Overview -> OverviewScreen(
            viewModel = koinViewModel<OverviewViewModel>(),
            periods = periods,
            contentPadding = screenPadding(),
            actions = HomeActions(
                openTransaction = { navigator.go(Route.Transaction(it)) },
                openLedger = { navigator.selectTab(Route.Ledger) },
                openInsights = { navigator.selectTab(Route.Insights) },
                openBudgets = { navigator.selectTab(Route.Budgets) },
                openScan = { navigator.go(Route.Scan) },
                seePlans = seePlans,
            ),
        )
        Route.Ledger -> LedgerScreen(
            viewModel = koinViewModel<LedgerViewModel>(),
            periods = periods,
            onOpenTransaction = { navigator.go(Route.Transaction(it)) },
        )
        Route.Insights -> InsightsScreen(
            viewModel = koinViewModel<InsightsViewModel>(),
            onSeePlans = seePlans,
            onOpen = { target ->
                navigator.selectTab(
                    when (target) {
                        SignalTarget.CATEGORIES -> Route.Categories
                        SignalTarget.LEDGER -> Route.Ledger
                        SignalTarget.BUDGETS -> Route.Budgets
                    },
                )
            },
        )
        Route.Budgets -> BudgetsScreen(
            viewModel = koinViewModel<BudgetsViewModel>(),
            periods = periods,
            onSeePlans = seePlans,
        )
        Route.Categories -> CategoriesScreen(
            viewModel = koinViewModel<CategoriesViewModel>(),
            onOpenCategory = { id, name -> navigator.go(Route.Category(id, name)) },
        )
        is Route.Transaction -> {
            // The same Ledger view model the tab uses, so "›" on the name opens a search there.
            val ledger = koinViewModel<LedgerViewModel>()
            TransactionDetailScreen(
                transactionId = route.id,
                onBack = { navigator.back() },
                onSearchLedger = { q ->
                    ledger.onQueryChange(q)
                    navigator.go(Route.Ledger)
                },
            )
        }
        is Route.Category -> CategoryDetailScreen(
            categoryId = route.id,
            fallbackName = route.name,
            viewModel = koinViewModel<CategoryDetailViewModel>(key = "category:${route.id}"),
            onBack = { navigator.back() },
            onOpenTransaction = { navigator.go(Route.Transaction(it)) },
        )
        Route.ImportStatement -> StubScreen("Import", "Upload a PDF statement and poll the job.")
        Route.Scan -> StubScreen("Scan", "Receipt and QR scanning arrive in a later update.")
        Route.Settings -> StubScreen("Settings", "Appearance, import and policies arrive in the next update.")
        Route.Account -> StubScreen("Account", "Profile, plan and security arrive in the next update.")
        Route.Login, Route.Onboarding -> Unit
    }
}
