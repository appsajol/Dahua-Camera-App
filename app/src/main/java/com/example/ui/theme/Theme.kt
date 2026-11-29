package com.example.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val MobileDarkColorScheme = darkColorScheme(
    primary = TvPrimary,
    onPrimary = TvOnPrimary,
    primaryContainer = TvPrimaryContainer,
    onPrimaryContainer = TvOnPrimaryContainer,
    secondary = TvSecondary,
    onSecondary = TvOnSecondary,
    secondaryContainer = TvSecondaryContainer,
    background = TvBackground,
    onBackground = TvTextPrimary,
    surface = TvSurface,
    onSurface = TvTextPrimary,
    surfaceVariant = TvSurfaceElevated,
    onSurfaceVariant = TvTextSecondary,
    outline = TvBorderSubtle,
    error = TvErrorCrimson,
    onError = TvOnError
)

@Composable
fun CamDeckTvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MobileDarkColorScheme,
        typography = AppTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides TvTextPrimary) {
            content()
        }
    }
}
