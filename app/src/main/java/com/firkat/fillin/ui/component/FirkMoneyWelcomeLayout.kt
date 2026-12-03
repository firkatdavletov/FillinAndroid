package com.firkat.fillin.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.firkat.fillin.R
import com.firkat.fillin.fmdesignsystem.FMTheme

private const val VERTICAL_PADDING_FRACTION = 0.06f

@Composable
internal fun FirkMoneyWelcomeLayout(
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit
) {
    val colors = FMTheme.colors
    val typography = FMTheme.typography
    val dimensions = FMTheme.dimensions

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        val titleStyle = typography.displayTitle(availableWidth = maxWidth)
        val contentHeight = minOf(maxHeight, 780.dp)
        val verticalPadding = (maxHeight * VERTICAL_PADDING_FRACTION)
            .coerceIn(dimensions.spaceLarge, dimensions.spaceLarge * 2)

        Column(
            modifier = Modifier
                .padding(horizontal = dimensions.spaceLarge)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(max = contentHeight)
                .verticalScroll(rememberScrollState())
                .heightIn(min = contentHeight)
                .padding(vertical = verticalPadding),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.welcome_brand),
                style = typography.brand,
                color = colors.accent
            )
            Column(
                modifier = Modifier.padding(vertical = dimensions.spaceExtraLarge),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.welcome_title),
                    style = titleStyle,
                    color = colors.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = typography.subtitle,
                    color = colors.textMuted
                )
            }
            footer()
        }
    }
}
