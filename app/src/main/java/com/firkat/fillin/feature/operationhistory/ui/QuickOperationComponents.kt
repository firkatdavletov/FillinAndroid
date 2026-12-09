package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.budgetprofile.ui.LocalBudgetCurrency
import com.firkat.fillin.feature.categories.domain.model.Category
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.CategoryIconImage
import com.firkat.fillin.ui.icon.FillinIcons

@Composable
internal fun OperationRecordHeader(
    closeEnabled: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.operation_record_title),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = FMTheme.typography.displayTitle.copy(fontSize = 29.sp, lineHeight = 32.sp)
        )
        IconButton(
            onClick = onClose,
            enabled = closeEnabled,
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
        ) {
            Icon(FillinIcons.Close, contentDescription = stringResource(R.string.operation_record_close))
        }
    }
}

@Composable
internal fun OperationRecordTypeTabs(
    type: OperationType,
    enabled: Boolean,
    onTypeClick: (OperationType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    SecondaryScrollableTabRow(
        selectedTabIndex = type.ordinal,
        modifier = modifier.fillMaxWidth(),
        edgePadding = 0.dp,
        minTabWidth = 0.dp,
        containerColor = colors.background,
        indicator = {
            TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(type.ordinal, matchContentSize = false),
                height = 2.dp,
                color = colors.secondary
            )
        },
        divider = { HorizontalDivider(color = colors.outlineVariant) }
    ) {
        OperationType.entries.forEach { item ->
            Tab(
                selected = item == type,
                enabled = enabled,
                onClick = { onTypeClick(item) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("operation-create-type-${item.apiValue}"),
                selectedContentColor = colors.secondary,
                unselectedContentColor = colors.onSurfaceVariant
            ) {
                Text(
                    text = stringResource(
                        when (item) {
                            OperationType.Expense -> R.string.planned_operations_expenses
                            OperationType.Income -> R.string.planned_operations_incomes
                        }
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = FMTheme.typography.button
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OperationAmountInput(
    value: String,
    enabled: Boolean,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    onInputFinished: () -> Unit,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier
) {
    val label = stringResource(R.string.operation_create_amount)
    val errorText = stringResource(R.string.operation_record_invalid_amount)
    val colors = MaterialTheme.colorScheme
    val style = FMTheme.typography.subtitle.copy(
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.04).em,
        fontWeight = FontWeight.Medium
    )
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceContainerLow,
        unfocusedContainerColor = colors.surfaceContainerLow,
        errorContainerColor = colors.surfaceContainerLow,
        disabledContainerColor = colors.surfaceContainerLow,
        focusedBorderColor = colors.secondary,
        unfocusedBorderColor = colors.outline
    )
    val interactions = remember { MutableInteractionSource() }
    val focusManager = LocalFocusManager.current
    var wasFocused by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = FMTheme.typography.button)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = inputModifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .onFocusChanged { focus ->
                    val lostFocus = wasFocused && !focus.isFocused
                    wasFocused = focus.isFocused
                    if (lostFocus) onInputFinished()
                }
                .semantics {
                    contentDescription = label
                    if (isError) error(errorText)
                },
            enabled = enabled,
            singleLine = true,
            textStyle = style.copy(color = colors.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            interactionSource = interactions,
            cursorBrush = SolidColor(if (isError) colors.error else colors.secondary),
            decorationBox = { field ->
                OutlinedTextFieldDefaults.DecorationBox(
                    value = value,
                    innerTextField = field,
                    enabled = enabled,
                    singleLine = true,
                    isError = isError,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = interactions,
                    colors = fieldColors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    placeholder = {
                        Text(stringResource(R.string.operation_record_zero), style = style, color = colors.onSurfaceVariant)
                    },
                    suffix = {
                        Text(
                            text = LocalBudgetCurrency.current.symbol,
                            modifier = Modifier.padding(start = 8.dp),
                            style = FMTheme.typography.subtitle.copy(fontSize = 24.sp, lineHeight = 28.sp),
                            color = colors.onSurfaceVariant
                        )
                    },
                    container = {
                        OutlinedTextFieldDefaults.Container(
                            enabled = enabled,
                            isError = isError,
                            interactionSource = interactions,
                            colors = fieldColors,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                )
            }
        )
        if (isError) {
            Text(
                text = errorText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
                color = colors.error
            )
        }
    }
}

@Composable
internal fun OperationCategoryTile(
    category: Category?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val label = category?.name ?: stringResource(R.string.operation_create_all)
    val description = stringResource(R.string.operation_create_more_categories_description)
    val borderColor = if (selected) colors.secondary else colors.outlineVariant
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 78.dp)
                .semantics {
                    if (category == null) contentDescription = description else this.selected = selected
                }
                .then(if (category == null) Modifier.dashedOutline(colors.outline) else Modifier),
            shape = MaterialTheme.shapes.small,
            border = if (category == null) null else BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = when {
                    selected -> colors.secondaryContainer
                    category == null -> Color.Transparent
                    else -> colors.surfaceContainerLow
                },
                contentColor = when {
                    selected -> colors.secondary
                    category == null -> colors.onSurfaceVariant
                    else -> colors.onSurface
                },
                disabledContainerColor = if (category == null) Color.Transparent else colors.surfaceContainerLow
            ),
            contentPadding = PaddingValues(horizontal = 3.dp, vertical = 9.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (category == null) {
                    Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        Icon(FMIcons.Categories, contentDescription = null, modifier = Modifier.size(24.dp))
                    }
                } else {
                    CategoryIconImage(category.icon.code, category.name, Modifier.size(30.dp))
                }
                BasicText(
                    text = label,
                    modifier = Modifier.fillMaxWidth(),
                    style = FMTheme.typography.description.copy(
                        color = LocalContentColor.current,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = recordCategoryLabelAutoSize
                )
            }
        }
        if (selected) {
            Icon(
                painter = FMIcons.Check,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(13.dp)
            )
        }
    }
}

private val recordCategoryLabelAutoSize = TextAutoSize.StepBased(
    minFontSize = 11.sp,
    maxFontSize = 13.sp,
    stepSize = 0.5.sp
)

private fun Modifier.dashedOutline(color: Color): Modifier = drawBehind {
    val stroke = 1.dp.toPx()
    drawRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
    )
}

@Preview(widthDp = 320, fontScale = 2f)
@Preview(widthDp = 580, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordHeaderPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationRecordHeader(true, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordHeaderDisabledPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationRecordHeader(false, {}) }
}

@Preview(widthDp = 320, fontScale = 2f)
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordExpenseTabPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationRecordTypeTabs(OperationType.Expense, true, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordIncomeTabPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationRecordTypeTabs(OperationType.Income, true, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordTabsDisabledPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationRecordTypeTabs(OperationType.Expense, false, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordAmountEmptyPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationAmountInput("", true, false, {}, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Preview(widthDp = 320, fontScale = 2f)
@Composable
private fun RecordAmountFilledPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationAmountInput("1250,50", true, false, {}, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordAmountErrorPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationAmountInput("0", true, true, {}, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordAmountDisabledPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationAmountInput("1250,50", false, false, {}, {}) }
}

@Preview(widthDp = 90)
@Preview(widthDp = 90, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordCategoryPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        OperationCategoryTile(previewOperationCategories().first(), false, true, {})
    }
}

@Preview(widthDp = 96)
@Preview(widthDp = 96, uiMode = UI_MODE_NIGHT_YES)
@Preview(widthDp = 120, fontScale = 2f)
@Composable
private fun RecordSelectedCategoryPreview() {
    val category = previewOperationCategories().first().copy(name = "Обслуживание автомобиля")
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationCategoryTile(category, true, true, {}) }
}

@Preview(widthDp = 90)
@Preview(widthDp = 90, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordCategoryDisabledPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        OperationCategoryTile(previewOperationCategories().first(), false, false, {})
    }
}

@Preview(widthDp = 90)
@Preview(widthDp = 90, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordSelectedCategoryDisabledPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        OperationCategoryTile(previewOperationCategories().first(), true, false, {})
    }
}

@Preview(widthDp = 90)
@Preview(widthDp = 90, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordAllCategoriesPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationCategoryTile(null, false, true, {}) }
}

@Preview(widthDp = 90)
@Preview(widthDp = 90, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordAllCategoriesDisabledPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { OperationCategoryTile(null, false, false, {}) }
}
