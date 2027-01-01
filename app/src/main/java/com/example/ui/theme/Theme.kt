package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class StayOnTrackColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val inkSubtle: Color,
    val mint: Color,
    val coral: Color,
    val sky: Color,
    val violet: Color,
    val tangerine: Color,
    val lemon: Color,
    val mintSoft: Color,
    val coralSoft: Color
)

private val LightExtendedColors = StayOnTrackColors(
    isDark = false,
    cardBorder = LightBorder,
    inkSubtle = LightInkSubtle,
    mint = PopMint,
    coral = PopCoral,
    sky = PopSky,
    violet = PopViolet,
    tangerine = PopTangerine,
    lemon = PopLemon,
    mintSoft = PopMintSoftLight,
    coralSoft = PopCoralSoftLight
)

private val DarkExtendedColors = StayOnTrackColors(
    isDark = true,
    cardBorder = DarkBorder,
    inkSubtle = DarkInkSubtle,
    mint = PopMint,
    coral = PopCoral,
    sky = PopSky,
    violet = PopViolet,
    tangerine = PopTangerine,
    lemon = PopLemon,
    mintSoft = PopMintSoftDark,
    coralSoft = PopCoralSoftDark
)

val LocalStayOnTrackColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = LightInk,
    onPrimary = LightSurface,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightInk,
    secondary = PopMint,
    onSecondary = Color.White,
    secondaryContainer = PopMintSoftLight,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = PopCoral,
    onTertiary = Color.White,
    tertiaryContainer = PopCoralSoftLight,
    onTertiaryContainer = Color(0xFF991B1B),
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = PopCoral,
    onError = Color.White,
    errorContainer = PopCoralSoftLight,
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkInk,
    onPrimary = DarkBackground,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkInk,
    secondary = PopMint,
    onSecondary = Color(0xFF052E1F),
    secondaryContainer = PopMintSoftDark,
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = PopCoral,
    onTertiary = Color(0xFF3A0E10),
    tertiaryContainer = PopCoralSoftDark,
    onTertiaryContainer = Color(0xFFFCA5A5),
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = PopCoral,
    onError = Color(0xFF3A0E10),
    errorContainer = PopCoralSoftDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

val StayOnTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

@Composable
fun StayOnTrackTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalStayOnTrackColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StayOnTrackTypography,
            shapes = StayOnTrackShapes,
            content = content
        )
    }
}

object StayOnTrackDefaults {
    val colors: StayOnTrackColors
        @Composable get() = LocalStayOnTrackColors.current
}
