package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = BrightCyan,
    onPrimary = MidnightSlate,
    primaryContainer = Color(0xFF164E63),
    onPrimaryContainer = CyanTint,
    secondary = SoftIndigo,
    onSecondary = MidnightSlate,
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = IndigoTint,
    tertiary = EmeraldSuccess,
    onTertiary = MidnightSlate,
    background = DarkBackground,
    onBackground = Color(0xFFF8FAFC),
    surface = DarkSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    error = Color(0xFFFB7185),
    onError = MidnightSlate,
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalIndigo,
    onPrimary = CrispWhite,
    primaryContainer = IndigoTint,
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = ElectricCyan,
    onSecondary = CrispWhite,
    secondaryContainer = CyanTint,
    onSecondaryContainer = Color(0xFF0E7490),
    tertiary = EmeraldSuccess,
    onTertiary = CrispWhite,
    background = ArcticBackground,
    onBackground = MidnightSlate,
    surface = CrispWhite,
    onSurface = MidnightSlate,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder,
    error = CoralError,
    onError = CrispWhite,
)

val SmartParkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SmartParkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SmartParkShapes,
        content = content,
    )
}
