package com.firkat.fillin.fmdesignsystem

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.onStart

@Preview(name = "Default", group = "Primary button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMPrimaryButtonDefaultPreview() {
    FMButtonPreview(FMButtonVariant.Primary)
}

@Preview(name = "Disabled", group = "Primary button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMPrimaryButtonDisabledPreview() {
    FMButtonPreview(FMButtonVariant.Primary, enabled = false)
}

@Preview(name = "Loading", group = "Primary button", widthDp = 320)
@Preview(name = "Loading at night", group = "Primary button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMPrimaryButtonLoadingPreview() {
    FMButtonPreview(FMButtonVariant.Primary, isLoading = true)
}

@Preview(name = "Hovered", group = "Primary button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMPrimaryButtonHoveredPreview() {
    FMButtonPreview(FMButtonVariant.Primary, interaction = HoverInteraction.Enter())
}

@Preview(name = "Pressed", group = "Primary button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMPrimaryButtonPressedPreview() {
    FMButtonPreview(FMButtonVariant.Primary, interaction = PressInteraction.Press(Offset.Zero))
}

@Preview(name = "Focused", group = "Primary button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMPrimaryButtonFocusedPreview() {
    FMButtonPreview(FMButtonVariant.Primary, interaction = FocusInteraction.Focus())
}

@Preview(name = "Default", group = "Outlined button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMOutlinedButtonDefaultPreview() {
    FMButtonPreview(FMButtonVariant.Outlined)
}

@Preview(name = "Disabled", group = "Outlined button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMOutlinedButtonDisabledPreview() {
    FMButtonPreview(FMButtonVariant.Outlined, enabled = false)
}

@Preview(name = "Loading", group = "Outlined button", widthDp = 320)
@Preview(name = "Loading at night", group = "Outlined button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMOutlinedButtonLoadingPreview() {
    FMButtonPreview(FMButtonVariant.Outlined, isLoading = true)
}

@Preview(name = "Hovered", group = "Outlined button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMOutlinedButtonHoveredPreview() {
    FMButtonPreview(FMButtonVariant.Outlined, interaction = HoverInteraction.Enter())
}

@Preview(name = "Pressed", group = "Outlined button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMOutlinedButtonPressedPreview() {
    FMButtonPreview(FMButtonVariant.Outlined, interaction = PressInteraction.Press(Offset.Zero))
}

@Preview(name = "Focused", group = "Outlined button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMOutlinedButtonFocusedPreview() {
    FMButtonPreview(FMButtonVariant.Outlined, interaction = FocusInteraction.Focus())
}

@Preview(name = "Default", group = "Text button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMTextButtonDefaultPreview() {
    FMButtonPreview(FMButtonVariant.Text)
}

@Preview(name = "Disabled", group = "Text button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMTextButtonDisabledPreview() {
    FMButtonPreview(FMButtonVariant.Text, enabled = false)
}

@Preview(name = "Loading", group = "Text button", widthDp = 320)
@Preview(name = "Loading at night", group = "Text button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMTextButtonLoadingPreview() {
    FMButtonPreview(FMButtonVariant.Text, isLoading = true)
}

@Preview(name = "Hovered", group = "Text button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMTextButtonHoveredPreview() {
    FMButtonPreview(FMButtonVariant.Text, interaction = HoverInteraction.Enter())
}

@Preview(name = "Pressed", group = "Text button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMTextButtonPressedPreview() {
    FMButtonPreview(FMButtonVariant.Text, interaction = PressInteraction.Press(Offset.Zero))
}

@Preview(name = "Focused", group = "Text button", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMTextButtonFocusedPreview() {
    FMButtonPreview(FMButtonVariant.Text, interaction = FocusInteraction.Focus())
}

@Preview(name = "Long label at 200%", widthDp = 320, fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Long label on a wide screen", widthDp = 840, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMButtonLargeTextPreview() {
    FMButtonPreview(FMButtonVariant.Primary, text = stringResource(R.string.fm_preview_long_button))
}

@Composable
private fun FMButtonPreview(
    variant: FMButtonVariant,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    interaction: Interaction? = null,
    text: String = stringResource(
        when (variant) {
            FMButtonVariant.Primary -> R.string.fm_preview_primary
            FMButtonVariant.Outlined -> R.string.fm_preview_outlined
            FMButtonVariant.Text -> R.string.fm_preview_text
        }
    )
) {
    val interactionSource = remember(interaction) {
        val source = MutableInteractionSource()
        object : MutableInteractionSource by source {
            override val interactions = source.interactions.onStart { interaction?.let { emit(it) } }
        }
    }
    FMTheme {
        Surface {
            FMButton(
                variant = variant,
                text = text,
                onClick = {},
                modifier = Modifier.padding(FMTheme.dimensions.spaceLarge).fillMaxWidth(),
                enabled = enabled,
                interactionSource = interactionSource,
                isLoading = isLoading
            )
        }
    }
}
