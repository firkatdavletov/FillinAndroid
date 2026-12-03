package com.firkat.fillin.feature.launch.presentation

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.firkat.fillin.R
import com.firkat.fillin.fmdesignsystem.FMLoadingStatus
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.FirkMoneyWelcomeLayout

@Composable
internal fun LaunchRoute(
    onShown: () -> Unit
) {
    LaunchedEffect(Unit) { onShown() }
    LaunchScreen()
}

@Composable
private fun LaunchScreen() {
    FMTheme {
        FirkMoneyWelcomeLayout(modifier = Modifier.testTag("launch_screen")) {
            FMLoadingStatus(
                label = stringResource(R.string.launch_loading_label),
                description = stringResource(R.string.launch_loading_description)
            )
        }
    }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 780)
@Preview(name = "Loading at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Loading with large text", widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun LaunchScreenLoadingPreview() {
    LaunchScreen()
}
