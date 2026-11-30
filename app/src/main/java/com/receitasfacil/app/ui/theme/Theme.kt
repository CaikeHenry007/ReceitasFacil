package com.receitasfacil.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Paleta inspirada no layout de referência: amarelo vibrante + neutros claros
val Yellow = Color(0xFFFFD83D)
val YellowDark = Color(0xFFF2B600)
val YellowLight = Color(0xFFFFF1B8)
val Ink = Color(0xFF1B1B1B)
val Grey = Color(0xFF8E8E93)
val AppBackground = Color(0xFFF6F6F6)
val ChipGrey = Color(0xFFF1F1F1)
val ErrorRed = Color(0xFFD93025)

private val LightColors = lightColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    primaryContainer = YellowLight,
    onPrimaryContainer = Ink,
    secondary = YellowDark,
    onSecondary = Ink,
    background = AppBackground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = ChipGrey,
    onSurfaceVariant = Grey,
    outline = Color(0xFFD9D9D9),
    outlineVariant = Color(0xFFEAEAEA),
    error = ErrorRed
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 29.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun ReceitasFacilTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content
    )
}
