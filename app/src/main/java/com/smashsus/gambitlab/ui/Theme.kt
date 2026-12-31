package com.smashsus.gambitlab.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// GambitLab palette: warm wood backdrop, charcoal panels, blue accent, cream text.
val Blue = Color(0xFF58A6FF)
val BlueBright = Color(0xFF74A7FF)
val BlueDeep = Color(0xFF1766C2)
val ActionBlue = Color(0xFF3B8EF3)
val Gold = Color(0xFFD8A84E)
val Cream = Color(0xFFF1EDE7)
val CreamDim = Color(0xFFB3B0AA)
val Panel = Color(0xFF181C22)
val PanelRaised = Color(0xFF232830)
val PanelInk = Color(0xFF0F1115)
val Hairline = Color(0x26FFFFFF)
val BlueHairline = Color(0x5558A6FF)
val LimeMove = Color(0xFF9ACD5A)
val GraphTop = Color(0xFF28323B)
val GraphBottom = Color(0xFF101216)
val WoodDeep = Color(0xFF3A2312)
val WoodMid = Color(0xFF573619)
val WoodLight = Color(0xFF6B4525)

// Move classification colours.
val BestGreen = Color(0xFFAFDE4D)
val ExcellentGreen = Color(0xFF9FD356)
val GoodGrey = Color(0xFF96AF8B)
val InaccuracyYellow = Color(0xFFF7C045)
val MistakeOrange = Color(0xFFE48F2A)
val BlunderRed = Color(0xFFC93431)
val BookBrown = Color(0xFF8D6E63)

// Result colours (wins / draws / losses) and legacy aliases used across screens.
val Mint = Color(0xFF5FAE62)
val Sky = Blue
val Rose = Color(0xFFD0524F)
val Amber = Color(0xFFF7C045)
val Coral = MistakeOrange
val Night = Color(0xFF120E0A)
val SurfaceDark = Panel
val SurfaceVariantDark = PanelRaised
val OutlineDark = Color(0xFF2E353E)
val TextLight = Cream
val TextMuted = CreamDim

private val DarkScheme = darkColorScheme(
    primary = Blue,
    onPrimary = Color(0xFF06131F),
    primaryContainer = Color(0xFF1B3350),
    onPrimaryContainer = BlueBright,
    secondary = Gold,
    onSecondary = Color(0xFF1F1606),
    secondaryContainer = Color(0xFF3A2D14),
    onSecondaryContainer = Gold,
    tertiary = BlueBright,
    onTertiary = Color(0xFF08182E),
    tertiaryContainer = Color(0xFF1C2C4D),
    onTertiaryContainer = BlueBright,
    background = Night,
    onBackground = Cream,
    surface = Panel,
    onSurface = Cream,
    surfaceVariant = PanelRaised,
    onSurfaceVariant = CreamDim,
    outline = Color(0xFF5A6068),
    outlineVariant = Color(0xFF2B323A),
    error = Rose,
    onError = Color.White,
    errorContainer = Color(0xFF3A151C),
    onErrorContainer = Color(0xFFFF9A96),
    surfaceContainer = Color(0xFF101419),
    surfaceContainerHigh = PanelRaised,
    surfaceContainerHighest = Color(0xFF262D36),
    surfaceContainerLow = Color(0xFF141A20),
    surfaceContainerLowest = PanelInk
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1F6FD6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF0B2E5C),
    secondary = Color(0xFFA8792B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E7C8),
    onSecondaryContainer = Color(0xFF453100),
    tertiary = Color(0xFF3E6BC9),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE7FF),
    onTertiaryContainer = Color(0xFF102A5C),
    background = Color(0xFFF3EBDC),
    onBackground = Color(0xFF1B1815),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1B1815),
    surfaceVariant = Color(0xFFEFE6D6),
    onSurfaceVariant = Color(0xFF5E574E),
    outline = Color(0xFF8F8577),
    outlineVariant = Color(0xFFE2D7C5),
    error = Color(0xFFC0392B),
    onError = Color.White,
    errorContainer = Color(0xFFFBD9DD),
    onErrorContainer = Color(0xFF5C0A14),
    surfaceContainer = Color(0xFFF7F0E3),
    surfaceContainerHigh = Color(0xFFFFFDF9),
    surfaceContainerHighest = Color(0xFFEDE2CF),
    surfaceContainerLow = Color(0xFFFBF6EC),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

private val GambitTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.8.sp)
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
