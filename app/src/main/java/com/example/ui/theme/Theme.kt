package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SlateInk,
    onPrimary = PureCard,
    primaryContainer = CyanTint,
    onPrimaryContainer = CyanDeep,
    secondary = ElectricCyan,
    onSecondary = PureCard,
    secondaryContainer = SkySoft,
    onSecondaryContainer = SkyDeep,
    tertiary = AmberAlert,
    onTertiary = PureCard,
    tertiaryContainer = AmberTint,
    onTertiaryContainer = AmberDeep,
    background = PaperCanvas,
    onBackground = SlateInk,
    surface = PureCard,
    onSurface = SlateInk,
    surfaceVariant = MistSurface,
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder,
    outlineVariant = SlateHairline,
    error = CrimsonError,
    onError = PureCard,
    errorContainer = CrimsonTint,
)

private val ColorErrorDark = androidx.compose.ui.graphics.Color(0xFFF87171)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousCyan,
    onPrimary = LuminousCyanOn,
    primaryContainer = DarkCyanContainer,
    onPrimaryContainer = CyanTint,
    secondary = DarkTextPrimary,
    onSecondary = MidnightCanvas,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkAmber,
    onTertiary = MidnightCanvas,
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = AmberTint,
    background = MidnightCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkHairline,
    error = ColorErrorDark,
    onError = MidnightCanvas,
)

val SnapActionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SnapActionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SnapActionTypography,
        shapes = SnapActionShapes,
        content = content,
    )
}
