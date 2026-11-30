package com.antor.boipodo.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

/** বাংলা লেখার জন্য একটু বেশি লাইন-উচ্চতা; শিরোনামে হালকা জোর */
private val BoiTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 32.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 26.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp, letterSpacing = 0.2.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 19.sp, letterSpacing = 0.2.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 17.sp),
)

private val BoiShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BoiPodoTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val scheme = when (mode) {
        ThemeMode.LIGHT -> BoiLight
        ThemeMode.SEPIA -> BoiSepia
        ThemeMode.DARK -> BoiDark
    }
    MaterialTheme(colorScheme = scheme, typography = BoiTypography, shapes = BoiShapes, content = content)
}
