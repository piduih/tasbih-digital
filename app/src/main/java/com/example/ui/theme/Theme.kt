package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldAntique,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldDeep,
    tertiary = EmeraldMid,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = CreamSurface,
    onSurface = InkPrimary,
    surfaceVariant = CreamSurfaceAlt,
    onSurfaceVariant = InkSecondary,
    outline = CreamOutline,
    outlineVariant = Color(0xFFECE5D8),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = GoldLuminous,
    onPrimary = EmeraldDeep,
    primaryContainer = EmeraldPrimary,
    onPrimaryContainer = GoldSoft,
    secondary = EmeraldMid,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF282210),
    onSecondaryContainer = GoldLuminous,
    tertiary = EmeraldSoft,
    onTertiary = EmeraldDeep,
    background = ObsidianBackground,
    onBackground = MoonTextPrimary,
    surface = ObsidianSurface,
    onSurface = MoonTextPrimary,
    surfaceVariant = ObsidianSurfaceAlt,
    onSurfaceVariant = MoonTextSecondary,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF19352C),
    error = Color(0xFFE67A7A),
    onError = Color(0xFF3E0A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFDADA)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TasbihDigitalTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
