package com.example.eventia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Navy,
    primaryContainer = SkyBlue,
    onPrimaryContainer = Navy,
    tertiaryContainer = Amber,
    onTertiaryContainer = AmberDark
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyLight,
    tertiaryContainer = AmberDark,
    onTertiaryContainer = Amber
)

@Composable
fun EventiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
