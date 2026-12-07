package com.firkat.fillin.feature.plannedoperations.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.feature.budgetprofile.ui.LocalBudgetCurrency
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningFrequency
import com.firkat.fillin.feature.plannedoperations.ui.bottomsheets.PlanningRuleEditorBottomSheetHost
import com.firkat.fillin.feature.sync.ui.BudgetSyncViewModel
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.OperationTypeTabs
import com.firkat.fillin.ui.component.SaldomiButton
import com.firkat.fillin.ui.component.SaldomiTextButton
import com.firkat.fillin.ui.component.SaldomiTextField
import com.firkat.fillin.ui.navigation.LocalBottomSheetDismissController
import com.firkat.fillin.ui.theme.FillinTheme
import java.time.format.DateTimeFormatter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun PlanningRuleEditorRoute(
    type: PlannedOperationType,
    ruleId: String?,
    requestId: String,
    onClose: () -> Unit,
    asBottomSheet: Boolean = false,
    model: PlanningRuleEditorViewModel =
        koinViewModel(key = "rule-editor-$requestId", parameters = { parametersOf(type, ruleId) }),
    sync: BudgetSyncViewModel = koinViewModel()
) {
    val state by model.state.collectAsStateWithLifecycle()
    val context by sync.context.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    if (asBottomSheet) {
        val dismissController = LocalBottomSheetDismissController.current
        DisposableEffect(dismissController, model) {
            val canDismiss = { model.state.value.let { !it.saving && !it.dirty && it.window == null } }
            dismissController.canDismiss = canDismiss
            onDispose {
                if (dismissController.canDismiss === canDismiss) dismissController.canDismiss = { true }
            }
        }
    }
    BackHandler { model.back() }
    PlanningRuleEditorScreen(
        state, context.canWrite, ruleId != null, model::change, model::type, model::window, model::category,
        model::back, model::close, model::save, model::delete, model::categories, model::load,
        asBottomSheet = asBottomSheet
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanningRuleEditorScreen(
    state: RuleEditorState,
    canWrite: Boolean,
    isEditing: Boolean,
    onChange: ((RuleDraft) -> RuleDraft) -> Unit,
    onType: (PlannedOperationType) -> Unit,
    onWindow: (RuleWindow?) -> Unit,
    onCategory: (String) -> Unit,
    onBack: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onRetryCategories: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    asBottomSheet: Boolean = false
) {
    val enabled = canWrite && !state.saving && !state.loading
    val draft = state.draft
    val locale = if (asBottomSheet) plansLocale else androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val noInsets = WindowInsets(0, 0, 0, 0)
    val background = if (asBottomSheet) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.background
    }
    val fieldLabelStyle = if (asBottomSheet) {
        FMTheme.typography.description.copy(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        MaterialTheme.typography.titleMedium
    }
    val pickerColors = if (asBottomSheet) {
        CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.background)
    } else {
        CardDefaults.outlinedCardColors()
    }
    Scaffold(
        modifier = modifier
            .then(
                if (asBottomSheet) {
                    Modifier.fillMaxWidth().heightIn(max = 720.dp).fillMaxHeight(0.9f)
                } else {
                    Modifier.fillMaxSize()
                }
            )
            .testTag("planning-rule-editor"),
        containerColor = background,
        contentWindowInsets = if (asBottomSheet) noInsets else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isEditing) {
                                R.string.rule_edit_title
                            } else {
                                R.string.rule_create_title
                            }
                        ),
                        style = if (asBottomSheet) {
                            FMTheme.typography.displayTitle.copy(
                                fontSize = 24.sp,
                                lineHeight = 29.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            MaterialTheme.typography.titleLarge
                        }
                    )
                },
                navigationIcon = {
                    if (!asBottomSheet) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("planned-editor-close"),
                            enabled = !state.saving
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.navigation_back)
                            )
                        }
                    }
                },
                actions = {
                    if (asBottomSheet) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("planned-editor-close"),
                            enabled = !state.saving
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.plans_rule_close)
                            )
                        }
                    }
                },
                windowInsets = if (asBottomSheet) noInsets else TopAppBarDefaults.windowInsets,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(if (asBottomSheet) 16.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (asBottomSheet) 10.dp else 16.dp)
            ) {
                if (!isEditing) {
                    OperationTypeTabs(
                        type = when (draft.type) {
                            PlannedOperationType.Expense -> OperationType.Expense
                            PlannedOperationType.Income -> OperationType.Income
                        },
                        enabled = enabled,
                        onTypeClick = { type ->
                            onType(
                                when (type) {
                                    OperationType.Expense -> PlannedOperationType.Expense
                                    OperationType.Income -> PlannedOperationType.Income
                                }
                            )
                        }
                    )
                } else {
                    Text(
                        text = stringResource(
                            if (draft.type == PlannedOperationType.Expense) {
                                R.string.planned_operations_expense
                            } else {
                                R.string.planned_operations_income
                            }
                        ),
                        style = if (asBottomSheet) FMTheme.typography.button else MaterialTheme.typography.headlineSmall
                    )
                }
                if (state.loading) CircularProgressIndicator()
                SaldomiTextField(
                    draft.name,
                    { value ->
                        onChange { it.copy(name = value) }
                    },
                    placeholder = stringResource(R.string.rule_name),
                    label = stringResource(R.string.rule_name).takeIf { asBottomSheet },
                    enabled = enabled,
                    isError =
                        draft.name.length > 160,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule-name")
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.rule_category),
                        style = fieldLabelStyle
                    )
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onWindow(RuleWindow.Category)
                        },
                        enabled = enabled,
                        colors = pickerColors
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.categories.firstOrNull { it.id == draft.categoryId }?.name
                                    ?: state.original?.takeIf { it.categoryId == draft.categoryId }?.categoryName
                                    ?: stringResource(R.string.rule_select),
                                modifier = Modifier.weight(1f)
                            )
                            Text("›")
                        }
                    }
                }
                val amountLabel = stringResource(R.string.rule_amount, LocalBudgetCurrency.current.symbol)
                SaldomiTextField(
                    draft.amount,
                    { value ->
                        onChange { it.copy(amount = value) }
                    },
                    placeholder = amountLabel,
                    label = amountLabel.takeIf { asBottomSheet },
                    enabled = enabled,
                    isError =
                        draft.amount.isNotEmpty() && state.amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("planned-editor-amount")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.rule_frequency),
                        style = fieldLabelStyle
                    )
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onWindow(RuleWindow.Frequency) },
                        enabled = enabled,
                        colors = pickerColors
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(draft.frequency.editorTitleResource),
                                modifier = Modifier.weight(1f)
                            )
                            Text("›")
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.rule_date),
                        style = fieldLabelStyle
                    )
                    OutlinedCard(
                        onClick = { onWindow(RuleWindow.Date) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        colors = pickerColors
                    ) {
                        Text(
                            draft.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)),
                            Modifier.padding(16.dp)
                        )
                    }
                }
                if (state.original != null &&
                    draft.type == PlannedOperationType.Income
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = stringResource(R.string.income_active_label),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = draft.active,
                            onCheckedChange = { value -> onChange { it.copy(active = value) } },
                            enabled = enabled
                        )
                    }
                }
                if (state.error) {
                    Text(stringResource(R.string.rule_error), color = MaterialTheme.colorScheme.error)
                    if (state.original == null &&
                        !state.dirty
                    ) {
                        TextButton(
                            onClick = onRetry
                        ) {
                            Text(stringResource(R.string.planned_operations_retry))
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SaldomiButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (asBottomSheet) 48.dp else 56.dp)
                        .testTag("planned-editor-save"),
                    large = !asBottomSheet,
                    onClick = onSave,
                    enabled = canWrite && state.canSave
                ) {
                    if (state.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(stringResource(R.string.rule_save))
                    }
                }
                if (state.original != null) {
                    SaldomiTextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onWindow(RuleWindow.Delete)
                        },
                        enabled = enabled
                    ) {
                        Text(
                            text = stringResource(R.string.rule_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
    PlanningRuleEditorBottomSheetHost(
        window = state.window,
        type = draft.type,
        categoryId = draft.categoryId,
        categories = state.categories,
        categoriesLoading = state.categoriesLoading,
        categoriesError = state.categoriesError,
        frequency = draft.frequency,
        date = draft.date,
        accountingStart = state.accountingStart,
        originalDate = state.original?.let { state.initial.date },
        canEdit = enabled,
        canDiscard = !state.saving,
        canDelete = !state.saving && canWrite,
        onCategorySelected = onCategory,
        onRetryCategories = onRetryCategories,
        onFrequencySelected = { frequency -> onChange { it.copy(frequency = frequency) } },
        onDateSelected = { date -> onChange { it.copy(date = date) } },
        onDiscard = onDiscard,
        onDelete = onDelete,
        onDismiss = { onWindow(null) }
    )
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Preview(widthDp = 320, heightDp = 600, fontScale = 2f)
@Preview(widthDp = 840)
@Composable
private fun RuleEditorPreview() {
    FillinTheme {
        PlanningRuleEditorScreen(RuleEditorState(loading = false), true, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Composable
private fun EditorPreviewState(
    state: RuleEditorState
) {
    FillinTheme { PlanningRuleEditorScreen(state, true, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun IncomeRulePreview() {
    EditorPreviewState(
        RuleEditorState(
            draft = RuleDraft(
                type = PlannedOperationType.Income,
                name = "Зарплата",
                amount = "250000",
                frequency = PlanningFrequency.Monthly
            ),
            loading = false
        )
    )
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RuleSavingPreview() {
    EditorPreviewState(RuleEditorState(loading = false, saving = true))
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RuleErrorPreview() {
    EditorPreviewState(RuleEditorState(loading = false, error = true))
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RuleLoadingPreview() {
    EditorPreviewState(RuleEditorState())
}

internal val PlanningFrequency.editorTitleResource: Int get() = when (this) {
    PlanningFrequency.Once -> R.string.income_frequency_once
    PlanningFrequency.Weekly -> R.string.income_frequency_weekly
    PlanningFrequency.Biweekly -> R.string.income_frequency_biweekly
    PlanningFrequency.Monthly -> R.string.income_frequency_monthly
}
