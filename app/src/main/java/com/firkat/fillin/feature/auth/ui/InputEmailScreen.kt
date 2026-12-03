package com.firkat.fillin.feature.auth.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailInputError
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailInputNavigation
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailInputViewModel
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTextButton
import com.firkat.fillin.fmdesignsystem.FMTextField
import com.firkat.fillin.fmdesignsystem.FMTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun InputEmailScreen(
    navigateToInputPassword: (String) -> Unit,
    navigateToRegistration: (String) -> Unit
) {
    val viewModel: EmailInputViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val focusManager = LocalFocusManager.current
    val inputPassword by rememberUpdatedState(navigateToInputPassword)
    val register by rememberUpdatedState(navigateToRegistration)

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.navigation.collect { event ->
                focusManager.clearFocus()
                when (event) {
                    is EmailInputNavigation.InputPassword -> inputPassword(event.email)
                    is EmailInputNavigation.Registration -> register(event.email)
                }
            }
        }
    }

    FMTheme {
        InputEmailContent(
            email = state.email,
            error = state.error,
            checking = state.checking,
            onEmailChange = viewModel::onEmailChanged,
            onContinue = viewModel::onContinue,
            onBack = { backDispatcher?.onBackPressed() }
        )
    }
}

@Composable
private fun InputEmailContent(
    email: String,
    error: EmailInputError?,
    checking: Boolean,
    onEmailChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val typography = FMTheme.typography
    val emailField = remember { BringIntoViewRequester() }
    LaunchedEffect(error) {
        if (error != null) emailField.bringIntoView()
    }
    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        val contentHeight = minOf(maxHeight, 780.dp)
        val titleStyle = typography.displayTitle(maxWidth)
        val verticalPadding = (maxHeight * 0.06f).coerceIn(dimensions.spaceLarge, dimensions.spaceLarge * 2)
        Column(
            modifier = Modifier
                .padding(horizontal = dimensions.spaceLarge)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(max = contentHeight)
                .verticalScroll(rememberScrollState())
                .heightIn(min = contentHeight)
                .padding(vertical = verticalPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimensions.spaceMedium, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FMTextButton(
                    text = stringResource(R.string.email_back),
                    onClick = onBack,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                Spacer(Modifier.weight(1f))
                Text(stringResource(R.string.welcome_brand), color = colors.accent, style = typography.brand)
            }
            Spacer(Modifier.height(dimensions.spaceExtraLarge))
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.email_input_title),
                style = titleStyle,
                color = colors.text,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(dimensions.spaceExtraLarge))
            FMTextField(
                value = email,
                onValueChange = onEmailChange,
                label = stringResource(R.string.email_input_label),
                placeholder = stringResource(R.string.email_input_example),
                modifier = Modifier.bringIntoViewRequester(emailField),
                inputModifier = Modifier.testTag("email_input"),
                enabled = !checking,
                error = error?.let { stringResource(it.messageRes) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onContinue() })
            )
            Spacer(Modifier.height(dimensions.spaceSmall))
            FMPrimaryButton(
                text = stringResource(R.string.email_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().testTag("email_submit"),
                isLoading = checking
            )
            Spacer(Modifier.weight(1f))
        }
    }
}

private val EmailInputError.messageRes: Int
    get() = when (this) {
        EmailInputError.Required -> R.string.email_input_required
        EmailInputError.Invalid -> R.string.email_input_invalid
        EmailInputError.Network -> R.string.auth_server_network_error
        EmailInputError.Unavailable -> R.string.auth_server_unavailable
    }

@Preview(name = "Email", widthDp = 375, heightDp = 780)
@Preview(name = "Email at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Expanded email", widthDp = 840, heightDp = 900)
@Composable
private fun InputEmailPreview() {
    FMTheme {
        InputEmailContent("", null, false, {}, {}, {})
    }
}

@Preview(name = "Email error", widthDp = 375, heightDp = 780)
@Preview(name = "Email error at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Email error with large text", widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun InputEmailErrorPreview() {
    FMTheme {
        InputEmailContent("anna@", EmailInputError.Invalid, false, {}, {}, {})
    }
}

@Preview(name = "Email lookup", widthDp = 375, heightDp = 780)
@Preview(name = "Email lookup at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun InputEmailLoadingPreview() {
    FMTheme {
        InputEmailContent("anna@example.com", null, true, {}, {}, {})
    }
}
