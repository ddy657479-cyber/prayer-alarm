package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private fun buildDarkColorScheme(palette: ThemePalette) = darkColorScheme(
    primary = palette.darkPrimary,
    onPrimary = Color.White,
    primaryContainer = palette.darkContainer,
    onPrimaryContainer = Color(0xFFF2EBFF),
    secondary = palette.darkSecondary,
    onSecondary = Color(0xFF150A24),
    secondaryContainer = palette.darkCardHigh,
    onSecondaryContainer = TextWhite,
    tertiary = palette.darkSecondary,
    onTertiary = Color(0xFF150A24),
    background = palette.darkBg,
    onBackground = TextWhite,
    surface = palette.darkCard,
    onSurface = TextWhite,
    surfaceVariant = palette.darkCardHigh,
    onSurfaceVariant = TextLavenderMuted,
    surfaceContainerLowest = palette.darkBg,
    surfaceContainerLow = palette.darkCardLow,
    surfaceContainer = palette.darkCard,
    surfaceContainerHigh = palette.darkCardHigh,
    surfaceContainerHighest = palette.darkBorder,
    outline = palette.darkPrimary.copy(alpha = 0.6f),
    outlineVariant = palette.darkBorder,
    error = RoseDanger,
    onError = Color(0xFF3E0014),
    errorContainer = RoseContainerDark,
    onErrorContainer = RoseDanger
)

private fun buildLightColorScheme(palette: ThemePalette) = lightColorScheme(
    primary = palette.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = palette.lightContainer,
    onPrimaryContainer = Color(0xFF1B122A),
    secondary = palette.darkPrimary,
    onSecondary = Color.White,
    secondaryContainer = palette.lightContainer,
    onSecondaryContainer = Color(0xFF28193E),
    tertiary = palette.darkSecondary,
    onTertiary = Color.White,
    background = Color(0xFFF7F5FA),
    onBackground = Color(0xFF181124),
    surface = Color.White,
    onSurface = Color(0xFF181124),
    surfaceVariant = Color(0xFFEDE8F5),
    onSurfaceVariant = Color(0xFF5D5170),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3EFF9),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFECE6F5),
    surfaceContainerHighest = Color(0xFFE1D8EE),
    outline = palette.lightPrimary.copy(alpha = 0.45f),
    outlineVariant = Color(0xFFDDD5EA),
    error = RoseDangerLight,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = RoseDangerLight
)

val ModernShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PrayerAlarmTheme(
    darkTheme: Boolean = true,
    palette: ThemePalette = ThemePalette.VIOLET,
    forceRtl: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) buildDarkColorScheme(palette) else buildLightColorScheme(palette)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    val layoutDirection = if (forceRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ModernShapes,
            content = content
        )
    }
}
