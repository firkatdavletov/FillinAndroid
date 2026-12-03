package com.firkat.fillin.feature.auth.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.firkat.fillin.R
import com.firkat.fillin.feature.auth.ui.interactor.AuthButton
import com.firkat.fillin.fmdesignsystem.FMOutlinedButton
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTextButton
import com.firkat.fillin.fmdesignsystem.FMTheme

@Composable
internal fun AuthButtons(
    googleEnabled: Boolean,
    onMethodClick: (AuthButton) -> Unit,
    modifier: Modifier = Modifier,
    loadingButton: AuthButton? = null
) {
    val idle = loadingButton == null

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(FMTheme.dimensions.spaceSmall)
    ) {
        FMPrimaryButton(
            text = stringResource(R.string.auth_continue_google),
            onClick = { onMethodClick(AuthButton.Google) },
            modifier = Modifier.fillMaxWidth(),
            enabled = idle && googleEnabled,
            isLoading = loadingButton == AuthButton.Google
        )
        FMOutlinedButton(
            text = stringResource(R.string.auth_continue_email),
            onClick = { onMethodClick(AuthButton.Email) },
            modifier = Modifier.fillMaxWidth(),
            enabled = idle,
            isLoading = loadingButton == AuthButton.Email
        )
        FMTextButton(
            text = stringResource(R.string.auth_continue_guest),
            onClick = { onMethodClick(AuthButton.Guest) },
            modifier = Modifier.fillMaxWidth(),
            enabled = idle,
            isLoading = loadingButton == AuthButton.Guest
        )
    }
}
