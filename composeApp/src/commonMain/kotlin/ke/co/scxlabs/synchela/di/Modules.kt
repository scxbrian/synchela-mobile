package ke.co.scxlabs.synchela.di

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import ke.co.scxlabs.synchela.core.network.ApiClient
import ke.co.scxlabs.synchela.core.network.AppLinks
import ke.co.scxlabs.synchela.data.repository.BudgetsRepository
import ke.co.scxlabs.synchela.data.local.JsonCache
import ke.co.scxlabs.synchela.data.repository.CategoriesRepository
import ke.co.scxlabs.synchela.data.repository.InsightsRepository
import ke.co.scxlabs.synchela.ui.screens.categories.CategoriesViewModel
import ke.co.scxlabs.synchela.ui.screens.categories.CategoryDetailViewModel
import ke.co.scxlabs.synchela.ui.screens.insights.InsightsViewModel
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.screens.budgets.BudgetsViewModel
import ke.co.scxlabs.synchela.ui.screens.account.AccountViewModel
import ke.co.scxlabs.synchela.ui.screens.entry.EntryViewModel
import ke.co.scxlabs.synchela.ui.screens.settings.SettingsViewModel
import ke.co.scxlabs.synchela.core.network.platformHttpClient
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.data.local.createDatabase
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import ke.co.scxlabs.synchela.data.repository.LedgerRepository
import ke.co.scxlabs.synchela.data.repository.OverviewRepository
import ke.co.scxlabs.synchela.ui.screens.auth.LoginViewModel
import ke.co.scxlabs.synchela.ui.screens.ledger.LedgerViewModel
import ke.co.scxlabs.synchela.ui.screens.overview.OverviewViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import ke.co.scxlabs.synchela.ui.screens.importing.ImportViewModel
import ke.co.scxlabs.synchela.ui.screens.scan.ScanViewModel
import ke.co.scxlabs.synchela.ui.screens.onboarding.OnboardingViewModel
import org.koin.core.module.dsl.viewModel
import ke.co.scxlabs.synchela.core.prefs.ThemePreference
import org.koin.dsl.module

expect val platformModule: Module

fun appModule(apiBase: String): Module = module {
    single<HttpClient> {
        platformHttpClient {
            expectSuccess = false
            install(ContentNegotiation) { json(ApiClient.DefaultJson) }
            install(HttpTimeout) {
                requestTimeoutMillis = 10_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 30_000
            }
        }
    }
    single { ApiClient(http = get(), baseUrl = apiBase, tokens = get()) }
    single { AppLinks() }
    single { PeriodStore() }
    single { SynchelaApi(get()) }
    single { ke.co.scxlabs.synchela.data.repository.ExportRepository(get(), get()) }
    single { createDatabase(get()) }

    single { OverviewRepository(db = get(), api = get(), cache = get()) }
    single { ThemePreference(get()) }
    single { ke.co.scxlabs.synchela.core.prefs.BalancePrivacy(get()) }
    single { ke.co.scxlabs.synchela.core.network.ConnectionMonitor(get()) }
    single { ke.co.scxlabs.synchela.data.repository.ImportJobs(get()) }
    single { ke.co.scxlabs.synchela.ui.screens.onboarding.IntroStore(get()) }
    single { ke.co.scxlabs.synchela.core.security.AppLock(vault = get(), biometrics = get(), api = get(), db = get()) }
    single { ke.co.scxlabs.synchela.data.repository.EditRepository(api = get(), sync = get(), ledger = get()) }
    single { ke.co.scxlabs.synchela.data.repository.AccountRepository(api = get(), cache = get(), sms = get()) }
    single { LedgerRepository(db = get(), api = get(), cache = get()) }
    single { BudgetsRepository(db = get(), api = get()) }
    single { JsonCache(get()) }
    single { ke.co.scxlabs.synchela.core.notify.Alerts(api = get(), db = get(), notifier = get()) }
    single { InsightsRepository(cache = get(), api = get()) }
    single { CategoriesRepository(cache = get(), api = get()) }
    single { SyncEngine(db = get(), api = get()) }
    single { ke.co.scxlabs.synchela.core.sms.SmsCapture(
        inbox = get(), sync = get(), db = get(), background = get(), alerts = get(),
        serverReader = { runCatching { get<SynchelaApi>().smsParserVersion() }.getOrNull() },
    ) }
    single { AuthRepository(api = get(), tokens = get(), db = get(), device = get()) }

    viewModelOf(::LoginViewModel)
    viewModelOf(::OverviewViewModel)
    viewModelOf(::LedgerViewModel)
    viewModelOf(::BudgetsViewModel)
    viewModelOf(::AccountViewModel)
    viewModelOf(::EntryViewModel)
    viewModelOf(::ImportViewModel)
    viewModelOf(::ScanViewModel)
    viewModel { (intro: Boolean) -> OnboardingViewModel(intro, get(), get(), get(), get(), get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::InsightsViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModelOf(::CategoryDetailViewModel)
}

fun initKoin(apiBase: String, extra: KoinApplication.() -> Unit = {}) = startKoin {
    extra()
    modules(platformModule, appModule(apiBase))
}
