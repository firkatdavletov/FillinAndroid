package com.firkat.fillin.feature.settings.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.firkat.fillin.R
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.SettingsScaffold

@Composable
internal fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsScaffold(
        title = stringResource(R.string.navigation_settings),
        onBack = onBack,
        modifier = modifier
    ) {}
}

@Preview(name = "Settings")
@Preview(name = "Settings dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        SettingsScreen(onBack = {})
    }
}
