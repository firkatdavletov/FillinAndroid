package com.firkat.fillin.fmdesignsystem

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Loading", widthDp = 360, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMLoadingStatusPreview() {
    FMTheme {
        Surface {
            FMLoadingStatus(
                label = stringResource(R.string.fm_preview_loading),
                description = stringResource(R.string.fm_preview_loading_short),
                modifier = Modifier.padding(FMTheme.dimensions.spaceLarge)
            )
        }
    }
}

@Preview(name = "Loading with long text at 200%", widthDp = 320, fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Loading with long text on a wide screen", widthDp = 840, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMLoadingStatusLargeTextPreview() {
    FMTheme {
        Surface {
            FMLoadingStatus(
                label = stringResource(R.string.fm_preview_loading),
                description = stringResource(R.string.fm_preview_loading_description),
                modifier = Modifier.padding(FMTheme.dimensions.spaceLarge)
            )
        }
    }
}

@Preview(name = "Typography compact", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Typography wide", widthDp = 840, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMTypographyPreview() {
    FMTheme {
        Surface {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val titleStyle = FMTheme.typography.displayTitle(maxWidth)
                Column(
                    modifier = Modifier.padding(FMTheme.dimensions.spaceLarge),
                    verticalArrangement = Arrangement.spacedBy(FMTheme.dimensions.spaceSmall)
                ) {
                    Text(
                        text = stringResource(R.string.fm_preview_brand),
                        style = FMTheme.typography.brand,
                        color = FMTheme.colors.accent
                    )
                    Text(text = stringResource(R.string.fm_preview_title), style = titleStyle)
                    Text(
                        text = stringResource(R.string.fm_preview_subtitle),
                        style = FMTheme.typography.subtitle,
                        color = FMTheme.colors.textMuted
                    )
                }
            }
        }
    }
}

@Preview(name = "Interface icons", widthDp = 320, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FMIconsPreview() {
    FMTheme {
        Surface {
            val dimensions = FMTheme.dimensions
            val icons = listOf(
                FMIcons.Home,
                FMIcons.Wallet,
                FMIcons.Operations,
                FMIcons.Plans,
                FMIcons.Forecast,
                FMIcons.History,
                FMIcons.Add,
                FMIcons.Income,
                FMIcons.Expense,
                FMIcons.Categories,
                FMIcons.Profile,
                FMIcons.Settings
            )
            Column(
                modifier = Modifier.padding(dimensions.spaceLarge),
                verticalArrangement = Arrangement.spacedBy(dimensions.spaceMedium)
            ) {
                for (row in icons.chunked(4)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(dimensions.spaceMedium)) {
                        for (icon in row) {
                            Image(
                                painter = icon,
                                contentDescription = null,
                                modifier = Modifier.size(dimensions.iconSize)
                            )
                        }
                    }
                }
            }
        }
    }
}
