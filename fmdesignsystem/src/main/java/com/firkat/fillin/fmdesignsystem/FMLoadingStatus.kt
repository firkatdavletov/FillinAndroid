package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

@Composable
fun FMLoadingStatus(
    label: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(FMTheme.dimensions.spaceSmall)
    ) {
        Text(
            text = label,
            style = FMTheme.typography.status,
            color = FMTheme.colors.accent
        )
        Text(
            text = description,
            style = FMTheme.typography.description,
            color = FMTheme.colors.textMuted
        )
    }
}
