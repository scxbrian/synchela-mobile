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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.resources.Res
import ke.co.scxlabs.synchela.resources.manrope_bold
import ke.co.scxlabs.synchela.resources.manrope_extrabold
import ke.co.scxlabs.synchela.resources.manrope_medium
import ke.co.scxlabs.synchela.resources.manrope_regular
import ke.co.scxlabs.synchela.resources.manrope_semibold
import org.jetbrains.compose.resources.Font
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
 * Manrope, the web's font: static weights cut from the web's own variable font file
 * (docs/gen_font.py). Every Material text style uses it, so a Text with no style still matches.
 */
@Composable
fun manrope(): FontFamily = FontFamily(
    Font(Res.font.manrope_regular, FontWeight.Normal),
    Font(Res.font.manrope_medium, FontWeight.Medium),
    Font(Res.font.manrope_semibold, FontWeight.SemiBold),
    Font(Res.font.manrope_bold, FontWeight.Bold),
    Font(Res.font.manrope_extrabold, FontWeight.ExtraBold),
)

@Composable
private fun synchelaTypography(): Typography {
    val sizes = SynchelaFontSizes()
    val family = manrope()
    val base = Typography()
    fun TextStyle.m() = copy(fontFamily = family)
    return Typography(
        displayLarge = base.displayLarge.m(),
        displayMedium = base.displayMedium.m(),
        displaySmall = TextStyle(fontFamily = family, fontSize = sizes.xxl, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.9).sp),
        headlineLarge = base.headlineLarge.m(),
        headlineMedium = base.headlineMedium.m(),
        headlineSmall = TextStyle(fontFamily = family, fontSize = sizes.xl, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.m(),
        titleMedium = TextStyle(fontFamily = family, fontSize = sizes.lg, fontWeight = FontWeight.ExtraBold),
        titleSmall = base.titleSmall.m(),
        bodyLarge = TextStyle(fontFamily = family, fontSize = sizes.base, fontWeight = FontWeight.Medium),
        bodyMedium = TextStyle(fontFamily = family, fontSize = sizes.sm, fontWeight = FontWeight.Medium),
        bodySmall = base.bodySmall.m(),
        labelLarge = TextStyle(fontFamily = family, fontSize = sizes.base, fontWeight = FontWeight.Bold),
        labelMedium = base.labelMedium.m(),
        labelSmall = TextStyle(fontFamily = family, fontSize = sizes.xs, fontWeight = FontWeight.SemiBold),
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
