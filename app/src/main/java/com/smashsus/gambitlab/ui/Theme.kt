package com.smashsus.gambitlab.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// GambitLab palette: midnight navy, mint primary, amber secondary.
val Mint = Color(0xFF5FE0B0)
val MintDeep = Color(0xFF128C6B)
val Amber = Color(0xFFF5C86B)
val Sky = Color(0xFF8FB4FF)
val Rose = Color(0xFFFF6B7A)
val Coral = Color(0xFFFF9A62)
val Night = Color(0xFF0A0E1A)
val SurfaceDark = Color(0xFF121A2C)
val SurfaceVariantDark = Color(0xFF1B2540)
val OutlineDark = Color(0xFF2A3655)
val TextLight = Color(0xFFE8ECF7)
val TextMuted = Color(0xFF9AA7C7)

private val DarkScheme = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF04231A),
    primaryContainer = Color(0xFF14382F),
    onPrimaryContainer = Mint,
    secondary = Amber,
    onSecondary = Color(0xFF2A1F05),
    secondaryContainer = Color(0xFF3A2E12),
    onSecondaryContainer = Amber,
    tertiary = Sky,
    onTertiary = Color(0xFF0A1A33),
    tertiaryContainer = Color(0xFF1C2C4D),
    onTertiaryContainer = Sky,
    background = Night,
    onBackground = TextLight,
    surface = SurfaceDark,
    onSurface = TextLight,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextMuted,
    outline = OutlineDark,
    outlineVariant = Color(0xFF222F4D),
    error = Rose,
    onError = Color(0xFF2A070C),
    errorContainer = Color(0xFF3A151C),
    onErrorContainer = Rose,
    surfaceContainer = Color(0xFF101728),
    surfaceContainerHigh = Color(0xFF16203A),
    surfaceContainerLow = Color(0xFF0D1322)
)

private val LightScheme = lightColorScheme(
    primary = MintDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4F5E8),
    onPrimaryContainer = Color(0xFF0A3D2E),
    secondary = Color(0xFFA97A16),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEFC9),
    onSecondaryContainer = Color(0xFF453100),
    tertiary = Color(0xFF3E6BC9),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE7FF),
    onTertiaryContainer = Color(0xFF102A5C),
    background = Color(0xFFF2F5FB),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE6ECF7),
    onSurfaceVariant = Color(0xFF4B5775),
    outline = Color(0xFFB9C4DA),
    outlineVariant = Color(0xFFD8E0EE),
    error = Color(0xFFC5303F),
    onError = Color.White,
    errorContainer = Color(0xFFFBD9DD),
    onErrorContainer = Color(0xFF5C0A14),
    surfaceContainer = Color(0xFFF7F9FD),
    surfaceContainerHigh = Color(0xFFE9EEF8),
    surfaceContainerLow = Color(0xFFFFFFFF)
)

val Serif = FontFamily.Serif
val Sans = FontFamily.SansSerif
val Mono = FontFamily.Monospace

private val GambitTypography = Typography(
    displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp)
)

@Composable
fun GambitTheme(theme: String, content: @Composable () -> Unit) {
    val dark = theme != "light"
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = GambitTypography,
        content = content
    )
}
