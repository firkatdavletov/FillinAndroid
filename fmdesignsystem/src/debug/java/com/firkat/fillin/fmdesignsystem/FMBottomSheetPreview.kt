package com.firkat.fillin.fmdesignsystem

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Bottom sheet", widthDp = 375)
@Preview(name = "Bottom sheet at night", widthDp = 375, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Bottom sheet with large text", widthDp = 320, fontScale = 2f)
@Preview(name = "Wide bottom sheet", widthDp = 840)
@Composable
private fun FMBottomSheetPreview() {
    FMTheme {
        FMBottomSheet(onDismissRequest = {}) {
            FMPrimaryButton(
                text = stringResource(android.R.string.ok),
                onClick = {},
                modifier = Modifier.fillMaxWidth().padding(FMTheme.dimensions.spaceLarge)
            )
        }
    }
}
