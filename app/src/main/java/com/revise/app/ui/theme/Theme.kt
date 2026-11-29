package com.revise.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ReviseLightColors = lightColorScheme(
    primary = Navy,
    secondary = Gold,
    background = Background,
    surface = SurfaceLight,
    onPrimary = White,
    onSecondary = Navy,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

private val ReviseDarkColors = darkColorScheme(
    primary = Gold,
    secondary = NavyLight,
    background = Navy,
    surface = NavyLight,
    onPrimary = Navy,
    onSecondary = White,
    onBackground = White,
    onSurface = White
)

@Composable
fun ReviseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ReviseDarkColors
                      else ReviseLightColors,
        content = content
    )
}
