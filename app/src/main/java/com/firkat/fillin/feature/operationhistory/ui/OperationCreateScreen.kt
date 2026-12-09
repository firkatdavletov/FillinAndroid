package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.feature.categories.domain.model.Category
import com.firkat.fillin.feature.categories.domain.model.CategoryIcon
import com.firkat.fillin.feature.categories.domain.model.CategoryKind
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult
import com.firkat.fillin.feature.operationhistory.domain.repository.OfflineHistoryContext
import com.firkat.fillin.feature.sync.ui.BudgetSyncViewModel
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.SaldomiSnackbarHost
import com.firkat.fillin.ui.component.SnackbarType
import com.firkat.fillin.ui.component.showSaldomiSnackbar
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun OperationCreateRoute(
    onBack: () -> Unit,
    onCreateCategory: (CategoryKind) -> Unit,
    readOnly: Boolean,
    onCreated: (CreateOperationResult) -> Unit,
    viewModel: OperationCreateViewModel = koinViewModel(),
    syncViewModel: BudgetSyncViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sync by syncViewModel.context.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val lastEditor = remember { mutableStateOf(state.createEditor) }
    SideEffect {
        // Keep the form visible until NavDisplay finishes the exit transition.
        state.createEditor?.let { lastEditor.value = it }
    }
    LaunchedEffect(state.createEditor == null) {
        if (state.createEditor == null) {
            keyboard?.hide()
            state.created?.let(onCreated) ?: onBack()
        }
    }
    OperationCreateScreen(
        editor = state.createEditor ?: lastEditor.value,
        context = state.offline,
        onEvent = viewModel::onEvent,
        canWrite = sync.canWrite && !readOnly && state.createEditor != null,
        onCreateCategory = { kind ->
            if (!readOnly && syncViewModel.context.value.canWrite) onCreateCategory(kind)
        }
    )
}

@Composable
internal fun OperationCreateScreen(
    editor: OperationCreateUiState?,
    context: OfflineHistoryContext,
    onEvent: (OperationCreateEvent) -> Unit,
    modifier: Modifier = Modifier,
    canWrite: Boolean = true,
    onCreateCategory: ((CategoryKind) -> Unit)? = null
) {
    val onClose = { onEvent(OperationCreateEvent.CreateClosed) }
    BackHandler(enabled = editor != null && !editor.isCategoryPickerOpen, onBack = onClose)
    val snackbar = remember { SnackbarHostState() }
    Scaffold(
        modifier = modifier.fillMaxSize().imePadding().testTag("operation_create_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SaldomiSnackbarHost(hostState = snackbar) }
    ) { padding ->
        if (editor != null) {
            OperationCreateForm(
                editor = editor,
                categories = context.categories.filter { it.kind == editor.type.recordCategoryKind },
                canWrite = canWrite,
                onClose = onClose,
                onEvent = onEvent,
                snackbar = snackbar,
                onCreateCategory = onCreateCategory,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )
        }
    }
}

@Composable
private fun OperationCreateForm(
    editor: OperationCreateUiState,
    categories: List<Category>,
    canWrite: Boolean,
    onClose: () -> Unit,
    onEvent: (OperationCreateEvent) -> Unit,
    snackbar: SnackbarHostState,
    onCreateCategory: ((CategoryKind) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val enabled = canWrite && !editor.isSaving
    val categoriesById = categories.associateBy { it.id }
    val rankedCategories = editor.frequentlyUsed.asSequence().mapNotNull { categoriesById[it.id] }
    val quickCategories = (rankedCategories + categories)
        .distinctBy { it.id }
        .take(OPERATION_RECORD_CATEGORY_LIMIT)
        .toList()
    val selectedCategory = editor.selectedCategoryId?.let(categoriesById::get)
    val grid = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val window = LocalWindowInfo.current
    val preview = LocalInspectionMode.current
    var shouldFocus by rememberSaveable { mutableStateOf(true) }
    val message = editor.feedback?.let {
        stringResource(
            when (it) {
                OperationCreateFeedback.InvalidCategory -> R.string.operation_create_invalid_category
                OperationCreateFeedback.Unavailable -> R.string.operation_create_unavailable
                OperationCreateFeedback.SaveFailed -> R.string.operation_create_save_failed
            }
        )
    }

    LaunchedEffect(lifecycle, shouldFocus, enabled, editor.isCategoryPickerOpen) {
        if (shouldFocus && enabled && !preview && !editor.isCategoryPickerOpen) {
            // NavDisplay resumes the destination after the opening transition.
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            snapshotFlow {
                window.isWindowFocused && grid.layoutInfo.visibleItemsInfo.any { it.key == AMOUNT_ITEM_KEY }
            }.first { it }
            shouldFocus = false
            focus.requestFocus()
            keyboard?.show()
        }
    }
    LaunchedEffect(editor.feedbackSequence) {
        if (message != null) {
            onEvent(OperationCreateEvent.CreateFeedbackShown(editor.feedbackSequence))
            snackbar.showSaldomiSnackbar(message, type = SnackbarType.Error)
        }
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.widthIn(max = 580.dp).fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            val columns = if (fontScale > 1.3f || maxWidth < 300.dp) 2 else 4
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = grid,
                modifier = Modifier.fillMaxSize().testTag("operation-create-category-list"),
                contentPadding = PaddingValues(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OperationRecordHeader(!editor.isSaving, onClose)
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OperationRecordTypeTabs(
                        type = editor.type,
                        enabled = enabled,
                        onTypeClick = { onEvent(OperationCreateEvent.CreateTypeChanged(it)) }
                    )
                }
                item(key = AMOUNT_ITEM_KEY, span = { GridItemSpan(maxLineSpan) }) {
                    OperationAmountInput(
                        value = editor.input,
                        enabled = enabled,
                        isError = editor.inputError != null,
                        onValueChange = { onEvent(OperationCreateEvent.CreateInputChanged(it)) },
                        onInputFinished = { onEvent(OperationCreateEvent.CreateInputFinished) },
                        inputModifier = Modifier.focusRequester(focus).testTag("operation-create-input"),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.rule_category),
                        modifier = Modifier.padding(top = 10.dp).semantics { heading() },
                        style = FMTheme.typography.button
                    )
                }
                items(quickCategories, key = { "quick-category-${it.id}" }) { category ->
                    OperationCategoryTile(
                        category = category,
                        selected = category.id == editor.selectedCategoryId,
                        enabled = enabled,
                        onClick = {
                            focusManager.clearFocus()
                            onEvent(OperationCreateEvent.CreateCategoryClicked(category.id))
                        },
                        modifier = Modifier.testTag("operation-create-quick-category-${category.id}")
                    )
                }
                item(key = "all-categories") {
                    OperationCategoryTile(
                        category = null,
                        selected = false,
                        enabled = enabled,
                        onClick = {
                            shouldFocus = false
                            focusManager.clearFocus()
                            onEvent(OperationCreateEvent.CategoryPickerOpened)
                            keyboard?.hide()
                        },
                        modifier = Modifier.testTag("operation-create-all-categories")
                    )
                }
                if (categories.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.rule_no_categories),
                            modifier = Modifier.testTag("operation-create-no-categories"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (selectedCategory != null && quickCategories.none { it.id == selectedCategory.id }) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.operation_record_selected_category, selectedCategory.name),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                item(key = "save", span = { GridItemSpan(maxLineSpan) }) {
                    val colors = MaterialTheme.colorScheme
                    Button(
                        onClick = { onEvent(OperationCreateEvent.CreateSaveClicked) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .heightIn(min = 50.dp)
                            .testTag("operation-create-save"),
                        enabled = enabled && editor.hasValidAmount && selectedCategory != null,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = colors.surfaceContainer,
                            disabledContentColor = colors.onSurfaceVariant
                        )
                    ) {
                        Text(stringResource(R.string.operation_create_save), style = FMTheme.typography.button)
                    }
                }
            }
        }
    }

    if (editor.isCategoryPickerOpen && enabled) {
        OperationRecordCategoryPicker(
            categories = categories,
            selectedId = editor.selectedCategoryId,
            onSelect = { onEvent(OperationCreateEvent.CreateCategoryClicked(it)) },
            onDismiss = { onEvent(OperationCreateEvent.CategoryPickerClosed) },
            onCreateCategory = onCreateCategory?.let {
                {
                    onEvent(OperationCreateEvent.CategoryPickerClosed)
                    it(editor.type.recordCategoryKind)
                }
            }
        )
    }
}

private const val AMOUNT_ITEM_KEY = "amount"

@Preview(name = "Expense", widthDp = 393, heightDp = 850)
@Composable
private fun OperationCreateScreenPreview() {
    FMTheme(darkTheme = false) {
        val categories = recordPreviewCategories.filter { it.kind == CategoryKind.Expense }
        OperationCreateScreen(
            OperationCreateUiState(
                input = "1250,50",
                occurredOn = LocalDate.of(2026, 12, 8),
                frequentlyUsed = categories.take(3),
                selectedCategoryId = categories.first().id
            ),
            OfflineHistoryContext(categories = categories),
            {}
        )
    }
}

@Preview(name = "Income, large text", widthDp = 320, heightDp = 600, fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun OperationCreateCompactPreview() {
    FMTheme(darkTheme = true) {
        OperationCreateScreen(
            OperationCreateUiState(
                type = OperationType.Income,
                occurredOn = LocalDate.of(2026, 12, 8),
                frequentlyUsed = recordPreviewCategories.filter { it.kind == CategoryKind.Income }
            ),
            OfflineHistoryContext(categories = recordPreviewCategories),
            {}
        )
    }
}

@Preview(name = "Empty categories", widthDp = 393, heightDp = 850)
@Composable
private fun OperationCreateEmptyPreview() {
    FMTheme(darkTheme = false) {
        OperationCreateScreen(OperationCreateUiState(occurredOn = LocalDate.of(2026, 12, 8)), OfflineHistoryContext(), {})
    }
}

private val recordPreviewCategories = previewOperationCategories() + listOf(
    Category("cafe", "Кафе", CategoryKind.Expense, CategoryIcon("OTHER")),
    Category("subscription", "Подписки", CategoryKind.Expense, CategoryIcon("OTHER")),
    Category("clothes", "Одежда", CategoryKind.Expense, CategoryIcon("OTHER")),
    Category("car", "Обслуживание автомобиля", CategoryKind.Expense, CategoryIcon("TRANSPORT"))
)
