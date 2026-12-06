package com.firkat.fillin.feature.dashboard.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.format.formatMoney

private val samplePayments = listOf(
    DashboardPayment(6, R.string.budget_overview_example_mobile, R.string.budget_overview_example_tomorrow, 900),
    DashboardPayment(
        day = 8,
        name = R.string.budget_overview_example_utilities,
        dueDate = R.string.budget_overview_example_in_three_days,
        amount = 3_200
    )
)
private val sampleByLimit = listOf(84_800, 81_500, 79_100, 73_500, 71_100, 68_700, 98_300)
private val sampleByPace = listOf(85_350, 82_600, 80_750, 75_700, 73_850, 72_000, 102_150)

@Composable
internal fun FirkMoneyDashboardScreen(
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

        val daily: @Composable (Modifier) -> Unit = { cardModifier ->
            DashboardDailyLimitCard(
                remaining = 1_650,
                limit = 2_400,
                spent = 750,
                padding = cardPadding,
                figureSize = remainingSize,
                onDetailsClick = {},
                modifier = cardModifier
            )
        }
        val balance: @Composable (Modifier) -> Unit = { cardModifier ->
            DashboardBalanceCard(
                balance = 86_450,
                padding = cardPadding,
                figureSize = balanceSize,
                banknotesWidth = banknotesWidth,
                modifier = cardModifier
            )
        }
        val payments: @Composable (Modifier) -> Unit = { cardModifier ->
            DashboardPaymentsCard(
                payments = samplePayments,
                expectedIncome = 32_000,
                padding = cardPadding,
                modifier = cardModifier
            )
        }
        val forecast: @Composable (Modifier) -> Unit = { cardModifier ->
            DashboardForecastCard(
                byLimit = sampleByLimit,
                byPace = sampleByPace,
                padding = cardPadding,
                onDetailsClick = {},
                modifier = cardModifier
            )
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .testTag("dashboard-grid")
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val color = MaterialTheme.colorScheme.onSurfaceVariant
                    Icon(FMIcons.Plans, contentDescription = null, modifier = Modifier.size(17.dp), tint = color)
                    Text(
                        text = stringResource(R.string.budget_overview_example_date),
                        style = DashboardCaptionStyle,
                        color = color
                    )
                }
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

internal fun dashboardRubles(
    amount: Int
): String = formatMoney(amount.toBigDecimal(), BudgetCurrency.RUB.name)

@Preview(name = "Phone", widthDp = 390, heightDp = 1200)
@Preview(name = "Phone dark", widthDp = 390, heightDp = 1200, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Tablet", widthDp = 840, heightDp = 960)
@Preview(name = "Tablet dark", widthDp = 840, heightDp = 960, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Large text", widthDp = 320, heightDp = 1500, fontScale = 2f)
@Composable
private fun FirkMoneyDashboardPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        FirkMoneyDashboardScreen(modifier = Modifier.background(MaterialTheme.colorScheme.background))
    }
}
