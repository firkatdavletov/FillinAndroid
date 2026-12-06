package com.firkat.fillin.feature.dashboard.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import java.util.Locale

internal val DashboardCaptionStyle
    get() = FMTheme.typography.brand.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp, fontSize = 12.sp)

internal data class DashboardPayment(
    val day: Int,
    @param:StringRes val name: Int,
    @param:StringRes val dueDate: Int,
    val amount: Int
)

@Composable
internal fun DashboardDailyLimitCard(
    remaining: Int,
    limit: Int,
    spent: Int,
    padding: Dp,
    figureSize: TextUnit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    DashboardCard(
        modifier = modifier.testTag("dashboard-widget-daily-limit"),
        color = colors.primary,
        contentColor = colors.onPrimary,
        border = null
    ) {
        Box {
            Column(Modifier.fillMaxWidth().padding(padding)) {
                DashboardCardTitle(
                    title = stringResource(R.string.budget_overview_remaining_today),
                    icon = FMIcons.Home,
                    modifier = Modifier.padding(end = 32.dp)
                )
                DashboardFigure(remaining, figureSize, Modifier.padding(top = 22.dp))
                DailyLimitRuler(
                    fraction = spent.toFloat() / limit,
                    modifier = Modifier.padding(top = 22.dp, bottom = 12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.dashboard_daily_limit), style = DashboardCaptionStyle)
                        DashboardAmount(limit)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.dashboard_spent_today),
                            style = DashboardCaptionStyle,
                            textAlign = TextAlign.End
                        )
                        DashboardAmount(spent, modifier = Modifier.align(Alignment.End))
                    }
                }
            }
            IconButton(
                onClick = onDetailsClick,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = padding - 13.dp, end = padding - 13.dp)
            ) {
                Icon(
                    painter = FMIcons.ArrowOutward,
                    contentDescription = stringResource(R.string.budget_overview_limit_details),
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
internal fun DashboardBalanceCard(
    balance: Int,
    padding: Dp,
    figureSize: TextUnit,
    banknotesWidth: Dp,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    DashboardCard(
        modifier = modifier.heightIn(min = 136.dp).testTag("dashboard-widget-total-balance"),
        color = colors.surfaceContainer
    ) {
        Box {
            Icon(
                painter = painterResource(R.drawable.fm_dashboard_banknotes),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 8.dp)
                    .width(banknotesWidth)
                    .aspectRatio(230f / 122f),
                tint = colors.outline.copy(alpha = 0.43f)
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                DashboardCardTitle(
                    title = stringResource(R.string.dashboard_total_balance),
                    icon = FMIcons.Wallet
                )
                DashboardFigure(balance, figureSize, Modifier.padding(top = 22.dp))
            }
        }
    }
}

@Composable
internal fun DashboardPaymentsCard(
    payments: List<DashboardPayment>,
    expectedIncome: Int,
    padding: Dp,
    modifier: Modifier = Modifier
) {
    DashboardCard(modifier = modifier.testTag("dashboard-widget-payments")) {
        Column(Modifier.fillMaxWidth().padding(padding)) {
            DashboardCardTitle(
                title = stringResource(R.string.budget_overview_upcoming),
                icon = FMIcons.Plans
            )
            Spacer(Modifier.height(14.dp))
            payments.forEach { payment ->
                DashboardPaymentRow(
                    title = stringResource(payment.name),
                    subtitle = stringResource(payment.dueDate),
                    amount = payment.amount,
                    day = payment.day,
                    modifier = Modifier.heightIn(min = 70.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            DashboardPaymentRow(
                title = stringResource(R.string.budget_overview_example_salary),
                subtitle = stringResource(R.string.budget_overview_example_expected_income),
                amount = expectedIncome,
                day = null,
                modifier = Modifier.padding(top = 14.dp).heightIn(min = 54.dp)
            )
        }
    }
}

@Composable
private fun DashboardPaymentRow(
    title: String,
    subtitle: String,
    amount: Int,
    day: Int?,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val income = day == null
    val inlineAmount = LocalDensity.current.fontScale < 1.5f
    val caption = FMTheme.typography.description.copy(fontSize = 12.sp, lineHeight = 18.sp)
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (day == null) {
            Surface(
                modifier = Modifier.size(44.dp),
                border = BorderStroke(1.dp, colors.outlineVariant),
                color = Color.Transparent,
                contentColor = colors.tertiary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(FMIcons.Income, contentDescription = null, modifier = Modifier.size(21.dp))
                }
            }
        } else {
            Surface(color = colors.surfaceContainer, contentColor = colors.onSurface) {
                Column(
                    modifier = Modifier.widthIn(min = 44.dp).heightIn(min = 44.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(Locale.ROOT, "%02d", day),
                        style = DashboardCaptionStyle.copy(fontSize = 20.sp, lineHeight = 22.sp)
                    )
                    Text(
                        text = stringResource(R.string.budget_overview_example_december_abbreviated)
                            .uppercase(Locale.ROOT),
                        style = DashboardCaptionStyle.copy(fontSize = 10.sp, lineHeight = 11.sp)
                    )
                }
            }
        }
        Column(Modifier.weight(1f)) {
            if (income) Text(subtitle, style = caption, color = colors.onSurfaceVariant)
            Text(title, style = FMTheme.typography.button)
            if (!income) Text(subtitle, style = caption, color = colors.onSurfaceVariant)
            if (!inlineAmount) DashboardAmount(amount, income, fontSize = 14.sp)
        }
        if (inlineAmount) DashboardAmount(amount, income, fontSize = 14.sp)
    }
}

@Composable
private fun DailyLimitRuler(
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val ink = LocalContentColor.current
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val interval = 8.dp.toPx()
        val tickWidth = 2.dp.toPx()
        for (index in 0 until (size.width / interval).toInt() + 1) {
            val x = index * interval
            drawRect(ink, topLeft = Offset(x, 0f), size = Size(minOf(tickWidth, size.width - x), size.height))
        }
        drawRect(ink, size = Size(size.width * fraction, size.height))
    }
}

@Composable
private fun DashboardFigure(
    amount: Int,
    size: TextUnit,
    modifier: Modifier = Modifier
) {
    val value = dashboardRubles(amount)
    val currency = BudgetCurrency.RUB.symbol
    Text(
        text = buildAnnotatedString {
            append(value)
            val symbolIndex = value.lastIndexOf(currency)
            if (symbolIndex >= 0) {
                addStyle(SpanStyle(fontSize = size * 0.55f, letterSpacing = (-0.02).em), symbolIndex, value.length)
            }
        },
        modifier = modifier,
        style = FMTheme.typography.displayTitle.copy(
            fontSize = size,
            lineHeight = size,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            letterSpacing = (-0.06).em
        )
    )
}

@Composable
private fun DashboardAmount(
    amount: Int,
    income: Boolean = false,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp
) {
    val value = dashboardRubles(amount)
    Text(
        text = if (income) stringResource(R.string.budget_overview_income_amount, value) else value,
        modifier = modifier,
        style = FMTheme.typography.status.copy(fontSize = fontSize, lineHeight = 22.sp, letterSpacing = (-0.04).em),
        color = if (income) MaterialTheme.colorScheme.tertiary else LocalContentColor.current
    )
}

@Composable
internal fun DashboardCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    content: @Composable () -> Unit
) {
    Surface(modifier = modifier, color = color, contentColor = contentColor, border = border, content = content)
}

@Composable
internal fun DashboardCardTitle(
    title: String,
    icon: Painter,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp))
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = FMTheme.typography.button.copy(fontSize = 17.sp, lineHeight = 21.sp, letterSpacing = (-0.03).em)
        )
    }
}
