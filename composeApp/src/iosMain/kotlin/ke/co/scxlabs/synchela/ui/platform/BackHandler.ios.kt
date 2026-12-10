package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable

// iPhone has no system back button; the edge swipe comes with the iOS phase.
@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
