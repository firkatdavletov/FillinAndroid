package com.firkat.fillin.fmdesignsystem

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Snackbar error", widthDp = 360, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMSnackbarErrorPreview() {
    FMSnackbarPreview(R.string.fm_preview_snackbar_error, FMSnackbarType.Error)
}

@Preview(name = "Snackbar success", widthDp = 360, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Snackbar success in light system mode", widthDp = 360, uiMode = UI_MODE_NIGHT_NO)
@Composable
private fun FMSnackbarSuccessPreview() {
    FMSnackbarPreview(R.string.fm_preview_snackbar_success, FMSnackbarType.Success)
}

@Preview(name = "Snackbar at 200%", widthDp = 320, fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMSnackbarLongMessagePreview() {
    FMSnackbarPreview(R.string.fm_preview_snackbar_long, FMSnackbarType.Error)
}

@Preview(name = "Snackbar on a wide screen", widthDp = 840, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMSnackbarWidePreview() {
    FMSnackbarPreview(R.string.fm_preview_snackbar_success, FMSnackbarType.Success)
}

@Composable
private fun FMSnackbarPreview(
    @StringRes messageRes: Int,
    type: FMSnackbarType
) {
    FMTheme {
        Surface {
            Box(
                modifier = Modifier.fillMaxWidth().padding(FMTheme.dimensions.spaceLarge),
                contentAlignment = Alignment.Center
            ) {
                FMSnackbar(message = stringResource(messageRes), type = type)
            }
        }
    }
}
