package com.firkat.fillin.feature.plannedoperations.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperation
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningFrequency
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningRule
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMOutlinedButton
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.CategoryInitialBadge
import com.firkat.fillin.ui.format.formatMoney
import java.math.BigDecimal
import java.math.MathContext
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
internal fun PlansListHeading(
    label: String,
    separated: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        if (separated) {
            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                color = colors.outlineVariant
            )
        }
        Text(
            text = label,
            modifier = Modifier.semantics { heading() }.padding(bottom = 2.dp),
            style = FMTheme.typography.status.copy(fontSize = 12.sp, lineHeight = 17.sp),
            color = colors.onSurfaceVariant
        )
    }
}

private data class PlanAmounts(
    val total: BigDecimal,
    val completed: BigDecimal,
    val remaining: BigDecimal,
    val currency: String
) {
    val isPartial: Boolean get() = completed.signum() > 0 && remaining.signum() > 0 && total.signum() > 0
}

private data class PlanRowText(val name: String, val categoryName: String, val status: String, val amount: String)

private data class PlanProgress(val fraction: Float, val label: String)

@Composable
internal fun UpcomingPlanRow(
    plan: PlannedOperation,
    overdue: Boolean,
    wide: Boolean,
    stackAmounts: Boolean,
    modifier: Modifier = Modifier
) {
    val isIncome = plan.type == PlannedOperationType.Income
    val (name, category, amounts) = when (plan) {
        is PlannedOperation.Expense -> with(plan.expense) {
            Triple(name, categoryName, PlanAmounts(plannedAmount, paidAmount, remainingAmount, currency))
        }
        is PlannedOperation.Income -> with(plan.income) {
            Triple(name, categoryName, PlanAmounts(plannedAmount, receivedAmount, remainingAmount, currency))
        }
    }
    val status = stringResource(
        when {
            overdue -> R.string.plans_overdue
            amounts.isPartial -> R.string.plans_partially_completed
            isIncome -> R.string.plans_income_due
            else -> R.string.plans_expense_due
        }
    )
    PlanListRow(
        text = PlanRowText(
            name,
            category,
            status,
            formatPlanAmount(amounts.remaining, amounts.currency, isIncome)
        ),
        isIncome = isIncome,
        wide = wide,
        stackAmounts = stackAmounts,
        modifier = modifier.testTag("plans-occurrence-${plan.key}"),
        overdue = overdue,
        progress = if (amounts.isPartial) {
            PlanProgress(
                fraction = amounts.completed.divide(amounts.total, MathContext.DECIMAL32).toFloat().coerceIn(0f, 1f),
                label = stringResource(
                    if (isIncome) R.string.plans_income_progress else R.string.plans_expense_progress,
                    NumberFormat.getNumberInstance(plansLocale).apply {
                        maximumFractionDigits = 2
                    }.format(amounts.completed),
                    formatMoney(amounts.total, amounts.currency)
                )
            )
        } else {
            null
        }
    )
}

@Composable
internal fun RecurringPlanRow(
    rule: PlanningRule,
    formatDate: DateTimeFormatter,
    wide: Boolean,
    stackAmounts: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val schedule = when (rule.frequency) {
        PlanningFrequency.Weekly -> stringResource(
            R.string.plans_weekly_schedule,
            rule.nextDate(rule.startsOn).dayOfWeek.getDisplayName(TextStyle.FULL, formatDate.locale)
        )
        PlanningFrequency.Biweekly -> stringResource(R.string.plans_biweekly_schedule, formatDate.format(rule.startsOn))
        PlanningFrequency.Monthly -> stringResource(
            R.string.plans_monthly_schedule,
            rule.scheduleValue ?: rule.startsOn.dayOfMonth
        )
        PlanningFrequency.Once -> stringResource(R.string.planning_once_schedule, formatDate.format(rule.startsOn))
    }
    val isIncome = rule.type == PlannedOperationType.Income
    PlanListRow(
        text = PlanRowText(
            name = rule.name,
            categoryName = rule.categoryName,
            status = if (rule.active) schedule else stringResource(R.string.plans_inactive_schedule, schedule),
            amount = formatPlanAmount(rule.amount, rule.currency, isIncome)
        ),
        isIncome = isIncome,
        wide = wide,
        stackAmounts = stackAmounts,
        modifier = modifier.testTag("plans-rule-${rule.key}"),
        onClick = onClick
    )
}

private fun formatPlanAmount(
    amount: BigDecimal,
    currency: String,
    isIncome: Boolean
): String = (if (isIncome) "+" else "") + formatMoney(amount, currency)

@Composable
private fun PlanListRow(
    text: PlanRowText,
    isIncome: Boolean,
    wide: Boolean,
    stackAmounts: Boolean,
    modifier: Modifier = Modifier,
    overdue: Boolean = false,
    progress: PlanProgress? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val badgeSize = if (wide) 36.dp else 32.dp
    val gap = if (wide) 12.dp else 9.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 54.dp)
            .padding(top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryInitialBadge(
                categoryName = text.categoryName,
                size = badgeSize,
                maxFontSize = 16
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = text.name.ifBlank { text.categoryName.ifBlank { stringResource(R.string.rule_category) } },
                    style = FMTheme.typography.button.copy(
                        fontSize = if (wide) 16.sp else 15.sp,
                        lineHeight = 20.sp
                    )
                )
                Text(
                    text = text.status,
                    style = FMTheme.typography.description.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (overdue) colors.error else colors.onSurfaceVariant
                )
                if (stackAmounts) {
                    PlanRowAmount(text.amount, isIncome, progress != null, wide, alignEnd = false)
                }
            }
            if (!stackAmounts) {
                PlanRowAmount(text.amount, isIncome, progress != null, wide, alignEnd = true)
            }
            if (wide && onClick != null) {
                Icon(
                    painter = FMIcons.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.onSurfaceVariant
                )
            }
        }
        if (progress != null) {
            Column(
                modifier = Modifier.padding(start = badgeSize + gap, top = 7.dp, bottom = 2.dp)
                    .widthIn(max = 240.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = colors.secondary,
                    trackColor = colors.outlineVariant,
                    strokeCap = StrokeCap.Butt,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Text(
                    text = progress.label,
                    style = FMTheme.typography.description.copy(fontSize = 12.sp, lineHeight = 17.sp),
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlanRowAmount(
    amount: String,
    isIncome: Boolean,
    showRemainingLabel: Boolean,
    wide: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val alignment = if (alignEnd) Alignment.End else Alignment.Start
    val textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
    Column(modifier.widthIn(max = 200.dp), horizontalAlignment = alignment) {
        if (showRemainingLabel) {
            Text(
                text = stringResource(R.string.plans_remaining),
                style = FMTheme.typography.description.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = colors.onSurfaceVariant,
                textAlign = textAlign
            )
        }
        Text(
            text = amount,
            color = if (isIncome) colors.tertiary else colors.onSurface,
            style = FMTheme.typography.status.copy(
                fontSize = if (wide) 17.sp else 14.sp,
                lineHeight = if (wide) 22.sp else 18.sp,
                letterSpacing = (-0.045).em
            ),
            textAlign = textAlign
        )
    }
}

@Composable
internal fun PlansEmptyCard(
    title: String,
    hint: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.heightIn(min = 200.dp).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(colors.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = FMIcons.Plans,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = colors.secondary
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = FMTheme.typography.button.copy(fontSize = 20.sp, lineHeight = 24.sp),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = hint,
                    modifier = Modifier.widthIn(max = 340.dp),
                    style = FMTheme.typography.description,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun PlansListStatus(
    label: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = label,
                style = FMTheme.typography.description,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                FMOutlinedButton(text = stringResource(R.string.planned_operations_retry), onClick = onRetry)
            }
        }
    }
}
