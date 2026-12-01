package com.iaso.app.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = IasoTealPrimary,
    onPrimary = IasoTealOnPrimary,
    primaryContainer = IasoTealContainer,
    onPrimaryContainer = IasoTealOnContainer,
    secondary = IasoSecondary,
    onSecondary = IasoOnSecondary,
    secondaryContainer = IasoSecondaryContainer,
    onSecondaryContainer = IasoOnSecondaryContainer,
    tertiary = IasoTertiary,
    tertiaryContainer = IasoTertiaryContainer,
    background = IasoBackgroundLight,
    surface = IasoSurfaceLight,
    surfaceVariant = IasoSurfaceVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = IasoTealPrimaryDark,
    onPrimary = IasoTealOnPrimaryDark,
    primaryContainer = IasoTealContainerDark,
    onPrimaryContainer = IasoTealOnContainerDark,
    background = IasoBackgroundDark,
    surface = IasoSurfaceDark,
    surfaceVariant = IasoSurfaceVariantDark
)

@Composable
fun IasoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
