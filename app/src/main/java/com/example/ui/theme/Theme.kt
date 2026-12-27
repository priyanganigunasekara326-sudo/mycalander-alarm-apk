package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.DarkModeOption

private val LightColors = lightColorScheme(
    primary = DayTaskBluePrimary,
    onPrimary = Color.White,
    primaryContainer = DayTaskSkyTint,
    onPrimaryContainer = DayTaskBlueDeep,
    secondary = DayTaskBlueBright,
    onSecondary = Color.White,
    secondaryContainer = DayTaskSkySoft,
    onSecondaryContainer = DayTaskBlueDeep,
    tertiary = StatusSnooze,
    onTertiary = Color.White,
    tertiaryContainer = StatusSnoozeSoft,
    onTertiaryContainer = DayTaskBlueDeep,
    background = DayTaskCanvasLight,
    onBackground = DayTaskInkLight,
    surface = DayTaskSurfaceLight,
    onSurface = DayTaskInkLight,
    surfaceVariant = DayTaskSurfaceVariantLight,
    onSurfaceVariant = DayTaskInkMutedLight,
    surfaceContainerLowest = DayTaskSurfaceLight,
    surfaceContainerLow = DayTaskCanvasLight,
    surfaceContainer = DayTaskSurfaceLight,
    surfaceContainerHigh = DayTaskSurfaceVariantLight,
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = DayTaskBorderLight,
    outlineVariant = Color(0xFFE8EEF5),
    error = StatusOverdue,
    onError = Color.White,
    errorContainer = StatusOverdueSoft,
    onErrorContainer = StatusOverdue
)

private val DarkColors = darkColorScheme(
    primary = DayTaskCerulean,
    onPrimary = DayTaskCanvasDark,
    primaryContainer = Color(0xFF173660),
    onPrimaryContainer = DayTaskSkyTint,
    secondary = Color(0xFF93C5FD),
    onSecondary = DayTaskCanvasDark,
    secondaryContainer = Color(0xFF182C4C),
    onSecondaryContainer = DayTaskSkyTint,
    tertiary = Color(0xFF38BDF8),
    onTertiary = DayTaskCanvasDark,
    tertiaryContainer = StatusSnoozeDarkSoft,
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = DayTaskCanvasDark,
    onBackground = DayTaskInkDark,
    surface = DayTaskSurfaceDark,
    onSurface = DayTaskInkDark,
    surfaceVariant = DayTaskSurfaceVariantDark,
    onSurfaceVariant = DayTaskInkMutedDark,
    surfaceContainerLowest = DayTaskCanvasDark,
    surfaceContainerLow = Color(0xFF0F1729),
    surfaceContainer = DayTaskSurfaceDark,
    surfaceContainerHigh = DayTaskSurfaceVariantDark,
    surfaceContainerHighest = Color(0xFF263550),
    outline = DayTaskBorderDark,
    outlineVariant = Color(0xFF1F2B42),
    error = Color(0xFFF87171),
    onError = DayTaskCanvasDark,
    errorContainer = StatusOverdueDarkSoft,
    onErrorContainer = Color(0xFFFCA5A5)
)

@Composable
fun DayTaskTheme(
    darkModeOption: DarkModeOption = DarkModeOption.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModeOption) {
        DarkModeOption.SYSTEM -> isSystemInDarkTheme()
        DarkModeOption.LIGHT -> false
        DarkModeOption.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (isDark) DarkColors else LightColors,
        typography = DayTaskTypography,
        shapes = DayTaskShapes,
        content = content
    )
}
