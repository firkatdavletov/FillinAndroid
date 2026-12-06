package com.firkat.fillin.feature.operationhistory.ui.bottomsheets

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.operationhistory.ui.pickerMillisToDate
import com.firkat.fillin.feature.operationhistory.ui.toPickerMillis
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun OperationHistoryBottomSheetHost(
    showPeriodFilter: Boolean,
    dateFrom: LocalDate,
    dateTo: LocalDate,
    onPeriodSelected: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (showPeriodFilter) {
        OperationPeriodFilterBottomSheet(dateFrom, dateTo, onPeriodSelected, onDismiss, modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OperationPeriodFilterBottomSheet(
    dateFrom: LocalDate,
    dateTo: LocalDate,
    onPeriodSelected: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val picker = rememberDateRangePickerState(
        initialSelectedStartDateMillis = dateFrom.toPickerMillis(),
        initialSelectedEndDateMillis = dateTo.toPickerMillis()
    )
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        sheetMaxWidth = 500.dp,
        shape = RectangleShape,
        containerColor = colors.surfaceContainerLow,
        contentColor = colors.onSurface,
        dragHandle = null
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.operation_history_period_title),
                    modifier = Modifier.weight(1f),
                    style = FMTheme.typography.displayTitle.copy(fontSize = 24.sp, lineHeight = 28.sp)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.operation_history_close)
                    )
                }
            }
            DateRangePicker(
                state = picker,
                modifier = Modifier.heightIn(max = 440.dp),
                title = null,
                headline = {
                    val start = picker.selectedStartDateMillis?.let {
                        pickerMillisToDate(it).format(PERIOD_DATE_FORMAT)
                    }
                    val end = picker.selectedEndDateMillis?.let { pickerMillisToDate(it).format(PERIOD_DATE_FORMAT) }
                    Text(
                        text = stringResource(
                            R.string.operation_history_period,
                            start ?: stringResource(R.string.operation_history_period_start),
                            end ?: stringResource(R.string.operation_history_period_end)
                        ),
                        modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 12.dp),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = DatePickerDefaults.colors(
                    containerColor = colors.surfaceContainerLow,
                    dayInSelectionRangeContainerColor = colors.secondaryContainer,
                    dayInSelectionRangeContentColor = colors.onSurface
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).heightIn(min = FMTheme.dimensions.actionMinHeight),
                    shape = RectangleShape
                ) {
                    Text(stringResource(R.string.operation_history_refund_cancel), color = colors.onSurface)
                }
                FMPrimaryButton(
                    text = stringResource(R.string.operation_history_apply),
                    enabled = picker.selectedStartDateMillis != null && picker.selectedEndDateMillis != null,
                    onClick = {
                        val from = picker.selectedStartDateMillis ?: return@FMPrimaryButton
                        val to = picker.selectedEndDateMillis ?: return@FMPrimaryButton
                        onPeriodSelected(pickerMillisToDate(from), pickerMillisToDate(to))
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private val PERIOD_DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@Preview(name = "Period")
@Preview(name = "Period dark", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Period compact", widthDp = 320, heightDp = 600, fontScale = 2f)
@Preview(name = "Period wide", widthDp = 840)
@Composable
private fun PeriodFilterSheetPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        OperationPeriodFilterBottomSheet(
            dateFrom = LocalDate.of(2026, 11, 1),
            dateTo = LocalDate.of(2026, 11, 30),
            onPeriodSelected = { _, _ -> },
            onDismiss = {}
        )
    }
}
