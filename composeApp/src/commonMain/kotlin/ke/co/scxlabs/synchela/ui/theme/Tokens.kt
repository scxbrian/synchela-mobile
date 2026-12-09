package ke.co.scxlabs.synchela.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit

/**
 * The web app's css/tokens.css, ported value for value. Both themes are here, and every colour
 * the app draws comes from this file and nowhere else — the same rule the web app follows, so
 * a rebrand stays a one-file change on both sides.
 */
@Immutable
data class SynchelaColors(
    // Surfaces
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    // Text
    val ink: Color,
    val onInk: Color,
    val ink2: Color,
    val ink3: Color,
    // Brand and the hero card
    val accent: Color,
    val accentWash: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroFoot: Color,
    val heroInk: Color,
    val heroSub: Color,
    val heroTile: Color,
    val heroTileInk: Color,
    // Money direction
    val pos: Color,
    val posInk: Color,
    val posWash: Color,
    val neg: Color,
    val negInk: Color,
    val negWash: Color,
    val warn: Color,
    val warnInk: Color,
    val warnWash: Color,
    val track: Color,
    val isDark: Boolean,
) {
    /** --hero-bg: linear-gradient(145deg, ...). 145° measured as CSS does, from the top. */
    val heroBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(heroStart, heroEnd),
            start = Offset.Zero,
            end = Offset.Infinite,
        )
}

val LightColors = SynchelaColors(
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEDF4EF),
    line = Color(0xFFDCE9E1),
    ink = Color(0xFF121A16),
    onInk = Color(0xFFFFFFFF),
    ink2 = Color(0xFF43544B),
    ink3 = Color(0xFF64756C),
    accent = Color(0xFF139F72),
    accentWash = Color(0xFFDCF3EA),
    heroStart = Color(0xFF16A87A),
    heroEnd = Color(0xFF108A63),
    heroFoot = Color(0x57083627),
    heroInk = Color(0xFFFFFFFF),
    heroSub = Color(0xD6FFFFFF),
    heroTile = Color(0xFFFFFFFF),
    heroTileInk = Color(0xFF108A63),
    pos = Color(0xFF16A34A),
    posInk = Color(0xFF0B7A3C),
    posWash = Color(0xFFDCF3E6),
    neg = Color(0xFFE5484D),
    negInk = Color(0xFFC42B31),
    negWash = Color(0xFFFDEAEA),
    warn = Color(0xFFD99A1B),
    warnInk = Color(0xFF7A5200),
    warnWash = Color(0xFFFFF3D6),
    track = Color(0xFFCFE0D6),
    isDark = false,
)

val DarkColors = SynchelaColors(
    bg = Color(0xFF0C120F),
    surface = Color(0xFF141D18),
    surface2 = Color(0xFF1C2721),
    line = Color(0xFF27362E),
    ink = Color(0xFFEEF5F1),
    onInk = Color(0xFF0F1713),
    ink2 = Color(0xFFB8C9BF),
    ink3 = Color(0xFF8FA398),
    accent = Color(0xFF2CC793),
    accentWash = Color(0xFF163328),
    heroStart = Color(0xFF158F68),
    heroEnd = Color(0xFF0E684B),
    heroFoot = Color(0x7A052017),
    heroInk = Color(0xFFFFFFFF),
    heroSub = Color(0xD1FFFFFF),
    heroTile = Color(0xFF141D18),
    heroTileInk = Color(0xFF34D399),
    pos = Color(0xFF34D07A),
    posInk = Color(0xFF5FE39A),
    posWash = Color(0xFF12301F),
    neg = Color(0xFFF0686D),
    negInk = Color(0xFFFF8C90),
    negWash = Color(0xFF3A1A1C),
    warn = Color(0xFFE8B13C),
    warnInk = Color(0xFFF0C668),
    warnWash = Color(0xFF33290F),
    track = Color(0xFF26352D),
    isDark = true,
)

/** --r-card, --r-tile, --r-pill */
@Immutable
data class SynchelaShapes(
    val card: Dp = 24.dp,
    val tile: Dp = 14.dp,
    val pill: Dp = 999.dp,
)

/** --s-1 … --s-8, in 4dp steps, and --nav-h. */
@Immutable
data class SynchelaSpace(
    val s1: Dp = 4.dp,
    val s2: Dp = 8.dp,
    val s3: Dp = 12.dp,
    val s4: Dp = 16.dp,
    val s5: Dp = 20.dp,
    val s6: Dp = 24.dp,
    val s8: Dp = 32.dp,
    val navHeight: Dp = 64.dp,
)

/**
 * --fs-*. The web's rem values are relative to a 16px root, so 0.9375rem is 15sp. Using sp
 * keeps the person's own text-size setting working, which px would not.
 */
@Immutable
data class SynchelaFontSizes(
    val xs: TextUnit = 12.sp,
    val sm: TextUnit = 13.sp,
    val base: TextUnit = 15.sp,
    val lg: TextUnit = 18.sp,
    val xl: TextUnit = 24.sp,
    val xxl: TextUnit = 36.sp,
)

val LocalSynchelaColors = staticCompositionLocalOf { LightColors }
val LocalSynchelaShapes = staticCompositionLocalOf { SynchelaShapes() }
val LocalSynchelaSpace = staticCompositionLocalOf { SynchelaSpace() }
val LocalSynchelaFontSizes = staticCompositionLocalOf { SynchelaFontSizes() }
