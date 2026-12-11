package ke.co.scxlabs.synchela.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The same route set as the web app's js/router.js, including which routes show the month
 * navigator and which fill the screen on their own. Kept as a sealed type rather than strings
 * so a typo is a compile error.
 */
sealed interface Route {
    /** Whether the month/period navigator belongs above this screen. */
    val months: Boolean get() = false

    /** A screen with no bottom navigation: a detail or a flow, not a destination. */
    val bare: Boolean get() = false

    val title: String

    data object Login : Route { override val title = "Sign in"; override val bare = true }
    data object Onboarding : Route { override val title = "Welcome"; override val bare = true }
    data object Overview : Route { override val title = "Home"; override val months = true }
    data object Ledger : Route { override val title = "Ledger"; override val months = true }
    data object Insights : Route { override val title = "Insights"; override val months = true }
    data object Budgets : Route { override val title = "Budgets"; override val months = true }
    data object Categories : Route { override val title = "Categories" }
    data object ImportStatement : Route { override val title = "Import" }
    data object Scan : Route { override val title = "Scan"; override val bare = true }
    data object Settings : Route { override val title = "Settings" }
    data object Account : Route { override val title = "Account" }
    data class Transaction(val id: String) : Route {
        override val title = "Transaction"
        override val bare = true
    }
    data class Category(val id: String, val name: String) : Route {
        override val title = "Category"
    }
}

/**
 * The five destinations in the bottom bar. Insights is not one: it opens from Home's Insights
 * button. The last slot is the person (their photo), which opens Account.
 */
val BOTTOM_TABS: List<Pair<Route, String>> = listOf(
    Route.Overview to "home",
    Route.Ledger to "list",
    Route.Budgets to "gauge",
    Route.Categories to "tag",
    Route.Account to "user",
)

/**
 * A back stack, kept deliberately small. The web app routes on a single hash segment and the
 * app has no deep hierarchy, so a list and two operations is the whole need; a navigation
 * library can replace this later without touching a screen.
 */
class Navigator(start: Route = Route.Overview) {
    private var stack by mutableStateOf(listOf(start))

    val current: Route get() = stack.last()

    fun go(route: Route) {
        if (route == current) return
        stack = stack + route
    }

    /** Switching tabs resets the stack: a tab is a destination, not a push. */
    fun selectTab(route: Route) {
        stack = listOf(route)
    }

    fun replaceAll(route: Route) {
        stack = listOf(route)
    }

    val canGoBack: Boolean get() = stack.size > 1

    /** False when there is nothing to go back to, so the platform can handle it. */
    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack = stack.dropLast(1)
        return true
    }
}
