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
import androidx.compose.runtime.saveable.rememberSaveable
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
import ke.co.scxlabs.synchela.ui.components.PullToRefresh
import ke.co.scxlabs.synchela.ui.components.StubScreen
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
import ke.co.scxlabs.synchela.ui.screens.account.AccountScreen
import ke.co.scxlabs.synchela.ui.screens.account.AccountViewModel
import ke.co.scxlabs.synchela.ui.screens.settings.SettingsScreen
import ke.co.scxlabs.synchela.ui.screens.settings.SettingsViewModel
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
import kotlinx.coroutines.flow.first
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
        // Signing out (here, from the lock, or a lost session) takes the PIN with it.
        val appLock = koinInject<ke.co.scxlabs.synchela.core.security.AppLock>()
        var hadSession by remember { mutableStateOf(false) }
        LaunchedEffect(current == null) {
            // Only a session that ends, not the moment before the saved one is restored.
            if (current != null) hadSession = true else if (hadSession) { appLock.forget(); hadSession = false }
        }
        if (current == null) {
            val loginViewModel = koinViewModel<LoginViewModel>()
            LoginScreen(viewModel = loginViewModel, onSignedIn = { navigator.replaceAll(Route.Overview) })
            return@SynchelaTheme
        }

        val name = current.displayName?.takeIf { it.isNotBlank() } ?: current.email.substringBefore('@')
        // Straight after an email sign-up: the code is already on its way. "Later" moves on;
        // Account keeps a "Verify your email" row until it's done.
        var verifyLater by rememberSaveable(current.userId) { mutableStateOf(false) }
        if (!current.emailVerified && !current.onboarded && !verifyLater) {
            ke.co.scxlabs.synchela.ui.screens.auth.VerifyEmailPage(
                email = current.email,
                codeAlreadySent = true,
                onVerified = {},
                onLater = { verifyLater = true },
            )
            return@SynchelaTheme
        }
        if (!current.onboarded) {
            val setup = koinViewModel<ke.co.scxlabs.synchela.ui.screens.onboarding.OnboardingViewModel>(
                key = "onboarding-setup-${current.userId}",
                parameters = { org.koin.core.parameter.parametersOf(false) },
            )
            ke.co.scxlabs.synchela.ui.screens.onboarding.OnboardingScreen(
                viewModel = setup,
                firstName = current.displayName?.trim()?.split(" ")?.firstOrNull(),
                onFinished = { navigator.replaceAll(Route.Overview) },
            )
            return@SynchelaTheme
        }
        val lock = koinInject<ke.co.scxlabs.synchela.core.security.AppLock>()
        val locked by lock.locked.collectAsState()
        val lockScope = rememberCoroutineScope()
        // Home is heavy to build. Behind the lock at a cold start it waits until the cards have
        // landed (or until unlocked), so it doesn't stall their animation.
        var shellReady by remember { mutableStateOf(!locked) }
        LaunchedEffect(locked) {
            if (locked) {
                kotlinx.coroutines.withTimeoutOrNull(4_000) {
                    ke.co.scxlabs.synchela.ui.screens.lock.LockIntro.settled.first { it }
                }
            }
            shellReady = true
        }
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
            if (shellReady) Shell(navigator, displayName = name, avatarUrl = current.avatarUrl)
            if (locked) {
                ke.co.scxlabs.synchela.ui.screens.lock.LockScreen(
                    lock = lock,
                    name = name,
                    avatarUrl = current.avatarUrl,
                    onSignOut = { lockScope.launch { auth.signOut() } },
                )
            }
        }
    }
}


@Composable
private fun Shell(navigator: Navigator, displayName: String, avatarUrl: String? = null) {
    val colors = Synchela.colors
    val route = navigator.current
    // Back walks the page history; on another tab with no history it returns Home, and only
    // from Home does it leave the app (Android's usual pattern).
    ke.co.scxlabs.synchela.ui.platform.BackHandler(enabled = navigator.canGoBack || route != Route.Overview) {
        if (!navigator.back()) navigator.selectTab(Route.Overview)
    }
    val periods = koinInject<PeriodStore>()
    val links = koinInject<AppLinks>()
    val sync = koinInject<SyncEngine>()
    // The person's own unsent entries; queued SMS show on their own progress bar.
    val pending by sync.pendingOwn.collectAsState(initial = 0)
    val uriHandler = LocalUriHandler.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // The nav and header stay put; only the page scrolls.
    val monitor = koinInject<ke.co.scxlabs.synchela.core.network.ConnectionMonitor>()
    val connection by monitor.state.collectAsState()
    // The web checks on load and when the browser says the network changed; the app asks every
    // 30 s while it is open, and on every tap of the dot or pull-to-refresh.
    LaunchedEffect(Unit) {
        while (true) {
            monitor.check()
            kotlinx.coroutines.delay(30_000)
        }
    }
    val refreshHost = remember { ke.co.scxlabs.synchela.ui.components.RefreshHost() }
    var entryKind by remember { mutableStateOf<String?>(null) }
    var entryPrefill by remember { mutableStateOf<ke.co.scxlabs.synchela.ui.screens.entry.EntryDraft?>(null) }

    val toast: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }
    // No prices and no links out to buy (store rules): a sheet with what Pro includes.
    var proInfo by remember { mutableStateOf(false) }
    val seePlans = { proInfo = true }

    CompositionLocalProvider(LocalToast provides toast, ke.co.scxlabs.synchela.ui.components.LocalRefreshHost provides refreshHost, ke.co.scxlabs.synchela.ui.components.LocalOpenEntry provides { kind: String -> entryPrefill = null; entryKind = kind },
        ke.co.scxlabs.synchela.ui.components.LocalOpenDraft provides { draft -> entryPrefill = draft; entryKind = draft.kind }) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.bg)
                .accentGlow()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Column(Modifier.fillMaxSize()) {
                // The web's header scrolls away with the page; here it slides away with the nav.
                if (!route.bare) {
                    TopBar(
                        title = route.title,
                        home = route == Route.Overview,
                        connection = connection,
                        pending = pending,
                        onCheckConnection = { scope.launch { monitor.check() } },
                        onSettings = { if (route == Route.Settings) navigator.back() else navigator.go(Route.Settings) },
                        onLogo = { navigator.selectTab(Route.Overview) },
                        settingsActive = route == Route.Settings,
                        onBack = if (navigator.canGoBack) ({ navigator.back() }) else null,
                    )
                }
                // Until each screen places its own period controls as the web does, the
                // remaining period screens get "Month ▾  ‹ December ›" under the header.
                if (route == Route.Insights) {
                    PeriodRow(periods, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
                PullToRefresh(refreshHost, onAlso = { scope.launch { monitor.check() } }) {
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
                ke.co.scxlabs.synchela.ui.screens.importing.ImportBar(
                    jobs = koinInject(),
                    onFinished = { refreshHost.action?.invoke() },
                    modifier = Modifier.padding(bottom = if (route.bare) 12.dp else 0.dp),
                )
                if (!route.bare) {
                    FloatingNav(
                        tabs = BOTTOM_TABS,
                        current = route,
                        visible = true,
                        onSelect = { navigator.selectTab(it) },
                        displayName = displayName,
                        avatarUrl = avatarUrl,
                    )
                }
            }
        }
        if (proInfo) ke.co.scxlabs.synchela.ui.components.ProInfoSheet { proInfo = false }
        entryKind?.let { kind ->
            ke.co.scxlabs.synchela.ui.screens.entry.EntrySheet(
                viewModel = koinViewModel<ke.co.scxlabs.synchela.ui.screens.entry.EntryViewModel>(),
                kind = kind,
                prefill = entryPrefill,
                onImport = { navigator.go(Route.ImportStatement) },
                onClose = { saved ->
                    entryKind = null
                    entryPrefill = null
                    if (saved) refreshHost.action?.invoke()
                },
            )
        }
    }
}

@Composable
private fun Screen(route: Route, navigator: Navigator, periods: PeriodStore, seePlans: () -> Unit) {
    val openEntryFromImport = ke.co.scxlabs.synchela.ui.components.LocalOpenEntry.current
    when (route) {
        Route.Overview -> OverviewScreen(
            viewModel = koinViewModel<OverviewViewModel>(),
            periods = periods,
            contentPadding = screenPadding(),
            actions = HomeActions(
                openTransaction = { navigator.go(Route.Transaction(it)) },
                openLedger = { navigator.selectTab(Route.Ledger) },
                openInsights = { navigator.go(Route.Insights) },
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
        Route.ImportStatement -> ke.co.scxlabs.synchela.ui.screens.importing.ImportScreen(
            viewModel = koinViewModel<ke.co.scxlabs.synchela.ui.screens.importing.ImportViewModel>(),
            onSeePlans = seePlans,
            onScan = { navigator.go(Route.Scan) },
            onManual = { openEntryFromImport("expense") },
        )
        Route.Scan -> ke.co.scxlabs.synchela.ui.screens.scan.ScanScreen(
            viewModel = koinViewModel<ke.co.scxlabs.synchela.ui.screens.scan.ScanViewModel>(),
            onBack = { navigator.back() },
            onSeePlans = seePlans,
            onOpenTransaction = { navigator.go(Route.Transaction(it)) },
        )
        Route.Settings -> SettingsScreen(
            viewModel = koinViewModel<SettingsViewModel>(),
            onBack = { navigator.back() },
            onImport = { navigator.go(Route.ImportStatement) },
            onOpenTransaction = { navigator.go(Route.Transaction(it)) },
        )
        Route.Account -> AccountScreen(
            viewModel = koinViewModel<AccountViewModel>(),
            onSeePlans = seePlans,
            onImport = { navigator.go(Route.ImportStatement) },
        )
        Route.Login, Route.Onboarding -> Unit
    }
}
