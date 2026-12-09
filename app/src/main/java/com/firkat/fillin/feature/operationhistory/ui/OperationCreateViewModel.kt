package com.firkat.fillin.feature.operationhistory.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.categories.domain.model.CategoryKind
import com.firkat.fillin.feature.categories.domain.usecase.GetFrequentlyUsedCategories
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.feature.operationhistory.domain.repository.NewOperation
import com.firkat.fillin.feature.operationhistory.domain.repository.OperationHistoryStore
import com.firkat.fillin.feature.operationhistory.domain.usecase.OperationInputResult
import com.firkat.fillin.feature.operationhistory.domain.usecase.parseOperationInput
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OperationCreateViewModel(
    private val history: OperationHistoryStore,
    frequent: GetFrequentlyUsedCategories,
    private val clock: Clock = Clock.system(ZoneId.of("Asia/Almaty"))
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(OperationCreateState(OperationCreateUiState(occurredOn = LocalDate.now(clock))))
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch { history.context.collect { context -> _uiState.update { it.copy(offline = context) } } }
        viewModelScope.launch {
            uiState.map { it.createEditor?.type }.distinctUntilChanged().collectLatest { type ->
                if (type == null) return@collectLatest
                frequent(limit = OPERATION_RECORD_CATEGORY_LIMIT, kind = type.recordCategoryKind).collect { categories ->
                    updateCreator { if (this.type == type) copy(frequentlyUsed = categories) else this }
                }
            }
        }
    }

    fun onEvent(
        event: OperationCreateEvent
    ) {
        when (event) {
            OperationCreateEvent.CreateClosed -> _uiState.update {
                if (it.createEditor?.isSaving == true) it else it.copy(createEditor = null)
            }
            OperationCreateEvent.CreateSaveClicked -> create()
            OperationCreateEvent.CategoryPickerOpened -> updateCreator {
                if (isSaving) this else copy(isCategoryPickerOpen = true)
            }
            OperationCreateEvent.CategoryPickerClosed -> updateCreator { copy(isCategoryPickerOpen = false) }
            OperationCreateEvent.CreateInputFinished -> updateCreator {
                if (isSaving || input.isEmpty()) this else validateAmount()
            }
            is OperationCreateEvent.CreateInputChanged -> updateCreator {
                if (isSaving || !amountDraftPattern.matches(event.value)) {
                    this
                } else {
                    copy(input = event.value, inputError = null)
                }
            }
            is OperationCreateEvent.CreateTypeChanged -> updateCreator {
                if (isSaving || type == event.type) {
                    this
                } else {
                    copy(
                        type = event.type,
                        frequentlyUsed = emptyList(),
                        selectedCategoryId = null,
                        isCategoryPickerOpen = false
                    )
                }
            }
            is OperationCreateEvent.CreateCategoryClicked -> selectCategory(event.id)
            is OperationCreateEvent.CreateFeedbackShown -> updateCreator {
                if (feedbackSequence == event.sequence) copy(feedback = null) else this
            }
        }
    }

    private fun selectCategory(
        categoryId: String
    ) {
        val current = _uiState.value
        val editor = current.createEditor?.takeUnless { it.isSaving } ?: return
        if (current.offline.categories.none { it.id == categoryId && it.kind == editor.type.recordCategoryKind }) {
            createFeedback(OperationCreateFeedback.InvalidCategory)
            return
        }
        updateCreator { copy(selectedCategoryId = categoryId, isCategoryPickerOpen = false) }
    }

    private fun create() {
        val current = _uiState.value
        val editor = current.createEditor?.takeUnless { it.isSaving } ?: return
        val parsed = parseOperationInput(editor.input)
        if (parsed is OperationInputResult.Invalid) {
            updateCreator { copy(inputError = parsed.reason) }
            return
        }
        parsed as OperationInputResult.Valid
        if (!current.offline.initialSyncComplete || current.offline.syncError == "scope_changed") {
            createFeedback(OperationCreateFeedback.Unavailable)
            return
        }
        val category = current.offline.categories.firstOrNull {
            it.id == editor.selectedCategoryId && it.kind == editor.type.recordCategoryKind
        }
        if (category == null) {
            createFeedback(OperationCreateFeedback.InvalidCategory)
            return
        }
        val occurredOn = LocalDate.now(clock)
        if (current.offline.accountingStartedOn?.let { occurredOn < it } == true) {
            createFeedback(OperationCreateFeedback.Unavailable)
            return
        }
        updateCreator { copy(isSaving = true, isCategoryPickerOpen = false, inputError = null, feedback = null) }
        viewModelScope.launch {
            try {
                val result = history.create(
                    NewOperation(
                        editor.type,
                        category.id,
                        parsed.amount,
                        occurredOn,
                        null
                    )
                )
                _uiState.update { it.copy(createEditor = null, created = result) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                updateCreator {
                    copy(
                        isSaving = false,
                        feedback = OperationCreateFeedback.SaveFailed,
                        feedbackSequence = feedbackSequence + 1
                    )
                }
            }
        }
    }

    private fun createFeedback(
        feedback: OperationCreateFeedback
    ) {
        updateCreator { copy(feedback = feedback, feedbackSequence = feedbackSequence + 1) }
    }

    private fun OperationCreateUiState.validateAmount() = copy(
        inputError = (parseOperationInput(input) as? OperationInputResult.Invalid)?.reason
    )

    private fun updateCreator(
        update: OperationCreateUiState.() -> OperationCreateUiState
    ) {
        _uiState.update { it.copy(createEditor = it.createEditor?.update()) }
    }
}

internal val OperationType.recordCategoryKind: CategoryKind
    get() = if (this == OperationType.Expense) CategoryKind.Expense else CategoryKind.Income

private val amountDraftPattern = Regex("[0-9]*([.,][0-9]{0,2})?")
