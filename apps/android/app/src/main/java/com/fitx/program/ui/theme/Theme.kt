package com.fitx.program.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF38E54D),
    onPrimary = Color(0xFF06210A),
    primaryContainer = Color(0xFF103F16),
    onPrimaryContainer = Color(0xFFA7F7AE),
    secondary = Color(0xFF4CC9F0),
    onSecondary = Color(0xFF002330),
    background = Color(0xFF0F1115),
    surface = Color(0xFF171A21),
    surfaceVariant = Color(0xFF222733),
    onBackground = Color(0xFFF3F5F8),
    onSurface = Color(0xFFF3F5F8)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0B8A2B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F7DC),
    onPrimaryContainer = Color(0xFF05290D),
    secondary = Color(0xFF0077B6),
    background = Color(0xFFF7F9FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFECEFF4)
)

@Composable
fun FitXTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content
    )
}
