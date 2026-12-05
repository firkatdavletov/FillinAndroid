package com.firkat.fillin.feature.auth.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.ui.components.AuthLayout
import com.firkat.fillin.feature.auth.ui.components.AuthStepHeader
import com.firkat.fillin.feature.auth.ui.components.PasswordResetSheet
import com.firkat.fillin.feature.auth.ui.components.messageRes
import com.firkat.fillin.feature.auth.ui.viewmodel.MIN_REGISTRATION_PASSWORD_LENGTH
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormDestination
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormError
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormMode
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormViewModel
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTextButton
import com.firkat.fillin.fmdesignsystem.FMTextField
import com.firkat.fillin.fmdesignsystem.FMTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun PasswordFormScreen(
    email: String,
    mode: PasswordFormMode,
    onBack: () -> Unit,
    onEmailConfirmationRequired: () -> Unit,
    onAuthenticated: () -> Unit
) {
    val viewModel: PasswordFormViewModel = koinViewModel(key = mode.name) { parametersOf(mode, email) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val openConfirmation by rememberUpdatedState(onEmailConfirmationRequired)
    val continueWithAccount by rememberUpdatedState(onAuthenticated)

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.navigation.collect { destination ->
                when (destination) {
                    PasswordFormDestination.EmailConfirmation -> openConfirmation()
                    PasswordFormDestination.Account -> continueWithAccount()
                }
            }
        }
    }

    FMTheme {
        PasswordFormContent(
            email = email,
            mode = mode,
            password = state.password,
            error = state.error,
            authError = state.firebaseError,
            canSubmit = state.step.canSubmit,
            onPasswordChange = viewModel::onPasswordChanged,
            onSubmit = {
                if (viewModel.onSubmit()) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            },
            onForgotPassword = {
                focusManager.clearFocus()
                keyboardController?.hide()
                viewModel.onForgotPassword()
            },
            onBack = onBack
        )
        if (state.isPasswordResetVisible) {
            PasswordResetSheet(
                email = email,
                step = state.passwordResetStep,
                onSubmit = viewModel::onPasswordResetSubmitted,
                onDismiss = viewModel::onPasswordResetDismissed
            )
        }
    }
}

@Composable
private fun PasswordFormContent(
    email: String,
    mode: PasswordFormMode,
    password: String,
    error: PasswordFormError?,
    authError: AuthError?,
    canSubmit: Boolean,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val isRegistration = mode == PasswordFormMode.Registration
    val passwordField = remember { BringIntoViewRequester() }
    val errorMessage = when (error) {
        PasswordFormError.Required -> stringResource(R.string.password_input_required)
        PasswordFormError.TooShort ->
            stringResource(R.string.registration_password_too_short, MIN_REGISTRATION_PASSWORD_LENGTH)
        null -> authError?.let { stringResource(it.messageRes) }
    }
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) passwordField.bringIntoView()
    }
    AuthLayout(
        modifier = modifier,
        header = { AuthStepHeader(onBack) }
    ) { titleStyle ->
        Spacer(Modifier.height(dimensions.spaceExtraLarge))
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(
                if (isRegistration) R.string.registration_password_title else R.string.password_input_title
            ),
            style = titleStyle,
            color = colors.text,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(dimensions.spaceMedium))
        Text(text = email, color = colors.textMuted, style = FMTheme.typography.subtitle)
        Spacer(Modifier.height(dimensions.spaceExtraLarge))
        FMTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.email_password),
            placeholder = "",
            modifier = Modifier.bringIntoViewRequester(passwordField),
            inputModifier = Modifier.testTag("password_input"),
            error = errorMessage,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(dimensions.spaceSmall))
        FMPrimaryButton(
            text = stringResource(
                if (isRegistration) R.string.registration_password_submit else R.string.password_input_submit
            ),
            onClick = onSubmit,
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth().testTag("password_submit")
        )
        if (mode == PasswordFormMode.SignIn) {
            Spacer(Modifier.height(dimensions.spaceSmall))
            FMTextButton(
                text = stringResource(R.string.email_forgot),
                onClick = onForgotPassword,
                enabled = canSubmit,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Preview(name = "Sign in", widthDp = 375, heightDp = 780)
@Preview(name = "Sign in at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun InputPasswordPreview() {
    PasswordFormPreview(PasswordFormMode.SignIn)
}

@Preview(name = "Registration", widthDp = 375, heightDp = 780)
@Preview(name = "Registration at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Expanded registration", widthDp = 840, heightDp = 900)
@Composable
private fun RegistrationPreview() {
    PasswordFormPreview(PasswordFormMode.Registration, password = "example-password")
}

@Preview(name = "Sign in with empty password", widthDp = 375, heightDp = 780)
@Preview(name = "Sign in with empty password at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun InputPasswordRequiredPreview() {
    PasswordFormPreview(PasswordFormMode.SignIn, error = PasswordFormError.Required)
}

@Preview(name = "Sign in pending", widthDp = 375, heightDp = 780)
@Preview(name = "Sign in pending at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun InputPasswordPendingPreview() {
    PasswordFormPreview(PasswordFormMode.SignIn, password = "example-password", canSubmit = false)
}

@Preview(name = "Sign in failed", widthDp = 375, heightDp = 780)
@Preview(name = "Sign in failed at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun InputPasswordFailedPreview() {
    PasswordFormPreview(PasswordFormMode.SignIn, password = "example-password", authError = AuthError.InvalidCredential)
}

@Preview(name = "Registration pending", widthDp = 375, heightDp = 780)
@Preview(name = "Registration pending at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RegistrationPendingPreview() {
    PasswordFormPreview(PasswordFormMode.Registration, password = "example-password", canSubmit = false)
}

@Preview(name = "Registration failed", widthDp = 375, heightDp = 780)
@Preview(name = "Registration failed at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RegistrationFailedPreview() {
    PasswordFormPreview(PasswordFormMode.Registration, password = "example-password", authError = AuthError.Network)
}

@Preview(name = "Registration with empty password", widthDp = 375, heightDp = 780)
@Preview(name = "Registration with empty password at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RegistrationPasswordRequiredPreview() {
    PasswordFormPreview(PasswordFormMode.Registration, error = PasswordFormError.Required)
}

@Preview(name = "Registration with short password", widthDp = 375, heightDp = 780)
@Preview(name = "Registration with short password at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Registration error with large text", widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun RegistrationPasswordTooShortPreview() {
    PasswordFormPreview(PasswordFormMode.Registration, password = "short", error = PasswordFormError.TooShort)
}

@Composable
private fun PasswordFormPreview(
    mode: PasswordFormMode,
    password: String = "",
    error: PasswordFormError? = null,
    authError: AuthError? = null,
    canSubmit: Boolean = true
) {
    FMTheme {
        PasswordFormContent(
            email = "anna@example.com",
            mode = mode,
            password = password,
            error = error,
            authError = authError,
            canSubmit = canSubmit,
            onPasswordChange = {},
            onSubmit = {},
            onForgotPassword = {},
            onBack = {}
        )
    }
}
