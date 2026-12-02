package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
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
