package com.firkat.fillin.feature.auth.ui.components

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.firkat.fillin.R
import com.firkat.fillin.feature.auth.ui.interactor.AuthButton
import com.firkat.fillin.fmdesignsystem.FMSnackbar
import com.firkat.fillin.fmdesignsystem.FMSnackbarType
import com.firkat.fillin.fmdesignsystem.FMTheme

@Composable
internal fun AuthContent(
    snackbarHostState: SnackbarHostState,
    onMethodClick: (AuthButton) -> Unit,
    modifier: Modifier = Modifier,
    loadingButton: AuthButton? = null,
    googleEnabled: Boolean = true
) {
    FMTheme {
        val colors = FMTheme.colors
        val typography = FMTheme.typography
        AuthLayout(
            modifier = modifier,
            verticalArrangement = Arrangement.SpaceBetween,
            header = {
                Text(
                    text = stringResource(R.string.welcome_brand),
                    style = typography.brand,
                    color = colors.accent
                )
            }
        ) { titleStyle ->
            Column(
                modifier = Modifier.padding(vertical = FMTheme.dimensions.spaceExtraLarge),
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
            Column {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    FMSnackbar(
                        message = data.visuals.message,
                        type = FMSnackbarType.Error,
                        modifier = Modifier.padding(bottom = FMTheme.dimensions.spaceSmall)
                    )
                }
                AuthButtons(
                    loadingButton = loadingButton,
                    googleEnabled = googleEnabled,
                    onMethodClick = onMethodClick
                )
            }
        }
    }
}

@Preview(name = "Authorization", widthDp = 375, heightDp = 780)
@Preview(name = "Authorization at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Short screen with large text", widthDp = 320, heightDp = 480, fontScale = 2f)
@Preview(name = "Expanded screen", widthDp = 840, heightDp = 900)
@Composable
private fun AuthContentPreview() {
    PreviewAuthContent()
}

@Preview(name = "Google loading", widthDp = 375, heightDp = 780)
@Preview(name = "Google loading at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AuthContentGoogleLoadingPreview() {
    PreviewAuthContent(loadingButton = AuthButton.Google)
}

@Preview(name = "Email loading", widthDp = 375, heightDp = 780)
@Preview(name = "Email loading at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AuthContentEmailLoadingPreview() {
    PreviewAuthContent(loadingButton = AuthButton.Email)
}

@Preview(name = "Guest loading", widthDp = 375, heightDp = 780)
@Preview(name = "Guest loading at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AuthContentGuestLoadingPreview() {
    PreviewAuthContent(loadingButton = AuthButton.Guest)
}

@Preview(name = "Google unavailable", widthDp = 375, heightDp = 780)
@Preview(name = "Google unavailable at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AuthContentGoogleUnavailablePreview() {
    PreviewAuthContent(googleEnabled = false)
}

@Preview(name = "Sign-in error", widthDp = 375, heightDp = 780)
@Preview(name = "Sign-in error at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AuthContentErrorPreview() {
    val message = stringResource(R.string.auth_network_error)
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { snackbar.showSnackbar(message) }
    PreviewAuthContent(snackbarHostState = snackbar)
}

@Composable
private fun PreviewAuthContent(
    loadingButton: AuthButton? = null,
    googleEnabled: Boolean = true,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    AuthContent(
        snackbarHostState = snackbarHostState,
        onMethodClick = {},
        loadingButton = loadingButton,
        googleEnabled = googleEnabled
    )
}
