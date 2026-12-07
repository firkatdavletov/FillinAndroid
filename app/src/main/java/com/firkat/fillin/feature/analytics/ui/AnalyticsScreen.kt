package com.firkat.fillin.feature.analytics.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.firkat.fillin.R
import com.firkat.fillin.fmdesignsystem.FMTheme

@Composable
internal fun AnalyticsScreen(
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + bottomContentPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.navigation_analytics),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Preview(name = "Analytics")
@Preview(name = "Analytics dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AnalyticsScreenPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface { AnalyticsScreen() }
    }
}
