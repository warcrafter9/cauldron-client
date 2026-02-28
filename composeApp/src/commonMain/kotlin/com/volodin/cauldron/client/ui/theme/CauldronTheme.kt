package com.volodin.cauldron.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Primary = Color(0xFF5B6AF0)
private val Secondary = Color(0xFF7C84F3)
private val Background = Color(0xFFF7F7FB)
private val Surface = Color(0xFFFFFFFF)
private val Error = Color(0xFFE53935)

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    secondary = Secondary,
    background = Background,
    surface = Surface,
    error = Error,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF1C1C1E),
    onSurface = Color(0xFF1C1C1E),
)

private val DarkColorScheme = darkColorScheme(
    primary = Secondary,
    secondary = Primary,
    background = Color(0xFF1C1C1E),
    surface = Color(0xFF2C2C2E),
    error = Error,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF7F7FB),
    onSurface = Color(0xFFF7F7FB),
)

@Composable
fun CauldronTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content
    )
}
