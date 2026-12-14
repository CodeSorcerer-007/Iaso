package com.iaso.app.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class IasoExtendedColors(
    val isDark: Boolean,
    val hairlineBorder: Color,
    val takenBg: Color,
    val takenFg: Color,
    val dueBg: Color,
    val dueFg: Color,
    val overdueBg: Color,
    val overdueFg: Color,
    val snoozedBg: Color,
    val snoozedFg: Color,
    val skippedBg: Color,
    val skippedFg: Color,
    val warning: Color
)

private val LightExtendedColors = IasoExtendedColors(
    isDark = false,
    hairlineBorder = IasoHairlineLight,
    takenBg = StatusTakenBgLight,
    takenFg = StatusTakenFgLight,
    dueBg = StatusDueBgLight,
    dueFg = StatusDueFgLight,
    overdueBg = StatusOverdueBgLight,
    overdueFg = StatusOverdueFgLight,
    snoozedBg = StatusSnoozedBgLight,
    snoozedFg = StatusSnoozedFgLight,
    skippedBg = StatusSkippedBgLight,
    skippedFg = StatusSkippedFgLight,
    warning = StatusWarningLight
)

private val DarkExtendedColors = IasoExtendedColors(
    isDark = true,
    hairlineBorder = IasoHairlineDark,
    takenBg = StatusTakenBgDark,
    takenFg = StatusTakenFgDark,
    dueBg = StatusDueBgDark,
    dueFg = StatusDueFgDark,
    overdueBg = StatusOverdueBgDark,
    overdueFg = StatusOverdueFgDark,
    snoozedBg = StatusSnoozedBgDark,
    snoozedFg = StatusSnoozedFgDark,
    skippedBg = StatusSkippedBgDark,
    skippedFg = StatusSkippedFgDark,
    warning = StatusWarningDark
)

val LocalIasoExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = IasoPrimaryLight,
    onPrimary = IasoOnPrimaryLight,
    primaryContainer = IasoPrimaryContainerLight,
    onPrimaryContainer = IasoOnPrimaryContainerLight,
    secondary = IasoSecondaryLight,
    onSecondary = IasoOnSecondaryLight,
    secondaryContainer = IasoSecondaryContainerLight,
    onSecondaryContainer = IasoOnSecondaryContainerLight,
    background = IasoBackgroundLight,
    onBackground = IasoTextPrimaryLight,
    surface = IasoSurfaceLight,
    onSurface = IasoTextPrimaryLight,
    surfaceVariant = IasoSurfaceVariantLight,
    onSurfaceVariant = IasoTextSecondaryLight,
    outline = IasoHairlineLight,
    outlineVariant = IasoHairlineLight,
    error = StatusErrorLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = IasoPrimaryDark,
    onPrimary = IasoOnPrimaryDark,
    primaryContainer = IasoPrimaryContainerDark,
    onPrimaryContainer = IasoOnPrimaryContainerDark,
    secondary = IasoSecondaryDark,
    onSecondary = IasoOnSecondaryDark,
    secondaryContainer = IasoSecondaryContainerDark,
    onSecondaryContainer = IasoOnSecondaryContainerDark,
    background = IasoBackgroundDark,
    onBackground = IasoTextPrimaryDark,
    surface = IasoSurfaceDark,
    onSurface = IasoTextPrimaryDark,
    surfaceVariant = IasoSurfaceVariantDark,
    onSurfaceVariant = IasoTextSecondaryDark,
    outline = IasoHairlineDark,
    outlineVariant = IasoHairlineDark,
    error = StatusErrorDark,
    onError = Color(0xFF3E0000)
)

object IasoThemeTokens {
    val extended: IasoExtendedColors
        @Composable
        get() = LocalIasoExtendedColors.current
}

@Composable
fun IasoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalIasoExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IasoTypography,
            content = content
        )
    }
}
