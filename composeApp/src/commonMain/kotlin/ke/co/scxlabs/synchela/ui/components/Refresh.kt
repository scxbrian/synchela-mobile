package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Pull-to-refresh is one gesture in the shell; each screen says what "refresh" means for it
 * with [RefreshOnPull]. A screen that says nothing just re-checks the connection.
 */
class RefreshHost {
    internal var action: (() -> Unit)? by mutableStateOf(null)
    internal var busy: Boolean by mutableStateOf(false)
    internal var owner: Any? = null
}

val LocalRefreshHost = staticCompositionLocalOf { RefreshHost() }

/** Opens the "Record transaction" sheet with "expense", "income" or "transfer" chosen. */
val LocalOpenEntry = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Opens the entry sheet already filled in (a scanned receipt, for example). */
val LocalOpenDraft = staticCompositionLocalOf<(ke.co.scxlabs.synchela.ui.screens.entry.EntryDraft) -> Unit> { {} }

/** [refreshing] is the screen's own loading flag, so the spinner stays until the data is in. */
@Composable
fun RefreshOnPull(refreshing: Boolean, onRefresh: () -> Unit) {
    val host = LocalRefreshHost.current
    val key = remember { Any() }
    SideEffect {
        host.owner = key
        host.action = onRefresh
        host.busy = refreshing
    }
    DisposableEffect(host) {
        onDispose {
            if (host.owner === key) {
                host.owner = null
                host.action = null
                host.busy = false
            }
        }
    }
}

/**
 * Pulling down on any page runs that page's refresh. The spinner shows only for a pull, not for
 * the refresh a screen does by itself on opening, and stays until the screen's data is back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefresh(host: RefreshHost, onAlso: () -> Unit, content: @Composable () -> Unit) {
    val colors = Synchela.colors
    val scope = rememberCoroutineScope()
    val state = rememberPullToRefreshState()
    var pulling by remember { mutableStateOf(false) }
    PullToRefreshBox(
        isRefreshing = pulling,
        onRefresh = {
            pulling = true
            onAlso()
            scope.launch {
                val action = host.action
                if (action != null) {
                    action()
                    delay(350)
                    withTimeoutOrNull(15_000) { snapshotFlow { host.busy }.first { !it } }
                } else {
                    delay(700)
                }
                pulling = false
            }
        },
        state = state,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = pulling,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = colors.surface,
                color = colors.accent,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) { content() }
    }
}
