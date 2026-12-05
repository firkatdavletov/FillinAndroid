package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp

@Composable
fun FMTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    suffix: (@Composable () -> Unit)? = null
) {
    val colors = FMTheme.colors
    val dimensions = FMTheme.dimensions
    val typography = FMTheme.typography
    Column(modifier, verticalArrangement = Arrangement.spacedBy(dimensions.spaceSmall)) {
        Text(
            text = label,
            style = typography.brand.copy(letterSpacing = 0.sp),
            color = colors.text,
            modifier = Modifier.semantics { hideFromAccessibility() }
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = inputModifier
                .fillMaxWidth()
                .heightIn(min = dimensions.actionMinHeight)
                .semantics { contentDescription = label },
            placeholder = { Text(placeholder) },
            suffix = suffix,
            singleLine = true,
            enabled = enabled,
            isError = error != null,
            textStyle = typography.subtitle.copy(fontSize = 16.sp),
            shape = fmActionShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                errorTextColor = colors.text,
                focusedBorderColor = colors.text,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.statusError,
                errorCursorColor = colors.statusError,
                focusedPlaceholderColor = colors.textMuted,
                unfocusedPlaceholderColor = colors.textMuted,
                errorPlaceholderColor = colors.textMuted
            ),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation
        )
        if (error != null) {
            Text(
                text = error,
                style = typography.snackbar.copy(fontSize = 13.sp, lineHeight = 20.sp),
                color = colors.statusError,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}
