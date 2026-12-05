package com.firkat.fillin.feature.auth.ui.components

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.firkat.fillin.R
import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordResetStep
import com.firkat.fillin.fmdesignsystem.FMBottomSheet
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTheme

@Composable
internal fun PasswordResetSheet(
    email: String,
    step: PasswordResetStep,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dimensions = FMTheme.dimensions
    FMBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = dimensions.spaceLarge, end = dimensions.spaceLarge, bottom = dimensions.spaceLarge),
            verticalArrangement = Arrangement.spacedBy(dimensions.spaceMedium)
        ) {
            val sent = step == PasswordResetStep.Sent
            Text(
                text = if (sent) {
                    stringResource(R.string.password_reset_sent)
                } else {
                    stringResource(R.string.password_reset_recipient, email)
                },
                style = FMTheme.typography.subtitle,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            if (step is PasswordResetStep.Failed) {
                val message = when (step.error) {
                    AuthError.Network -> R.string.password_reset_network_error
                    AuthError.NotConfigured, AuthError.SignInUnavailable -> R.string.password_reset_unavailable
                    else -> step.error.messageRes
                }
                Text(
                    text = stringResource(message),
                    style = FMTheme.typography.description,
                    color = FMTheme.colors.statusError,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            FMPrimaryButton(
                text = stringResource(if (sent) R.string.password_reset_return else R.string.password_reset_submit),
                onClick = if (sent) onDismiss else onSubmit,
                isLoading = step == PasswordResetStep.Sending,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(name = "Ready", widthDp = 375)
@Preview(name = "Ready at night", widthDp = 375, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Wide", widthDp = 840)
@Composable
private fun PasswordResetReadyPreview() = PasswordResetPreview(PasswordResetStep.Ready)

@Preview(name = "Sending", widthDp = 375)
@Preview(name = "Sending at night", widthDp = 375, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun PasswordResetSendingPreview() = PasswordResetPreview(PasswordResetStep.Sending)

@Preview(name = "Sent", widthDp = 375)
@Preview(name = "Sent at night", widthDp = 375, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Sent with large text", widthDp = 320, fontScale = 2f)
@Composable
private fun PasswordResetSentPreview() = PasswordResetPreview(PasswordResetStep.Sent)

@Preview(name = "Failed", widthDp = 375)
@Preview(name = "Failed at night", widthDp = 375, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Failed with a long address", widthDp = 320, fontScale = 2f)
@Composable
private fun PasswordResetFailedPreview() =
    PasswordResetPreview(PasswordResetStep.Failed(AuthError.Network), "a.long.email.address@example.com")

@Composable
private fun PasswordResetPreview(
    step: PasswordResetStep,
    email: String = "anna@example.com"
) {
    FMTheme {
        PasswordResetSheet(email = email, step = step, onSubmit = {}, onDismiss = {})
    }
}
