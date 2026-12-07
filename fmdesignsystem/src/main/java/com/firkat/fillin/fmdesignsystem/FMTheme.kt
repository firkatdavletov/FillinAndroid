package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FMTheme {
    val colors = FMColors()
    val typography = FMTypography()
    val dimensions = FMDimensions()
}

@Immutable
class FMColors internal constructor() {
    val background = Color(0xFF171C20)
    val accent = Color(0xFFFF5C35)
    val text = Color(0xFFF4F6F7)
    val textMuted = Color(0xFFABB5BC)
    val border = Color(0xFF69767F)
    val accentHover = Color(0xFFFF7453)
    val accentPressed = Color(0xFFF6532D)
    val controlHover = Color(0xFF232B30)
    val controlPressed = Color(0xFF2D373E)
    val statusError = Color(0xFFFF827F)
    val surfaceError = Color(0xFF2B2025)
    val statusSuccess = Color(0xFF78DEA5)
    val surfaceSuccess = Color(0xFF1C2C25)
}

@Immutable
class FMDimensions internal constructor() {
    val spaceSmall = 8.dp
    val spaceMedium = 16.dp
    val spaceLarge = 24.dp
    val spaceExtraLarge = 32.dp
    val actionMinHeight = 56.dp
    val actionCornerRadius = 0.dp
    val iconSize = 24.dp
}

@Composable
fun FMTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = fmMaterialColors,
        typography = fmMaterialTypography,
        shapes = fmMaterialShapes,
        content = content
    )
}

@Composable
fun FMTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) fmDarkAppColors else fmLightAppColors,
        typography = fmMaterialTypography,
        shapes = fmMaterialShapes,
        content = content
    )
}

private val fmMaterialColors = with(FMTheme.colors) {
    darkColorScheme(
        primary = accent,
        onPrimary = background,
        primaryContainer = controlPressed,
        onPrimaryContainer = accentHover,
        inversePrimary = controlPressed,
        secondary = textMuted,
        onSecondary = background,
        secondaryContainer = controlPressed,
        onSecondaryContainer = text,
        tertiary = textMuted,
        onTertiary = background,
        tertiaryContainer = controlPressed,
        onTertiaryContainer = text,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = controlHover,
        onSurfaceVariant = textMuted,
        surfaceTint = accent,
        inverseSurface = text,
        inverseOnSurface = background,
        outline = border,
        outlineVariant = controlPressed,
        surfaceBright = controlPressed,
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = controlHover,
        surfaceContainer = controlHover,
        surfaceContainerHigh = controlPressed,
        surfaceContainerHighest = controlPressed
    )
}

private val fmDarkAppColors = fmMaterialColors.copy(
    secondary = Color(0xFFFF805E),
    secondaryContainer = Color(0xFF41302B),
    tertiary = Color(0xFF99DFB7),
    onSurfaceVariant = Color(0xFFB7C1C5),
    surfaceContainerLow = Color(0xFF20272B),
    surfaceContainer = Color(0xFF293237),
    outline = Color(0xFF839097),
    outlineVariant = Color(0xFF414C52),
    error = Color(0xFFFF9991)
)

private val fmLightAppColors = with(FMTheme.colors) {
    lightColorScheme(
        primary = accent,
        onPrimary = background,
        secondary = Color(0xFFAE3818),
        secondaryContainer = Color(0xFFFFE6DC),
        tertiary = Color(0xFF17633F),
        background = Color(0xFFF4F3EF),
        onBackground = Color(0xFF192023),
        surface = Color(0xFFF4F3EF),
        onSurface = Color(0xFF192023),
        onSurfaceVariant = Color(0xFF48565B),
        surfaceContainerLow = Color.White,
        surfaceContainer = Color(0xFFE6E8E4),
        outline = Color(0xFF637075),
        outlineVariant = Color(0xFFC4CAC7),
        error = Color(0xFFA22B26)
    )
}

private val fmMaterialTypography = with(FMTheme.typography) {
    Typography(
        displayLarge = displayTitle,
        titleMedium = subtitle,
        bodyLarge = description,
        bodyMedium = description,
        labelLarge = button
    )
}

internal val fmActionShape = RoundedCornerShape(FMTheme.dimensions.actionCornerRadius)

private val fmMaterialShapes = Shapes(
    extraSmall = fmActionShape,
    small = fmActionShape,
    medium = fmActionShape,
    large = fmActionShape,
    extraLarge = fmActionShape
)
