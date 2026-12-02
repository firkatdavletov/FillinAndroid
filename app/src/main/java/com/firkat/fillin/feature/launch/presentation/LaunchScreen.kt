package com.firkat.fillin.feature.launch.presentation

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.fmdesignsystem.FMLoadingStatus
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTheme

@Composable
internal fun LaunchRoute(
    viewModel: LaunchViewModel,
    onShown: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val window = LocalActivity.current?.window
    DisposableEffect(window) {
        if (window == null) return@DisposableEffect onDispose {}

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val lightStatusBars = controller.isAppearanceLightStatusBars
        val lightNavigationBars = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose {
            controller.isAppearanceLightStatusBars = lightStatusBars
            controller.isAppearanceLightNavigationBars = lightNavigationBars
        }
    }
    LaunchedEffect(viewModel) { onShown() }
    LaunchScreen(failed = state is LaunchState.Failed, onRetry = viewModel::retry)
}

@Composable
private fun LaunchScreen(
    failed: Boolean,
    onRetry: () -> Unit
) {
    FMTheme {
        val colors = FMTheme.colors
        val typography = FMTheme.typography
        val dimensions = FMTheme.dimensions

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("launch_screen")
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val titleStyle = typography.displayTitle(availableWidth = maxWidth)
            val contentHeight = minOf(maxHeight, 780.dp)
            val verticalPadding = (maxHeight * 0.06f)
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
                    text = stringResource(R.string.launch_brand),
                    style = typography.brand,
                    color = colors.accent
                )
                Column(
                    modifier = Modifier.padding(vertical = dimensions.spaceExtraLarge),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.launch_title),
                        style = titleStyle,
                        color = colors.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.launch_subtitle),
                        style = typography.subtitle,
                        color = colors.textMuted
                    )
                }
                if (failed) {
                    Column(verticalArrangement = Arrangement.spacedBy(dimensions.spaceSmall)) {
                        Text(
                            text = stringResource(R.string.budget_profile_open_failed),
                            style = typography.description,
                            color = colors.statusError,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        FMPrimaryButton(
                            text = stringResource(R.string.budget_profile_retry),
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    FMLoadingStatus(
                        label = stringResource(R.string.launch_loading_label),
                        description = stringResource(R.string.launch_loading_description)
                    )
                }
            }
        }
    }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 780)
@Preview(name = "Loading at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun LaunchScreenLoadingPreview() {
    LaunchScreen(failed = false, onRetry = {})
}

@Preview(name = "Error", widthDp = 375, heightDp = 780)
@Preview(name = "Error with large text", widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun LaunchScreenErrorPreview() {
    LaunchScreen(failed = true, onRetry = {})
}
