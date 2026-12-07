package com.firkat.fillin.feature.plannedoperations.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.firkat.fillin.feature.plannedexpenses.domain.model.PlannedExpense
import com.firkat.fillin.feature.plannedexpenses.domain.model.PlannedExpenseStatus
import com.firkat.fillin.feature.plannedincomes.domain.model.PlannedIncome
import com.firkat.fillin.feature.plannedincomes.domain.model.PlannedIncomeStatus
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperation
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningFrequency
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningRule
import com.firkat.fillin.feature.plannedoperations.domain.repository.PlannedOperationsException
import com.firkat.fillin.fmdesignsystem.FMTheme
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

private val previewDate = LocalDate.of(2026, 12, 5)
private val previewExpense = PlannedExpense(
    id = "mortgage",
    categoryId = "home",
    categoryName = "Жильё",
    plannedAmount = BigDecimal("40000"),
    paidAmount = BigDecimal("10000"),
    remainingAmount = BigDecimal("30000"),
    currency = "RUB",
    dueOn = previewDate.minusDays(1),
    overdue = true,
    status = PlannedExpenseStatus.Scheduled,
    version = 1,
    createdAt = Instant.EPOCH,
    modifiedAt = Instant.EPOCH,
    name = "Ипотека"
)
private val previewIncome = PlannedIncome(
    id = "salary",
    categoryId = "salary",
    categoryName = "Зарплата",
    plannedAmount = BigDecimal("32000"),
    currency = "RUB",
    dueOn = previewDate.plusDays(5),
    overdue = false,
    status = PlannedIncomeStatus.Scheduled,
    version = 1,
    createdAt = Instant.EPOCH,
    modifiedAt = Instant.EPOCH
)
private val upcoming = PlansContent.Ready(
    listOf(
        PlannedOperation.Income(
            previewIncome.copy(
                id = "bonus",
                name = "Премия",
                dueOn = previewDate.minusDays(2),
                receivedAmount = BigDecimal("5000"),
                remainingAmount = BigDecimal("27000")
            )
        ),
        PlannedOperation.Expense(previewExpense),
        PlannedOperation.Expense(
            previewExpense.copy(
                id = "internet",
                categoryName = "Связь",
                plannedAmount = BigDecimal("900"),
                paidAmount = BigDecimal.ZERO,
                remainingAmount = BigDecimal("900"),
                dueOn = previewDate,
                overdue = false,
                ruleId = "internet",
                name = "Домашний интернет"
            )
        ),
        PlannedOperation.Income(previewIncome)
    )
)
private val mortgage = PlanningRule(
    id = "mortgage",
    version = 1,
    type = PlannedOperationType.Expense,
    categoryId = "home",
    categoryName = "Жильё",
    iconCode = "",
    name = "Ипотека",
    amount = BigDecimal("40000"),
    currency = "RUB",
    frequency = PlanningFrequency.Monthly,
    startsOn = previewDate.minusDays(1)
)
private val recurring = PlansContent.Ready(
    listOf(
        mortgage.copy(
            id = "groceries",
            name = "Продукты на неделю",
            categoryName = "Продукты",
            amount = BigDecimal("2400"),
            frequency = PlanningFrequency.Weekly
        ),
        mortgage.copy(
            id = "salary",
            name = "Зарплата",
            categoryName = "Зарплата",
            type = PlannedOperationType.Income,
            amount = BigDecimal("32000"),
            frequency = PlanningFrequency.Biweekly,
            active = false
        ),
        mortgage
    )
)
private val previewState = MainPlansUiState(PlansPeriod(previewDate), upcoming = upcoming, recurring = recurring)

@Composable
private fun PlansPreview(
    state: MainPlansUiState,
    canWrite: Boolean = true
) {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        MainPlansScreen(state = state, canWrite = canWrite, onEvent = {}, onEditRule = {})
    }
}

@Preview(name = "Upcoming", locale = "ru", widthDp = 393, heightDp = 800)
@Preview(name = "Upcoming dark", locale = "ru", widthDp = 393, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Upcoming tablet", locale = "ru", widthDp = 840, heightDp = 800)
@Preview(name = "Upcoming large text", locale = "ru", widthDp = 320, heightDp = 800, fontScale = 1.5f)
@Composable
private fun UpcomingPlansPreview() = PlansPreview(previewState)

@Preview(name = "Recurring", locale = "ru", widthDp = 840, heightDp = 600)
@Preview(name = "Recurring dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecurringPlansPreview() = PlansPreview(previewState.copy(section = PlansSection.Recurring))

@Preview(name = "Read-only", locale = "ru", widthDp = 840, heightDp = 600)
@Preview(name = "Read-only dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ReadOnlyPlansPreview() = PlansPreview(previewState.copy(section = PlansSection.Recurring), canWrite = false)

@Preview(name = "Empty period", locale = "ru", widthDp = 393, heightDp = 600)
@Preview(name = "Empty period dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyPlansPreview() = PlansPreview(previewState.copy(upcoming = PlansContent.Ready(emptyList())))

@Preview(name = "No incomes", locale = "ru", widthDp = 393, heightDp = 600)
@Preview(name = "No incomes dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FilteredIncomePreview() = PlansPreview(
    previewState.copy(
        type = PlannedOperationType.Income,
        upcoming = PlansContent.Ready(listOf(PlannedOperation.Expense(previewExpense)))
    )
)

@Preview(name = "No expenses", locale = "ru", widthDp = 393, heightDp = 600)
@Preview(name = "No expenses dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FilteredExpensePreview() = PlansPreview(
    previewState.copy(
        type = PlannedOperationType.Expense,
        upcoming = PlansContent.Ready(listOf(PlannedOperation.Income(previewIncome)))
    )
)

@Preview(name = "No recurring rules", locale = "ru", widthDp = 393, heightDp = 600)
@Preview(name = "No recurring rules dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyRulesPreview() = PlansPreview(
    previewState.copy(section = PlansSection.Recurring, recurring = PlansContent.Ready(emptyList()))
)

@Preview(name = "Loading", locale = "ru", widthDp = 393, heightDp = 600)
@Preview(name = "Loading dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun LoadingPlansPreview() = PlansPreview(previewState.copy(upcoming = PlansContent.Loading))

@Preview(name = "Error", locale = "ru", widthDp = 393, heightDp = 600)
@Preview(name = "Error dark", locale = "ru", widthDp = 393, heightDp = 600, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun PlansErrorPreview() =
    PlansPreview(previewState.copy(upcoming = PlansContent.Error(PlannedOperationsException.Unknown)))
