package com.example.budgetapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Emerald = Color(0xFF55C99E)
val EmeraldDark = Color(0xFF167653)
val CoralRed = Color(0xFFF08082)
val AmberWarn = Color(0xFFE6AA56)
val Citron = Color(0xFFD8F86B)
val Ink = Color(0xFF171D16)

private val DarkPalette = darkColorScheme(
    primary = Citron, onPrimary = Ink,
    primaryContainer = Color(0xFF344120), onPrimaryContainer = Citron,
    secondary = Color(0xFFC0C8B9), onSecondary = Ink,
    secondaryContainer = Color(0xFF30382D), onSecondaryContainer = Color(0xFFE2E9DB),
    background = Color(0xFF101310), onBackground = Color(0xFFF4F5EC),
    surface = Color(0xFF1B201B), onSurface = Color(0xFFF4F5EC),
    surfaceVariant = Color(0xFF272E27), onSurfaceVariant = Color(0xFFB1BAAD),
    outline = Color(0xFF626D60), outlineVariant = Color(0xFF303830),
    error = CoralRed, onError = Color(0xFF361518)
)
private val LightPalette = lightColorScheme(
    primary = Color(0xFF405A19), onPrimary = Color.White,
    primaryContainer = Citron, onPrimaryContainer = Ink,
    secondary = Color(0xFF52614C), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EAD9), onSecondaryContainer = Ink,
    background = Color(0xFFF3F4EB), onBackground = Ink,
    surface = Color(0xFFFFFFFF), onSurface = Ink,
    surfaceVariant = Color(0xFFE8EBE0), onSurfaceVariant = Color(0xFF535D50),
    outline = Color(0xFF758071), outlineVariant = Color(0xFFD9DED1),
    error = Color(0xFFB52B43), onError = Color.White
)
private val Type = Typography(
    displayLarge = TextStyle(fontSize = 52.sp, lineHeight = 58.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp),
    headlineLarge = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
)
@Composable
fun BudgetTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkPalette else LightPalette,
        typography = Type, shapes = Shapes(small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(26.dp)), content = content)
}
