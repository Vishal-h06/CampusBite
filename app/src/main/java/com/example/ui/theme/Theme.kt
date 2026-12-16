package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CampusBiteLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonSoft,
    onPrimaryContainer = CrimsonDeep,
    secondary = AmberBadgeDeep,
    onSecondary = Color.White,
    secondaryContainer = AmberBadgeSoft,
    onSecondaryContainer = Color(0xFF92400E),
    tertiary = VegGreenDeep,
    onTertiary = Color.White,
    tertiaryContainer = VegGreenSoft,
    onTertiaryContainer = VegGreenDeep,
    background = WarmCanvas,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftInputFill,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    outlineVariant = CrimsonBorder,
)

private val CampusBiteDarkColorScheme = darkColorScheme(
    primary = DarkCrimson,
    onPrimary = Color.White,
    primaryContainer = DarkCrimsonContainer,
    onPrimaryContainer = Color(0xFFFFD8DF),
    secondary = AmberBadge,
    onSecondary = Color(0xFF2A1700),
    secondaryContainer = Color(0xFF3D2604),
    onSecondaryContainer = AmberBadgeSoft,
    tertiary = Color(0xFF22C55E),
    onTertiary = Color(0xFF003915),
    tertiaryContainer = Color(0xFF0B3A1D),
    onTertiaryContainer = Color(0xFFB7F4C8),
    background = DarkCanvas,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkBorder,
    outlineVariant = Color(0xFF56222E),
)

@Composable
fun CampusBiteTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CampusBiteDarkColorScheme else CampusBiteLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CampusBiteTypography,
        content = content,
    )
}
