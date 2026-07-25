package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = OnPrimaryGreen,
    primaryContainer = PrimaryGreenContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = SecondaryBlue,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = TertiarySlate,
    tertiaryContainer = TertiaryFixed,
    onTertiaryContainer = OnTertiaryFixed,
    background = BackgroundLight,
    onBackground = OnBackgroundDark,
    surface = BackgroundLight,
    onSurface = OnBackgroundDark,
    surfaceVariant = SurfaceGlass,
    outline = SecondaryBlue
)

@Composable
fun StudyPalPredictTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}

