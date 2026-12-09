package com.firkat.fillin.feature.operationhistory.ui

import com.firkat.fillin.feature.categories.domain.model.Category
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult
import com.firkat.fillin.feature.operationhistory.domain.repository.OfflineHistoryContext
import com.firkat.fillin.feature.operationhistory.domain.usecase.OperationInputError
import com.firkat.fillin.feature.operationhistory.domain.usecase.OperationInputResult
import com.firkat.fillin.feature.operationhistory.domain.usecase.parseOperationInput
import java.time.LocalDate

internal const val OPERATION_RECORD_CATEGORY_LIMIT = 7

data class OperationCreateUiState(
    val type: OperationType = OperationType.Expense,
    val input: String = "",
    val occurredOn: LocalDate,
    val isSaving: Boolean = false,
    val frequentlyUsed: List<Category> = emptyList(),
    val selectedCategoryId: String? = null,
    val isCategoryPickerOpen: Boolean = false,
    val inputError: OperationInputError? = null,
    val feedback: OperationCreateFeedback? = null,
    val feedbackSequence: Long = 0
) {
    val hasValidAmount: Boolean get() = parseOperationInput(input) is OperationInputResult.Valid
}

enum class OperationCreateFeedback { InvalidCategory, Unavailable, SaveFailed }

data class OperationCreateState(
    val createEditor: OperationCreateUiState?,
    val offline: OfflineHistoryContext = OfflineHistoryContext(),
    val created: CreateOperationResult? = null
)

sealed interface OperationCreateEvent {
    data object CreateClosed : OperationCreateEvent

    data object CreateSaveClicked : OperationCreateEvent

    data object CreateInputFinished : OperationCreateEvent

    data object CategoryPickerOpened : OperationCreateEvent

    data object CategoryPickerClosed : OperationCreateEvent

    data class CreateTypeChanged(val type: OperationType) : OperationCreateEvent

    data class CreateInputChanged(val value: String) : OperationCreateEvent

    data class CreateCategoryClicked(val id: String) : OperationCreateEvent

    data class CreateFeedbackShown(val sequence: Long) : OperationCreateEvent
}
