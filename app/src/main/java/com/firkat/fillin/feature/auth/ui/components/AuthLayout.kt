package com.firkat.fillin.feature.auth.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.firkat.fillin.fmdesignsystem.FMTheme

@Composable
internal fun AuthLayout(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    snackbar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.(TextStyle) -> Unit
) {
    val dimensions = FMTheme.dimensions
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(FMTheme.colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        val verticalPadding = (maxHeight * 0.06f).coerceIn(dimensions.spaceLarge, dimensions.spaceLarge * 2)
        val bodyInset = verticalPadding + (maxHeight - 780.dp).coerceAtLeast(0.dp) / 2
        val headerInset = dimensions.spaceMedium
        val titleStyle = FMTheme.typography.displayTitle(availableWidth = maxWidth)
        Column(
            modifier = Modifier
                .padding(horizontal = dimensions.spaceLarge)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(top = headerInset, bottom = bodyInset),
            verticalArrangement = verticalArrangement
        ) {
            Column {
                header()
                // Keep the header's original space in the layout while drawing it near the top edge.
                Spacer(Modifier.height(bodyInset - headerInset))
            }
            content(titleStyle)
        }
        if (snackbar != null) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                snackbar()
            }
        }
    }
}
