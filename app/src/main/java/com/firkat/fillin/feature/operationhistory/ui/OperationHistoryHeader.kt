package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.datePeriodLabel
import java.time.LocalDate

@Composable
internal fun OperationHistoryHeader(
    dateFrom: LocalDate,
    dateTo: LocalDate,
    isCustomPeriod: Boolean,
    wide: Boolean,
    onPeriodClick: () -> Unit,
    onPeriodReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        maxItemsInEachRow = if (wide) 2 else 1,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(15.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.operation_history_title),
            color = MaterialTheme.colorScheme.onBackground,
            style = FMTheme.typography.displayTitle.copy(
                fontSize = if (wide) 48.sp else 36.sp,
                lineHeight = if (wide) 51.sp else 38.sp,
                letterSpacing = (-0.055).em
            ),
            modifier = Modifier.semantics { heading() }
        )
        val colors = MaterialTheme.colorScheme
        Surface(
            color = colors.surfaceContainerLow,
            shape = RectangleShape,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("history-period-filter")
                        .selectable(isCustomPeriod, role = Role.Button, onClick = onPeriodClick)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(FMIcons.Plans, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = datePeriodLabel(dateFrom, dateTo, !isCustomPeriod),
                        modifier = Modifier.weight(1f, fill = false),
                        style = FMTheme.typography.button.copy(fontSize = 14.sp)
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_drop_down),
                        contentDescription = stringResource(R.string.date_period_chip_choose_period),
                        modifier = Modifier.size(18.dp).testTag("date-period-dropdown")
                    )
                }
                if (isCustomPeriod) {
                    IconButton(onClick = onPeriodReset, modifier = Modifier.testTag("date-period-reset")) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.date_period_chip_reset)
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Default period", widthDp = 400)
@Preview(name = "Default period, dark", widthDp = 400, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun DefaultHistoryHeaderPreview() {
    HistoryHeaderPreview(isCustomPeriod = false, wide = false)
}

@Preview(name = "Custom period, large font", widthDp = 320, fontScale = 2f)
@Preview(name = "Custom period, wide", widthDp = 840)
@Preview(name = "Custom period, dark", widthDp = 840, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun CustomHistoryHeaderPreview() {
    HistoryHeaderPreview(isCustomPeriod = true, wide = true)
}

@Composable
private fun HistoryHeaderPreview(isCustomPeriod: Boolean, wide: Boolean) {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface {
            OperationHistoryHeader(
                dateFrom = LocalDate.of(2026, 12, 1),
                dateTo = LocalDate.of(if (isCustomPeriod) 2027 else 2026, 12, 31),
                isCustomPeriod = isCustomPeriod,
                wide = wide,
                onPeriodClick = {},
                onPeriodReset = {}
            )
        }
    }
}
