package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.firkat.fillin.R
import com.firkat.fillin.feature.categories.domain.model.Category
import com.firkat.fillin.feature.categories.ui.CategoryItem
import com.firkat.fillin.fmdesignsystem.FMBottomSheet
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OperationRecordCategoryPicker(
    categories: List<Category>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateCategory: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    FMBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        properties = ModalBottomSheetProperties(),
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.operation_record_all_categories),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 8.dp)
                .semantics { heading() }
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp).testTag("operation-create-category-picker"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            if (categories.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.rule_no_categories),
                        modifier = Modifier.padding(8.dp),
                        color = colors.onSurfaceVariant
                    )
                }
            }
            items(categories, key = { it.id }) { category ->
                val isSelected = category.id == selectedId
                CategoryItem(
                    category = category,
                    onClick = { onSelect(category.id) },
                    modifier = Modifier
                        .then(if (isSelected) Modifier.background(colors.secondaryContainer) else Modifier)
                        .testTag("operation-create-category-${category.id}")
                        .semantics { selected = isSelected }
                        .padding(horizontal = 8.dp),
                    maxNameLines = 1
                )
                HorizontalDivider(color = colors.outlineVariant)
            }
        }
        if (onCreateCategory != null) {
            TextButton(
                onClick = onCreateCategory,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .testTag("operation-create-add-category")
            ) {
                Icon(FMIcons.Add, contentDescription = null)
                Text(
                    text = stringResource(R.string.operation_create_add_category),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Preview(name = "Category picker")
@Preview(name = "Category picker dark", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Category picker large text", widthDp = 320, fontScale = 2f)
@Composable
private fun RecordCategoryPickerPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        val categories = previewOperationCategories()
        OperationRecordCategoryPicker(
            categories = categories + categories.first().copy(id = "long", name = "Обслуживание семейного автомобиля"),
            selectedId = categories.first().id,
            onSelect = {},
            onDismiss = {},
            onCreateCategory = {}
        )
    }
}

@Preview(name = "Empty category picker")
@Preview(name = "Empty category picker dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyRecordCategoryPickerPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        OperationRecordCategoryPicker(emptyList(), null, {}, {})
    }
}
