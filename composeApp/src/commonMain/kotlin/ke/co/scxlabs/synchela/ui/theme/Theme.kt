package ke.co.scxlabs.synchela.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Wraps the app. Material 3 is still underneath (so its components look right), but screens
 * read colours from [Synchela] rather than from MaterialTheme: the palette has tokens Material
 * has no slot for, such as the hero gradient and the money-direction washes.
 */
@Composable
fun SynchelaTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    val material = remember(colors) {
        val scheme = if (dark) {
            darkColorScheme(
                primary = colors.accent,
                onPrimary = colors.onInk,
                background = colors.bg,
                onBackground = colors.ink,
                surface = colors.surface,
                onSurface = colors.ink,
                surfaceVariant = colors.surface2,
                onSurfaceVariant = colors.ink2,
                outline = colors.line,
                error = colors.neg,
            )
        } else {
            lightColorScheme(
                primary = colors.accent,
                onPrimary = colors.onInk,
                background = colors.bg,
                onBackground = colors.ink,
                surface = colors.surface,
                onSurface = colors.ink,
                surfaceVariant = colors.surface2,
                onSurfaceVariant = colors.ink2,
                outline = colors.line,
                error = colors.neg,
            )
        }
        scheme
    }

    CompositionLocalProvider(
        LocalSynchelaColors provides colors,
        LocalSynchelaShapes provides SynchelaShapes(),
        LocalSynchelaSpace provides SynchelaSpace(),
        LocalSynchelaFontSizes provides SynchelaFontSizes(),
    ) {
        MaterialTheme(
            colorScheme = material,
            typography = synchelaTypography(),
            content = content,
        )
    }
}

/**
 * Manrope, once the font files are in composeApp/src/commonMain/composeResources/font. Until
 * then this is the platform's own sans, which is close enough to build against and wrong
 * enough to notice.
 */
@Composable
private fun synchelaTypography(): Typography {
    val sizes = SynchelaFontSizes()
    return Typography(
        displaySmall = TextStyle(fontSize = sizes.xxl, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineSmall = TextStyle(fontSize = sizes.xl, fontWeight = FontWeight.Bold),
        titleMedium = TextStyle(fontSize = sizes.lg, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = sizes.base, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontSize = sizes.sm, fontWeight = FontWeight.Normal),
        labelSmall = TextStyle(fontSize = sizes.xs, fontWeight = FontWeight.Medium),
    )
}

/** Shorthand so screens read `Synchela.colors.accent`. */
object Synchela {
    val colors: SynchelaColors
        @Composable @ReadOnlyComposable get() = LocalSynchelaColors.current
    val shapes: SynchelaShapes
        @Composable @ReadOnlyComposable get() = LocalSynchelaShapes.current
    val space: SynchelaSpace
        @Composable @ReadOnlyComposable get() = LocalSynchelaSpace.current
    val fontSizes: SynchelaFontSizes
        @Composable @ReadOnlyComposable get() = LocalSynchelaFontSizes.current
}
