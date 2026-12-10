package ke.co.scxlabs.synchela

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import ke.co.scxlabs.synchela.core.network.ApiClient
import ke.co.scxlabs.synchela.core.network.AppLinks
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.components.PeriodNavigator
import ke.co.scxlabs.synchela.ui.screens.budgets.BudgetsScreen
import ke.co.scxlabs.synchela.ui.screens.budgets.BudgetsViewModel
import androidx.compose.ui.platform.LocalUriHandler
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.StubScreen
import ke.co.scxlabs.synchela.ui.navigation.BOTTOM_TABS
import ke.co.scxlabs.synchela.ui.navigation.Navigator
import ke.co.scxlabs.synchela.ui.navigation.Route
import ke.co.scxlabs.synchela.ui.screens.auth.LoginScreen
import ke.co.scxlabs.synchela.ui.screens.auth.LoginViewModel
import ke.co.scxlabs.synchela.ui.screens.ledger.LedgerScreen
import ke.co.scxlabs.synchela.ui.screens.ledger.LedgerViewModel
import ke.co.scxlabs.synchela.ui.screens.overview.OverviewScreen
import ke.co.scxlabs.synchela.ui.screens.overview.OverviewViewModel
import ke.co.scxlabs.synchela.ui.screens.transaction.TransactionDetailScreen
import ke.co.scxlabs.synchela.ui.theme.Synchela
import ke.co.scxlabs.synchela.ui.theme.SynchelaTheme
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    SynchelaTheme {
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

        if (session == null) {
            val loginViewModel = koinViewModel<LoginViewModel>()
            LoginScreen(viewModel = loginViewModel, onSignedIn = { navigator.replaceAll(Route.Overview) })
            return@SynchelaTheme
        }

        Shell(navigator)
    }
}

@Composable
private fun Shell(navigator: Navigator) {
    val colors = Synchela.colors
    val route = navigator.current
    val periods = koinInject<PeriodStore>()
    val links = koinInject<AppLinks>()
    val uriHandler = LocalUriHandler.current

    Scaffold(
        containerColor = colors.bg,
        bottomBar = {
            if (!route.bare) {
                NavigationBar(containerColor = colors.surface) {
                    BOTTOM_TABS.forEach { (tab, glyph) ->
                        NavigationBarItem(
                            selected = tab == route,
                            onClick = { navigator.selectTab(tab) },
                            icon = {
                                Glyph(
                                    name = glyph,
                                    tint = if (tab == route) colors.accent else colors.ink3,
                                )
                            },
                            label = { Text(tab.title) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().background(colors.bg).padding(padding)) {
          if (route.months) PeriodNavigator(store = periods)
          Box(Modifier.fillMaxSize()) {
            when (route) {
                Route.Overview -> OverviewScreen(
                    viewModel = koinViewModel<OverviewViewModel>(),
                    onOpenTransaction = { navigator.go(Route.Transaction(it)) },
                )
                Route.Ledger -> LedgerScreen(
                    viewModel = koinViewModel<LedgerViewModel>(),
                    onOpenTransaction = { navigator.go(Route.Transaction(it)) },
                )
                Route.Insights -> StubScreen("Insights", "Channels, categories and wallets, from GET /insights.")
                Route.Budgets -> BudgetsScreen(
                    viewModel = koinViewModel<BudgetsViewModel>(),
                    onSeePlans = { uriHandler.openUri(links.plans) },
                )
                Route.Categories -> StubScreen("Categories", "Recategorise and merge, from /categories.")
                is Route.Transaction -> TransactionDetailScreen(
                    transactionId = route.id,
                    onBack = { navigator.back() },
                )
                is Route.Category -> StubScreen("Category", route.name)
                Route.ImportStatement -> StubScreen("Import", "Upload a PDF statement and poll the job.")
                Route.Scan -> StubScreen("Scan", "Receipt QR and OCR.")
                Route.Settings -> StubScreen("Settings", "Accounts, devices, sign out.")
                Route.Account -> StubScreen("Account", "Profile and reconciliation.")
                Route.Login, Route.Onboarding -> Column { }
            }
          }
        }
    }
}
