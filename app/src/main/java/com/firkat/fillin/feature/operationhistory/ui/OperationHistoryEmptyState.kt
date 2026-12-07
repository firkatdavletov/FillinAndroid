package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.operationhistory.domain.model.OperationHistoryEmptyReason
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTheme

@Composable
internal fun OperationHistoryEmptyState(
    reason: OperationHistoryEmptyReason?,
    selectedType: OperationType?,
    onCreateOperationClick: () -> Unit,
    canWrite: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val configuration = LocalConfiguration.current
    val width = configuration.screenWidthDp
    val compact = width <= 700 && configuration.screenHeightDp <= 680
    val minHeight = if (compact) 0.dp else (width * 0.26f).coerceIn(200f, 268f).dp
    val verticalPadding = if (compact) 12.dp else (width * 0.04f).coerceIn(24f, 40f).dp
    val titleSize = (width * 0.024f).coerceIn(20f, 26f)
    val colors = MaterialTheme.colorScheme
    val title = when (reason) {
        OperationHistoryEmptyReason.NoOperationsInPeriod -> R.string.operation_history_empty_period
        OperationHistoryEmptyReason.FilteredOut -> when (selectedType) {
            OperationType.Income -> R.string.operation_history_empty_income
            OperationType.Expense -> R.string.operation_history_empty_expense
            null -> R.string.operation_history_empty_filtered
        }
        OperationHistoryEmptyReason.NoHistory, null -> R.string.operation_history_empty
    }
    val hint = when (reason) {
        OperationHistoryEmptyReason.NoOperationsInPeriod -> R.string.operation_history_empty_period_hint
        OperationHistoryEmptyReason.FilteredOut -> R.string.operation_history_empty_filtered_hint
        OperationHistoryEmptyReason.NoHistory, null -> if (canWrite) {
            R.string.operation_history_empty_create_hint
        } else {
            R.string.operation_history_empty_read_only_hint
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant)
            .padding(horizontal = 20.dp, vertical = verticalPadding),
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 36.dp else 48.dp)
                .background(colors.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = FMIcons.Operations,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(if (compact) 24.dp else 28.dp)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(title),
                modifier = Modifier.semantics { heading() },
                style = FMTheme.typography.displayTitle.copy(
                    fontSize = titleSize.sp,
                    lineHeight = (titleSize * 1.16f).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(hint),
                modifier = Modifier.widthIn(max = 360.dp),
                style = FMTheme.typography.description,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (canWrite) {
            FMPrimaryButton(
                text = stringResource(R.string.notice),
                onClick = onCreateOperationClick,
                modifier = Modifier.testTag("history-create"),
                enabled = enabled,
                compact = true
            )
        }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyHistoryPreview() {
    EmptyHistoryPreviewContent()
}

@Preview(widthDp = 320, heightDp = 640, fontScale = 2f)
@Composable
private fun EmptyHistoryCompactLargeFontPreview() {
    EmptyHistoryPreviewContent()
}

@Preview(widthDp = 840, heightDp = 900)
@Composable
private fun EmptyHistoryWidePreview() {
    EmptyHistoryPreviewContent()
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ReadOnlyEmptyHistoryPreview() {
    EmptyHistoryPreviewContent(canWrite = false)
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun DisabledEmptyHistoryPreview() {
    EmptyHistoryPreviewContent(enabled = false)
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyHistoryPeriodPreview() {
    EmptyHistoryPreviewContent(reason = OperationHistoryEmptyReason.NoOperationsInPeriod)
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyHistoryIncomePreview() {
    EmptyHistoryPreviewContent(reason = OperationHistoryEmptyReason.FilteredOut, selectedType = OperationType.Income)
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyHistoryExpensePreview() {
    EmptyHistoryPreviewContent(reason = OperationHistoryEmptyReason.FilteredOut, selectedType = OperationType.Expense)
}

@Composable
private fun EmptyHistoryPreviewContent(
    reason: OperationHistoryEmptyReason = OperationHistoryEmptyReason.NoHistory,
    selectedType: OperationType? = null,
    canWrite: Boolean = true,
    enabled: Boolean = true
) {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        OperationHistoryEmptyState(
            reason = reason,
            selectedType = selectedType,
            onCreateOperationClick = {},
            canWrite = canWrite,
            enabled = enabled
        )
    }
}
