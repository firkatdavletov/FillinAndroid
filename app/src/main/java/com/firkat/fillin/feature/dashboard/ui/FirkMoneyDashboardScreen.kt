package com.firkat.fillin.feature.dashboard.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.dashboard.domain.calculation.CalculateDashboard
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardCalculationInput
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardExpectedIncome
import com.firkat.fillin.feature.dashboard.domain.calculation.DashboardPayment
import com.firkat.fillin.feature.dashboard.domain.model.DashboardStatus
import com.firkat.fillin.feature.plannedincomes.domain.model.PlannedIncome
import com.firkat.fillin.feature.plannedincomes.domain.model.PlannedIncomeStatus
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val dashboardDateLocale: Locale = Locale.forLanguageTag("ru-RU")
internal val dashboardShortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", dashboardDateLocale)
private val dashboardFullDate = DateTimeFormatter.ofPattern("d MMMM uuuu", dashboardDateLocale)

@Composable
internal fun FirkMoneyDashboardScreen(
    state: DashboardUiState,
    plannedIncome: PlannedIncome?,
    incomePending: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val wide = maxWidth > 700.dp
        val gap = if (wide) 16.dp else 12.dp
        val cardPadding = (maxWidth.value * 0.023f).coerceIn(20f, 30f).dp
        val titleSize = (maxWidth.value * 0.048f).coerceIn(36f, 58f).sp
        val balanceSize = (maxWidth.value * 0.05f).coerceIn(42f, 64f).sp
        val remainingSize = (maxWidth.value * 0.057f).coerceIn(44f, 76f).sp
        val banknotesWidth = if (wide) (maxWidth * 0.23f).coerceAtMost(260.dp) else 180.dp

        val dashboard = state.dashboard
        val scrollState = rememberScrollState()
        val scrollModifier = if (dashboard != null) {
            Modifier.verticalScroll(scrollState).testTag("dashboard-grid")
        } else {
            Modifier
        }
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .then(scrollModifier)
                .padding(horizontal = if (wide) 32.dp else 16.dp)
                .widthIn(max = 1080.dp)
                .fillMaxWidth()
                .padding(
                    top = if (wide) 32.dp else 22.dp,
                    bottom = bottomContentPadding + if (wide) 28.dp else 16.dp
                )
        ) {
            Column(
                modifier = Modifier.padding(bottom = if (wide) 24.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.budget_overview_title),
                    modifier = Modifier.semantics { heading() },
                    style = FMTheme.typography.displayTitle.copy(
                        fontSize = titleSize,
                        lineHeight = titleSize * 1.05f,
                        letterSpacing = (-0.055).em,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                if (dashboard != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val color = MaterialTheme.colorScheme.onSurfaceVariant
                        Icon(FMIcons.Plans, contentDescription = null, modifier = Modifier.size(17.dp), tint = color)
                        Text(
                            text = dashboard.date.format(dashboardFullDate),
                            style = DashboardCaptionStyle,
                            color = color
                        )
                    }
                }
            }
            if (dashboard == null) {
                when (state.status) {
                    DashboardStatus.LocalError, DashboardStatus.Forbidden -> {
                        val message = if (state.status == DashboardStatus.LocalError) {
                            R.string.dashboard_error_local_data
                        } else {
                            R.string.dashboard_error_forbidden
                        }
                        Text(stringResource(message))
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.dashboard_retry)) }
                    }

                    else -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                return@Column
            }

            val daily: @Composable (Modifier) -> Unit = { cardModifier ->
                DashboardDailyLimitCard(
                    result = dashboard.dailyLimit,
                    padding = cardPadding,
                    figureSize = remainingSize,
                    onDetailsClick = {},
                    modifier = cardModifier
                )
            }
            val balance: @Composable (Modifier) -> Unit = { cardModifier ->
                DashboardBalanceCard(
                    balance = dashboard.availableMoney,
                    padding = cardPadding,
                    figureSize = balanceSize,
                    banknotesWidth = banknotesWidth,
                    modifier = cardModifier
                )
            }
            val payments: @Composable (Modifier) -> Unit = { cardModifier ->
                DashboardPaymentsCard(
                    payments = dashboard.upcomingPayments,
                    expectedIncome = plannedIncome,
                    incomePending = incomePending,
                    today = dashboard.date,
                    padding = cardPadding,
                    modifier = cardModifier
                )
            }
            val forecast: @Composable (Modifier) -> Unit = { cardModifier ->
                DashboardForecastCard(
                    projection = dashboard.balanceForecast,
                    padding = cardPadding,
                    onDetailsClick = {},
                    modifier = cardModifier
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                if (wide) {
                    DashboardCardRow(gap, daily, balance)
                    DashboardCardRow(gap, payments, forecast)
                } else {
                    daily(Modifier.fillMaxWidth())
                    balance(Modifier.fillMaxWidth())
                    payments(Modifier.fillMaxWidth())
                    forecast(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun DashboardCardRow(
    gap: Dp,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        first(Modifier.weight(1.08f).fillMaxHeight())
        second(Modifier.weight(1f).fillMaxHeight())
    }
}

@Preview(name = "Phone", widthDp = 390, heightDp = 1200)
@Preview(name = "Phone dark", widthDp = 390, heightDp = 1200, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Tablet", widthDp = 840, heightDp = 960)
@Preview(name = "Tablet dark", widthDp = 840, heightDp = 960, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Large text", widthDp = 320, heightDp = 1500, fontScale = 2f)
@Composable
private fun FirkMoneyDashboardPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        val date = LocalDate.of(2026, 12, 5)
        val income = PlannedIncome(
            id = "salary",
            categoryId = "salary",
            categoryName = "Зарплата",
            plannedAmount = BigDecimal("32000"),
            currency = "KZT",
            dueOn = date.plusDays(5),
            overdue = false,
            status = PlannedIncomeStatus.Scheduled,
            version = 1,
            createdAt = Instant.EPOCH,
            modifiedAt = Instant.EPOCH
        )
        val dashboard = CalculateDashboard.calculate(
            DashboardCalculationInput(
                asOf = Instant.parse("2026-12-05T06:00:00Z"),
                accountingStartedAt = Instant.parse("2026-12-01T06:00:00Z"),
                openingBalance = BigDecimal("86450"),
                protectedReserve = BigDecimal.ZERO,
                goalReserve = BigDecimal.ZERO,
                operations = emptyList(),
                categories = emptyList(),
                payments = listOf(
                    DashboardPayment("utility", "Коммунальные услуги", date.plusDays(3), BigDecimal("3200"))
                ),
                incomes = listOf(DashboardExpectedIncome(income.dueOn, income.remainingAmount, income.id, income.name)),
                excludedVariableExpenseIds = emptySet()
            )
        )
        FirkMoneyDashboardScreen(
            state = DashboardUiState(status = DashboardStatus.Ready, dashboard = dashboard),
            plannedIncome = income,
            incomePending = false,
            onRetry = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background)
        )
    }
}
