package com.pugilistic.timer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pugilistic.timer.R
import com.pugilistic.timer.data.AccentColors
import com.pugilistic.timer.data.ThemeMode
import kotlin.math.roundToInt

/** Barlow Condensed, bundled under the SIL Open Font License (see licenses/). */
val BarlowCondensed: FontFamily = FontFamily(
    Font(R.font.barlow_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 84.sp,
        lineHeight = 84.sp,
        letterSpacing = 0.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 56.sp,
        lineHeight = 60.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.2.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.2.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.3.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.8.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.5.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFB91C2B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD8),
    onPrimaryContainer = Color(0xFF410007),
    inversePrimary = Color(0xFFFFB3B1),
    secondary = Color(0xFF8A5A00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDEA6),
    onSecondaryContainer = Color(0xFF2B1A00),
    tertiary = Color(0xFF006B62),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF9FF2E7),
    onTertiaryContainer = Color(0xFF00201D),
    background = Color(0xFFF6F2EA),
    onBackground = Color(0xFF1D1B18),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF1D1B18),
    surfaceVariant = Color(0xFFEAE3D8),
    onSurfaceVariant = Color(0xFF655F56),
    surfaceTint = Color(0xFFB91C2B),
    inverseSurface = Color(0xFF32302C),
    inverseOnSurface = Color(0xFFF5F0E8),
    outline = Color(0xFF857E74),
    outlineVariant = Color(0xFFD2C9BC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFDF8),
    surfaceDim = Color(0xFFDCD5C9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF8F1),
    surfaceContainer = Color(0xFFF8F2E8),
    surfaceContainerHigh = Color(0xFFF2ECE1),
    surfaceContainerHighest = Color(0xFFECE5D9),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF5A63),
    onPrimary = Color(0xFF3B0006),
    primaryContainer = Color(0xFF7A1019),
    onPrimaryContainer = Color(0xFFFFDAD9),
    inversePrimary = Color(0xFFB91C2B),
    secondary = Color(0xFFF4B942),
    onSecondary = Color(0xFF3F2A00),
    secondaryContainer = Color(0xFF5A3E00),
    onSecondaryContainer = Color(0xFFFFDEA6),
    tertiary = Color(0xFF5DD9CB),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF005048),
    onTertiaryContainer = Color(0xFF9FF2E7),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFF5F1EA),
    surface = Color(0xFF131316),
    onSurface = Color(0xFFF5F1EA),
    surfaceVariant = Color(0xFF26262B),
    onSurfaceVariant = Color(0xFFC9C3BA),
    surfaceTint = Color(0xFFFF5A63),
    inverseSurface = Color(0xFFF5F1EA),
    inverseOnSurface = Color(0xFF313033),
    outline = Color(0xFF938F88),
    outlineVariant = Color(0xFF3A3A40),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF34343A),
    surfaceDim = Color(0xFF0E0E10),
    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF141417),
    surfaceContainer = Color(0xFF1A1A1E),
    surfaceContainerHigh = Color(0xFF222227),
    surfaceContainerHighest = Color(0xFF2A2A30),
)

/** Phase-specific accent colors that sit outside the Material color roles. */
@Immutable
data class TimerPalette(
    val round: Color,
    val countdown: Color,
    val rest: Color,
    val complete: Color,
    val paused: Color,
    val ringTrack: Color,
)

private val LightTimerPalette = TimerPalette(
    round = Color(0xFFC81E2B),
    countdown = Color(0xFF8A5A00),
    rest = Color(0xFF006B62),
    complete = Color(0xFF177245),
    paused = Color(0xFF6B6257),
    ringTrack = Color(0xFFE3DACD),
)

private val DarkTimerPalette = TimerPalette(
    round = Color(0xFFFF5A63),
    countdown = Color(0xFFF4B942),
    rest = Color(0xFF2EC4B6),
    complete = Color(0xFF4ADE80),
    paused = Color(0xFFC9C3BA),
    ringTrack = Color(0xFF303036),
)

val LocalTimerPalette = staticCompositionLocalOf { LightTimerPalette }

@Composable
fun shouldUseDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Mixes two opaque ARGB colours; [toFraction] is the share of [to]. */
private fun blendArgb(from: Int, to: Int, toFraction: Float): Int {
    fun channel(shift: Int): Int {
        val a = (from shr shift) and 0xFF
        val b = (to shr shift) and 0xFF
        return (a * (1f - toFraction) + b * toFraction).roundToInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

/** Resolves the chosen accent for light surfaces, keeping red as the original hand-tuned scheme. */
private fun lightColorSchemeFor(accentArgb: Int): ColorScheme {
    if (AccentColors.isDefault(accentArgb)) return LightColors

    val accent = AccentColors.readableOn(accentArgb, AccentColors.LIGHT_SURFACE_ARGB)
    val onAccent = AccentColors.bestOnColor(accent, AccentColors.LIGHT_ON_ACCENT_ARGB)
    val container = blendArgb(accent, AccentColors.WHITE_ARGB, 0.82f)
    val darkVariant = AccentColors.readableOn(accentArgb, AccentColors.DARK_SURFACE_ARGB)

    return LightColors.copy(
        primary = Color(accent),
        onPrimary = Color(onAccent),
        primaryContainer = Color(container),
        onPrimaryContainer = Color(accent),
        inversePrimary = Color(darkVariant),
        surfaceTint = Color(accent),
    )
}

/** Resolves the chosen accent for dark surfaces, keeping red as the original hand-tuned scheme. */
private fun darkColorSchemeFor(accentArgb: Int): ColorScheme {
    if (AccentColors.isDefault(accentArgb)) return DarkColors

    val accent = AccentColors.readableOn(accentArgb, AccentColors.DARK_SURFACE_ARGB)
    val onAccent = AccentColors.bestOnColor(accent, AccentColors.DARK_ON_ACCENT_ARGB)
    val container = blendArgb(accent, AccentColors.DARK_SURFACE_ARGB, 0.72f)
    val lightVariant = AccentColors.readableOn(accentArgb, AccentColors.LIGHT_SURFACE_ARGB)

    return DarkColors.copy(
        primary = Color(accent),
        onPrimary = Color(onAccent),
        primaryContainer = Color(container),
        onPrimaryContainer = Color(accent),
        inversePrimary = Color(lightVariant),
        surfaceTint = Color(accent),
    )
}

private fun timerPaletteFor(darkTheme: Boolean, accentArgb: Int): TimerPalette {
    if (AccentColors.isDefault(accentArgb)) {
        return if (darkTheme) DarkTimerPalette else LightTimerPalette
    }
    val roundArgb = if (darkTheme) {
        AccentColors.readableOn(accentArgb, AccentColors.DARK_SURFACE_ARGB)
    } else {
        AccentColors.readableOn(accentArgb, AccentColors.LIGHT_SURFACE_ARGB)
    }
    val base = if (darkTheme) DarkTimerPalette else LightTimerPalette
    return base.copy(round = Color(roundArgb))
}

@Composable
fun PugilisticTheme(
    darkTheme: Boolean,
    accentColor: Int = AccentColors.DEFAULT_ARGB,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorSchemeFor(accentColor)
    } else {
        lightColorSchemeFor(accentColor)
    }
    val timerPalette = timerPaletteFor(darkTheme, accentColor)
    CompositionLocalProvider(LocalTimerPalette provides timerPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
