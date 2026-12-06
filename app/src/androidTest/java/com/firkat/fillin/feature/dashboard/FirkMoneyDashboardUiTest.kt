package com.firkat.fillin.feature.dashboard

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.firkat.fillin.feature.dashboard.domain.calculation.CalculateDashboard
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardCalculationInput
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardExpectedIncome
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardOperation
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardOperationKind
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardPayment
import com.firkat.fillin.feature.dashboard.domain.model.DashboardStatus
import com.firkat.fillin.feature.dashboard.ui.DashboardUiState
import com.firkat.fillin.feature.dashboard.ui.FirkMoneyDashboardScreen
import com.firkat.fillin.feature.dashboard.ui.dashboardShortDate
import com.firkat.fillin.feature.dashboard.widgets.balanceforecast.ui.forecastDate
import com.firkat.fillin.feature.plannedincomes.domain.model.PlannedIncome
import com.firkat.fillin.feature.plannedincomes.domain.model.PlannedIncomeStatus
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.format.formatMoney
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FirkMoneyDashboardUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun compactDashboardShowsTheBudgetDataInOneColumn() {
        show(widthDp = 390)

        val daily = compose.onNodeWithTag("dashboard-widget-daily-limit").getUnclippedBoundsInRoot()
        val balance = compose.onNodeWithTag("dashboard-widget-total-balance").getUnclippedBoundsInRoot()
        assertEquals(daily.left, balance.left)
        assertTrue(balance.top > daily.bottom)

        val limit = requireNotNull(dashboard.dailyLimit)
        val projection = dashboard.balanceForecast
        val start = forecastDate(today, "d MMM yyyy")
        val end = forecastDate(projection.endDate, "d MMM yyyy")
        val labels = listOf(
            "27 ноября 2026", "Осталось на сегодня", dollars(limit.remainingToday.amount),
            dollars(limit.dailyTarget.amount), dollars("750.50".toBigDecimal()), dollars("86100.25".toBigDecimal()),
            "Ближайшие платежи", "Интернет", "Завтра", dollars("36.70".toBigDecimal()),
            "Ожидаемый доход · ${income.dueOn.format(dashboardShortDate)}",
            "Гонорар", "+${dollars(income.remainingAmount)}", "$start — $end · 60 дней",
            "Дефицит не ожидается", "По дневному лимиту", "Текущий темп"
        )
        labels.forEach { label ->
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        val limitEnding = requireNotNull(projection.byLimit.endingBalance)
        val paceEnding = requireNotNull(projection.currentPace?.endingBalance)
        val summary = "Остаток на ${projection.endDate.format(dashboardShortDate)} " +
            "по дневному лимиту ${dollars(limitEnding.amount)}, " +
            "при текущем темпе ${dollars(paceEnding.amount)}"
        compose.onNodeWithContentDescription(summary).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun expandedDashboardAlignsTheFourCardsInTwoColumns() {
        show(widthDp = 840)
        val daily = compose.onNodeWithTag("dashboard-widget-daily-limit").getUnclippedBoundsInRoot()
        val balance = compose.onNodeWithTag("dashboard-widget-total-balance").getUnclippedBoundsInRoot()
        val payments = compose.onNodeWithTag("dashboard-widget-payments").getUnclippedBoundsInRoot()
        val forecast = compose.onNodeWithTag("dashboard-widget-balance-forecast").getUnclippedBoundsInRoot()

        assertEquals(daily.top, balance.top)
        assertEquals(payments.top, forecast.top)
        assertEquals(daily.left, payments.left)
        assertEquals(balance.left, forecast.left)
        assertTrue(balance.left > daily.right)
        assertTrue(payments.top > daily.bottom)
    }

    private fun show(
        widthDp: Int
    ) {
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                CompositionLocalProvider(LocalDensity provides Density(widthPx / widthDp)) {
                    FMTheme(darkTheme = true) {
                        FirkMoneyDashboardScreen(
                            state = DashboardUiState(status = DashboardStatus.Ready, dashboard = dashboard),
                            plannedIncome = income,
                            incomePending = false,
                            onRetry = {},
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    private companion object {
        val today: LocalDate = LocalDate.of(2026, 11, 27)
        val now: Instant = Instant.parse("2026-11-27T06:00:00Z")
        val income = PlannedIncome(
            id = "income",
            categoryId = "freelance",
            categoryName = "Дополнительный доход",
            plannedAmount = BigDecimal("850.90"),
            currency = "USD",
            dueOn = today.plusDays(8),
            overdue = false,
            status = PlannedIncomeStatus.Scheduled,
            version = 1,
            createdAt = now,
            modifiedAt = now,
            name = "Гонорар",
            receivedAmount = BigDecimal("50")
        )
        val dashboard = CalculateDashboard.calculate(
            DashboardCalculationInput(
                asOf = now,
                accountingStartedAt = now.minusSeconds(86_400),
                openingBalance = BigDecimal("86850.75"),
                protectedReserve = BigDecimal.ZERO,
                goalReserve = BigDecimal.ZERO,
                operations = listOf(
                    DashboardOperation(
                        "expense", "food", DashboardOperationKind.Expense, BigDecimal("750.50"), today, now
                    )
                ),
                categories = emptyList(),
                payments = listOf(
                    DashboardPayment("internet", "Интернет", today.plusDays(1), BigDecimal("36.70"))
                ),
                incomes = listOf(DashboardExpectedIncome(income.dueOn, income.remainingAmount, income.id, income.name)),
                excludedVariableExpenseIds = emptySet(),
                currency = "USD"
            )
        )

        fun dollars(
            amount: BigDecimal
        ): String = formatMoney(amount, "USD")
    }
}
