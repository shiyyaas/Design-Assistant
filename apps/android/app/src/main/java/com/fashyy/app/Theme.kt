package com.fashyy.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F5D3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E8B7),
    onPrimaryContainer = Color(0xFF141F00),
    secondary = Color(0xFF5C5F50),
    surface = Color(0xFFFBFDF4),
    surfaceVariant = Color(0xFFE2E4D8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBBD39A),
    onPrimary = Color(0xFF25350C),
    primaryContainer = Color(0xFF3A4A22),
    onPrimaryContainer = Color(0xFFD7E8B7),
    secondary = Color(0xFFC5C8B6),
    surface = Color(0xFF11140C),
    surfaceVariant = Color(0xFF44483C),
)

@Composable
fun FashyyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
