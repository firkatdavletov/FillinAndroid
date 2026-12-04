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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.firkat.fillin.R
import com.firkat.fillin.feature.auth.ui.components.AuthLayout
import com.firkat.fillin.feature.auth.ui.components.AuthStepHeader
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailConfirmationViewModel
import com.firkat.fillin.fmdesignsystem.FMOutlinedButton
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTextButton
import com.firkat.fillin.fmdesignsystem.FMTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun EmailConfirmationScreen(
    email: String,
    onBack: () -> Unit
) {
    val viewModel: EmailConfirmationViewModel = koinViewModel()

    FMTheme {
        EmailConfirmationContent(
            email = email,
            onCheckEmail = viewModel::onCheckEmail,
            onResendEmail = viewModel::onResendEmail,
            onContinueAsGuest = viewModel::onContinueAsGuest,
            onBack = onBack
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
    modifier: Modifier = Modifier
) {
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val instructions = AnnotatedString.fromHtml(
        stringResource(R.string.email_confirmation_instructions, TextUtils.htmlEncode(email))
    )

    AuthLayout(
        header = { AuthStepHeader(onBack) },
        modifier = modifier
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
                modifier = Modifier.fillMaxWidth()
            )
            FMOutlinedButton(
                text = stringResource(R.string.email_confirmation_resend),
                onClick = onResendEmail,
                modifier = Modifier.fillMaxWidth()
            )
            FMTextButton(
                text = stringResource(R.string.auth_continue_guest),
                onClick = onContinueAsGuest,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Preview(name = "Email confirmation", widthDp = 375, heightDp = 780)
@Preview(name = "Email confirmation at night", widthDp = 375, heightDp = 780, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Expanded email confirmation", widthDp = 840, heightDp = 900)
@Composable
private fun EmailConfirmationPreview() {
    FMTheme {
        EmailConfirmationContent(
            email = "anna@example.com",
            onCheckEmail = {},
            onResendEmail = {},
            onContinueAsGuest = {},
            onBack = {}
        )
    }
}

@Preview(name = "Email confirmation with large text and long email", widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun EmailConfirmationLargeTextPreview() {
    FMTheme {
        EmailConfirmationContent(
            email = "anna.family-budget@example.com",
            onCheckEmail = {},
            onResendEmail = {},
            onContinueAsGuest = {},
            onBack = {}
        )
    }
}
