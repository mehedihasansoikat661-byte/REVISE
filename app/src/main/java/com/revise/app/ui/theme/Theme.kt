
package com.revise.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF101A35)
private val NavyLight = Color(0xFF1C2948)
private val Gold = Color(0xFFD6B45C)
private val White = Color(0xFFFFFFFF)
private val Background = Color(0xFFF7F8FC)
private val SurfaceLight = Color(0xFFFFFFFF)
private val TextPrimary = Color(0xFF17213A)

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
    background = Color(0xFF090F1F),
    surface = NavyLight,
    onPrimary = Navy,
    onSecondary = White,
    onBackground = White,
    onSurface = White
)

@Composable
fun ReviseTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ReviseDarkColors else ReviseLightColors,
        content = content
    )
}
