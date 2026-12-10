package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable

/** Dark status-bar icons on a light screen and light ones on a dark screen. */
@Composable
expect fun SystemBarsAppearance(dark: Boolean)
