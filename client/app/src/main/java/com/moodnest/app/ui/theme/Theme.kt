package com.moodnest.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = NestPrimaryDark,
    onPrimary = NestOnPrimaryDark,
    primaryContainer = NestPrimaryContainerDark,
    onPrimaryContainer = NestOnPrimaryContainerDark,
    secondary = NestSecondaryDark,
    onSecondary = NestOnSecondaryDark,
    secondaryContainer = NestSecondaryContainerDark,
    onSecondaryContainer = NestOnSecondaryContainerDark,
    tertiary = NestTertiaryDark,
    onTertiary = NestOnTertiaryDark,
    tertiaryContainer = NestTertiaryContainerDark,
    onTertiaryContainer = NestOnTertiaryContainerDark,
    background = NestBackgroundDark,
    onBackground = NestOnBackgroundDark,
    surface = NestSurfaceDark,
    onSurface = NestOnSurfaceDark,
    surfaceVariant = NestSurfaceVariantDark,
    onSurfaceVariant = NestOnSurfaceVariantDark,
    outline = NestOutlineDark,
)

private val LightColorScheme = lightColorScheme(
    primary = NestPrimary,
    onPrimary = NestOnPrimary,
    primaryContainer = NestPrimaryContainer,
    onPrimaryContainer = NestOnPrimaryContainer,
    secondary = NestSecondary,
    onSecondary = NestOnSecondary,
    secondaryContainer = NestSecondaryContainer,
    onSecondaryContainer = NestOnSecondaryContainer,
    tertiary = NestTertiary,
    onTertiary = NestOnTertiary,
    tertiaryContainer = NestTertiaryContainer,
    onTertiaryContainer = NestOnTertiaryContainer,
    background = NestBackground,
    onBackground = NestOnBackground,
    surface = NestSurface,
    onSurface = NestOnSurface,
    surfaceVariant = NestSurfaceVariant,
    onSurfaceVariant = NestOnSurfaceVariant,
    outline = NestOutline,
)

@Composable
fun MoodNestTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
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
        typography = Typography,
        shapes = MoodNestShapes,
        content = content,
    )
}
