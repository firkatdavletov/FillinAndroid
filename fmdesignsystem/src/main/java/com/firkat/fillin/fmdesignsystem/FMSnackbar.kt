package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class FMSnackbarType {
    Error,
    Success
}

@Composable
fun FMSnackbar(
    message: String,
    type: FMSnackbarType,
    modifier: Modifier = Modifier
) {
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val (statusColor, containerColor, icon) = when (type) {
        FMSnackbarType.Error -> Triple(colors.statusError, colors.surfaceError, FMIcons.Error)
        FMSnackbarType.Success -> Triple(colors.statusSuccess, colors.surfaceSuccess, FMIcons.Success)
    }
    val borderWidth = 1.dp
    val statusStripeWidth = 3.dp

    Surface(
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .heightIn(min = dimensions.actionMinHeight)
            .drawWithContent {
                drawContent()
                val width = statusStripeWidth.toPx().coerceAtMost(size.width)
                val start = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                drawRect(
                    color = statusColor,
                    topLeft = Offset(start, 0f),
                    size = Size(width, size.height)
                )
            },
        color = containerColor,
        contentColor = colors.text,
        border = BorderStroke(borderWidth, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(
                start = dimensions.spaceMedium + statusStripeWidth,
                top = dimensions.spaceSmall + borderWidth,
                end = dimensions.spaceMedium + borderWidth,
                bottom = dimensions.spaceSmall + borderWidth
            ),
            horizontalArrangement = Arrangement.spacedBy(dimensions.spaceSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(dimensions.iconSize),
                tint = statusColor
            )
            Text(text = message, style = FMTheme.typography.snackbar)
        }
    }
}
