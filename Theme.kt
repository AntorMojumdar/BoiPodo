package com.antor.boipodo.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BoiDark = darkColorScheme(
    primary = Color(0xFFFFB066),
    onPrimary = Color(0xFF2B1600),
    primaryContainer = Color(0xFF4A2B06),
    onPrimaryContainer = Color(0xFFFFDBB0),
    background = Color(0xFF0E0D0C),
    onBackground = Color(0xFFF2EEE8),
    surface = Color(0xFF0E0D0C),
    onSurface = Color(0xFFF2EEE8),
    surfaceVariant = Color(0xFF241F19),
    onSurfaceVariant = Color(0xFFB8AFA3),
    surfaceContainerLowest = Color(0xFF09090A),
    surfaceContainerLow = Color(0xFF171512),
    surfaceContainer = Color(0xFF1C1915),
    surfaceContainerHigh = Color(0xFF26211B),
    surfaceContainerHighest = Color(0xFF312A22),
    secondary = Color(0xFFE8C39A),
    secondaryContainer = Color(0xFF3A2A14),
    onSecondaryContainer = Color(0xFFFFD9AE),
    tertiary = Color(0xFF8FD6C4),
    onTertiary = Color(0xFF00382E),
    tertiaryContainer = Color(0xFF12453B),
    onTertiaryContainer = Color(0xFFB4F2E1),
    outline = Color(0xFF55493B),
    outlineVariant = Color(0xFF2E2922),
    error = Color(0xFFFFB4A9),
)

/** AMOLED: খাঁটি কালো ব্যাকগ্রাউন্ড — OLED স্ক্রিনে ব্যাটারি বাঁচে */
private val BoiAmoled = darkColorScheme(
    primary = Color(0xFFFFB066),
    onPrimary = Color(0xFF2B1600),
    primaryContainer = Color(0xFF3F2504),
    onPrimaryContainer = Color(0xFFFFDBB0),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2EEE8),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2EEE8),
    surfaceVariant = Color(0xFF1A1611),
    onSurfaceVariant = Color(0xFFB8AFA3),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0B0A08),
    surfaceContainer = Color(0xFF12100D),
    surfaceContainerHigh = Color(0xFF1B1813),
    surfaceContainerHighest = Color(0xFF26211A),
    secondary = Color(0xFFE8C39A),
    secondaryContainer = Color(0xFF33240F),
    onSecondaryContainer = Color(0xFFFFD9AE),
    tertiary = Color(0xFF8FD6C4),
    onTertiary = Color(0xFF00382E),
    tertiaryContainer = Color(0xFF12453B),
    onTertiaryContainer = Color(0xFFB4F2E1),
    outline = Color(0xFF4A3F33),
    outlineVariant = Color(0xFF241F19),
    error = Color(0xFFFFB4A9),
)

private val BoiLight = lightColorScheme(
    primary = Color(0xFFBE6400),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDDB3),
    onPrimaryContainer = Color(0xFF3D2300),
    background = Color(0xFFFBF7F1),
    onBackground = Color(0xFF1E1B16),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1E1B16),
    surfaceVariant = Color(0xFFF0E6D7),
    onSurfaceVariant = Color(0xFF5E5547),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF3E7),
    surfaceContainer = Color(0xFFF6ECDB),
    surfaceContainerHigh = Color(0xFFF0E5D2),
    surfaceContainerHighest = Color(0xFFEADFC9),
    secondary = Color(0xFF8A5A2B),
    secondaryContainer = Color(0xFFFFE2BF),
    onSecondaryContainer = Color(0xFF4A2A00),
    tertiary = Color(0xFF1F7A68),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBDEBDD),
    onTertiaryContainer = Color(0xFF00382E),
    outline = Color(0xFFD8CBB4),
    outlineVariant = Color(0xFFE9DEC9),
)

private val BoiSepia = lightColorScheme(
    primary = Color(0xFF8A4E0E),
    onPrimary = Color(0xFFFFF8EC),
    primaryContainer = Color(0xFFEBCB9A),
    onPrimaryContainer = Color(0xFF3B2300),
    background = Color(0xFFE8D8BA),
    onBackground = Color(0xFF3B2E1A),
    surface = Color(0xFFF4EBDD),
    onSurface = Color(0xFF3B2E1A),
    surfaceVariant = Color(0xFFDCC9A4),
    onSurfaceVariant = Color(0xFF6B5A3E),
    surfaceContainerLowest = Color(0xFFFAF3E6),
    surfaceContainerLow = Color(0xFFF0E4CC),
    surfaceContainer = Color(0xFFE9DABA),
    surfaceContainerHigh = Color(0xFFE1CFA9),
    surfaceContainerHighest = Color(0xFFD9C398),
    secondary = Color(0xFF7A5A2B),
    secondaryContainer = Color(0xFFEBCB9A),
    onSecondaryContainer = Color(0xFF3B2300),
    tertiary = Color(0xFF2F6B5C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC7DFCF),
    onTertiaryContainer = Color(0xFF0B3A2E),
    outline = Color(0xFFBBA073),
    outlineVariant = Color(0xFFD2BD93),
)

/** বাংলা লেখার জন্য একটু বেশি লাইন-উচ্চতা; শিরোনামে হালকা জোর */
private val BoiTypography = Typography(
    displayMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = (-0.2).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 36.sp, letterSpacing = (-0.1).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 32.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 24.sp, letterSpacing = 0.4.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp, letterSpacing = 0.2.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 19.sp, letterSpacing = 0.2.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 17.sp, letterSpacing = 0.3.sp),
)

private val BoiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** থিম-নির্ভর সূক্ষ্ম গ্র্যাডিয়েন্ট ও হাইলাইট — প্রিমিয়াম লুকের জন্য */
data class BoiExtras(
    val heroGradient: Brush,
    val cardBorder: Color,
    val isDark: Boolean,
    val heroCard: Brush,
    val accentGradient: Brush,
)

private val LocalBoiExtras = staticCompositionLocalOf {
    val none = Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    BoiExtras(none, Color.Transparent, true, none, none)
}

val MaterialTheme.extras: BoiExtras
    @Composable get() = LocalBoiExtras.current

@Composable
fun BoiPodoTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    // SYSTEM মোড MainActivity-তে আগেই LIGHT/DARK-এ রূপান্তরিত হয়; এখানে শুধু নিরাপত্তার জন্য একটি মান
    val scheme = when (mode) {
        ThemeMode.LIGHT, ThemeMode.SYSTEM -> BoiLight
        ThemeMode.SEPIA -> BoiSepia
        ThemeMode.DARK -> BoiDark
        ThemeMode.AMOLED -> BoiAmoled
    }
    val dark = mode == ThemeMode.DARK || mode == ThemeMode.AMOLED
    val extras = BoiExtras(
        heroGradient = Brush.verticalGradient(
            listOf(scheme.primary.copy(alpha = 0.22f), scheme.primary.copy(alpha = 0f)),
        ),
        cardBorder = scheme.outlineVariant.copy(alpha = if (dark) 0.6f else 0.8f),
        isDark = dark,
        heroCard = Brush.linearGradient(
            listOf(
                scheme.primaryContainer.copy(alpha = if (dark) 0.85f else 1f),
                scheme.surfaceContainer,
            ),
        ),
        accentGradient = Brush.linearGradient(
            listOf(scheme.primary, scheme.primary.copy(alpha = 0.78f).compositeOver(scheme.tertiary)),
        ),
    )
    CompositionLocalProvider(LocalBoiExtras provides extras) {
        MaterialTheme(colorScheme = scheme, typography = BoiTypography, shapes = BoiShapes, content = content)
    }
}
