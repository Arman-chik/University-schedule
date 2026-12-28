package ru.vsu.cs.schedule.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Blue40,
    onPrimary = Neutral98,
    primaryContainer = Blue90,
    onPrimaryContainer = Blue10,
    secondary = Violet40,
    onSecondary = Neutral98,
    secondaryContainer = Violet90,
    onSecondaryContainer = Violet10,
    tertiary = Amber40,
    onTertiary = Neutral98,
    tertiaryContainer = Amber90,
    onTertiaryContainer = Amber10,
    background = Neutral98,
    surface = Neutral98,
    surfaceContainerLowest = Neutral98,
    surfaceContainerLow = Neutral96,
    surfaceContainer = Neutral94,
)

private val DarkColors = darkColorScheme(
    primary = Blue80,
    onPrimary = Blue20,
    primaryContainer = Blue30,
    onPrimaryContainer = Blue90,
    secondary = Violet80,
    onSecondary = Violet20,
    secondaryContainer = Violet30,
    onSecondaryContainer = Violet90,
    tertiary = Amber80,
    onTertiary = Amber20,
    tertiaryContainer = Amber30,
    onTertiaryContainer = Amber90,
    background = Neutral6,
    surface = Neutral6,
    surfaceContainerLowest = Neutral6,
    surfaceContainerLow = Neutral10,
    surfaceContainer = Neutral17,
    surfaceContainerHigh = Neutral22,
    onSurface = Neutral94,
    onBackground = Neutral94,
)

/**
 * Тема приложения. Динамические цвета Android 12 намеренно не используются,
 * чтобы приложение выглядело одинаково на всех телефонах.
 */
@Composable
fun VSUScheduleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
