package com.antor.boipodo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BoiDark = darkColorScheme(
    primary = Color(0xFFFF9F43),
    onPrimary = Color(0xFF121212),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF5F3EE),
    surface = Color(0xFF1B1B1B),
    onSurface = Color(0xFFF5F3EE),
    surfaceVariant = Color(0xFF262626),
    onSurfaceVariant = Color(0xFFA8A8A8),
    secondaryContainer = Color(0xFF3A2A14),
    onSecondaryContainer = Color(0xFFFFD9AE),
)

@Composable
fun BoiPodoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BoiDark, content = content)
}
