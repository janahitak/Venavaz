package com.venavaz.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.venavaz.player.R

val Gold = Color(0xFFD4AF37)
val BlackBg = Color(0xFF000000)
val SurfaceBg = Color(0xFF121212)
val CardBg = Color(0xFF1E1E1E)
val White = Color(0xFFFFFFFF)
val DimWhite = Color(0xFFE0E0E0)
val SubtitleBackdrop = Color(0xD9000000) // 85% opacity black for AAA contrast over bright video
val DangerRed = Color(0xFFFF6B6B)

// Strict pitch-black high-contrast scheme with full container tokens
// so FilterChip, NavigationBarItem, Switch, and AlertDialog never fall back to low-contrast defaults.
private val VenavazDarkScheme = darkColorScheme(
    primary = Gold,
    onPrimary = BlackBg,
    primaryContainer = Gold,
    onPrimaryContainer = BlackBg,
    secondary = Gold,
    onSecondary = BlackBg,
    secondaryContainer = Color(0xFF2C250B),
    onSecondaryContainer = Gold,
    tertiary = Gold,
    onTertiary = BlackBg,
    background = BlackBg,
    onBackground = White,
    surface = SurfaceBg,
    onSurface = White,
    surfaceVariant = CardBg,
    onSurfaceVariant = DimWhite,
    outline = Gold,
    error = DangerRed,
    onError = BlackBg
)

// Vazirmatn — Persian-friendly, high-readability font family.
private val VazirmatnFamily = FontFamily(
    Font(R.font.vazirmatn_regular, weight = FontWeight.Normal),
    Font(R.font.vazirmatn_bold, weight = FontWeight.Bold)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineLarge = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineMedium = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleMedium = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleSmall = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    bodyLarge = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Normal, fontSize = 20.sp),
    bodyMedium = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Normal, fontSize = 18.sp),
    bodySmall = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    labelLarge = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    labelMedium = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    labelSmall = TextStyle(fontFamily = VazirmatnFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
)

@Composable
fun VenavazTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VenavazDarkScheme,
        typography = AppTypography,
        content = content
    )
}
