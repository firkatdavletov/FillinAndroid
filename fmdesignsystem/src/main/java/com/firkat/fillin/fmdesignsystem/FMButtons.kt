package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun FMPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    FMButton(FMButtonVariant.Primary, text, onClick, modifier, enabled)
}

@Composable
fun FMOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    FMButton(FMButtonVariant.Outlined, text, onClick, modifier, enabled)
}

@Composable
fun FMTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    FMButton(FMButtonVariant.Text, text, onClick, modifier, enabled)
}

internal enum class FMButtonVariant {
    Primary,
    Outlined,
    Text
}

@Composable
internal fun FMButton(
    variant: FMButtonVariant,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val primary = variant == FMButtonVariant.Primary
    val containerColor = when {
        primary && pressed -> colors.accentPressed
        primary && hovered -> colors.accentHover
        primary -> colors.accent
        pressed -> colors.controlPressed
        hovered -> colors.controlHover
        else -> Color.Transparent
    }
    val contentColor = when {
        primary -> colors.background
        variant == FMButtonVariant.Text && !hovered -> colors.textMuted
        else -> colors.text
    }
    val buttonColors = ButtonDefaults.buttonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = if (primary) colors.controlPressed else Color.Transparent,
        disabledContentColor = colors.textMuted.copy(alpha = 0.6f)
    )
    val buttonModifier = modifier
        .width(IntrinsicSize.Max)
        .heightIn(min = dimensions.actionMinHeight)
        .graphicsLayer { translationY = if (enabled && pressed) 1.dp.toPx() else 0f }
        .drawWithContent {
            drawContent()
            if (enabled && focused) {
                val strokeWidth = 2.dp.toPx()
                val outset = 3.dp.toPx() + strokeWidth / 2
                drawRect(
                    color = colors.text,
                    topLeft = Offset(-outset, -outset),
                    size = Size(size.width + 2 * outset, size.height + 2 * outset),
                    style = Stroke(strokeWidth)
                )
            }
        }
    val padding = PaddingValues(horizontal = dimensions.spaceMedium, vertical = 12.dp)
    val label: @Composable () -> Unit = {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            style = FMTheme.typography.button,
            textAlign = TextAlign.Start
        )
    }

    // The palette and the outer focus outline provide the interaction feedback for these buttons.
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        when (variant) {
            FMButtonVariant.Primary -> Button(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = enabled,
                shape = fmActionShape,
                colors = buttonColors,
                elevation = null,
                contentPadding = padding,
                interactionSource = interactionSource
            ) { label() }

            FMButtonVariant.Outlined -> OutlinedButton(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = enabled,
                shape = fmActionShape,
                colors = buttonColors,
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        !enabled -> colors.border.copy(alpha = 0.6f)
                        pressed || hovered -> colors.textMuted
                        else -> colors.border
                    }
                ),
                contentPadding = padding,
                interactionSource = interactionSource
            ) { label() }

            FMButtonVariant.Text -> TextButton(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = enabled,
                shape = fmActionShape,
                colors = buttonColors,
                contentPadding = padding,
                interactionSource = interactionSource
            ) { label() }
        }
    }
}
