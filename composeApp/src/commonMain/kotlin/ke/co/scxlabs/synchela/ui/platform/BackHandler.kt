package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable

/**
 * The system back gesture/button. While [enabled], it runs [onBack] instead of leaving the
 * app. The handler composed last wins, so a page's own handler beats the app-wide one.
 */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)
