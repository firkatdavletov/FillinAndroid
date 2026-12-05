package com.firkat.fillin.feature.auth.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.text.TextUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.feature.auth.ui.components.AuthLayout
import com.firkat.fillin.feature.auth.ui.components.AuthStepHeader
import com.firkat.fillin.feature.auth.ui.components.messageRes
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailConfirmationEffect
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailConfirmationRequest
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailConfirmationViewModel
import com.firkat.fillin.fmdesignsystem.FMOutlinedButton
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMSnackbarHost
import com.firkat.fillin.fmdesignsystem.FMSnackbarHostState
import com.firkat.fillin.fmdesignsystem.FMSnackbarType
import com.firkat.fillin.fmdesignsystem.FMTextButton
import com.firkat.fillin.fmdesignsystem.FMTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun EmailConfirmationScreen(
    email: String,
    onBack: () -> Unit,
    onAuthenticated: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val viewModel: EmailConfirmationViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbar = remember { FMSnackbarHostState() }
    val resources by rememberUpdatedState(LocalResources.current)
    val continueWithAccount by rememberUpdatedState(onAuthenticated)
    val continueAsGuest by rememberUpdatedState(onContinueAsGuest)

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    EmailConfirmationEffect.OpenAccount -> continueWithAccount()
                    EmailConfirmationEffect.OpenBudgetCreation -> continueAsGuest()
                    EmailConfirmationEffect.EmailStillUnverified -> snackbar.showSnackbar(
                        message = resources.getString(R.string.email_still_unverified),
                        type = FMSnackbarType.Error
                    )
                    is EmailConfirmationEffect.ShowError -> snackbar.showSnackbar(
                        message = resources.getString(effect.error.messageRes),
                        type = FMSnackbarType.Error
                    )
                }
            }
        }
    }

    FMTheme {
        EmailConfirmationContent(
            email = email,
            onCheckEmail = viewModel::onCheckEmail,
            onResendEmail = viewModel::onResendEmail,
            onContinueAsGuest = viewModel::onContinueAsGuest,
            onBack = onBack,
            snackbar = { FMSnackbarHost(snackbar) },
            request = state.request,
            emailSent = state.emailSent
        )
    }
}

@Composable
private fun EmailConfirmationContent(
    email: String,
    onCheckEmail: () -> Unit,
    onResendEmail: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    request: EmailConfirmationRequest? = null,
    emailSent: Boolean = false,
    snackbar: (@Composable () -> Unit)? = null
) {
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val instructions = AnnotatedString.fromHtml(
        if (email.isBlank()) {
            stringResource(R.string.email_confirmation_instructions_without_address)
        } else {
            stringResource(R.string.email_confirmation_instructions, TextUtils.htmlEncode(email))
        }
    )
    AuthLayout(
        header = { AuthStepHeader(onBack) },
        modifier = modifier,
        snackbar = snackbar
    ) { titleStyle ->
        Spacer(Modifier.height(dimensions.spaceExtraLarge))
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.email_confirmation_title),
            style = titleStyle,
            color = colors.text,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = instructions,
            style = FMTheme.typography.subtitle,
            color = colors.textMuted
        )
        Spacer(Modifier.height(dimensions.spaceExtraLarge))
        Column(verticalArrangement = Arrangement.spacedBy(dimensions.spaceSmall)) {
            FMPrimaryButton(
                text = stringResource(R.string.email_confirmation_check),
                onClick = onCheckEmail,
                modifier = Modifier.fillMaxWidth(),
                enabled = request == null,
                isLoading = request == EmailConfirmationRequest.Check
            )
            FMOutlinedButton(
                text = stringResource(R.string.email_confirmation_resend),
                onClick = onResendEmail,
                modifier = Modifier.fillMaxWidth(),
                enabled = request == null,
                isLoading = request == EmailConfirmationRequest.Resend
            )
            FMTextButton(
                text = stringResource(R.string.auth_continue_guest),
                onClick = onContinueAsGuest,
                modifier = Modifier.fillMaxWidth(),
                enabled = request == null
            )
            if (emailSent) {
                Text(
                    text = stringResource(R.string.email_verification_sent),
                    style = FMTheme.typography.snackbar,
                    color = colors.textMuted,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Preview(name = "Email confirmation", widthDp = 375, heightDp = 780)
@Preview(name = "Email confirmation at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Expanded email confirmation", widthDp = 840, heightDp = 900)
@Composable
private fun EmailConfirmationPreview() {
    PreviewEmailConfirmation()
}

@Preview(name = "Email confirmation with large text and long email", widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun EmailConfirmationLargeTextPreview() {
    PreviewEmailConfirmation(email = "anna.family-budget@example.com")
}

@Preview(name = "Checking email", widthDp = 375, heightDp = 780)
@Preview(name = "Checking email at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmailConfirmationCheckingPreview() {
    PreviewEmailConfirmation(request = EmailConfirmationRequest.Check)
}

@Preview(name = "Resending email", widthDp = 375, heightDp = 780)
@Preview(name = "Resending email at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmailConfirmationResendingPreview() {
    PreviewEmailConfirmation(request = EmailConfirmationRequest.Resend)
}

@Preview(name = "Email still unverified", widthDp = 375, heightDp = 780)
@Preview(name = "Email still unverified at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmailConfirmationUnverifiedPreview() {
    PreviewEmailConfirmation(errorMessageRes = R.string.email_still_unverified)
}

@Preview(name = "Email resent", widthDp = 375, heightDp = 780)
@Preview(name = "Email resent at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmailConfirmationSentPreview() {
    PreviewEmailConfirmation(emailSent = true)
}

@Preview(name = "Confirmation failed", widthDp = 375, heightDp = 780)
@Preview(name = "Confirmation failed at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmailConfirmationErrorPreview() {
    PreviewEmailConfirmation(errorMessageRes = R.string.auth_network_error)
}

@Composable
private fun PreviewEmailConfirmation(
    email: String = "anna@example.com",
    request: EmailConfirmationRequest? = null,
    emailSent: Boolean = false,
    errorMessageRes: Int? = null
) {
    val errorMessage = errorMessageRes?.let { stringResource(it) }
    val snackbar = remember(errorMessage) {
        FMSnackbarHostState().apply {
            if (errorMessage != null) showSnackbar(errorMessage, FMSnackbarType.Error)
        }
    }
    FMTheme {
        EmailConfirmationContent(
            email = email,
            onCheckEmail = {},
            onResendEmail = {},
            onContinueAsGuest = {},
            onBack = {},
            request = request,
            emailSent = emailSent,
            snackbar = { FMSnackbarHost(snackbar) }
        )
    }
}
