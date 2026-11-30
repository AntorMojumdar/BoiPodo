package com.antor.boipodo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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

private val BoiLight = lightColorScheme(
    primary = Color(0xFFD9760A),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFBF8F2),
    onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFFEFE9DD),
    onSurfaceVariant = Color(0xFF5E5A52),
    secondaryContainer = Color(0xFFFFE2BF),
    onSecondaryContainer = Color(0xFF4A2A00),
)

private val BoiSepia = lightColorScheme(
    primary = Color(0xFF9A5A12),
    onPrimary = Color(0xFFFFF8EC),
    background = Color(0xFFE8D8BA),
    onBackground = Color(0xFF3B2E1A),
    surface = Color(0xFFF4EBDD),
    onSurface = Color(0xFF3B2E1A),
    surfaceVariant = Color(0xFFDCC9A4),
    onSurfaceVariant = Color(0xFF6B5A3E),
    secondaryContainer = Color(0xFFEBCB9A),
    onSecondaryContainer = Color(0xFF3B2300),
)

@Composable
fun BoiPodoTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val scheme = when (mode) {
        ThemeMode.LIGHT -> BoiLight
        ThemeMode.SEPIA -> BoiSepia
        ThemeMode.DARK -> BoiDark
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
