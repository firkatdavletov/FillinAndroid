package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun FMPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    compact: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    FMButton(
        FMButtonVariant.Primary,
        text,
        onClick,
        modifier,
        enabled,
        isLoading = isLoading,
        compact = compact,
        trailingIcon = trailingIcon
    )
}

@Composable
fun FMOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    selected: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    FMButton(
        FMButtonVariant.Outlined,
        text,
        onClick,
        modifier,
        enabled,
        isLoading = isLoading,
        selected = selected,
        trailingIcon = trailingIcon
    )
}

@Composable
fun FMTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    FMButton(FMButtonVariant.Text, text, onClick, modifier, enabled, isLoading = isLoading, leadingIcon = leadingIcon)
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
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    compact: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val clickable = enabled && !isLoading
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
        .heightIn(min = if (compact) 44.dp else dimensions.actionMinHeight)
        .semantics {
            if (isLoading) {
                contentDescription = text
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            }
        }
        .graphicsLayer { translationY = if (clickable && pressed) 1.dp.toPx() else 0f }
        .drawWithContent {
            drawContent()
            if (clickable && focused) {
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
    val padding = PaddingValues(
        horizontal = if (leadingIcon == null) dimensions.spaceMedium else dimensions.spaceSmall,
        vertical = if (compact) dimensions.spaceSmall else 12.dp
    )
    val content: @Composable () -> Unit = {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp).clearAndSetSemantics {},
                color = colors.accent,
                strokeWidth = 2.dp
            )
        } else if (leadingIcon != null || trailingIcon != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimensions.spaceSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leadingIcon?.invoke()
                Text(
                    text = text,
                    modifier = Modifier.weight(1f, fill = trailingIcon != null),
                    style = FMTheme.typography.button
                )
                trailingIcon?.invoke()
            }
        } else {
            Text(
                text = text,
                modifier = Modifier.fillMaxWidth(),
                style = FMTheme.typography.button,
                textAlign = TextAlign.Start
            )
        }
    }

    // The palette and the outer focus outline provide the interaction feedback for these buttons.
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        when (variant) {
            FMButtonVariant.Primary -> Button(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = clickable,
                shape = fmActionShape,
                colors = buttonColors,
                elevation = null,
                contentPadding = padding,
                interactionSource = interactionSource
            ) { content() }

            FMButtonVariant.Outlined -> OutlinedButton(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = clickable,
                shape = fmActionShape,
                colors = buttonColors,
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        !clickable -> colors.border.copy(alpha = 0.6f)
                        selected -> colors.accent
                        pressed || hovered -> colors.textMuted
                        else -> colors.border
                    }
                ),
                contentPadding = padding,
                interactionSource = interactionSource
            ) { content() }

            FMButtonVariant.Text -> TextButton(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = clickable,
                shape = fmActionShape,
                colors = buttonColors,
                contentPadding = padding,
                interactionSource = interactionSource
            ) { content() }
        }
    }
}
