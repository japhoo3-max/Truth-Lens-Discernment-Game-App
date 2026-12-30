package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TruthLensDarkColorScheme = darkColorScheme(
    primary = AmberIllumination,
    onPrimary = MidnightNavy,
    primaryContainer = LensCardElevated,
    onPrimaryContainer = AmberGlow,
    secondary = ApertureCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = ApertureMuted,
    onSecondaryContainer = Color.White,
    tertiary = DiscernmentEmerald,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = TextPrimary,
    surface = DeepSlate,
    onSurface = TextPrimary,
    surfaceVariant = LensCardBackground,
    onSurfaceVariant = TextSecondary,
    outline = LensBorder
)

private val TruthLensLightColorScheme = lightColorScheme(
    primary = AmberMuted,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF3CD),
    onPrimaryContainer = Color(0xFF664D03),
    secondary = ApertureBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE2FF),
    onSecondaryContainer = Color(0xFF084298),
    tertiary = DiscernmentEmerald,
    onTertiary = Color.White,
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF1E293B),
    surface = Color.White,
    onSurface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

@Composable
fun TruthLensTheme(
    darkTheme: Boolean = true, // Default to deep contemplative midnight aesthetic
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TruthLensDarkColorScheme else TruthLensLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
